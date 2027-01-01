package com.example.ui

import android.app.Application
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.FirebaseAiRepository
import com.example.audio.AmbientSoundEngine
import com.example.audio.AmbientTrack
import com.example.audio.AudioOverviewPlayer
import com.example.audio.AudioPlaybackState
import com.example.firebase.StudyFlowFirestoreRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import com.example.data.AudioLineEntity
import com.example.data.BlockerRuleEntity
import com.example.data.ChatMessageEntity
import com.example.data.CommunityPostEntity
import com.example.data.FlashcardEntity
import com.example.data.FocusSessionEntity
import com.example.data.NotebookEntity
import com.example.data.PostCommentEntity
import com.example.data.QuizQuestionEntity
import com.example.data.RoomPeerEntity
import com.example.data.SourceEntity
import com.example.data.StudyFlowDatabase
import com.example.data.StudyPreferences
import com.example.data.StudyRoomEntity
import com.example.data.StudyTaskEntity
import com.example.data.UserSettings
import com.example.data.seedDatabaseIfNeeded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TimerMode(val label: String) {
    POMODORO("Pomodoro"),
    TIMER("Timer"),
    STOPWATCH("Stopwatch"),
}

enum class TimerPhase(val label: String) {
    FOCUS("Deep Focus"),
    BREAK("Short Break"),
}

data class TimerUiState(
    val mode: TimerMode = TimerMode.POMODORO,
    val phase: TimerPhase = TimerPhase.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedStopwatchSeconds: Int = 0,
    val isRunning: Boolean = false,
    val strictMode: Boolean = false,
    val customMinutes: Int = 40,
    val selectedTaskId: Long? = null,
    val activeTrack: AmbientTrack = AmbientTrack.OFF,
    val volume: Float = 0.45f,
    val completedBannerMessage: String? = null,
)

data class DayStat(val label: String, val minutes: Int, val isToday: Boolean)

data class FocusInsights(
    val todayMinutes: Int = 0,
    val streakDays: Int = 1,
    val totalSessions: Int = 0,
    val blockedToday: Int = 0,
    val weekBars: List<DayStat> = emptyList(),
)

data class LeaderboardEntry(
    val name: String,
    val major: String,
    val weeklyMinutes: Int,
    val streakDays: Int,
    val isMe: Boolean = false,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class StudyFlowViewModel(application: Application) : AndroidViewModel(application) {
    private val db = StudyFlowDatabase.getInstance(application)
    private val notebookDao = db.notebookDao()
    private val focusDao = db.focusDao()
    private val socialDao = db.socialDao()

    val aiRepository: AiRepository = FirebaseAiRepository()
    private val firestoreRepo = StudyFlowFirestoreRepository(application)
    private val prefs = StudyPreferences(application)
    val ambientEngine = AmbientSoundEngine()
    val audioPlayer = AudioOverviewPlayer(application)

    val settings: StateFlow<UserSettings> = prefs.settings
    val audioPlaybackState: StateFlow<AudioPlaybackState> = audioPlayer.state

    // --- Navigation selection state ---
    private val _selectedNotebookId = MutableStateFlow<Long?>(null)
    val selectedNotebookId: StateFlow<Long?> = _selectedNotebookId.asStateFlow()

    private val _activeRoomId = MutableStateFlow<Long?>(null)
    val activeRoomId: StateFlow<Long?> = _activeRoomId.asStateFlow()

    // --- AI busy flags ---
    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiStatusMessage = MutableStateFlow<String?>(null)
    val aiStatusMessage: StateFlow<String?> = _aiStatusMessage.asStateFlow()

    // --- Timer state ---
    private val _timer = MutableStateFlow(
        TimerUiState(
            totalSeconds = prefs.settings.value.pomodoroMinutes * 60,
            remainingSeconds = prefs.settings.value.pomodoroMinutes * 60,
            strictMode = prefs.settings.value.strictModeDefault,
        )
    )
    val timer: StateFlow<TimerUiState> = _timer.asStateFlow()
    private var timerJob: Job? = null

    // --- Reactive Room Flows ---
    val notebooks: StateFlow<List<NotebookEntity>> = notebookDao.observeNotebooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedNotebook: StateFlow<NotebookEntity?> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(null) else notebookDao.observeNotebook(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeSources: StateFlow<List<SourceEntity>> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else notebookDao.observeSources(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeChat: StateFlow<List<ChatMessageEntity>> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else notebookDao.observeChat(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeFlashcards: StateFlow<List<FlashcardEntity>> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else notebookDao.observeFlashcards(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeQuiz: StateFlow<List<QuizQuestionEntity>> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else notebookDao.observeQuiz(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAudioLines: StateFlow<List<AudioLineEntity>> = _selectedNotebookId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else notebookDao.observeAudioLines(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<StudyTaskEntity>> = focusDao.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<FocusSessionEntity>> = focusDao.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockerRules: StateFlow<List<BlockerRuleEntity>> = focusDao.observeBlockerRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rooms: StateFlow<List<StudyRoomEntity>> = socialDao.observeRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRoomPeers: StateFlow<List<RoomPeerEntity>> = _activeRoomId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else socialDao.observePeers(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val posts: StateFlow<List<CommunityPostEntity>> = socialDao.observePosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val comments: StateFlow<List<PostCommentEntity>> = socialDao.observeAllComments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val insights: StateFlow<FocusInsights> = combine(sessions, blockerRules) { allSessions, rules ->
        val dayLabels = arrayOf("S", "M", "T", "W", "T", "F", "S")
        val cal = Calendar.getInstance()
        val startOfToday = startOfDayMillis(cal.timeInMillis)
        val dayMs = 86_400_000L

        val bars = (6 downTo 0).map { offset ->
            val dayStart = startOfToday - offset * dayMs
            val dayEnd = dayStart + dayMs
            val sum = allSessions.filter { it.completedAt in dayStart until dayEnd }.sumOf { it.durationMinutes }
            val c = Calendar.getInstance().apply { timeInMillis = dayStart }
            val lbl = dayLabels[c.get(Calendar.DAY_OF_WEEK) - 1]
            DayStat(label = lbl, minutes = sum, isToday = offset == 0)
        }
        val todayMins = bars.lastOrNull()?.minutes ?: 0
        val streak = bars.reversed().takeWhile { it.minutes > 0 }.count().coerceAtLeast(if (todayMins > 0) 1 else 0)
        FocusInsights(
            todayMinutes = todayMins,
            streakDays = streak,
            totalSessions = allSessions.size,
            blockedToday = rules.sumOf { it.blockedCountToday },
            weekBars = bars,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocusInsights())

    val leaderboard: StateFlow<List<LeaderboardEntry>> = combine(insights, settings) { ins, user ->
        val myWeekly = ins.weekBars.sumOf { it.minutes }
        listOf(
            LeaderboardEntry("Priya S.", "Computer Science", 615, 21),
            LeaderboardEntry("Elena R.", "Neuroscience", 540, 14),
            LeaderboardEntry("Daniel K.", "Pre-Med", 495, 18),
            LeaderboardEntry(user.displayName, user.major, myWeekly, ins.streakDays.coerceAtLeast(1), isMe = true),
            LeaderboardEntry("Marcus T.", "Architecture", 380, 9),
            LeaderboardEntry("Hannah L.", "Applied Math", 345, 16),
        ).sortedByDescending { it.weeklyMinutes }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabaseIfNeeded(db)
        }
    }

    private fun startOfDayMillis(time: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    // --- Settings ---
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        prefs.update(transform)
        val updated = prefs.settings.value
        val current = _timer.value
        if (!current.isRunning && current.mode == TimerMode.POMODORO) {
            val mins = if (current.phase == TimerPhase.FOCUS) updated.pomodoroMinutes else updated.breakMinutes
            _timer.value = current.copy(totalSeconds = mins * 60, remainingSeconds = mins * 60)
        }
        viewModelScope.launch(Dispatchers.IO) {
            firestoreRepo.upsertUserProfile(
                displayName = updated.displayName,
                major = updated.major,
                dailyGoalMinutes = updated.dailyGoalMinutes,
                pomodoroMinutes = updated.pomodoroMinutes,
                breakMinutes = updated.breakMinutes,
                strictModeDefault = updated.strictModeDefault,
            )
        }
    }

    // --- Timer actions ---
    fun setTimerMode(mode: TimerMode) {
        if (_timer.value.isRunning && _timer.value.strictMode) return
        stopTimerLoop()
        val s = prefs.settings.value
        val secs = when (mode) {
            TimerMode.POMODORO -> s.pomodoroMinutes * 60
            TimerMode.TIMER -> _timer.value.customMinutes * 60
            TimerMode.STOPWATCH -> 0
        }
        _timer.value = _timer.value.copy(
            mode = mode,
            phase = TimerPhase.FOCUS,
            totalSeconds = secs,
            remainingSeconds = secs,
            elapsedStopwatchSeconds = 0,
            isRunning = false,
            completedBannerMessage = null,
        )
    }

    fun setCustomTimerMinutes(minutes: Int) {
        if (_timer.value.isRunning) return
        val clamped = minutes.coerceIn(5, 180)
        _timer.value = _timer.value.copy(
            customMinutes = clamped,
            totalSeconds = if (_timer.value.mode == TimerMode.TIMER) clamped * 60 else _timer.value.totalSeconds,
            remainingSeconds = if (_timer.value.mode == TimerMode.TIMER) clamped * 60 else _timer.value.remainingSeconds,
        )
    }

    fun setStrictMode(enabled: Boolean) {
        if (_timer.value.isRunning && !enabled) return // Can't turn off strict mode mid-session
        _timer.value = _timer.value.copy(strictMode = enabled)
    }

    fun selectTaskForTimer(taskId: Long?) {
        _timer.value = _timer.value.copy(selectedTaskId = if (_timer.value.selectedTaskId == taskId) null else taskId)
    }

    fun selectAmbientTrack(track: AmbientTrack) {
        ambientEngine.selectTrack(track)
        _timer.value = _timer.value.copy(activeTrack = track)
    }

    fun setAmbientVolume(value: Float) {
        ambientEngine.setVolume(value)
        _timer.value = _timer.value.copy(volume = value)
    }

    fun toggleTimer() {
        val state = _timer.value
        if (state.isRunning) {
            stopTimerLoop()
            _timer.value = state.copy(isRunning = false)
        } else {
            _timer.value = state.copy(isRunning = true, completedBannerMessage = null)
            startTimerLoop()
        }
    }

    fun forceExitStrictSession() {
        stopTimerLoop()
        resetTimerInternal()
    }

    fun resetTimer() {
        stopTimerLoop()
        resetTimerInternal()
    }

    private fun resetTimerInternal() {
        val s = prefs.settings.value
        val state = _timer.value
        val secs = when (state.mode) {
            TimerMode.POMODORO -> if (state.phase == TimerPhase.FOCUS) s.pomodoroMinutes * 60 else s.breakMinutes * 60
            TimerMode.TIMER -> state.customMinutes * 60
            TimerMode.STOPWATCH -> 0
        }
        _timer.value = state.copy(
            isRunning = false,
            totalSeconds = secs,
            remainingSeconds = secs,
            elapsedStopwatchSeconds = 0,
            completedBannerMessage = null,
        )
    }

    fun finishStopwatchAndLog() {
        val elapsed = _timer.value.elapsedStopwatchSeconds
        stopTimerLoop()
        val loggedMinutes = (elapsed / 60).coerceAtLeast(1)
        if (elapsed >= 5) {
            logFocusSession(loggedMinutes, "STOPWATCH")
            _timer.value = _timer.value.copy(
                isRunning = false,
                elapsedStopwatchSeconds = 0,
                completedBannerMessage = "Logged $loggedMinutes min stopwatch session!",
            )
        } else {
            _timer.value = _timer.value.copy(isRunning = false, elapsedStopwatchSeconds = 0)
        }
    }

    fun skipPhase() {
        stopTimerLoop()
        val state = _timer.value
        if (state.mode == TimerMode.POMODORO) {
            val nextPhase = if (state.phase == TimerPhase.FOCUS) TimerPhase.BREAK else TimerPhase.FOCUS
            val nextSecs = if (nextPhase == TimerPhase.FOCUS) prefs.settings.value.pomodoroMinutes * 60 else prefs.settings.value.breakMinutes * 60
            _timer.value = state.copy(
                phase = nextPhase,
                totalSeconds = nextSecs,
                remainingSeconds = nextSecs,
                isRunning = false,
                completedBannerMessage = null,
            )
        }
    }

    fun dismissCompletedBanner() {
        _timer.value = _timer.value.copy(completedBannerMessage = null)
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _timer.value
                if (!cur.isRunning) break
                if (cur.mode == TimerMode.STOPWATCH) {
                    _timer.value = cur.copy(elapsedStopwatchSeconds = cur.elapsedStopwatchSeconds + 1)
                } else {
                    val nextRemaining = cur.remainingSeconds - 1
                    if (nextRemaining <= 0) {
                        vibrateComplete()
                        if (cur.mode == TimerMode.POMODORO && cur.phase == TimerPhase.FOCUS) {
                            val mins = (cur.totalSeconds / 60).coerceAtLeast(1)
                            logFocusSession(mins, "POMODORO")
                            val breakSecs = prefs.settings.value.breakMinutes * 60
                            _timer.value = cur.copy(
                                isRunning = false,
                                phase = TimerPhase.BREAK,
                                totalSeconds = breakSecs,
                                remainingSeconds = breakSecs,
                                completedBannerMessage = "Focus block complete! Logged +$mins min. Time for a break.",
                            )
                        } else if (cur.mode == TimerMode.POMODORO && cur.phase == TimerPhase.BREAK) {
                            val focusSecs = prefs.settings.value.pomodoroMinutes * 60
                            _timer.value = cur.copy(
                                isRunning = false,
                                phase = TimerPhase.FOCUS,
                                totalSeconds = focusSecs,
                                remainingSeconds = focusSecs,
                                completedBannerMessage = "Break finished — ready for your next deep block!",
                            )
                        } else {
                            val mins = (cur.totalSeconds / 60).coerceAtLeast(1)
                            logFocusSession(mins, "TIMER")
                            _timer.value = cur.copy(
                                isRunning = false,
                                remainingSeconds = cur.totalSeconds,
                                completedBannerMessage = "Timer complete! Logged +$mins min of focus.",
                            )
                        }
                        break
                    } else {
                        _timer.value = cur.copy(remainingSeconds = nextRemaining)
                    }
                }
            }
        }
    }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun logFocusSession(minutes: Int, mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val selectedId = _timer.value.selectedTaskId
            val matchedTask = if (selectedId != null) {
                focusDao.incrementTaskPomo(selectedId)
                tasks.value.firstOrNull { it.id == selectedId }
            } else {
                null
            }
            val taskTitle = matchedTask?.title ?: "Focused study"
            focusDao.insertSession(
                FocusSessionEntity(
                    taskTitle = taskTitle,
                    mode = mode,
                    durationMinutes = minutes,
                )
            )
            if (matchedTask != null) {
                firestoreRepo.syncTask(
                    localId = matchedTask.id,
                    title = matchedTask.title,
                    subject = matchedTask.subject,
                    targetPomos = matchedTask.targetPomos,
                    completedPomos = matchedTask.completedPomos + 1,
                    completed = matchedTask.isDone,
                )
            }
            firestoreRepo.recordFocusSession(taskTitle, mode, minutes)
        }
    }

    private fun vibrateComplete() {
        try {
            val app = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    // --- Tasks & Blocker Rules ---
    fun addTask(title: String, subject: String, targetPomos: Int) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val cleanTitle = title.trim()
            val cleanSubject = subject.trim().ifBlank { "General" }
            val cleanTarget = targetPomos.coerceIn(1, 10)
            val id = focusDao.insertTask(
                StudyTaskEntity(
                    title = cleanTitle,
                    subject = cleanSubject,
                    targetPomos = cleanTarget,
                )
            )
            firestoreRepo.syncTask(id, cleanTitle, cleanSubject, cleanTarget, 0, false)
        }
    }

    fun toggleTaskDone(task: StudyTaskEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextDone = !task.isDone
            focusDao.setTaskDone(task.id, nextDone)
            firestoreRepo.syncTask(task.id, task.title, task.subject, task.targetPomos, task.completedPomos, nextDone)
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            focusDao.deleteTask(id)
            if (_timer.value.selectedTaskId == id) {
                _timer.value = _timer.value.copy(selectedTaskId = null)
            }
        }
    }

    fun toggleBlockerRule(rule: BlockerRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            focusDao.setRuleEnabled(rule.id, !rule.enabled)
        }
    }

    fun updateBlockerLimit(rule: BlockerRuleEntity, minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            focusDao.setRuleLimit(rule.id, minutes.coerceIn(0, 120))
        }
    }

    fun simulateGuardCheck(rule: BlockerRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            focusDao.recordBlockedAttempt(rule.id)
        }
    }

    // --- Notebooks & AI Studio ---
    fun openNotebook(id: Long?) {
        if (id != _selectedNotebookId.value) {
            audioPlayer.pause()
            _aiStatusMessage.value = null
        }
        _selectedNotebookId.value = id
    }

    fun createNotebook(title: String, subject: String, accentIndex: Int) {
        if (title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val cleanTitle = title.trim()
            val cleanSubject = subject.trim().ifBlank { "Study" }
            val summary = "New notebook ready for lecture notes, links, and study lab prep."
            val id = notebookDao.insertNotebook(
                NotebookEntity(
                    title = cleanTitle,
                    subject = cleanSubject,
                    accentIndex = accentIndex,
                    summary = summary,
                )
            )
            _selectedNotebookId.value = id
            firestoreRepo.syncNotebook(id, cleanTitle, cleanSubject, accentIndex, summary, "")
        }
    }

    fun deleteNotebook(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            notebookDao.deleteNotebook(id)
            if (_selectedNotebookId.value == id) {
                _selectedNotebookId.value = null
            }
            firestoreRepo.deleteSyncedNotebook(id)
        }
    }

    fun addSource(notebookId: Long, title: String, type: String, content: String) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            notebookDao.insertSource(
                SourceEntity(
                    notebookId = notebookId,
                    title = title.trim(),
                    type = type,
                    content = content.trim(),
                )
            )
        }
    }

    fun toggleSourceSelected(source: SourceEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            notebookDao.setSourceSelected(source.id, !source.selectedForChat)
        }
    }

    fun deleteSource(sourceId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            notebookDao.deleteSource(sourceId)
        }
    }

    fun askNotebookQuestion(notebook: NotebookEntity, question: String) {
        if (question.isBlank() || _aiLoading.value) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiStatusMessage.value = null
            notebookDao.insertChatMessage(
                ChatMessageEntity(notebookId = notebook.id, isUser = true, text = question.trim())
            )
            try {
                val sources = activeSources.first().filter { it.selectedForChat }
                val reply = aiRepository.askGroundedQuestion(notebook.title, sources, question.trim())
                notebookDao.insertChatMessage(
                    ChatMessageEntity(
                        notebookId = notebook.id,
                        isUser = false,
                        text = reply.answerText,
                        citationTitles = reply.citedSourceTitles.joinToString("|"),
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e("StudyFlowVM", "AI Q&A timed out", e)
                _aiStatusMessage.value = "Gemini timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudyFlowVM", "AI Q&A failed", e)
                _aiStatusMessage.value = e.localizedMessage ?: "Failed to reach Gemini AI."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun regenerateAudioOverview(notebook: NotebookEntity) {
        if (_aiLoading.value) return
        viewModelScope.launch {
            audioPlayer.pause()
            _aiLoading.value = true
            _aiStatusMessage.value = null
            try {
                val sources = activeSources.first().filter { it.selectedForChat }
                val generated = aiRepository.generateAudioOverview(notebook.title, sources)
                notebookDao.clearAudioLines(notebook.id)
                notebookDao.insertAudioLines(
                    generated.mapIndexed { idx, line ->
                        AudioLineEntity(notebookId = notebook.id, orderIndex = idx, speaker = line.speaker, line = line.line)
                    }
                )
                _aiStatusMessage.value = "Generated live Gemini Audio Overview from ${sources.size} active source(s)."
            } catch (e: TimeoutCancellationException) {
                Log.e("StudyFlowVM", "Audio Overview timed out", e)
                _aiStatusMessage.value = "Audio Overview timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudyFlowVM", "Audio Overview failed", e)
                _aiStatusMessage.value = e.localizedMessage ?: "Failed to generate Audio Overview."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun regenerateFlashcards(notebook: NotebookEntity) {
        if (_aiLoading.value) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiStatusMessage.value = null
            try {
                val sources = activeSources.first().filter { it.selectedForChat }
                val generated = aiRepository.generateFlashcards(notebook.title, sources)
                notebookDao.clearFlashcards(notebook.id)
                notebookDao.insertFlashcards(
                    generated.map {
                        FlashcardEntity(notebookId = notebook.id, front = it.front, back = it.back)
                    }
                )
                _aiStatusMessage.value = "Generated ${generated.size} live Gemini flashcards."
            } catch (e: TimeoutCancellationException) {
                Log.e("StudyFlowVM", "Flashcards timed out", e)
                _aiStatusMessage.value = "Flashcard generation timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudyFlowVM", "Flashcards failed", e)
                _aiStatusMessage.value = e.localizedMessage ?: "Failed to generate flashcards."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun toggleFlashcardMastered(card: FlashcardEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            notebookDao.setFlashcardMastered(card.id, !card.mastered)
        }
    }

    fun regenerateQuiz(notebook: NotebookEntity) {
        if (_aiLoading.value) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiStatusMessage.value = null
            try {
                val sources = activeSources.first().filter { it.selectedForChat }
                val generated = aiRepository.generateQuiz(notebook.title, sources)
                notebookDao.clearQuiz(notebook.id)
                notebookDao.insertQuiz(
                    generated.map {
                        QuizQuestionEntity(
                            notebookId = notebook.id,
                            question = it.question,
                            optionsJson = it.options.joinToString("|"),
                            correctIndex = it.correctIndex,
                            explanation = it.explanation,
                        )
                    }
                )
                _aiStatusMessage.value = "Generated ${generated.size} live Gemini quiz questions."
            } catch (e: TimeoutCancellationException) {
                Log.e("StudyFlowVM", "Quiz timed out", e)
                _aiStatusMessage.value = "Quiz generation timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudyFlowVM", "Quiz failed", e)
                _aiStatusMessage.value = e.localizedMessage ?: "Failed to generate quiz."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun regenerateStudyGuide(notebook: NotebookEntity) {
        if (_aiLoading.value) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiStatusMessage.value = null
            try {
                val sources = activeSources.first().filter { it.selectedForChat }
                val guide = aiRepository.generateStudyGuide(notebook.title, sources)
                notebookDao.updateNotebook(notebook.copy(studyGuide = guide))
                firestoreRepo.syncNotebook(
                    notebook.id,
                    notebook.title,
                    notebook.subject,
                    notebook.accentIndex,
                    notebook.summary,
                    guide,
                )
                _aiStatusMessage.value = "Updated live Gemini study guide."
            } catch (e: TimeoutCancellationException) {
                Log.e("StudyFlowVM", "Study guide timed out", e)
                _aiStatusMessage.value = "Study guide generation timed out. Please retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudyFlowVM", "Study guide failed", e)
                _aiStatusMessage.value = e.localizedMessage ?: "Failed to generate study guide."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun clearAiStatusMessage() {
        _aiStatusMessage.value = null
    }

    // --- Live Study Rooms & Community ---
    fun joinRoom(roomId: Long?) {
        _activeRoomId.value = roomId
    }

    fun togglePinPeer(peer: RoomPeerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            socialDao.setPeerPinned(peer.id, !peer.pinned)
        }
    }

    fun waveAtPeer(peer: RoomPeerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            socialDao.wavePeer(peer.id)
        }
    }

    fun updateMyRoomStatus(roomId: Long, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanStatus = status.trim()
            socialDao.updateMyRoomStatus(roomId, cleanStatus)
            val u = prefs.settings.value
            val todayMins = insights.value.todayMinutes
            firestoreRepo.upsertRoomCheckin("room_$roomId", u.displayName, u.major, cleanStatus, todayMins)
        }
    }

    fun createPost(tag: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val u = prefs.settings.value
            val cleanBody = body.trim()
            socialDao.insertPost(
                CommunityPostEntity(
                    authorName = u.displayName,
                    authorMajor = u.major,
                    tag = tag,
                    body = cleanBody,
                )
            )
            firestoreRepo.createCommunityPost(u.displayName, u.major, tag, cleanBody)
        }
    }

    fun toggleCheerPost(post: CommunityPostEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = !post.cheeredByMe
            socialDao.toggleCheer(post.id, next, if (next) 1 else -1)
        }
    }

    fun addComment(postId: Long, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            socialDao.insertComment(
                PostCommentEntity(
                    postId = postId,
                    authorName = prefs.settings.value.displayName,
                    text = text.trim(),
                )
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        ambientEngine.stop()
        audioPlayer.release()
    }
}
