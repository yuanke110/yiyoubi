package com.yiyoubi.app.voice

import android.content.Context
import java.io.File

object ModelManager {
    private const val MODEL_NAME = "vosk-model-small-cn-0.22"

    fun isModelReady(context: Context): Boolean = getModelDir(context).exists()

    fun getModelDir(context: Context): File =
        File(context.filesDir, "vosk-models/$MODEL_NAME")
}
