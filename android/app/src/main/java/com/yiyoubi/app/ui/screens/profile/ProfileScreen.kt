package com.yiyoubi.app.ui.screens.profile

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.navigation.Screen
import com.yiyoubi.app.ui.theme.*
import com.yiyoubi.app.ui.util.accountIconList
import com.yiyoubi.app.ui.util.catIconList
import com.yiyoubi.app.ui.util.colorOptions
import com.yiyoubi.app.ui.util.parseColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.StateFlow

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

private data class AccTypeOption(val value: String, val label: String, val icon: ImageVector, val desc: String)

private val accountTypes = listOf(
    AccTypeOption("cash", "现金", Icons.Filled.AccountBalance, "实体现金"),
    AccTypeOption("debit", "储蓄卡", Icons.Filled.CreditCard, "银行借记卡"),
    AccTypeOption("credit", "信用卡", Icons.Filled.CreditScore, "银行信用卡"),
    AccTypeOption("ewallet", "电子钱包", Icons.Filled.Smartphone, "微信/支付宝等"),
    AccTypeOption("virtual", "虚拟资产", Icons.Filled.CardGiftcard, "储值卡/礼品卡"),
    AccTypeOption("investment", "投资账户", Icons.Filled.TrendingUp, "理财/基金"),
)

class ProfileViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val accounts = _accounts.asStateFlow()
    private val _categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
    val categories = _categories.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _accounts.value = repo.getAccounts()
            _categories.value = repo.getCategories()
        }
    }

    fun addAccount(acc: AccountEntity) {
        viewModelScope.launch { repo.saveAccount(acc); load() }
    }
    fun editAccount(acc: AccountEntity) {
        viewModelScope.launch { repo.updateAccount(acc); load() }
    }
    fun deleteAccount(acc: AccountEntity) {
        viewModelScope.launch { repo.deleteAccount(acc); load() }
    }

    fun addCategory(cat: CategoryEntity) {
        viewModelScope.launch { repo.saveCategory(cat); load() }
    }
    fun editCategory(cat: CategoryEntity) {
        viewModelScope.launch { repo.updateCategory(cat); load() }
    }
    fun deleteCategory(cat: CategoryEntity) {
        viewModelScope.launch { repo.deleteCategory(cat); load() }
    }
}

@Composable
fun ProfileScreen(db: AppDatabase, navController: NavController, darkMode: Boolean = false, onDarkModeChange: (Boolean) -> Unit = {}) {
    val vm = remember { ProfileViewModel(db) }
    val accounts by vm.accounts.collectAsState()
    val categories by vm.categories.collectAsState()
    var section by remember { mutableStateOf("main") }

    when (section) {
        "accounts" -> AccountManagementSection(accounts, vm, onBack = { section = "main" })
        "categories" -> CategoryManagementSection(categories, vm, onBack = { section = "main" })
        else -> ProfileMainSection(db, accounts, categories, vm, navController, darkMode, onDarkModeChange, onNavigate = { section = it })
    }
}

// ────────────── Main Menu ──────────────
@Composable
private fun ProfileMainSection(
    db: AppDatabase, accounts: List<AccountEntity>, categories: List<CategoryEntity>, vm: ProfileViewModel,
    navController: NavController, darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit,
    onNavigate: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Text("我的", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))
        }

        // User card
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Primary)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("本地记账", color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Text("数据完全存储在本地", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Menu items
        item { ProfileMenuItem(Icons.Filled.AccountBalance, "账户管理", Cyan, "${accounts.size}个账户", onClick = { onNavigate("accounts") }) }
        item { ProfileMenuItem(Icons.Filled.Folder, "分类管理", Amber, "自定义分类", onClick = { onNavigate("categories") }) }
        item { ProfileMenuItem(Icons.Filled.Receipt, "账单列表", Primary) { navController.navigate(Screen.TransactionList.route) } }
        item { ProfileMenuItem(Icons.Filled.AccountBalanceWallet, "预算管理", Cyan) { navController.navigate(Screen.Budget.route) } }
        item { ProfileMenuItem(Icons.Filled.Psychology, "智能规则", Violet) { navController.navigate(Screen.SmartRules.route) } }
        item { ProfileMenuItem(Icons.Filled.Savings, "储蓄目标", Rose) { navController.navigate(Screen.Savings.route) } }

        // Data management
        item {
            Spacer(Modifier.height(8.dp))
            ProfileMenuItem(Icons.Filled.FileUpload, "导入数据", Income) { navController.navigate(Screen.Import.route) }
        }
        item {
            ProfileMenuItem(Icons.Filled.FileDownload, "导出数据", Cyan) {
                scope.launch {
                    val repo = LocalRepository(db)
                    val allTx = repo.getAllTransactions()
                    val allCats = repo.getCategories()
                    if (allTx.isEmpty()) return@launch

                    val sb = StringBuilder()
                    sb.appendLine("\"日期\",\"类型\",\"金额\",\"分类\",\"账户\",\"商家\",\"备注\"")
                    for (tx in allTx) {
                        val catName = allCats.find { it.id == tx.categoryId }?.name ?: "未分类"
                        val accName = accounts.find { it.id == tx.accountId }?.name ?: "未知账户"
                        sb.appendLine("\"${tx.date}\",\"${if (tx.type == "expense") "支出" else "收入"}\",\"${tx.amount}\",\"$catName\",\"$accName\",\"${tx.merchant ?: ""}\",\"${tx.note ?: ""}\"")
                    }
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(android.content.Intent.EXTRA_TEXT, sb.toString())
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "账单导出_${SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date())}.csv")
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "导出账单"))
                }
            }
        }

        // Dark mode toggle
        item {
            Spacer(Modifier.height(4.dp))
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onDarkModeChange(!darkMode) },
                shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(TextSecondary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(if (darkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("深色模式", style = MaterialTheme.typography.bodyLarge)
                        Text(if (darkMode) "已开启" else "已关闭", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("数据完全存储在本地，无需网络", style = MaterialTheme.typography.bodySmall, color = TextTertiary,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProfileMenuItem(icon: ImageVector, label: String, color: Color, desc: String? = null, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                if (desc != null) Text(desc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

// ────────────── Account Management ──────────────
@Composable
private fun AccountManagementSection(accounts: List<AccountEntity>, vm: ProfileViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var showForm by remember { mutableStateOf(false) }
    var editingId by remember { mutableIntStateOf(-1) }

    // Form state
    var accName by remember { mutableStateOf("") }
    var accType by remember { mutableStateOf("debit") }
    var accInstitution by remember { mutableStateOf("") }
    var accLastFour by remember { mutableStateOf("") }
    var accBalance by remember { mutableStateOf("") }
    var accColor by remember { mutableStateOf("#3b82f6") }
    var accIcon by remember { mutableStateOf(0) }
    var accIncludeTotal by remember { mutableStateOf(true) }

    fun openNew() {
        editingId = -1; accName = ""; accType = "debit"; accInstitution = ""
        accLastFour = ""; accBalance = ""; accColor = "#3b82f6"; accIcon = 0; accIncludeTotal = true
        showForm = true
    }

    fun openEdit(acc: AccountEntity) {
        editingId = acc.id; accName = acc.name; accType = acc.type; accInstitution = acc.institution ?: ""
        accLastFour = acc.lastFour ?: ""; accBalance = acc.initialBalance.toBigDecimal().stripTrailingZeros().toPlainString()
        accColor = acc.color ?: "#3b82f6"; accIcon = accountIconList.indexOfFirst { it.name.equals(acc.icon, ignoreCase = true) }.coerceAtLeast(0)
        accIncludeTotal = acc.includeInTotal == 1
        showForm = true
    }

    Column(Modifier.fillMaxSize()) {
        // Top bar
        Surface(shadowElevation = 1.dp, color = CardLight) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                Spacer(Modifier.width(4.dp))
                Text("账户管理", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${accounts.size}个账户", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Total summary card
        val totalAssets = accounts.filter { it.includeInTotal == 1 && it.isLiability == 0 }.sumOf { it.currentBalance }
        val totalLiabilities = accounts.filter { it.includeInTotal == 1 && it.isLiability == 1 }.sumOf { it.currentBalance }

        Card(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Primary)) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("总资产", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    Text("¥${fmt.format(totalAssets)}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("负债", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    Text("¥${fmt.format(totalLiabilities)}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("净资产", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    Text("¥${fmt.format(totalAssets - totalLiabilities)}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Account list
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            items(accounts, key = { it.id }) { acc ->
                val typeLabel = accountTypes.find { it.value == acc.type }?.label ?: acc.type
                val iconIdx = accountIconList.indexOfFirst { it.name.equals(acc.icon, ignoreCase = true) }.coerceAtLeast(0)
                val color = parseColor(acc.color)
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(accountIconList[iconIdx], contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(6.dp))
                                    Text(typeLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    if (acc.isLiability == 1) {
                                        Spacer(Modifier.width(4.dp))
                                        Text("负债", style = MaterialTheme.typography.labelSmall, color = Expense)
                                    }
                                }
                                Text(buildString {
                                    if (!acc.institution.isNullOrBlank()) append(acc.institution)
                                    if (!acc.lastFour.isNullOrBlank()) { if (isNotEmpty()) append(" · "); append("尾号${acc.lastFour}") }
                                    if (acc.includeInTotal == 0) { if (isNotEmpty()) append(" · "); append("不计入总资产") }
                                }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Text("¥${fmt.format(acc.currentBalance)}", style = MaterialTheme.typography.titleSmall,
                                color = if (acc.currentBalance < 0) Expense else TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openEdit(acc) }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)) { Text("编辑", fontSize = 12.sp) }
                            OutlinedButton(onClick = {
                                scope.launch { vm.deleteAccount(acc) }
                            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Expense)) { Text("删除", fontSize = 12.sp, color = Expense) }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { openNew() }, modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp), border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加账户")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Add/Edit dialog
    if (showForm) {
        AccountFormDialog(
            isEdit = editingId > 0,
            name = accName, onNameChange = { accName = it },
            type = accType, onTypeChange = { accType = it },
            institution = accInstitution, onInstitutionChange = { accInstitution = it },
            lastFour = accLastFour, onLastFourChange = { accLastFour = it },
            balance = accBalance, onBalanceChange = { accBalance = it },
            color = accColor, onColorChange = { accColor = it },
            iconIdx = accIcon, onIconChange = { accIcon = it },
            includeTotal = accIncludeTotal, onIncludeTotalChange = { accIncludeTotal = it },
            onConfirm = {
                val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())
                val b = accBalance.toDoubleOrNull() ?: 0.0
                val isLiability = if (accType == "credit") 1 else 0
                val entity = AccountEntity(
                    id = if (editingId > 0) editingId else 0,
                    name = accName.trim(),
                    type = accType,
                    institution = accInstitution.trim().ifBlank { null },
                    lastFour = accLastFour.trim().ifBlank { null },
                    initialBalance = b, currentBalance = b,
                    isLiability = isLiability,
                    includeInTotal = if (accIncludeTotal) 1 else 0,
                    icon = accountIconList[accIcon].name,
                    color = accColor,
                    sortOrder = accounts.size,
                )
                if (editingId > 0) vm.editAccount(entity) else vm.addAccount(entity)
                showForm = false
            },
            onDismiss = { showForm = false },
        )
    }
}

@Composable
private fun AccountFormDialog(
    isEdit: Boolean, name: String, onNameChange: (String) -> Unit,
    type: String, onTypeChange: (String) -> Unit,
    institution: String, onInstitutionChange: (String) -> Unit,
    lastFour: String, onLastFourChange: (String) -> Unit,
    balance: String, onBalanceChange: (String) -> Unit,
    color: String, onColorChange: (String) -> Unit,
    iconIdx: Int, onIconChange: (Int) -> Unit,
    includeTotal: Boolean, onIncludeTotalChange: (Boolean) -> Unit,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text(if (isEdit) "编辑账户" else "添加账户", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                // Type selector
                Text("账户类型", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    accountTypes.chunked(3).forEach { row ->
                        Column {
                            row.forEach { t ->
                                val selected = type == t.value
                                Surface(
                                    modifier = Modifier.padding(2.dp).clickable { onTypeChange(t.value) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) PrimaryBg else CardLight,
                                    border = if (selected) ButtonDefaults.outlinedButtonBorder else null,
                                ) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(t.icon, contentDescription = null, tint = if (selected) Primary else TextSecondary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(t.label, style = MaterialTheme.typography.labelSmall, color = if (selected) Primary else TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("账户名称") },
                    placeholder = { Text("如：工资卡") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp))

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = institution, onValueChange = onInstitutionChange,
                        label = { Text("所属机构") }, placeholder = { Text("招商银行") },
                        singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(value = lastFour, onValueChange = { if (it.length <= 4) onLastFourChange(it) },
                        label = { Text("尾号") }, placeholder = { Text("8888") },
                        singleLine = true, modifier = Modifier.width(100.dp), shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = balance, onValueChange = onBalanceChange,
                    label = { Text("初始余额") }, placeholder = { Text("0.00") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    prefix = { Text("¥") })

                Spacer(Modifier.height(12.dp))
                Text("颜色", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    colorOptions.forEach { c ->
                        val isSel = color == c
                        Box(Modifier.size(28.dp).clip(CircleShape).background(parseColor(c))
                            .border(if (isSel) 2.dp else 0.dp, if (isSel) Color.DarkGray else Color.Transparent, CircleShape)
                            .clickable { onColorChange(c) })
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("图标", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accountIconList.forEachIndexed { i, ic ->
                        val isSel = iconIdx == i
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                            .background(if (isSel) Primary else CardLight)
                            .border(if (isSel) 0.dp else 0.5.dp, Border, RoundedCornerShape(8.dp))
                            .clickable { onIconChange(i) },
                            contentAlignment = Alignment.Center) {
                            Icon(ic, contentDescription = null, tint = if (isSel) Color.White else TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeTotal, onCheckedChange = onIncludeTotalChange)
                    Spacer(Modifier.width(4.dp))
                    Text("计入总资产", style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("取消") }
                    Button(onClick = onConfirm, enabled = name.isNotBlank(), modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)) { Text(if (isEdit) "保存" else "添加") }
                }
            }
        }
    }
}

// ────────────── Category Management ──────────────
@Composable
private fun CategoryManagementSection(categories: List<CategoryEntity>, vm: ProfileViewModel, onBack: () -> Unit) {
    var catType by remember { mutableStateOf("expense") }
    var showForm by remember { mutableStateOf(false) }
    var editingCatId by remember { mutableIntStateOf(-1) }
    var showHidden by remember { mutableStateOf(false) }

    var catName by remember { mutableStateOf("") }
    var catIcon by remember { mutableStateOf("ellipsis") }
    var catColor by remember { mutableStateOf("#f59e0b") }

    val parentCats = categories.filter { it.parentId == null && it.type == catType && it.isActive == 1 }
        .sortedBy { it.sortOrder }
    val hiddenPresets = categories.filter { it.parentId == null && it.type == catType && it.isPreset == 1 && it.isActive == 0 }

    fun openNew() {
        editingCatId = -1; catName = ""; catIcon = "ellipsis"; catColor = "#f59e0b"; showForm = true
    }
    fun openEdit(cat: CategoryEntity) {
        editingCatId = cat.id; catName = cat.name; catIcon = cat.icon ?: "ellipsis"
        catColor = cat.color ?: "#f59e0b"; showForm = true
    }

    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        Surface(shadowElevation = 1.dp, color = CardLight) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                Spacer(Modifier.width(4.dp))
                Text("分类管理", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("${parentCats.size}个分类", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        // Type tabs
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = catType == "expense", onClick = { catType = "expense" },
                label = { Text("支出分类") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ExpenseBg, selectedLabelColor = Expense))
            FilterChip(selected = catType == "income", onClick = { catType = "income" },
                label = { Text("收入分类") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = IncomeBg, selectedLabelColor = Income))
        }

        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            items(parentCats, key = { it.id }) { cat ->
                val color = parseColor(cat.color)
                val iconDef = catIconList.find { it.name == cat.icon }
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(iconDef?.icon ?: Icons.Filled.MoreHoriz, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                val subcats = categories.filter { it.parentId == cat.id && it.isActive == 1 }
                                if (subcats.isNotEmpty()) {
                                    Text(subcats.joinToString(" · ") { it.name }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openEdit(cat) }, modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)) { Text("编辑", fontSize = 12.sp) }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    if (cat.isPreset == 1) {
                                        vm.editCategory(cat.copy(isActive = 0))
                                    } else {
                                        vm.deleteCategory(cat)
                                    }
                                }
                            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Expense)) {
                                Text(if (cat.isPreset == 1) "隐藏" else "删除", fontSize = 12.sp, color = Expense)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { openNew() }, modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp), border = ButtonDefaults.outlinedButtonBorder.copy(width = 2.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("添加分类")
                }
                Spacer(Modifier.height(8.dp))
            }

            // Hidden presets
            if (hiddenPresets.isNotEmpty()) {
                item {
                    TextButton(onClick = { showHidden = !showHidden }) {
                        Icon(if (showHidden) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("已隐藏 ${hiddenPresets.size} 个预设分类", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (showHidden) {
                    items(hiddenPresets, key = { "h_${it.id}" }) { cat ->
                        val color = parseColor(cat.color)
                        val iconDef = catIconList.find { it.name == cat.icon }
                        Card(Modifier.fillMaxWidth().padding(vertical = 2.dp), shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = CardLight)) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                    Icon(iconDef?.icon ?: Icons.Filled.MoreHoriz, contentDescription = null, tint = color.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(cat.name, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                                TextButton(onClick = { scope.launch { vm.editCategory(cat.copy(isActive = 1)) } }) {
                                    Text("恢复", color = Primary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // Add/Edit dialog
    if (showForm) {
        CategoryFormDialog(
            isEdit = editingCatId > 0,
            name = catName, onNameChange = { catName = it },
            icon = catIcon, onIconChange = { catIcon = it },
            color = catColor, onColorChange = { catColor = it },
            onConfirm = {
                val entity = CategoryEntity(
                    id = if (editingCatId > 0) editingCatId else 0,
                    name = catName.trim(),
                    type = catType,
                    icon = catIcon,
                    color = catColor,
                    sortOrder = parentCats.size,
                    isPreset = 0,
                    isActive = 1,
                )
                if (editingCatId > 0) vm.editCategory(entity) else vm.addCategory(entity)
                showForm = false
            },
            onDismiss = { showForm = false },
        )
    }
}

@Composable
private fun CategoryFormDialog(
    isEdit: Boolean, name: String, onNameChange: (String) -> Unit,
    icon: String, onIconChange: (String) -> Unit,
    color: String, onColorChange: (String) -> Unit,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                Text(if (isEdit) "编辑分类" else "添加分类", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(value = name, onValueChange = onNameChange, label = { Text("分类名称") },
                    placeholder = { Text("如：餐饮") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp))

                Spacer(Modifier.height(12.dp))
                Text("选择图标", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(160.dp)) {
                    items(catIconList) { def ->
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
                    Button(onClick = onConfirm, enabled = name.isNotBlank(), modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)) { Text(if (isEdit) "保存" else "添加") }
                }
            }
        }
    }
}
