package com.yiyoubi.app.data.local

import org.json.JSONArray
import org.json.JSONObject

data class RuleMatchResult(
    val ruleId: Int,
    val ruleName: String,
    val appliedChanges: Map<String, Any>,
)

/**
 * Evaluate smart rules against a transaction and return matches.
 */
fun evaluateSmartRules(
    tx: TransactionEntity,
    rules: List<SmartRuleEntity>,
    allCategories: List<CategoryEntity>,
): Pair<List<RuleMatchResult>, Map<String, Any>> {
    val ctx = buildContext(tx, allCategories)
    val enabled = rules.filter { it.enabled == 1 }.sortedBy { it.priority }
    val matches = mutableListOf<RuleMatchResult>()
    var combined = mutableMapOf<String, Any>()

    for (rule in enabled) {
        val (conditions, logic) = parseConditions(rule.conditions)
        if (conditions.isEmpty()) continue
        val matched = if (logic == "and") conditions.all { c -> matchCondition(c, ctx) }
                      else conditions.any { c -> matchCondition(c, ctx) }
        if (!matched) continue

        val actions = parseActions(rule.actions)
        val changes = applyActions(actions, allCategories)
        if (changes.isNotEmpty()) {
            matches.add(RuleMatchResult(rule.id, rule.name, changes))
            combined.putAll(changes)
        }
    }

    return Pair(matches, combined)
}

private data class Condition(
    val field: String,
    val operator: String,
    val value: String,
)

private data class Action(
    val field: String,
    val operation: String,
    val value: String,
)

private data class TxContext(
    val note: String,
    val merchant: String,
    val amount: Double,
    val categoryName: String,
    val date: String,
)

private fun buildContext(tx: TransactionEntity, cats: List<CategoryEntity>): TxContext {
    val cat = cats.find { it.id == tx.categoryId }
    return TxContext(
        note = tx.note ?: "",
        merchant = tx.merchant ?: "",
        amount = tx.amount,
        categoryName = cat?.name ?: "",
        date = tx.date,
    )
}

private fun parseConditions(json: String): Pair<List<Condition>, String> {
    return try {
        val trimmed = json.trim()
        if (trimmed.startsWith("{")) {
            // New format: {"logic":"and","items":[...]}
            val obj = JSONObject(trimmed)
            val logic = obj.optString("logic", "or")
            val arr = obj.optJSONArray("items") ?: JSONArray()
            val conditions = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Condition(o.optString("field"), o.optString("operator"), o.optString("value"))
            }
            Pair(conditions, logic)
        } else {
            // Old format: array, OR logic
            val arr = JSONArray(trimmed)
            val conditions = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Condition(o.optString("field"), o.optString("operator"), o.optString("value"))
            }
            Pair(conditions, "or")
        }
    } catch (_: Exception) { Pair(emptyList(), "or") }
}

private fun parseActions(json: String): List<Action> {
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            Action(
                field = obj.optString("field", ""),
                operation = obj.optString("operation", "set"),
                value = obj.optString("value", ""),
            )
        }
    } catch (_: Exception) { emptyList() }
}

private fun matchCondition(c: Condition, ctx: TxContext): Boolean {
    val target = when (c.field) {
        "note" -> ctx.note
        "merchant" -> ctx.merchant
        "amount" -> ctx.amount.toString()
        "category" -> ctx.categoryName
        "timeRange" -> ctx.date
        else -> return false
    }

    return when (c.operator) {
        "contains" -> target.contains(c.value, ignoreCase = true)
        "equals" -> target.equals(c.value, ignoreCase = true)
        "gt" -> (target.toDoubleOrNull() ?: 0.0) > (c.value.toDoubleOrNull() ?: 0.0)
        "lt" -> (target.toDoubleOrNull() ?: 0.0) < (c.value.toDoubleOrNull() ?: 0.0)
        "between" -> {
            val parts = c.value.split(",").mapNotNull { it.trim().toDoubleOrNull() }
            if (parts.size == 2) {
                val num = target.toDoubleOrNull() ?: return false
                num >= parts[0] && num <= parts[1]
            } else false
        }
        "regex" -> try { Regex(c.value, RegexOption.IGNORE_CASE).containsMatchIn(target) } catch (_: Exception) { false }
        else -> false
    }
}

private fun applyActions(actions: List<Action>, cats: List<CategoryEntity>): MutableMap<String, Any> {
    val changes = mutableMapOf<String, Any>()
    for (a in actions) {
        when (a.field) {
            "categoryId" -> {
                val id = a.value.toIntOrNull()
                if (id != null && cats.any { it.id == id }) {
                    changes["category_id"] = id
                }
            }
            "accountId" -> {
                val id = a.value.toIntOrNull()
                if (id != null) changes["account_id"] = id
            }
            "tags" -> {
                val tags = if (a.value.contains(",")) {
                    a.value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                } else listOf(a.value)
                changes["tags"] = tags.joinToString(",")
            }
            "note" -> {
                if (a.operation == "set") changes["note"] = a.value
                else if (a.operation == "append") changes["note"] = a.value
            }
        }
    }
    return changes
}
