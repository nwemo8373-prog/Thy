package com.example.data

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import com.example.domain.model.VoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real-time PCM audio voice modulator using AudioRecord + AudioTrack
 * when RECORD_AUDIO permission is granted. Applies live pitch resampling,
 * optional ring-modulation robot effect, and delay-buffer echo.
 */
class VoiceChangerEngine {

    private var activeJob: Job? = null
    private val _isLiveAudioActive = MutableStateFlow(false)
    val isLiveAudioActive = _isLiveAudioActive.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel = _micLevel.asStateFlow()

    @Volatile
    private var currentPitch: Float = 1.0f

    @Volatile
    private var currentEcho: Float = 0.0f

    @Volatile
    private var robotMode: Boolean = false

    fun updateParameters(preset: VoicePreset, pitchSlider: Float) {
        currentPitch = pitchSlider.coerceIn(0.55f, 1.75f)
        currentEcho = preset.echoAmount
        robotMode = preset.robotize
    }

    @SuppressLint("MissingPermission")
    fun startLivePreview(scope: CoroutineScope) {
        if (activeJob?.isActive == true) return
        activeJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16000
            val minRecBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minRecBuf * 2,
                )
            } catch (e: Exception) {
                Log.w("VoiceChangerEngine", "AudioRecord unavailable: ${e.message}")
                null
            }

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                _isLiveAudioActive.value = false
                return@launch
            }

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minRecBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w("VoiceChangerEngine", "AudioTrack unavailable: ${e.message}")
                null
            }

            if (track == null) {
                recorder.release()
                _isLiveAudioActive.value = false
                return@launch
            }

            val inputBuf = ShortArray(1024)
            val outputBuf = ShortArray(1024)
            val echoRing = ShortArray(sampleRate / 3)
            var echoIdx = 0
            var carrierPhase = 0.0

            try {
                recorder.startRecording()
                track.play()
                _isLiveAudioActive.value = true

                while (isActive) {
                    val read = recorder.read(inputBuf, 0, inputBuf.size)
                    if (read <= 0) continue

                    val pitch = currentPitch
                    val echo = currentEcho
                    val robot = robotMode
                    var peak = 0

                    for (i in 0 until read) {
                        val srcPos = ((i * pitch).roundToInt()).coerceIn(0, read - 1)
                        var sample = inputBuf[srcPos].toFloat()

                        if (robot) {
                            val mod = kotlin.math.sin(carrierPhase)
                            carrierPhase += 2.0 * Math.PI * 55.0 / sampleRate
                            sample *= (0.4f + 0.6f * mod.toFloat())
                        }

                        if (echo > 0.02f) {
                            val delayed = echoRing[echoIdx].toFloat()
                            sample += delayed * echo
                            echoRing[echoIdx] = sample.coerceIn(-32767f, 32767f).toInt().toShort()
                            echoIdx = (echoIdx + 1) % echoRing.size
                        }

                        val clamped = sample.coerceIn(-32767f, 32767f).toInt().toShort()
                        outputBuf[i] = clamped
                        val a = abs(clamped.toInt())
                        if (a > peak) peak = a
                    }

                    _micLevel.value = (peak / 20000f).coerceIn(0f, 1f)
                    track.write(outputBuf, 0, read)
                }
            } catch (e: Exception) {
                Log.w("VoiceChangerEngine", "Audio DSP loop ended: ${e.message}")
            } finally {
                _isLiveAudioActive.value = false
                _micLevel.value = 0f
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        _isLiveAudioActive.value = false
        _micLevel.value = 0f
    }
}
