package com.yiyoubi.app.ui.screens.smartrules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class SmartRulesUiState(
    val loading: Boolean = true,
    val rules: List<SmartRuleEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
)

class SmartRulesViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(SmartRulesUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val rules = repo.getSmartRules()
            val cats = repo.getCategories()
            val accs = repo.getAccounts()
            _state.value = SmartRulesUiState(loading = false, rules = rules, categories = cats, accounts = accs)
        }
    }

    fun saveRule(id: Int, name: String, enabled: Boolean, priority: Int, matchLogic: String,
                 conditions: List<ConditionDef>, actions: List<ActionDef>) {
        viewModelScope.launch {
            val condJson = JSONObject().apply {
                put("logic", matchLogic)
                put("items", JSONArray().apply {
                    conditions.forEach { put(JSONObject().apply { put("field", it.field); put("operator", it.operator); put("value", it.value) }) }
                })
            }.toString()
            val actJson = JSONArray().apply {
                actions.forEach { put(JSONObject().apply { put("field", it.field); put("operation", it.operation); put("value", it.value) }) }
            }.toString()
            val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())
            if (id > 0) {
                val existing = repo.getSmartRules().find { it.id == id } ?: return@launch
                repo.updateSmartRule(existing.copy(name = name, enabled = if (enabled) 1 else 0, priority = priority, conditions = condJson, actions = actJson, updatedAt = now))
            } else {
                repo.createSmartRule(SmartRuleEntity(name = name, enabled = if (enabled) 1 else 0, priority = priority, conditions = condJson, actions = actJson, createdAt = now, updatedAt = now))
            }
            load()
        }
    }

    fun toggleRule(id: Int) {
        viewModelScope.launch {
            val r = repo.getSmartRules().find { it.id == id } ?: return@launch
            repo.updateSmartRule(r.copy(enabled = if (r.enabled == 1) 0 else 1))
            load()
        }
    }

    fun deleteRule(id: Int) {
        viewModelScope.launch { repo.deleteSmartRule(id); load() }
    }
}

data class ConditionDef(val field: String = "note", val operator: String = "contains", val value: String = "")
data class ActionDef(val field: String = "categoryId", val operation: String = "set", val value: String = "")
