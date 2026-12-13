package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ROUTE_FOCUS
import com.example.ROUTE_HOME
import com.example.ROUTE_PROFILE
import com.example.ROUTE_RANKS
import com.example.ROUTE_SQUAD
import com.example.data.model.DailyScreenLog
import com.example.data.model.LeaderboardSquad
import com.example.data.model.MessageType
import com.example.data.model.PrimaryGoal
import com.example.data.model.ProposalStatus
import com.example.data.model.ProposalType
import com.example.data.model.QuestCategory
import com.example.data.model.QuestScope
import com.example.data.model.Squad
import com.example.data.model.SquadMember
import com.example.data.model.SquadMessage
import com.example.data.model.SquadProposal
import com.example.data.model.SquadQuest
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.system.NotificationHelper
import com.example.system.TodayScreenStats
import com.example.system.UsageStatsHelper
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricPurple
import com.example.ui.viewmodel.FocusTimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PreviewNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PREVIEW_NAV_ITEMS = listOf(
    PreviewNavItem(ROUTE_HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    PreviewNavItem(ROUTE_SQUAD, R.string.nav_squad, Icons.Filled.Groups, Icons.Outlined.Groups),
    PreviewNavItem(ROUTE_FOCUS, R.string.nav_focus, Icons.Filled.Timer, Icons.Outlined.Timer),
    PreviewNavItem(ROUTE_RANKS, R.string.nav_ranks, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    PreviewNavItem(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun PreviewDetoxApp(
    preferences: UserPreferences,
    prefsRepository: UserPreferencesRepository,
    onExitPreview: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val previewUid = "preview_user"
    val todayDateKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    var showOnboardingPreview by rememberSaveable { mutableStateOf(false) }

    var profile by remember {
        mutableStateOf(
            UserProfile(
                id = previewUid,
                userId = previewUid,
                username = "Alex Mercer",
                avatarId = "emerald_fox",
                squadId = "preview_squad",
                points = 340L,
                weeklyPoints = 340L,
                streakDays = 6L,
                baselineScreenMinutes = 240L,
                dailyFocusGoalMinutes = 60L,
                primaryGoal = PrimaryGoal.STUDY.name,
                todayScreenMinutes = 135L,
                todayDoomscrollMinutes = 42L,
                lastPenaltyDate = todayDateKey,
                weeklyScreenMinutes = listOf(210L, 185L, 160L, 145L, 118L, 105L, 135L),
                badges = listOf("detox_initiate", "emerald_guardian", "streak_master"),
                onboardingCompleted = true
            )
        )
    }

    var members by remember {
        mutableStateOf(
            listOf(
                SquadMember(
                    id = previewUid,
                    userId = previewUid,
                    squadId = "preview_squad",
                    username = "Alex Mercer",
                    avatarId = "emerald_fox",
                    role = "leader",
                    points = 340L,
                    weeklyPoints = 340L,
                    streakDays = 6L,
                    todayScreenMinutes = 135L,
                    memberUids = listOf(previewUid, "m_maya", "m_jordan", "m_sora")
                ),
                SquadMember(
                    id = "m_maya",
                    userId = "m_maya",
                    squadId = "preview_squad",
                    username = "Maya Lin",
                    avatarId = "purple_owl",
                    role = "member",
                    points = 315L,
                    weeklyPoints = 315L,
                    streakDays = 8L,
                    todayScreenMinutes = 88L,
                    memberUids = listOf(previewUid, "m_maya", "m_jordan", "m_sora")
                ),
                SquadMember(
                    id = "m_jordan",
                    userId = "m_jordan",
                    squadId = "preview_squad",
                    username = "Jordan Reed",
                    avatarId = "cyber_monk",
                    role = "member",
                    points = 280L,
                    weeklyPoints = 280L,
                    streakDays = 4L,
                    todayScreenMinutes = 112L,
                    memberUids = listOf(previewUid, "m_maya", "m_jordan", "m_sora")
                ),
                SquadMember(
                    id = "m_sora",
                    userId = "m_sora",
                    squadId = "preview_squad",
                    username = "Sora Patel",
                    avatarId = "zen_wolf",
                    role = "member",
                    points = 245L,
                    weeklyPoints = 245L,
                    streakDays = 5L,
                    todayScreenMinutes = 94L,
                    memberUids = listOf(previewUid, "m_maya", "m_jordan", "m_sora")
                )
            )
        )
    }

    var squad by remember {
        mutableStateOf<Squad?>(
            Squad(
                id = "preview_squad",
                name = "Emerald Guardians",
                inviteCode = "DETOX9",
                leaderUid = previewUid,
                memberUids = listOf(previewUid, "m_maya", "m_jordan", "m_sora"),
                memberCount = 4L,
                totalPoints = 1180L,
                weeklyPoints = 1180L,
                cycleNumber = 2L
            )
        )
    }

    var quests by remember {
        mutableStateOf(
            listOf(
                SquadQuest(
                    id = "q_study",
                    squadId = "preview_squad",
                    title = "Deep Study Sprint",
                    description = "Complete 45 minutes of distraction-free study or coding.",
                    category = QuestCategory.STUDY.name,
                    scope = QuestScope.COMMON.name,
                    pointValue = 30L,
                    durationMinutes = 45L,
                    createdByUid = previewUid,
                    completedByUids = listOf("m_maya")
                ),
                SquadQuest(
                    id = "q_exercise",
                    squadId = "preview_squad",
                    title = "30m Workout & Photo Proof",
                    description = "Hit a run, gym set, or bodyweight circuit and attach proof.",
                    category = QuestCategory.EXERCISE.name,
                    scope = QuestScope.COMMON.name,
                    pointValue = 35L,
                    durationMinutes = 30L,
                    createdByUid = previewUid,
                    completedByUids = listOf("m_jordan")
                ),
                SquadQuest(
                    id = "q_meditation",
                    squadId = "preview_squad",
                    title = "Mindful Breath Reset",
                    description = "15 minutes of silent breathwork away from feeds.",
                    category = QuestCategory.MEDITATION.name,
                    scope = QuestScope.COMMON.name,
                    pointValue = 20L,
                    durationMinutes = 15L,
                    createdByUid = previewUid
                ),
                SquadQuest(
                    id = "q_sleep",
                    squadId = "preview_squad",
                    title = "Screen-Free Wind Down",
                    description = "Put phone outside arm's reach 45 mins before sleep.",
                    category = QuestCategory.SCREEN_FREE_SLEEP.name,
                    scope = QuestScope.INDIVIDUAL.name,
                    assignedUid = previewUid,
                    assignedName = "Alex Mercer",
                    pointValue = 40L,
                    durationMinutes = 0L,
                    createdByUid = previewUid
                )
            )
        )
    }

    var proposals by remember {
        mutableStateOf(
            listOf(
                SquadProposal(
                    id = "prop_appeal_1",
                    squadId = "preview_squad",
                    type = ProposalType.APPEAL_PENALTY.name,
                    title = "Educational Use Appeal (+20 pts)",
                    statement = "Used YouTube lectures & Android docs for exam prep.",
                    proposerUid = previewUid,
                    proposerName = "Alex Mercer",
                    targetUid = previewUid,
                    targetName = "Alex Mercer",
                    pointsDelta = 20L,
                    approveUids = listOf("m_maya", "m_jordan"),
                    rejectUids = emptyList(),
                    requiredMajority = 3L,
                    statements = listOf(
                        "Alex Mercer: Used 45 mins strictly for CS lecture review.",
                        "Maya Lin: Confirmed — saw your shared study notes in chat!"
                    ),
                    status = ProposalStatus.OPEN.name,
                    executed = false
                ),
                SquadProposal(
                    id = "prop_quest_2",
                    squadId = "preview_squad",
                    type = ProposalType.ADD_QUEST.name,
                    title = "Evening Book Chapter",
                    statement = "Read 20 pages of non-fiction before 9 PM.",
                    proposerUid = previewUid,
                    proposerName = "Alex Mercer",
                    pointsDelta = 25L,
                    questCategory = QuestCategory.READING.name,
                    questScope = QuestScope.COMMON.name,
                    questDurationMinutes = 30L,
                    approveUids = listOf(previewUid, "m_maya", "m_sora"),
                    rejectUids = listOf("m_jordan"),
                    requiredMajority = 3L,
                    statements = listOf("Alex Mercer: Great wind-down replacement for reels."),
                    status = ProposalStatus.APPROVED.name,
                    executed = true
                )
            )
        )
    }

    var messages by remember {
        mutableStateOf(
            listOf(
                SquadMessage(
                    id = "msg_1",
                    squadId = "preview_squad",
                    senderUid = "system",
                    senderName = "DetoxGuard",
                    text = "Alex Mercer exceeded 2h screen time (135m). -20 pts auto-deducted.",
                    messageType = MessageType.PENALTY_LOG.name
                ),
                SquadMessage(
                    id = "msg_2",
                    squadId = "preview_squad",
                    senderUid = "m_maya",
                    senderName = "Maya Lin",
                    senderAvatarId = "purple_owl",
                    text = "Just finished the Deep Study Sprint! Drop a vote on Alex's appeal.",
                    messageType = MessageType.CHAT.name
                ),
                SquadMessage(
                    id = "msg_3",
                    squadId = "preview_squad",
                    senderUid = "m_jordan",
                    senderName = "Jordan Reed",
                    senderAvatarId = "cyber_monk",
                    text = "Completed 30m Workout & Photo Proof (+35 pts)",
                    messageType = MessageType.QUEST_COMPLETED.name
                ),
                SquadMessage(
                    id = "msg_4",
                    squadId = "preview_squad",
                    senderUid = "system",
                    senderName = "Squad Vote",
                    text = "Approved (3-1): Evening Book Chapter added to active quests.",
                    messageType = MessageType.VOTE_RESULT.name
                )
            )
        )
    }

    var globalSquads by remember {
        mutableStateOf(
            listOf(
                LeaderboardSquad(
                    id = "lb_1",
                    squadName = "Night Owls Unplugged",
                    leaderUid = "u_other_1",
                    memberCount = 8L,
                    totalPoints = 1540L,
                    weeklyPoints = 620L,
                    cycleNumber = 4L
                ),
                LeaderboardSquad(
                    id = "preview_squad",
                    squadName = "Emerald Guardians",
                    leaderUid = previewUid,
                    memberCount = 4L,
                    totalPoints = 1180L,
                    weeklyPoints = 1180L,
                    cycleNumber = 2L
                ),
                LeaderboardSquad(
                    id = "lb_3",
                    squadName = "Zenith Focus Club",
                    leaderUid = "u_other_2",
                    memberCount = 6L,
                    totalPoints = 990L,
                    weeklyPoints = 410L,
                    cycleNumber = 3L
                ),
                LeaderboardSquad(
                    id = "lb_4",
                    squadName = "Zero Scroll Society",
                    leaderUid = "u_other_3",
                    memberCount = 5L,
                    totalPoints = 820L,
                    weeklyPoints = 350L,
                    cycleNumber = 2L
                )
            )
        )
    }

    val dailyLogs = remember(profile.weeklyScreenMinutes) {
        listOf(
            DailyScreenLog(id = "d1", dateKey = "Mon", totalMinutes = 210L, doomscrollMinutes = 85L, focusMinutes = 35L, questsCompleted = 1L),
            DailyScreenLog(id = "d2", dateKey = "Tue", totalMinutes = 185L, doomscrollMinutes = 65L, focusMinutes = 45L, questsCompleted = 2L),
            DailyScreenLog(id = "d3", dateKey = "Wed", totalMinutes = 160L, doomscrollMinutes = 52L, focusMinutes = 50L, questsCompleted = 2L),
            DailyScreenLog(id = "d4", dateKey = "Thu", totalMinutes = 145L, doomscrollMinutes = 48L, focusMinutes = 60L, questsCompleted = 2L),
            DailyScreenLog(id = "d5", dateKey = "Fri", totalMinutes = 118L, doomscrollMinutes = 30L, focusMinutes = 75L, questsCompleted = 3L),
            DailyScreenLog(id = "d6", dateKey = "Sat", totalMinutes = 105L, doomscrollMinutes = 24L, focusMinutes = 65L, questsCompleted = 3L),
            DailyScreenLog(id = "d7", dateKey = todayDateKey, totalMinutes = profile.todayScreenMinutes, doomscrollMinutes = profile.todayDoomscrollMinutes, focusMinutes = 40L, questsCompleted = 1L)
        )
    }

    var todayStats by remember {
        mutableStateOf(
            TodayScreenStats(
                hasPermission = UsageStatsHelper.hasUsageStatsPermission(context),
                totalMinutes = 135L,
                doomscrollMinutes = 42L,
                topApps = emptyList()
            )
        )
    }

    fun refreshPreviewStats() {
        val realStats = UsageStatsHelper.queryTodayScreenStats(context)
        todayStats = if (realStats.hasPermission) {
            realStats
        } else {
            TodayScreenStats(
                hasPermission = false,
                totalMinutes = profile.todayScreenMinutes,
                doomscrollMinutes = profile.todayDoomscrollMinutes,
                topApps = emptyList()
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPreviewStats()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var focusTimer by remember { mutableStateOf(FocusTimerState()) }
    var nextIdCounter by remember { mutableIntStateOf(100) }

    fun nextId(prefix: String): String {
        nextIdCounter += 1
        return "${prefix}_$nextIdCounter"
    }

    fun showToast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun updateMemberPoints(targetUid: String, delta: Long) {
        members = members.map { m ->
            if (m.userId == targetUid) {
                m.copy(
                    points = (m.points + delta).coerceAtLeast(0L),
                    weeklyPoints = (m.weeklyPoints + delta).coerceAtLeast(0L)
                )
            } else m
        }
        if (targetUid == previewUid) {
            profile = profile.copy(
                points = (profile.points + delta).coerceAtLeast(0L),
                weeklyPoints = (profile.weeklyPoints + delta).coerceAtLeast(0L)
            )
        }
        val sq = squad
        if (sq != null) {
            val newTotal = members.sumOf { it.points }
            val newWeekly = members.sumOf { it.weeklyPoints }
            squad = sq.copy(totalPoints = newTotal, weeklyPoints = newWeekly)
            globalSquads = globalSquads.map { lb ->
                if (lb.id == sq.id) lb.copy(totalPoints = newTotal, weeklyPoints = newWeekly) else lb
            }.sortedByDescending { it.totalPoints }
        }
    }

    LaunchedEffect(focusTimer.running) {
        if (focusTimer.running) {
            while (focusTimer.running && focusTimer.remainingSeconds > 0) {
                delay(1000L)
                val next = focusTimer.remainingSeconds - 1
                if (next <= 0) {
                    val elapsedMins = (focusTimer.totalSeconds / 60).coerceAtLeast(1)
                    val bonus = (elapsedMins / 5L * 5L).coerceIn(10L, 60L)
                    focusTimer = FocusTimerState(
                        selectedMinutes = focusTimer.selectedMinutes,
                        totalSeconds = focusTimer.totalSeconds,
                        remainingSeconds = focusTimer.totalSeconds,
                        running = false,
                        completedBannerPoints = bonus
                    )
                    updateMemberPoints(previewUid, bonus)
                    showToast("Focus session complete! +$bonus bonus pts awarded.")
                    break
                } else {
                    focusTimer = focusTimer.copy(remainingSeconds = next)
                }
            }
        }
    }

    if (showOnboardingPreview) {
        BackHandler { showOnboardingPreview = false }
        Column(modifier = Modifier.fillMaxSize()) {
            PreviewModeBanner(
                showingOnboarding = true,
                onToggleOnboarding = { showOnboardingPreview = false },
                onExitPreview = onExitPreview
            )
            OnboardingScreen(
                initialUsername = profile.username,
                isBusy = false,
                onComplete = { username, avatarId, baselineMins, focusMins, goal ->
                    profile = profile.copy(
                        username = username,
                        avatarId = avatarId,
                        baselineScreenMinutes = baselineMins,
                        dailyFocusGoalMinutes = focusMins,
                        primaryGoal = goal.name
                    )
                    members = members.map { m ->
                        if (m.userId == previewUid) m.copy(username = username, avatarId = avatarId) else m
                    }
                    showOnboardingPreview = false
                    showToast("Preview profile updated!")
                }
            )
        }
        return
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
            topBar = {
                PreviewModeBanner(
                    showingOnboarding = false,
                    onToggleOnboarding = { showOnboardingPreview = true },
                    onExitPreview = onExitPreview
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        PREVIEW_NAV_ITEMS.forEach { item ->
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
                        PREVIEW_NAV_ITEMS.forEach { item ->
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
                            todayDateKey = todayDateKey,
                            isBusy = false,
                            onRefreshStats = { refreshPreviewStats() },
                            onCompleteQuest = { quest, proofUri ->
                                if (previewUid !in quest.completedByUids) {
                                    quests = quests.map { q ->
                                        if (q.id == quest.id) {
                                            q.copy(
                                                completedByUids = q.completedByUids + previewUid,
                                                proofPhotoUri = proofUri ?: q.proofPhotoUri
                                            )
                                        } else q
                                    }
                                    updateMemberPoints(previewUid, quest.pointValue)
                                    messages = messages + SquadMessage(
                                        id = nextId("msg"),
                                        squadId = squad?.id ?: "",
                                        senderUid = previewUid,
                                        senderName = profile.username,
                                        senderAvatarId = profile.avatarId,
                                        text = "Completed ${quest.title} (+${quest.pointValue} pts)",
                                        messageType = MessageType.QUEST_COMPLETED.name
                                    )
                                    showToast("Quest completed! +${quest.pointValue} pts")
                                }
                            },
                            onOpenFocusTimer = { mins ->
                                if (!focusTimer.running) {
                                    focusTimer = FocusTimerState(
                                        selectedMinutes = mins,
                                        totalSeconds = mins * 60,
                                        remainingSeconds = mins * 60
                                    )
                                }
                                navigateToTab(ROUTE_FOCUS)
                            },
                            onSubmitAppeal = { stmt ->
                                val sq = squad ?: return@HomeDashboardScreen
                                val totalMembers = sq.memberCount.coerceAtLeast(1L)
                                val majority = (totalMembers / 2L) + 1L
                                val prop = SquadProposal(
                                    id = nextId("prop"),
                                    squadId = sq.id,
                                    type = ProposalType.APPEAL_PENALTY.name,
                                    title = "Educational Use Appeal (+20 pts)",
                                    statement = stmt,
                                    proposerUid = previewUid,
                                    proposerName = profile.username,
                                    targetUid = previewUid,
                                    targetName = profile.username,
                                    pointsDelta = 20L,
                                    approveUids = listOf(previewUid),
                                    requiredMajority = majority,
                                    statements = listOf("${profile.username}: $stmt"),
                                    status = if (1L >= majority) ProposalStatus.APPROVED.name else ProposalStatus.OPEN.name,
                                    executed = 1L >= majority
                                )
                                proposals = listOf(prop) + proposals
                                showToast("Educational appeal submitted to Squad Hub!")
                            },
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
                            isBusy = false,
                            onCreateSquad = { name ->
                                val newSq = Squad(
                                    id = "preview_squad",
                                    name = name.ifBlank { "Detox Squad" },
                                    inviteCode = "DETOX9",
                                    leaderUid = previewUid,
                                    memberUids = members.map { it.userId },
                                    memberCount = members.size.toLong(),
                                    totalPoints = members.sumOf { it.points },
                                    weeklyPoints = members.sumOf { it.weeklyPoints },
                                    cycleNumber = 1L
                                )
                                squad = newSq
                                profile = profile.copy(squadId = newSq.id)
                                showToast("Squad '${newSq.name}' created!")
                            },
                            onJoinSquad = { code ->
                                showToast("Joined preview squad via code ${code.uppercase()}!")
                            },
                            onProposeQuest = { title, stmt, cat, scopeVal, tUid, tName, pts, dur ->
                                val sq = squad ?: return@SquadHubScreen
                                val majority = (sq.memberCount.coerceAtLeast(1L) / 2L) + 1L
                                val prop = SquadProposal(
                                    id = nextId("prop"),
                                    squadId = sq.id,
                                    type = ProposalType.ADD_QUEST.name,
                                    title = title,
                                    statement = stmt,
                                    proposerUid = previewUid,
                                    proposerName = profile.username,
                                    targetUid = tUid,
                                    targetName = tName,
                                    pointsDelta = pts,
                                    questCategory = cat.name,
                                    questScope = scopeVal.name,
                                    questDurationMinutes = dur,
                                    approveUids = listOf(previewUid),
                                    requiredMajority = majority,
                                    statements = if (stmt.isNotBlank()) listOf("${profile.username}: $stmt") else emptyList(),
                                    status = ProposalStatus.OPEN.name
                                )
                                proposals = listOf(prop) + proposals
                                showToast("Quest proposal opened for majority vote!")
                            },
                            onCreateAppealVote = { type, title, stmt, tUid, tName, delta ->
                                val sq = squad ?: return@SquadHubScreen
                                val majority = (sq.memberCount.coerceAtLeast(1L) / 2L) + 1L
                                val prop = SquadProposal(
                                    id = nextId("prop"),
                                    squadId = sq.id,
                                    type = type.name,
                                    title = title,
                                    statement = stmt,
                                    proposerUid = previewUid,
                                    proposerName = profile.username,
                                    targetUid = tUid,
                                    targetName = tName,
                                    pointsDelta = delta,
                                    approveUids = listOf(previewUid),
                                    requiredMajority = majority,
                                    statements = if (stmt.isNotBlank()) listOf("${profile.username}: $stmt") else emptyList(),
                                    status = ProposalStatus.OPEN.name
                                )
                                proposals = listOf(prop) + proposals
                                showToast("Vote opened to Squad!")
                            },
                            onVote = { prop, approve ->
                                val sq = squad ?: return@SquadHubScreen
                                val totalMembers = sq.memberCount.toInt().coerceAtLeast(1)
                                val newApprove = (prop.approveUids - previewUid) + if (approve) listOf(previewUid) else emptyList()
                                val newReject = (prop.rejectUids - previewUid) + if (!approve) listOf(previewUid) else emptyList()
                                val majority = (totalMembers / 2) + 1
                                val maxPossibleApprove = newApprove.size + (totalMembers - newApprove.size - newReject.size)

                                val nextStatus = when {
                                    newApprove.size >= majority -> ProposalStatus.APPROVED
                                    maxPossibleApprove < majority -> ProposalStatus.REJECTED
                                    else -> ProposalStatus.OPEN
                                }

                                val updatedProp = prop.copy(
                                    approveUids = newApprove,
                                    rejectUids = newReject,
                                    status = nextStatus.name,
                                    executed = nextStatus == ProposalStatus.APPROVED
                                )
                                proposals = proposals.map { if (it.id == prop.id) updatedProp else it }

                                if (nextStatus == ProposalStatus.APPROVED && !prop.executed) {
                                    when (prop.type) {
                                        ProposalType.ADD_QUEST.name -> {
                                            quests = listOf(
                                                SquadQuest(
                                                    id = nextId("q"),
                                                    squadId = sq.id,
                                                    title = prop.title,
                                                    description = prop.statement,
                                                    category = prop.questCategory ?: QuestCategory.STUDY.name,
                                                    scope = prop.questScope ?: QuestScope.COMMON.name,
                                                    assignedUid = prop.targetUid,
                                                    assignedName = prop.targetName,
                                                    pointValue = prop.pointsDelta.coerceAtLeast(10L),
                                                    durationMinutes = prop.questDurationMinutes,
                                                    createdByUid = prop.proposerUid
                                                )
                                            ) + quests
                                        }
                                        ProposalType.APPEAL_PENALTY.name, ProposalType.ADJUST_POINTS.name -> {
                                            val tUid = prop.targetUid ?: prop.proposerUid
                                            updateMemberPoints(tUid, prop.pointsDelta)
                                        }
                                        ProposalType.REMOVE_MEMBER.name -> {
                                            val tUid = prop.targetUid
                                            if (tUid != null && tUid != previewUid) {
                                                members = members.filterNot { it.userId == tUid }
                                                squad = sq.copy(
                                                    memberUids = sq.memberUids - tUid,
                                                    memberCount = (members.size).toLong()
                                                )
                                            }
                                        }
                                    }
                                    messages = messages + SquadMessage(
                                        id = nextId("msg"),
                                        squadId = sq.id,
                                        senderUid = "system",
                                        senderName = "Squad Vote",
                                        text = "Approved (${newApprove.size}-${newReject.size}): ${prop.title} executed!",
                                        messageType = MessageType.VOTE_RESULT.name
                                    )
                                    showToast("Majority reached! Proposal approved and executed.")
                                } else if (nextStatus == ProposalStatus.REJECTED) {
                                    messages = messages + SquadMessage(
                                        id = nextId("msg"),
                                        squadId = sq.id,
                                        senderUid = "system",
                                        senderName = "Squad Vote",
                                        text = "Dropped (${newApprove.size}-${newReject.size}): ${prop.title} failed majority.",
                                        messageType = MessageType.VOTE_RESULT.name
                                    )
                                    showToast("Proposal dropped (no strict majority).")
                                }
                            },
                            onAddStatement = { prop, stmt ->
                                val trimmed = stmt.trim()
                                if (trimmed.isNotEmpty()) {
                                    proposals = proposals.map {
                                        if (it.id == prop.id) it.copy(statements = it.statements + "${profile.username}: $trimmed")
                                        else it
                                    }
                                }
                            },
                            onSendChat = { msg ->
                                val trimmed = msg.trim()
                                if (trimmed.isNotEmpty()) {
                                    messages = messages + SquadMessage(
                                        id = nextId("msg"),
                                        squadId = squad?.id ?: "",
                                        senderUid = previewUid,
                                        senderName = profile.username,
                                        senderAvatarId = profile.avatarId,
                                        text = trimmed,
                                        messageType = MessageType.CHAT.name
                                    )
                                }
                            },
                            onAdvanceCycle = {
                                val sq = squad ?: return@SquadHubScreen
                                val topMember = members.maxByOrNull { it.weeklyPoints } ?: return@SquadHubScreen
                                val nextCycle = sq.cycleNumber + 1L
                                squad = sq.copy(leaderUid = topMember.userId, cycleNumber = nextCycle)
                                members = members.map { m ->
                                    m.copy(
                                        role = if (m.userId == topMember.userId) "leader" else "member",
                                        weeklyPoints = 0L
                                    )
                                }
                                profile = profile.copy(weeklyPoints = 0L)
                                messages = messages + SquadMessage(
                                    id = nextId("msg"),
                                    squadId = sq.id,
                                    senderUid = "system",
                                    senderName = "Cycle $nextCycle",
                                    text = "Leadership shifted to ${topMember.username}!",
                                    messageType = MessageType.LEADERSHIP_SHIFT.name
                                )
                                showToast("Cycle $nextCycle started! Leader: ${topMember.username}")
                            }
                        )
                    }

                    composable(ROUTE_FOCUS) {
                        FocusTimerScreen(
                            timerState = focusTimer,
                            dailyFocusGoalMinutes = profile.dailyFocusGoalMinutes,
                            onSelectMinutes = { mins ->
                                if (!focusTimer.running) {
                                    focusTimer = FocusTimerState(
                                        selectedMinutes = mins,
                                        totalSeconds = mins * 60,
                                        remainingSeconds = mins * 60
                                    )
                                }
                            },
                            onToggleTimer = {
                                focusTimer = focusTimer.copy(
                                    running = !focusTimer.running,
                                    completedBannerPoints = null
                                )
                            },
                            onCompleteNow = {
                                val elapsedMins = ((focusTimer.totalSeconds - focusTimer.remainingSeconds) / 60).coerceAtLeast(1)
                                val bonus = (elapsedMins / 5L * 5L).coerceIn(10L, 60L)
                                focusTimer = FocusTimerState(
                                    selectedMinutes = focusTimer.selectedMinutes,
                                    totalSeconds = focusTimer.totalSeconds,
                                    remainingSeconds = focusTimer.totalSeconds,
                                    running = false,
                                    completedBannerPoints = bonus
                                )
                                updateMemberPoints(previewUid, bonus)
                                showToast("Focus session complete! +$bonus bonus pts awarded.")
                            },
                            onReset = {
                                val mins = focusTimer.selectedMinutes
                                focusTimer = FocusTimerState(
                                    selectedMinutes = mins,
                                    totalSeconds = mins * 60,
                                    remainingSeconds = mins * 60
                                )
                            }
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
                            onNotifyUser = { msg -> showToast(msg) }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileSettingsScreen(
                            profile = profile,
                            preferences = preferences,
                            onUpdateIdentity = { name, av ->
                                profile = profile.copy(username = name, avatarId = av)
                                members = members.map { m ->
                                    if (m.userId == previewUid) m.copy(username = name, avatarId = av) else m
                                }
                                showToast("Profile updated!")
                            },
                            onSetThemeMode = { mode ->
                                scope.launch { prefsRepository.setThemeMode(mode) }
                            },
                            onSetBiometricEnabled = { enabled ->
                                scope.launch { prefsRepository.setBiometricEnabled(enabled) }
                            },
                            onSetDailyReminder = { enabled, hr, min ->
                                scope.launch {
                                    prefsRepository.setDailyReminder(enabled, hr, min)
                                    NotificationHelper.scheduleDailyReminder(context, enabled, hr, min)
                                }
                            },
                            onSetVoteAlerts = { enabled ->
                                scope.launch { prefsRepository.setVoteAlertsEnabled(enabled) }
                            },
                            onSetDoomscrollAlerts = { enabled ->
                                scope.launch { prefsRepository.setDoomscrollAlertsEnabled(enabled) }
                            },
                            onSetLanguage = { tag ->
                                scope.launch { prefsRepository.setLanguageTag(tag) }
                            },
                            onSignOut = onExitPreview
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewModeBanner(
    showingOnboarding: Boolean,
    onToggleOnboarding: () -> Unit,
    onExitPreview: () -> Unit
) {
    Surface(
        color = ElectricPurple.copy(alpha = 0.2f),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = "Testing preview mode",
                    tint = AmberWarning,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Preview Mode (Local)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleOnboarding,
                    modifier = Modifier.testTag("preview_onboarding_toggle")
                ) {
                    Text(if (showingOnboarding) "Dashboard" else "Onboarding")
                }
                TextButton(
                    onClick = onExitPreview,
                    modifier = Modifier.testTag("exit_preview_button")
                ) {
                    Text("Exit")
                }
            }
        }
    }
}
