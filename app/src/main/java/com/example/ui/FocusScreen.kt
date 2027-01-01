package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AmbientTrack
import com.example.data.BlockerRuleEntity
import com.example.data.StudyTaskEntity
import com.example.ui.components.StudyArtwork
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun FocusScreen(
    viewModel: StudyFlowViewModel,
    modifier: Modifier = Modifier,
) {
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val blockerRules by viewModel.blockerRules.collectAsStateWithLifecycle()

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showStrictExitDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Completion banner
        item {
            AnimatedVisibility(visible = timer.completedBannerMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = timer.completedBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.dismissCompletedBanner() }) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        // Hero Timer Card with Atmospheric Desk Backdrop
        item {
            FocusTimerCard(
                timer = timer,
                activeTask = tasks.firstOrNull { it.id == timer.selectedTaskId },
                onModeSelected = { viewModel.setTimerMode(it) },
                onCustomMinutesChange = { viewModel.setCustomTimerMinutes(it) },
                onToggleStrict = { viewModel.setStrictMode(it) },
                onPlayPause = {
                    if (timer.isRunning && timer.strictMode) {
                        showStrictExitDialog = true
                    } else {
                        viewModel.toggleTimer()
                    }
                },
                onReset = {
                    if (timer.isRunning && timer.strictMode) {
                        showStrictExitDialog = true
                    } else {
                        viewModel.resetTimer()
                    }
                },
                onFinishStopwatch = { viewModel.finishStopwatchAndLog() },
                onSkipPhase = { viewModel.skipPhase() },
            )
        }

        // Science-backed Ambient Focus Sound Mixer
        item {
            AmbientSoundCard(
                activeTrack = timer.activeTrack,
                volume = timer.volume,
                onSelectTrack = { viewModel.selectAmbientTrack(it) },
                onVolumeChange = { viewModel.setAmbientVolume(it) },
            )
        }

        // Today's Study Tasks (StudyStream integrated checklist)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Today's Focus Tasks", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Tap a task to link it to your timer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(
                    onClick = { showAddTaskDialog = true },
                    modifier = Modifier.testTag("add_task_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.cd_add_task))
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "No study tasks yet — tap + to add your next milestone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                StudyTaskRow(
                    task = task,
                    isSelected = task.id == timer.selectedTaskId,
                    onSelect = { viewModel.selectTaskForTimer(task.id) },
                    onToggleDone = { viewModel.toggleTaskDone(task) },
                    onDelete = { viewModel.deleteTask(task.id) },
                )
            }
        }

        // Daily Insights & 7-Day Bar Chart (Regain)
        item {
            InsightsCard(
                insights = insights,
                dailyGoalMinutes = settings.dailyGoalMinutes,
            )
        }

        // Targeted Feed & App Shield (Regain)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text("Distraction Guard", style = MaterialTheme.typography.headlineMedium)
                }
                Text(
                    "Target infinite-scroll feeds like Reels & Shorts while keeping useful tools open. Rules act as in-app focus commitments and guard reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(blockerRules, key = { it.id }) { rule ->
            BlockerRuleCard(
                rule = rule,
                onToggle = { viewModel.toggleBlockerRule(rule) },
                onCheckGuard = { viewModel.simulateGuardCheck(rule) },
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onAdd = { title, subject, pomos ->
                viewModel.addTask(title, subject, pomos)
                showAddTaskDialog = false
            },
        )
    }

    if (showStrictExitDialog) {
        AlertDialog(
            onDismissRequest = { showStrictExitDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
            title = { Text("Strict Mode Active") },
            text = {
                Text("You locked this focus session to beat distractions. Ending early breaks this sprint — are you sure you want to step out?")
            },
            confirmButton = {
                Button(
                    onClick = { showStrictExitDialog = false },
                    modifier = Modifier.testTag("strict_stay_button"),
                ) {
                    Text("Stay Focused")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.forceExitStrictSession()
                        showStrictExitDialog = false
                    },
                    modifier = Modifier.testTag("strict_end_button"),
                ) {
                    Text("End Session", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun FocusTimerCard(
    timer: TimerUiState,
    activeTask: StudyTaskEntity?,
    onModeSelected: (TimerMode) -> Unit,
    onCustomMinutesChange: (Int) -> Unit,
    onToggleStrict: (Boolean) -> Unit,
    onPlayPause: () -> Unit,
    onReset: () -> Unit,
    onFinishStopwatch: () -> Unit,
    onSkipPhase: () -> Unit,
) {
    val progressTarget = when (timer.mode) {
        TimerMode.STOPWATCH -> ((timer.elapsedStopwatchSeconds % 60) / 60f)
        else -> if (timer.totalSeconds > 0) {
            1f - (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat())
        } else 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f),
        label = "timerProgress",
    )

    val displaySeconds = if (timer.mode == TimerMode.STOPWATCH) timer.elapsedStopwatchSeconds else timer.remainingSeconds
    val formatted = "%02d:%02d".format(displaySeconds / 60, displaySeconds % 60)

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Atmospheric desk banner strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
            ) {
                StudyArtwork(
                    resId = R.drawable.img_focus_desk,
                    contentDescription = stringResource(R.string.cd_study_desk),
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Black.copy(alpha = 0.62f),
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timer.mode == TimerMode.POMODORO) timer.phase.label else timer.mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFDE3CC),
                        )
                        Text(
                            text = activeTask?.title ?: "Ready for deep work",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (timer.strictMode) Color(0xFFD96B27) else Color.Black.copy(alpha = 0.4f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onToggleStrict(!timer.strictMode) }
                            .testTag("strict_mode_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (timer.strictMode) Icons.Rounded.Lock else Icons.Outlined.Lock,
                                contentDescription = stringResource(R.string.cd_strict_mode),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (timer.strictMode) "Strict On" else "Strict",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TimerMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = timer.mode == mode,
                            onClick = { onModeSelected(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, TimerMode.entries.size),
                            enabled = !(timer.isRunning && timer.strictMode),
                            modifier = Modifier.testTag("timer_mode_${mode.name.lowercase()}"),
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }

                // Radial Arc Timer
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                val arcColor = if (timer.phase == TimerPhase.BREAK && timer.mode == TimerMode.POMODORO) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                }

                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val strokeWidth = 14.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when {
                                timer.isRunning && timer.strictMode -> "Locked in"
                                timer.isRunning -> "Stay present"
                                timer.mode == TimerMode.STOPWATCH -> "Tap play to count up"
                                else -> "Tap start"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (timer.mode == TimerMode.TIMER && !timer.isRunning) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Duration", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "${timer.customMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = timer.customMinutes.toFloat(),
                            onValueChange = { onCustomMinutesChange((it.toInt() / 5) * 5) },
                            valueRange = 5f..120f,
                        )
                    }
                }

                // Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = onReset,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("timer_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_timer),
                        )
                    }

                    Button(
                        onClick = onPlayPause,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = arcColor,
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .testTag("timer_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause_timer),
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (timer.isRunning) "Pause" else "Start Focus",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }

                    if (timer.mode == TimerMode.STOPWATCH && timer.elapsedStopwatchSeconds > 0) {
                        FilledTonalIconButton(
                            onClick = onFinishStopwatch,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("timer_stop_log_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Finish and log session")
                        }
                    } else if (timer.mode == TimerMode.POMODORO) {
                        FilledTonalIconButton(
                            onClick = onSkipPhase,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("timer_skip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SkipNext,
                                contentDescription = stringResource(R.string.cd_skip_break),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientSoundCard(
    activeTrack: AmbientTrack,
    volume: Float,
    onSelectTrack: (AmbientTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text("Focus Soundscapes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = activeTrack.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AmbientTrack.entries) { track ->
                    FilterChip(
                        selected = activeTrack == track,
                        onClick = { onSelectTrack(track) },
                        label = { Text(track.label) },
                        modifier = Modifier.testTag("sound_chip_${track.name.lowercase()}"),
                    )
                }
            }
            AnimatedVisibility(visible = activeTrack != AmbientTrack.OFF) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Slider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyTaskRow(
    task: StudyTaskEntity,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("task_item_${task.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (task.isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (task.isDone) "Mark incomplete" else "Mark complete",
                    tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = task.subject,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "• ${task.completedPomos}/${task.targetPomos} pomos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun InsightsCard(
    insights: FocusInsights,
    dailyGoalMinutes: Int,
) {
    val goalProgress = (insights.todayMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val mutedColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val maxBar = (insights.weekBars.maxOfOrNull { it.minutes } ?: 60).coerceAtLeast(30)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Daily Focus Insights", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${insights.todayMinutes} / $dailyGoalMinutes min today",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${(goalProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { goalProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
            )

            // 7-day bar chart
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                ) {
                    val count = insights.weekBars.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                    insights.weekBars.forEachIndexed { idx, stat ->
                        val heightFrac = (stat.minutes.toFloat() / maxBar).coerceAtLeast(0.06f)
                        val barH = heightFrac * (size.height - 6.dp.toPx())
                        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val y = size.height - barH
                        drawRoundRect(
                            color = if (stat.isToday) primaryColor else mutedColor,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    insights.weekBars.forEach { stat ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = stat.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (stat.isToday) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (stat.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InsightMiniMetric("Streak", "${insights.streakDays} days", Modifier.weight(1f))
                InsightMiniMetric("Sessions", "${insights.totalSessions}", Modifier.weight(1f))
                InsightMiniMetric("Guards", "${insights.blockedToday}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InsightMiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun BlockerRuleCard(
    rule: BlockerRuleEntity,
    onToggle: () -> Unit,
    onCheckGuard: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (rule.enabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = if (rule.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(rule.appName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = rule.targetFeed,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (rule.dailyLimitMinutes == 0) "Blocked in focus" else "${rule.dailyLimitMinutes}m cap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "• ${rule.blockedCountToday} guarded",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("blocker_switch_${rule.id}"),
                )
                if (rule.enabled) {
                    Text(
                        text = "Log urge",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCheckGuard() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var targetPomos by remember { mutableIntStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Study Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task goal") },
                    placeholder = { Text("Read chapter 5 & write summary") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("Biology") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    Text("Estimated Pomodoros: $targetPomos", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = targetPomos.toFloat(),
                        onValueChange = { targetPomos = it.toInt() },
                        valueRange = 1f..6f,
                        steps = 4,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, subject, targetPomos) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_task_button"),
            ) {
                Text("Add Task")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
