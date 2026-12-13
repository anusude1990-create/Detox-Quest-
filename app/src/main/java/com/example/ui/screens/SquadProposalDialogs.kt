package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ProposalType
import com.example.data.model.QuestCategory
import com.example.data.model.QuestScope
import com.example.data.model.SquadMember

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProposeQuestDialog(
    members: List<SquadMember>,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        statement: String,
        category: QuestCategory,
        scope: QuestScope,
        targetUid: String?,
        targetName: String?,
        points: Long,
        durationMinutes: Long
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(QuestCategory.STUDY) }
    var scope by remember { mutableStateOf(QuestScope.COMMON) }
    var selectedMember by remember { mutableStateOf(members.firstOrNull()) }
    var points by remember { mutableFloatStateOf(category.defaultPoints.toFloat()) }
    var duration by remember { mutableFloatStateOf(category.defaultDurationMinutes.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Propose Squad Quest") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Quest Title") },
                    placeholder = { Text("e.g., 45m Evening Reading") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("propose_quest_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 240) description = it },
                    label = { Text("Goal / Supporting Reason") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("propose_quest_desc_input")
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                points = cat.defaultPoints.toFloat()
                                duration = cat.defaultDurationMinutes.toFloat()
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Text("Scope", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestScope.entries.forEach { sc ->
                        FilterChip(
                            selected = scope == sc,
                            onClick = { scope = sc },
                            label = { Text(if (sc == QuestScope.COMMON) "Whole Squad" else "Individual") }
                        )
                    }
                }
                if (scope == QuestScope.INDIVIDUAL && members.isNotEmpty()) {
                    Text("Assign To", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        members.forEach { member ->
                            FilterChip(
                                selected = selectedMember?.userId == member.userId,
                                onClick = { selectedMember = member },
                                label = { Text(member.username) }
                            )
                        }
                    }
                }
                Text("Reward: +${points.toInt()} pts", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = points,
                    onValueChange = { points = it },
                    valueRange = 10f..100f,
                    steps = 8
                )
                Text("Duration: ${duration.toInt()} min", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = duration,
                    onValueChange = { duration = it },
                    valueRange = 0f..120f,
                    steps = 7
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        title,
                        description.ifBlank { "Proposed ${category.label} habit quest for +${points.toInt()} pts." },
                        category,
                        scope,
                        if (scope == QuestScope.INDIVIDUAL) selectedMember?.userId else null,
                        if (scope == QuestScope.INDIVIDUAL) selectedMember?.username else null,
                        points.toLong(),
                        duration.toLong()
                    )
                },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("propose_quest_submit")
            ) {
                Text("Submit Vote")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewAppealVoteDialog(
    members: List<SquadMember>,
    currentUid: String,
    onDismiss: () -> Unit,
    onSubmit: (
        type: ProposalType,
        title: String,
        statement: String,
        targetUid: String?,
        targetName: String?,
        pointsDelta: Long
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(ProposalType.APPEAL_PENALTY) }
    var title by remember { mutableStateOf("") }
    var statement by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf(members.firstOrNull { it.userId != currentUid } ?: members.firstOrNull()) }
    var pointsDelta by remember { mutableFloatStateOf(-20f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start Appeal or Squad Vote") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Vote Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        ProposalType.APPEAL_PENALTY,
                        ProposalType.ADJUST_POINTS,
                        ProposalType.REMOVE_MEMBER
                    ).forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                pointsDelta = if (type == ProposalType.APPEAL_PENALTY) 20f else -20f
                            },
                            label = { Text(type.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Motion Title") },
                    placeholder = {
                        Text(
                            when (selectedType) {
                                ProposalType.APPEAL_PENALTY -> "Educational Use Penalty Appeal"
                                ProposalType.ADJUST_POINTS -> "Adjust / Remove Points"
                                ProposalType.REMOVE_MEMBER -> "Remove Inactive Member"
                                else -> "Proposal Title"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appeal_dialog_title")
                )

                if (members.isNotEmpty() && selectedType != ProposalType.APPEAL_PENALTY) {
                    Text("Target Member", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        members.forEach { m ->
                            FilterChip(
                                selected = selectedMember?.userId == m.userId,
                                onClick = { selectedMember = m },
                                label = { Text(m.username) }
                            )
                        }
                    }
                }

                if (selectedType == ProposalType.ADJUST_POINTS) {
                    val pts = pointsDelta.toInt()
                    Text(
                        text = "Points Change: ${if (pts >= 0) "+$pts" else "$pts"} pts",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = pointsDelta,
                        onValueChange = { pointsDelta = it },
                        valueRange = -100f..100f,
                        steps = 19
                    )
                }

                OutlinedTextField(
                    value = statement,
                    onValueChange = { if (it.length <= 400) statement = it },
                    label = { Text("Supporting Statement") },
                    placeholder = { Text("Explain your evidence/reasoning for the Squad vote…") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appeal_dialog_statement")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveTitle = title.trim().ifBlank { selectedType.label }
                    val target = if (selectedType == ProposalType.APPEAL_PENALTY) {
                        members.firstOrNull { it.userId == currentUid }
                    } else selectedMember
                    onSubmit(
                        selectedType,
                        effectiveTitle,
                        statement,
                        target?.userId,
                        target?.username,
                        if (selectedType == ProposalType.APPEAL_PENALTY) 20L
                        else if (selectedType == ProposalType.ADJUST_POINTS) pointsDelta.toLong()
                        else 0L
                    )
                },
                enabled = statement.trim().length >= 3,
                modifier = Modifier.testTag("appeal_dialog_submit")
            ) {
                Text("Launch Vote")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
