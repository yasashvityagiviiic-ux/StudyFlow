package com.example.ai

import com.example.data.SourceEntity
import kotlinx.coroutines.delay

data class AiGroundedAnswer(
    val answerText: String,
    val citedSourceTitles: List<String>,
    val isPlaceholder: Boolean = true,
)

data class GeneratedAudioLine(
    val speaker: String,
    val line: String,
)

data class GeneratedFlashcard(
    val front: String,
    val back: String,
)

data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

/**
 * Single AI boundary for all NotebookLM-style capabilities.
 * When Firebase AI Logic is enabled, swap [PlaceholderAiRepository] with a
 * Firebase.ai implementation without changing ViewModels or UI screens.
 */
interface AiRepository {
    val isLiveAiEnabled: Boolean

    suspend fun askGroundedQuestion(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
        question: String,
    ): AiGroundedAnswer

    suspend fun generateAudioOverview(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedAudioLine>

    suspend fun generateFlashcards(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedFlashcard>

    suspend fun generateQuiz(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedQuizQuestion>

    suspend fun generateStudyGuide(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): String
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = false

    override suspend fun askGroundedQuestion(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
        question: String,
    ): AiGroundedAnswer {
        delay(550)
        if (activeSources.isEmpty()) {
            return AiGroundedAnswer(
                answerText = "[Sample AI response] No active sources are selected in \"$notebookTitle\". Check at least one source checkbox in the Sources tab so I can cite excerpts in your study notes.",
                citedSourceTitles = emptyList(),
            )
        }
        val citations = activeSources.take(2)
        val firstExcerpt = citations.first().content.trim().take(150).let {
            if (citations.first().content.length > 150) "$it…" else it
        }
        val secondLine = citations.getOrNull(1)?.let { src ->
            "\n\nCross-referencing \"${src.title}\" [2]: prioritize active recall and connect key definitions back to examples before moving on."
        }.orEmpty()
        return AiGroundedAnswer(
            answerText = "[Sample AI response] Based on your selected sources for \"$notebookTitle\", regarding \"$question\":\n\nFrom \"${citations.first().title}\" [1]: $firstExcerpt$secondLine\n\n(Connect Firebase to enable live Gemini source-grounded answers.)",
            citedSourceTitles = citations.map { it.title },
        )
    }

    override suspend fun generateAudioOverview(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedAudioLine> {
        delay(650)
        val srcNames = activeSources.take(2).map { it.title }
        val firstTitle = srcNames.firstOrNull() ?: "your starter notes"
        val snippet = activeSources.firstOrNull()?.content?.trim()?.take(110)?.trimEnd('.', ' ')
            ?: "breaking complex topics into bite-sized recall cues"
        return listOf(
            GeneratedAudioLine(
                speaker = "Alex",
                line = "Sample Audio Overview for $notebookTitle! We're breaking down $firstTitle in under a minute.",
            ),
            GeneratedAudioLine(
                speaker = "Maya",
                line = "The core takeaway jumping out from your notes is: $snippet. Keeping that anchor clear makes problem sets way faster.",
            ),
            GeneratedAudioLine(
                speaker = "Alex",
                line = if (srcNames.size > 1) {
                    "And when you pair that with ${srcNames[1]}, you get a full picture you can actually recall under exam pressure."
                } else {
                    "Try adding one more reading link or lecture snippet so we can cross-check definitions next round."
                },
            ),
            GeneratedAudioLine(
                speaker = "Maya",
                line = "Quick tip before you head back to your Focus Timer: flip through the generated flashcards once right after listening!",
            ),
        )
    }

    override suspend fun generateFlashcards(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedFlashcard> {
        delay(550)
        val primary = activeSources.firstOrNull()
        val topicLabel = primary?.title ?: notebookTitle
        val preview = primary?.content?.trim()?.take(120) ?: "Core definitions and principles inside $notebookTitle."
        return listOf(
            GeneratedFlashcard(
                front = "[Sample] What is the main takeaway from \"$topicLabel\"?",
                back = preview,
            ),
            GeneratedFlashcard(
                front = "[Sample] How should you review \"$notebookTitle\" for long-term retention?",
                back = "Use spaced active recall (1, 3, and 7 days) instead of passive rereading.",
            ),
            GeneratedFlashcard(
                front = "[Sample] What is the difference between recognizing a concept and recalling it?",
                back = "Recognition relies on seeing cues; recall forces memory retrieval with zero hints—just like an exam.",
            ),
            GeneratedFlashcard(
                front = "[Sample] Which habit pairs best with a 25-minute Pomodoro on $notebookTitle?",
                back = "End every block by writing one sentence summarizing what you learned without looking at notes.",
            ),
        )
    }

    override suspend fun generateQuiz(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): List<GeneratedQuizQuestion> {
        delay(550)
        val srcTitle = activeSources.firstOrNull()?.title ?: notebookTitle
        return listOf(
            GeneratedQuizQuestion(
                question = "[Sample] After studying \"$srcTitle\", what is the highest-impact next step?",
                options = listOf(
                    "Reread the same page three times",
                    "Test yourself without looking at notes",
                    "Switch to short-form videos as a reward",
                    "Highlight every sentence in neon",
                ),
                correctIndex = 1,
                explanation = "Active retrieval strengthens neural recall far better than passive highlighting or rereading.",
            ),
            GeneratedQuizQuestion(
                question = "[Sample] Which study cadence best protects deep focus for \"$notebookTitle\"?",
                options = listOf(
                    "25-minute focused sprint + 5-minute break",
                    "Checking notifications every 4 minutes",
                    "Leaving Reels open on a split screen",
                    "One 4-hour session with zero breaks",
                ),
                correctIndex = 0,
                explanation = "Structured Pomodoro blocks sustain attention while preventing cognitive fatigue.",
            ),
            GeneratedQuizQuestion(
                question = "[Sample] Why keep multiple sources selected in a NotebookLM-style workspace?",
                options = listOf(
                    "To make the page look longer",
                    "To cross-reference definitions and verify citations",
                    "To skip taking your own notes",
                    "To avoid creating flashcards",
                ),
                correctIndex = 1,
                explanation = "Grounding answers across your sources keeps citations transparent and focused on your syllabus.",
            ),
        )
    }

    override suspend fun generateStudyGuide(
        notebookTitle: String,
        activeSources: List<SourceEntity>,
    ): String {
        delay(500)
        val bullets = if (activeSources.isEmpty()) {
            "- Add lecture notes, PDF text, or web references to build a tailored study guide."
        } else {
            activeSources.joinToString("\n") { src ->
                "- **${src.title} (${src.type}):** ${src.content.trim().take(120)}"
            }
        }
        return """
            # [Sample Study Guide] $notebookTitle
            
            *Connect Firebase to replace this sample outline with live Gemini synthesis.*
            
            ## Active Sources
            $bullets
            
            ## Recommended Focus Plan
            1. Run one **25-minute Pomodoro** reading active sources.
            2. Switch to **Audio Overview** for a quick spoken recap.
            3. Clear the **Flashcards** & **Quiz** tabs until mastery reaches 100%.
        """.trimIndent()
    }
}
