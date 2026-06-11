package com.yiyoubi.app.ui.screens.savings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.navigation.NavController
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.theme.*
import com.yiyoubi.app.ui.util.colorOptions
import com.yiyoubi.app.ui.util.parseColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONObject

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

data class AutoSaveRule(
    val frequency: String = "monthly", // "weekly" or "monthly"
    val amount: Double = 0.0,
    val targetAccountId: Int = 0,
    val nextRunDate: String = "",
) {
    fun toJson(): String = JSONObject().apply {
        put("frequency", frequency)
        put("amount", amount)
        put("targetAccountId", targetAccountId)
        put("nextRunDate", nextRunDate)
    }.toString()

    companion object {
        fun fromJson(json: String?): AutoSaveRule? {
            if (json.isNullOrBlank()) return null
            return try {
                val o = JSONObject(json)
                AutoSaveRule(
                    frequency = o.optString("frequency", "monthly"),
                    amount = o.optDouble("amount", 0.0),
                    targetAccountId = o.optInt("targetAccountId", 0),
                    nextRunDate = o.optString("nextRunDate", ""),
                )
            } catch (_: Exception) { null }
        }
    }
}

private data class IconDef(val name: String, val icon: ImageVector)

private val iconList = listOf(
    IconDef("utensils", Icons.Filled.Restaurant),
    IconDef("shopping-bag", Icons.Filled.ShoppingBag),
    IconDef("car", Icons.Filled.DirectionsCar),
    IconDef("home", Icons.Filled.Home),
    IconDef("heart-pulse", Icons.Filled.Favorite),
    IconDef("book-open", Icons.Filled.Book),
    IconDef("coffee", Icons.Filled.Coffee),
    IconDef("cake-slice", Icons.Filled.Cake),
    IconDef("plane", Icons.Filled.Flight),
    IconDef("camera", Icons.Filled.CameraAlt),
    IconDef("headphones", Icons.Filled.Headphones),
    IconDef("gamepad-2", Icons.Filled.VideogameAsset),
    IconDef("trophy", Icons.Filled.EmojiEvents),
    IconDef("gift", Icons.Filled.CardGiftcard),
    IconDef("laptop", Icons.Filled.Computer),
    IconDef("smartphone", Icons.Filled.Smartphone),
    IconDef("tv", Icons.Filled.Tv),
    IconDef("music", Icons.Filled.MusicNote),
    IconDef("dumbbell", Icons.Filled.FitnessCenter),
    IconDef("shirt", Icons.Filled.Checkroom),
    IconDef("gem", Icons.Filled.Diamond),
    IconDef("trending-up", Icons.AutoMirrored.Filled.ShowChart),
    IconDef("wallet", Icons.Filled.AccountBalanceWallet),
    IconDef("piggy-bank", Icons.Filled.Savings),
    IconDef("briefcase", Icons.Filled.Work),
    IconDef("store", Icons.Filled.Store),
    IconDef("public", Icons.Filled.Public),
    IconDef("lightbulb", Icons.Filled.Lightbulb),
    IconDef("crown", Icons.Filled.WorkspacePremium),
    IconDef("receipt", Icons.Filled.Receipt),
)

class SavingsViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(SavingsUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = SavingsUiState(loading = false, goals = repo.getSavingsGoals(), accounts = repo.getAccounts())
        }
    }

    fun addGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { repo.saveSavingsGoal(goal); load() }
    }

    fun editGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { repo.updateSavingsGoal(goal); load() }
    }

    fun deleteGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { repo.deleteSavingsGoal(goal); load() }
    }
}

data class SavingsUiState(
    val loading: Boolean = true,
    val goals: List<SavingsGoalEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
)

@Composable
fun SavingsScreen(db: AppDatabase, navController: NavController) {
    val vm = remember { SavingsViewModel(db) }
    val state by vm.state.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var editingId by remember { mutableIntStateOf(-1) }

    // Form state
    var goalName by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("") }
    var goalCurrent by remember { mutableStateOf("") }
    var goalIcon by remember { mutableStateOf("piggy-bank") }
    var goalColor by remember { mutableStateOf("#06b6d4") }
    var goalDeadline by remember { mutableStateOf("") }
    var goalAutoSave by remember { mutableStateOf(false) }
    var goalAutoFreq by remember { mutableStateOf("monthly") }
    var goalAutoAmount by remember { mutableStateOf("") }
    var goalAutoAccountId by remember { mutableStateOf(0) }

    fun openNew() {
        editingId = -1; goalName = ""; goalTarget = ""; goalCurrent = ""
        goalIcon = "piggy-bank"; goalColor = "#06b6d4"; goalDeadline = ""
        goalAutoSave = false; goalAutoFreq = "monthly"; goalAutoAmount = ""; goalAutoAccountId = 0
        showForm = true
    }

    fun openEdit(g: SavingsGoalEntity) {
        editingId = g.id
        goalName = g.name
        goalTarget = g.targetAmount.toBigDecimal().stripTrailingZeros().toPlainString()
        goalCurrent = g.currentAmount.toBigDecimal().stripTrailingZeros().toPlainString()
        goalIcon = g.icon ?: "piggy-bank"
        goalColor = g.color ?: "#06b6d4"
        goalDeadline = g.deadline ?: ""
        val rule = AutoSaveRule.fromJson(g.autoSaveRule)
        goalAutoSave = rule != null
        goalAutoFreq = rule?.frequency ?: "monthly"
        goalAutoAmount = if (rule != null) rule.amount.toBigDecimal().stripTrailingZeros().toPlainString() else ""
        goalAutoAccountId = rule?.targetAccountId ?: state.accounts.firstOrNull()?.id ?: 0
        showForm = true
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item { Spacer(Modifier.height(16.dp)) }

        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                Text("储蓄目标", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${state.goals.size}个目标", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
        }

        // Summary card
        val activeGoals = state.goals.filter { it.status == "active" }
        val completed = state.goals.filter { it.status == "completed" }
        if (state.goals.isNotEmpty()) {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Primary)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("进行中", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text("${activeGoals.size}", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("已完成", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text("${completed.size}", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("目标总额", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text("¥${fmt.format(activeGoals.sumOf { it.targetAmount })}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        if (state.goals.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 60.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Savings, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextTertiary)
                        Spacer(Modifier.height(8.dp))
                        Text("暂无储蓄目标", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    }
                }
            }
        }

        items(state.goals, key = { it.id }) { goal ->
            val color = parseColor(goal.color)
            val iconDef = iconList.find { it.name == goal.icon }
            val progress = (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
            val isCompleted = goal.status == "completed"

            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Icon(iconDef?.icon ?: Icons.Filled.Savings, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                if (isCompleted) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("已完成", style = MaterialTheme.typography.labelSmall, color = Income)
                                }
                            }
                            Text("¥${fmt.format(goal.currentAmount)} / ¥${fmt.format(goal.targetAmount)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (!goal.deadline.isNullOrBlank() && !isCompleted) {
                                Text("截止 $goalDeadline", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                            AutoSaveRule.fromJson(goal.autoSaveRule)?.let { rule ->
                                if (rule.amount > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Savings, null, tint = Primary, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (rule.frequency == "monthly") "每月自动存 ¥${fmt.format(rule.amount)}" else "每周自动存 ¥${fmt.format(rule.amount)}",
                                            style = MaterialTheme.typography.bodySmall, color = Primary,
                                        )
                                    }
                                }
                            }
                        }
                        if (!isCompleted) {
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = Primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!isCompleted) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)), color = color, trackColor = color.copy(alpha = 0.15f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { openEdit(goal) }, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)) { Text("编辑", fontSize = 12.sp) }
                        OutlinedButton(onClick = { vm.deleteGoal(goal) }, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Expense)) { Text("删除", fontSize = 12.sp, color = Expense) }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { openNew() }, modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp), border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(width = 2.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("新建储蓄目标")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Add/Edit dialog
    if (showForm) {
        GoalFormDialog(
            isEdit = editingId > 0,
            name = goalName, onNameChange = { goalName = it },
            target = goalTarget, onTargetChange = { goalTarget = it },
            current = goalCurrent, onCurrentChange = { goalCurrent = it },
            icon = goalIcon, onIconChange = { goalIcon = it },
            color = goalColor, onColorChange = { goalColor = it },
            deadline = goalDeadline, onDeadlineChange = { goalDeadline = it },
            accounts = state.accounts,
            autoSave = goalAutoSave, onAutoSaveChange = { goalAutoSave = it },
            autoFreq = goalAutoFreq, onAutoFreqChange = { goalAutoFreq = it },
            autoAmount = goalAutoAmount, onAutoAmountChange = { goalAutoAmount = it },
            autoAccountId = goalAutoAccountId, onAutoAccountIdChange = { goalAutoAccountId = it },
            onConfirm = {
                val autoRule = if (goalAutoSave) {
                    AutoSaveRule(
                        frequency = goalAutoFreq,
                        amount = goalAutoAmount.toDoubleOrNull() ?: 0.0,
                        targetAccountId = goalAutoAccountId,
                        nextRunDate = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date()),
                    ).toJson()
                } else null
                val entity = SavingsGoalEntity(
                    id = if (editingId > 0) editingId else 0,
                    name = goalName.trim(),
                    targetAmount = goalTarget.toDoubleOrNull() ?: 0.0,
                    currentAmount = goalCurrent.toDoubleOrNull() ?: 0.0,
                    icon = goalIcon,
                    color = goalColor,
                    deadline = goalDeadline.ifBlank { null },
                    autoSaveRule = autoRule,
                    status = "active",
                )
                if (editingId > 0) vm.editGoal(entity) else vm.addGoal(entity)
                showForm = false
            },
            onDismiss = { showForm = false },
        )
    }
}

@Composable
private fun GoalFormDialog(
    isEdit: Boolean, name: String, onNameChange: (String) -> Unit,
    target: String, onTargetChange: (String) -> Unit,
    current: String, onCurrentChange: (String) -> Unit,
    icon: String, onIconChange: (String) -> Unit,
    color: String, onColorChange: (String) -> Unit,
    deadline: String, onDeadlineChange: (String) -> Unit,
    accounts: List<AccountEntity>,
    autoSave: Boolean, onAutoSaveChange: (Boolean) -> Unit,
    autoFreq: String, onAutoFreqChange: (String) -> Unit,
    autoAmount: String, onAutoAmountChange: (String) -> Unit,
    autoAccountId: Int, onAutoAccountIdChange: (Int) -> Unit,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text(if (isEdit) "编辑储蓄目标" else "新建储蓄目标", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("目标名称") },
                    placeholder = { Text("如：日本旅行") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp))

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = target, onValueChange = onTargetChange, label = { Text("目标金额") },
                    placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    prefix = { Text("¥") })

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = current, onValueChange = onCurrentChange, label = { Text("已存金额") },
                    placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    prefix = { Text("¥") })

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = deadline, onValueChange = onDeadlineChange, label = { Text("截止日期（可选）") },
                    placeholder = { Text("选择日期") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

                // Auto-save toggle
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Savings, null, tint = Primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("自动储蓄", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Switch(checked = autoSave, onCheckedChange = onAutoSaveChange, colors = SwitchDefaults.colors(checkedTrackColor = Primary))
                }

                if (autoSave) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("monthly" to "每月", "weekly" to "每周").forEach { (k, v) ->
                            FilterChip(selected = autoFreq == k, onClick = { onAutoFreqChange(k) }, label = { Text(v) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBg, selectedLabelColor = Primary))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = autoAmount, onValueChange = onAutoAmountChange, label = { Text("存入金额") },
                        placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        prefix = { Text("¥") })

                    if (accounts.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("存入账户", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        var accExpanded by remember { mutableStateOf(false) }
                        Box(Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { accExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                                Text(accounts.find { it.id == autoAccountId }?.name ?: "请选择", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                                accounts.forEach { acc ->
                                    DropdownMenuItem(text = { Text(acc.name) }, onClick = { onAutoAccountIdChange(acc.id); accExpanded = false })
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("选择图标", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(140.dp)) {
                    items(iconList) { def ->
                        val isSel = icon == def.name
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) Primary else CardLight)
                            .border(if (isSel) 0.dp else 0.5.dp, Border, RoundedCornerShape(8.dp))
                            .clickable { onIconChange(def.name) },
                            contentAlignment = Alignment.Center) {
                            Icon(def.icon, contentDescription = null, tint = if (isSel) Color.White else TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("选择颜色", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    colorOptions.forEach { c ->
                        val isSel = color == c
                        Box(Modifier.size(28.dp).clip(CircleShape).background(parseColor(c))
                            .border(if (isSel) 2.dp else 0.dp, if (isSel) Color.DarkGray else Color.Transparent, CircleShape)
                            .clickable { onColorChange(c) })
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("取消") }
                    Button(onClick = onConfirm, enabled = name.isNotBlank() && target.toDoubleOrNull()?.let { it > 0 } == true,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text(if (isEdit) "保存" else "创建") }
                }
            }
        }
    }
}
