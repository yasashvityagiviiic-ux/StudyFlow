package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NotebookDao {
    @Query("SELECT * FROM notebooks ORDER BY createdAt DESC")
    fun observeNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    fun observeNotebook(id: Long): Flow<NotebookEntity?>

    @Query("SELECT COUNT(*) FROM notebooks")
    suspend fun countNotebooks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(notebook: NotebookEntity): Long

    @Update
    suspend fun updateNotebook(notebook: NotebookEntity)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: Long)

    // Sources
    @Query("SELECT * FROM sources WHERE notebookId = :notebookId ORDER BY addedAt ASC")
    fun observeSources(notebookId: Long): Flow<List<SourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity): Long

    @Query("UPDATE sources SET selectedForChat = :selected WHERE id = :sourceId")
    suspend fun setSourceSelected(sourceId: Long, selected: Boolean)

    @Query("DELETE FROM sources WHERE id = :sourceId")
    suspend fun deleteSource(sourceId: Long)

    // Chat
    @Query("SELECT * FROM chat_messages WHERE notebookId = :notebookId ORDER BY timestamp ASC")
    fun observeChat(notebookId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE notebookId = :notebookId")
    suspend fun clearChat(notebookId: Long)

    // Flashcards
    @Query("SELECT * FROM flashcards WHERE notebookId = :notebookId ORDER BY id ASC")
    fun observeFlashcards(notebookId: Long): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Query("DELETE FROM flashcards WHERE notebookId = :notebookId")
    suspend fun clearFlashcards(notebookId: Long)

    @Query("UPDATE flashcards SET mastered = :mastered WHERE id = :cardId")
    suspend fun setFlashcardMastered(cardId: Long, mastered: Boolean)

    // Quiz
    @Query("SELECT * FROM quiz_questions WHERE notebookId = :notebookId ORDER BY id ASC")
    fun observeQuiz(notebookId: Long): Flow<List<QuizQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(questions: List<QuizQuestionEntity>)

    @Query("DELETE FROM quiz_questions WHERE notebookId = :notebookId")
    suspend fun clearQuiz(notebookId: Long)

    // Audio Overview
    @Query("SELECT * FROM audio_lines WHERE notebookId = :notebookId ORDER BY orderIndex ASC")
    fun observeAudioLines(notebookId: Long): Flow<List<AudioLineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudioLines(lines: List<AudioLineEntity>)

    @Query("DELETE FROM audio_lines WHERE notebookId = :notebookId")
    suspend fun clearAudioLines(notebookId: Long)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM study_tasks ORDER BY isDone ASC, createdAt DESC")
    fun observeTasks(): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: StudyTaskEntity): Long

    @Query("UPDATE study_tasks SET isDone = :done WHERE id = :id")
    suspend fun setTaskDone(id: Long, done: Boolean)

    @Query("UPDATE study_tasks SET completedPomos = completedPomos + 1 WHERE id = :id")
    suspend fun incrementTaskPomo(id: Long)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    fun observeSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("SELECT * FROM blocker_rules ORDER BY id ASC")
    fun observeBlockerRules(): Flow<List<BlockerRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockerRules(rules: List<BlockerRuleEntity>)

    @Query("UPDATE blocker_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE blocker_rules SET dailyLimitMinutes = :limit WHERE id = :id")
    suspend fun setRuleLimit(id: Long, limit: Int)

    @Query("UPDATE blocker_rules SET blockedCountToday = blockedCountToday + 1 WHERE id = :id")
    suspend fun recordBlockedAttempt(id: Long)

    @Query("SELECT COUNT(*) FROM blocker_rules")
    suspend fun countBlockerRules(): Int
}

@Dao
interface SocialDao {
    @Query("SELECT * FROM study_rooms ORDER BY memberCount DESC")
    fun observeRooms(): Flow<List<StudyRoomEntity>>

    @Query("SELECT * FROM room_peers WHERE roomId = :roomId ORDER BY pinned DESC, focusMinutes DESC")
    fun observePeers(roomId: Long): Flow<List<RoomPeerEntity>>

    @Query("UPDATE room_peers SET pinned = :pinned WHERE id = :peerId")
    suspend fun setPeerPinned(peerId: Long, pinned: Boolean)

    @Query("UPDATE room_peers SET waved = 1 WHERE id = :peerId")
    suspend fun wavePeer(peerId: Long)

    @Query("UPDATE study_rooms SET myStatusNote = :status WHERE id = :roomId")
    suspend fun updateMyRoomStatus(roomId: Long, status: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: StudyRoomEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeers(peers: List<RoomPeerEntity>)

    @Query("SELECT COUNT(*) FROM study_rooms")
    suspend fun countRooms(): Int

    @Query("SELECT * FROM community_posts ORDER BY createdAt DESC")
    fun observePosts(): Flow<List<CommunityPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPostEntity): Long

    @Query("UPDATE community_posts SET cheeredByMe = :cheered, cheers = cheers + :delta WHERE id = :postId")
    suspend fun toggleCheer(postId: Long, cheered: Boolean, delta: Int)

    @Query("SELECT * FROM post_comments ORDER BY createdAt ASC")
    fun observeAllComments(): Flow<List<PostCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: PostCommentEntity): Long

    @Query("SELECT COUNT(*) FROM community_posts")
    suspend fun countPosts(): Int
}
