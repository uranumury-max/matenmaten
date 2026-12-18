package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class MatnVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var currentFilePath: String? = null
    var isRecording: Boolean = false
        private set

    fun startRecording(filePrefix: String): Result<String> {
        stopRecording()
        return runCatching {
            val dir = File(context.filesDir, "audio").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentFilePath = outFile.absolutePath
            isRecording = true
            outFile.absolutePath
        }.onFailure {
            stopRecording()
        }
    }

    fun stopRecording(): String? {
        val path = currentFilePath
        isRecording = false
        try {
            recorder?.stop()
        } catch (_: Throwable) {
        }
        try {
            recorder?.release()
        } catch (_: Throwable) {
        }
        recorder = null
        currentFilePath = null
        return path?.takeIf { File(it).exists() && File(it).length() > 0L }
    }
}
