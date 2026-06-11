package com.yiyoubi.app.voice

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

sealed class VoiceState {
    data object Uninitialized : VoiceState()
    data object Initializing : VoiceState()
    data object Ready : VoiceState()
    data object Listening : VoiceState()
    data class Error(val message: String) : VoiceState()
}

interface VoskCallback {
    fun onPartialResult(text: String)
    fun onFinalResult(text: String)
    fun onError(message: String)
}

class VoskEngine(private val context: Context) {

    companion object {
        private const val MODEL_NAME = "vosk-model-small-cn-0.22"
        private const val SAMPLE_RATE = 16000
    }

    @Volatile
    var state: VoiceState = VoiceState.Uninitialized
        private set

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private var audioRecord: AudioRecord? = null
    private val isListening = AtomicBoolean(false)
    private var recordingThread: Thread? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun initialize(onReady: () -> Unit, onError: (String) -> Unit) {
        state = VoiceState.Initializing
        Thread {
            try {
                val modelDir = ModelManager.getModelDir(context)
                if (!modelDir.exists()) {
                    modelDir.mkdirs()
                    copyAssetsDir(MODEL_NAME, modelDir)
                }
                model = Model(modelDir.absolutePath)
                state = VoiceState.Ready
                mainHandler.post(onReady)
            } catch (e: Exception) {
                state = VoiceState.Error(e.message ?: "初始化失败")
                mainHandler.post { onError(e.message ?: "语音模型初始化失败") }
            }
        }.start()
    }

    fun startListening(callback: VoskCallback) {
        val m = model ?: run {
            callback.onError("语音模型未就绪")
            return
        }

        recognizer = Recognizer(m, SAMPLE_RATE.toFloat())
        val bufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )

        if (bufferSize == AudioRecord.ERROR || bufferSize == AudioRecord.ERROR_BAD_VALUE) {
            callback.onError("录音初始化失败")
            return
        }

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize * 2,
        )

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            callback.onError("麦克风不可用")
            return
        }

        audioRecord?.startRecording()
        isListening.set(true)
        state = VoiceState.Listening

        recordingThread = Thread {
            val byteBuf = ByteArray(bufferSize)
            while (isListening.get()) {
                val readBytes = try {
                    audioRecord?.read(byteBuf, 0, byteBuf.size) ?: -1
                } catch (_: Exception) { break }
                if (readBytes > 0) {
                    val isEndpoint = recognizer?.acceptWaveForm(byteBuf, readBytes) ?: false
                    if (isEndpoint) {
                        // End of utterance detected
                        val raw = recognizer?.getResult() ?: ""
                        val text = parseVoskJson(raw)
                        if (text.isNotBlank()) {
                            mainHandler.post { callback.onFinalResult(text) }
                        }
                    } else {
                        // Partial result
                        val raw = recognizer?.getPartialResult() ?: ""
                        val text = parseVoskJson(raw)
                        if (text.isNotBlank()) {
                            mainHandler.post { callback.onPartialResult(text) }
                        }
                    }
                }
            }
            // Finalize - flush remaining audio
            val finalRaw = recognizer?.getFinalResult() ?: ""
            val finalText = parseVoskJson(finalRaw)
            if (finalText.isNotBlank()) {
                mainHandler.post { callback.onFinalResult(finalText) }
            }
            cleanupAudio()
        }.also { it.start() }
    }

    fun stopListening() {
        isListening.set(false)
        // Stop AudioRecord to unblock read() in the recording thread
        try { audioRecord?.stop() } catch (_: Exception) {}
        recordingThread?.join(2000)
        recordingThread = null
    }

    fun destroy() {
        stopListening()
    }

    fun releaseModel() {
        model?.close()
        model = null
        state = VoiceState.Uninitialized
    }

    private fun cleanupAudio() {
        val ar = audioRecord
        if (ar != null) {
            try {
                if (ar.recordingState == AudioRecord.RECORDSTATE_RECORDING) ar.stop()
                ar.release()
            } catch (_: Exception) {}
        }
        audioRecord = null
        val rec = recognizer
        if (rec != null) {
            try { rec.close() } catch (_: Exception) {}
        }
        recognizer = null
        state = VoiceState.Ready
    }

    private fun parseVoskJson(json: String): String {
        return try {
            val obj = JSONObject(json)
            val text = obj.optString("text", "")
                .ifBlank { obj.optString("partial", "") }
            // Remove spaces between CJK characters inserted by Vosk
            text.replace(Regex("(?<=[\\u4e00-\\u9fff\\d])\\s+(?=[\\u4e00-\\u9fff\\d])"), "")
                .trim()
        } catch (_: Exception) { "" }
    }

    private fun copyAssetsDir(assetDir: String, targetDir: File) {
        val entries = context.assets.list(assetDir) ?: return
        for (entry in entries) {
            val assetPath = "$assetDir/$entry"
            val targetFile = File(targetDir, entry)
            val subEntries = context.assets.list(assetPath)
            when {
                subEntries != null && subEntries.isNotEmpty() -> {
                    targetFile.mkdirs()
                    copyAssetsDir(assetPath, targetFile)
                }
                subEntries != null -> targetFile.mkdirs() // empty dir
                else -> {
                    // Regular file
                    context.assets.open(assetPath).use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }
}
