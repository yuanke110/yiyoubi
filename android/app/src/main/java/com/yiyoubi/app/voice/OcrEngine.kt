package com.yiyoubi.app.voice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

class OcrEngine(private val context: Context) {

    companion object {
        private const val LANG = "chi_sim"
        private const val MAX_IMAGE_SIZE = 2048
    }

    private var api: TessBaseAPI? = null
    private var initialized = false

    fun ensureInitialized(): Boolean {
        if (initialized) return true
        return try {
            copyTrainedData()
            val datapath = File(context.filesDir, "tesseract").absolutePath + "/"
            val tess = TessBaseAPI()
            tess.init(datapath, LANG)
            tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
            api = tess
            initialized = true
            true
        } catch (e: Exception) {
            initialized = false
            false
        }
    }

    fun recognizeText(bitmap: Bitmap): String? {
        val tess = api ?: return null
        return try {
            // Preprocess bitmap for better OCR accuracy
            val processed = preprocessBitmap(bitmap)
            tess.setImage(processed)
            tess.getUTF8Text()?.trim()?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Decode a bitmap from file path with automatic downscaling to MAX_IMAGE_SIZE
     */
    fun decodeBitmap(imagePath: String): Bitmap? {
        return try {
            // First decode just the bounds
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imagePath, opts)

            val (width, height) = opts.outWidth to opts.outHeight
            var sampleSize = 1
            while (width / sampleSize > MAX_IMAGE_SIZE || height / sampleSize > MAX_IMAGE_SIZE) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(imagePath, decodeOpts)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Preprocess bitmap for OCR: resize if too large, convert to grayscale
     */
    private fun preprocessBitmap(original: Bitmap): Bitmap {
        val scaled = scaleToMax(original, MAX_IMAGE_SIZE)
        val gray = toGrayscale(scaled)
        val contrasted = contrastStretch(gray)
        return adaptiveThreshold(contrasted)
    }

    private fun scaleToMax(bitmap: Bitmap, maxSize: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxSize && height <= maxSize) return bitmap

        val ratio = minOf(maxSize.toFloat() / width, maxSize.toFloat() / height)
        val newWidth = (width * ratio).toInt().coerceAtLeast(1)
        val newHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val config = bitmap.config ?: Bitmap.Config.ARGB_8888
        val grayscale = Bitmap.createBitmap(bitmap.width, bitmap.height, config)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (i in pixels.indices) {
            val pixel = pixels[i]
            val gray = (0.299 * ((pixel shr 16) and 0xFF) +
                    0.587 * ((pixel shr 8) and 0xFF) +
                    0.114 * (pixel and 0xFF)).toInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
        }

        grayscale.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return grayscale
    }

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
        val windowSize = 15
        val offset = 10

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val pixel = pixels[idx]
                val gray = (pixel shr 16) and 0xFF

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

    fun destroy() {
        try {
            api?.recycle()
        } catch (_: Exception) {}
        api = null
        initialized = false
    }

    private fun copyTrainedData() {
        val targetDir = File(context.filesDir, "tesseract/tessdata")
        val targetFile = File(targetDir, "${LANG}.traineddata")
        if (targetFile.exists()) return
        targetDir.mkdirs()
        try {
            context.assets.open("tessdata/${LANG}.traineddata").use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            throw RuntimeException("无法复制OCR训练数据: ${e.message}", e)
        }
    }
}
