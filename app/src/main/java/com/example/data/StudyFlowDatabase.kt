package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NotebookEntity::class,
        SourceEntity::class,
        ChatMessageEntity::class,
        FlashcardEntity::class,
        QuizQuestionEntity::class,
        AudioLineEntity::class,
        StudyTaskEntity::class,
        FocusSessionEntity::class,
        BlockerRuleEntity::class,
        StudyRoomEntity::class,
        RoomPeerEntity::class,
        CommunityPostEntity::class,
        PostCommentEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StudyFlowDatabase : RoomDatabase() {
    abstract fun notebookDao(): NotebookDao
    abstract fun focusDao(): FocusDao
    abstract fun socialDao(): SocialDao

    companion object {
        @Volatile
        private var INSTANCE: StudyFlowDatabase? = null

        fun getInstance(context: Context): StudyFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyFlowDatabase::class.java,
                    "studyflow.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

suspend fun seedDatabaseIfNeeded(db: StudyFlowDatabase) {
    val notebookDao = db.notebookDao()
    val focusDao = db.focusDao()
    val socialDao = db.socialDao()
    val now = System.currentTimeMillis()
    val dayMs = 86_400_000L

    if (notebookDao.countNotebooks() == 0) {
        val psychId = notebookDao.insertNotebook(
            NotebookEntity(
                title = "Cognitive Psychology",
                subject = "PSYC 201",
                accentIndex = 0,
                summary = "Memory encoding, spaced repetition, and dual-coding theory for midterm prep.",
                studyGuide = """
                    # Midterm Study Guide — Cognitive Psychology
                    
                    **Core Takeaway:** Active recall plus spaced intervals consistently outperforms passive rereading by strengthening retrieval pathways.
                    
                    ## Key Models
                    - **Atkinson-Shiffrin Model:** Sensory register -> Short-term/working memory (~20s) -> Long-term memory via rehearsal.
                    - **Baddeley's Working Memory:** Central executive coordinates phonological loop, visuospatial sketchpad, and episodic buffer.
                    - **Forgetting Curve (Ebbinghaus):** Exponential decay mitigated by expanding review intervals (1d, 3d, 7d, 14d).
                    
                    ## Exam Tip
                    Watch for questions distinguishing *maintenance rehearsal* (shallow) from *elaborative rehearsal* (deep semantic links).
                """.trimIndent(),
                createdAt = now - 2 * dayMs,
            )
        )
        notebookDao.insertSource(
            SourceEntity(
                notebookId = psychId,
                title = "Lecture 4: Working Memory",
                type = "NOTE",
                content = "Baddeley and Hitch proposed that short-term memory is not a single store. The phonological loop handles verbal and auditory information, while the visuospatial sketchpad holds spatial maps and mental imagery. Dual-coding combines both channels to double retention.",
            )
        )
        notebookDao.insertSource(
            SourceEntity(
                notebookId = psychId,
                title = "Spaced Repetition Research",
                type = "WEB_LINK",
                content = "https://memorylab.edu/spaced-repetition — Reviewing concepts just before forgetting strengthens synaptic consolidation. The spacing effect shows 25 min across 4 days beats 2 hours of cramming the night before an exam.",
            )
        )
        notebookDao.insertChatMessage(
            ChatMessageEntity(
                notebookId = psychId,
                isUser = true,
                text = "Why does combining diagrams with verbal notes help me remember better?",
                timestamp = now - 3600_000L,
            )
        )
        notebookDao.insertChatMessage(
            ChatMessageEntity(
                notebookId = psychId,
                isUser = false,
                text = "According to Baddeley's working memory model, verbal notes travel through the phonological loop while diagrams use the visuospatial sketchpad [1]. Encoding the same idea through both channels creates dual retrieval cues, reducing decay over time [2].",
                citationTitles = "Lecture 4: Working Memory|Spaced Repetition Research",
                timestamp = now - 3590_000L,
            )
        )
        notebookDao.insertFlashcards(
            listOf(
                FlashcardEntity(
                    notebookId = psychId,
                    front = "What are the two slave systems in Baddeley's Working Memory model?",
                    back = "The phonological loop (verbal/auditory) and the visuospatial sketchpad (visual/spatial), coordinated by the central executive.",
                    mastered = true,
                ),
                FlashcardEntity(
                    notebookId = psychId,
                    front = "How does elaborative rehearsal differ from maintenance rehearsal?",
                    back = "Maintenance rehearsal repeats info verbatim (shallow); elaborative rehearsal links new concepts to existing knowledge for durable long-term storage.",
                ),
                FlashcardEntity(
                    notebookId = psychId,
                    front = "What does the Ebbinghaus forgetting curve demonstrate?",
                    back = "Retention drops sharply right after learning unless interrupted by spaced active-recall reviews at expanding intervals.",
                ),
            )
        )
        notebookDao.insertQuiz(
            listOf(
                QuizQuestionEntity(
                    notebookId = psychId,
                    question = "Which component of Baddeley's model processes mental imagery and spatial maps?",
                    optionsJson = "Phonological loop|Visuospatial sketchpad|Sensory register|Procedural store",
                    correctIndex = 1,
                    explanation = "The visuospatial sketchpad stores and manipulates visual and spatial information independently from verbal audio.",
                ),
                QuizQuestionEntity(
                    notebookId = psychId,
                    question = "Which study strategy yields the strongest long-term exam retention?",
                    optionsJson = "Highlighting chapters twice|One 2-hour cram session|Spaced active recall over 4 days|Re-watching lectures at 2x speed",
                    correctIndex = 2,
                    explanation = "Distributing retrieval practice over several days counteracts the forgetting curve far better than massed cramming.",
                ),
            )
        )
        notebookDao.insertAudioLines(
            listOf(
                AudioLineEntity(notebookId = psychId, orderIndex = 0, speaker = "Alex", line = "Welcome back to your Cognitive Psychology briefing. Today we're unpacking why some study nights stick and others vanish by morning."),
                AudioLineEntity(notebookId = psychId, orderIndex = 1, speaker = "Maya", line = "Right! Your notes highlight Baddeley's working memory model. It splits focus into a verbal lane and a visual lane—so sketching a quick diagram literally doubles your hooks."),
                AudioLineEntity(notebookId = psychId, orderIndex = 2, speaker = "Alex", line = "And pair that with spaced repetition from the second source: four short twenty-five minute sessions easily beat a single marathon cram session."),
                AudioLineEntity(notebookId = psychId, orderIndex = 3, speaker = "Maya", line = "Try testing yourself with the three flashcards right after this clip while the memory trace is warm!"),
            )
        )

        val calcId = notebookDao.insertNotebook(
            NotebookEntity(
                title = "Calculus II Notes",
                subject = "MATH 152",
                accentIndex = 1,
                summary = "Integration techniques, improper integrals, and Taylor series convergence tests.",
                studyGuide = """
                    # Quick Sheet — Integration & Series
                    
                    - **Integration by Parts:** ∫u dv = uv − ∫v du. Use LIATE to choose u (Log, Inverse trig, Algebraic, Trig, Exponential).
                    - **Ratio Test:** Compute L = lim |aₙ₊₁ / aₙ|. Converges if L < 1, diverges if L > 1, inconclusive if L = 1.
                    - **p-Series:** Σ 1/nᵖ converges strictly when p > 1.
                """.trimIndent(),
                createdAt = now - dayMs,
            )
        )
        notebookDao.insertSource(
            SourceEntity(
                notebookId = calcId,
                title = "LIATE Rule Summary",
                type = "NOTE",
                content = "Pick u in order: Logarithmic, Inverse Trig, Algebraic, Trigonometric, Exponential. Differentiating u simplifies polynomials and removes logs quickly.",
            )
        )
        notebookDao.insertFlashcards(
            listOf(
                FlashcardEntity(
                    notebookId = calcId,
                    front = "When does a p-series Σ 1/nᵖ converge?",
                    back = "Whenever p > 1. For p = 1 (harmonic series) or p < 1, it diverges.",
                ),
                FlashcardEntity(
                    notebookId = calcId,
                    front = "What is the formula for integration by parts?",
                    back = "∫ u dv = u·v − ∫ v du",
                ),
            )
        )
        notebookDao.insertAudioLines(
            listOf(
                AudioLineEntity(notebookId = calcId, orderIndex = 0, speaker = "Alex", line = "Let's review integration by parts in sixty seconds. What's the trick for choosing u?"),
                AudioLineEntity(notebookId = calcId, orderIndex = 1, speaker = "Maya", line = "Always run through LIATE: Logs first, then inverse trig, algebraic polynomials, trig, and exponentials last."),
                AudioLineEntity(notebookId = calcId, orderIndex = 2, speaker = "Alex", line = "That guarantees dv stays easy to integrate while u gets simpler every time you differentiate."),
            )
        )
    }

    if (focusDao.countBlockerRules() == 0) {
        focusDao.insertBlockerRules(
            listOf(
                BlockerRuleEntity(appName = "Instagram", targetFeed = "Reels & Explore feed", enabled = true, dailyLimitMinutes = 15, blockedCountToday = 4),
                BlockerRuleEntity(appName = "YouTube", targetFeed = "Shorts shelf (keep lectures)", enabled = true, dailyLimitMinutes = 20, blockedCountToday = 6),
                BlockerRuleEntity(appName = "TikTok", targetFeed = "For You infinite feed", enabled = true, dailyLimitMinutes = 10, blockedCountToday = 3),
                BlockerRuleEntity(appName = "X / Twitter", targetFeed = "Home algorithmic timeline", enabled = false, dailyLimitMinutes = 15, blockedCountToday = 0),
                BlockerRuleEntity(appName = "Mobile Games", targetFeed = "All game launches during focus", enabled = true, dailyLimitMinutes = 0, blockedCountToday = 1),
            )
        )
        focusDao.insertTask(StudyTaskEntity(title = "Finish PSYC 201 working memory flashcards", subject = "Psychology", targetPomos = 2, completedPomos = 1))
        focusDao.insertTask(StudyTaskEntity(title = "Solve 10 integration by parts problems", subject = "Calculus", targetPomos = 3, completedPomos = 1))
        focusDao.insertTask(StudyTaskEntity(title = "Draft outline for modern history essay", subject = "History", targetPomos = 2, completedPomos = 0))

        // Seed past 6 days so the 7-day insights bar chart feels alive immediately
        val pastMinutes = listOf(45, 75, 50, 95, 65, 110)
        pastMinutes.forEachIndexed { idx, mins ->
            focusDao.insertSession(
                FocusSessionEntity(
                    taskTitle = "Deep study block",
                    mode = "POMODORO",
                    durationMinutes = mins,
                    completedAt = now - (6 - idx) * dayMs,
                )
            )
        }
        focusDao.insertSession(
            FocusSessionEntity(
                taskTitle = "Working memory lecture review",
                mode = "POMODORO",
                durationMinutes = 25,
                completedAt = now - 1800_000L,
            )
        )
    }

    if (socialDao.countRooms() == 0) {
        val libId = socialDao.insertRoom(
            StudyRoomEntity(
                name = "Twilight Reading Hall",
                category = "Silent Hall",
                hostName = "Elena R.",
                memberCount = 42,
                pomodoroMinutes = 50,
                ambience = "Library",
                imageKey = "library",
                description = "Camera-optional quiet hall. 50/10 cycles for deep reading and thesis writing.",
                myStatusNote = "",
            )
        )
        socialDao.insertPeers(
            listOf(
                RoomPeerEntity(roomId = libId, name = "Elena R.", major = "Neuroscience", statusText = "Annotating Ch. 6 journal PDF", focusMinutes = 165, streakDays = 14, pinned = true),
                RoomPeerEntity(roomId = libId, name = "Marcus T.", major = "Architecture", statusText = "Finalizing structural load notes", focusMinutes = 120, streakDays = 9),
                RoomPeerEntity(roomId = libId, name = "Priya S.", major = "Computer Science", statusText = "Graph algorithms problem set", focusMinutes = 95, streakDays = 21),
                RoomPeerEntity(roomId = libId, name = "Kenji W.", major = "Economics", statusText = "Macro midterm practice quiz", focusMinutes = 70, streakDays = 5),
            )
        )

        val lofiId = socialDao.insertRoom(
            StudyRoomEntity(
                name = "Rooftop Lo-Fi Sprint",
                category = "Exam Prep",
                hostName = "Daniel K.",
                memberCount = 28,
                pomodoroMinutes = 25,
                ambience = "Lo-Fi",
                imageKey = "lofi",
                description = "High-energy 25/5 Pomodoro sprints for flashcards, problem sets, and final cram checks.",
            )
        )
        socialDao.insertPeers(
            listOf(
                RoomPeerEntity(roomId = lofiId, name = "Daniel K.", major = "Pre-Med", statusText = "Organic chem reaction cards", focusMinutes = 140, streakDays = 18),
                RoomPeerEntity(roomId = lofiId, name = "Sofia M.", major = "Law", statusText = "Case brief summaries", focusMinutes = 85, streakDays = 11),
                RoomPeerEntity(roomId = lofiId, name = "Omar A.", major = "Physics", statusText = "Electromagnetism derivations", focusMinutes = 60, streakDays = 6),
            )
        )

        val stemId = socialDao.insertRoom(
            StudyRoomEntity(
                name = "Morning Desk STEM Club",
                category = "STEM",
                hostName = "Hannah L.",
                memberCount = 19,
                pomodoroMinutes = 45,
                ambience = "Rain",
                imageKey = "desk",
                description = "Sunlight desk vibes. Check in with one math, coding, or lab task before starting.",
            )
        )
        socialDao.insertPeers(
            listOf(
                RoomPeerEntity(roomId = stemId, name = "Hannah L.", major = "Applied Math", statusText = "Taylor series proof set", focusMinutes = 110, streakDays = 16),
                RoomPeerEntity(roomId = stemId, name = "Noah B.", major = "Mech Eng", statusText = "Thermodynamics lab report", focusMinutes = 50, streakDays = 4),
            )
        )
    }

    if (socialDao.countPosts() == 0) {
        val p1 = socialDao.insertPost(
            CommunityPostEntity(
                authorName = "Priya S.",
                authorMajor = "Computer Science",
                tag = "Streak",
                body = "Hit a 21-day study streak by locking Reels behind Strict Mode after 8 AM. Turned dead scrolling minutes into two full Pomodoro blocks.",
                cheers = 24,
                createdAt = now - 2 * 3600_000L,
            )
        )
        socialDao.insertComment(
            PostCommentEntity(postId = p1, authorName = "Elena R.", text = "Huge milestone! The Shorts/Reels guard saves me every evening too.", createdAt = now - 1800_000L)
        )
        socialDao.insertPost(
            CommunityPostEntity(
                authorName = "Daniel K.",
                authorMajor = "Pre-Med",
                tag = "Study Tip",
                body = "Best workflow combo: import lecture notes into a Notebook, listen to the Audio Overview during a walk, then run the 5-card mastery quiz before bed.",
                cheers = 18,
                createdAt = now - 5 * 3600_000L,
            )
        )
        socialDao.insertPost(
            CommunityPostEntity(
                authorName = "Hannah L.",
                authorMajor = "Applied Math",
                tag = "Room Invite",
                body = "Running three 45-minute silent sprints in Morning Desk STEM Club tonight. Drop your goal in the room check-in!",
                cheers = 11,
                createdAt = now - 9 * 3600_000L,
            )
        )
    }
}
