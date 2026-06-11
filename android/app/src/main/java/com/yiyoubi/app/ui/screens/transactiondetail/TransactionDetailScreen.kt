package com.yiyoubi.app.ui.screens.transactiondetail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

data class TxDetailUiState(
    val loading: Boolean = true,
    val tx: TransactionWithDetails? = null,
)

class TransactionDetailViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(TxDetailUiState())
    val state = _state.asStateFlow()

    fun load(id: Int) { viewModelScope.launch { _state.value = TxDetailUiState(loading = false, tx = repo.getTransactionById(id)) } }

    fun update(id: Int, amount: Double, type: String, categoryId: Int, accountId: Int, date: String, note: String, merchant: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.updateTransaction(id, amount = amount, type = type, categoryId = categoryId, accountId = accountId, date = date, note = note.ifBlank { null }, merchant = merchant.ifBlank { null })
            _state.value = _state.value.copy(tx = repo.getTransactionById(id))
            onDone()
        }
    }

    fun delete(id: Int, onDone: () -> Unit) { viewModelScope.launch { repo.deleteTransaction(id); onDone() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(db: AppDatabase, id: Int, navController: NavController) {
    val vm = remember { TransactionDetailViewModel(db) }
    val state by vm.state.collectAsState()

    // Get categories and accounts for edit modal
    val repo = remember { LocalRepository(db) }
    var categories by remember { mutableStateOf<List<CategoryEntity>>(emptyList()) }
    var accounts by remember { mutableStateOf<List<AccountEntity>>(emptyList()) }

    LaunchedEffect(id) {
        vm.load(id)
        categories = repo.getCategories()
        accounts = repo.getAccounts()
    }

    // Edit modal state
    var showEdit by remember { mutableStateOf(false) }
    var editType by remember { mutableStateOf("expense") }
    var editAmount by remember { mutableStateOf("") }
    var editCategoryId by remember { mutableIntStateOf(0) }
    var editAccountId by remember { mutableIntStateOf(0) }
    var editDate by remember { mutableStateOf("") }
    var editNote by remember { mutableStateOf("") }
    var editMerchant by remember { mutableStateOf("") }

    val tx = state.tx

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("账单详情") },
            navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } },
            actions = {
                IconButton(onClick = {
                    tx?.let {
                        editType = it.type; editAmount = String.format("%.2f", it.amount)
                        editCategoryId = it.categoryId; editAccountId = it.accountId
                        editDate = it.date; editNote = it.note ?: ""; editMerchant = it.merchant ?: ""
                        showEdit = true
                    }
                }) { Icon(Icons.Filled.Edit, "编辑") }
                IconButton(onClick = { tx?.let { vm.delete(it.id) { navController.popBackStack() } } }) { Icon(Icons.Filled.Delete, "删除", tint = Expense) }
            },
            colors = TopAppBarDefaults.topAppBarColors(),
        )

        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        tx?.let {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (tx.type == "expense") Expense else Income)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (tx.type == "expense") "支出" else "收入", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("¥${fmt.format(tx.amount)}", color = Color.White, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Spacer(Modifier.height(16.dp))

                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(16.dp)) {
                        DetailRow("分类", tx.categoryName ?: "未分类")
                        DetailRow("账户", tx.accountName ?: "-")
                        DetailRow("日期", tx.date)
                        if (!tx.note.isNullOrBlank()) DetailRow("备注", tx.note)
                        if (!tx.merchant.isNullOrBlank()) DetailRow("商家", tx.merchant)
                        if (!tx.tags.isNullOrBlank()) DetailRow("标签", tx.tags)
                        if (tx.createdAt != null) DetailRow("创建时间", tx.createdAt)
                    }
                }
            }
        }
    }

    // Edit modal
    if (showEdit) {
        Dialog(onDismissRequest = { showEdit = false }) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("编辑账单", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showEdit = false }) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = TextSecondary) }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Type toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = editType == "expense", onClick = { editType = "expense" }, label = { Text("支出") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ExpenseBg, selectedLabelColor = Expense))
                        FilterChip(selected = editType == "income", onClick = { editType = "income" }, label = { Text("收入") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = IncomeBg, selectedLabelColor = Income))
                    }

                    Spacer(Modifier.height(12.dp))

                    // Amount
                    Text("金额", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = editAmount, onValueChange = { editAmount = it },
                        placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(12.dp))

                    // Category
                    Text("分类", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    var catExpanded by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { catExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                            Text(categories.find { it.id == editCategoryId }?.name ?: "选择分类", modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            categories.filter { it.type == editType || it.type == "both" }.forEach { cat ->
                                DropdownMenuItem(text = { Text(cat.name) }, onClick = { editCategoryId = cat.id; catExpanded = false })
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Account
                    Text("账户", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    var accExpanded by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { accExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                            Text(accounts.find { it.id == editAccountId }?.name ?: "选择账户", modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                            accounts.forEach { acc ->
                                DropdownMenuItem(text = { Text(acc.name) }, onClick = { editAccountId = acc.id; accExpanded = false })
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Date
                    Text("日期", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = editDate, onValueChange = { editDate = it },
                        placeholder = { Text("yyyy-MM-dd") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(12.dp))

                    // Note
                    Text("备注", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = editNote, onValueChange = { editNote = it },
                        placeholder = { Text("备注") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(12.dp))

                    // Merchant (only for expense)
                    if (editType == "expense") {
                        Text("商家", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(value = editMerchant, onValueChange = { editMerchant = it },
                            placeholder = { Text("消费场所") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp))

                        Spacer(Modifier.height(12.dp))
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(onClick = {
                        val amt = editAmount.toDoubleOrNull()
                        if (amt != null && amt > 0 && editCategoryId > 0 && editAccountId > 0) {
                            vm.update(id, amt, editType, editCategoryId, editAccountId, editDate, editNote, editMerchant) { showEdit = false }
                        }
                    }, enabled = editAmount.toDoubleOrNull() != null && editAmount.toDouble() > 0 && editCategoryId > 0 && editAccountId > 0,
                        modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("保存修改", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.width(60.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
