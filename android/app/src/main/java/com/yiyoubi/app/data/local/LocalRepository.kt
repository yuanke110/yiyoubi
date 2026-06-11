package com.yiyoubi.app.data.local

import com.yiyoubi.app.data.local.dao.*
import java.text.SimpleDateFormat
import java.util.*

class LocalRepository(db: AppDatabase) {
    private val txDao = db.transactionDao()
    private val catDao = db.categoryDao()
    private val accDao = db.accountDao()
    private val ruleDao = db.smartRuleDao()
    private val budgetDao = db.budgetDao()
    private val goalDao = db.savingsGoalDao()
    private val correctionDao = db.aiCorrectionDao()
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
    private val today get() = dateFmt.format(Date())

    // ======== Categories ========
    suspend fun getCategories(type: String? = null) =
        if (type != null) catDao.getByType(type) else catDao.getAll()

    suspend fun getCategoryById(id: Int) = catDao.getById(id)

    suspend fun saveCategory(cat: CategoryEntity) = catDao.insert(cat)

    suspend fun updateCategory(cat: CategoryEntity) = catDao.update(cat)

    suspend fun deleteCategory(cat: CategoryEntity) = catDao.delete(cat)

    // ======== Accounts ========
    suspend fun getAccounts() = accDao.getAll()
    suspend fun getAccountById(id: Int) = accDao.getById(id)

    suspend fun saveAccount(acc: AccountEntity) = accDao.insert(acc)

    suspend fun updateAccount(acc: AccountEntity) = accDao.update(acc)

    suspend fun deleteAccount(acc: AccountEntity) = accDao.delete(acc)

    // ======== Transactions ========
    suspend fun getAllTransactions() = txDao.getAll()
    suspend fun getAllTransactionsWithDetails() = txDao.getAllWithDetails()

    suspend fun getTransactions(type: String? = null, categoryId: Int? = null, accountId: Int? = null,
                                startDate: String? = null, endDate: String? = null, page: Int = 1, pageSize: Int = 50) =
        txDao.getFiltered(type, categoryId, accountId, startDate, endDate, pageSize, (page - 1) * pageSize)

    suspend fun getTransactionCount(type: String? = null, categoryId: Int? = null,
                                    startDate: String? = null, endDate: String? = null) =
        txDao.countFiltered(type, categoryId, startDate, endDate)

    suspend fun getTransactionById(id: Int) = txDao.getById(id)

    suspend fun createTransaction(
        amount: Double, type: String, categoryId: Int, accountId: Int, date: String,
        note: String? = null, merchant: String? = null, tags: List<String>? = null,
    ): Pair<TransactionWithDetails, List<RuleMatchResult>> {
        val tagStr = if (tags != null && tags.isNotEmpty()) tags.joinToString(",") else null
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())

        val tx = TransactionEntity(
            amount = amount, type = type, categoryId = categoryId, accountId = accountId,
            date = date, note = note, merchant = merchant, tags = tagStr,
            createdAt = now, updatedAt = now,
        )
        val txId = txDao.insert(tx).toInt()

        // Update account balance
        val account = accDao.getById(accountId) ?: return Pair(txDao.getById(txId)!!, emptyList())
        val balanceDelta = if (type == "expense") -amount else amount
        accDao.update(account.copy(currentBalance = account.currentBalance + balanceDelta))

        // Smart rule evaluation
        val rules = ruleDao.getEnabled()
        val allCats = catDao.getAll()
        val (matches, combinedChanges) = evaluateSmartRules(tx.copy(id = txId), rules, allCats)

        if (combinedChanges.isNotEmpty()) {
            val newCatId = combinedChanges["category_id"] as? Int
            val newTags = combinedChanges["tags"] as? String
            val newNote = combinedChanges["note"] as? String
            txDao.updateSmartRule(txId, newCatId, newTags, newNote)

            // Update hit count for matched rules
            for (m in matches) {
                ruleDao.update(
                    ruleDao.getById(m.ruleId)!!.copy(
                        hitCount = ruleDao.getById(m.ruleId)!!.hitCount + 1,
                        lastHitAt = now,
                    )
                )
            }
        }

        val finalTx = txDao.getById(txId)!!
        return Pair(finalTx, matches)
    }

    suspend fun updateTransaction(id: Int, amount: Double? = null, type: String? = null,
                                  categoryId: Int? = null, accountId: Int? = null, date: String? = null,
                                  note: String? = null, merchant: String? = null, tags: List<String>? = null) {
        val existing = txDao.getById(id) ?: return

        // Reverse old account balance
        if (amount != null || type != null || accountId != null) {
            val oldAcc = accDao.getById(existing.accountId)
            if (oldAcc != null) {
                val oldDelta = if (existing.type == "expense") existing.amount else -existing.amount
                accDao.update(oldAcc.copy(currentBalance = oldAcc.currentBalance + oldDelta))
            }
            // Apply new account balance
            val newAmount = amount ?: existing.amount
            val newType = type ?: existing.type
            val newAccountId = accountId ?: existing.accountId
            val newAcc = accDao.getById(newAccountId)
            if (newAcc != null) {
                val newDelta = if (newType == "expense") -newAmount else newAmount
                accDao.update(newAcc.copy(currentBalance = newAcc.currentBalance + newDelta))
            }
        }

        txDao.update(
            TransactionEntity(
                id = id,
                amount = amount ?: existing.amount,
                type = type ?: existing.type,
                categoryId = categoryId ?: existing.categoryId,
                accountId = accountId ?: existing.accountId,
                date = date ?: existing.date,
                note = note ?: existing.note,
                merchant = merchant ?: existing.merchant,
                tags = tags?.joinToString(",") ?: existing.tags,
                createdAt = existing.createdAt,
                updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date()),
            )
        )
    }

    suspend fun deleteTransaction(id: Int) {
        val tx = txDao.getById(id)
        if (tx != null) {
            val acc = accDao.getById(tx.accountId)
            if (acc != null) {
                val balanceDelta = if (tx.type == "expense") tx.amount else -tx.amount
                accDao.update(acc.copy(currentBalance = acc.currentBalance + balanceDelta))
            }
        }
        txDao.deleteById(id)
    }

    // ======== Summary ========
    suspend fun getSummary(): SummaryTotals {
        val d = today
        val m = d.take(7)
        return SummaryTotals(
            todayExpense = txDao.getDayExpense(d),
            todayIncome = txDao.getDayIncome(d),
            monthExpense = txDao.getMonthExpense(m),
            monthIncome = txDao.getMonthIncome(m),
            totalAssets = txDao.getTotalAssets(),
            totalLiabilities = txDao.getTotalLiabilities(),
        )
    }

    suspend fun getMonthlyBreakdown(year: String) = txDao.getMonthlyBreakdown(year)
    suspend fun getCategoryBreakdown(month: String, type: String = "expense") = txDao.getCategoryBreakdown(month, type)

    // ======== Smart Rules ========
    suspend fun getSmartRules() = ruleDao.getAll()
    suspend fun createSmartRule(rule: SmartRuleEntity) = ruleDao.insert(rule)
    suspend fun updateSmartRule(rule: SmartRuleEntity) = ruleDao.update(rule)
    suspend fun deleteSmartRule(id: Int) = ruleDao.delete(ruleDao.getById(id)!!)

    // ======== AI Corrections ========
    suspend fun getCorrections() = correctionDao.getAll()
    suspend fun saveCorrection(correction: AICorrectionEntity) = correctionDao.insert(correction)
    suspend fun incrementCorrectionHitCount(id: Int) = correctionDao.incrementHitCount(id)

    // ======== Budgets ========
    suspend fun getBudgets(period: String? = null) =
        if (period != null) budgetDao.getByPeriod(period) else budgetDao.getAll()

    suspend fun getBudgetById(id: Int) = budgetDao.getById(id)

    suspend fun saveBudget(b: BudgetEntity) = budgetDao.insert(b)

    suspend fun updateBudget(b: BudgetEntity) = budgetDao.update(b)

    suspend fun deleteBudget(b: BudgetEntity) = budgetDao.delete(b)

    // ======== Savings Goals ========
    suspend fun getSavingsGoals() = goalDao.getAll()
    suspend fun saveSavingsGoal(goal: SavingsGoalEntity) = goalDao.insert(goal)
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) = goalDao.update(goal)
    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = goalDao.delete(goal)
}
