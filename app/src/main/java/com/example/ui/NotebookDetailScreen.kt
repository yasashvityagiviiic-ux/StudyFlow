package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.AudioLineEntity
import com.example.data.ChatMessageEntity
import com.example.data.FlashcardEntity
import com.example.data.NotebookEntity
import com.example.data.QuizQuestionEntity
import com.example.data.SourceEntity
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.notebookAccentColor

@Composable
fun NotebookDetailScreen(
    viewModel: StudyFlowViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val notebook by viewModel.selectedNotebook.collectAsStateWithLifecycle()
    val sources by viewModel.activeSources.collectAsStateWithLifecycle()
    val chat by viewModel.activeChat.collectAsStateWithLifecycle()
    val flashcards by viewModel.activeFlashcards.collectAsStateWithLifecycle()
    val quiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val audioLines by viewModel.activeAudioLines.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiStatusMessage by viewModel.aiStatusMessage.collectAsStateWithLifecycle()
    val playbackState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()

    val currentNotebook = notebook
    if (currentNotebook == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sources", "Chat", "Audio", "Study Lab")
    val accent = notebookAccentColor(currentNotebook.accentIndex)
    var showAddSourceDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?.take(4000)
                if (!text.isNullOrBlank()) {
                    val fileName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Imported File" } ?: "Imported File"
                    viewModel.addSource(currentNotebook.id, fileName, "PDF_TEXT", text)
                }
            } catch (_: Exception) {
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-screen top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("notebook_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentNotebook.subject,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Text(
                    text = currentNotebook.title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                )
            }
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
            ) {
                Text(
                    text = "${sources.count { it.selectedForChat }}/${sources.size} active",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("notebook_tab_${label.lowercase().replace(" ", "_")}"),
                )
            }
        }

        AnimatedVisibility(visible = aiStatusMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = aiStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { viewModel.clearAiStatusMessage() }) { Text("Dismiss") }
                }
            }
        }

        when (selectedTab) {
            0 -> SourcesTab(
                sources = sources,
                onToggleSelected = { viewModel.toggleSourceSelected(it) },
                onDelete = { viewModel.deleteSource(it.id) },
                onOpenAddDialog = { showAddSourceDialog = true },
                onImportTextFile = { filePicker.launch(arrayOf("text/*")) },
            )
            1 -> ChatTab(
                notebook = currentNotebook,
                chat = chat,
                activeSourceCount = sources.count { it.selectedForChat },
                isLoading = aiLoading,
                onSendQuestion = { q -> viewModel.askNotebookQuestion(currentNotebook, q) },
            )
            2 -> AudioOverviewTab(
                notebook = currentNotebook,
                lines = audioLines,
                playbackState = playbackState,
                isLoading = aiLoading,
                onPlayToggle = {
                    if (playbackState.isPlaying) {
                        viewModel.audioPlayer.pause()
                    } else {
                        val start = if (playbackState.currentLineIndex in audioLines.indices) playbackState.currentLineIndex else 0
                        viewModel.audioPlayer.playAll(audioLines, start)
                    }
                },
                onSkipToLine = { idx -> viewModel.audioPlayer.skipTo(idx, audioLines) },
                onRegenerate = { viewModel.regenerateAudioOverview(currentNotebook) },
            )
            3 -> StudyLabTab(
                notebook = currentNotebook,
                flashcards = flashcards,
                quiz = quiz,
                isLoading = aiLoading,
                onToggleMastered = { viewModel.toggleFlashcardMastered(it) },
                onRegenerateFlashcards = { viewModel.regenerateFlashcards(currentNotebook) },
                onRegenerateQuiz = { viewModel.regenerateQuiz(currentNotebook) },
                onRegenerateGuide = { viewModel.regenerateStudyGuide(currentNotebook) },
            )
        }
    }

    if (showAddSourceDialog) {
        AddSourceDialog(
            onDismiss = { showAddSourceDialog = false },
            onAdd = { title, type, content ->
                viewModel.addSource(currentNotebook.id, title, type, content)
                showAddSourceDialog = false
            },
        )
    }
}

@Composable
private fun SourcesTab(
    sources: List<SourceEntity>,
    onToggleSelected: (SourceEntity) -> Unit,
    onDelete: (SourceEntity) -> Unit,
    onOpenAddDialog: () -> Unit,
    onImportTextFile: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenAddDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_source_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Note / Link")
                }
                OutlinedButton(
                    onClick = onImportTextFile,
                    modifier = Modifier.testTag("import_file_button"),
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Text File")
                }
            }
        }

        item {
            Text(
                "Toggle checkboxes to control which sources ground Q&A, Audio Overviews, and quizzes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (sources.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "No sources yet. Paste lecture notes, a web reference, or import a .txt / .md file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(sources, key = { it.id }) { src ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (src.selectedForChat) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = src.selectedForChat,
                            onCheckedChange = { onToggleSelected(src) },
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = when (src.type) {
                                        "WEB_LINK" -> Icons.Outlined.Link
                                        "YOUTUBE" -> Icons.Outlined.PlayCircle
                                        else -> Icons.Outlined.Description
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(src.title, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = src.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                            )
                        }
                        IconButton(onClick = { onDelete(src) }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatTab(
    notebook: NotebookEntity,
    chat: List<ChatMessageEntity>,
    activeSourceCount: Int,
    isLoading: Boolean,
    onSendQuestion: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    val suggestions = listOf("Summarize key ideas", "Explain simply", "Likely exam questions")

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AiSampleNoticeBanner() }

            if (chat.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Ask anything in \"${notebook.title}\"", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Grounded in $activeSourceCount selected source(s) with inline citation badges.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(chat, key = { it.id }) { msg ->
                val citations = msg.citationTitles.split("|").filter { it.isNotBlank() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isUser) 4.dp else 18.dp,
                        ),
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(0.88f),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (citations.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(citations) { idx, title ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = "[${idx + 1}] $title",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            "Synthesizing grounded Gemini response…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions) { chip ->
                    FilterChip(
                        selected = false,
                        onClick = { onSendQuestion(chip) },
                        label = { Text(chip) },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask about your sources…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_question_input"),
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendQuestion(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("chat_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioOverviewTab(
    notebook: NotebookEntity,
    lines: List<AudioLineEntity>,
    playbackState: AudioPlaybackState,
    isLoading: Boolean,
    onPlayToggle: () -> Unit,
    onSkipToLine: (Int) -> Unit,
    onRegenerate: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val wavePulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "pulse",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { AiSampleNoticeBanner() }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Two-Host Deep Dive • Alex & Maya",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = notebook.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                    // Minimal waveform visualizer
                    Row(
                        modifier = Modifier.height(34.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val heights = listOf(0.45f, 0.9f, 0.6f, 1f, 0.55f, 0.85f, 0.4f, 0.95f, 0.65f, 0.5f, 0.8f)
                        heights.forEachIndexed { idx, base ->
                            val frac = if (playbackState.isPlaying) {
                                val phase = if (idx % 2 == 0) wavePulse else (1.35f - wavePulse)
                                (base * phase).coerceIn(0.2f, 1f)
                            } else base * 0.42f
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .height((32 * frac).dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onPlayToggle,
                            enabled = lines.isNotEmpty() && !isLoading,
                            modifier = Modifier.testTag("audio_play_button"),
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (playbackState.isPlaying) "Pause Audio" else "Play Briefing")
                        }
                        OutlinedButton(
                            onClick = onRegenerate,
                            enabled = !isLoading,
                            modifier = Modifier.testTag("audio_regenerate_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Regenerate")
                        }
                    }

                    playbackState.error?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (lines.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Tap Regenerate to create a spoken two-host summary from your active sources.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item {
                Text("Interactive Transcript (tap any line to jump)", style = MaterialTheme.typography.titleSmall)
            }
            itemsIndexed(lines, key = { _, l -> l.id }) { idx, line ->
                val isCurrent = idx == playbackState.currentLineIndex
                val isMaya = line.speaker.equals("Maya", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isCurrent) 1.5.dp else 1.dp,
                        if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSkipToLine(idx) },
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = line.speaker,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isMaya) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        )
                        Text(line.line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyLabTab(
    notebook: NotebookEntity,
    flashcards: List<FlashcardEntity>,
    quiz: List<QuizQuestionEntity>,
    isLoading: Boolean,
    onToggleMastered: (FlashcardEntity) -> Unit,
    onRegenerateFlashcards: () -> Unit,
    onRegenerateQuiz: () -> Unit,
    onRegenerateGuide: () -> Unit,
) {
    var toolIndex by remember { mutableIntStateOf(0) }
    val tools = listOf("Flashcards", "Quiz", "Study Guide")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { AiSampleNoticeBanner() }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tools.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = toolIndex == idx,
                        onClick = { toolIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tools.size),
                        modifier = Modifier.testTag("studylab_mode_${label.lowercase().replace(" ", "_")}"),
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        when (toolIndex) {
            0 -> {
                item {
                    val mastered = flashcards.count { it.mastered }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (flashcards.isEmpty()) "No flashcards yet" else "Mastered $mastered / ${flashcards.size}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedButton(onClick = onRegenerateFlashcards, enabled = !isLoading) {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate")
                        }
                    }
                }
                items(flashcards, key = { it.id }) { card ->
                    FlippableFlashcard(
                        card = card,
                        onToggleMastered = { onToggleMastered(card) },
                    )
                }
            }
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Practice Quiz (${quiz.size} Qs)", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onRegenerateQuiz, enabled = !isLoading) {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate")
                        }
                    }
                }
                if (quiz.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Tap Generate to build multiple-choice questions from your sources.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(quiz, key = { _, q -> q.id }) { idx, q ->
                        QuizQuestionCard(index = idx + 1, question = q)
                    }
                }
            }
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.School, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Briefing Sheet", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(onClick = onRegenerateGuide, enabled = !isLoading) {
                            Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rebuild")
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = notebook.studyGuide.ifBlank { "Tap Rebuild to generate a structured study guide outline from your active sources." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlippableFlashcard(
    card: FlashcardEntity,
    onToggleMastered: () -> Unit,
) {
    var showAnswer by remember { mutableStateOf(false) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (showAnswer) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            1.dp,
            if (card.mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { showAnswer = !showAnswer }
            .testTag("flashcard_${card.id}"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (showAnswer) "ANSWER" else "QUESTION • TAP TO FLIP",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (showAnswer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onToggleMastered) {
                    Icon(
                        imageVector = if (card.mastered) Icons.Outlined.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (card.mastered) "Mastered" else "Mark mastered",
                        tint = if (card.mastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = if (showAnswer) card.back else card.front,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun QuizQuestionCard(index: Int, question: QuizQuestionEntity) {
    val options = remember(question.optionsJson) { question.optionsJson.split("|") }
    var selectedOption by remember { mutableStateOf<Int?>(null) }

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
            Text(
                text = "Q$index. ${question.question}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            options.forEachIndexed { idx, opt ->
                val isPicked = selectedOption == idx
                val isCorrect = idx == question.correctIndex
                val bg = when {
                    selectedOption == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    isCorrect -> MaterialTheme.colorScheme.primaryContainer
                    isPicked -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
                val txtColor = when {
                    selectedOption != null && isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
                    selectedOption != null && isPicked -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { if (selectedOption == null) selectedOption = idx },
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = txtColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
            AnimatedVisibility(visible = selectedOption != null) {
                Text(
                    text = if (selectedOption == question.correctIndex) "Correct! ${question.explanation}" else "Not quite — ${question.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun AddSourceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("NOTE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Notebook Source") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val types = listOf("NOTE" to "Note", "WEB_LINK" to "Web Link", "YOUTUBE" to "YouTube")
                    items(types) { (key, label) ->
                        FilterChip(
                            selected = type == key,
                            onClick = { type = key },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Source Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("source_title_input"),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = {
                        Text(if (type == "NOTE") "Notes / Excerpt" else "URL + Short Summary")
                    },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("source_content_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, type, content) },
                enabled = title.isNotBlank() && content.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_source_button"),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
