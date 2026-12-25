package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.ExpressiveSpeechPlayer
import com.example.audio.PlaybackState
import com.example.audio.PlaybackStatus
import com.example.data.AiVoiceRepository
import com.example.data.ExpressiveAnswer
import com.example.data.PlaceholderAiVoiceRepository
import com.example.data.TtsSynthesisPayload
import com.example.data.VoicePreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PipelineStage {
    IDLE,
    GENERATING_TEXT,
    SYNTHESIZING_SPEECH,
    READY,
    ERROR
}

data class VoiceQaUiState(
    val questionInput: String = "",
    val selectedVoice: VoicePreset = VoicePreset.KORE,
    val showExpressionTags: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val stage: PipelineStage = PipelineStage.IDLE,
    val currentAnswer: ExpressiveAnswer? = null,
    val currentPayload: TtsSynthesisPayload? = null,
    val playbackState: PlaybackState = PlaybackState(),
    val history: List<ExpressiveAnswer> = emptyList(),
    val errorMessage: String? = null,
    val requiresFirebaseNotice: Boolean = true
)

class VoiceQaViewModel(
    private val repository: AiVoiceRepository,
    private val speechPlayer: ExpressiveSpeechPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VoiceQaUiState(requiresFirebaseNotice = repository.requiresFirebaseNotice)
    )
    val uiState: StateFlow<VoiceQaUiState> = _uiState.asStateFlow()

    private var pipelineJob: Job? = null

    init {
        viewModelScope.launch {
            speechPlayer.playbackState.collect { playback ->
                _uiState.update { it.copy(playbackState = playback) }
            }
        }
    }

    fun onQuestionChange(value: String) {
        _uiState.update {
            it.copy(
                questionInput = value,
                errorMessage = if (it.errorMessage != null && value.isNotBlank()) null else it.errorMessage
            )
        }
    }

    fun clearQuestion() {
        _uiState.update { it.copy(questionInput = "", errorMessage = null) }
    }

    fun toggleExpressionTags() {
        _uiState.update { it.copy(showExpressionTags = !it.showExpressionTags) }
    }

    fun selectVoice(voice: VoicePreset) {
        val previous = _uiState.value.selectedVoice
        if (previous == voice) return
        _uiState.update { it.copy(selectedVoice = voice) }

        val activeAnswer = _uiState.value.currentAnswer
        if (activeAnswer != null && _uiState.value.stage == PipelineStage.READY) {
            reSynthesizeWithVoice(activeAnswer.copy(voice = voice))
        }
    }

    fun cyclePlaybackSpeed() {
        val nextSpeed = when (_uiState.value.playbackSpeed) {
            0.85f -> 1.0f
            1.0f -> 1.15f
            else -> 0.85f
        }
        _uiState.update { it.copy(playbackSpeed = nextSpeed) }
        val payload = _uiState.value.currentPayload
        if (payload != null && _uiState.value.playbackState.status == PlaybackStatus.PLAYING) {
            speechPlayer.play(payload, nextSpeed)
        }
    }

    fun submitQuestion(overrideQuestion: String? = null) {
        val questionText = (overrideQuestion ?: _uiState.value.questionInput).trim()
        if (questionText.isEmpty()) {
            _uiState.update {
                it.copy(
                    stage = PipelineStage.ERROR,
                    errorMessage = "EMPTY_QUESTION"
                )
            }
            return
        }

        if (overrideQuestion != null) {
            _uiState.update { it.copy(questionInput = questionText) }
        }

        pipelineJob?.cancel()
        speechPlayer.stop()

        val chosenVoice = _uiState.value.selectedVoice
        val chosenSpeed = _uiState.value.playbackSpeed

        pipelineJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    stage = PipelineStage.GENERATING_TEXT,
                    errorMessage = null
                )
            }
            try {
                // Stage 1: Gemini Flash generates the response with expression tags.
                val answer = repository.generateExpressiveAnswer(
                    question = questionText,
                    voice = chosenVoice
                )

                _uiState.update { state ->
                    val updatedHistory = (listOf(answer) + state.history.filterNot { it.id == answer.id })
                        .take(MAX_HISTORY_ITEMS)
                    state.copy(
                        currentAnswer = answer,
                        history = updatedHistory,
                        stage = PipelineStage.SYNTHESIZING_SPEECH
                    )
                }

                // Stage 2: Automatically send the expressive text to Gemini Flash TTS and speak aloud.
                val payload = repository.synthesizeSpeech(answer)
                _uiState.update {
                    it.copy(
                        currentPayload = payload,
                        stage = PipelineStage.READY
                    )
                }
                speechPlayer.play(payload, chosenSpeed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice Q&A pipeline failed", e)
                _uiState.update {
                    it.copy(
                        stage = PipelineStage.ERROR,
                        errorMessage = e.localizedMessage ?: "Une erreur est survenue pendant la génération."
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val payload = state.currentPayload ?: return
        when (state.playbackState.status) {
            PlaybackStatus.PLAYING -> speechPlayer.pause()
            PlaybackStatus.PAUSED -> speechPlayer.resumeOrReplay(state.playbackSpeed)
            PlaybackStatus.IDLE, PlaybackStatus.COMPLETED -> speechPlayer.play(payload, state.playbackSpeed)
        }
    }

    fun replayAudio() {
        val state = _uiState.value
        val payload = state.currentPayload ?: return
        speechPlayer.play(payload, state.playbackSpeed)
    }

    fun stopAudio() {
        speechPlayer.stop()
    }

    fun openHistoryItem(answer: ExpressiveAnswer) {
        _uiState.update {
            it.copy(
                questionInput = answer.question,
                selectedVoice = answer.voice,
                currentAnswer = answer,
                errorMessage = null
            )
        }
        reSynthesizeWithVoice(answer)
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
    }

    private fun reSynthesizeWithVoice(answer: ExpressiveAnswer) {
        pipelineJob?.cancel()
        speechPlayer.stop()
        val chosenSpeed = _uiState.value.playbackSpeed

        pipelineJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentAnswer = answer,
                    stage = PipelineStage.SYNTHESIZING_SPEECH,
                    errorMessage = null
                )
            }
            try {
                val payload = repository.synthesizeSpeech(answer)
                _uiState.update {
                    it.copy(
                        currentPayload = payload,
                        stage = PipelineStage.READY
                    )
                }
                speechPlayer.play(payload, chosenSpeed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice synthesis failed", e)
                _uiState.update {
                    it.copy(
                        stage = PipelineStage.ERROR,
                        errorMessage = e.localizedMessage ?: "Erreur lors de la synthèse vocale."
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechPlayer.release()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(VoiceQaViewModel::class.java))
            return VoiceQaViewModel(
                repository = PlaceholderAiVoiceRepository(),
                speechPlayer = ExpressiveSpeechPlayer(context.applicationContext)
            ) as T
        }
    }

    companion object {
        private const val TAG = "VoiceQaViewModel"
        private const val MAX_HISTORY_ITEMS = 8
    }
}
