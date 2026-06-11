package com.yiyoubi.app.ui.screens.importdata

data class ImportRow(
    val date: String,
    val type: String, // "expense" or "income"
    val amount: Double,
    val categoryName: String? = null,
    val merchant: String? = null,
    val note: String? = null,
)

data class ParseResult(
    val rows: List<ImportRow> = emptyList(),
    val errors: List<String> = emptyList(),
    val detectedFormat: String? = null, // "wechat" | "alipay" | "csv"
)

/** Parse CSV text into rows of strings */
fun parseCSV(text: String): List<List<String>> {
    val lines = mutableListOf<List<String>>()
    val current = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0

    while (i < text.length) {
        val ch = text[i]
        val next = if (i + 1 < text.length) text[i + 1] else null

        if (inQuotes) {
            when {
                ch == '"' && next == '"' -> { field.append('"'); i++ }
                ch == '"' -> inQuotes = false
                else -> field.append(ch)
            }
        } else {
            when {
                ch == '"' -> inQuotes = true
                ch == ',' -> { current.add(field.toString().trim()); field.clear() }
                ch == '\n' -> {
                    current.add(field.toString().trim())
                    if (current.any { it.isNotEmpty() }) lines.add(current.toList())
                    current.clear(); field.clear()
                }
                ch == '\r' -> { /* skip */ }
                else -> field.append(ch)
            }
        }
        i++
    }
    if (field.isNotEmpty() || current.isNotEmpty()) {
        current.add(field.toString().trim())
        if (current.any { it.isNotEmpty() }) lines.add(current.toList())
    }
    return lines
}

private fun detectDateFormat(text: String): String {
    // YYYY年MM月DD日
    val m1 = Regex("(\\d{4})[年/-](\\d{1,2})[月/-](\\d{1,2})").find(text)
    if (m1 != null) return "${m1.groupValues[1]}-${m1.groupValues[2].padStart(2, '0')}-${m1.groupValues[3].padStart(2, '0')}"
    // YYYY-MM-DD
    val m2 = Regex("\\d{4}-\\d{1,2}-\\d{1,2}").find(text)
    if (m2 != null) return text
    // MM/DD/YYYY
    val m3 = Regex("(\\d{1,2})/(\\d{1,2})/(\\d{4})").find(text)
    if (m3 != null) return "${m3.groupValues[3]}-${m3.groupValues[1].padStart(2, '0')}-${m3.groupValues[2].padStart(2, '0')}"
    return text
}

data class FormatDetect(val format: String, val headers: List<String>)

/** Detect CSV format from header row */
fun detectFormat(rows: List<List<String>>): FormatDetect? {
    if (rows.size < 2) return null
    val headerText = rows[0].joinToString(",").lowercase()

    return when {
        headerText.contains("交易时间") && headerText.contains("金额") && headerText.contains("交易类型") ->
            FormatDetect("wechat", rows[0])
        headerText.contains("交易时间") && headerText.contains("商品说明") && headerText.contains("收支") ->
            FormatDetect("alipay", rows[0])
        headerText.contains("date") || headerText.contains("amount") || headerText.contains("金额") ->
            FormatDetect("csv", rows[0])
        else -> null
    }
}

/** Parse WeChat bill */
fun parseWeChat(rows: List<List<String>>): ParseResult {
    val resultRows = mutableListOf<ImportRow>()
    val errors = mutableListOf<String>()
    val dataRows = rows.drop(1)
    val headers = rows[0].map { it.lowercase() }

    val dateIdx = headers.indexOfFirst { it.contains("交易时间") }
    val typeIdx = headers.indexOfFirst { it.contains("交易类型") }
    val amountIdx = headers.indexOfFirst { it.contains("金额") }
    val merchantIdx = headers.indexOfFirst { it.contains("交易对方") || it.contains("商品") }
    val noteIdx = headers.indexOfFirst { it.contains("商品") || it.contains("备注") }

    for (row in dataRows) {
        try {
            if (row.size <= maxOf(dateIdx, typeIdx, amountIdx)) continue
            val date = detectDateFormat(row[dateIdx])
            val typeStr = row.getOrElse(typeIdx) { "" }.lowercase()
            val rawAmount = row.getOrElse(amountIdx) { "" }.replace(Regex("[¥￥,]"), "")
            val amount = rawAmount.toDoubleOrNull() ?: continue
            if (amount <= 0) { errors.add("无法解析金额: ${row.getOrElse(amountIdx) { "" }}"); continue }

            val type = when {
                typeStr.contains("收入") || typeStr.contains("退款") -> "income"
                typeStr.contains("支出") || typeStr.contains("消费") -> "expense"
                else -> if (amount >= 0) "expense" else "income"
            }

            resultRows.add(ImportRow(
                date = date, type = type, amount = kotlin.math.abs(amount),
                merchant = if (merchantIdx >= 0) row.getOrNull(merchantIdx) else null,
                note = if (noteIdx >= 0) row.getOrNull(noteIdx) else null,
            ))
        } catch (_: Exception) {
            errors.add("解析行失败: ${row.joinToString(", ")}")
        }
    }
    return ParseResult(resultRows, errors, "wechat")
}

/** Parse Alipay bill */
fun parseAlipay(rows: List<List<String>>): ParseResult {
    val resultRows = mutableListOf<ImportRow>()
    val errors = mutableListOf<String>()
    val dataRows = rows.drop(1)
    val headers = rows[0].map { it.lowercase() }

    val dateIdx = headers.indexOfFirst { it.contains("交易时间") }
    val typeIdx = headers.indexOfFirst { it.contains("交易类型") || it.contains("收/支") || it.contains("收支") }
    val amountIdx = headers.indexOfFirst { it.contains("金额") }
    val merchantIdx = headers.indexOfFirst { it.contains("交易对方") }
    val noteIdx = headers.indexOfFirst { it.contains("商品说明") || it.contains("备注") }

    for (row in dataRows) {
        try {
            if (row.size <= maxOf(dateIdx, amountIdx)) continue
            val date = detectDateFormat(row[dateIdx])
            val rawAmount = row.getOrElse(amountIdx) { "" }.replace(Regex("[¥￥,]"), "")
            val amount = rawAmount.toDoubleOrNull() ?: continue
            if (amount <= 0) continue

            val type = if (typeIdx >= 0) {
                val t = row.getOrElse(typeIdx) { "" }.lowercase()
                when {
                    t.contains("收入") || t.contains("收款") -> "income"
                    t.contains("支出") || t.contains("付款") -> "expense"
                    else -> "expense"
                }
            } else "expense"

            resultRows.add(ImportRow(
                date = date, type = type, amount = kotlin.math.abs(amount),
                merchant = if (merchantIdx >= 0) row.getOrNull(merchantIdx) else null,
                note = if (noteIdx >= 0) row.getOrNull(noteIdx) else null,
            ))
        } catch (_: Exception) {
            errors.add("解析行失败: ${row.joinToString(", ")}")
        }
    }
    return ParseResult(resultRows, errors, "alipay")
}

/** Parse generic CSV with column mapping */
fun parseGenericCSV(
    rows: List<List<String>>,
    dateCol: Int, amountCol: Int, typeCol: Int? = null,
    merchantCol: Int? = null, noteCol: Int? = null,
): ParseResult {
    val resultRows = mutableListOf<ImportRow>()
    val errors = mutableListOf<String>()
    val dataRows = rows.drop(1)

    for (row in dataRows) {
        try {
            val rawAmount = row.getOrElse(amountCol) { "" }.replace(Regex("[¥￥,]"), "")
            val amount = kotlin.math.abs(rawAmount.toDoubleOrNull() ?: 0.0)
            if (amount <= 0) { errors.add("无法解析金额: ${row.getOrElse(amountCol) { "" }}"); continue }

            val type = if (typeCol != null && typeCol >= 0) {
                val t = row.getOrElse(typeCol) { "" }.lowercase()
                if (t.contains("收入") || t == "in") "income" else "expense"
            } else "expense"

            val dateStr = row.getOrElse(dateCol) { "" }
            resultRows.add(ImportRow(
                date = detectDateFormat(dateStr), type = type, amount = amount,
                merchant = if (merchantCol != null) row.getOrNull(merchantCol) else null,
                note = if (noteCol != null) row.getOrNull(noteCol) else null,
            ))
        } catch (_: Exception) {
            errors.add("解析行失败: ${row.joinToString(", ")}")
        }
    }
    return ParseResult(resultRows, errors, "csv")
}

/** Main entry: detect then parse */
fun parseImportFile(text: String): ParseResult {
    val rows = parseCSV(text)
    if (rows.size < 2) return ParseResult(errors = listOf("文件为空或格式不正确"))
    val detected = detectFormat(rows) ?: return ParseResult(errors = listOf("无法识别文件格式"))
    return when (detected.format) {
        "wechat" -> parseWeChat(rows)
        "alipay" -> parseAlipay(rows)
        else -> ParseResult(rows = emptyList(), errors = emptyList(), detectedFormat = "csv")
    }
}
