package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DailyScreenLog
import com.example.data.model.LeaderboardSquad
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
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.DetoxRepository
import com.example.system.NotificationHelper
import com.example.system.TodayScreenStats
import com.example.system.UsageStatsHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FocusTimerState(
    val selectedMinutes: Int = 25,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val running: Boolean = false,
    val completedBannerPoints: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class DetoxViewModel(
    private val repository: DetoxRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiStateFlow("Failed to load user profile")

    val dailyLogs: StateFlow<List<DailyScreenLog>> = repository.observeDailyLogs(currentUserId)
        .catch { error -> unwrapOrThrow(error, "daily logs"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val activeSquadIdFlow: Flow<String?> = profileState
        .map { state -> (state as? UiState.Success)?.data?.squadId }
        .distinctUntilChanged()

    val squadState: StateFlow<Squad?> = activeSquadIdFlow
        .flatMapLatest { sqId ->
            if (sqId.isNullOrBlank()) flowOf(null)
            else repository.observeSquad(sqId, currentUserId)
        }
        .catch { error -> unwrapOrThrow(error, "squad"); emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val membersState: StateFlow<List<SquadMember>> = activeSquadIdFlow
        .flatMapLatest { sqId ->
            if (sqId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSquadMembers(sqId, currentUserId)
        }
        .catch { error -> unwrapOrThrow(error, "members"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val questsState: StateFlow<List<SquadQuest>> = activeSquadIdFlow
        .flatMapLatest { sqId ->
            if (sqId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSquadQuests(sqId, currentUserId)
        }
        .catch { error -> unwrapOrThrow(error, "quests"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val proposalsState: StateFlow<List<SquadProposal>> = activeSquadIdFlow
        .flatMapLatest { sqId ->
            if (sqId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSquadProposals(sqId, currentUserId)
        }
        .catch { error -> unwrapOrThrow(error, "proposals"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val messagesState: StateFlow<List<SquadMessage>> = activeSquadIdFlow
        .flatMapLatest { sqId ->
            if (sqId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSquadMessages(sqId, currentUserId)
        }
        .catch { error -> unwrapOrThrow(error, "messages"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val globalLeaderboardState: StateFlow<List<LeaderboardSquad>> = repository.observeGlobalLeaderboard(currentUserId)
        .catch { error -> unwrapOrThrow(error, "global leaderboard"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _todayStats = MutableStateFlow(TodayScreenStats(false, 0L, 0L, emptyList()))
    val todayStats: StateFlow<TodayScreenStats> = _todayStats.asStateFlow()

    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private var timerJob: Job? = null
    private val notifiedProposalIds = mutableSetOf<String>()
    private var doomscrollNotifiedSession = false

    init {
        // Sync member points if an external squad vote modified member doc
        viewModelScope.launch {
            membersState.collect { members ->
                val profile = (profileState.value as? UiState.Success)?.data ?: return@collect
                val selfMember = members.firstOrNull { it.userId == currentUserId } ?: return@collect
                if (selfMember.points != profile.points || selfMember.weeklyPoints != profile.weeklyPoints) {
                    repository.syncMemberPointsToUserIfNeeded(profile, selfMember)
                }
            }
        }
    }

    fun monitorNotifications(context: Context) {
        viewModelScope.launch {
            proposalsState.collect { proposals ->
                val prefs = preferences.value
                if (!prefs.voteAlertsEnabled) return@collect
                val openOnes = proposals.filter {
                    it.status == ProposalStatus.OPEN.name &&
                        currentUserId !in it.approveUids &&
                        currentUserId !in it.rejectUids
                }
                openOnes.forEach { prop ->
                    if (notifiedProposalIds.add(prop.id)) {
                        NotificationHelper.showNotification(
                            context = context,
                            channelId = NotificationHelper.CHANNEL_VOTES,
                            notificationId = prop.id.hashCode(),
                            title = "Squad Vote Needed",
                            body = "${prop.proposerName}: ${prop.title}"
                        )
                    }
                }
            }
        }
    }

    fun refreshUsageStats(context: Context) {
        val stats = UsageStatsHelper.queryTodayScreenStats(context)
        _todayStats.value = stats
        if (!stats.hasPermission) return

        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val prefs = preferences.value

        if (prefs.doomscrollAlertsEnabled && !doomscrollNotifiedSession &&
            (stats.doomscrollMinutes >= 45L || stats.totalMinutes > 120L)
        ) {
            doomscrollNotifiedSession = true
            NotificationHelper.showNotification(
                context = context,
                channelId = NotificationHelper.CHANNEL_ALERTS,
                notificationId = 2002,
                title = if (stats.totalMinutes > 120L) "2h Limit Exceeded (-20 pts)" else "Doomscrolling Alert",
                body = "Screen time today: ${stats.totalMinutes}m (${stats.doomscrollMinutes}m on social/entertainment)."
            )
        }

        viewModelScope.launch {
            val topAppStrings = stats.topApps.map { "${it.appName}: ${it.minutes}m" }
            val result = repository.syncDailyScreenTime(
                profile = profile,
                totalMinutes = stats.totalMinutes,
                doomscrollMinutes = stats.doomscrollMinutes,
                topApps = topAppStrings
            )
            result.onSuccess { penalizedNow ->
                if (penalizedNow) {
                    _toastMessages.tryEmit("2h daily limit exceeded! -20 pts deducted and logged to Squad.")
                }
            }
        }
    }

    fun saveOnboarding(
        username: String,
        avatarId: String,
        baselineMinutes: Long,
        focusGoalMinutes: Long,
        primaryGoal: PrimaryGoal
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.saveOnboardingProfile(
                username = username,
                avatarId = avatarId,
                baselineScreenMinutes = baselineMinutes,
                dailyFocusGoalMinutes = focusGoalMinutes,
                primaryGoal = primaryGoal
            )
            _actionBusy.value = false
            res.onFailure { _toastMessages.tryEmit(it.message ?: "Failed to save profile") }
        }
    }

    fun updateIdentity(username: String, avatarId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.updateProfileIdentity(username, avatarId, profile.squadId)
            _actionBusy.value = false
            res.onSuccess { _toastMessages.tryEmit("Profile updated") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Failed to update profile") }
        }
    }

    fun createSquad(name: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.createSquad(name, profile)
            _actionBusy.value = false
            res.onSuccess { _toastMessages.tryEmit("Squad created! You are the initial Leader.") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Failed to create squad") }
        }
    }

    fun joinSquad(inviteCode: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.joinSquadByCode(inviteCode, profile)
            _actionBusy.value = false
            res.onSuccess { _toastMessages.tryEmit("Joined squad!") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Could not join squad") }
        }
    }

    fun completeQuest(quest: SquadQuest, proofPhotoUri: String? = null) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.completeQuest(quest, profile, proofPhotoUri)
            _actionBusy.value = false
            res.onSuccess { _toastMessages.tryEmit("Quest completed! +${quest.pointValue} pts") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Could not complete quest") }
        }
    }

    fun submitProposal(
        type: ProposalType,
        title: String,
        statement: String,
        targetUid: String? = null,
        targetName: String? = null,
        pointsDelta: Long = 0L,
        questCategory: QuestCategory? = null,
        questScope: QuestScope? = null,
        questDurationMinutes: Long = 0L
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.createProposal(
                squad = squad,
                proposer = profile,
                type = type,
                title = title,
                statement = statement,
                targetUid = targetUid,
                targetName = targetName,
                pointsDelta = pointsDelta,
                questCategory = questCategory,
                questScope = questScope,
                questDurationMinutes = questDurationMinutes
            )
            _actionBusy.value = false
            res.onSuccess { _toastMessages.tryEmit("Proposal submitted to Squad!") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Failed to submit proposal") }
        }
    }

    fun submitEducationalAppeal(statement: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value
        if (squad == null) {
            _toastMessages.tryEmit("Join or create a Squad to submit a majority appeal vote.")
            return
        }
        submitProposal(
            type = ProposalType.APPEAL_PENALTY,
            title = "Educational Use Appeal (+20 pts)",
            statement = statement,
            targetUid = profile.userId,
            targetName = profile.username,
            pointsDelta = 20L
        )
    }

    fun addStatement(proposal: SquadProposal, statement: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value ?: return
        viewModelScope.launch {
            val res = repository.addProposalStatement(squad.id, proposal, profile.username, statement)
            res.onFailure { _toastMessages.tryEmit(it.message ?: "Failed to add statement") }
        }
    }

    fun voteOnProposal(proposal: SquadProposal, approve: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value ?: return
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.castVote(squad, proposal, profile, approve)
            _actionBusy.value = false
            res.onFailure { _toastMessages.tryEmit(it.message ?: "Failed to cast vote") }
        }
    }

    fun advanceWeeklyCycle() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value ?: return
        val members = membersState.value
        viewModelScope.launch {
            _actionBusy.value = true
            val res = repository.evaluateWeeklyCycle(squad, members, profile)
            _actionBusy.value = false
            res.onSuccess { newLeader -> _toastMessages.tryEmit("New cycle started! Leader: $newLeader") }
                .onFailure { _toastMessages.tryEmit(it.message ?: "Failed to evaluate cycle") }
        }
    }

    fun sendChat(text: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val squad = squadState.value ?: return
        viewModelScope.launch {
            val res = repository.sendChatMessage(squad, profile, text)
            res.onFailure { _toastMessages.tryEmit(it.message ?: "Message failed") }
        }
    }

    // --- Focus Timer ---

    fun selectFocusDuration(minutes: Int) {
        if (_focusTimer.value.running) return
        _focusTimer.value = FocusTimerState(
            selectedMinutes = minutes,
            totalSeconds = minutes * 60,
            remainingSeconds = minutes * 60,
            running = false,
            completedBannerPoints = null
        )
    }

    fun toggleFocusTimer() {
        val cur = _focusTimer.value
        if (cur.running) {
            timerJob?.cancel()
            _focusTimer.value = cur.copy(running = false)
        } else {
            _focusTimer.value = cur.copy(running = true, completedBannerPoints = null)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_focusTimer.value.running && _focusTimer.value.remainingSeconds > 0) {
                    delay(1000L)
                    val next = _focusTimer.value.remainingSeconds - 1
                    _focusTimer.value = _focusTimer.value.copy(remainingSeconds = next)
                    if (next <= 0) {
                        completeFocusSessionInternal()
                        break
                    }
                }
            }
        }
    }

    fun completeFocusNow() {
        timerJob?.cancel()
        viewModelScope.launch {
            completeFocusSessionInternal()
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        val mins = _focusTimer.value.selectedMinutes
        _focusTimer.value = FocusTimerState(
            selectedMinutes = mins,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            running = false,
            completedBannerPoints = null
        )
    }

    private suspend fun completeFocusSessionInternal() {
        val cur = _focusTimer.value
        val elapsedMins = ((cur.totalSeconds - cur.remainingSeconds) / 60).coerceAtLeast(1)
        val bonusPoints = (elapsedMins / 5L * 5L).coerceIn(10L, 60L)
        val profile = (profileState.value as? UiState.Success)?.data
        val memberUids = squadState.value?.memberUids ?: emptyList()

        _focusTimer.value = FocusTimerState(
            selectedMinutes = cur.selectedMinutes,
            totalSeconds = cur.totalSeconds,
            remainingSeconds = cur.totalSeconds,
            running = false,
            completedBannerPoints = bonusPoints
        )

        if (profile != null) {
            repository.recordFocusSession(profile, elapsedMins.toLong(), bonusPoints, memberUids)
            _toastMessages.tryEmit("Focus session complete! +$bonusPoints bonus pts awarded.")
        }
    }

    // --- Preferences ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setBiometricEnabled(enabled) }
    }

    fun setDailyReminder(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            prefsRepository.setDailyReminder(enabled, hour, minute)
            NotificationHelper.scheduleDailyReminder(context, enabled, hour, minute)
        }
    }

    fun setVoteAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setVoteAlertsEnabled(enabled) }
    }

    fun setDoomscrollAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDoomscrollAlertsEnabled(enabled) }
    }

    fun setLanguageTag(tag: String) {
        viewModelScope.launch { prefsRepository.setLanguageTag(tag) }
    }

    // --- Helpers ---

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("DetoxVM", fallbackMessage, root)
                emit(UiState.Error(root.message ?: fallbackMessage))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapOrThrow(error: Throwable, label: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w("DetoxVM", "Error observing $label", firestoreError ?: error)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
