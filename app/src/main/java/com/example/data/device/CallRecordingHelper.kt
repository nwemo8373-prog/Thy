package com.example.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallRecordingHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(phoneNumber: String): Result<File> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return Result.failure(IllegalStateException("RECORD_AUDIO permission is required for call recording."))
        }
        stopRecording()

        val dir = File(context.filesDir, "recordings").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeDigits = phoneNumber.filter { it.isDigit() }.ifBlank { "unknown" }
        val outFile = File(dir, "callix_${safeDigits}_$stamp.m4a")

        val audioSources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.MIC,
        )

        var lastError: Throwable? = null
        for (source in audioSources) {
            val candidate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            val started = runCatching {
                candidate.setAudioSource(source)
                candidate.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                candidate.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                candidate.setAudioEncodingBitRate(96_000)
                candidate.setAudioSamplingRate(44_100)
                candidate.setOutputFile(outFile.absolutePath)
                candidate.prepare()
                candidate.start()
            }
            if (started.isSuccess) {
                recorder = candidate
                currentFile = outFile
                return Result.success(outFile)
            } else {
                lastError = started.exceptionOrNull()
                runCatching { candidate.release() }
                Log.w("CallRecorder", "Audio source $source failed: ${lastError?.message}")
            }
        }
        runCatching { if (outFile.exists()) outFile.delete() }
        return Result.failure(
            lastError ?: IllegalStateException("Android 10+ OS restricts carrier call audio capture on this device."),
        )
    }

    fun stopRecording(): File? {
        val active = recorder ?: return null
        recorder = null
        runCatching { active.stop() }
        runCatching { active.reset() }
        runCatching { active.release() }
        val finished = currentFile
        currentFile = null
        return finished?.takeIf { it.exists() && it.length() > 0L }
    }
}
