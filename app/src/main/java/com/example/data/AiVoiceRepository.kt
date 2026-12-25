package com.example.data

import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Single AI boundary for the two-stage expressive voice pipeline:
 * 1. Generate an expressive answer containing performance/emotion tags (Gemini Flash).
 * 2. Synthesize that expressive text into spoken audio (Gemini Flash TTS).
 *
 * When Firebase AI Logic is enabled, replace [PlaceholderAiVoiceRepository] with a
 * Firebase AI Logic implementation using `Firebase.ai.generativeModel(...)`.
 */
interface AiVoiceRepository {
    val requiresFirebaseNotice: Boolean

    suspend fun generateExpressiveAnswer(
        question: String,
        voice: VoicePreset
    ): ExpressiveAnswer

    suspend fun synthesizeSpeech(
        answer: ExpressiveAnswer
    ): TtsSynthesisPayload
}

/**
 * Local placeholder implementation used when Firebase setup has been declined.
 * Returns clearly labeled sample expressive responses so the entire UI flow,
 * expression tag rendering, and audio playback controls remain demonstrable.
 */
class PlaceholderAiVoiceRepository : AiVoiceRepository {
    override val requiresFirebaseNotice: Boolean = true

    override suspend fun generateExpressiveAnswer(
        question: String,
        voice: VoicePreset
    ): ExpressiveAnswer {
        delay(550L)

        val cleanedQuestion = question.trim()
        val expressiveBody = buildSampleExpressiveText(cleanedQuestion)
        val plainSpoken = ExpressionTagParser.stripTagsForSpeech(expressiveBody)
        val tags = ExpressionTagParser.extractUniqueTags(expressiveBody)

        return ExpressiveAnswer(
            id = UUID.randomUUID().toString(),
            question = cleanedQuestion,
            expressiveText = expressiveBody,
            plainSpokenText = plainSpoken,
            detectedTags = tags,
            textModelName = "Gemini Flash (exemple local)",
            ttsModelName = "Gemini Flash TTS (exemple local)",
            voice = voice,
            isPlaceholder = true,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    override suspend fun synthesizeSpeech(
        answer: ExpressiveAnswer
    ): TtsSynthesisPayload {
        delay(420L)

        val wordCount = answer.plainSpokenText
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
            .coerceAtLeast(8)
        // Roughly 2.4 spoken words per second in French, plus brief pauses for tags.
        val estimatedDurationMs = ((wordCount / 2.4f) * 1000L).toLong().coerceIn(4_000L, 45_000L)

        return TtsSynthesisPayload(
            answerId = answer.id,
            expressiveText = answer.expressiveText,
            spokenText = answer.plainSpokenText,
            voice = answer.voice,
            estimatedDurationMs = estimatedDurationMs,
            isPlaceholder = true,
            pcmAudioBytes = null
        )
    }

    private fun buildSampleExpressiveText(question: String): String {
        val lower = question.lowercase()
        return when {
            lower.contains("espace") || lower.contains("planète") || lower.contains("étoile") || lower.contains("lune") ->
                "[enthousiaste] Voici une anecdote fascinante sur l'espace ! [pause] " +
                    "[curieux] Saviez-vous qu'une seule journée sur Vénus dure plus longtemps qu'une année entière sur cette même planète ? " +
                    "[sourire] Elle tourne si lentement sur elle-même qu'elle termine son tour autour du Soleil avant d'avoir fini sa propre rotation. " +
                    "[murmure] C'est vertigineux quand on y pense, n'est-ce pas ?"

            lower.contains("ciel") || lower.contains("bleu") || lower.contains("lumière") ->
                "[chaleureux] C'est l'une des plus belles questions de physique du quotidien ! [pause] " +
                    "[posé] La lumière du Soleil nous paraît blanche, mais elle contient toutes les couleurs de l'arc-en-ciel. " +
                    "[enthousiaste] En traversant notre atmosphère, les ondes bleues — plus courtes — rebondissent partout contre les molécules d'air. " +
                    "[sourire] C'est cette diffusion lumineuse qui peint tout notre ciel d'un bleu éclatant."

            lower.contains("poème") || lower.contains("poeme") || lower.contains("matin") || lower.contains("soleil") ->
                "[doux] Un fil d'or glisse sur les toits endormis, [pause] " +
                    "[sourire] Le café chante doucement, la lumière sourit. " +
                    "[enthousiaste] L'air frais réveille les rues, les idées prennent leur envol, " +
                    "[chaleureux] Et chaque petite question devient une promesse qui s'envole."

            lower.contains("dormir") || lower.contains("sommeil") || lower.contains("repos") || lower.contains("nuit") ->
                "[calme] Pour préparer une nuit vraiment réparatrice, commencez par baisser la lumière trente minutes avant de vous coucher. [pause] " +
                    "[murmure] Posez votre téléphone loin du lit, puis prenez trois respirations lentes : inspirez quatre secondes, expirez six secondes. " +
                    "[chaleureux] Votre corps comprend aussitôt qu'il peut relâcher la pression et glisser sereinement vers le sommeil."

            lower.contains("blague") || lower.contains("drôle") || lower.contains("rire") ->
                "[sourire] J'en ai une toute prête pour vous ! [pause] " +
                    "[curieux] Que fait une fraise sur un cheval ? [pause] " +
                    "[rires] Tagada, tagada ! [chaleureux] Promis, dès que Firebase sera activé, Gemini Flash pourra vous en inventer d'autres sur mesure."

            else ->
                "[chaleureux] Belle question : « $question ». [pause] " +
                    "[posé] Voici un exemple de réponse enrichie de balises d'expression, prête à être envoyée automatiquement à la synthèse vocale. " +
                    "[enthousiaste] Une fois Firebase activé dans le projet, Gemini Flash rédigera une réponse complète en direct et Gemini Flash TTS lui donnera vie avec toutes ses nuances ! " +
                    "[sourire] En attendant, vous pouvez déjà tester la lecture vocale et changer de voix juste au-dessus."
        }
    }
}
