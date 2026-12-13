package com.example.ui.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.example.R
import com.example.data.model.AVATAR_OPTIONS
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferences
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DetoxCard
import com.example.ui.components.WeeklyScreenTimeChart
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldPrimary

private val BADGE_METADATA = mapOf(
    "detox_initiate" to "Detox Initiate",
    "emerald_guardian" to "Emerald Guardian (200+ pts)",
    "detox_champion" to "Detox Champion (500+ pts)",
    "streak_master" to "Streak Master"
)

private val LANGUAGE_OPTIONS = listOf(
    "en" to "English",
    "es" to "Español",
    "hi" to "हिन्दी",
    "fr" to "Français"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    preferences: UserPreferences,
    onUpdateIdentity: (String, String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetDailyReminder: (Boolean, Int, Int) -> Unit,
    onSetVoteAlerts: (Boolean) -> Unit,
    onSetDoomscrollAlerts: (Boolean) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Overview
        item {
            DetoxCard(accentColor = EmeraldPrimary.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(avatarId = profile.avatarId, size = 56.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.username, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                text = "Focus Goal: ${profile.dailyFocusGoalMinutes}m / day",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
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
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Stars, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.profile_points), style = MaterialTheme.typography.labelSmall)
                                }
                                Text("${profile.points}", style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.profile_streak), style = MaterialTheme.typography.labelSmall)
                                }
                                Text("${profile.streakDays}d", style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                    }
                }
            }
        }

        // Screen Time Chart
        item {
            DetoxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("7-Day Screen Time Trend", style = MaterialTheme.typography.titleLarge)
                    WeeklyScreenTimeChart(
                        weeklyMinutes = profile.weeklyScreenMinutes,
                        baselineMinutes = profile.baselineScreenMinutes
                    )
                }
            }
        }

        // Badges
        item {
            DetoxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.profile_badges), style = MaterialTheme.typography.titleLarge)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        profile.badges.forEach { badgeId ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberWarning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = BADGE_METADATA[badgeId] ?: badgeId,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberWarning,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Preferences: Appearance, Language, Biometrics
        item {
            DetoxCard(accentColor = ElectricPurple.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = EmeraldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_dark_mode), style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.testTag("theme_chip_${mode.name}")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = ElectricPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LANGUAGE_OPTIONS.forEach { (tag, label) ->
                            FilterChip(
                                selected = preferences.languageTag == tag,
                                onClick = {
                                    onSetLanguage(tag)
                                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("lang_chip_$tag")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_biometric), style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = preferences.biometricEnabled,
                            onCheckedChange = onSetBiometricEnabled,
                            modifier = Modifier.testTag("biometric_toggle_switch")
                        )
                    }
                }
            }
        }

        // Notification Preferences
        item {
            DetoxCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = ElectricPurple)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_notifications), style = MaterialTheme.typography.titleLarge)
                    }

                    NotificationToggleRow(
                        label = stringResource(R.string.settings_daily_reminder),
                        checked = preferences.dailyReminderEnabled,
                        testTag = "notif_daily_switch",
                        onCheckedChange = { enabled ->
                            onSetDailyReminder(enabled, preferences.dailyReminderHour, preferences.dailyReminderMinute)
                        }
                    )

                    if (preferences.dailyReminderEnabled) {
                        var hour by remember(preferences.dailyReminderHour) { mutableIntStateOf(preferences.dailyReminderHour) }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(8 to "8:00 AM", 13 to "1:00 PM", 20 to "8:00 PM").forEach { (h, label) ->
                                FilterChip(
                                    selected = hour == h,
                                    onClick = {
                                        hour = h
                                        onSetDailyReminder(true, h, 0)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    NotificationToggleRow(
                        label = stringResource(R.string.settings_vote_alerts),
                        checked = preferences.voteAlertsEnabled,
                        testTag = "notif_votes_switch",
                        onCheckedChange = onSetVoteAlerts
                    )

                    NotificationToggleRow(
                        label = stringResource(R.string.settings_doomscroll_alerts),
                        checked = preferences.doomscrollAlertsEnabled,
                        testTag = "notif_doomscroll_switch",
                        onCheckedChange = onSetDoomscrollAlerts
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralDanger)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_sign_out))
            }
        }

        // App Attribution Footer
        item {
            DetoxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_detox_quest_logo),
                        contentDescription = "Detox Quest logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_flag_india),
                                contentDescription = "Flag of India",
                                modifier = Modifier
                                    .size(width = 20.dp, height = 14.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.created_by_indian),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var newName by remember { mutableStateOf(profile.username) }
        var newAvatar by remember { mutableStateOf(profile.avatarId) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { if (it.length <= 30) newName = it },
                        label = { Text(stringResource(R.string.onboarding_username_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AVATAR_OPTIONS.forEach { av ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (newAvatar == av.id) 2.dp else 1.dp,
                                    color = if (newAvatar == av.id) EmeraldPrimary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.clickable { newAvatar = av.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarBadge(avatarId = av.id, size = 28.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(av.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateIdentity(newName, newAvatar)
                        showEditDialog = false
                    },
                    enabled = newName.trim().length >= 2
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun NotificationToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
