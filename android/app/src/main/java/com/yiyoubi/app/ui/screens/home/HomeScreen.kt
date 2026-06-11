package com.yiyoubi.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.yiyoubi.app.data.local.*
import com.yiyoubi.app.ui.navigation.Screen
import com.yiyoubi.app.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

import com.yiyoubi.app.ui.util.accountIconMap
import com.yiyoubi.app.ui.util.parseColor

private val fmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { minimumFractionDigits = 2 }

@Composable
fun HomeScreen(db: AppDatabase, navController: NavController) {
    val vm = remember { HomeViewModel(db) }
    val state by vm.state.collectAsState()
    val today = SimpleDateFormat("M月d日", Locale.CHINA).format(Date())

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$today 的账单", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.toggleBalance() }) {
                    Icon(
                        if (state.showBalance) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (state.showBalance) "隐藏金额" else "显示金额",
                        tint = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Net asset card
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Primary), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("今日", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.weight(1f))
                        Text("净资产 ${if (state.showBalance) "¥${fmt.format(state.netAssets)}" else "¥****"}", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text("支出", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text(if (state.showBalance) "¥${fmt.format(state.todayExpense)}" else "¥****", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("收入", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            Text(if (state.showBalance) "¥${fmt.format(state.todayIncome)}" else "¥****", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Month summary
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("本月支出", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(if (state.showBalance) "¥${fmt.format(state.monthExpense)}" else "¥****", style = MaterialTheme.typography.titleMedium, color = Expense)
                    }
                }
                Card(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("本月收入", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(if (state.showBalance) "¥${fmt.format(state.monthIncome)}" else "¥****", style = MaterialTheme.typography.titleMedium, color = Income)
                    }
                }
                Card(Modifier.weight(1f), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("结余", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        val bal = state.monthIncome - state.monthExpense
                        Text(if (state.showBalance) "¥${fmt.format(bal)}" else "¥****", style = MaterialTheme.typography.titleMedium, color = if (bal >= 0) Income else Expense)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Quick actions
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                QuickAction("记账", Icons.Filled.EditNote, Primary) {
                    navController.navigate(Screen.Record.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                QuickAction("账单", Icons.Filled.Receipt, Cyan) { navController.navigate(Screen.TransactionList.route) }
                QuickAction("预算", Icons.Filled.AccountBalanceWallet, Amber) { navController.navigate(Screen.Budget.route) }
                QuickAction("规则", Icons.Filled.Psychology, Violet) { navController.navigate(Screen.SmartRules.route) }
                QuickAction("储蓄", Icons.Filled.Savings, Rose) { navController.navigate(Screen.Savings.route) }
            }
            Spacer(Modifier.height(20.dp))
        }

        // Account cards
        if (state.accounts.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("我的账户", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }) { Text("管理", style = MaterialTheme.typography.bodySmall) }
                }
            }
            items(state.accounts.take(4)) { acc ->
                val color = parseColor(acc.color)
                val accIcon = accountIconMap[acc.icon] ?: Icons.Filled.AccountBalanceWallet
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Icon(accIcon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(acc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(acc.type, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text(if (state.showBalance) "¥${fmt.format(acc.currentBalance)}" else "¥****", style = MaterialTheme.typography.titleSmall, color = if (acc.currentBalance < 0) Expense else TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }

        // Savings goals
        if (state.activeGoals.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("储蓄目标", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { navController.navigate(Screen.Savings.route) }) { Text("查看全部", style = MaterialTheme.typography.bodySmall) }
                }
            }
            items(state.activeGoals.take(2)) { goal ->
                val color = parseColor(goal.color)
                val progress = (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Savings, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(goal.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("${if (state.showBalance) "¥${fmt.format(goal.currentAmount)}" else "¥****"} / ${if (state.showBalance) "¥${fmt.format(goal.targetAmount)}" else "¥****"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = Primary)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)), color = color, trackColor = color.copy(alpha = 0.15f))
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }

        // Recent transactions
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("最近账单", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { navController.navigate(Screen.TransactionList.route) }) { Text("查看全部", style = MaterialTheme.typography.bodySmall) }
            }
        }

        items(state.recentTx) { tx ->
            TransactionRow(tx, state.showBalance, onClick = { navController.navigate(Screen.TransactionDetail.create(tx.id)) })
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

@Composable
fun TransactionRow(tx: TransactionWithDetails, showBalance: Boolean = true, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CardLight),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val color = tx.categoryColor?.let { try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { Primary } } ?: Primary
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Category, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(tx.categoryName ?: "未分类", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (!tx.note.isNullOrBlank()) Text(tx.note!!, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                val txColor = if (tx.type == "expense") Expense else Income
                Text(if (showBalance) "¥${fmt.format(tx.amount)}" else "¥****", style = MaterialTheme.typography.titleMedium, color = txColor)
                Text(tx.date.takeLast(5), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }
    }
}
