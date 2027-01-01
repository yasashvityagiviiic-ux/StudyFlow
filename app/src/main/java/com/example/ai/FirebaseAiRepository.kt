package com.example.ai

import android.util.Log
import com.example.data.SourceEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Live Gemini implementation backed by Firebase AI Logic (`Firebase.ai`) and App Check.
 * Uses `gemini-4-hydrogen` (ThinkingLevel.LOW) with automatic transient failover to
 * `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL).
 */
class FirebaseAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = true

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    // Schemas for strict JSON output
    private val audioOverviewSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "speaker" to Schema.enumeration(listOf("Alex", "Maya"), "Host name"),
                        "line" to Schema.string("Concise conversational spoken line"),
                    )
                ),
                description = "Two-host podcast script between Alex and Maya (6-8 lines)",
            )
        )
    )

    private val flashcardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string("Active recall question or prompt"),
                        "back" to Schema.string("Clear concise answer grounded in sources"),
                    )
                ),
                description = "5 study flashcards",
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string("Multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer options",
                        ),
                        "correctIndex" to Schema.integer("Zero-based index (0..3) of the correct option"),
                        "explanation" to Schema.string("Short explanation referencing the sources"),
                    )
                ),
                description = "4 multiple-choice exam questions",
            )
        )
    )

    private fun jsonModelConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
    ): String {
        val result = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return result
    }

    private fun parseJsonObject(raw: String): JSONObject {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        val slice = if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        return JSONObject(slice)
    }

    private fun formatSourcesContext(activeSources: List<SourceEntity>): String {
        if (activeSources.isEmpty()) return "No sources selected."
        return activeSources.mapIndexed { idx, src ->
            "[${idx + 1}] Title: ${src.title} (${src.type})\nContent: ${src.content.take(2000)}"
        }.joinToString("\n\n")
    }

    override suspend fun askGroundedQuestion(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
        question: String,
    ): AiGroundedAnswer {
        val sourcesBlock = formatSourcesContext(activeSources)
        val prompt = """
            You are StudyFlow's source-grounded AI tutor (like NotebookLM) helping a student study "$notebookTitle".
            Answer the student's question clearly and concisely using ONLY the numbered sources below when available.
            Cite source numbers inline like [1] or [2] whenever you pull facts from a source.
            If the sources do not cover something, state that briefly and offer helpful study guidance.

            SOURCES:
            $sourcesBlock

            QUESTION:
            $question
        """.trimIndent()

        val answer = streamText(primaryTextModel, fallbackTextModel, prompt)
        val cited = activeSources.mapIndexedNotNull { idx, src ->
            if (answer.contains("[${idx + 1}]")) src.title else null
        }.ifEmpty { activeSources.take(2).map { it.title } }

        return AiGroundedAnswer(
            answerText = answer.trim(),
            citedSourceTitles = cited,
            isPlaceholder = false,
        )
    }

    override suspend fun generateAudioOverview(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedAudioLine> {
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonModelConfig(audioOverviewSchema, ThinkingLevel.LOW),
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonModelConfig(audioOverviewSchema, ThinkingLevel.MINIMAL),
        )
        val prompt = """
            Create an engaging, concise 6-to-8 line podcast Audio Overview script between two student hosts named Alex and Maya discussing the notebook "$notebookTitle".
            Ground every claim in the sources below. Keep each line under 2 sentences so it sounds natural spoken aloud.

            SOURCES:
            ${formatSourcesContext(activeSources)}
        """.trimIndent()

        val rawJson = streamText(primary, fallback, prompt)
        val arr = parseJsonObject(rawJson).optJSONArray("lines")
            ?: throw IllegalStateException("Gemini returned an invalid Audio Overview format.")
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val lineText = obj.optString("line").trim()
            if (lineText.isEmpty()) return@mapNotNull null
            GeneratedAudioLine(
                speaker = obj.optString("speaker", if (i % 2 == 0) "Alex" else "Maya").ifBlank { if (i % 2 == 0) "Alex" else "Maya" },
                line = lineText,
            )
        }.also { if (it.isEmpty()) throw IllegalStateException("Gemini returned no Audio Overview lines.") }
    }

    override suspend fun generateFlashcards(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedFlashcard> {
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonModelConfig(flashcardsSchema, ThinkingLevel.LOW),
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonModelConfig(flashcardsSchema, ThinkingLevel.MINIMAL),
        )
        val prompt = """
            Generate 5 high-yield active-recall study flashcards for the notebook "$notebookTitle" grounded in these sources.

            SOURCES:
            ${formatSourcesContext(activeSources)}
        """.trimIndent()

        val rawJson = streamText(primary, fallback, prompt)
        val arr = parseJsonObject(rawJson).optJSONArray("cards")
            ?: throw IllegalStateException("Gemini returned an invalid flashcards format.")
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val front = obj.optString("front").trim()
            val back = obj.optString("back").trim()
            if (front.isEmpty() || back.isEmpty()) return@mapNotNull null
            GeneratedFlashcard(front = front, back = back)
        }.also { if (it.isEmpty()) throw IllegalStateException("Gemini returned no flashcards.") }
    }

    override suspend fun generateQuiz(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedQuizQuestion> {
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonModelConfig(quizSchema, ThinkingLevel.LOW),
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonModelConfig(quizSchema, ThinkingLevel.MINIMAL),
        )
        val prompt = """
            Generate 4 challenging multiple-choice quiz questions with exactly 4 options each, zero-based correctIndex, and a brief explanation for "$notebookTitle".

            SOURCES:
            ${formatSourcesContext(activeSources)}
        """.trimIndent()

        val rawJson = streamText(primary, fallback, prompt)
        val arr = parseJsonObject(rawJson).optJSONArray("questions")
            ?: throw IllegalStateException("Gemini returned an invalid quiz format.")
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val questionText = obj.optString("question").trim()
            val optsArr = obj.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsArr.length()).map { j -> optsArr.optString(j).trim() }.filter { it.isNotEmpty() }
            if (questionText.isEmpty() || opts.size < 2) return@mapNotNull null
            GeneratedQuizQuestion(
                question = questionText,
                options = opts,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                explanation = obj.optString("explanation").trim(),
            )
        }.also { if (it.isEmpty()) throw IllegalStateException("Gemini returned no quiz questions.") }
    }

    override suspend fun generateStudyGuide(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): String {
        val prompt = """
            Write a crisp, high-yield exam Study Guide for "$notebookTitle" grounded in the sources below.
            Include: Core Takeaway, Key Concepts (bullet list), Common Exam Traps, and a 3-Step Review Plan. Keep it concise and easy to scan.

            SOURCES:
            ${formatSourcesContext(activeSources)}
        """.trimIndent()

        return streamText(primaryTextModel, fallbackTextModel, prompt).trim()
    }
}
