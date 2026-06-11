package com.yiyoubi.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val todayExpense: Double = 0.0,
    val todayIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthIncome: Double = 0.0,
    val netAssets: Double = 0.0,
    val recentTx: List<TransactionWithDetails> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val activeGoals: List<SavingsGoalEntity> = emptyList(),
    val showBalance: Boolean = true,
)

class HomeViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun toggleBalance() { _state.value = _state.value.copy(showBalance = !_state.value.showBalance) }

    fun load() {
        viewModelScope.launch {
            val showBalance = _state.value.showBalance
            _state.value = _state.value.copy(loading = true)
            val summary = repo.getSummary()
            val txs = repo.getTransactions(page = 1)
            val accs = repo.getAccounts()
            val goals = repo.getSavingsGoals()
            _state.value = HomeUiState(
                loading = false,
                todayExpense = summary.todayExpense,
                todayIncome = summary.todayIncome,
                monthExpense = summary.monthExpense,
                monthIncome = summary.monthIncome,
                netAssets = summary.totalAssets - summary.totalLiabilities,
                recentTx = txs.take(5),
                accounts = accs,
                activeGoals = goals.filter { it.status == "active" },
                showBalance = showBalance,
            )
        }
    }
}
