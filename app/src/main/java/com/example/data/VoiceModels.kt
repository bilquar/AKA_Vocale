package com.example.data

import androidx.annotation.StringRes
import com.example.R

enum class VoicePreset(
    val apiVoiceName: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    val previewPitch: Float,
    val previewRateMultiplier: Float
) {
    KORE(
        apiVoiceName = "Kore",
        labelRes = R.string.voice_kore_name,
        descriptionRes = R.string.voice_kore_desc,
        previewPitch = 1.0f,
        previewRateMultiplier = 1.0f
    ),
    PUCK(
        apiVoiceName = "Puck",
        labelRes = R.string.voice_puck_name,
        descriptionRes = R.string.voice_puck_desc,
        previewPitch = 1.12f,
        previewRateMultiplier = 1.08f
    ),
    AOEDE(
        apiVoiceName = "Aoede",
        labelRes = R.string.voice_aoede_name,
        descriptionRes = R.string.voice_aoede_desc,
        previewPitch = 1.06f,
        previewRateMultiplier = 0.96f
    ),
    CHARON(
        apiVoiceName = "Charon",
        labelRes = R.string.voice_charon_name,
        descriptionRes = R.string.voice_charon_desc,
        previewPitch = 0.86f,
        previewRateMultiplier = 0.93f
    )
}

enum class TagCategory {
    EMOTION,
    DELIVERY,
    PAUSE
}

sealed interface ExpressionSegment {
    data class PlainText(val text: String) : ExpressionSegment
    data class ExpressionTag(
        val rawTag: String,
        val label: String,
        val category: TagCategory
    ) : ExpressionSegment
}

data class ExpressiveAnswer(
    val id: String,
    val question: String,
    val expressiveText: String,
    val plainSpokenText: String,
    val detectedTags: List<String>,
    val textModelName: String,
    val ttsModelName: String,
    val voice: VoicePreset,
    val isPlaceholder: Boolean,
    val createdAtMillis: Long
)

data class TtsSynthesisPayload(
    val answerId: String,
    val expressiveText: String,
    val spokenText: String,
    val voice: VoicePreset,
    val estimatedDurationMs: Long,
    val isPlaceholder: Boolean,
    val pcmAudioBytes: ByteArray? = null
)

object ExpressionTagParser {
    private val TAG_REGEX = Regex("\\[([^\\[\\]]{1,36})\\]")

    fun parseSegments(expressiveText: String): List<ExpressionSegment> {
        if (expressiveText.isBlank()) return emptyList()
        val segments = mutableListOf<ExpressionSegment>()
        var lastIndex = 0

        for (match in TAG_REGEX.findAll(expressiveText)) {
            if (match.range.first > lastIndex) {
                segments.add(
                    ExpressionSegment.PlainText(
                        expressiveText.substring(lastIndex, match.range.first)
                    )
                )
            }
            val label = match.groupValues[1].trim()
            segments.add(
                ExpressionSegment.ExpressionTag(
                    rawTag = match.value,
                    label = label,
                    category = classifyTag(label)
                )
            )
            lastIndex = match.range.last + 1
        }

        if (lastIndex < expressiveText.length) {
            segments.add(ExpressionSegment.PlainText(expressiveText.substring(lastIndex)))
        }
        return segments
    }

    fun extractUniqueTags(expressiveText: String): List<String> =
        TAG_REGEX.findAll(expressiveText)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

    fun stripTagsForSpeech(expressiveText: String): String =
        expressiveText
            .replace(TAG_REGEX, " ")
            .replace(Regex("\\s{2,}"), " ")
            .replace(Regex("\\s+([.,!?;:])"), "$1")
            .trim()

    private fun classifyTag(label: String): TagCategory {
        val normalized = label.lowercase()
        return when {
            normalized.contains("pause") ||
                normalized.contains("soupir") ||
                normalized.contains("respir") ||
                normalized.contains("silence") -> TagCategory.PAUSE

            normalized.contains("murmur") ||
                normalized.contains("chuchot") ||
                normalized.contains("lent") ||
                normalized.contains("doux") ||
                normalized.contains("calme") ||
                normalized.contains("pose") ||
                normalized.contains("posé") -> TagCategory.DELIVERY

            else -> TagCategory.EMOTION
        }
    }
}
