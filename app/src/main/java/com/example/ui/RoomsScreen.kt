package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RoomPeerEntity
import com.example.data.StudyRoomEntity
import com.example.ui.components.AvatarInitial
import com.example.ui.components.RoomsPreviewBanner
import com.example.ui.components.StreakBadge
import com.example.ui.components.StudyArtwork
import com.example.ui.components.notebookAccentColor
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RoomsScreen(
    viewModel: StudyFlowViewModel,
    modifier: Modifier = Modifier,
) {
    val rooms by viewModel.rooms.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()

    val activeRoom = rooms.firstOrNull { it.id == activeRoomId }
    if (activeRoom != null) {
        ActiveStudyRoomView(
            room = activeRoom,
            viewModel = viewModel,
            onLeave = { viewModel.joinRoom(null) },
            modifier = modifier,
        )
        return
    }

    var sectionIdx by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Silent Hall", "Exam Prep", "STEM")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { RoomsPreviewBanner() }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Focus Rooms", "Leaderboard").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = sectionIdx == idx,
                        onClick = { sectionIdx = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        modifier = Modifier.testTag("rooms_section_${idx}"),
                    ) {
                        Text(label)
                    }
                }
            }
        }

        if (sectionIdx == 0) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }
            val filtered = if (selectedCategory == "All") rooms else rooms.filter { it.category == selectedCategory }
            items(filtered, key = { it.id }) { room ->
                StudyRoomCard(
                    room = room,
                    onJoin = { viewModel.joinRoom(room.id) },
                )
            }
        } else {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text("Weekly Focus Rankings", style = MaterialTheme.typography.headlineMedium)
                }
            }
            itemsIndexed(leaderboard) { idx, entry ->
                LeaderboardRow(rank = idx + 1, entry = entry)
            }
        }
    }
}

@Composable
private fun roomImageRes(imageKey: String): Int = when (imageKey) {
    "library" -> R.drawable.img_room_library
    "lofi" -> R.drawable.img_room_lofi
    else -> R.drawable.img_focus_desk
}

@Composable
private fun StudyRoomCard(
    room: StudyRoomEntity,
    onJoin: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onJoin() }
            .testTag("study_room_card_${room.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                StudyArtwork(
                    resId = roomImageRes(room.imageKey),
                    contentDescription = room.name,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.1f),
                                    Color.Black.copy(alpha = 0.68f),
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        Text(
                            text = room.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(shape = CircleShape, color = Color(0xFFD96B27)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.Group, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${room.memberCount} studying",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = room.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Host: ${room.hostName} • ${room.pomodoroMinutes}m cycle • ${room.ambience}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = room.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onJoin) {
                    Text("Join")
                }
            }
        }
    }
}

@Composable
private fun ActiveStudyRoomView(
    room: StudyRoomEntity,
    viewModel: StudyFlowViewModel,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onLeave)

    val peers by viewModel.activeRoomPeers.collectAsStateWithLifecycle()
    val timer by viewModel.timer.collectAsStateWithLifecycle()
    var statusDraft by remember(room.id) { mutableStateOf(room.myStatusNote) }
    val displaySec = if (timer.mode == TimerMode.STOPWATCH) timer.elapsedStopwatchSeconds else timer.remainingSeconds

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(onClick = onLeave, modifier = Modifier.testTag("leave_room_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${room.memberCount} peers • ${room.ambience} ambience",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onLeave) { Text("Leave") }
            }
        }

        // Room ambience + live synced timer pill
        item {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(156.dp)) {
                    StudyArtwork(
                        resId = roomImageRes(room.imageKey),
                        contentDescription = room.name,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.50f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.Timer, null, tint = Color(0xFFFDE3CC), modifier = Modifier.size(18.dp))
                            Text("Session Timer", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFDE3CC))
                        }
                        Text(
                            text = "%02d:%02d".format(displaySec / 60, displaySec % 60),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(onClick = { viewModel.toggleTimer() }) {
                            Text(if (timer.isRunning) "Pause My Clock" else "Start With Room")
                        }
                    }
                }
            }
        }

        // Silent Check-in Goal
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = statusDraft,
                    onValueChange = { statusDraft = it },
                    label = { Text("My silent check-in goal") },
                    placeholder = { Text("Working on Ch. 4 problem set") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_status_input"),
                )
                IconButton(
                    onClick = { viewModel.updateMyRoomStatus(room.id, statusDraft) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Post goal", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        item { RoomsPreviewBanner() }

        item {
            Text("In the room (${peers.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(peers, key = { it.id }) { peer ->
            RoomPeerCard(
                peer = peer,
                onTogglePin = { viewModel.togglePinPeer(peer) },
                onWave = { viewModel.waveAtPeer(peer) },
            )
        }
    }
}

@Composable
private fun RoomPeerCard(
    peer: RoomPeerEntity,
    onTogglePin: () -> Unit,
    onWave: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (peer.pinned) 1.5.dp else 1.dp,
            if (peer.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AvatarInitial(
                name = peer.name,
                color = notebookAccentColor((peer.id % 5).toInt()),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(peer.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "• ${peer.focusMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = peer.statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onWave) {
                Icon(
                    imageVector = Icons.Outlined.WavingHand,
                    contentDescription = "Send wave",
                    tint = if (peer.waved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (peer.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                    contentDescription = if (peer.pinned) "Unpin buddy" else "Pin buddy",
                    tint = if (peer.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LeaderboardRow(rank: Int, entry: LeaderboardEntry) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (entry.isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (entry.isMe) 1.5.dp else 1.dp,
            if (entry.isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "#$rank",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (rank <= 3) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(34.dp),
            )
            AvatarInitial(
                name = entry.name,
                color = notebookAccentColor(rank),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (entry.isMe) "${entry.name} (You)" else entry.name,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = entry.major,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${entry.weeklyMinutes / 60}h ${entry.weeklyMinutes % 60}m",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                StreakBadge(streakDays = entry.streakDays)
            }
        }
    }
}
