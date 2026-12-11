package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.JarvisAiEngine
import com.example.ai.configureAppCheck
import com.example.data.CreatorRepository
import com.example.data.InstagramGraphClient
import com.example.data.JarvisPreferencesRepository
import com.example.ui.CreatorViewModel
import com.example.ui.JarvisViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.InstagramTokenConnectDialog
import com.example.ui.screens.CreateFormat
import com.example.ui.screens.CreateStudioScreen
import com.example.ui.screens.DmInboxScreen
import com.example.ui.screens.HudHomeScreen
import com.example.ui.screens.InstagramFeedScreen
import com.example.ui.screens.ProfileAnalyticsScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.InstaMagenta
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.ObsidianBg
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    FEED("feed", R.string.nav_feed, Icons.Rounded.Home, Icons.Outlined.Home),
    REELS("reels", R.string.nav_reels, Icons.Rounded.SmartDisplay, Icons.Outlined.SmartDisplay),
    CREATE("create", R.string.nav_create, Icons.Rounded.AddBox, Icons.Outlined.AddBox),
    DM("dm", R.string.nav_dm, Icons.AutoMirrored.Rounded.Chat, Icons.AutoMirrored.Outlined.Chat),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

private fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    trySend(auth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            JarvisTheme {
                val currentUser by remember { authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(user.uid) {
                        AuthenticatedJarvisgramApp(
                            userId = user.uid,
                            displayName = user.displayName.orEmpty().ifBlank { "Jarvis Creator" },
                            username = user.email?.substringBefore("@").orEmpty().ifBlank { "jarvis_creator" }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedJarvisgramApp(
    userId: String,
    displayName: String,
    username: String,
    jarvisViewModel: JarvisViewModel = viewModel()
) {
    val context = LocalContext.current
    val databaseId = stringResource(R.string.firestore_database_id)
    val firestore = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val creatorViewModel: CreatorViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                CreatorViewModel(
                    repository = CreatorRepository(firestore),
                    aiEngine = JarvisAiEngine(),
                    preferencesRepository = JarvisPreferencesRepository(context.applicationContext),
                    instagramClient = InstagramGraphClient(),
                    currentUserId = userId,
                    initialDisplayName = displayName,
                    initialUsername = username
                )
            }
        }
    )

    val jarvisState by jarvisViewModel.uiState.collectAsStateWithLifecycle()
    val creatorState by creatorViewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.FEED) }
    var requestedCreateFormat by rememberSaveable { mutableStateOf(CreateFormat.POST) }
    var showJarvisHudSheet by rememberSaveable { mutableStateOf(false) }
    var showInstagramTokenDialog by rememberSaveable { mutableStateOf(false) }
    var promptedMicOnce by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        jarvisViewModel.refreshPermissions()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        jarvisViewModel.refreshPermissions()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                jarvisViewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!promptedMicOnce && !jarvisState.hasMicPermission) {
            promptedMicOnce = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(creatorState.statusBanner) {
        val msg = creatorState.statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            creatorViewModel.dismissBanner()
        }
    }

    if (currentTab != MainTab.FEED) {
        BackHandler {
            currentTab = MainTab.FEED
        }
    }

    val unreadDmCount = creatorState.dmThreads.sumOf { it.unreadCount }.toInt()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, MidnightSurface.copy(alpha = 0.7f), ObsidianBg)
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MidnightSurface,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.CREATE) {
                                        requestedCreateFormat = CreateFormat.POST
                                    }
                                    currentTab = tab
                                },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        label = label,
                                        unreadDmCount = unreadDmCount
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (tab == MainTab.FEED || tab == MainTab.REELS || tab == MainTab.CREATE) InstaMagenta else ArcCyan,
                                    selectedTextColor = if (tab == MainTab.FEED || tab == MainTab.REELS || tab == MainTab.CREATE) InstaMagenta else ArcCyan,
                                    indicatorColor = ElevatedSlate,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MidnightSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.CREATE) {
                                        requestedCreateFormat = CreateFormat.POST
                                    }
                                    currentTab = tab
                                },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        label = label,
                                        unreadDmCount = unreadDmCount
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = InstaMagenta,
                                    selectedTextColor = InstaMagenta,
                                    indicatorColor = ElevatedSlate,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    when (currentTab) {
                        MainTab.FEED -> InstagramFeedScreen(
                            creatorState = creatorState,
                            jarvisState = jarvisState,
                            onOpenCreateStory = {
                                requestedCreateFormat = CreateFormat.STORY
                                currentTab = MainTab.CREATE
                            },
                            onOpenDmTab = { currentTab = MainTab.DM },
                            onOpenReelsTab = { currentTab = MainTab.REELS },
                            onOpenJarvisAssistantSheet = { showJarvisHudSheet = true },
                            onOpenInstagramToken = { showInstagramTokenDialog = true },
                            onStoryViewed = creatorViewModel::onStoryViewed,
                            onToggleLike = creatorViewModel::toggleLike,
                            onToggleSave = creatorViewModel::toggleSave,
                            onOpenComments = creatorViewModel::openComments,
                            onSendJarvisCommand = { prompt ->
                                jarvisViewModel.submitTextCommand(prompt)
                            }
                        )

                        MainTab.REELS -> ReelsScreen(
                            posts = creatorState.posts,
                            onToggleLike = creatorViewModel::toggleLike,
                            onToggleSave = creatorViewModel::toggleSave,
                            onOpenComments = creatorViewModel::openComments,
                            onOpenDm = { currentTab = MainTab.DM },
                            onOpenCreateReel = {
                                requestedCreateFormat = CreateFormat.REEL
                                currentTab = MainTab.CREATE
                            }
                        )

                        MainTab.CREATE -> CreateStudioScreen(
                            creatorState = creatorState,
                            preferredLanguage = jarvisState.preferences.speechLanguage,
                            initialFormat = requestedCreateFormat,
                            onGenerateHooks = creatorViewModel::generateViralHooks,
                            onPublishStory = { hook, mediaUri, style ->
                                creatorViewModel.publishStory(hook, mediaUri, style) {
                                    currentTab = MainTab.FEED
                                }
                            },
                            onPublishPostOrReel = { kind, caption, hook, audio, mediaUri, style ->
                                creatorViewModel.publishPostOrReel(
                                    kind = kind,
                                    caption = caption,
                                    hookText = hook,
                                    audioLabel = audio,
                                    mediaUri = mediaUri,
                                    accentStyle = style
                                ) {
                                    currentTab = if (kind == com.example.model.PostKind.REEL) MainTab.REELS else MainTab.FEED
                                }
                            }
                        )

                        MainTab.DM -> DmInboxScreen(
                            creatorState = creatorState,
                            jarvisState = jarvisState,
                            onOpenThread = creatorViewModel::openDmThread,
                            onCloseThread = creatorViewModel::closeDmThread,
                            onCreateThread = creatorViewModel::createDmThread,
                            onDraftChange = creatorViewModel::updateDmDraft,
                            onSendMessage = creatorViewModel::sendDmMessage,
                            onGenerateAiDraft = creatorViewModel::generateAiDmDraft,
                            onSendJarvisCommand = { cmd -> jarvisViewModel.submitTextCommand(cmd) },
                            onTriggerJarvisVoice = {
                                if (!jarvisState.hasMicPermission) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    jarvisViewModel.triggerVoiceCaptureFromHud()
                                }
                            }
                        )

                        MainTab.PROFILE -> ProfileAnalyticsScreen(
                            creatorState = creatorState,
                            jarvisState = jarvisState,
                            onUpdateProfile = creatorViewModel::updateProfile,
                            onOpenInstagramTokenDialog = { showInstagramTokenDialog = true },
                            onRefreshInstagram = creatorViewModel::refreshInstagramData,
                            onToggleLiveInstagram = creatorViewModel::toggleLiveInstagramMode,
                            onDisconnectInstagram = creatorViewModel::disconnectInstagram,
                            onToggleBackgroundWake = { enabled ->
                                if (enabled && !jarvisState.hasMicPermission) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                                jarvisViewModel.toggleBackgroundWake(enabled)
                            },
                            onToggleVoiceReply = jarvisViewModel::toggleVoiceReply,
                            onSelectLanguage = jarvisViewModel::setSpeechLanguage,
                            onOpenJarvisHud = { showJarvisHudSheet = true },
                            onTestPrivacyGuard = {
                                jarvisViewModel.runPrivacyVerificationTest()
                                showJarvisHudSheet = true
                            }
                        )
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet for Feed & Reels
    creatorState.activeCommentPostId?.let { activePostId ->
        CommentsBottomSheet(
            comments = creatorState.activeComments,
            onDismiss = creatorViewModel::closeComments,
            onAddComment = { body -> creatorViewModel.addComment(activePostId, body) }
        )
    }

    // Full Jarvis Voice Orb HUD & Phone Control Modal Sheet
    if (showJarvisHudSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showJarvisHudSheet = false },
            sheetState = sheetState,
            containerColor = ObsidianBg,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
            ) {
                HudHomeScreen(
                    uiState = jarvisState,
                    onMicOrbClick = {
                        if (!jarvisState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            jarvisViewModel.triggerVoiceCaptureFromHud()
                        }
                    },
                    onToggleBackgroundWake = { enabled ->
                        if (enabled && !jarvisState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        jarvisViewModel.toggleBackgroundWake(enabled)
                    },
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onInputDraftChange = jarvisViewModel::updateInputDraft,
                    onSubmitCommand = { jarvisViewModel.submitTextCommand() },
                    onRunPresetCommand = { prompt -> jarvisViewModel.submitTextCommand(prompt) },
                    onOpenPrivacyTab = {
                        showJarvisHudSheet = false
                        currentTab = MainTab.PROFILE
                    },
                    onDismissError = jarvisViewModel::dismissError
                )
            }
        }
    }

    if (showInstagramTokenDialog) {
        InstagramTokenConnectDialog(
            isSyncing = creatorState.instagramStatus.isSyncing,
            hasExistingToken = creatorState.instagramStatus.connected,
            maskedToken = creatorState.instagramStatus.maskedToken,
            onDismiss = { showInstagramTokenDialog = false },
            onConnect = { token ->
                creatorViewModel.connectInstagramToken(token)
                showInstagramTokenDialog = false
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: MainTab,
    selected: Boolean,
    label: String,
    unreadDmCount: Int
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == MainTab.DM && unreadDmCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = InstaMagenta) {
                    Text(unreadDmCount.toString(), color = Color.White)
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = label)
    }
}
