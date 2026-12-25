package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.AudioEngineMode
import com.example.audio.PlaybackState
import com.example.audio.PlaybackStatus
import com.example.data.ExpressionSegment
import com.example.data.ExpressionTagParser
import com.example.data.ExpressiveAnswer
import com.example.data.TagCategory
import com.example.data.VoicePreset
import com.example.ui.PipelineStage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioDeckMuted
import com.example.ui.theme.StudioDeckOnSurface
import com.example.ui.theme.StudioDeckSurface
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun StudioHeader(
    stage: PipelineStage,
    playbackStatus: PlaybackStatus,
    modifier: Modifier = Modifier
) {
    val isLive = stage == PipelineStage.GENERATING_TEXT ||
        stage == PipelineStage.SYNTHESIZING_SPEECH ||
        playbackStatus == PlaybackStatus.PLAYING

    val statusText = when {
        stage == PipelineStage.GENERATING_TEXT -> stringResource(R.string.status_generating_text)
        stage == PipelineStage.SYNTHESIZING_SPEECH -> stringResource(R.string.status_generating_audio)
        playbackStatus == PlaybackStatus.PLAYING -> stringResource(R.string.status_speaking)
        playbackStatus == PlaybackStatus.PAUSED -> stringResource(R.string.status_paused)
        stage == PipelineStage.READY -> stringResource(R.string.status_ready)
        stage == PipelineStage.ERROR -> stringResource(R.string.status_error)
        else -> stringResource(R.string.status_idle)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "studio_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Surface(
            shape = CircleShape,
            color = if (isLive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isLive) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier.testTag("studio_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FirebasePreviewNoticeBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("firebase_required_notice"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.firebase_notice_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = stringResource(R.string.firebase_notice_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun VoicePresetStrip(
    selectedVoice: VoicePreset,
    onSelectVoice: (VoicePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.voice_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(VoicePreset.entries) { preset ->
                val isSelected = preset == selectedVoice
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSelectVoice(preset) }
                        .testTag("voice_preset_${preset.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = stringResource(preset.descriptionRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PipelineProgressCard(
    stage: PipelineStage,
    modifier: Modifier = Modifier
) {
    val step1Done = stage == PipelineStage.SYNTHESIZING_SPEECH || stage == PipelineStage.READY
    val step1Active = stage == PipelineStage.GENERATING_TEXT
    val step2Done = stage == PipelineStage.READY
    val step2Active = stage == PipelineStage.SYNTHESIZING_SPEECH

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pipeline_progress_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PipelineStepBadge(
                title = stringResource(R.string.pipeline_step_1_title),
                subtitle = stringResource(R.string.pipeline_step_1_subtitle),
                isActive = step1Active,
                isDone = step1Done,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .background(
                        if (step1Done) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape
                    )
            )
            PipelineStepBadge(
                title = stringResource(R.string.pipeline_step_2_title),
                subtitle = stringResource(R.string.pipeline_step_2_subtitle),
                isActive = step2Active,
                isDone = step2Done,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PipelineStepBadge(
    title: String,
    subtitle: String,
    isActive: Boolean,
    isDone: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                isActive -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )

                isDone -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )

                else -> Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isActive || isDone) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AudioPlaybackDeck(
    answer: ExpressiveAnswer,
    playbackState: PlaybackState,
    playbackSpeed: Float,
    isSynthesizing: Boolean,
    onTogglePlayPause: () -> Unit,
    onReplay: () -> Unit,
    onStop: () -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = playbackState.status == PlaybackStatus.PLAYING

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("audio_playback_deck"),
        shape = MaterialTheme.shapes.large,
        color = StudioDeckSurface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            StudioDeckSurface,
                            Color(0xFF28211C)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.audio_deck_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioDeckOnSurface
                        )
                        Text(
                            text = "${stringResource(answer.voice.labelRes)} · ${answer.ttsModelName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioDeckMuted
                        )
                    }
                }

                if (answer.isPlaceholder) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = stringResource(R.string.audio_sample_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            AcousticWaveformCanvas(
                isAnimating = isPlaying || isSynthesizing,
                progress = playbackState.progress,
                activeColor = MaterialTheme.colorScheme.primary,
                accentColor = MaterialTheme.colorScheme.secondary,
                inactiveColor = StudioDeckMuted.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LinearProgressIndicator(
                    progress = { playbackState.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = StudioDeckMuted.copy(alpha = 0.25f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDurationMs(playbackState.elapsedMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioDeckMuted
                    )
                    Text(
                        text = if (playbackState.engineMode == AudioEngineMode.DEVICE_TTS) {
                            stringResource(R.string.audio_engine_local_note)
                        } else {
                            stringResource(R.string.audio_engine_simulated_note)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioDeckMuted.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(
                        text = formatDurationMs(playbackState.totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioDeckMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        enabled = !isSynthesizing,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("audio_play_pause_button")
                    ) {
                        if (isSynthesizing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.audio_pause_cd else R.string.audio_play_cd
                                ),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onReplay,
                        enabled = !isSynthesizing,
                        modifier = Modifier.testTag("audio_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = stringResource(R.string.audio_replay_cd),
                            tint = StudioDeckOnSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onStop,
                        enabled = !isSynthesizing && playbackState.status != PlaybackStatus.IDLE,
                        modifier = Modifier.testTag("audio_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.audio_stop_cd),
                            tint = if (playbackState.status != PlaybackStatus.IDLE) {
                                StudioDeckOnSurface
                            } else {
                                StudioDeckMuted.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCycleSpeed)
                        .testTag("audio_speed_button")
                ) {
                    Text(
                        text = String.format(Locale.FRANCE, "%.2fx", playbackSpeed)
                            .replace(",00", "")
                            .replace(".00", ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioDeckOnSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AcousticWaveformCanvas(
    isAnimating: Boolean,
    progress: Float,
    activeColor: Color,
    accentColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_phase")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 36
        val spacing = size.width / (barCount * 1.9f)
        val barWidth = ((size.width - spacing * (barCount - 1)) / barCount).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (index in 0 until barCount) {
            val fraction = index.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(fraction * PI).toFloat().coerceIn(0.22f, 1f)
            val baseWave = abs(sin((index * 0.62f) + 0.9f))
            val dynamicWave = if (isAnimating) {
                (0.45f + 0.55f * abs(sin(phase + index * 0.45f)))
            } else {
                0.35f + 0.35f * baseWave
            }
            val barHeight = (size.height * 0.88f * envelope * dynamicWave).coerceAtLeast(6f)
            val left = index * (barWidth + spacing)
            val top = centerY - (barHeight / 2f)

            val barColor = when {
                fraction <= progress -> activeColor
                isAnimating && fraction <= progress + 0.14f -> accentColor
                else -> inactiveColor
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveResponseCard(
    answer: ExpressiveAnswer,
    showExpressionTags: Boolean,
    copiedFeedbackVisible: Boolean,
    onToggleTags: () -> Unit,
    onCopyText: () -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = remember(answer.expressiveText) {
        ExpressionTagParser.parseSegments(answer.expressiveText)
    }

    val emotionBg = MaterialTheme.colorScheme.primaryContainer
    val emotionFg = MaterialTheme.colorScheme.onPrimaryContainer
    val deliveryBg = MaterialTheme.colorScheme.secondaryContainer
    val deliveryFg = MaterialTheme.colorScheme.onSecondaryContainer
    val pauseBg = MaterialTheme.colorScheme.tertiaryContainer
    val pauseFg = MaterialTheme.colorScheme.onTertiaryContainer

    val renderedAnnotated = remember(
        segments,
        showExpressionTags,
        emotionBg,
        emotionFg,
        deliveryBg,
        deliveryFg,
        pauseBg,
        pauseFg
    ) {
        buildAnnotatedString {
            if (!showExpressionTags) {
                append(answer.plainSpokenText)
            } else {
                segments.forEach { segment ->
                    when (segment) {
                        is ExpressionSegment.PlainText -> append(segment.text)
                        is ExpressionSegment.ExpressionTag -> {
                            val (bg, fg) = when (segment.category) {
                                TagCategory.EMOTION -> emotionBg to emotionFg
                                TagCategory.DELIVERY -> deliveryBg to deliveryFg
                                TagCategory.PAUSE -> pauseBg to pauseFg
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    background = bg,
                                    color = fg
                                )
                            ) {
                                append(" ${segment.rawTag} ")
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("expressive_response_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.response_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = answer.textModelName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleTags,
                        modifier = Modifier.testTag("toggle_expression_tags_button")
                    ) {
                        Icon(
                            imageVector = if (showExpressionTags) {
                                Icons.Rounded.Visibility
                            } else {
                                Icons.Rounded.VisibilityOff
                            },
                            contentDescription = stringResource(
                                if (showExpressionTags) {
                                    R.string.response_tags_toggle_hide
                                } else {
                                    R.string.response_tags_toggle_show
                                }
                            ),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = onCopyText,
                        modifier = Modifier.testTag("copy_response_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.response_copy_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = copiedFeedbackVisible,
                enter = fadeIn() + expandVertically()
            ) {
                Text(
                    text = stringResource(R.string.response_copied_feedback),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = renderedAnnotated,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("expressive_response_text")
            )

            if (answer.detectedTags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${stringResource(R.string.response_tags_count_label)} (${answer.detectedTags.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        answer.detectedTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "[$tag]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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
fun EmptyStudioHeroCard(modifier: Modifier = Modifier) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_voice_studio_banner_1798166106783)
    } else {
        null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_studio_hero"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_voice_studio_banner_1798166106783,
                contentDescription = stringResource(R.string.empty_state_banner_cd),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_state_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.empty_state_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
}
