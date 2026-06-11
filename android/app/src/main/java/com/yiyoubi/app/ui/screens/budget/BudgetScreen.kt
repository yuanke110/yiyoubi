package com.yiyoubi.app.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

data class BudgetUiState(
    val loading: Boolean = true,
    val budgets: List<BudgetWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val monthExpenseTotal: Double = 0.0,
    val monthExpenseByCat: Map<Int, Double> = emptyMap(),
    val periodFilter: String = "monthly",
    val currentMonth: String = SimpleDateFormat("yyyy-MM", Locale.CHINA).format(Date()),
)

class BudgetViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(BudgetUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val s = _state.value
            val budgets = repo.getBudgets(s.periodFilter)
            val cats = repo.getCategories()
            val allTx = repo.getAllTransactionsWithDetails().filter { it.date.startsWith(s.currentMonth) && it.type == "expense" }
            val total = allTx.sumOf { it.amount }
            val byCat = allTx.groupBy { it.categoryId }.mapValues { (_, txs) -> txs.sumOf { it.amount } }
            _state.value = s.copy(loading = false, budgets = budgets, categories = cats,
                monthExpenseTotal = total, monthExpenseByCat = byCat)
        }
    }

    fun setPeriod(p: String) { _state.value = _state.value.copy(periodFilter = p); load() }

    fun prevMonth() {
        val (y, m) = _state.value.currentMonth.split("-").map { it.toInt() }
        val d = Calendar.getInstance().apply { set(y, m - 2, 1) }
        _state.value = _state.value.copy(currentMonth = String.format("%04d-%02d", d.get(Calendar.YEAR), d.get(Calendar.MONTH) + 1))
        load()
    }

    fun nextMonth() {
        val (y, m) = _state.value.currentMonth.split("-").map { it.toInt() }
        val d = Calendar.getInstance().apply { set(y, m, 1) }
        _state.value = _state.value.copy(currentMonth = String.format("%04d-%02d", d.get(Calendar.YEAR), d.get(Calendar.MONTH) + 1))
        load()
    }

    fun saveBudget(b: BudgetEntity, isEdit: Boolean) {
        viewModelScope.launch {
            if (isEdit) repo.updateBudget(b) else repo.saveBudget(b)
            load()
        }
    }

    fun deleteBudget(id: Int) {
        viewModelScope.launch {
            val b = repo.getBudgetById(id) ?: return@launch
            repo.deleteBudget(b)
            load()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(db: AppDatabase, navController: NavController) {
    val vm = remember { BudgetViewModel(db) }
    val state by vm.state.collectAsState()

    // Dialog state
    var showDialog by remember { mutableStateOf(false) }
    var editId by remember { mutableIntStateOf(0) }
    var formType by remember { mutableStateOf("total") }
    var formCategoryId by remember { mutableIntStateOf(0) }
    var formAmount by remember { mutableStateOf("") }
    var formPeriod by remember { mutableStateOf("monthly") }
    var formAlerts by remember { mutableStateOf(true) }
    // Delete confirmation
    var deleteConfirmId by remember { mutableIntStateOf(0) }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                Text("预算管理", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }

        // Period tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("monthly" to "月度", "weekly" to "周度", "yearly" to "年度").forEach { (key, label) ->
                    FilterChip(selected = state.periodFilter == key, onClick = { vm.setPeriod(key) }, label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBg, selectedLabelColor = Primary))
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Month navigation
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.prevMonth() }) { Icon(Icons.Filled.ChevronLeft, contentDescription = "上个月", tint = TextSecondary) }
                    Spacer(Modifier.weight(1f))
                    Text(state.currentMonth, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { vm.nextMonth() }) { Icon(Icons.Filled.ChevronRight, contentDescription = "下个月", tint = TextSecondary) }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Budget overview
        item {
            val totalBudget = state.budgets.filter { it.type == "total" }.sumOf { it.amount }
            val spent = state.monthExpenseTotal
            val progress = if (totalBudget > 0) (spent / totalBudget).coerceIn(0.0, 1.0) else 0.0
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Expense)) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("本月预算概览", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("总支出", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text("¥${fmt.format(spent)}", color = Color.White, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("总预算", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text("¥${fmt.format(totalBudget)}", color = Color.White, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    if (totalBudget > 0) {
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.25f))) {
                            Box(Modifier.fillMaxWidth(fraction = progress.toFloat()).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Budget list
        if (state.budgets.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextTertiary)
                        Spacer(Modifier.height(8.dp))
                        Text("暂无预算", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("点击下方按钮添加预算", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                }
            }
        }

        items(state.budgets) { budget ->
            val spent = if (budget.type == "total") state.monthExpenseTotal else (state.monthExpenseByCat[budget.categoryId] ?: 0.0)
            val isOver = spent > budget.amount
            val progress = if (budget.amount > 0) (spent / budget.amount).coerceIn(0.0, 1.0) else 0.0
            val progColor = if (isOver) Expense else if (progress > 0.8) Amber else Primary

            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val catName = budget.categoryName
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(
                            (state.categories.find { it.id == budget.categoryId }?.color
                                ?.let { try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { Primary } } ?: Primary).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Sell, contentDescription = null, tint = if (catName != null) Primary else TextTertiary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(catName ?: "总预算", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("已花 ¥${fmt.format(spent)} / ¥${fmt.format(budget.amount)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        if (isOver) Icon(Icons.Filled.Warning, contentDescription = "超支", tint = Expense, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(TextTertiary.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxWidth(fraction = progress.toFloat()).height(6.dp).clip(RoundedCornerShape(3.dp)).background(progColor))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (budget.alerts == 0) {
                            Text("不提醒", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(when (budget.period) { "weekly" -> "周度"; "yearly" -> "年度"; else -> "月度" },
                            style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            formType = budget.type; formCategoryId = budget.categoryId ?: 0
                            formAmount = String.format("%.2f", budget.amount)
                            formPeriod = budget.period; formAlerts = budget.alerts == 1
                            editId = budget.id; showDialog = true
                        }) { Text("编辑", style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = {
                            if (deleteConfirmId == budget.id) {
                                vm.deleteBudget(budget.id); deleteConfirmId = 0
                            } else { deleteConfirmId = budget.id }
                        }) {
                            Text(if (deleteConfirmId == budget.id) "确认删除" else "删除",
                                style = MaterialTheme.typography.bodySmall, color = if (deleteConfirmId == budget.id) Expense else TextSecondary)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }

        // Add button
        item {
            OutlinedButton(onClick = {
                formType = "total"; formCategoryId = 0; formAmount = ""
                formPeriod = state.periodFilter; formAlerts = true; editId = 0; showDialog = true
            }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加预算")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Add/Edit dialog
    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (editId > 0) "编辑预算" else "添加预算", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showDialog = false }) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = TextSecondary) }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Type selection
                    Text("预算类型", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = formType == "total", onClick = { formType = "total"; formCategoryId = 0 }, label = { Text("总预算") })
                        FilterChip(selected = formType == "category", onClick = { formType = "category" }, label = { Text("分类预算") })
                    }

                    if (formType == "category") {
                        Spacer(Modifier.height(12.dp))
                        Text("选择分类", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        var catExpanded by remember { mutableStateOf(false) }
                        Box(Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { catExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text(state.categories.find { it.id == formCategoryId }?.name ?: "选择支出分类",
                                    modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                                state.categories.filter { it.type == "expense" && it.parentId == null && it.isActive == 1 }.forEach { cat ->
                                    DropdownMenuItem(text = { Text(cat.name) }, onClick = { formCategoryId = cat.id; catExpanded = false })
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Amount
                    Text("预算金额", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = formAmount, onValueChange = { formAmount = it },
                        placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(12.dp))

                    // Period
                    Text("预算周期", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("monthly" to "月度", "weekly" to "周度", "yearly" to "年度").forEach { (key, label) ->
                            FilterChip(selected = formPeriod == key, onClick = { formPeriod = key }, label = { Text(label) })
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Alerts toggle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("超支提醒", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = formAlerts, onCheckedChange = { formAlerts = it })
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(onClick = {
                        val amt = formAmount.toDoubleOrNull()
                        if (amt != null && amt > 0 && (formType != "category" || formCategoryId > 0)) {
                            vm.saveBudget(BudgetEntity(
                                id = editId, type = formType, categoryId = formCategoryId.takeIf { it > 0 },
                                amount = amt, period = formPeriod, startDate = "${state.currentMonth}-01", alerts = if (formAlerts) 1 else 0,
                            ), editId > 0)
                            showDialog = false
                        }
                    }, enabled = formAmount.toDoubleOrNull() != null && formAmount.toDouble() > 0 && (formType != "category" || formCategoryId > 0),
                        modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (editId > 0) "保存修改" else "添加预算", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
