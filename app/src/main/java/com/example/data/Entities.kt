package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val accentIndex: Int = 0,
    val summary: String = "",
    val studyGuide: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "sources",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("notebookId")],
)
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val title: String,
    val type: String, // "NOTE", "PDF_TEXT", "WEB_LINK", "YOUTUBE"
    val content: String,
    val selectedForChat: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("notebookId")],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val isUser: Boolean,
    val text: String,
    val citationTitles: String = "", // pipe-delimited source titles
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("notebookId")],
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val front: String,
    val back: String,
    val mastered: Boolean = false,
)

@Entity(
    tableName = "quiz_questions",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("notebookId")],
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val question: String,
    val optionsJson: String, // pipe-delimited 4 options
    val correctIndex: Int,
    val explanation: String,
)

@Entity(
    tableName = "audio_lines",
    foreignKeys = [
        ForeignKey(
            entity = NotebookEntity::class,
            parentColumns = ["id"],
            childColumns = ["notebookId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("notebookId")],
)
data class AudioLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val notebookId: Long,
    val orderIndex: Int,
    val speaker: String, // "Alex" or "Maya"
    val line: String,
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String = "General",
    val targetPomos: Int = 2,
    val completedPomos: Int = 0,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskTitle: String,
    val mode: String, // "POMODORO", "TIMER", "STOPWATCH"
    val durationMinutes: Int,
    val completedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocker_rules")
data class BlockerRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appName: String,
    val targetFeed: String,
    val enabled: Boolean = true,
    val dailyLimitMinutes: Int = 15,
    val blockedCountToday: Int = 0,
)

@Entity(tableName = "study_rooms")
data class StudyRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // "Silent Hall", "Exam Prep", "STEM", "Reading"
    val hostName: String,
    val memberCount: Int,
    val pomodoroMinutes: Int,
    val ambience: String, // "Rain", "Library", "Lo-Fi"
    val imageKey: String, // "library", "lofi", "desk"
    val description: String,
    val myStatusNote: String = "",
)

@Entity(
    tableName = "room_peers",
    foreignKeys = [
        ForeignKey(
            entity = StudyRoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("roomId")],
)
data class RoomPeerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roomId: Long,
    val name: String,
    val major: String,
    val statusText: String,
    val focusMinutes: Int,
    val streakDays: Int,
    val pinned: Boolean = false,
    val waved: Boolean = false,
)

@Entity(tableName = "community_posts")
data class CommunityPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val authorName: String,
    val authorMajor: String,
    val tag: String, // "Streak", "Study Tip", "Milestone", "Room Invite"
    val body: String,
    val cheers: Int = 0,
    val cheeredByMe: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "post_comments",
    foreignKeys = [
        ForeignKey(
            entity = CommunityPostEntity::class,
            parentColumns = ["id"],
            childColumns = ["postId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("postId")],
)
data class PostCommentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val postId: Long,
    val authorName: String,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)
