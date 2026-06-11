package com.yiyoubi.app.ui.screens.smartrules

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import com.yiyoubi.app.data.local.AccountEntity
import com.yiyoubi.app.data.local.AppDatabase
import com.yiyoubi.app.data.local.CategoryEntity
import com.yiyoubi.app.data.local.SmartRuleEntity
import com.yiyoubi.app.ui.theme.*
import org.json.JSONArray
import org.json.JSONObject

private val fieldLabels = mapOf("note" to "备注", "amount" to "金额", "merchant" to "商家", "category" to "分类", "timeRange" to "时间范围")
private val operatorLabels = mapOf("contains" to "包含", "equals" to "等于", "gt" to "大于", "lt" to "小于", "between" to "区间", "regex" to "正则匹配")
private val actionFieldLabels = mapOf("categoryId" to "分类", "tags" to "标签", "accountId" to "账户", "note" to "备注")
private val operationLabels = mapOf("set" to "设为", "append" to "追加")

@Composable
fun SmartRulesScreen(db: AppDatabase, navController: NavController) {
    val vm = remember { SmartRulesViewModel(db) }
    val state by vm.state.collectAsState()

    // Dialog state
    var showDialog by remember { mutableStateOf(false) }
    var editId by remember { mutableIntStateOf(0) }
    var editName by remember { mutableStateOf("") }
    var editEnabled by remember { mutableStateOf(true) }
    var editPriority by remember { mutableIntStateOf(1) }
    var editMatchLogic by remember { mutableStateOf("or") }
    var editConditions by remember { mutableStateOf(listOf(ConditionDef())) }
    var editActions by remember { mutableStateOf(listOf(ActionDef())) }
    var deleteConfirmId by remember { mutableIntStateOf(0) }

    fun openAdd() {
        editId = 0; editName = ""; editEnabled = true; editPriority = 1; editMatchLogic = "or"
        editConditions = listOf(ConditionDef()); editActions = listOf(ActionDef())
        showDialog = true
    }

    fun openEdit(rule: SmartRuleEntity) {
        editId = rule.id; editName = rule.name; editEnabled = rule.enabled == 1; editPriority = rule.priority
        val trimmed = rule.conditions.trim()
        if (trimmed.startsWith("{")) {
            try {
                val obj = JSONObject(trimmed)
                editMatchLogic = obj.optString("logic", "or")
                val arr = obj.optJSONArray("items") ?: JSONArray()
                editConditions = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i); ConditionDef(o.optString("field"), o.optString("operator"), o.optString("value"))
                }
            } catch (_: Exception) { editMatchLogic = "or"; editConditions = listOf(ConditionDef()) }
        } else {
            editMatchLogic = "or"
            editConditions = try {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).map { i -> val o = arr.getJSONObject(i); ConditionDef(o.optString("field"), o.optString("operator"), o.optString("value")) }
            } catch (_: Exception) { listOf(ConditionDef()) }
        }
        editActions = try {
            val arr = JSONArray(rule.actions)
            (0 until arr.length()).map { i -> val o = arr.getJSONObject(i); ActionDef(o.optString("field"), o.optString("operation"), o.optString("value")) }
        } catch (_: Exception) { listOf(ActionDef()) }
        showDialog = true
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
                Text("智能规则", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${state.rules.size}条", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
        }

        // Info card
        item {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Cyan)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("自动归类，省心记账", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text("设置规则后，新增记账时系统会自动匹配并执行对应操作", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (state.rules.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextTertiary)
                        Spacer(Modifier.height(8.dp))
                        Text("暂无智能规则", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("点击下方按钮创建第一条规则", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                }
            }
        }

        items(state.rules.sortedBy { it.priority }) { rule ->
            val conditions = try {
                val arr = JSONArray(rule.conditions); (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i); "${fieldLabels[o.optString("field")] ?: o.optString("field")} ${operatorLabels[o.optString("operator")] ?: o.optString("operator")} \"${o.optString("value")}\""
                }
            } catch (_: Exception) { emptyList() }
            val actions = try {
                val arr = JSONArray(rule.actions); (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i); "${actionFieldLabels[o.optString("field")] ?: o.optString("field")} → ${o.optString("value")}"
                }
            } catch (_: Exception) { emptyList() }

            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = if (rule.enabled == 1) CardLight else CardLight.copy(alpha = 0.6f))) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(rule.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(6.dp))
                                Text("P${rule.priority}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                        }
                        Switch(checked = rule.enabled == 1, onCheckedChange = { vm.toggleRule(rule.id) })
                    }
                    // Condition chips
                    if (conditions.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            conditions.take(3).forEach { cond ->
                                Text(cond, style = MaterialTheme.typography.bodySmall, color = Cyan,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Cyan.copy(alpha = 0.1f)).padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            if (conditions.size > 3) Text("+${conditions.size - 3}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        }
                    }
                    // Action chips
                    if (actions.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            actions.take(3).forEach { act ->
                                Text(act, style = MaterialTheme.typography.bodySmall, color = Amber,
                                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Amber.copy(alpha = 0.1f)).padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            if (actions.size > 3) Text("+${actions.size - 3}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        }
                    }
                    // Footer
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("命中 ${rule.hitCount} 次", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        if (rule.lastHitAt != null) {
                            Spacer(Modifier.width(8.dp))
                            Text("最近 ${rule.lastHitAt.take(10)}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { openEdit(rule) }) { Text("编辑", style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = {
                            if (deleteConfirmId == rule.id) { vm.deleteRule(rule.id); deleteConfirmId = 0 }
                            else { deleteConfirmId = rule.id }
                        }) {
                            Text(if (deleteConfirmId == rule.id) "确认删除" else "删除",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (deleteConfirmId == rule.id) Expense else TextSecondary)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }

        // Add button
        item {
            OutlinedButton(onClick = { openAdd() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("添加规则")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Add/Edit rule dialog
    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (editId > 0) "编辑规则" else "新建规则", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showDialog = false }) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = TextSecondary) }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Name
                    Text("规则名称", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = editName, onValueChange = { editName = it },
                        placeholder = { Text("如：餐饮消费自动归类") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(12.dp))

                    // Priority + Enabled
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("优先级", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(value = editPriority.toString(), onValueChange = { editPriority = it.toIntOrNull()?.coerceAtLeast(1) ?: 1 },
                                singleLine = true, modifier = Modifier.width(80.dp), shape = RoundedCornerShape(10.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("启用", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.width(4.dp))
                            Switch(checked = editEnabled, onCheckedChange = { editEnabled = it })
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Conditions
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("触发条件", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editConditions = editConditions + ConditionDef() }) { Text("+ 添加条件", style = MaterialTheme.typography.bodySmall) }
                    }
                    // AND/OR toggle
                    if (editConditions.size > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("匹配逻辑：", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            Spacer(Modifier.width(6.dp))
                            FilterChip(selected = editMatchLogic == "or", onClick = { editMatchLogic = "or" },
                                label = { Text("满足任一") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryBg, selectedLabelColor = Primary))
                            Spacer(Modifier.width(6.dp))
                            FilterChip(selected = editMatchLogic == "and", onClick = { editMatchLogic = "and" },
                                label = { Text("满足全部") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cyan.copy(alpha = 0.12f), selectedLabelColor = Cyan))
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    editConditions.forEachIndexed { i, cond ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                            Column(Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("条件 ${i + 1}", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f))
                                    if (editConditions.size > 1) {
                                        IconButton(onClick = { editConditions = editConditions.toMutableList().apply { removeAt(i) } }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "删除", tint = Expense, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    var expanded by remember { mutableStateOf(false) }
                                    Box(Modifier.weight(1f)) {
                                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(fieldLabels[cond.field] ?: cond.field, style = MaterialTheme.typography.bodySmall)
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                            fieldLabels.forEach { (k, v) -> DropdownMenuItem(text = { Text(v) }, onClick = {
                                                editConditions = editConditions.toMutableList().apply { set(i, get(i).copy(field = k)) }; expanded = false }) }
                                        }
                                    }
                                    var opExpanded by remember { mutableStateOf(false) }
                                    Box(Modifier.weight(1f)) {
                                        OutlinedButton(onClick = { opExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(operatorLabels[cond.operator] ?: cond.operator, style = MaterialTheme.typography.bodySmall)
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = opExpanded, onDismissRequest = { opExpanded = false }) {
                                            operatorLabels.forEach { (k, v) -> DropdownMenuItem(text = { Text(v) }, onClick = {
                                                editConditions = editConditions.toMutableList().apply { set(i, get(i).copy(operator = k)) }; opExpanded = false }) }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(value = cond.value, onValueChange = {
                                    editConditions = editConditions.toMutableList().apply { set(i, get(i).copy(value = it)) } },
                                    placeholder = { Text(if (cond.field == "amount") "输入金额" else "输入关键词") },
                                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Actions
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("执行动作", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editActions = editActions + ActionDef() }) { Text("+ 添加动作", style = MaterialTheme.typography.bodySmall) }
                    }
                    editActions.forEachIndexed { i, act ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                            Column(Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("动作 ${i + 1}", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f))
                                    if (editActions.size > 1) {
                                        IconButton(onClick = { editActions = editActions.toMutableList().apply { removeAt(i) } }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Filled.Close, contentDescription = "删除", tint = Expense, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    var fExpanded by remember { mutableStateOf(false) }
                                    Box(Modifier.weight(1f)) {
                                        OutlinedButton(onClick = { fExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(actionFieldLabels[act.field] ?: act.field, style = MaterialTheme.typography.bodySmall)
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = fExpanded, onDismissRequest = { fExpanded = false }) {
                                            actionFieldLabels.forEach { (k, v) -> DropdownMenuItem(text = { Text(v) }, onClick = {
                                                editActions = editActions.toMutableList().apply { set(i, get(i).copy(field = k)) }; fExpanded = false }) }
                                        }
                                    }
                                    var opExpanded by remember { mutableStateOf(false) }
                                    Box(Modifier.weight(1f)) {
                                        OutlinedButton(onClick = { opExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(operationLabels[act.operation] ?: act.operation, style = MaterialTheme.typography.bodySmall)
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = opExpanded, onDismissRequest = { opExpanded = false }) {
                                            operationLabels.forEach { (k, v) -> DropdownMenuItem(text = { Text(v) }, onClick = {
                                                editActions = editActions.toMutableList().apply { set(i, get(i).copy(operation = k)) }; opExpanded = false }) }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                if (act.field == "categoryId") {
                                    var catExpanded by remember { mutableStateOf(false) }
                                    Box(Modifier.fillMaxWidth()) {
                                        val catName = state.categories.find { it.id.toString() == act.value }?.name
                                            ?: if (act.value.isNotBlank()) act.value else "选择分类"
                                        OutlinedButton(onClick = { catExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(catName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                                            state.categories.forEach { c ->
                                                DropdownMenuItem(text = { Text("${c.name} (ID: ${c.id})", style = MaterialTheme.typography.bodySmall) },
                                                    onClick = { editActions = editActions.toMutableList().apply { set(i, get(i).copy(value = c.id.toString())) }; catExpanded = false })
                                            }
                                        }
                                    }
                                } else if (act.field == "accountId") {
                                    var accExpanded by remember { mutableStateOf(false) }
                                    Box(Modifier.fillMaxWidth()) {
                                        val accName = state.accounts.find { it.id.toString() == act.value }?.name
                                            ?: if (act.value.isNotBlank()) act.value else "选择账户"
                                        OutlinedButton(onClick = { accExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                            Text(accName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                                            state.accounts.forEach { a ->
                                                DropdownMenuItem(text = { Text("${a.name} (ID: ${a.id})", style = MaterialTheme.typography.bodySmall) },
                                                    onClick = { editActions = editActions.toMutableList().apply { set(i, get(i).copy(value = a.id.toString())) }; accExpanded = false })
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(value = act.value, onValueChange = {
                                        editActions = editActions.toMutableList().apply { set(i, get(i).copy(value = it)) } },
                                        placeholder = { Text(if (act.field == "tags") "用逗号分隔多个标签" else "输入内容") },
                                        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(onClick = {
                        if (editName.isNotBlank() && editConditions.any { it.value.isNotBlank() } && editActions.any { it.value.isNotBlank() }) {
                            vm.saveRule(editId, editName.trim(), editEnabled, editPriority, editMatchLogic,
                                editConditions.filter { it.value.isNotBlank() }, editActions.filter { it.value.isNotBlank() })
                            showDialog = false
                        }
                    }, enabled = editName.isNotBlank() && editConditions.any { it.value.isNotBlank() } && editActions.any { it.value.isNotBlank() },
                        modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (editId > 0) "保存修改" else "创建规则", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
