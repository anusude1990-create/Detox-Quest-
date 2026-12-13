package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MessageType
import com.example.data.model.ProposalStatus
import com.example.data.model.ProposalType
import com.example.data.model.QuestCategory
import com.example.data.model.QuestScope
import com.example.data.model.Squad
import com.example.data.model.SquadMember
import com.example.data.model.SquadMessage
import com.example.data.model.SquadProposal
import com.example.data.model.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DetoxCard
import com.example.ui.components.LeaderCrownPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SquadHubScreen(
    profile: UserProfile,
    squad: Squad?,
    members: List<SquadMember>,
    proposals: List<SquadProposal>,
    messages: List<SquadMessage>,
    isBusy: Boolean,
    onCreateSquad: (String) -> Unit,
    onJoinSquad: (String) -> Unit,
    onProposeQuest: (String, String, QuestCategory, QuestScope, String?, String?, Long, Long) -> Unit,
    onCreateAppealVote: (ProposalType, String, String, String?, String?, Long) -> Unit,
    onVote: (SquadProposal, Boolean) -> Unit,
    onAddStatement: (SquadProposal, String) -> Unit,
    onSendChat: (String) -> Unit,
    onAdvanceCycle: () -> Unit
) {
    val context = LocalContext.current
    if (squad == null) {
        NoSquadJoinCreateView(
            isBusy = isBusy,
            onCreateSquad = onCreateSquad,
            onJoinSquad = onJoinSquad
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showProposeQuestDialog by remember { mutableStateOf(false) }
    var showAppealDialog by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    val statementDrafts = remember { mutableStateMapOf<String, String>() }

    val isLeader = squad.leaderUid == profile.userId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Squad Crest Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_squad_crest),
                        contentDescription = "Squad Emblem",
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(squad.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Cycle #${squad.cycleNumber} • ${squad.memberCount}/10 Members • ${squad.totalPoints} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = squad.inviteCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricPurple
                            )
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Squad Invite", squad.inviteCode))
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Join my DetoxQuest Squad \"${squad.name}\" using code: ${squad.inviteCode}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Invite Friends"))
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share code", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.squad_tab_votes)) },
                        modifier = Modifier.testTag("squad_tab_votes")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.squad_tab_chat)) },
                        modifier = Modifier.testTag("squad_tab_chat")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("${stringResource(R.string.squad_tab_members)} (${squad.memberCount}/10)") },
                        modifier = Modifier.testTag("squad_tab_members")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.squad_majority_rule),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showProposeQuestDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_propose_quest_button")
                                ) {
                                    Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isLeader) stringResource(R.string.squad_propose_quest) else "Vote Quest")
                                }
                                OutlinedButton(
                                    onClick = { showAppealDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_new_appeal_button")
                                ) {
                                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Appeal / Vote")
                                }
                            }
                        }
                    }

                    if (proposals.isEmpty()) {
                        item {
                            DetoxCard {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.HowToVote, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(32.dp))
                                    Text("No proposals or appeals yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Propose a habit quest or launch an appeal to start a strict majority squad vote.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(proposals, key = { it.id }) { prop ->
                        val statusColor = when (prop.status) {
                            ProposalStatus.APPROVED.name -> EmeraldPrimary
                            ProposalStatus.REJECTED.name -> CoralDanger
                            else -> ElectricPurple
                        }
                        val hasVotedApprove = profile.userId in prop.approveUids
                        val hasVotedReject = profile.userId in prop.rejectUids
                        val isOpen = prop.status == ProposalStatus.OPEN.name
                        val draft = statementDrafts[prop.id] ?: ""

                        DetoxCard(accentColor = statusColor.copy(alpha = 0.55f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prop.type.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = statusColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = prop.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Text(prop.title, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "Proposed by ${prop.proposerName}" +
                                        (prop.targetName?.let { " • Target: $it" } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Statements thread
                                if (prop.statements.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("Supporting Statements", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                                            prop.statements.forEach { st ->
                                                Text(st, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Approve: ${prop.approveUids.size}  |  Reject: ${prop.rejectUids.size}  |  Majority Needed: ${prop.requiredMajority}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (isOpen) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = draft,
                                            onValueChange = { if (it.length <= 240) statementDrafts[prop.id] = it },
                                            placeholder = { Text(stringResource(R.string.squad_add_statement)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (draft.trim().length >= 2) {
                                                    onAddStatement(prop, draft)
                                                    statementDrafts[prop.id] = ""
                                                }
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post statement", tint = ElectricPurple)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = { onVote(prop, true) },
                                            enabled = !isBusy && !hasVotedApprove,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("vote_approve_${prop.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                        ) {
                                            Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (hasVotedApprove) "Approved" else stringResource(R.string.squad_approve))
                                        }
                                        OutlinedButton(
                                            onClick = { onVote(prop, false) },
                                            enabled = !isBusy && !hasVotedReject,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("vote_reject_${prop.id}")
                                        ) {
                                            Icon(Icons.Filled.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (hasVotedReject) "Rejected" else stringResource(R.string.squad_reject))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Squad Group Chat
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isSelf = msg.senderUid == profile.userId && msg.messageType == MessageType.CHAT.name
                            val isSystemLog = msg.messageType != MessageType.CHAT.name

                            if (isSystemLog) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when (msg.messageType) {
                                        MessageType.PENALTY_LOG.name -> CoralDanger.copy(alpha = 0.14f)
                                        MessageType.LEADERSHIP_SHIFT.name -> AmberWarning.copy(alpha = 0.14f)
                                        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isSelf) Arrangement.End else Arrangement.Start,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    if (!isSelf) {
                                        AvatarBadge(avatarId = msg.senderAvatarId, size = 32.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelf) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            if (!isSelf) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldPrimary
                                                )
                                            }
                                            Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { if (it.length <= 500) chatInput = it },
                                placeholder = { Text(stringResource(R.string.squad_send_message)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("squad_chat_input")
                            )
                            Button(
                                onClick = {
                                    if (chatInput.isNotBlank()) {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    }
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("squad_chat_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                            }
                        }
                    }
                }
            }

            else -> {
                // Members List (Max 10) + Dynamic Leadership Rotation
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        DetoxCard(accentColor = AmberWarning.copy(alpha = 0.45f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Dynamic Weekly Leadership",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "At the end of each cycle, the leadership crown automatically shifts to the member with the highest weekly points.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onAdvanceCycle,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("advance_weekly_cycle_button")
                                ) {
                                    Icon(Icons.Filled.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.squad_advance_cycle))
                                }
                            }
                        }
                    }

                    items(members, key = { it.userId }) { member ->
                        val memberIsLeader = member.userId == squad.leaderUid
                        DetoxCard(
                            accentColor = if (memberIsLeader) AmberWarning.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(avatarId = member.avatarId, size = 46.dp, isLeader = memberIsLeader)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = member.username,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (memberIsLeader) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            LeaderCrownPill()
                                        }
                                    }
                                    Text(
                                        text = "Streak: ${member.streakDays}d • Screen today: ${member.todayScreenMinutes}m",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${member.weeklyPoints} wk",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = "${member.points} total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProposeQuestDialog) {
        ProposeQuestDialog(
            members = members,
            onDismiss = { showProposeQuestDialog = false },
            onSubmit = { title, statement, category, scope, targetUid, targetName, pts, dur ->
                onProposeQuest(title, statement, category, scope, targetUid, targetName, pts, dur)
                showProposeQuestDialog = false
            }
        )
    }

    if (showAppealDialog) {
        NewAppealVoteDialog(
            members = members,
            currentUid = profile.userId,
            onDismiss = { showAppealDialog = false },
            onSubmit = { type, title, statement, targetUid, targetName, delta ->
                onCreateAppealVote(type, title, statement, targetUid, targetName, delta)
                showAppealDialog = false
            }
        )
    }
}

@Composable
private fun NoSquadJoinCreateView(
    isBusy: Boolean,
    onCreateSquad: (String) -> Unit,
    onJoinSquad: (String) -> Unit
) {
    var squadName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DetoxCard(accentColor = EmeraldPrimary.copy(alpha = 0.5f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_squad_crest),
                            contentDescription = "Squad Emblem",
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.squad_create_title), style = MaterialTheme.typography.titleLarge)
                            Text("Start as initial Leader (up to 10 members)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedTextField(
                        value = squadName,
                        onValueChange = { if (it.length <= 40) squadName = it },
                        label = { Text("Squad Name") },
                        placeholder = { Text("e.g., Midnight Scholars") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_squad_name_input")
                    )
                    Button(
                        onClick = { onCreateSquad(squadName) },
                        enabled = !isBusy && squadName.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_squad_submit_button")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Squad")
                    }
                }
            }
        }

        item {
            DetoxCard(accentColor = ElectricPurple.copy(alpha = 0.5f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.squad_join_title), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { if (it.length <= 6) inviteCode = it.uppercase() },
                        label = { Text(stringResource(R.string.squad_invite_code)) },
                        placeholder = { Text("6-character code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_squad_code_input")
                    )
                    OutlinedButton(
                        onClick = { onJoinSquad(inviteCode) },
                        enabled = !isBusy && inviteCode.trim().length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("join_squad_submit_button")
                    ) {
                        Text("Join Squad")
                    }
                }
            }
        }
    }
}
