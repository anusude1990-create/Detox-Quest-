package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.DetoxRepository
import com.example.system.NotificationHelper
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PreviewDetoxApp
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SquadHubScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.DetoxQuestTheme
import com.example.ui.viewmodel.DetoxViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SQUAD = "squad"
const val ROUTE_FOCUS = "focus"
const val ROUTE_RANKS = "ranks"
const val ROUTE_PROFILE = "profile"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestinationItem(ROUTE_SQUAD, R.string.nav_squad, Icons.Filled.Groups, Icons.Outlined.Groups),
    NavDestinationItem(ROUTE_FOCUS, R.string.nav_focus, Icons.Filled.Timer, Icons.Outlined.Timer),
    NavDestinationItem(ROUTE_RANKS, R.string.nav_ranks, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavDestinationItem(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())

            DetoxQuestTheme(themeMode = prefs.themeMode) {
                DetoxAppRoot(prefs = prefs, prefsRepo = prefsRepo)
            }
        }
    }
}

@Composable
private fun DetoxAppRoot(
    prefs: UserPreferences,
    prefsRepo: UserPreferencesRepository
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var previewMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                previewMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                AuthenticatedDetoxApp(
                    currentUserId = uid,
                    defaultDisplayName = user.displayName ?: "DetoxHero",
                    preferences = prefs
                )
            }
        }
        previewMode -> {
            PreviewDetoxApp(
                preferences = prefs,
                prefsRepository = prefsRepo,
                onExitPreview = { previewMode = false }
            )
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    previewMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onEnterPreviewMode = { previewMode = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedDetoxApp(
    currentUserId: String,
    defaultDisplayName: String,
    preferences: UserPreferences
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: DetoxViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DetoxViewModel(
                    repository = DetoxRepository(db),
                    prefsRepository = UserPreferencesRepository(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    var biometricUnlocked by rememberSaveable(currentUserId) {
        mutableStateOf(!preferences.biometricEnabled)
    }
    LaunchedEffect(preferences.biometricEnabled) {
        if (!preferences.biometricEnabled) {
            biometricUnlocked = true
        }
    }

    if (preferences.biometricEnabled && !biometricUnlocked) {
        BiometricLockScreen(onUnlocked = { biometricUnlocked = true })
        return
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val squad by viewModel.squadState.collectAsStateWithLifecycle()
    val members by viewModel.membersState.collectAsStateWithLifecycle()
    val quests by viewModel.questsState.collectAsStateWithLifecycle()
    val proposals by viewModel.proposalsState.collectAsStateWithLifecycle()
    val messages by viewModel.messagesState.collectAsStateWithLifecycle()
    val globalSquads by viewModel.globalLeaderboardState.collectAsStateWithLifecycle()
    val dailyLogs by viewModel.dailyLogs.collectAsStateWithLifecycle()
    val todayStats by viewModel.todayStats.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val isBusy by viewModel.actionBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.monitorNotifications(context)
        NotificationHelper.scheduleDailyReminder(
            context = context,
            enabled = preferences.dailyReminderEnabled,
            hour = preferences.dailyReminderHour,
            minute = preferences.dailyReminderMinute
        )
        viewModel.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsageStats(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(
                        onClick = { signOutUser(credentialManager, scope) }
                    ) {
                        Text(stringResource(R.string.settings_sign_out))
                    }
                }
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    initialUsername = profile?.username ?: defaultDisplayName,
                    isBusy = isBusy,
                    onComplete = { username, avatarId, baselineMins, focusMins, goal ->
                        viewModel.saveOnboarding(username, avatarId, baselineMins, focusMins, goal)
                    }
                )
            } else {
                LaunchedEffect(profile.userId, profile.squadId) {
                    viewModel.refreshUsageStats(context)
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME

                fun navigateToTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    NAV_ITEMS.forEach { item ->
                                        val selected = currentRoute == item.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(item.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(item.labelRes)) },
                                            modifier = Modifier.testTag("nav_${item.route}")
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
                                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                    NAV_ITEMS.forEach { item ->
                                        val selected = currentRoute == item.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(item.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = stringResource(item.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(item.labelRes)) },
                                            modifier = Modifier.testTag("rail_${item.route}")
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_HOME,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(ROUTE_HOME) {
                                    HomeDashboardScreen(
                                        profile = profile,
                                        squad = squad,
                                        quests = quests,
                                        todayStats = todayStats,
                                        todayDateKey = remember {
                                            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                                                .format(java.util.Date())
                                        },
                                        isBusy = isBusy,
                                        onRefreshStats = { viewModel.refreshUsageStats(context) },
                                        onCompleteQuest = { quest, uri -> viewModel.completeQuest(quest, uri) },
                                        onOpenFocusTimer = { mins ->
                                            viewModel.selectFocusDuration(mins)
                                            navigateToTab(ROUTE_FOCUS)
                                        },
                                        onSubmitAppeal = { stmt -> viewModel.submitEducationalAppeal(stmt) },
                                        onGoToSquad = { navigateToTab(ROUTE_SQUAD) }
                                    )
                                }

                                composable(ROUTE_SQUAD) {
                                    SquadHubScreen(
                                        profile = profile,
                                        squad = squad,
                                        members = members,
                                        proposals = proposals,
                                        messages = messages,
                                        isBusy = isBusy,
                                        onCreateSquad = { name -> viewModel.createSquad(name) },
                                        onJoinSquad = { code -> viewModel.joinSquad(code) },
                                        onProposeQuest = { title, stmt, cat, scopeVal, tUid, tName, pts, dur ->
                                            viewModel.submitProposal(
                                                type = com.example.data.model.ProposalType.ADD_QUEST,
                                                title = title,
                                                statement = stmt,
                                                targetUid = tUid,
                                                targetName = tName,
                                                pointsDelta = pts,
                                                questCategory = cat,
                                                questScope = scopeVal,
                                                questDurationMinutes = dur
                                            )
                                        },
                                        onCreateAppealVote = { type, title, stmt, tUid, tName, delta ->
                                            viewModel.submitProposal(
                                                type = type,
                                                title = title,
                                                statement = stmt,
                                                targetUid = tUid,
                                                targetName = tName,
                                                pointsDelta = delta
                                            )
                                        },
                                        onVote = { prop, approve -> viewModel.voteOnProposal(prop, approve) },
                                        onAddStatement = { prop, stmt -> viewModel.addStatement(prop, stmt) },
                                        onSendChat = { msg -> viewModel.sendChat(msg) },
                                        onAdvanceCycle = { viewModel.advanceWeeklyCycle() }
                                    )
                                }

                                composable(ROUTE_FOCUS) {
                                    FocusTimerScreen(
                                        timerState = focusTimer,
                                        dailyFocusGoalMinutes = profile.dailyFocusGoalMinutes,
                                        onSelectMinutes = { viewModel.selectFocusDuration(it) },
                                        onToggleTimer = { viewModel.toggleFocusTimer() },
                                        onCompleteNow = { viewModel.completeFocusNow() },
                                        onReset = { viewModel.resetFocusTimer() }
                                    )
                                }

                                composable(ROUTE_RANKS) {
                                    LeaderboardsScreen(
                                        profile = profile,
                                        squad = squad,
                                        members = members,
                                        globalSquads = globalSquads,
                                        proposals = proposals,
                                        dailyLogs = dailyLogs,
                                        onNotifyUser = { msg ->
                                            // Feedback via snackbar
                                        }
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    ProfileSettingsScreen(
                                        profile = profile,
                                        preferences = preferences,
                                        onUpdateIdentity = { name, av -> viewModel.updateIdentity(name, av) },
                                        onSetThemeMode = { viewModel.setThemeMode(it) },
                                        onSetBiometricEnabled = { viewModel.setBiometricEnabled(it) },
                                        onSetDailyReminder = { enabled, hr, min ->
                                            viewModel.setDailyReminder(context, enabled, hr, min)
                                        },
                                        onSetVoteAlerts = { viewModel.setVoteAlertsEnabled(it) },
                                        onSetDoomscrollAlerts = { viewModel.setDoomscrollAlertsEnabled(it) },
                                        onSetLanguage = { viewModel.setLanguageTag(it) },
                                        onSignOut = { signOutUser(credentialManager, scope) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
