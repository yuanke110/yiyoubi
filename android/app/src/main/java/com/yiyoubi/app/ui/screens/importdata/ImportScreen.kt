package com.yiyoubi.app.ui.screens.importdata

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

class ImportViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    val accounts = MutableStateFlow<List<AccountEntity>>(emptyList())
    val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())

    private val _importResult = MutableStateFlow(ImportResultState())
    val importResult = _importResult.asStateFlow()

    init {
        viewModelScope.launch {
            accounts.value = repo.getAccounts()
            categories.value = repo.getCategories()
        }
    }

    fun importRows(rows: List<ImportRow>, accountId: Int, defaultCategoryId: Int?) {
        viewModelScope.launch {
            var success = 0
            val errors = mutableListOf<String>()
            val allCats = repo.getCategories()

            for ((i, row) in rows.withIndex()) {
                try {
                    var catId = defaultCategoryId ?: 0
                    if (catId == 0 && !row.categoryName.isNullOrBlank()) {
                        val matched = allCats.find { c ->
                            c.name.contains(row.categoryName!!, ignoreCase = true) ||
                            row.categoryName!!.contains(c.name, ignoreCase = true)
                        }
                        if (matched != null) catId = matched.id
                    }
                    if (catId == 0) {
                        val fallback = allCats.find { it.type == row.type && it.parentId == null }
                        if (fallback != null) catId = fallback.id
                    }
                    if (catId == 0) {
                        errors.add("第${i + 1}条无法确定分类: ${row.note ?: row.merchant ?: ""}")
                        continue
                    }

                    val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())
                    repo.createTransaction(
                        amount = row.amount, type = row.type, categoryId = catId,
                        accountId = accountId, date = row.date, note = row.note,
                        merchant = row.merchant,
                    )
                    success++
                } catch (e: Exception) {
                    errors.add("第${i + 1}条导入失败: ${e.message}")
                }
            }
            _importResult.value = ImportResultState(done = true, success = success, errors = errors)
        }
    }
}

data class ImportResultState(val done: Boolean = false, val success: Int = 0, val errors: List<String> = emptyList())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(db: AppDatabase, onBack: () -> Unit) {
    val vm = remember { ImportViewModel(db) }
    val accounts by vm.accounts.collectAsState()
    val categories by vm.categories.collectAsState()
    val importRes by vm.importResult.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0=upload, 1=preview, 2=done
    var fileName by remember { mutableStateOf("") }
    var rawRows by remember { mutableStateOf<List<List<String>>>(emptyList()) }
    var parseResult by remember { mutableStateOf<ParseResult?>(null) }
    var selectedAccountId by remember { mutableIntStateOf(0) }
    var defaultCatId by remember { mutableIntStateOf(0) }

    // Column mapping state
    var dateCol by remember { mutableIntStateOf(0) }
    var amountCol by remember { mutableIntStateOf(1) }
    var typeCol by remember { mutableIntStateOf(-1) }
    var merchantCol by remember { mutableIntStateOf(-1) }
    var noteCol by remember { mutableIntStateOf(-1) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val rows = withContext(Dispatchers.IO) {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    if (inputStream == null) return@withContext emptyList<List<String>>()
                    val text = inputStream.bufferedReader().use { it.readText() }
                    parseCSV(text)
                }
                if (rows.isEmpty()) { parseResult = ParseResult(errors = listOf("文件为空或无法读取")); step = 1; return@launch }
                val detected = detectFormat(rows)

                rawRows = rows
                fileName = uri.lastPathSegment ?: "file.csv"

                when (detected?.format) {
                    "wechat" -> { parseResult = parseWeChat(rows); step = 1 }
                    "alipay" -> { parseResult = parseAlipay(rows); step = 1 }
                    else -> step = 2 // manual mapping
                }
            } catch (e: Exception) {
                parseResult = ParseResult(errors = listOf("读取文件失败: ${e.message}"))
                step = 1
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("导入数据") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") } })
        }
    ) { padding ->
        when (step) {
            0 -> UploadStep(Modifier.padding(padding), fileName) { filePicker.launch(arrayOf("text/*", "*/*")) }
            2 -> MappingStep(Modifier.padding(padding), rawRows, dateCol, amountCol, typeCol, merchantCol, noteCol,
                onDateColChange = { dateCol = it }, onAmountColChange = { amountCol = it },
                onTypeColChange = { typeCol = it }, onMerchantColChange = { merchantCol = it },
                onNoteColChange = { noteCol = it },
                onApplyMapping = {
                    parseResult = parseGenericCSV(rawRows, dateCol, amountCol, typeCol.let { if (it >= 0) it else null },
                        merchantCol.let { if (it >= 0) it else null }, noteCol.let { if (it >= 0) it else null })
                    step = 1
                },
                onAutoWechat = {
                    parseResult = parseWeChat(rawRows)
                    if (parseResult?.rows?.isEmpty() == true) parseResult = null
                    step = 1
                },
                onAutoAlipay = {
                    parseResult = parseAlipay(rawRows)
                    if (parseResult?.rows?.isEmpty() == true) parseResult = null
                    step = 1
                },
            )
            1 -> PreviewStep(Modifier.padding(padding), parseResult, accounts, categories,
                selectedAccountId, defaultCatId,
                onAccountChange = { selectedAccountId = it },
                onCategoryChange = { defaultCatId = it },
                onImport = {
                    if (parseResult != null && selectedAccountId > 0) {
                        vm.importRows(parseResult!!.rows, selectedAccountId, defaultCatId.takeIf { it > 0 })
                    }
                },
                importResult = importRes,
                onReset = {
                    step = 0; fileName = ""; rawRows = emptyList(); parseResult = null
                    selectedAccountId = 0; defaultCatId = 0
                    dateCol = 0; amountCol = 1; typeCol = -1; merchantCol = -1; noteCol = -1
                },
            )
        }
    }
}

@Composable
private fun UploadStep(modifier: Modifier, fileName: String, onPickFile: () -> Unit) {
    Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(40.dp))
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(PrimaryBg), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.UploadFile, contentDescription = null, tint = Primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("上传账单文件", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text("支持 CSV 格式，自动识别微信/支付宝账单", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onPickFile, shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("选择文件")
        }
        if (fileName.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(fileName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.height(32.dp))
        // Help card
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
            Column(Modifier.padding(16.dp)) {
                Text("支持的文件格式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FormatHelpRow(Icons.Filled.Description, "微信账单 CSV", "交易时间, 交易类型, 交易对方, 商品, 金额(元)...", Income)
                Spacer(Modifier.height(6.dp))
                FormatHelpRow(Icons.Filled.Description, "支付宝账单 CSV", "交易时间, 交易类型, 交易对方, 商品说明, 金额...", Cyan)
                Spacer(Modifier.height(6.dp))
                FormatHelpRow(Icons.Filled.TableChart, "通用 CSV", "自定义列映射，支持任意格式", Amber)
            }
        }
    }
}

@Composable
private fun FormatHelpRow(icon: ImageVector, title: String, desc: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column { Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium); Text(desc, style = MaterialTheme.typography.bodySmall, color = TextTertiary, fontSize = 10.sp) }
    }
}

@Composable
private fun MappingStep(
    modifier: Modifier, rawRows: List<List<String>>,
    dateCol: Int, amountCol: Int, typeCol: Int, merchantCol: Int, noteCol: Int,
    onDateColChange: (Int) -> Unit, onAmountColChange: (Int) -> Unit,
    onTypeColChange: (Int) -> Unit, onMerchantColChange: (Int) -> Unit, onNoteColChange: (Int) -> Unit,
    onApplyMapping: () -> Unit, onAutoWechat: () -> Unit, onAutoAlipay: () -> Unit,
) {
    LazyColumn(modifier.padding(16.dp)) {
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Amber.copy(alpha = 0.08f))) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Amber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("无法自动识别格式", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Amber)
                        Text("请手动选择列对应关系，或选择预设格式", style = MaterialTheme.typography.bodySmall, color = Amber.copy(alpha = 0.7f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAutoWechat, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) { Text("微信格式解析", fontSize = 12.sp) }
                OutlinedButton(onClick = onAutoAlipay, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) { Text("支付宝格式解析", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(16.dp))
        }

        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column(Modifier.padding(16.dp)) {
                    Text("手动列映射", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    val dataCount = (rawRows.size - 1).coerceAtLeast(0)
                    val colCount = rawRows.firstOrNull()?.size ?: 0
                    Text("共 $dataCount 条数据，$colCount 列", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                    if (rawRows.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                            Column(Modifier.padding(8.dp)) {
                                Text("表头: ${rawRows[0].joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 10.sp)
                                if (rawRows.size > 1) Text("首行: ${rawRows[1].joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = TextTertiary, fontSize = 10.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    ColumnSelector("日期列", rawRows, dateCol, onDateColChange)
                    Spacer(Modifier.height(6.dp))
                    ColumnSelector("金额列", rawRows, amountCol, onAmountColChange)
                    Spacer(Modifier.height(6.dp))
                    ColumnSelector("收支类型列", rawRows, typeCol, onTypeColChange, includeNone = true)
                    Spacer(Modifier.height(6.dp))
                    ColumnSelector("商家列", rawRows, merchantCol, onMerchantColChange, includeNone = true)
                    Spacer(Modifier.height(6.dp))
                    ColumnSelector("备注列", rawRows, noteCol, onNoteColChange, includeNone = true)

                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onApplyMapping, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("应用映射并预览")
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnSelector(label: String, rawRows: List<List<String>>, selected: Int, onSelect: (Int) -> Unit, includeNone: Boolean = false) {
    val columns = rawRows.firstOrNull()?.mapIndexed { i, h -> i to (h.ifBlank { "列${i + 1}" }) } ?: emptyList()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(80.dp))
        var expanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(if (selected < 0) "不指定" else columns.getOrNull(selected)?.second ?: "列${selected + 1}", fontSize = 12.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                if (includeNone) DropdownMenuItem(text = { Text("不指定", fontSize = 12.sp) }, onClick = { onSelect(-1); expanded = false })
                columns.forEach { (idx, name) ->
                    DropdownMenuItem(text = { Text(name, fontSize = 12.sp) }, onClick = { onSelect(idx); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun PreviewStep(
    modifier: Modifier, parseResult: ParseResult?, accounts: List<AccountEntity>,
    categories: List<CategoryEntity>, selectedAccountId: Int, defaultCatId: Int,
    onAccountChange: (Int) -> Unit, onCategoryChange: (Int) -> Unit,
    onImport: () -> Unit, importResult: ImportResultState, onReset: () -> Unit,
) {
    val result = parseResult
    if (result == null) {
        // Show errors
        Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Expense, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(8.dp))
            Text("解析失败", style = MaterialTheme.typography.titleMedium)
            parseResult?.errors?.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onReset, shape = RoundedCornerShape(12.dp)) { Text("重新选择") }
        }
        return
    }

    if (importResult.done) {
        // Done step
        Column(modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(IncomeBg), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Income, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("导入完成", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("成功导入 ${importResult.success} 条账单", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            if (importResult.errors.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Amber.copy(alpha = 0.08f))) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${importResult.errors.size} 条导入失败", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Amber)
                        importResult.errors.take(5).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 10.sp) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("继续导入") }
                Button(onClick = onReset, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("完成") }
            }
        }
        return
    }

    LazyColumn(modifier.padding(16.dp)) {
        // Account & category selection
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column(Modifier.padding(16.dp)) {
                    Text("导入到账户", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    accounts.forEach { acc ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { onAccountChange(acc.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedAccountId == acc.id, onClick = { onAccountChange(acc.id) })
                            Spacer(Modifier.width(4.dp))
                            Text("${acc.name} (¥${fmt.format(acc.currentBalance)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("默认分类（未匹配到时使用）", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    val parentCats = categories.filter { it.parentId == null && it.isActive == 1 }
                    var catExpanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { catExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                if (defaultCatId <= 0) "自动匹配"
                                else categories.find { it.id == defaultCatId }?.name ?: "自动匹配",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            DropdownMenuItem(text = { Text("自动匹配") }, onClick = { onCategoryChange(0); catExpanded = false })
                            parentCats.forEach { cat ->
                                DropdownMenuItem(text = { Text(cat.name) }, onClick = { onCategoryChange(cat.id); catExpanded = false })
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Preview table header
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("预览（共 ${result.rows.size} 条）", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (result.detectedFormat != null) {
                            val tag = when (result.detectedFormat) { "wechat" -> "微信"; "alipay" -> "支付宝"; else -> "CSV" }
                            Text(tag, style = MaterialTheme.typography.labelSmall, color = Primary)
                        }
                    }
                    // Table header
                    Row(Modifier.fillMaxWidth().background(CardLight).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text("日期", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1.5f))
                        Text("类型", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f))
                        Text("金额", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        Text("商家", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1.5f))
                    }
                }
            }
        }

        // Preview rows
        items(result.rows.take(50)) { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(row.date, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.5f))
                Text(if (row.type == "expense") "支出" else "收入", style = MaterialTheme.typography.bodySmall,
                    color = if (row.type == "expense") Expense else Income, modifier = Modifier.weight(1f))
                Text("¥${fmt.format(row.amount)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                Text(row.merchant ?: "-", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1.5f), maxLines = 1)
            }
        }

        if (result.rows.size > 50) {
            item { Text("仅显示前 50 条，共 ${result.rows.size} 条", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), textAlign = TextAlign.Center) }
        }

        // Errors
        if (result.errors.isNotEmpty()) {
            item {
                Card(Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = ExpenseBg)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${result.errors.size} 条解析警告", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Expense)
                        result.errors.take(3).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 10.sp) }
                    }
                }
            }
        }

        // Import button
        item {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onImport, enabled = selectedAccountId > 0,
                modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("导入 ${result.rows.size} 条账单")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
