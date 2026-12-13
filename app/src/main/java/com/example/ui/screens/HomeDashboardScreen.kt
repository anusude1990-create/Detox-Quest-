package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.QuestCategory
import com.example.data.model.QuestScope
import com.example.data.model.Squad
import com.example.data.model.SquadQuest
import com.example.data.model.UserProfile
import com.example.system.TodayScreenStats
import com.example.system.UsageStatsHelper
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DetoxCard
import com.example.ui.components.ScreenTimeProgressGauge
import com.example.ui.components.questCategoryIcon
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldPrimary

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    squad: Squad?,
    quests: List<SquadQuest>,
    todayStats: TodayScreenStats,
    todayDateKey: String,
    isBusy: Boolean,
    onRefreshStats: () -> Unit,
    onCompleteQuest: (SquadQuest, String?) -> Unit,
    onOpenFocusTimer: (Int) -> Unit,
    onSubmitAppeal: (String) -> Unit,
    onGoToSquad: () -> Unit
) {
    val context = LocalContext.current
    var showAppealDialog by remember { mutableStateOf(false) }
    var appealStatement by remember { mutableStateOf("") }
    var activePhotoQuestId by remember { mutableStateOf<String?>(null) }
    val proofUris = remember { mutableStateMapOf<String, Uri>() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val qId = activePhotoQuestId
        if (uri != null && qId != null) {
            proofUris[qId] = uri
        }
        activePhotoQuestId = null
    }

    val displayedMinutes = if (todayStats.hasPermission) todayStats.totalMinutes else profile.todayScreenMinutes
    val displayedDoomMinutes = if (todayStats.hasPermission) todayStats.doomscrollMinutes else profile.todayDoomscrollMinutes
    val limitExceeded = displayedMinutes > 120L || profile.lastPenaltyDate == todayDateKey
    val doomscrollingFlagged = displayedDoomMinutes >= 30L ||
        todayStats.topApps.any { it.doomscrollFlagged && it.minutes >= 15L }

    val visibleQuests = remember(quests, profile.userId) {
        quests.filter { q ->
            q.scope == QuestScope.COMMON.name || q.assignedUid == profile.userId || q.assignedUid == null
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Hero Card
        item {
            DetoxCard(accentColor = EmeraldPrimary.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_detox),
                            contentDescription = "DetoxQuest dashboard banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.45f))
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(
                                avatarId = profile.avatarId,
                                size = 50.dp,
                                isLeader = squad?.leaderUid == profile.userId
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.username,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = squad?.name ?: stringResource(R.string.home_greeting),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmeraldPrimary
                                )
                            }
                            IconButton(
                                onClick = onRefreshStats,
                                modifier = Modifier.testTag("refresh_usage_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh screen time",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stars,
                                    contentDescription = "Points",
                                    tint = EmeraldPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("${profile.points} pts", style = MaterialTheme.typography.titleMedium)
                                    Text("Weekly: ${profile.weeklyPoints}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = ElectricPurple
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("${profile.streakDays} Days", style = MaterialTheme.typography.titleMedium)
                                    Text("Detox Streak", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Screen Time vs 2h Limit & Doomscrolling Card
        item {
            DetoxCard(
                accentColor = if (limitExceeded) CoralDanger.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.home_screen_time_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = stringResource(R.string.home_limit_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (doomscrollingFlagged) CoralDanger.copy(alpha = 0.16f) else EmeraldPrimary.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (doomscrollingFlagged) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (doomscrollingFlagged) CoralDanger else EmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (doomscrollingFlagged) stringResource(R.string.home_doomscroll_alert)
                                    else stringResource(R.string.home_doomscroll_clear),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (doomscrollingFlagged) CoralDanger else EmeraldPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScreenTimeProgressGauge(
                            todayMinutes = displayedMinutes,
                            limitMinutes = 120L
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Doomscroll Apps: ${displayedDoomMinutes}m",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (doomscrollingFlagged) CoralDanger else MaterialTheme.colorScheme.secondary
                            )
                            if (todayStats.topApps.isEmpty()) {
                                Text(
                                    text = if (todayStats.hasPermission) "No foreground distraction apps recorded yet today."
                                    else stringResource(R.string.home_usage_needed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                todayStats.topApps.take(3).forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.appName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                            color = if (entry.doomscrollFlagged) CoralDanger else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${entry.minutes}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (!todayStats.hasPermission) {
                                OutlinedButton(
                                    onClick = { UsageStatsHelper.openUsageStatsSettings(context) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("home_grant_usage_button")
                                ) {
                                    Icon(Icons.Filled.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.onboarding_grant_usage))
                                }
                            }
                        }
                    }

                    // 2h Limit Penalty Banner + Appeal (Educational Use)
                    if (limitExceeded) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CoralDanger.copy(alpha = 0.14f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_penalty_banner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoralDanger,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Button(
                                    onClick = { showAppealDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("appeal_educational_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricPurple,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    )
                                ) {
                                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.home_appeal_educational))
                                }
                            }
                        }
                    } else if (squad != null) {
                        OutlinedButton(
                            onClick = { showAppealDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("appeal_educational_button")
                        ) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.home_appeal_educational))
                        }
                    }
                }
            }
        }

        // Squad Prompt if user hasn't joined one yet
        if (squad == null) {
            item {
                DetoxCard(accentColor = ElectricPurple.copy(alpha = 0.5f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = ElectricPurple)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.home_no_squad_title), style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = stringResource(R.string.home_no_squad_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGoToSquad,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_open_squad_button")
                        ) {
                            Text(stringResource(R.string.home_go_to_squad))
                        }
                    }
                }
            }
        }

        // Active Quests Checklist Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.home_active_quests),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${visibleQuests.count { profile.userId in it.completedByUids }}/${visibleQuests.size} done",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary
                )
            }
        }

        if (visibleQuests.isEmpty() && squad != null) {
            item {
                DetoxCard {
                    Text(
                        text = "No active quests yet. Open the Squad Hub to propose or vote on new quests!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(visibleQuests, key = { it.id }) { quest ->
            val completed = profile.userId in quest.completedByUids
            val localProof = proofUris[quest.id]
            val isStudy = quest.category == QuestCategory.STUDY.name
            val isExercise = quest.category == QuestCategory.EXERCISE.name || quest.category == QuestCategory.OUTDOOR_WALK.name

            DetoxCard(
                accentColor = if (completed) EmeraldPrimary.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (completed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Icon(
                                imageVector = questCategoryIcon(quest.category),
                                contentDescription = quest.category,
                                tint = if (completed) EmeraldPrimary else ElectricPurple,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(quest.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${quest.scope} • +${quest.pointValue} pts" +
                                    if (quest.durationMinutes > 0) " • ${quest.durationMinutes}m" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    if (quest.description.isNotBlank()) {
                        Text(
                            text = quest.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (localProof != null) {
                        AsyncImage(
                            model = localProof,
                            contentDescription = "Workout proof photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isStudy && !completed) {
                            OutlinedButton(
                                onClick = { onOpenFocusTimer(quest.durationMinutes.toInt().coerceAtLeast(15)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quest_focus_btn_${quest.id}")
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Focus Timer")
                            }
                        }
                        if (isExercise && !completed) {
                            OutlinedButton(
                                onClick = {
                                    activePhotoQuestId = quest.id
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quest_photo_btn_${quest.id}")
                            ) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (localProof != null) "Photo Attached" else "Photo Proof")
                            }
                        }
                        Button(
                            onClick = { onCompleteQuest(quest, localProof?.toString()) },
                            enabled = !completed && !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quest_complete_btn_${quest.id}")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (completed) "Completed" else "Complete")
                        }
                    }
                }
            }
        }
    }

    if (showAppealDialog) {
        AlertDialog(
            onDismissRequest = { showAppealDialog = false },
            title = { Text(stringResource(R.string.home_appeal_educational)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Explain how your screen time was used for educational/productive work. Majority approval (>50%) refunds +20 pts automatically.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = appealStatement,
                        onValueChange = { if (it.length <= 400) appealStatement = it },
                        label = { Text("Supporting Statement") },
                        placeholder = { Text("e.g., Watched physics lectures & read research PDFs") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("appeal_statement_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitAppeal(appealStatement)
                        appealStatement = ""
                        showAppealDialog = false
                    },
                    enabled = appealStatement.trim().length >= 3,
                    modifier = Modifier.testTag("appeal_submit_button")
                ) {
                    Text("Start Squad Vote")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppealDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
