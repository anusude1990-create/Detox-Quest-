package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode {
    DARK, LIGHT, SYSTEM
}

enum class PrimaryGoal(val label: String) {
    STUDY("Study & Deep Work"),
    FITNESS("Fitness & Movement"),
    MINDFULNESS("Mindfulness & Calm"),
    SLEEP("Screen-Free Sleep")
}

enum class QuestCategory(val label: String, val defaultPoints: Long, val defaultDurationMinutes: Long) {
    STUDY("Studying", 30L, 45L),
    EXERCISE("Exercising", 35L, 30L),
    READING("Reading", 25L, 30L),
    MEDITATION("Meditation", 20L, 15L),
    OUTDOOR_WALK("Outdoor Walk", 25L, 25L),
    SCREEN_FREE_SLEEP("Screen-Free Sleep", 40L, 0L)
}

enum class QuestScope(val label: String) {
    COMMON("Common (Whole Squad)"),
    INDIVIDUAL("Individual Member")
}

enum class ProposalType(val label: String) {
    ADD_QUEST("Add Quest"),
    APPEAL_PENALTY("Appeal 2h Penalty"),
    REMOVE_MEMBER("Remove Member"),
    ADJUST_POINTS("Adjust Points")
}

enum class ProposalStatus {
    OPEN, APPROVED, REJECTED
}

enum class MessageType {
    CHAT, PENALTY_LOG, VOTE_RESULT, LEADERSHIP_SHIFT, QUEST_COMPLETED
}

data class AvatarOption(
    val id: String,
    val label: String,
    val badgeTag: String
)

val AVATAR_OPTIONS = listOf(
    AvatarOption("emerald_fox", "Emerald Fox", "FOX"),
    AvatarOption("purple_owl", "Purple Owl", "OWL"),
    AvatarOption("cyber_monk", "Cyber Monk", "ZEN"),
    AvatarOption("zen_wolf", "Zen Wolf", "WLF"),
    AvatarOption("neon_hawk", "Neon Hawk", "HWK"),
    AvatarOption("star_panda", "Star Panda", "PND")
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val avatarId: String = "emerald_fox",
    val squadId: String? = null,
    val points: Long = 100L,
    val weeklyPoints: Long = 100L,
    val streakDays: Long = 1L,
    val baselineScreenMinutes: Long = 240L,
    val dailyFocusGoalMinutes: Long = 60L,
    val primaryGoal: String = PrimaryGoal.STUDY.name,
    val todayScreenMinutes: Long = 0L,
    val todayDoomscrollMinutes: Long = 0L,
    val lastPenaltyDate: String = "",
    val weeklyScreenMinutes: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    val badges: List<String> = listOf("detox_initiate"),
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyScreenLog(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val userId: String = "",
    val totalMinutes: Long = 0L,
    val doomscrollMinutes: Long = 0L,
    val focusMinutes: Long = 0L,
    val questsCompleted: Long = 0L,
    val penalized: Boolean = false,
    val topApps: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Squad(
    @DocumentId val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val leaderUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val cycleNumber: Long = 1L,
    val crestId: String = "crest_emerald",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadInvite(
    @DocumentId val inviteCode: String = "",
    val squadId: String = "",
    val squadName: String = "",
    val leaderUid: String = "",
    val memberCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardSquad(
    @DocumentId val id: String = "",
    val squadName: String = "",
    val leaderUid: String = "",
    val memberCount: Long = 1L,
    val totalPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val cycleNumber: Long = 1L,
    val crestId: String = "crest_emerald",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val squadId: String = "",
    val username: String = "",
    val avatarId: String = "emerald_fox",
    val role: String = "member",
    val points: Long = 100L,
    val weeklyPoints: Long = 100L,
    val streakDays: Long = 1L,
    val todayScreenMinutes: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadQuest(
    @DocumentId val id: String = "",
    val squadId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = QuestCategory.STUDY.name,
    val scope: String = QuestScope.COMMON.name,
    val assignedUid: String? = null,
    val assignedName: String? = null,
    val pointValue: Long = 25L,
    val durationMinutes: Long = 30L,
    val createdByUid: String = "",
    val completedByUids: List<String> = emptyList(),
    val proofPhotoUri: String? = null,
    val status: String = "ACTIVE",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadProposal(
    @DocumentId val id: String = "",
    val squadId: String = "",
    val type: String = ProposalType.ADD_QUEST.name,
    val title: String = "",
    val statement: String = "",
    val proposerUid: String = "",
    val proposerName: String = "",
    val targetUid: String? = null,
    val targetName: String? = null,
    val pointsDelta: Long = 0L,
    val questCategory: String? = null,
    val questScope: String? = null,
    val questDurationMinutes: Long = 0L,
    val approveUids: List<String> = emptyList(),
    val rejectUids: List<String> = emptyList(),
    val requiredMajority: Long = 1L,
    val statements: List<String> = emptyList(),
    val status: String = ProposalStatus.OPEN.name,
    val executed: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SquadMessage(
    @DocumentId val id: String = "",
    val squadId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarId: String = "emerald_fox",
    val text: String = "",
    val messageType: String = MessageType.CHAT.name,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)
