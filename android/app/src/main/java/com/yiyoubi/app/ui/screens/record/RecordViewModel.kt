package com.yiyoubi.app.ui.screens.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class RecordUiState(
    val type: String = "expense",
    val amount: String = "",
    val selectedCategory: CategoryEntity? = null,
    val selectedAccount: AccountEntity? = null,
    val note: String = "",
    val merchant: String = "",
    val date: String = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date()),
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val ruleToast: String? = null,
    val showForm: Boolean = false,
    val editingCategories: Boolean = false,
)

class RecordViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)

    private val _state = MutableStateFlow(RecordUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val cats = repo.getCategories()
            val accs = repo.getAccounts()
            _state.value = _state.value.copy(
                loading = false,
                categories = cats.filter { it.type == _state.value.type || it.type == "both" },
                accounts = accs,
                selectedAccount = accs.firstOrNull(),
            )
        }
    }

    fun setType(t: String) {
        _state.value = _state.value.copy(type = t, selectedCategory = null, amount = "")
        reloadCategories()
    }

    private fun reloadCategories() {
        viewModelScope.launch {
            val cats = repo.getCategories(_state.value.type)
            _state.value = _state.value.copy(categories = cats)
        }
    }

    fun toggleForm() { _state.value = _state.value.copy(showForm = !_state.value.showForm) }
    fun toggleEditingCategories() { _state.value = _state.value.copy(editingCategories = !_state.value.editingCategories) }

    fun selectAccount(acc: AccountEntity) { _state.value = _state.value.copy(selectedAccount = acc) }

    fun setAmount(v: String) { _state.value = _state.value.copy(amount = v) }

    fun onAmountChar(c: String) {
        val cur = _state.value.amount
        if (c == "." && cur.contains(".")) return
        if (cur.contains(".") && cur.split(".").last().length >= 2) return
        _state.value = _state.value.copy(amount = cur + c)
    }

    fun deleteLastChar() {
        val cur = _state.value.amount
        if (cur.isNotEmpty()) _state.value = _state.value.copy(amount = cur.dropLast(1))
    }

    fun selectCategory(cat: CategoryEntity) { _state.value = _state.value.copy(selectedCategory = cat) }
    fun onNoteChange(v: String) { _state.value = _state.value.copy(note = v) }
    fun onMerchantChange(v: String) { _state.value = _state.value.copy(merchant = v) }
    fun onDateChange(v: String) { _state.value = _state.value.copy(date = v) }

    fun addCategory(name: String, icon: String, color: String) {
        viewModelScope.launch {
            repo.saveCategory(
                CategoryEntity(
                    name = name, type = _state.value.type,
                    icon = icon, color = color,
                    sortOrder = _state.value.categories.size,
                    isPreset = 0, isActive = 1,
                )
            )
            reloadCategories()
        }
    }

    fun hideCategory(cat: CategoryEntity) {
        viewModelScope.launch {
            repo.updateCategory(cat.copy(isActive = 0))
            if (_state.value.selectedCategory?.id == cat.id) {
                _state.value = _state.value.copy(selectedCategory = null)
            }
            reloadCategories()
        }
    }

    fun save(onSuccess: () -> Unit) {
        val s = _state.value
        val amt = s.amount.toDoubleOrNull()
        if (amt == null || amt <= 0 || s.selectedCategory == null || s.selectedAccount == null) return

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true)
            val (tx, matches) = repo.createTransaction(
                amount = amt, type = s.type,
                categoryId = s.selectedCategory!!.id,
                accountId = s.selectedAccount!!.id,
                date = s.date, note = s.note.ifBlank { null },
                merchant = s.merchant.ifBlank { null },
            )

            if (matches.isNotEmpty()) {
                _state.value = _state.value.copy(saving = false, ruleToast = "已应用: ${matches.first().ruleName}")
                kotlinx.coroutines.delay(1500)
                _state.value = _state.value.copy(ruleToast = null)
            } else {
                _state.value = _state.value.copy(saving = false)
            }
            onSuccess()
        }
    }
}
