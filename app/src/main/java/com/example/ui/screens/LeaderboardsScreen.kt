package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DailyScreenLog
import com.example.data.model.LeaderboardSquad
import com.example.data.model.Squad
import com.example.data.model.SquadMember
import com.example.data.model.SquadProposal
import com.example.data.model.UserProfile
import com.example.system.ReportExporter
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DetoxCard
import com.example.ui.components.LeaderCrownPill
import com.example.ui.components.WeeklyScreenTimeChart
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldPrimary

@Composable
fun LeaderboardsScreen(
    profile: UserProfile,
    squad: Squad?,
    members: List<SquadMember>,
    globalSquads: List<LeaderboardSquad>,
    proposals: List<SquadProposal>,
    dailyLogs: List<DailyScreenLog>,
    onNotifyUser: (String) -> Unit
) {
    val context = LocalContext.current
    var boardTab by remember { mutableIntStateOf(0) }

    val weeklyAvg = remember(profile.weeklyScreenMinutes, profile.todayScreenMinutes) {
        if (profile.weeklyScreenMinutes.isNotEmpty()) profile.weeklyScreenMinutes.average().toInt()
        else profile.todayScreenMinutes.toInt()
    }
    val baseline = profile.baselineScreenMinutes.toInt().coerceAtLeast(1)
    val improvementPct = (((baseline - weeklyAvg).toFloat() / baseline) * 100f).toInt()
    val totalFocusWeek = dailyLogs.sumOf { it.focusMinutes }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Weekly Analysis & Improvement Chart
        item {
            DetoxCard(accentColor = ElectricPurple.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.ranks_weekly_analysis),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (improvementPct >= 0) EmeraldPrimary.copy(alpha = 0.16f) else CoralDanger.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (improvementPct >= 0) Icons.Filled.TrendingDown else Icons.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = if (improvementPct >= 0) EmeraldPrimary else CoralDanger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (improvementPct >= 0) "$improvementPct% less screen" else "${-improvementPct}% higher",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (improvementPct >= 0) EmeraldPrimary else CoralDanger
                                )
                            }
                        }
                    }

                    Text(
                        text = "Baseline: ${baseline}m/day  •  This week avg: ${weeklyAvg}m/day  •  Focus logged: ${totalFocusWeek}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    WeeklyScreenTimeChart(
                        weeklyMinutes = profile.weeklyScreenMinutes,
                        baselineMinutes = profile.baselineScreenMinutes
                    )
                }
            }
        }

        // Weekly Votes & Appeal Report Export (WhatsApp & PDF)
        item {
            DetoxCard(accentColor = EmeraldPrimary.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.ranks_send_report),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Compile this week's ${proposals.size} vote/appeal outcomes, screen-time improvement, and squad rankings for parents or friends.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                ReportExporter.shareToWhatsAppOrChooser(context, profile, squad, members, proposals)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_whatsapp_report_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ranks_share_whatsapp), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val res = ReportExporter.exportAndSharePdf(context, profile, squad, members, proposals)
                                res.onFailure { onNotifyUser("Could not export PDF: ${it.message}") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_report_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.ranks_export_pdf), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Leaderboard Toggle: My Squad vs Global Squads
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = boardTab == 0,
                    onClick = { boardTab = 0 },
                    label = { Text(stringResource(R.string.ranks_my_squad)) },
                    leadingIcon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("leaderboard_my_squad_tab")
                )
                FilterChip(
                    selected = boardTab == 1,
                    onClick = { boardTab = 1 },
                    label = { Text(stringResource(R.string.ranks_global_squads)) },
                    leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("leaderboard_global_tab")
                )
            }
        }

        if (boardTab == 0) {
            if (members.isEmpty()) {
                item {
                    DetoxCard {
                        Text(
                            text = "Join or create a Squad to compare stats with friends on your internal leaderboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(members.sortedByDescending { it.weeklyPoints }, key = { _, m -> m.userId }) { idx, member ->
                    val isSelf = member.userId == profile.userId
                    val isLeader = squad?.leaderUid == member.userId
                    DetoxCard(
                        accentColor = if (isSelf) EmeraldPrimary.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (idx == 0) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(34.dp)
                            )
                            AvatarBadge(avatarId = member.avatarId, size = 40.dp, isLeader = isLeader)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(member.username, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (isLeader) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        LeaderCrownPill()
                                    }
                                }
                                Text(
                                    text = "Streak ${member.streakDays}d • ${member.todayScreenMinutes}m screen today",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${member.weeklyPoints} wk", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                                Text("${member.points} pts", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else {
            if (globalSquads.isEmpty()) {
                item {
                    DetoxCard {
                        Text(
                            text = "No global squads ranked yet. Create a squad to claim #1!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(globalSquads, key = { _, s -> s.id }) { idx, item ->
                    val isOwnSquad = squad?.id == item.id
                    DetoxCard(
                        accentColor = if (isOwnSquad) ElectricPurple.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (idx == 0) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.squadName + if (isOwnSquad) " (Yours)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.memberCount}/10 Members • Cycle #${item.cycleNumber}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${item.totalPoints} pts", style = MaterialTheme.typography.titleMedium, color = ElectricPurple)
                                Text("${item.weeklyPoints} wk", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
