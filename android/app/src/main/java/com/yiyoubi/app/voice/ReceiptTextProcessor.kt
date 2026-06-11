package com.yiyoubi.app.voice

import java.text.SimpleDateFormat
import java.util.*

/**
 * 小票文字后处理器
 * 将 OCR 提取的原始小票文字转化为自然语言句子，供 smartParse() 使用
 */
object ReceiptTextProcessor {

    data class ReceiptData(
        val amount: Double? = null,
        val merchant: String? = null,
        val date: String? = null,
        val payment: String? = null,
        val items: List<String> = emptyList(),
    )

    private val amountPatterns = listOf(
        Regex("(?:合计|总计|总额|应付|小计|TOTAL|合计金额|应收)\\D{0,5}[¥￥]?\\s*(\\d+\\.\\d{2})"),
        Regex("[¥￥]\\s*(\\d+\\.\\d{2})"),
        Regex("(\\d+\\.\\d{2})(?:元)?"),
    )

    private val dateFormats = listOf(
        Regex("(\\d{4})[-/年](\\d{1,2})[-/月](\\d{1,2})日?"),
    )

    private val paymentKeywords = listOf(
        "微信支付" to "微信支付",
        "支付宝" to "支付宝",
        "现金" to "现金支付",
        "银行卡" to "银行卡",
        "信用卡" to "信用卡",
        "花呗" to "花呗",
        "银联" to "银行卡",
    )

    private val merchantExcludeWords = setOf("合计", "总计", "金额", "小计", "数量", "单价", "订单", "支付",
        "微信", "支付宝", "现金", "银行卡", "信用卡", "花呗", "收银", "收据", "发票",
        "电话", "地址", "欢迎光临", "谢谢惠顾", "消费", "商品", "名称")

    fun process(ocrText: String): String {
        val data = extractData(ocrText)
        return formatToSentence(data)
    }

    fun extractData(ocrText: String): ReceiptData {
        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return ReceiptData()

        val amount = extractAmount(ocrText)
        val date = extractDate(ocrText)
        val payment = extractPayment(ocrText)
        val merchant = extractMerchant(lines, payment)
        val items = extractItems(lines, amount, merchant)

        return ReceiptData(
            amount = amount,
            merchant = merchant,
            date = date,
            payment = payment,
            items = items,
        )
    }

    private fun extractAmount(text: String): Double? {
        for (pattern in amountPatterns) {
            val matches = pattern.findAll(text).toList()
            if (matches.isNotEmpty()) {
                val last = matches.last()
                val value = last.groupValues[1].toDoubleOrNull()
                if (value != null && value in 0.01..999999.0) return value
            }
        }
        return null
    }

    private fun extractDate(text: String): String? {
        for (fmt in dateFormats) {
            val m = fmt.find(text)
            if (m != null) {
                val cal = Calendar.getInstance().apply {
                    set(m.groupValues[1].toInt(), m.groupValues[2].toInt() - 1, m.groupValues[3].toInt())
                }
                return SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(cal.time)
            }
        }
        return null
    }

    private fun extractPayment(text: String): String? {
        for ((keyword, _) in paymentKeywords) {
            if (text.contains(keyword)) return keyword
        }
        return null
    }

    private fun extractMerchant(lines: List<String>, payment: String?): String? {
        for (line in lines) {
            val cleaned = line.replace(Regex("[\\d\\s()（）\\[\\]【】\\-—:：]+"), "").trim()
            if (cleaned.length < 2 || cleaned.length > 30) continue
            val isExcluded = merchantExcludeWords.any { cleaned.contains(it) }
                    || (payment != null && cleaned.contains(payment))
                    || cleaned.matches(Regex("^[\\d\\s]+$"))
            if (!isExcluded) return cleaned
        }
        return null
    }

    private fun extractItems(lines: List<String>, amount: Double?, merchant: String?): List<String> {
        return lines.filter { line ->
            val cleaned = line.trim()
            cleaned.length >= 2 && cleaned.length <= 50
                    && !cleaned.contains(Regex("[¥￥]"))
                    && merchantExcludeWords.none { cleaned.startsWith(it) }
        }.take(5)
    }

    fun formatToSentence(data: ReceiptData): String {
        val amount = data.amount ?: return ""
        val sb = StringBuilder()

        when {
            data.merchant != null && amount > 0 -> {
                sb.append("在${data.merchant}消费了${"%.0f".format(amount)}元")
            }
            data.payment != null && amount > 0 -> {
                sb.append("消费了${"%.0f".format(amount)}元")
            }
            amount > 0 -> {
                sb.append("花了${"%.0f".format(amount)}元")
            }
        }

        if (data.payment != null && sb.isNotEmpty()) {
            val paymentMap = mapOf("微信支付" to "微信", "支付宝" to "支付宝",
                "现金支付" to "现金", "银行卡" to "银行卡", "信用卡" to "信用卡")
            val shortPayment = paymentMap[data.payment] ?: data.payment
            sb.append("，用${shortPayment}支付")
        }

        return sb.toString().trimEnd('，', '。')
    }
}
