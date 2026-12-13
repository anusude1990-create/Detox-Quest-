package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.AVATAR_OPTIONS
import com.example.data.model.PrimaryGoal
import com.example.system.NotificationHelper
import com.example.system.UsageStatsHelper
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DetoxCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialUsername: String,
    isBusy: Boolean,
    onComplete: (
        username: String,
        avatarId: String,
        baselineMinutes: Long,
        focusGoalMinutes: Long,
        primaryGoal: PrimaryGoal
    ) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var username by remember { mutableStateOf(initialUsername.ifBlank { "DetoxHero" }) }
    var selectedAvatar by remember { mutableStateOf(AVATAR_OPTIONS.first().id) }
    var baselineHours by remember { mutableFloatStateOf(4f) }
    var focusGoalMinutes by remember { mutableFloatStateOf(60f) }
    var primaryGoal by remember { mutableStateOf(PrimaryGoal.STUDY) }

    var hasUsageAccess by remember { mutableStateOf(UsageStatsHelper.hasUsageStatsPermission(context)) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = UsageStatsHelper.hasUsageStatsPermission(context)
                hasNotifPerm = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DetoxCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 30) username = it },
                    label = { Text(stringResource(R.string.onboarding_username_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_username_input")
                )

                Text(
                    text = stringResource(R.string.onboarding_avatar_label),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AVATAR_OPTIONS.forEach { avatar ->
                        val selected = selectedAvatar == avatar.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clickable { selectedAvatar = avatar.id }
                                .testTag("avatar_option_${avatar.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(avatarId = avatar.id, size = 32.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(avatar.label, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        DetoxCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_baseline_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${baselineHours.toInt()}h / day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = baselineHours,
                    onValueChange = { baselineHours = it },
                    valueRange = 1f..12f,
                    steps = 10,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.secondary,
                        activeTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_focus_goal_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${focusGoalMinutes.toInt()}m / day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = focusGoalMinutes,
                    onValueChange = { focusGoalMinutes = it },
                    valueRange = 15f..180f,
                    steps = 10
                )

                Text(
                    text = stringResource(R.string.onboarding_primary_goal_label),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryGoal.entries.forEach { goal ->
                        FilterChip(
                            selected = primaryGoal == goal,
                            onClick = { primaryGoal = goal },
                            label = { Text(goal.label) }
                        )
                    }
                }
            }
        }

        // Usage Stats & Notifications Permissions
        DetoxCard(accentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (hasUsageAccess) Icons.Filled.CheckCircle else Icons.Filled.QueryStats,
                        contentDescription = null,
                        tint = if (hasUsageAccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.onboarding_usage_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = stringResource(R.string.onboarding_usage_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = { UsageStatsHelper.openUsageStatsSettings(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("grant_usage_access_button")
                ) {
                    Text(
                        if (hasUsageAccess) stringResource(R.string.onboarding_usage_granted)
                        else stringResource(R.string.onboarding_grant_usage)
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.onboarding_notif_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(R.string.onboarding_notif_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_notifications_button")
                    ) {
                        Text(stringResource(R.string.onboarding_grant_notif))
                    }
                }
            }
        }

        Button(
            onClick = {
                onComplete(
                    username.trim().ifBlank { "DetoxHero" },
                    selectedAvatar,
                    (baselineHours.toLong() * 60L),
                    focusGoalMinutes.toLong(),
                    primaryGoal
                )
            },
            enabled = !isBusy && username.trim().length >= 2,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_finish_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(stringResource(R.string.onboarding_finish), style = MaterialTheme.typography.labelLarge)
        }
    }
}
