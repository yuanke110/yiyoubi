package com.yiyoubi.app.ui.screens.ai

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController

import com.yiyoubi.app.data.local.AICorrectionEntity
import com.yiyoubi.app.data.local.AppDatabase
import com.yiyoubi.app.data.local.CategoryEntity
import com.yiyoubi.app.data.local.LocalRepository
import com.yiyoubi.app.ui.theme.*
import com.yiyoubi.app.voice.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ======================== Smart Parser ========================

data class CatDef(
    val id: String,
    val high: List<String> = emptyList(),
    val mid: List<String> = emptyList(),
    val low: List<String> = emptyList(),
    val anti: List<String> = emptyList(),
    val merchants: List<Pair<String, String>> = emptyList(),
    val defaultMerchant: String = "",
    val isIncome: Boolean = false,
)

private val catDefs = listOf(
    CatDef("cat-food", high = listOf("麻辣烫", "火锅", "烧烤", "麻辣香锅", "兰州拉面", "沙县小吃", "海底捞", "麦当劳", "肯德基", "汉堡", "饺子", "馄饨", "食堂", "外卖"),
        mid = listOf("吃饭", "午餐", "晚餐", "早餐", "午饭", "晚饭", "吃", "聚餐", "米线", "螺蛳粉", "炸鸡", "烤串"),
        low = listOf("餐", "饭", "面", "粉", "菜"), anti = listOf("咖啡", "奶茶", "茶", "饮料", "书", "药"),
        merchants = listOf("兰州拉面" to "兰州拉面馆", "沙县" to "沙县小吃", "海底捞" to "海底捞", "麦当劳" to "麦当劳", "肯德基" to "肯德基", "食堂" to "公司食堂", "外卖" to "外卖", "饺子" to "饺子馆"),
        defaultMerchant = "餐馆"),
    CatDef("cat-drink", high = listOf("星巴克", "瑞幸", "喜茶", "奈雪", "蜜雪冰城", "霸王茶姬"),
        mid = listOf("咖啡", "奶茶", "拿铁", "美式", "果汁", "果茶", "柠檬茶"), low = listOf("茶", "饮料", "冷饮"),
        anti = listOf("吃饭", "午餐", "早餐", "买菜"),
        merchants = listOf("星巴克" to "星巴克", "瑞幸" to "瑞幸咖啡", "喜茶" to "喜茶", "蜜雪" to "蜜雪冰城"),
        defaultMerchant = "饮品店"),
    CatDef("cat-transport", high = listOf("滴滴", "出租车", "共享单车"),
        mid = listOf("打车", "地铁", "公交", "高铁", "火车", "飞机", "加油", "停车", "停车费", "机票", "火车票"),
        low = listOf("出行", "通勤"), anti = listOf("买车"),
        merchants = listOf("滴滴" to "滴滴出行", "加油" to "加油站", "高铁" to "铁路12306", "地铁" to "地铁", "公交" to "公交"),
        defaultMerchant = "交通出行"),
    CatDef("cat-shopping", high = listOf("淘宝", "京东", "拼多多", "天猫"),
        mid = listOf("衣服", "鞋子", "裤子", "包包", "化妆品", "电器", "手机", "日用品", "网购", "超市", "便利店"),
        low = listOf("买东西", "购物", "买"), anti = listOf("买菜", "买饭", "买书", "买药", "买咖啡", "买奶茶", "买早餐"),
        merchants = listOf("淘宝" to "淘宝", "京东" to "京东", "超市" to "超市", "便利店" to "便利店", "拼多多" to "拼多多"),
        defaultMerchant = "购物"),
    CatDef("cat-clothing", high = listOf("优衣库", "ZARA", "耐克", "阿迪"),
        mid = listOf("衣服", "裤子", "裙子", "外套", "衬衫", "T恤", "鞋子", "运动鞋", "包包", "帽子"),
        low = listOf("服装", "服饰"), anti = emptyList(),
        merchants = listOf("优衣库" to "优衣库", "耐克" to "耐克", "阿迪" to "阿迪达斯"), defaultMerchant = "服装店"),
    CatDef("cat-entertainment", high = listOf("电影院", "游乐园", "剧本杀", "密室逃脱"),
        mid = listOf("电影", "游戏", "KTV", "酒吧", "旅游", "门票", "演出", "网吧", "健身"),
        low = listOf("玩", "娱乐"), anti = listOf("买书"),
        merchants = listOf("电影" to "电影院", "KTV" to "KTV"), defaultMerchant = "娱乐"),
    CatDef("cat-housing", high = listOf("房租", "房贷", "物业费"),
        mid = listOf("水电", "物业", "暖气", "燃气", "网费", "宽带", "租金", "押金"),
        low = listOf("房", "住宿"), anti = listOf("酒店"), merchants = emptyList(), defaultMerchant = ""),
    CatDef("cat-utilities", high = emptyList(),
        mid = listOf("电费", "水费", "燃气费", "话费", "流量", "宽带费"),
        low = listOf("缴费", "充值"), anti = emptyList(),
        merchants = listOf("话费" to "运营商", "电费" to "电网"), defaultMerchant = ""),
    CatDef("cat-medical", high = listOf("医院", "诊所", "急诊"),
        mid = listOf("看病", "挂号", "体检", "牙医", "开药", "打针"),
        low = listOf("药", "药店", "医保"), anti = emptyList(),
        merchants = listOf("医院" to "医院", "药" to "药店", "体检" to "体检中心"), defaultMerchant = "药店"),
    CatDef("cat-education", high = listOf("课程", "培训", "网课"),
        mid = listOf("书", "买书", "教材", "考试", "报名", "学费"),
        low = listOf("学习", "教育"), anti = listOf("买衣服"),
        merchants = listOf("书" to "书店"), defaultMerchant = ""),
    CatDef("cat-social", high = emptyList(),
        mid = listOf("红包", "份子钱", "礼金", "送礼", "礼物"),
        low = listOf("人情"), anti = emptyList(), merchants = emptyList(), defaultMerchant = ""),
    CatDef("cat-pet", high = emptyList(),
        mid = listOf("猫粮", "狗粮", "宠物", "猫砂", "宠物医院"),
        low = listOf("猫", "狗"), anti = emptyList(), merchants = emptyList(), defaultMerchant = "宠物店"),
    CatDef("cat-beauty", high = emptyList(),
        mid = listOf("理发", "剪发", "染发", "美甲", "美容", "护肤", "按摩"),
        low = listOf("理发店", "美容院"), anti = emptyList(),
        merchants = listOf("理发" to "理发店", "美甲" to "美甲店"), defaultMerchant = "美容美发"),
    // Income
    CatDef("cat-salary", high = listOf("工资", "薪水"), mid = listOf("发工资", "基本工资"), low = emptyList(), anti = emptyList(), merchants = emptyList(), defaultMerchant = "", isIncome = true),
    CatDef("cat-parttime", high = listOf("项目奖金"), mid = listOf("兼职", "外快", "副业", "奖金", "提成", "劳务"), low = listOf("报酬"), anti = emptyList(), merchants = emptyList(), defaultMerchant = "", isIncome = true),
    CatDef("cat-redpacket", high = emptyList(), mid = listOf("红包", "压岁钱"), low = emptyList(), anti = emptyList(), merchants = emptyList(), defaultMerchant = "", isIncome = true),
    CatDef("cat-investment", high = emptyList(), mid = listOf("理财", "基金", "股票", "利息", "收益", "分红"), low = listOf("投资"), anti = emptyList(), merchants = emptyList(), defaultMerchant = "", isIncome = true),
    CatDef("cat-income-other", high = emptyList(), mid = listOf("退款", "报销", "返现", "补助", "补贴"), low = emptyList(), anti = emptyList(), merchants = emptyList(), defaultMerchant = "", isIncome = true),
)

private val accountKeywords = listOf(
    "acc-ewallet" to listOf("微信支付", "微信零钱", "微信", "零钱"),
    "acc-alipay" to listOf("支付宝", "余额宝"),
    "acc-debit" to listOf("招商银行", "工商银行", "建设银行", "农业银行", "中国银行", "储蓄卡", "借记卡", "工资卡", "银行卡", "银行"),
    "acc-credit" to listOf("信用卡", "花呗", "白条"),
    "acc-cash" to listOf("现金支付", "现金", "现钱"),
)

data class AiConfidence(val amount: Float, val type: Float, val category: Float, val account: Float, val date: Float, val merchant: Float)

data class AiParseResult(
    val amount: Double,
    val type: String, // "expense" or "income"
    val categoryKey: String,
    val accountKey: String,
    val date: String,
    val note: String?,
    val merchant: String?,
    val confidence: AiConfidence,
)

private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

private fun smartParse(input: String): AiParseResult {
    val today = Date()
    var date = dateFmt.format(today)

    // Date extraction
    var dateConf = 1.0f
    val dateMatch = Regex("(\\d{4})[年/-](\\d{1,2})[月/-](\\d{1,2})日?").find(input)
    if (dateMatch != null) {
        val d = Calendar.getInstance().apply { set(dateMatch.groupValues[1].toInt(), dateMatch.groupValues[2].toInt() - 1, dateMatch.groupValues[3].toInt()) }.time
        date = dateFmt.format(d); dateConf = 1.0f
    }
    val relMatch = Regex("(大前天|前天|昨天|今天)").find(input)
    if (relMatch != null && dateMatch == null) {
        val offset = mapOf("大前天" to -3, "前天" to -2, "昨天" to -1, "今天" to 0)
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset[relMatch.groupValues[1]] ?: 0) }
        date = dateFmt.format(cal.time); dateConf = 0.95f
    }

    // Amount extraction
    var amount = 0.0
    var amountConf = 0.95f
    val amountPatterns = listOf(
        Regex("(?:花了|用了|支付|消费|共|共计|合计|付款|缴费|充值)\\s*(\\d+(?:\\.\\d{1,2})?)"),
        Regex("[¥￥]\\s*(\\d+(?:\\.\\d{1,2})?)"),
        Regex("(\\d+(?:\\.\\d{1,2})?)\\s*(?:元|块|块钱|rmb)", RegexOption.IGNORE_CASE),
        Regex("(\\d{2,})(?:\\D|$)"),
    )
    for (pattern in amountPatterns) {
        val m = pattern.find(input)
        if (m != null) {
            val v = m.groupValues[1].toDoubleOrNull() ?: continue
            if (v in 0.01..999999.0) { amount = v; break }
        }
    }
    if (amount <= 0) amountConf = 0.3f

    // Type detection
    val incomeWords = listOf("工资", "奖金", "兼职", "外快", "副业", "红包", "理财", "利息", "退款", "报销", "返现", "收入", "收到", "挣了", "赚了")
    val expenseWords = listOf("花了", "用了", "支付", "付款", "买了", "吃了", "喝了", "打车", "消费", "支出", "缴费", "充值", "下单", "购买")
    var isIncome = false; var typeConf = 0.7f
    val incomeHit = incomeWords.any { input.contains(it) }
    val expenseHit = expenseWords.any { input.contains(it) }
    when {
        incomeHit && !expenseHit -> { isIncome = true; typeConf = 0.9f }
        !incomeHit && expenseHit -> { isIncome = false; typeConf = 0.9f }
        incomeHit && expenseHit -> { isIncome = false; typeConf = 0.55f }
    }

    // Category matching (3-tier scoring)
    var categoryKey = "cat-other"
    var bestScore = -999; var categoryConf = 0.4f
    for (cat in catDefs) {
        var score = 0; var hitHigh = 0; var hitMid = 0; var hitLow = 0; var hitAnti = 0
        for (w in cat.high) { if (input.contains(w)) { score += 8; hitHigh++ } }
        for (w in cat.mid) { if (input.contains(w)) { score += 4; hitMid++ } }
        for (w in cat.low) { if (input.contains(w)) { score += 1; hitLow++ } }
        for (w in cat.anti) { if (input.contains(w)) { score -= 3; hitAnti++ } }
        if (cat.isIncome && isIncome) score += 2

        if (score > bestScore) {
            bestScore = score; categoryKey = cat.id
            categoryConf = when {
                hitHigh >= 1 -> 0.95f
                hitMid >= 2 -> 0.88f
                hitMid >= 1 -> 0.78f
                hitLow >= 2 -> 0.65f
                hitLow >= 1 -> 0.55f
                else -> 0.4f
            }
        }
    }
    if (bestScore < 0) { categoryKey = "cat-other"; categoryConf = 0.4f }

    // Post-processing
    if (Regex("买(?:咖啡|奶茶|茶|饮料)").containsMatchIn(input) && categoryKey == "cat-shopping") {
        categoryKey = "cat-drink"; categoryConf = 0.85f
    }
    if (Regex("买(?:菜|饭|水果)").containsMatchIn(input) && categoryKey == "cat-shopping") {
        categoryKey = "cat-food"; categoryConf = 0.85f
    }
    if (Regex("买书").containsMatchIn(input) && categoryKey == "cat-shopping") {
        categoryKey = "cat-education"; categoryConf = 0.85f
    }
    if (Regex("买药").containsMatchIn(input) && categoryKey == "cat-shopping") {
        categoryKey = "cat-medical"; categoryConf = 0.85f
    }

    // Merchant extraction
    val matchedCat = catDefs.find { it.id == categoryKey }
    var merchant: String? = null
    if (matchedCat != null) {
        for ((kw, name) in matchedCat.merchants) {
            if (input.contains(kw)) { merchant = name; break }
        }
        if (merchant == null) {
            merchant = when (categoryKey) {
                "cat-food" -> when {
                    amount in 0.01..14.99 -> "包子铺"
                    amount < 30.0 -> "快餐店"
                    amount < 60.0 -> "餐馆"
                    else -> "餐厅"
                }
                "cat-drink" -> "饮品店"
                "cat-transport" -> when {
                    amount < 5.0 -> "共享单车"
                    input.contains("地铁") -> "地铁"
                    input.contains("公交") -> "公交"
                    input.contains("加油") -> "加油站"
                    else -> if (amount > 30.0) "打车" else "交通"
                }
                "cat-clothing" -> "服装店"
                "cat-beauty" -> "美容美发"
                "cat-shopping" -> if (input.contains("超市")) "超市" else if (input.contains("便利店")) "便利店" else null
                else -> null
            }
        }
    }

    // Account matching
    var accountKey = "acc-ewallet"; var accountConf = 0.5f; var bestAccScore = 0
    for ((key, keywords) in accountKeywords) {
        var score = 0
        for (w in keywords) { if (input.contains(w)) score++ }
        if (score > bestAccScore) { bestAccScore = score; accountKey = key }
    }
    accountConf = when {
        bestAccScore == 0 -> 0.4f
        bestAccScore >= 3 -> 0.95f
        bestAccScore >= 2 -> 0.85f
        else -> 0.7f
    }

    // Note
    var note = input
    if (input.length > 25) {
        note = input.replace(Regex("(花了|支付了|共|合计|用了)\\s*\\d+(\\.\\d{1,2})?\\s*(元|块|块钱)"), "")
            .replace(Regex("[，,]\\s*(用|通过|从)\\S+"), "").trim()
        if (note.length > 50) note = note.take(50)
    }

    return AiParseResult(
        amount = amount, type = if (isIncome) "income" else "expense",
        categoryKey = categoryKey, accountKey = accountKey,
        date = date, note = note.ifBlank { null }, merchant = merchant,
        confidence = AiConfidence(amountConf, typeConf, categoryConf, accountConf, dateConf, if (merchant != null) 0.8f else 0.3f),
    )
}

// Category key to Chinese name mapping for display
private val categoryNameMap = mapOf(
    "cat-food" to "餐饮", "cat-drink" to "饮品", "cat-transport" to "交通",
    "cat-shopping" to "购物", "cat-clothing" to "服饰", "cat-entertainment" to "娱乐",
    "cat-housing" to "居住", "cat-utilities" to "通讯", "cat-medical" to "医疗",
    "cat-education" to "教育", "cat-social" to "社交", "cat-pet" to "宠物",
    "cat-beauty" to "美容", "cat-other" to "其他",
    "cat-salary" to "工资", "cat-parttime" to "兼职", "cat-redpacket" to "红包",
    "cat-investment" to "理财", "cat-income-other" to "其他收入",
)

// ======================== ViewModel ========================

/** Extract meaningful Chinese keywords from input text for correction matching */
private fun extractKeywords(text: String): String {
    val stopWords = setOf("今天", "昨天", "明天", "前天", "大前天", "早上", "中午", "下午", "晚上",
        "花了", "用了", "支付", "付款", "买了", "吃了", "喝了", "消费", "合计", "共计", "一共",
        "一个", "这个", "那个", "什么", "怎么", "可以", "没有", "已经", "还是",
        "因为", "所以", "但是", "而且", "虽然", "如果", "在", "了", "的", "和", "是", "有", "不", "也",
        "就", "都", "而", "及", "与", "着", "或", "把", "被", "让", "给", "为", "所",
        "元", "块", "钱", "块钱", "元", "rmb")
    // Remove digits, punctuation, and common prefixes/suffixes
    var cleaned = text.replace(Regex("[¥￥，。,！!？?；;：:\"'\"'【】《》（）()、\\s\\da-zA-Z]+"), " ")
    // Split and filter
    return cleaned.split(" ").map { it.trim() }.filter {
        it.length >= 2 && it !in stopWords && it.isNotBlank()
    }.distinct().joinToString(",")
}

data class AiUiState(
    val mode: String? = null, // "text", "voice", "photo"
    val textInput: String = "",
    val voiceText: String = "",
    val originalInput: String = "",
    val isProcessing: Boolean = false,
    val photoUri: android.net.Uri? = null,
    val ocrProcessing: Boolean = false,
    val recognizedText: String = "",
    val parsingStage: String = "",
    val result: AiParseResult? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<com.yiyoubi.app.data.local.AccountEntity> = emptyList(),
    val confirmed: Boolean = false,
    val error: String? = null,
)

class AiViewModel(db: AppDatabase) : ViewModel() {
    private val repo = LocalRepository(db)
    private val _state = MutableStateFlow(AiUiState())
    val state = _state.asStateFlow()

    init { loadRefData() }

    private fun loadRefData() {
        viewModelScope.launch {
            _state.value = _state.value.copy(categories = repo.getCategories(), accounts = repo.getAccounts())
        }
    }

    fun setMode(m: String?) { _state.value = _state.value.copy(mode = m) }
    fun setText(t: String) { _state.value = _state.value.copy(textInput = t) }
    fun setVoiceText(t: String) { _state.value = _state.value.copy(voiceText = t) }

    fun parse(input: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isProcessing = true, parsingStage = "正在理解语义...")
            delay(200)
            _state.value = _state.value.copy(parsingStage = "匹配历史纠正...")
            delay(180)

            // Check for matching corrections from past edits
            val corrections = repo.getCorrections()
            val inputKeywordSet = extractKeywords(input).split(",").filter { it.isNotBlank() }.toSet()
            var matchedCorrection: AICorrectionEntity? = null
            var bestOverlap = 0
            for (c in corrections) {
                val cKeywords = c.keywords.split(",").filter { it.isNotBlank() }.toSet()
                val overlap = inputKeywordSet.intersect(cKeywords).size
                if (overlap >= 2 && overlap > bestOverlap) {
                    bestOverlap = overlap
                    matchedCorrection = c
                }
            }
            if (matchedCorrection != null) {
                repo.incrementCorrectionHitCount(matchedCorrection.id)
            }

            _state.value = _state.value.copy(parsingStage = "提取金额信息...")
            delay(150)
            _state.value = _state.value.copy(parsingStage = "识别分类...")
            delay(120)
            _state.value = _state.value.copy(parsingStage = "生成结果...")
            delay(100)

            val result = smartParse(input)

            if (matchedCorrection != null) {
                // Override result with corrected values from past learning
                val cats = _state.value.categories
                val accs = _state.value.accounts
                val correctedCat = cats.find { it.id == matchedCorrection.correctedCategoryId }
                val correctedAcc = accs.find { it.id == matchedCorrection.correctedAccountId }
                val correctedCatKey = correctedCat?.let { cat ->
                    categoryNameMap.entries.find { it.value == cat.name }?.key
                } ?: result.categoryKey
                val correctedAccKey = correctedAcc?.let { acc ->
                    accountKeywords.find { (_, keywords) ->
                        keywords.any { kw -> acc.name.contains(kw) }
                    }?.first
                } ?: result.accountKey

                _state.value = _state.value.copy(
                    isProcessing = false, parsingStage = "", originalInput = input,
                    result = result.copy(
                        type = matchedCorrection.correctedType,
                        categoryKey = correctedCatKey,
                        accountKey = correctedAccKey,
                        merchant = matchedCorrection.correctedMerchant ?: result.merchant,
                        note = matchedCorrection.correctedNote ?: result.note,
                    ),
                )
            } else {
                _state.value = _state.value.copy(
                    isProcessing = false, parsingStage = "", originalInput = input,
                    result = result,
                )
            }
        }
    }

    fun confirm() {
        val r = _state.value.result ?: return
        val cats = _state.value.categories
        val accs = _state.value.accounts

        // Resolve category
        val catName = categoryNameMap[r.categoryKey] ?: "其他"
        val catId = cats.find { it.name == catName && it.type == r.type }?.id
            ?: cats.find { it.name == "其他支出" || it.name == "其他收入" }?.id
            ?: cats.firstOrNull()?.id ?: return

        // Resolve account
        val accKeywords = accountKeywords.toMap()
        val keywords = accKeywords[r.accountKey] ?: emptyList()
        val accId = accs.find { acc -> keywords.any { acc.name.contains(it) } }?.id
            ?: accs.firstOrNull()?.id ?: return

        viewModelScope.launch {
            try {
                repo.createTransaction(
                    amount = r.amount.coerceAtLeast(0.01),
                    type = r.type,
                    categoryId = catId,
                    accountId = accId,
                    date = r.date,
                    note = r.note,
                    merchant = r.merchant,
                )
                _state.value = _state.value.copy(confirmed = true)
                delay(1500)
                reset()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "保存失败: ${e.message}")
            }
        }
    }

    fun confirmEdit(amount: Double, type: String, categoryId: Int, accountId: Int, date: String, note: String, merchant: String) {
        viewModelScope.launch {
            try {
                repo.createTransaction(
                    amount = amount.coerceAtLeast(0.01),
                    type = type,
                    categoryId = categoryId,
                    accountId = accountId,
                    date = date,
                    note = note.ifBlank { null },
                    merchant = merchant.ifBlank { null },
                )

                // Save learning correction from user's manual edit
                val originalInput = _state.value.originalInput
                if (originalInput.isNotBlank()) {
                    val keywords = extractKeywords(originalInput)
                    if (keywords.isNotBlank()) {
                        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())
                        val correction = AICorrectionEntity(
                            rawInput = originalInput,
                            correctedType = type,
                            correctedCategoryId = categoryId,
                            correctedAccountId = accountId,
                            correctedMerchant = merchant.ifBlank { null },
                            correctedNote = note.ifBlank { null },
                            keywords = keywords,
                            createdAt = now,
                        )
                        repo.saveCorrection(correction)
                    }
                }

                _state.value = _state.value.copy(confirmed = true)
                delay(1500)
                reset()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "保存失败: ${e.message}")
            }
        }
    }

    fun reset() {
        _state.value = AiUiState(categories = _state.value.categories, accounts = _state.value.accounts)
    }

    fun setError(msg: String) { _state.value = _state.value.copy(error = msg) }
    fun clearError() { _state.value = _state.value.copy(error = null) }

    fun setPhotoUri(uri: android.net.Uri?) {
        _state.value = _state.value.copy(photoUri = uri)
    }

    fun createPhotoUri(context: android.content.Context): android.net.Uri {
        val photoFile = java.io.File.createTempFile("ocr_", ".jpg", context.cacheDir)
        return androidx.core.content.FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", photoFile,
        )
    }

    fun processOcr(bitmap: android.graphics.Bitmap, ocrEngine: OcrEngine) {
        if (bitmap.width < 50 || bitmap.height < 50) {
            _state.value = _state.value.copy(ocrProcessing = false)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(ocrProcessing = true)
            try {
                if (ocrEngine.ensureInitialized()) {
                    val text = ocrEngine.recognizeText(bitmap)
                    val recognized = text?.trim() ?: ""
                    // 通过小票后处理器将 OCR 原始文字转为自然语言句子
                    val parsedReceipt = if (recognized.isNotBlank()) {
                        ReceiptTextProcessor.process(recognized)
                    } else ""
                    _state.value = _state.value.copy(
                        ocrProcessing = false,
                        recognizedText = recognized,
                    )
                    // 自动提交处理后的文字到AI语义解析引擎
                    if (parsedReceipt.isNotBlank()) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            parse(parsedReceipt)
                        }
                    }
                } else {
                    _state.value = _state.value.copy(
                        ocrProcessing = false,
                        error = "OCR引擎初始化失败",
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    ocrProcessing = false,
                    error = "OCR识别失败: ${e.message}",
                )
            }
        }
    }

    fun setRecognizedText(text: String) {
        _state.value = _state.value.copy(recognizedText = text)
    }

    fun submitPhotoText(text: String) {
        if (text.isNotBlank()) parse(text)
    }
}

// ======================== UI ========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIScreen(db: AppDatabase, navController: NavController? = null) {
    val vm = remember { AiViewModel(db) }
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    // Vosk offline voice recognition
    val voskEngine = remember { VoskEngine(context) }
    var isRecording by remember { mutableStateOf(false) }
    var voskReady by remember { mutableStateOf(false) }

    // Initialize Vosk engine on first composition
    LaunchedEffect(Unit) {
        voskEngine.initialize(
            onReady = { voskReady = true },
            onError = { vm.setError("语音模型加载失败: $it") }
        )
    }

    // Edit mode state
    var isEditing by remember { mutableStateOf(false) }
    var editCategoryId by remember { mutableIntStateOf(0) }
    var editAccountId by remember { mutableIntStateOf(0) }
    var editAmount by remember { mutableStateOf("") }
    var editType by remember { mutableStateOf("expense") }
    var editDate by remember { mutableStateOf("") }
    var editNote by remember { mutableStateOf("") }
    var editMerchant by remember { mutableStateOf("") }
    var showOcrText by remember { mutableStateOf(true) } // 初始展开让用户看到原文

    // Initialize edit values from AI result
    val aiResult = state.result
    LaunchedEffect(aiResult) {
        if (aiResult != null) {
            val cats = state.categories
            val accs = state.accounts
            val catName = categoryNameMap[aiResult.categoryKey] ?: "其他"
            editCategoryId = cats.find { it.name == catName && it.type == aiResult.type }?.id
                ?: cats.find { it.name == "其他支出" || it.name == "其他收入" }?.id
                ?: cats.firstOrNull()?.id ?: 0
            val accKeywords = accountKeywords.toMap()
            val keywords = accKeywords[aiResult.accountKey] ?: emptyList()
            editAccountId = accs.find { acc -> keywords.any { acc.name.contains(it) } }?.id
                ?: accs.firstOrNull()?.id ?: 0
            editAmount = String.format("%.2f", aiResult.amount)
            editType = aiResult.type
            editDate = aiResult.date
            editNote = aiResult.note ?: ""
            editMerchant = aiResult.merchant ?: ""
            isEditing = false

            // 根据置信度控制OCR文本框折叠
            val avgConf = (aiResult.confidence.amount + aiResult.confidence.type +
                    aiResult.confidence.category + aiResult.confidence.account) / 4f
            showOcrText = avgConf < 0.5f // 低置信度展开，高置信度折叠
        }
    }

    // OCR processing auto-expand
    LaunchedEffect(state.ocrProcessing) {
        if (state.ocrProcessing) showOcrText = true
    }

    // OCR engine for photo text recognition
    val ocrEngine = remember { OcrEngine(context) }

    // Camera launcher
    var photoCaptureUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && photoCaptureUri != null) {
            vm.setPhotoUri(photoCaptureUri)
            val bitmap = try {
                val inputStream = context.contentResolver.openInputStream(photoCaptureUri!!)
                android.graphics.BitmapFactory.decodeStream(inputStream)
            } catch (_: Exception) { null }
            if (bitmap != null) vm.processOcr(bitmap, ocrEngine)
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = vm.createPhotoUri(context)
            photoCaptureUri = uri
            vm.setPhotoUri(uri)
            cameraLauncher.launch(uri)
        }
    }

    // Gallery launcher
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: android.net.Uri? ->
        if (uri != null) {
            vm.setPhotoUri(uri)
            photoCaptureUri = null
            val bitmap = try {
                val inputStream = context.contentResolver.openInputStream(uri)
                android.graphics.BitmapFactory.decodeStream(inputStream)
            } catch (_: Exception) { null }
            if (bitmap != null) vm.processOcr(bitmap, ocrEngine)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && voskReady) {
            isRecording = true
            startVoskListening(voskEngine, vm, onError = { isRecording = false })
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voskEngine.destroy()
            ocrEngine.destroy()
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (navController != null) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Psychology, null, tint = Primary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("AI 智能记账", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text("用文字或语音，一句话完成记账", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(16.dp))
        }

        // Error snackbar
        if (state.error != null) {
            item {
                Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(10.dp), colors = CardDefaults.cardColors(containerColor = ExpenseBg)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Error, null, tint = Expense, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(state.error!!, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Expense)
                        IconButton(onClick = { vm.clearError() }, modifier = Modifier.size(20.dp)) { Icon(Icons.Filled.Close, null, tint = Expense, modifier = Modifier.size(14.dp)) }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        // Processing state
        if (state.isProcessing) {
            item {
                Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(PrimaryBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Psychology, null, tint = Primary, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("AI 思考中...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Primary)
                            Spacer(Modifier.width(8.dp))
                            Text(state.parsingStage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            return@LazyColumn
        }

        // Confirmed state
        if (state.confirmed) {
            item {
                Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(IncomeBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, null, tint = Income, modifier = Modifier.size(32.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("已成功记录", style = MaterialTheme.typography.titleLarge, color = Income, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            return@LazyColumn
        }

        // Result display
        if (state.result != null && !state.isProcessing && !state.confirmed) {
            item {
                if (isEditing) {
                    EditResultForm(
                        type = editType, onTypeChange = { editType = it },
                        amount = editAmount, onAmountChange = { editAmount = it },
                        categoryId = editCategoryId, onCategoryChange = { editCategoryId = it },
                        accountId = editAccountId, onAccountChange = { editAccountId = it },
                        date = editDate, onDateChange = { editDate = it },
                        note = editNote, onNoteChange = { editNote = it },
                        merchant = editMerchant, onMerchantChange = { editMerchant = it },
                        categories = state.categories,
                        accounts = state.accounts,
                        onConfirm = {
                            val amt = editAmount.toDoubleOrNull()
                            if (amt != null && amt > 0 && editCategoryId > 0 && editAccountId > 0) {
                                vm.confirmEdit(amt, editType, editCategoryId, editAccountId, editDate, editNote, editMerchant)
                            }
                        },
                        onCancel = { isEditing = false },
                    )
                } else {
                    AiResultCard(
                        result = state.result!!,
                        categoryName = categoryNameMap[state.result!!.categoryKey] ?: "其他",
                        onEdit = { isEditing = true },
                        onConfirm = { vm.confirm() },
                        onReset = { vm.reset() },
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            return@LazyColumn
        }

        // Mode selector
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ModeCard(
                    icon = Icons.Filled.EditNote, label = "文字输入", desc = "输入一句话描述",
                    color = Primary, bgColor = PrimaryBg,
                    selected = state.mode == "text",
                    onClick = { vm.setMode("text") },
                    modifier = Modifier.weight(1f),
                )
                ModeCard(
                    icon = Icons.Filled.Mic, label = "语音输入", desc = "说出你的消费",
                    color = Color(0xFFF43F5E), bgColor = Color(0xFFFFF1F2),
                    selected = state.mode == "voice",
                    onClick = {
                        if (!voskReady) {
                            vm.setError("语音模型加载中，请稍后")
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            vm.setMode("voice"); isRecording = true
                            startVoskListening(voskEngine, vm, onError = { isRecording = false })
                        } else {
                            vm.setMode("voice")
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                ModeCard(
                    icon = Icons.Filled.CameraAlt, label = "拍照识别", desc = "拍摄或选择照片",
                    color = Color(0xFF8B5CF6), bgColor = Color(0xFFF3E8FF),
                    selected = state.mode == "photo",
                    onClick = { vm.setMode("photo") },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // Text input
        if (state.mode == "text") {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = state.textInput,
                            onValueChange = { vm.setText(it) },
                            placeholder = { Text("例如：今天在公司吃了个兰州拉面花了28块", style = MaterialTheme.typography.bodyMedium) },
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Primary),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("AI 会自动识别金额、分类、账户等信息", style = MaterialTheme.typography.bodySmall, color = TextTertiary, modifier = Modifier.weight(1f))
                            Button(
                                onClick = { vm.parse(state.textInput) },
                                enabled = state.textInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            ) {
                                Text("识别", fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // Voice input
        if (state.mode == "voice") {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(80.dp).clip(CircleShape)
                                .background(if (isRecording) Color(0xFFFFF1F2) else Color(0xFFF8FAFC)),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(onClick = {
                                if (isRecording) {
                                    stopVoskListening(voskEngine)
                                    isRecording = false
                                } else {
                                    if (!voskReady) {
                                        vm.setError("语音模型加载中，请稍后")
                                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        isRecording = true
                                        startVoskListening(voskEngine, vm, onError = { isRecording = false })
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }) {
                                Icon(
                                    if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                    null,
                                    tint = if (isRecording) Color(0xFFF43F5E) else Primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (isRecording) "正在聆听，请说话..." else if (state.voiceText.isNotBlank()) "点击继续录音" else "点击麦克风开始录音",
                            style = MaterialTheme.typography.bodyMedium, color = TextSecondary,
                        )
                        if (state.voiceText.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceLight).padding(12.dp),
                            ) { Text(state.voiceText, style = MaterialTheme.typography.bodyMedium) }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(onClick = { if (voskReady) { isRecording = true; startVoskListening(voskEngine, vm, onError = { isRecording = false }) } }, shape = RoundedCornerShape(10.dp)) { Text("重新录制") }
                                Button(onClick = { vm.parse(state.voiceText) }, shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                                    Icon(Icons.Filled.Psychology, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AI 识别", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // Photo mode
        if (state.mode == "photo") {
            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (state.ocrProcessing) {
                            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Primary)
                                    Spacer(Modifier.height(8.dp))
                                    Text("正在识别图片文字...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        } else if (state.photoUri != null) {
                            // Show photo preview
                            val bitmap = remember(state.photoUri) {
                                try {
                                    val inputStream = context.contentResolver.openInputStream(state.photoUri!!)
                                    android.graphics.BitmapFactory.decodeStream(inputStream)
                                } catch (_: Exception) { null }
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "已选照片",
                                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            // OCR 原始文字 - 可折叠
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { showOcrText = !showOcrText },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (showOcrText) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    null, tint = TextTertiary, modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (showOcrText) "收起识别原文" else "查看识别原文",
                                    style = MaterialTheme.typography.bodySmall, color = TextTertiary,
                                )
                                Spacer(Modifier.weight(1f))
                                if (!showOcrText && state.result != null) {
                                    val avgConf = (state.result!!.confidence.amount + state.result!!.confidence.type +
                                            state.result!!.confidence.category + state.result!!.confidence.account) / 4f
                                    if (avgConf < 0.5f) {
                                        Box(Modifier.clip(RoundedCornerShape(4.dp)).background(ExpenseBg).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                            Text("识别度低，建议检查", fontSize = 10.sp, color = Expense, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                            if (showOcrText) {
                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = state.recognizedText,
                                    onValueChange = { vm.setRecognizedText(it) },
                                    placeholder = { Text("OCR 识别出的原始文字，可修改") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    minLines = 2, maxLines = 4,
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { vm.submitPhotoText(state.recognizedText) },
                                    enabled = state.recognizedText.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                                ) {
                                    Icon(Icons.Filled.Psychology, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("AI 识别", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (state.photoUri == null) {
                            Spacer(Modifier.height(12.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                        val uri = vm.createPhotoUri(context)
                                        photoCaptureUri = uri
                                        vm.setPhotoUri(uri)
                                        cameraLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                            ) {
                                Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("拍照")
                            }
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("相册")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        // Examples
        if (state.mode != "voice" && state.mode != "photo") {
            item {
                Text("试试这样说：", style = MaterialTheme.typography.bodySmall, color = TextTertiary, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
            }
            val examples = listOf(
                "下午三点在星巴克买了一杯拿铁，35元，支付宝",
                "昨天打车回家花了26块",
                "收到项目奖金5000元",
                "早上在便利店买了早餐12块微信支付",
                "交房租3500，招商银行扣款",
                "淘宝买了一双运动鞋289元",
                "周末看了一场电影80块",
                "在药店买了盒感冒药花了23",
                "给猫咪买了袋猫粮89元",
                "理发店剪头发花了45",
                "充了100块话费",
            )
            items(examples) { ex ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { vm.setText(ex); vm.setMode("text") },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = CardLight),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("💡", fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(ex, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ======================== Subcomponents ========================

@Composable
private fun ModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String, desc: String,
    color: Color, bgColor: Color,
    selected: Boolean, onClick: () -> Unit,
    modifier: Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardLight),
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, color) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 1.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(bgColor), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
    }
}

@Composable
private fun AiResultCard(
    result: AiParseResult,
    categoryName: String,
    onEdit: () -> Unit = {},
    onConfirm: () -> Unit,
    onReset: () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, null, tint = Primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("AI 识别结果", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑", tint = Primary, modifier = Modifier.size(18.dp))
                }
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(PrimaryBg).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text("整体可信", fontSize = 10.sp, color = Primary, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Border, thickness = 0.5.dp)
            Spacer(Modifier.height(4.dp))

            // Amount
            ResultFieldRow("金额", result.confidence.amount) {
                Text(
                    "${if (result.type == "expense") "-" else "+"}¥${"%.2f".format(result.amount.coerceAtLeast(0.01))}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (result.type == "expense") Expense else Income,
                )
            }
            // Type
            ResultFieldRow("类型", result.confidence.type) {
                Box(Modifier.clip(RoundedCornerShape(6.dp)).background(if (result.type == "expense") ExpenseBg else IncomeBg).padding(horizontal = 8.dp, vertical = 3.dp)) {
                    Text(if (result.type == "expense") "支出" else "收入", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = if (result.type == "expense") Expense else Income)
                }
            }
            // Category
            ResultFieldRow("分类", result.confidence.category) {
                Text(categoryName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            // Account
            ResultFieldRow("账户", result.confidence.account) {
                Text(result.accountKey.let { k ->
                    when (k) { "acc-ewallet" -> "微信支付"; "acc-alipay" -> "支付宝"; "acc-debit" -> "银行卡"; "acc-credit" -> "信用卡"; else -> "现金" }
                }, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            // Date
            ResultFieldRow("日期", result.confidence.date) {
                Text(result.date, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            // Merchant
            if (result.merchant != null) {
                ResultFieldRow("商家", result.confidence.merchant) {
                    Text(result.merchant, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            // Note
            if (result.note != null) {
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text("备注", Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    Spacer(Modifier.width(8.dp))
                    Text(result.note, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onReset, Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("重新输入")
                }
                Button(onClick = onConfirm, Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("确认记账", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EditResultForm(
    type: String, onTypeChange: (String) -> Unit,
    amount: String, onAmountChange: (String) -> Unit,
    categoryId: Int, onCategoryChange: (Int) -> Unit,
    accountId: Int, onAccountChange: (Int) -> Unit,
    date: String, onDateChange: (String) -> Unit,
    note: String, onNoteChange: (String) -> Unit,
    merchant: String, onMerchantChange: (String) -> Unit,
    categories: List<CategoryEntity>,
    accounts: List<com.yiyoubi.app.data.local.AccountEntity>,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = CardLight)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, null, tint = Primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("编辑识别结果", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Border, thickness = 0.5.dp)
            Spacer(Modifier.height(8.dp))

            // Type toggle
            Text("类型", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = type == "expense", onClick = { onTypeChange("expense") },
                    label = { Text("支出") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ExpenseBg, selectedLabelColor = Expense))
                FilterChip(selected = type == "income", onClick = { onTypeChange("income") },
                    label = { Text("收入") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = IncomeBg, selectedLabelColor = Income))
            }

            Spacer(Modifier.height(10.dp))

            // Amount
            Text("金额", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = amount, onValueChange = onAmountChange,
                placeholder = { Text("0.00") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp), prefix = { Text("¥") })

            Spacer(Modifier.height(10.dp))

            // Category
            Text("分类", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            var catExpanded by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { catExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text(categories.find { it.id == categoryId }?.name ?: "选择分类",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    categories.filter { it.type == type && it.isActive == 1 }.forEach { c ->
                        DropdownMenuItem(text = { Text(c.name) }, onClick = { onCategoryChange(c.id); catExpanded = false })
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Account
            Text("账户", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            var accExpanded by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { accExpanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Text(accounts.find { it.id == accountId }?.name ?: "选择账户",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                    accounts.forEach { a ->
                        DropdownMenuItem(text = { Text(a.name) }, onClick = { onAccountChange(a.id); accExpanded = false })
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Date
            Text("日期", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = date, onValueChange = onDateChange,
                placeholder = { Text("yyyy-MM-dd") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp))

            Spacer(Modifier.height(10.dp))

            // Merchant
            Text("商家", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = merchant, onValueChange = onMerchantChange,
                placeholder = { Text("消费场所（可选）") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp))

            Spacer(Modifier.height(10.dp))

            // Note
            Text("备注", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(value = note, onValueChange = onNoteChange,
                placeholder = { Text("备注（可选）") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp))

            Spacer(Modifier.height(16.dp))

            val valid = amount.toDoubleOrNull() != null && amount.toDouble() > 0 && categoryId > 0 && accountId > 0
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Close, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("取消")
                }
                Button(onClick = onConfirm, enabled = valid, modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Primary)) {
                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("确认记账", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ResultFieldRow(label: String, confidence: Float, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        Spacer(Modifier.width(8.dp))
        content()
        Spacer(Modifier.weight(1f))
        ConfidenceBadge(confidence)
    }
}

@Composable
private fun ConfidenceBadge(score: Float) {
    val (color, label) = when {
        score >= 0.85f -> Pair(Income, "高")
        score >= 0.6f -> Pair(Amber, "中")
        else -> Pair(Expense, "低")
    }
    Box(Modifier.clip(RoundedCornerShape(4.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
        Text(label, fontSize = 10.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

// ======================== Vosk Voice Helpers ========================

private fun startVoskListening(engine: VoskEngine, vm: AiViewModel, onError: () -> Unit = {}) {
    engine.startListening(object : VoskCallback {
        override fun onPartialResult(text: String) { vm.setVoiceText(text) }
        override fun onFinalResult(text: String) { vm.setVoiceText(text) }
        override fun onError(message: String) {
            vm.setError(message)
            onError()
        }
    })
}

private fun stopVoskListening(engine: VoskEngine) {
    engine.stopListening()
}
