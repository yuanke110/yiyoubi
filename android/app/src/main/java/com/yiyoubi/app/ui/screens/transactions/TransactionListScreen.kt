package com.yiyoubi.app.ui.screens.transactions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.navigation.Screen
import com.yiyoubi.app.ui.screens.home.TransactionRow
import com.yiyoubi.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TxListUiState(
    val loading: Boolean = true,
    val transactions: List<TransactionWithDetails> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val searchQuery: String = "",
    val filterType: String = "all",
    val filterAccountId: Int? = null,
    val showFilter: Boolean = false,
)

class TransactionListViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(TxListUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val txs = repo.getAllTransactionsWithDetails()
            val accs = repo.getAccounts()
            _state.value = _state.value.copy(loading = false, transactions = txs, accounts = accs)
        }
    }

    fun onSearchChange(q: String) { _state.value = _state.value.copy(searchQuery = q) }
    fun setFilterType(t: String) { _state.value = _state.value.copy(filterType = t) }
    fun setFilterAccount(id: Int?) { _state.value = _state.value.copy(filterAccountId = id) }
    fun toggleFilter() { _state.value = _state.value.copy(showFilter = !_state.value.showFilter) }

    val filteredTransactions: List<TransactionWithDetails>
        get() {
            val s = _state.value
            return s.transactions.filter { tx ->
                (s.filterType == "all" || tx.type == s.filterType) &&
                (s.filterAccountId == null || tx.accountId == s.filterAccountId) &&
                (s.searchQuery.isBlank() ||
                    (tx.note?.contains(s.searchQuery, ignoreCase = true) == true) ||
                    (tx.merchant?.contains(s.searchQuery, ignoreCase = true) == true) ||
                    tx.amount.toString().contains(s.searchQuery))
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(db: AppDatabase, navController: NavController) {
    val vm = remember { TransactionListViewModel(db) }
    val state by vm.state.collectAsState()
    val filtered = remember(state.transactions, state.searchQuery, state.filterType, state.filterAccountId) {
        vm.filteredTransactions
    }

    // Group by date
    val grouped = remember(filtered) {
        filtered.groupBy { it.date }.entries.sortedByDescending { it.key }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("账单列表") },
            navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
            actions = {
                IconButton(onClick = { vm.toggleFilter() }) {
                    Icon(Icons.Filled.FilterList, contentDescription = "筛选",
                        tint = if (state.showFilter) Primary else TextSecondary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(),
        )

        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        // Search bar
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { vm.onSearchChange(it) },
            placeholder = { Text("搜索备注、金额、商家...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { vm.onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "清除", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(),
        )

        // Filter bar
        if (state.showFilter) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("all" to "全部", "expense" to "支出", "income" to "收入").forEach { (key, label) ->
                        FilterChip(
                            selected = state.filterType == key,
                            onClick = { vm.setFilterType(key) },
                            label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (key == "expense") ExpenseBg else if (key == "income") IncomeBg else PrimaryBg,
                                selectedLabelColor = if (key == "expense") Expense else if (key == "income") Income else Primary,
                            ),
                        )
                    }
                }
                if (state.accounts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.filterAccountId == null,
                            onClick = { vm.setFilterAccount(null) },
                            label = { Text("全部账户", style = MaterialTheme.typography.bodySmall) },
                        )
                        state.accounts.forEach { acc ->
                            FilterChip(
                                selected = state.filterAccountId == acc.id,
                                onClick = { vm.setFilterAccount(if (state.filterAccountId == acc.id) null else acc.id) },
                                label = { Text(acc.name, style = MaterialTheme.typography.bodySmall) },
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (grouped.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.SearchOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextTertiary)
                            Spacer(Modifier.height(8.dp))
                            Text("没有找到匹配的记录", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        }
                    }
                }
            }
            grouped.forEach { (date, txs) ->
                item {
                    Text(date, style = MaterialTheme.typography.bodySmall, color = TextSecondary,
                        fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 8.dp))
                }
                items(txs, key = { it.id }) { tx ->
                    TransactionRow(tx, onClick = { navController.navigate(Screen.TransactionDetail.create(tx.id)) })
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
