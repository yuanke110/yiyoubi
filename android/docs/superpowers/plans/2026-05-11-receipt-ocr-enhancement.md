# 小票OCR识别增强 实施计划

> **For agentic workers:** Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 拍照/选图后自动完成 OCR → 小票文字解析 → AI 语义理解 → 展示结果，用户无需手动输入文字。

**方案：** 增强 OcrEngine 图像预处理（自适应二值化），新增 ReceiptTextProcessor 从 OCR 原始文本提取结构化字段并组装为自然语言句子，输入 smartParse()。

**修改文件：** 3个（1修改 + 1新增 + 1修改）

---

### Task 1: 增强 OcrEngine 图像预处理

**文件：**
- 修改: `voice/OcrEngine.kt`

- [ ] **Step 1: 在 OcrEngine 中添加自适应二值化和对比度增强**

  `preprocessBitmap()` 当前流程：缩放 → 灰度化。改为：缩放 → 灰度化 → 对比度拉伸 → 自适应二值化。

  在 `OcrEngine.kt` 中 `toGrayscale()` 方法之后添加两个新方法：

  ```kotlin
  /**
   * 自适应二值化 - 使用滑动窗口局部阈值，对小票热敏纸效果佳
   */
  private fun adaptiveThreshold(bitmap: Bitmap): Bitmap {
      val config = bitmap.config ?: Bitmap.Config.ARGB_8888
      val result = Bitmap.createBitmap(bitmap.width, bitmap.height, config)
      val pixels = IntArray(bitmap.width * bitmap.height)
      bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
      
      val width = bitmap.width
      val height = bitmap.height
      val windowSize = 15 // 滑动窗口大小
      val offset = 10     // 阈值偏移量
      
      for (y in 0 until height) {
          for (x in 0 until width) {
              val idx = y * width + x
              val pixel = pixels[idx]
              val gray = (pixel shr 16) and 0xFF // 已经是灰度图，RGB 值相同
              
              // 计算局部均值
              var sum = 0
              var count = 0
              val halfWin = windowSize / 2
              for (wy in (-halfWin..halfWin)) {
                  for (wx in (-halfWin..halfWin)) {
                      val ny = (y + wy).coerceIn(0, height - 1)
                      val nx = (x + wx).coerceIn(0, width - 1)
                      val nIdx = ny * width + nx
                      val nGray = (pixels[nIdx] shr 16) and 0xFF
                      sum += nGray
                      count++
                  }
              }
              val localMean = sum / count
              val threshold = localMean - offset
              
              val newGray = if (gray >= threshold) 255 else 0
              pixels[idx] = (0xFF shl 24) or (newGray shl 16) or (newGray shl 8) or newGray
          }
      }
      
      result.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
      return result
  }

  /**
   * 对比度拉伸 - 增强黑白对比
   */
  private fun contrastStretch(bitmap: Bitmap): Bitmap {
      val config = bitmap.config ?: Bitmap.Config.ARGB_8888
      val result = Bitmap.createBitmap(bitmap.width, bitmap.height, config)
      val pixels = IntArray(bitmap.width * bitmap.height)
      bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
      
      // 统计直方图
      var minGray = 255
      var maxGray = 0
      for (pixel in pixels) {
          val gray = (pixel shr 16) and 0xFF
          if (gray < minGray) minGray = gray
          if (gray > maxGray) maxGray = gray
      }
      
      val range = (maxGray - minGray).coerceAtLeast(1)
      for (i in pixels.indices) {
          val gray = (pixels[i] shr 16) and 0xFF
          val stretched = ((gray - minGray) * 255 / range).coerceIn(0, 255)
          pixels[i] = (0xFF shl 24) or (stretched shl 16) or (stretched shl 8) or stretched
      }
      
      result.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
      return result
  }
  ```

  修改 `preprocessBitmap()` 方法串联调用：

  ```kotlin
  private fun preprocessBitmap(original: Bitmap): Bitmap {
      // Step 1: Resize if too large
      val scaled = scaleToMax(original, MAX_IMAGE_SIZE)
      // Step 2: Convert to grayscale
      val gray = toGrayscale(scaled)
      // Step 3: Contrast stretch
      val contrasted = contrastStretch(gray)
      // Step 4: Adaptive threshold
      return adaptiveThreshold(contrasted)
  }
  ```

- [ ] **Step 2: 确认编译通过**

  运行: `cd E:/vscode/项目/又一笔/android && ./gradlew :app:compileDebugKotlin 2>&1 | tail -20`
  预期: BUILD SUCCESSFUL

---

### Task 2: 新增 ReceiptTextProcessor

**文件：**
- 创建: `voice/ReceiptTextProcessor.kt`

- [ ] **Step 1: 创建 ReceiptTextProcessor.kt**

  完整内容：

  ```kotlin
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

      /**
       * 主入口：接收 OCR 原始文本，返回格式化后的自然语言描述
       */
      fun process(ocrText: String): String {
          val data = extractData(ocrText)
          return formatToSentence(data)
      }

      /**
       * 从 OCR 文本提取结构化数据
       */
      fun extractData(ocrText: String): ReceiptData {
          val lines = ocrText.lines().map { it.trim() }.filter { it.isNotBlank() }
          if (lines.isEmpty()) return ReceiptData()

          // 1. 提取金额 - 从后往前找，小票金额通常在底部
          val amount = extractAmount(ocrText)

          // 2. 提取日期
          val date = extractDate(ocrText)

          // 3. 提取支付方式
          val payment = extractPayment(ocrText)

          // 4. 提取商家名称 - 通常是前几行中非金额非日期非支付相关的行
          val merchant = extractMerchant(lines, payment, date != null)

          // 5. 提取商品明细（不含金额的行，作为备注参考）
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
                  // 取最后一个匹配（小票金额通常在底部）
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

      private fun extractMerchant(lines: List<String>, payment: String?, hasDate: Boolean): String? {
          for (line in lines) {
              val cleaned = line.replace(Regex("[\\d\\s()（）\\[\\]【】\\-—:：]+"), "").trim()
              if (cleaned.length < 2 || cleaned.length > 30) continue
              // 排除金额行、日期行、支付行、常见非商家行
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

      /**
       * 将结构化数据组装为自然语言句子
       */
      fun formatToSentence(data: ReceiptData): String {
          val amount = data.amount ?: return ""
          val sb = StringBuilder()

          when {
              // 高置信度：有商家+金额
              data.merchant != null && amount > 0 -> {
                  sb.append("在${data.merchant}消费了${"%.0f".format(amount)}元")
              }
              // 中置信度：仅有金额
              amount > 0 -> {
                  sb.append("消费了${"%.0f".format(amount)}元")
              }
          }

          if (data.payment != null && sb.isNotEmpty()) {
              val paymentMap = mapOf("微信支付" to "微信", "支付宝" to "支付宝",
                  "现金支付" to "现金", "银行卡" to "银行卡", "信用卡" to "信用卡")
              val shortPayment = paymentMap[data.payment] ?: data.payment
              sb.append("，用${shortPayment}支付")
          }

          val result = sb.toString().trimEnd('，', '。')
          return result.ifBlank { "${"%.0f".format(amount)}元" }
      }
  }
  ```

- [ ] **Step 2: 确认编译通过**

  运行: `cd E:/vscode/项目/又一笔/android && ./gradlew :app:compileDebugKotlin 2>&1 | tail -20`
  预期: BUILD SUCCESSFUL

---

### Task 3: 集成 ReceiptTextProcessor 到 ViewModel 和 UI

**文件：**
- 修改: `ui/screens/ai/AIScreen.kt`

- [ ] **Step 1: 在 processOcr() 中集成小票后处理器**

  在 `AiViewModel.processOcr()` 方法中，OCR 识别完成后、`parse()` 调用之前，加入 `ReceiptTextProcessor` 处理：

  找到 `AIScreen.kt` 约第 540 行附近，在 `processOcr()` 方法中：

  当前代码：
  ```kotlin
  val text = ocrEngine.recognizeText(bitmap)
  val recognized = text?.trim() ?: ""
  _state.value = _state.value.copy(
      ocrProcessing = false,
      recognizedText = recognized,
  )
  // 自动提交OCR识别的文字到AI语义解析引擎
  if (recognized.isNotBlank()) {
      kotlinx.coroutines.withContext(Dispatchers.Main) {
          parse(recognized)
      }
  }
  ```

  修改为：
  ```kotlin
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
  ```

- [ ] **Step 2: 整合 Build 确认**

  运行: `cd E:/vscode/项目/又一笔/android && ./gradlew :app:assembleDebug 2>&1 | tail -30`
  预期: BUILD SUCCESSFUL

---

### Task 4: UI 微调 - 折叠 OCR 文本框，低置信度展开提示

**文件：**
- 修改: `ui/screens/ai/AIScreen.kt`

- [ ] **Step 1: 添加 OCR 文本框折叠状态控制**

  在 AIScreen Composable 中，找到 photo mode 的 UI 代码段（约第 922-1011 行）。当前拍照后总是显示一个可编辑的文本框。修改为：

  - OCR 完成后文本框默认折叠，只显示一个"查看识别原文"的展开按钮
  - 如果解析器返回的置信度整体较低（`result.confidence` 的几个字段平均值 < 0.5），**自动展开**文本框并提示"识别结果不太确定，请检查或修改后重试"
  - 用户随时可以展开文本框查看/修改 OCR 原始文字，点击"AI 识别"重新提交

  添加状态变量：
  ```kotlin
  var showOcrText by remember { mutableStateOf(true) } // 初始拍照后默认展开让用户看到原文
  ```

  在收到 AI 结果后自动折叠（在 `LaunchedEffect(aiResult)` 中加）：
  ```kotlin
  // 当 AI 解析完成且有结果时，折叠 OCR 文本框
  if (aiResult != null) {
      val avgConf = (aiResult.confidence.amount + aiResult.confidence.type +
              aiResult.confidence.category + aiResult.confidence.account) / 4f
      showOcrText = avgConf < 0.5f // 低置信度展开，高置信度折叠
  }
  ```

  在 OCR 处理后、解析完成前始终显示文本框：
  ```kotlin
  if (state.ocrProcessing) showOcrText = true
  ```

- [ ] **Step 2: 修改 photo mode 的 UI 布局**

  将当前照片模式中的 OutlinedTextField（OCR识别文字输入框）+ "AI 识别"按钮区域包裹在折叠控制中：

  找到约第 953-974 行：
  ```kotlin
  // Manual text input for what's in the photo
  OutlinedTextField(...)
  ...
  Button(onClick = { vm.submitPhotoText(state.recognizedText) }, ...) { ... }
  ```

  替换为：
  ```kotlin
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
  ```

  需要添加 import：
  ```kotlin
  import androidx.compose.foundation.clickable
  ```
  （确认该 import 已存在）

  注意 `Icons.Filled.ExpandLess` 和 `Icons.Filled.ExpandMore` 来自 material.icons — 已经是全局 import。

- [ ] **Step 3: 编译确认**

  运行: `cd E:/vscode/项目/又一笔/android && ./gradlew :app:compileDebugKotlin 2>&1 | tail -20`
  预期: BUILD SUCCESSFUL

---

### Task 5: 自测验证

- [ ] **Step 1: 验证 ReceiptTextProcessor 处理典型小票文本**

  通过手动执行单元验证逻辑。在 `ReceiptTextProcessor.kt` 中添加一个 main 风格的测试函数（临时），或后续通过 APK 安装验证。

  验证用例（可以在代码中暂时添加 `@Test` 或通过 log 验证）：

  | 输入 | 预期输出 |
  |------|---------|
  | "星巴克咖啡\n中杯拿铁\n合计: ¥35.00\n2024-01-15\n微信支付" | "在星巴克咖啡消费了35元，用微信支付" |
  | "美团外卖订单\n鱼香肉丝饭 x1\n总计: 28.50\n支付宝" | "在美团外卖订单消费了29元，用支付宝支付" |
  | "超市购物小票\n牛奶 12.50\n面包 8.00\n总计: 20.50" | "在超市购物小票消费了21元" |
  | "合计: ¥128.00" | "消费了128元" |
  | 空字符串 | "" |

- [ ] **Step 2: 最终完整 APK 构建**

  运行: `cd E:/vscode/项目/又一笔/android && ./gradlew :app:assembleDebug 2>&1 | tail -10`
  预期: BUILD SUCCESSFUL，APK 生成在 `app/build/outputs/apk/debug/app-debug.apk`
