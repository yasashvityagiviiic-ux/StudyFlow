package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.StudyFlowAuthScreen
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.CommunityScreen
import com.example.ui.FocusScreen
import com.example.ui.NotebooksScreen
import com.example.ui.RoomsScreen
import com.example.ui.StudyFlowViewModel
import com.example.ui.components.AvatarInitial
import com.example.ui.components.ProfileGoalsSheet
import com.example.ui.components.StreakBadge
import com.example.ui.theme.StudyFlowTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    FOCUS(R.string.nav_focus, Icons.Rounded.Timer, Icons.Outlined.Timer),
    NOTEBOOKS(R.string.nav_notebooks, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    ROOMS(R.string.nav_rooms, Icons.Rounded.Groups, Icons.Outlined.Groups),
    COMMUNITY(R.string.nav_community, Icons.Rounded.Forum, Icons.Outlined.Forum),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // REQUIRED: Configure App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val signedInUser = currentUser
            if (signedInUser == null) {
                StudyFlowTheme {
                    StudyFlowAuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            } else {
                val uid = signedInUser.uid
                key(uid) {
                    val viewModel: StudyFlowViewModel = viewModel(key = uid)
                    val settings by viewModel.settings.collectAsStateWithLifecycle()
                    val darkTheme = settings.darkModeOverride ?: isSystemInDarkTheme()
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val credentialManager = remember(context) { CredentialManager.create(context) }

                    StudyFlowTheme(darkTheme = darkTheme) {
                        StudyFlowApp(
                            viewModel = viewModel,
                            onSignOut = {
                                signOutUser(credentialManager, scope) {
                                    currentUser = null
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyFlowApp(
    viewModel: StudyFlowViewModel,
    onSignOut: () -> Unit,
) {
    var currentDest by rememberSaveable { mutableStateOf(AppDestination.FOCUS) }
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val selectedNotebookId by viewModel.selectedNotebookId.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()

    val showMainTopBar = !(currentDest == AppDestination.NOTEBOOKS && selectedNotebookId != null) &&
        !(currentDest == AppDestination.ROOMS && activeRoomId != null)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (showMainTopBar) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                        title = {
                            Column {
                                Text(
                                    text = "StudyFlow",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = when (currentDest) {
                                        AppDestination.FOCUS -> "Deep focus & distraction shield"
                                        AppDestination.NOTEBOOKS -> "Live Gemini AI notebooks"
                                        AppDestination.ROOMS -> "Synced peer study halls"
                                        AppDestination.COMMUNITY -> "Student accountability feed"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                StreakBadge(streakDays = insights.streakDays.coerceAtLeast(1))
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable { showProfileSheet = true }
                                        .padding(4.dp)
                                        .testTag("profile_avatar_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AvatarInitial(
                                        name = settings.displayName,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        },
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                    when (currentDest) {
                        AppDestination.FOCUS -> FocusScreen(viewModel = viewModel, modifier = contentModifier)
                        AppDestination.NOTEBOOKS -> NotebooksScreen(viewModel = viewModel, modifier = contentModifier)
                        AppDestination.ROOMS -> RoomsScreen(viewModel = viewModel, modifier = contentModifier)
                        AppDestination.COMMUNITY -> CommunityScreen(viewModel = viewModel, modifier = contentModifier)
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileGoalsSheet(
            settings = settings,
            onDismiss = { showProfileSheet = false },
            onSave = { updated -> viewModel.updateSettings { updated } },
            onSignOut = onSignOut,
        )
    }
}
