package com.yiyoubi.app.ui.screens.record

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.yiyoubi.app.data.local.AppDatabase
import com.yiyoubi.app.data.local.CategoryEntity
import com.yiyoubi.app.ui.util.CatIconDef
import com.yiyoubi.app.ui.util.catIconList
import com.yiyoubi.app.ui.util.colorOptions
import com.yiyoubi.app.ui.theme.*

private fun getCatIcon(iconName: String?): ImageVector =
    catIconList.find { it.name == iconName }?.icon ?: Icons.Filled.Circle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(db: AppDatabase, onBack: (() -> Unit)? = null, onSuccess: () -> Unit, onNavigateToAi: () -> Unit = {}) {
    val vm = remember { RecordViewModel(db) }
    val state by vm.state.collectAsState()

    LaunchedEffect(state.ruleToast) {
        if (state.ruleToast != null) {
            kotlinx.coroutines.delay(1500)
            onSuccess()
        }
    }

    // Add category dialog state
    var showAddCatDialog by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newCatIcon by remember { mutableStateOf("ellipsis") }
    var newCatColor by remember { mutableStateOf("#f59e0b") }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))

        // Back button + Title
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            }
            Text("记账", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))

        // Type toggle
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FilterChip(selected = state.type == "expense", onClick = { vm.setType("expense") }, label = { Text("支出") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ExpenseBg, selectedLabelColor = Expense))
            Spacer(Modifier.width(12.dp))
            FilterChip(selected = state.type == "income", onClick = { vm.setType("income") }, label = { Text("收入") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = IncomeBg, selectedLabelColor = Income))
        }

        Spacer(Modifier.height(12.dp))

        // Amount display
        Text("¥ ${state.amount.ifEmpty { "0.00" }}",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = TextPrimary)

        Spacer(Modifier.height(8.dp))

        // Quick amount presets
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("10", "20", "50", "100", "200", "500").forEach { preset ->
                val selected = state.amount == preset
                OutlinedButton(
                    onClick = { vm.setAmount(preset) },
                    modifier = Modifier.weight(1f).height(34.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, if (selected) Primary else Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (selected) Primary else TextSecondary),
                ) { Text(preset, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Category header row
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("分类", style = MaterialTheme.typography.labelLarge, color = TextSecondary, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.toggleEditingCategories() }) {
                Text(if (state.editingCategories) "完成" else "管理",
                    style = MaterialTheme.typography.bodySmall, color = if (state.editingCategories) Primary else TextSecondary)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Category grid
        LazyVerticalGrid(columns = GridCells.Fixed(5), modifier = Modifier.height(200.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.categories + null) { item ->
                if (item == null) {
                    // Add button
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                            .border(1.dp, TextTertiary.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .clickable { showAddCatDialog = true; newCatName = ""; newCatIcon = "ellipsis"; newCatColor = "#f59e0b" }
                            .padding(6.dp)) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(CardLight), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Add, contentDescription = "添加分类", tint = TextTertiary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(2.dp))
                        Text("添加", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                } else {
                    val cat = item
                    val selected = state.selectedCategory?.id == cat.id
                    val catColor = cat.color?.let { try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { Primary } } ?: Primary
                    Box {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected && !state.editingCategories) PrimaryBg else CardLight)
                                .clickable(enabled = !state.editingCategories) { vm.selectCategory(cat) }
                                .padding(6.dp)) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(catColor.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(getCatIcon(cat.icon), contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(cat.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // Delete overlay in editing mode
                        if (state.editingCategories) {
                            Box(Modifier.matchParentSize()) {
                                IconButton(onClick = { vm.hideCategory(cat) },
                                    modifier = Modifier.size(20.dp).align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp)
                                        .clip(CircleShape).background(Expense)) {
                                    Icon(Icons.Filled.Close, contentDescription = "删除", tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Note + more button
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = state.note, onValueChange = { vm.onNoteChange(it) },
                placeholder = { Text("添加备注...") }, singleLine = true, modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(), shape = RoundedCornerShape(10.dp))
            TextButton(onClick = { vm.toggleForm() }) {
                Text(if (state.showForm) "收起" else "更多",
                    color = if (state.showForm) Primary else TextSecondary,
                    style = MaterialTheme.typography.bodySmall)
            }
        }

        // Expandable form
        if (state.showForm) {
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Account selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("账户", Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        var expanded by remember { mutableStateOf(false) }
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) {
                                Text(state.selectedAccount?.name ?: "选择账户", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                state.accounts.forEach { acc ->
                                    DropdownMenuItem(text = { Text(acc.name, style = MaterialTheme.typography.bodySmall) },
                                        onClick = { vm.selectAccount(acc); expanded = false })
                                }
                            }
                        }
                    }

                    // Merchant
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("商家", Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        OutlinedTextField(value = state.merchant, onValueChange = { vm.onMerchantChange(it) },
                            placeholder = { Text("消费场所") }, singleLine = true, modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(), shape = RoundedCornerShape(8.dp))
                    }

                    // Date
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("日期", Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        OutlinedTextField(value = state.date, onValueChange = { vm.onDateChange(it) },
                            placeholder = { Text("日期") }, singleLine = true, modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(), shape = RoundedCornerShape(8.dp))
                    }
                }
            }
        }

        // AI quick entry card
        Card(
            Modifier.fillMaxWidth().clickable { onNavigateToAi() },
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryBg),
        ) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, null, tint = Primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("试试 AI 智能记账 — 一句话完成记账", Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall, color = Primary)
                Icon(Icons.Filled.ArrowForward, null, tint = Primary, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(Modifier.height(8.dp))

        // Numeric keypad
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in listOf(listOf("1","2","3"), listOf("4","5","6"), listOf("7","8","9"), listOf(".","0",""))) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (k in row) {
                        if (k == "") Spacer(Modifier.height(48.dp))
                        else Button(onClick = { vm.onAmountChar(k) }, modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = CardLight, contentColor = TextPrimary)) {
                            Text(k, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Action buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.amount.isNotEmpty()) {
                OutlinedButton(onClick = { vm.setAmount("") }, modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)) {
                    Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("清除", style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(onClick = { vm.deleteLastChar() }, modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(10.dp)) { Text("退格") }
            val valid = state.amount.toDoubleOrNull() != null && state.amount.toDouble() > 0 && state.selectedCategory != null
            Button(onClick = { vm.save(onSuccess) }, modifier = Modifier.weight(2f).height(44.dp), enabled = valid && !state.saving,
                shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                if (state.saving) CircularProgressIndicator(Modifier.size(18.dp), color = CardLight, strokeWidth = 2.dp)
                else Text("确认记账", fontWeight = FontWeight.SemiBold)
            }
        }

        // Rule toast
        state.ruleToast?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = Cyan.copy(alpha = 0.1f))) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = Cyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp)); Text(msg, style = MaterialTheme.typography.bodySmall, color = Cyan)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // Add category dialog
    if (showAddCatDialog) {
        Dialog(onDismissRequest = { showAddCatDialog = false }) {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("添加分类", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showAddCatDialog = false }) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = TextSecondary) }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Category name
                    Text("分类名称", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(value = newCatName, onValueChange = { newCatName = it },
                        placeholder = { Text("输入分类名称...") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp))

                    Spacer(Modifier.height(16.dp))

                    // Icon grid
                    Text("选择图标", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    val iconRows = catIconList.chunked(7)
                    iconRows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { def ->
                                val isSelected = newCatIcon == def.name
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Primary else Color.Transparent)
                                    .clickable { newCatIcon = def.name },
                                    contentAlignment = Alignment.Center) {
                                    Icon(def.icon, contentDescription = null, modifier = Modifier.size(20.dp),
                                        tint = if (isSelected) Color.White else TextPrimary)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    Spacer(Modifier.height(16.dp))

                    // Color picker
                    Text("选择颜色", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        colorOptions.forEach { hex ->
                            val c = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Primary }
                            val isSelected = newCatColor == hex
                            Box(Modifier.size(32.dp).clip(CircleShape).background(c)
                                .then(if (isSelected) Modifier.border(2.dp, TextPrimary, CircleShape) else Modifier)
                                .clickable { newCatColor = hex })
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    Button(onClick = {
                        if (newCatName.isNotBlank()) {
                            vm.addCategory(newCatName.trim(), newCatIcon, newCatColor)
                            showAddCatDialog = false
                        }
                    }, enabled = newCatName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(44.dp), shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("添加", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
