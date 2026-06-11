package com.yiyoubi.app.ui.screens.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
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
private val shortFmt = NumberFormat.getNumberInstance(Locale.CHINA).apply { maximumFractionDigits = 0 }
private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
private val dateDisplayFmt = SimpleDateFormat("MM月dd日", Locale.CHINA)
private val monthFmt = SimpleDateFormat("yyyy-MM", Locale.CHINA)

private val chartColors = listOf(
    Color(0xFFF59E0B), Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFF8B5CF6),
    Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFFEF4444), Color(0xFFF472B6),
    Color(0xFF06B6D4), Color(0xFFA855F7),
)

data class DailyDataPoint(val label: String, val amount: Double)
data class CategoryTotalInfo(val name: String, val amount: Double, val color: Color)
data class CalendarDayInfo(val day: Int, val amount: Double, val isToday: Boolean)

data class ReportsUiState(
    val loading: Boolean = true,
    val tab: Int = 0,
    val period: String = "month",
    val currentDate: Date = Date(),
    val allTransactions: List<TransactionWithDetails> = emptyList(),
    val monthly: List<MonthlyBreakdown> = emptyList(),
    val categoryData: List<CategoryBreakdown> = emptyList(),
    // Trend tab
    val periodTitle: String = "",
    val totalExpense: Double = 0.0,
    val totalIncome: Double = 0.0,
    val dailyData: List<DailyDataPoint> = emptyList(),
    // Calendar
    val firstDayOffset: Int = 0,
    val daysInMonth: Int = 0,
    val calendarDays: List<CalendarDayInfo> = emptyList(),
    // Category tab
    val categoryTotals: List<CategoryTotalInfo> = emptyList(),
)

class ReportsViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(ReportsUiState())
    val state = _state.asStateFlow()

    init { load() }

    fun setTab(t: Int) { _state.value = _state.value.copy(tab = t) }

    fun setPeriod(p: String) { _state.value = _state.value.copy(period = p); load() }

    fun prev() { navigate(-1) }
    fun next() { navigate(1) }

    private fun navigate(dir: Int) {
        val cal = Calendar.getInstance(Locale.CHINA).apply { time = _state.value.currentDate }
        when (_state.value.period) {
            "week" -> cal.add(Calendar.WEEK_OF_YEAR, dir)
            "year" -> cal.add(Calendar.YEAR, dir)
            else -> cal.add(Calendar.MONTH, dir)
        }
        _state.value = _state.value.copy(currentDate = cal.time)
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true)
            val s = _state.value
            val year = monthFmt.format(s.currentDate).take(4)
            val month = monthFmt.format(s.currentDate)
            val monthly = repo.getMonthlyBreakdown(year)
            val catData = repo.getCategoryBreakdown(month)
            val allTx = repo.getAllTransactionsWithDetails()

            // Filter by period
            val filtered = filterByPeriod(allTx, s.period, s.currentDate)

            // Period title
            val periodTitle = getPeriodTitle(s.period, s.currentDate)

            // Summary
            val totalExpense = filtered.filter { it.type == "expense" }.sumOf { it.amount }
            val totalIncome = filtered.filter { it.type == "income" }.sumOf { it.amount }

            // Daily trend data
            val dailyData = computeDailyData(filtered, s.period, s.currentDate)

            // Calendar data (only valid for month)
            val cal = Calendar.getInstance(Locale.CHINA).apply { time = s.currentDate }
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val firstDow = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            val todayStr = dateFmt.format(Date())
            val calendarDays = (1..daysInMonth).map { day ->
                cal.set(Calendar.DAY_OF_MONTH, day)
                val dayStr = dateFmt.format(cal.time)
                val amt = filtered.filter { it.date == dayStr && it.type == "expense" }.sumOf { it.amount }
                CalendarDayInfo(day, amt, dayStr == todayStr)
            }

            // Category totals from filtered period
            val expenseTx = filtered.filter { it.type == "expense" }
            val catTotals = expenseTx.groupBy { it.categoryId }.mapValues { (_, txs) -> txs.sumOf { it.amount } }
                .map { (catId, amt) ->
                    val tx = expenseTx.find { it.categoryId == catId }
                    val name = tx?.categoryName ?: "未知"
                    val color = tx?.categoryColor?.let {
                        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { Primary }
                    } ?: Primary
                    CategoryTotalInfo(name, amt, color)
                }.sortedByDescending { it.amount }

            _state.value = _state.value.copy(
                loading = false,
                monthly = monthly,
                categoryData = catData,
                allTransactions = allTx,
                periodTitle = periodTitle,
                totalExpense = totalExpense,
                totalIncome = totalIncome,
                dailyData = dailyData,
                firstDayOffset = firstDow,
                daysInMonth = daysInMonth,
                calendarDays = calendarDays,
                categoryTotals = catTotals,
            )
        }
    }

    private fun filterByPeriod(tx: List<TransactionWithDetails>, period: String, date: Date): List<TransactionWithDetails> {
        return when (period) {
            "week" -> {
                val cal = Calendar.getInstance(Locale.CHINA).apply { time = date; firstDayOfWeek = Calendar.MONDAY }
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                val start = dateFmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 6)
                val end = dateFmt.format(cal.time)
                tx.filter { it.date >= start && it.date <= end }
            }
            "year" -> tx.filter { it.date.startsWith(dateFmt.format(date).take(4)) }
            else -> tx.filter { it.date.startsWith(monthFmt.format(date)) }
        }
    }

    private fun getPeriodTitle(period: String, date: Date): String {
        val cal = Calendar.getInstance(Locale.CHINA).apply { time = date }
        return when (period) {
            "week" -> {
                cal.firstDayOfWeek = Calendar.MONDAY
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                val start = dateDisplayFmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 6)
                val end = dateDisplayFmt.format(cal.time)
                "$start - $end"
            }
            "year" -> "${cal.get(Calendar.YEAR)}年"
            else -> "${cal.get(Calendar.YEAR)}年${cal.get(Calendar.MONTH) + 1}月"
        }
    }

    private fun computeDailyData(tx: List<TransactionWithDetails>, period: String, date: Date): List<DailyDataPoint> {
        val cal = Calendar.getInstance(Locale.CHINA)
        return when (period) {
            "week" -> {
                cal.time = date; cal.firstDayOfWeek = Calendar.MONDAY
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                val weekDays = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
                weekDays.mapIndexed { i, label ->
                    val dayStr = dateFmt.format(cal.time)
                    val amount = tx.filter { it.date == dayStr && it.type == "expense" }.sumOf { it.amount }
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    DailyDataPoint(label, amount)
                }
            }
            "year" -> {
                val year = dateFmt.format(date).take(4)
                (1..12).map { m ->
                    val prefix = "$year-${m.toString().padStart(2, '0')}"
                    val amount = tx.filter { it.date.startsWith(prefix) && it.type == "expense" }.sumOf { it.amount }
                    DailyDataPoint("${m}月", amount)
                }
            }
            else -> {
                cal.time = date
                val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                (1..days).map { d ->
                    cal.set(Calendar.DAY_OF_MONTH, d)
                    val dayStr = dateFmt.format(cal.time)
                    val amount = tx.filter { it.date == dayStr && it.type == "expense" }.sumOf { it.amount }
                    DailyDataPoint("$d", amount)
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(db: AppDatabase) {
    val vm = remember { ReportsViewModel(db) }
    val state by vm.state.collectAsState()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // ===== Header =====
        item {
            Spacer(Modifier.height(16.dp))
            Text("报表", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = state.tab == 0, onClick = { vm.setTab(0) }, label = { Text("趋势") })
                FilterChip(selected = state.tab == 1, onClick = { vm.setTab(1) }, label = { Text("分类") })
            }
            Spacer(Modifier.height(12.dp))
        }

        if (state.loading) {
            item { Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            return@LazyColumn
        }

        if (state.tab == 0) {
            // ===== Trend Tab =====
            // Period selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("week" to "周", "month" to "月", "year" to "年").forEach { (key, label) ->
                        FilterChip(
                            selected = state.period == key,
                            onClick = { vm.setPeriod(key) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryBg,
                                selectedLabelColor = Primary,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Date navigation
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardLight),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { vm.prev() }) {
                            Icon(Icons.Filled.ChevronLeft, "上一期", tint = TextSecondary)
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            state.periodTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { vm.next() }) {
                            Icon(Icons.Filled.ChevronRight, "下一期", tint = TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Summary cards
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(
                        Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(ExpenseBg),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.AutoMirrored.Filled.TrendingDown, null, tint = Expense, modifier = Modifier.size(16.dp)) }
                                Spacer(Modifier.width(8.dp))
                                Text("总支出", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("¥${shortFmt.format(state.totalExpense)}", style = MaterialTheme.typography.titleLarge, color = Expense, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(
                        Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(IncomeBg),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = Income, modifier = Modifier.size(16.dp)) }
                                Spacer(Modifier.width(8.dp))
                                Text("总收入", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("¥${shortFmt.format(state.totalIncome)}", style = MaterialTheme.typography.titleLarge, color = Income, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Bar chart
            if (state.dailyData.isNotEmpty()) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                if (state.period == "year") "每月支出趋势" else "每日支出趋势",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            DailyBarChart(state.dailyData)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Calendar view (month only)
            if (state.period == "month") {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("日历视图", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            CalendarGrid(
                                firstDayOffset = state.firstDayOffset,
                                days = state.calendarDays,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        } else {
            // ===== Category Tab =====
            val catTotals = state.categoryTotals
            val total = catTotals.sumOf { it.amount }

            // Donut chart
            if (catTotals.isNotEmpty()) {
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("分类支出占比", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                DonutChart(catTotals, Modifier.size(140.dp))
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    catTotals.take(6).forEach { cat ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(cat.color))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                cat.name, Modifier.weight(1f),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                "¥${shortFmt.format(cat.amount)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Ranking chart
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardLight),
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("分类支出排行", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            RankingChart(catTotals, total)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Category breakdown list
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardLight),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${monthFmt.format(state.currentDate)} 支出分类", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        val catData = state.categoryData
                        if (catData.isEmpty()) {
                            Text("暂无数据", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            catData.forEach { row ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val color = row.color?.let {
                                        try { Color(android.graphics.Color.parseColor(it)) } catch (_: Exception) { Primary }
                                    } ?: Primary
                                    Box(
                                        Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(Icons.Filled.Circle, null, tint = color, modifier = Modifier.size(16.dp)) }
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(row.name, style = MaterialTheme.typography.bodyMedium)
                                        val pct = if (total > 0) "%.1f".format(row.total / total * 100) else "0.0"
                                        Text("${row.count}笔 · ${pct}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Text("¥${fmt.format(row.total)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

// ===== Bar Chart =====
@Composable
private fun DailyBarChart(data: List<DailyDataPoint>) {
    val maxVal = data.maxOf { it.amount }.coerceAtLeast(1.0)
    val labelInterval = when {
        data.size > 20 -> 5
        data.size > 10 -> 3
        data.size > 7 -> 2
        else -> 1
    }

    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val chartHeight = size.height - 28.dp.toPx()
        val barCount = data.size
        val barAreaWidth = size.width / barCount
        val barWidth = (barAreaWidth * 0.55f).coerceIn(3f, 36f)
        val totalBarsWidth = barWidth * barCount
        val startX = (size.width - totalBarsWidth) / 2f
        val barGap = if (barCount > 1) (size.width - totalBarsWidth) / (barCount + 1) else 0f
        val actualStart = barGap

        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = 22f
            textAlign = android.graphics.Paint.Align.CENTER
        }

        data.forEachIndexed { i, point ->
            val barH = (point.amount / maxVal * chartHeight).toFloat()
            val x = actualStart + i * (barWidth + barGap)
            val y = chartHeight - barH

            if (barH > 0) {
                drawRoundRect(
                    color = Cyan,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(4f, 4f),
                )
            }

            if (i % labelInterval == 0 || i == barCount - 1) {
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(point.label, x + barWidth / 2f, size.height - 2.dp.toPx(), labelPaint)
                }
            }
        }
    }
}

// ===== Donut Chart =====
@Composable
private fun DonutChart(slices: List<CategoryTotalInfo>, modifier: Modifier) {
    val total = slices.sumOf { it.amount }.coerceAtLeast(0.01)

    Canvas(modifier) {
        val padding = 12.dp.toPx()
        val arcSize = Size(size.width - padding * 2, size.height - padding * 2)
        val arcTopLeft = Offset(padding, padding)
        val strokeWidth = 32.dp.toPx()
        var startAngle = -90f

        slices.forEach { slice ->
            val sweep = (slice.amount / total * 360).toFloat()
            drawArc(
                color = slice.color,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokeWidth),
                topLeft = arcTopLeft,
                size = arcSize,
            )
            startAngle += sweep
        }
    }
}

// ===== Ranking Chart =====
@Composable
private fun RankingChart(data: List<CategoryTotalInfo>, total: Double) {
    val maxAmt = data.maxOf { it.amount }.coerceAtLeast(1.0)

    Column(Modifier.fillMaxWidth()) {
        data.take(8).forEach { item ->
            val fraction = (item.amount / maxAmt).toFloat().coerceIn(0f, 1f)
            val pct = if (total > 0) "%.1f%%".format(item.amount / total * 100) else "0.0%"

            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item.name, Modifier.width(52.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(4.dp)).background(TextTertiary.copy(alpha = 0.15f))) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(fraction = fraction)
                            .clip(RoundedCornerShape(4.dp))
                            .background(item.color),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "¥${shortFmt.format(item.amount)}",
                    Modifier.width(60.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    pct,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

// ===== Calendar Grid =====
@Composable
private fun CalendarGrid(firstDayOffset: Int, days: List<CalendarDayInfo>) {
    Column(Modifier.fillMaxWidth()) {
        // Weekday headers
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { name ->
                Text(
                    name,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // Day cells
        val totalCells = firstDayOffset + days.size
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val idx = row * 7 + col
                    val dayNum = idx - firstDayOffset + 1
                    if (dayNum in 1..days.size) {
                        val info = days[dayNum - 1]
                        Box(Modifier.weight(1f).padding(1.dp)) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp))
                                    .then(if (info.isToday) Modifier.background(PrimaryBg) else Modifier),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "${info.day}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (info.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (info.isToday) Primary else TextPrimary,
                                    )
                                    if (info.amount > 0) {
                                        Text(
                                            "¥${shortFmt.format(info.amount)}",
                                            fontSize = 8.sp,
                                            color = Expense,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(Modifier.weight(1f).aspectRatio(1f)) // Empty cell
                    }
                }
            }
        }
    }
}
