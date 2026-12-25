package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.TtsSynthesisPayload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class PlaybackStatus {
    IDLE,
    PLAYING,
    PAUSED,
    COMPLETED
}

enum class AudioEngineMode {
    DEVICE_TTS,
    SIMULATED_PREVIEW
}

data class PlaybackState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val progress: Float = 0f,
    val elapsedMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val engineMode: AudioEngineMode = AudioEngineMode.DEVICE_TTS
)

/**
 * Plays synthesized speech automatically using Android's on-device TextToSpeech engine
 * in preview mode, with a clean progress-driven fallback when an emulator lacks a TTS voice.
 */
class ExpressiveSpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var ttsFailed = false
    private var pendingPlayRequest: Pair<TtsSynthesisPayload, Float>? = null
    private var currentPayload: TtsSynthesisPayload? = null
    private var currentSpeed: Float = 1.0f
    private var activeUtteranceId: String? = null
    private var progressJob: Job? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                scope.launch {
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts
                        val frResult = engine?.setLanguage(Locale.FRENCH)
                        if (frResult == TextToSpeech.LANG_MISSING_DATA ||
                            frResult == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            engine?.setLanguage(Locale.getDefault())
                        }
                        attachProgressListener(engine)
                        isTtsReady = true
                        _playbackState.value = _playbackState.value.copy(
                            engineMode = AudioEngineMode.DEVICE_TTS
                        )
                        pendingPlayRequest?.let { (payload, speed) ->
                            pendingPlayRequest = null
                            play(payload, speed)
                        }
                    } else {
                        ttsFailed = true
                        _playbackState.value = _playbackState.value.copy(
                            engineMode = AudioEngineMode.SIMULATED_PREVIEW
                        )
                        pendingPlayRequest?.let { (payload, speed) ->
                            pendingPlayRequest = null
                            playSimulated(payload, speed, startElapsedMs = 0L)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to initialize Android TextToSpeech; using simulated playback.", e)
            ttsFailed = true
            _playbackState.value = _playbackState.value.copy(
                engineMode = AudioEngineMode.SIMULATED_PREVIEW
            )
        }
    }

    private fun attachProgressListener(engine: TextToSpeech?) {
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                // Progress timer started immediately on speak() for responsive waveform animation.
            }

            override fun onDone(utteranceId: String?) {
                scope.launch {
                    if (utteranceId == activeUtteranceId) {
                        progressJob?.cancel()
                        val total = _playbackState.value.totalDurationMs
                        _playbackState.value = _playbackState.value.copy(
                            status = PlaybackStatus.COMPLETED,
                            progress = 1f,
                            elapsedMs = total
                        )
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleTtsError(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleTtsError(utteranceId)
            }
        })
    }

    private fun handleTtsError(utteranceId: String?) {
        scope.launch {
            if (utteranceId == activeUtteranceId) {
                Log.w(TAG, "Device TTS failed for utterance; continuing with visual playback.")
                val payload = currentPayload ?: return@launch
                ttsFailed = true
                playSimulated(
                    payload = payload,
                    speed = currentSpeed,
                    startElapsedMs = _playbackState.value.elapsedMs
                )
            }
        }
    }

    fun play(payload: TtsSynthesisPayload, speed: Float = 1.0f) {
        currentPayload = payload
        currentSpeed = speed
        progressJob?.cancel()

        if (!isTtsReady && !ttsFailed) {
            pendingPlayRequest = payload to speed
            val adjustedDuration = adjustedDuration(payload.estimatedDurationMs, speed)
            _playbackState.value = PlaybackState(
                status = PlaybackStatus.PLAYING,
                progress = 0f,
                elapsedMs = 0L,
                totalDurationMs = adjustedDuration,
                engineMode = AudioEngineMode.DEVICE_TTS
            )
            return
        }

        if (ttsFailed || tts == null) {
            playSimulated(payload, speed, startElapsedMs = 0L)
            return
        }

        val engine = tts ?: return
        val utteranceId = UUID.randomUUID().toString()
        activeUtteranceId = utteranceId

        val effectiveRate = (payload.voice.previewRateMultiplier * speed).coerceIn(0.65f, 1.5f)
        engine.setPitch(payload.voice.previewPitch)
        engine.setSpeechRate(effectiveRate)

        val speakResult = engine.speak(
            payload.spokenText,
            TextToSpeech.QUEUE_FLUSH,
            null,
            utteranceId
        )

        if (speakResult == TextToSpeech.ERROR) {
            ttsFailed = true
            playSimulated(payload, speed, startElapsedMs = 0L)
            return
        }

        val totalMs = adjustedDuration(payload.estimatedDurationMs, effectiveRate)
        startProgressTicker(
            totalDurationMs = totalMs,
            startElapsedMs = 0L,
            mode = AudioEngineMode.DEVICE_TTS,
            completeAtEnd = false
        )
    }

    fun pause() {
        if (_playbackState.value.status != PlaybackStatus.PLAYING) return
        progressJob?.cancel()
        activeUtteranceId = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS on pause", e)
        }
        _playbackState.value = _playbackState.value.copy(status = PlaybackStatus.PAUSED)
    }

    fun resumeOrReplay(speed: Float) {
        val payload = currentPayload ?: return
        currentSpeed = speed
        val current = _playbackState.value
        if (current.status == PlaybackStatus.PAUSED &&
            (ttsFailed || current.engineMode == AudioEngineMode.SIMULATED_PREVIEW)
        ) {
            playSimulated(payload, speed, startElapsedMs = current.elapsedMs)
        } else {
            // Android TextToSpeech does not natively seek mid-utterance, so restart cleanly.
            play(payload, speed)
        }
    }

    fun stop() {
        pendingPlayRequest = null
        progressJob?.cancel()
        activeUtteranceId = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _playbackState.value = _playbackState.value.copy(
            status = PlaybackStatus.IDLE,
            progress = 0f,
            elapsedMs = 0L
        )
    }

    private fun playSimulated(
        payload: TtsSynthesisPayload,
        speed: Float,
        startElapsedMs: Long
    ) {
        activeUtteranceId = null
        val effectiveRate = (payload.voice.previewRateMultiplier * speed).coerceIn(0.65f, 1.5f)
        val totalMs = adjustedDuration(payload.estimatedDurationMs, effectiveRate)
        startProgressTicker(
            totalDurationMs = totalMs,
            startElapsedMs = startElapsedMs.coerceIn(0L, totalMs),
            mode = AudioEngineMode.SIMULATED_PREVIEW,
            completeAtEnd = true
        )
    }

    private fun startProgressTicker(
        totalDurationMs: Long,
        startElapsedMs: Long,
        mode: AudioEngineMode,
        completeAtEnd: Boolean
    ) {
        progressJob?.cancel()
        val safeTotal = totalDurationMs.coerceAtLeast(1_000L)
        _playbackState.value = PlaybackState(
            status = PlaybackStatus.PLAYING,
            progress = (startElapsedMs.toFloat() / safeTotal).coerceIn(0f, 1f),
            elapsedMs = startElapsedMs,
            totalDurationMs = safeTotal,
            engineMode = mode
        )

        progressJob = scope.launch {
            var elapsed = startElapsedMs
            val stepMs = 60L
            while (isActive && elapsed < safeTotal) {
                delay(stepMs)
                elapsed = (elapsed + stepMs).coerceAtMost(safeTotal)
                val fraction = if (completeAtEnd) {
                    (elapsed.toFloat() / safeTotal).coerceIn(0f, 1f)
                } else {
                    // Hold at 96% until TextToSpeech.onDone confirms audio end.
                    (elapsed.toFloat() / safeTotal).coerceIn(0f, 0.96f)
                }
                _playbackState.value = _playbackState.value.copy(
                    status = PlaybackStatus.PLAYING,
                    progress = fraction,
                    elapsedMs = elapsed,
                    totalDurationMs = safeTotal,
                    engineMode = mode
                )
            }
            if (completeAtEnd && isActive) {
                _playbackState.value = _playbackState.value.copy(
                    status = PlaybackStatus.COMPLETED,
                    progress = 1f,
                    elapsedMs = safeTotal,
                    totalDurationMs = safeTotal,
                    engineMode = mode
                )
            }
        }
    }

    private fun adjustedDuration(baseMs: Long, speed: Float): Long =
        (baseMs / speed.coerceIn(0.65f, 1.5f)).toLong().coerceAtLeast(1_500L)

    fun release() {
        progressJob?.cancel()
        activeUtteranceId = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing TextToSpeech", e)
        }
        tts = null
        scope.cancel()
    }

    companion object {
        private const val TAG = "ExpressiveSpeechPlayer"
    }
}
