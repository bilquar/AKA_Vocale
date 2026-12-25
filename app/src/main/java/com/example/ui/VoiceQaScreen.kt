package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ExpressiveAnswer
import com.example.ui.components.AudioPlaybackDeck
import com.example.ui.components.EmptyStudioHeroCard
import com.example.ui.components.ExpressiveResponseCard
import com.example.ui.components.FirebasePreviewNoticeBanner
import com.example.ui.components.PipelineProgressCard
import com.example.ui.components.StudioHeader
import com.example.ui.components.VoicePresetStrip
import kotlinx.coroutines.delay

@Composable
fun VoiceQaScreen(
    viewModel: VoiceQaViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2_000L)
            copiedFeedback = false
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding)
                .imePadding()
        ) {
            val isExpandedWidth = maxWidth >= 840.dp
            val scrollState = rememberScrollState()

            if (isExpandedWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioHeader(
                            stage = uiState.stage,
                            playbackStatus = uiState.playbackState.status
                        )
                        QuestionComposerCard(
                            uiState = uiState,
                            onQuestionChange = viewModel::onQuestionChange,
                            onClearQuestion = viewModel::clearQuestion,
                            onSubmit = {
                                focusManager.clearFocus()
                                viewModel.submitQuestion()
                            },
                            onSuggestionClick = { suggestion ->
                                focusManager.clearFocus()
                                viewModel.submitQuestion(suggestion)
                            }
                        )
                        VoicePresetStrip(
                            selectedVoice = uiState.selectedVoice,
                            onSelectVoice = viewModel::selectVoice
                        )
                        if (uiState.history.isNotEmpty()) {
                            SessionHistoryCard(
                                history = uiState.history,
                                activeAnswerId = uiState.currentAnswer?.id,
                                onSelectAnswer = viewModel::openHistoryItem,
                                onClearHistory = viewModel::clearHistory
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutputPaneContent(
                            uiState = uiState,
                            copiedFeedback = copiedFeedback,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onReplay = viewModel::replayAudio,
                            onStop = viewModel::stopAudio,
                            onCycleSpeed = viewModel::cyclePlaybackSpeed,
                            onToggleTags = viewModel::toggleExpressionTags,
                            onCopyText = { text ->
                                clipboardManager.setText(AnnotatedString(text))
                                copiedFeedback = true
                            }
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        StudioHeader(
                            stage = uiState.stage,
                            playbackStatus = uiState.playbackState.status
                        )

                        QuestionComposerCard(
                            uiState = uiState,
                            onQuestionChange = viewModel::onQuestionChange,
                            onClearQuestion = viewModel::clearQuestion,
                            onSubmit = {
                                focusManager.clearFocus()
                                viewModel.submitQuestion()
                            },
                            onSuggestionClick = { suggestion ->
                                focusManager.clearFocus()
                                viewModel.submitQuestion(suggestion)
                            }
                        )

                        VoicePresetStrip(
                            selectedVoice = uiState.selectedVoice,
                            onSelectVoice = viewModel::selectVoice
                        )

                        OutputPaneContent(
                            uiState = uiState,
                            copiedFeedback = copiedFeedback,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onReplay = viewModel::replayAudio,
                            onStop = viewModel::stopAudio,
                            onCycleSpeed = viewModel::cyclePlaybackSpeed,
                            onToggleTags = viewModel::toggleExpressionTags,
                            onCopyText = { text ->
                                clipboardManager.setText(AnnotatedString(text))
                                copiedFeedback = true
                            }
                        )

                        if (uiState.history.isNotEmpty()) {
                            SessionHistoryCard(
                                history = uiState.history,
                                activeAnswerId = uiState.currentAnswer?.id,
                                onSelectAnswer = viewModel::openHistoryItem,
                                onClearHistory = viewModel::clearHistory
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionComposerCard(
    uiState: VoiceQaUiState,
    onQuestionChange: (String) -> Unit,
    onClearQuestion: () -> Unit,
    onSubmit: () -> Unit,
    onSuggestionClick: (String) -> Unit
) {
    val isBusy = uiState.stage == PipelineStage.GENERATING_TEXT ||
        uiState.stage == PipelineStage.SYNTHESIZING_SPEECH
    val emptyQuestionError = stringResource(R.string.question_empty_error)
    val resolvedError = when (uiState.errorMessage) {
        null -> null
        "EMPTY_QUESTION" -> emptyQuestionError
        else -> uiState.errorMessage
    }

    val suggestions = listOf(
        stringResource(R.string.suggestion_space),
        stringResource(R.string.suggestion_sky),
        stringResource(R.string.suggestion_poem),
        stringResource(R.string.suggestion_sleep)
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.question_section_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = uiState.questionInput,
                onValueChange = onQuestionChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("question_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.question_input_placeholder),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                trailingIcon = {
                    if (uiState.questionInput.isNotEmpty() && !isBusy) {
                        IconButton(
                            onClick = onClearQuestion,
                            modifier = Modifier.testTag("clear_question_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.question_clear_cd),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                isError = resolvedError != null,
                supportingText = resolvedError?.let { msg ->
                    {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.35f)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (!isBusy) onSubmit() })
            )

            Button(
                onClick = onSubmit,
                enabled = !isBusy,
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_question_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.question_submitting_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.question_submit_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (uiState.currentAnswer == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.suggestions_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEachIndexed { idx, prompt ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isBusy) { onSuggestionClick(prompt) }
                                    .testTag("suggestion_chip_$idx")
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutputPaneContent(
    uiState: VoiceQaUiState,
    copiedFeedback: Boolean,
    onTogglePlayPause: () -> Unit,
    onReplay: () -> Unit,
    onStop: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleTags: () -> Unit,
    onCopyText: (String) -> Unit
) {
    if (uiState.stage != PipelineStage.IDLE) {
        PipelineProgressCard(stage = uiState.stage)
    }

    val answer = uiState.currentAnswer
    if (answer == null) {
        if (uiState.requiresFirebaseNotice) {
            FirebasePreviewNoticeBanner()
        }
        EmptyStudioHeroCard()
    } else {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically { it / 6 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (uiState.requiresFirebaseNotice || answer.isPlaceholder) {
                    FirebasePreviewNoticeBanner()
                }

                AudioPlaybackDeck(
                    answer = answer,
                    playbackState = uiState.playbackState,
                    playbackSpeed = uiState.playbackSpeed,
                    isSynthesizing = uiState.stage == PipelineStage.SYNTHESIZING_SPEECH,
                    onTogglePlayPause = onTogglePlayPause,
                    onReplay = onReplay,
                    onStop = onStop,
                    onCycleSpeed = onCycleSpeed
                )

                ExpressiveResponseCard(
                    answer = answer,
                    showExpressionTags = uiState.showExpressionTags,
                    copiedFeedbackVisible = copiedFeedback,
                    onToggleTags = onToggleTags,
                    onCopyText = { onCopyText(answer.expressiveText) }
                )
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    history: List<ExpressiveAnswer>,
    activeAnswerId: String?,
    onSelectAnswer: (ExpressiveAnswer) -> Unit,
    onClearHistory: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_history_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_section_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("clear_history_button")
                ) {
                    Text(
                        text = stringResource(R.string.history_clear_action),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            history.forEachIndexed { index, item ->
                val isSelected = item.id == activeAnswerId
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSelectAnswer(item) }
                        .testTag("history_item_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = stringResource(R.string.history_replay_cd),
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.question,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stringResource(item.voice.labelRes)} · ${item.detectedTags.size} balises",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
