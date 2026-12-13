package com.example.data.remote

import android.content.Context
import com.example.R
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DetoxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Real-time Observers ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeDailyLogs(uid: String): Flow<List<DailyScreenLog>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/daily_logs"
        emitAll(
            db.collection("users").document(uid).collection("daily_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyScreenLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateKey }
                        .takeLast(7)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSquad(squadId: String, uid: String): Flow<Squad?> = flow {
        if (squadId.isBlank() || uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "squads/$squadId"
        emitAll(
            db.collection("squads").document(squadId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val s = snap.toObject(Squad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (s != null && uid in s.memberUids) s else null
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeSquadMembers(squadId: String, uid: String): Flow<List<SquadMember>> = flow {
        if (squadId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "squads/$squadId/members"
        emitAll(
            db.collection("squads").document(squadId).collection("members")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.weeklyPoints }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSquadQuests(squadId: String, uid: String): Flow<List<SquadQuest>> = flow {
        if (squadId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "squads/$squadId/quests"
        emitAll(
            db.collection("squads").document(squadId).collection("quests")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadQuest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "ACTIVE" }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSquadProposals(squadId: String, uid: String): Flow<List<SquadProposal>> = flow {
        if (squadId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "squads/$squadId/proposals"
        emitAll(
            db.collection("squads").document(squadId).collection("proposals")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSquadMessages(squadId: String, uid: String): Flow<List<SquadMessage>> = flow {
        if (squadId.isBlank() || uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "squads/$squadId/messages"
        emitAll(
            db.collection("squads").document(squadId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SquadMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeGlobalLeaderboard(uid: String): Flow<List<LeaderboardSquad>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "leaderboard_squads"
        emitAll(
            db.collection("leaderboard_squads")
                .whereGreaterThanOrEqualTo("memberCount", 1L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardSquad::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- Mutations (Result<T>) ---

    suspend fun saveOnboardingProfile(
        username: String,
        avatarId: String,
        baselineScreenMinutes: Long,
        dailyFocusGoalMinutes: Long,
        primaryGoal: PrimaryGoal
    ): Result<Unit> {
        val cleanName = username.trim().take(30)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Username must be at least 2 characters."))
        }
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val clampedBaseline = baselineScreenMinutes.coerceIn(30L, 960L)
            val clampedFocus = dailyFocusGoalMinutes.coerceIn(10L, 480L)

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "username" to cleanName,
                    "avatarId" to avatarId,
                    "points" to 100L,
                    "weeklyPoints" to 100L,
                    "streakDays" to 1L,
                    "baselineScreenMinutes" to clampedBaseline,
                    "dailyFocusGoalMinutes" to clampedFocus,
                    "primaryGoal" to primaryGoal.name,
                    "todayScreenMinutes" to 0L,
                    "todayDoomscrollMinutes" to 0L,
                    "lastPenaltyDate" to "",
                    "weeklyScreenMinutes" to listOf(clampedBaseline, clampedBaseline, clampedBaseline, clampedBaseline, clampedBaseline, clampedBaseline, 0L),
                    "badges" to listOf("detox_initiate"),
                    "onboardingCompleted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "username" to cleanName,
                        "avatarId" to avatarId,
                        "baselineScreenMinutes" to clampedBaseline,
                        "dailyFocusGoalMinutes" to clampedFocus,
                        "primaryGoal" to primaryGoal.name,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileIdentity(username: String, avatarId: String, squadId: String?): Result<Unit> {
        val cleanName = username.trim().take(30)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Name too short"))
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanName,
                    "avatarId" to avatarId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!squadId.isNullOrBlank()) {
                db.collection("squads").document(squadId).collection("members").document(uid).update(
                    mapOf(
                        "username" to cleanName,
                        "avatarId" to avatarId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncDailyScreenTime(
        profile: UserProfile,
        totalMinutes: Long,
        doomscrollMinutes: Long,
        topApps: List<String>
    ): Result<Boolean> {
        val dateKey = todayDateKey()
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/daily_logs/$dateKey"
            val clampedTotal = totalMinutes.coerceIn(0L, 1440L)
            val clampedDoom = doomscrollMinutes.coerceIn(0L, 1440L)
            val safeApps = topApps.take(5).map { it.take(60) }

            val logRef = db.collection("users").document(uid).collection("daily_logs").document(dateKey)
            val existingLog = logRef.get().await()
            val alreadyPenalized = (existingLog.getBoolean("penalized") == true) ||
                (profile.lastPenaltyDate == dateKey)

            val shouldPenalizeNow = clampedTotal > 120L && !alreadyPenalized
            val penaltyDelta = if (shouldPenalizeNow) -20L else 0L

            if (!existingLog.exists()) {
                logRef.set(
                    mapOf(
                        "dateKey" to dateKey,
                        "userId" to uid,
                        "totalMinutes" to clampedTotal,
                        "doomscrollMinutes" to clampedDoom,
                        "focusMinutes" to 0L,
                        "questsCompleted" to 0L,
                        "penalized" to shouldPenalizeNow,
                        "topApps" to safeApps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                logRef.update(
                    mapOf(
                        "totalMinutes" to clampedTotal,
                        "doomscrollMinutes" to clampedDoom,
                        "penalized" to (alreadyPenalized || shouldPenalizeNow),
                        "topApps" to safeApps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val updatedWeekly = profile.weeklyScreenMinutes.toMutableList()
            while (updatedWeekly.size < 7) updatedWeekly.add(0, profile.baselineScreenMinutes)
            if (updatedWeekly.size > 7) {
                while (updatedWeekly.size > 7) updatedWeekly.removeAt(0)
            }
            updatedWeekly[6] = clampedTotal

            val userUpdates = mutableMapOf<String, Any>(
                "todayScreenMinutes" to clampedTotal,
                "todayDoomscrollMinutes" to clampedDoom,
                "weeklyScreenMinutes" to updatedWeekly,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shouldPenalizeNow) {
                userUpdates["points"] = profile.points + penaltyDelta
                userUpdates["weeklyPoints"] = profile.weeklyPoints + penaltyDelta
                userUpdates["lastPenaltyDate"] = dateKey
            }
            db.collection("users").document(uid).update(userUpdates).await()

            val squadId = profile.squadId
            if (!squadId.isNullOrBlank()) {
                val squadSnap = db.collection("squads").document(squadId).get().await()
                val squad = squadSnap.toObject(Squad::class.java)
                if (squad != null && uid in squad.memberUids) {
                    val memberUpdates = mutableMapOf<String, Any>(
                        "todayScreenMinutes" to clampedTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (shouldPenalizeNow) {
                        memberUpdates["points"] = FieldValue.increment(penaltyDelta)
                        memberUpdates["weeklyPoints"] = FieldValue.increment(penaltyDelta)
                    }
                    db.collection("squads").document(squadId).collection("members").document(uid)
                        .update(memberUpdates).await()

                    if (shouldPenalizeNow) {
                        db.collection("squads").document(squadId).update(
                            mapOf(
                                "totalPoints" to FieldValue.increment(penaltyDelta),
                                "weeklyPoints" to FieldValue.increment(penaltyDelta),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        db.collection("leaderboard_squads").document(squadId).update(
                            mapOf(
                                "totalPoints" to FieldValue.increment(penaltyDelta),
                                "weeklyPoints" to FieldValue.increment(penaltyDelta),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        postSquadSystemMessage(
                            squadId = squadId,
                            senderUid = uid,
                            senderName = profile.username,
                            senderAvatarId = profile.avatarId,
                            text = "${profile.username} exceeded the 2h daily screen limit (${clampedTotal}m). -20 pts auto-deducted.",
                            type = MessageType.PENALTY_LOG,
                            memberUids = squad.memberUids
                        )
                    }
                }
            }
            Result.success(shouldPenalizeNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemberPointsToUserIfNeeded(profile: UserProfile, member: SquadMember): Result<Unit> {
        if (member.points == profile.points && member.weeklyPoints == profile.weeklyPoints) {
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "points" to member.points,
                    "weeklyPoints" to member.weeklyPoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${profile.userId}")
            Result.failure(e)
        }
    }

    suspend fun createSquad(squadName: String, profile: UserProfile): Result<String> {
        val cleanName = squadName.trim().take(40)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Squad name must be at least 2 characters."))
        var path = "squads"
        return try {
            val uid = requireUserId()
            val squadId = "sq_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            path = "squads/$squadId"
            val inviteCode = generateInviteCode()
            val memberUids = listOf(uid)

            val batch = db.batch()
            val squadRef = db.collection("squads").document(squadId)
            batch.set(
                squadRef,
                mapOf(
                    "name" to cleanName,
                    "inviteCode" to inviteCode,
                    "leaderUid" to uid,
                    "memberUids" to memberUids,
                    "memberCount" to 1L,
                    "totalPoints" to profile.points,
                    "weeklyPoints" to profile.weeklyPoints,
                    "cycleNumber" to 1L,
                    "crestId" to "crest_emerald",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("squad_invites").document(inviteCode),
                mapOf(
                    "squadId" to squadId,
                    "squadName" to cleanName,
                    "leaderUid" to uid,
                    "memberCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("leaderboard_squads").document(squadId),
                mapOf(
                    "squadName" to cleanName,
                    "leaderUid" to uid,
                    "memberCount" to 1L,
                    "totalPoints" to profile.points,
                    "weeklyPoints" to profile.weeklyPoints,
                    "cycleNumber" to 1L,
                    "crestId" to "crest_emerald",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            // Create leader member doc and starter quests
            db.collection("squads").document(squadId).collection("members").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "squadId" to squadId,
                    "username" to profile.username,
                    "avatarId" to profile.avatarId,
                    "role" to "leader",
                    "points" to profile.points,
                    "weeklyPoints" to profile.weeklyPoints,
                    "streakDays" to profile.streakDays,
                    "todayScreenMinutes" to profile.todayScreenMinutes,
                    "memberUids" to memberUids,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            seedStarterQuests(squadId, uid, memberUids)

            db.collection("users").document(uid).update(
                mapOf(
                    "squadId" to squadId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            postSquadSystemMessage(
                squadId = squadId,
                senderUid = uid,
                senderName = profile.username,
                senderAvatarId = profile.avatarId,
                text = "${profile.username} founded $cleanName! Invite code: $inviteCode (max 10 members).",
                type = MessageType.LEADERSHIP_SHIFT,
                memberUids = memberUids
            )

            Result.success(squadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedStarterQuests(squadId: String, leaderUid: String, memberUids: List<String>) {
        val starters = listOf(
            Triple("Deep Study Sprint (25m)", "Complete a focused 25-minute study session in the Focus Timer.", QuestCategory.STUDY),
            Triple("Outdoor Walk & Fresh Air", "Take a screen-free 25m outdoor walk.", QuestCategory.OUTDOOR_WALK),
            Triple("Screen-Free Sleep Wind-Down", "Keep screens off 45 minutes before bed.", QuestCategory.SCREEN_FREE_SLEEP)
        )
        starters.forEach { (title, desc, cat) ->
            val qRef = db.collection("squads").document(squadId).collection("quests").document()
            qRef.set(
                mapOf(
                    "squadId" to squadId,
                    "title" to title,
                    "description" to desc,
                    "category" to cat.name,
                    "scope" to QuestScope.COMMON.name,
                    "pointValue" to cat.defaultPoints,
                    "durationMinutes" to cat.defaultDurationMinutes,
                    "createdByUid" to leaderUid,
                    "completedByUids" to emptyList<String>(),
                    "status" to "ACTIVE",
                    "memberUids" to memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun joinSquadByCode(inviteCodeInput: String, profile: UserProfile): Result<String> {
        val code = inviteCodeInput.trim().uppercase(Locale.US)
        if (code.length != 6 || !code.all { it.isLetterOrDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character invite code."))
        }
        var path = "squad_invites/$code"
        return try {
            val uid = requireUserId()
            val inviteSnap = db.collection("squad_invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code $code not found."))
            }
            val squadId = inviteSnap.getString("squadId")
                ?: return Result.failure(IllegalArgumentException("Invalid invite record."))
            path = "squads/$squadId"

            val squadRef = db.collection("squads").document(squadId)
            val updatedMemberUids = db.runTransaction { tx ->
                val snap = tx.get(squadRef)
                val squad = snap.toObject(Squad::class.java)
                    ?: throw IllegalStateException("Squad no longer exists.")
                if (uid in squad.memberUids) {
                    return@runTransaction squad.memberUids
                }
                if (squad.memberCount >= 10L || squad.memberUids.size >= 10) {
                    throw IllegalStateException("Squad is full (max 10 members).")
                }
                val newList = squad.memberUids + uid
                tx.update(
                    squadRef,
                    mapOf(
                        "memberUids" to newList,
                        "memberCount" to newList.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                newList
            }.await()

            // Create self member doc
            db.collection("squads").document(squadId).collection("members").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "squadId" to squadId,
                    "username" to profile.username,
                    "avatarId" to profile.avatarId,
                    "role" to "member",
                    "points" to profile.points,
                    "weeklyPoints" to profile.weeklyPoints,
                    "streakDays" to profile.streakDays,
                    "todayScreenMinutes" to profile.todayScreenMinutes,
                    "memberUids" to updatedMemberUids,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Sync memberUids across squad subcollections and public docs
            syncSquadMemberUidsEverywhere(squadId, code, updatedMemberUids, profile.points, profile.weeklyPoints)

            db.collection("users").document(uid).update(
                mapOf(
                    "squadId" to squadId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            postSquadSystemMessage(
                squadId = squadId,
                senderUid = uid,
                senderName = profile.username,
                senderAvatarId = profile.avatarId,
                text = "${profile.username} joined the Squad!",
                type = MessageType.CHAT,
                memberUids = updatedMemberUids
            )

            Result.success(squadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncSquadMemberUidsEverywhere(
        squadId: String,
        inviteCode: String,
        newMemberUids: List<String>,
        addTotalPoints: Long = 0L,
        addWeeklyPoints: Long = 0L
    ) {
        val squadSnap = db.collection("squads").document(squadId).get().await()
        val squad = squadSnap.toObject(Squad::class.java) ?: return

        if (addTotalPoints != 0L || addWeeklyPoints != 0L) {
            db.collection("squads").document(squadId).update(
                mapOf(
                    "totalPoints" to squad.totalPoints + addTotalPoints,
                    "weeklyPoints" to squad.weeklyPoints + addWeeklyPoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        db.collection("squad_invites").document(inviteCode).update(
            mapOf(
                "memberCount" to newMemberUids.size.toLong(),
                "leaderUid" to squad.leaderUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("leaderboard_squads").document(squadId).update(
            mapOf(
                "memberCount" to newMemberUids.size.toLong(),
                "leaderUid" to squad.leaderUid,
                "totalPoints" to squad.totalPoints + addTotalPoints,
                "weeklyPoints" to squad.weeklyPoints + addWeeklyPoints,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val uid = requireUserId()
        // Update memberUids on members, quests, proposals, messages
        listOf("members", "quests", "proposals", "messages").forEach { sub ->
            val docs = db.collection("squads").document(squadId).collection(sub).get().await()
            docs.documents.forEach { d ->
                val updates = mutableMapOf<String, Any>("memberUids" to newMemberUids)
                if (sub != "messages") {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                }
                if (d.id != uid || sub != "members") {
                    d.reference.update(updates).await()
                }
            }
        }
    }

    suspend fun completeQuest(
        quest: SquadQuest,
        profile: UserProfile,
        proofPhotoUri: String?
    ): Result<Unit> {
        var path = "squads/${quest.squadId}/quests/${quest.id}"
        return try {
            val uid = requireUserId()
            if (uid in quest.completedByUids) {
                return Result.success(Unit)
            }
            val newCompleted = (quest.completedByUids + uid).distinct().take(10)
            val updates = mutableMapOf<String, Any?>(
                "completedByUids" to newCompleted,
                "proofPhotoUri" to proofPhotoUri?.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            db.collection("squads").document(quest.squadId)
                .collection("quests").document(quest.id)
                .update(updates).await()

            awardPoints(profile, quest.pointValue, quest.squadId, quest.memberUids)

            postSquadSystemMessage(
                squadId = quest.squadId,
                senderUid = uid,
                senderName = profile.username,
                senderAvatarId = profile.avatarId,
                text = "${profile.username} completed \"${quest.title}\" (+${quest.pointValue} pts)!",
                type = MessageType.QUEST_COMPLETED,
                memberUids = quest.memberUids
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordFocusSession(
        profile: UserProfile,
        minutes: Long,
        bonusPoints: Long,
        squadMemberUids: List<String>
    ): Result<Unit> {
        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val safePoints = bonusPoints.coerceIn(5L, 100L)
            val dateKey = todayDateKey()
            val logRef = db.collection("users").document(uid).collection("daily_logs").document(dateKey)
            val existing = logRef.get().await()
            if (existing.exists()) {
                logRef.update(
                    mapOf(
                        "focusMinutes" to FieldValue.increment(minutes.coerceIn(1L, 240L)),
                        "questsCompleted" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                logRef.set(
                    mapOf(
                        "dateKey" to dateKey,
                        "userId" to uid,
                        "totalMinutes" to profile.todayScreenMinutes,
                        "doomscrollMinutes" to profile.todayDoomscrollMinutes,
                        "focusMinutes" to minutes.coerceIn(1L, 240L),
                        "questsCompleted" to 1L,
                        "penalized" to (profile.lastPenaltyDate == dateKey),
                        "topApps" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            awardPoints(profile, safePoints, profile.squadId, squadMemberUids)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun awardPoints(
        profile: UserProfile,
        delta: Long,
        squadId: String?,
        memberUids: List<String>
    ) {
        val uid = requireUserId()
        val newBadges = profile.badges.toMutableList()
        val newTotal = profile.points + delta
        if (newTotal >= 200L && "emerald_guardian" !in newBadges && newBadges.size < 20) {
            newBadges.add("emerald_guardian")
        }
        if (newTotal >= 500L && "detox_champion" !in newBadges && newBadges.size < 20) {
            newBadges.add("detox_champion")
        }

        db.collection("users").document(uid).update(
            mapOf(
                "points" to newTotal,
                "weeklyPoints" to profile.weeklyPoints + delta,
                "badges" to newBadges,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (!squadId.isNullOrBlank()) {
            db.collection("squads").document(squadId).collection("members").document(uid).update(
                mapOf(
                    "points" to FieldValue.increment(delta),
                    "weeklyPoints" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("squads").document(squadId).update(
                mapOf(
                    "totalPoints" to FieldValue.increment(delta),
                    "weeklyPoints" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard_squads").document(squadId).update(
                mapOf(
                    "totalPoints" to FieldValue.increment(delta),
                    "weeklyPoints" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun createProposal(
        squad: Squad,
        proposer: UserProfile,
        type: ProposalType,
        title: String,
        statement: String,
        targetUid: String? = null,
        targetName: String? = null,
        pointsDelta: Long = 0L,
        questCategory: QuestCategory? = null,
        questScope: QuestScope? = null,
        questDurationMinutes: Long = 0L
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        val cleanStatement = statement.trim().take(500)
        if (cleanTitle.length < 2 || cleanStatement.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter a title and supporting statement."))
        }
        var path = "squads/${squad.id}/proposals"
        return try {
            val uid = requireUserId()
            val memberCount = squad.memberUids.size.coerceAtLeast(1)
            val requiredMajority = ((memberCount / 2) + 1).toLong()
            val docRef = db.collection("squads").document(squad.id).collection("proposals").document()
            path = docRef.path

            val initialApprove = listOf(uid)
            val initialStatements = listOf("${proposer.username}: $cleanStatement".take(300))

            val payload = mapOf(
                "squadId" to squad.id,
                "type" to type.name,
                "title" to cleanTitle,
                "statement" to cleanStatement,
                "proposerUid" to uid,
                "proposerName" to proposer.username,
                "targetUid" to targetUid,
                "targetName" to targetName,
                "pointsDelta" to pointsDelta.coerceIn(-200L, 200L),
                "questCategory" to questCategory?.name,
                "questScope" to questScope?.name,
                "questDurationMinutes" to questDurationMinutes.coerceIn(0L, 240L),
                "approveUids" to initialApprove,
                "rejectUids" to emptyList<String>(),
                "requiredMajority" to requiredMajority,
                "statements" to initialStatements,
                "status" to ProposalStatus.OPEN.name,
                "executed" to false,
                "memberUids" to squad.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            // If solo squad (memberCount == 1), immediately execute since 1 >= requiredMajority (1)
            if (initialApprove.size >= requiredMajority) {
                val createdSnap = docRef.get().await()
                val created = createdSnap.toObject(SquadProposal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (created != null) {
                    executeProposalIfApproved(squad, created, proposer)
                }
            } else {
                postSquadSystemMessage(
                    squadId = squad.id,
                    senderUid = uid,
                    senderName = proposer.username,
                    senderAvatarId = proposer.avatarId,
                    text = "New vote opened by ${proposer.username}: \"$cleanTitle\" (Requires $requiredMajority/${memberCount} approvals).",
                    type = MessageType.VOTE_RESULT,
                    memberUids = squad.memberUids
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addProposalStatement(
        squadId: String,
        proposal: SquadProposal,
        authorName: String,
        statement: String
    ): Result<Unit> {
        val clean = statement.trim().take(240)
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Statement too short"))
        if (proposal.status != ProposalStatus.OPEN.name) {
            return Result.failure(IllegalStateException("Voting is closed on this proposal."))
        }
        val path = "squads/$squadId/proposals/${proposal.id}"
        return try {
            requireUserId()
            val updatedStatements = (proposal.statements + "$authorName: $clean".take(300)).takeLast(20)
            db.collection("squads").document(squadId).collection("proposals").document(proposal.id)
                .update(
                    mapOf(
                        "statements" to updatedStatements,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun castVote(
        squad: Squad,
        proposal: SquadProposal,
        voterProfile: UserProfile,
        approve: Boolean
    ): Result<Unit> {
        if (proposal.status != ProposalStatus.OPEN.name) {
            return Result.failure(IllegalStateException("Proposal already resolved."))
        }
        val path = "squads/${squad.id}/proposals/${proposal.id}"
        return try {
            val uid = requireUserId()
            val newApprovals = (proposal.approveUids.filter { it != uid } + if (approve) listOf(uid) else emptyList()).distinct()
            val newRejections = (proposal.rejectUids.filter { it != uid } + if (!approve) listOf(uid) else emptyList()).distinct()

            val totalMembers = squad.memberUids.size.coerceAtLeast(1)
            val maxPossibleApprovals = totalMembers - newRejections.size
            val newStatus = when {
                newApprovals.size >= proposal.requiredMajority -> ProposalStatus.APPROVED
                // Strict majority (>50%) is mathematically impossible (including 50-50 ties!)
                maxPossibleApprovals < proposal.requiredMajority -> ProposalStatus.REJECTED
                else -> ProposalStatus.OPEN
            }

            val propRef = db.collection("squads").document(squad.id).collection("proposals").document(proposal.id)
            if (newStatus == ProposalStatus.OPEN) {
                propRef.update(
                    mapOf(
                        "approveUids" to newApprovals,
                        "rejectUids" to newRejections,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (newStatus == ProposalStatus.REJECTED) {
                propRef.update(
                    mapOf(
                        "approveUids" to newApprovals,
                        "rejectUids" to newRejections,
                        "status" to ProposalStatus.REJECTED.name,
                        "executed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                postSquadSystemMessage(
                    squadId = squad.id,
                    senderUid = uid,
                    senderName = voterProfile.username,
                    senderAvatarId = voterProfile.avatarId,
                    text = "Vote DROPPED (no strict >50% majority): \"${proposal.title}\" (${newApprovals.size} Yes / ${newRejections.size} No).",
                    type = MessageType.VOTE_RESULT,
                    memberUids = squad.memberUids
                )
            } else {
                // APPROVED -> mark approved & auto-execute!
                val updatedProposal = proposal.copy(
                    approveUids = newApprovals,
                    rejectUids = newRejections,
                    status = ProposalStatus.APPROVED.name,
                    executed = true
                )
                executeProposalIfApproved(squad, updatedProposal, voterProfile)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun executeProposalIfApproved(
        squad: Squad,
        proposal: SquadProposal,
        actor: UserProfile
    ) {
        val uid = requireUserId()
        val propRef = db.collection("squads").document(squad.id).collection("proposals").document(proposal.id)
        propRef.update(
            mapOf(
                "approveUids" to proposal.approveUids,
                "rejectUids" to proposal.rejectUids,
                "status" to ProposalStatus.APPROVED.name,
                "executed" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val type = enumValues<ProposalType>().firstOrNull { it.name == proposal.type } ?: ProposalType.ADD_QUEST
        when (type) {
            ProposalType.ADD_QUEST -> {
                val questRef = db.collection("squads").document(squad.id).collection("quests").document()
                val questPayload = mapOf(
                    "squadId" to squad.id,
                    "title" to proposal.title.take(80),
                    "description" to proposal.statement.take(240),
                    "category" to (proposal.questCategory ?: QuestCategory.STUDY.name),
                    "scope" to (proposal.questScope ?: QuestScope.COMMON.name),
                    "assignedUid" to proposal.targetUid,
                    "assignedName" to proposal.targetName,
                    "pointValue" to proposal.pointsDelta.coerceIn(5L, 200L),
                    "durationMinutes" to proposal.questDurationMinutes.coerceIn(0L, 240L),
                    "createdByUid" to proposal.proposerUid,
                    "completedByUids" to emptyList<String>(),
                    "status" to "ACTIVE",
                    "memberUids" to squad.memberUids,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                questRef.set(questPayload).await()
            }

            ProposalType.APPEAL_PENALTY, ProposalType.ADJUST_POINTS -> {
                val targetUid = proposal.targetUid ?: proposal.proposerUid
                val delta = if (type == ProposalType.APPEAL_PENALTY) 20L else proposal.pointsDelta
                db.collection("squads").document(squad.id).collection("members").document(targetUid).update(
                    mapOf(
                        "points" to FieldValue.increment(delta),
                        "weeklyPoints" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("squads").document(squad.id).update(
                    mapOf(
                        "totalPoints" to FieldValue.increment(delta),
                        "weeklyPoints" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("leaderboard_squads").document(squad.id).update(
                    mapOf(
                        "totalPoints" to FieldValue.increment(delta),
                        "weeklyPoints" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (targetUid == uid) {
                    db.collection("users").document(uid).update(
                        mapOf(
                            "points" to actor.points + delta,
                            "weeklyPoints" to actor.weeklyPoints + delta,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            ProposalType.REMOVE_MEMBER -> {
                val targetUid = proposal.targetUid ?: return
                if (squad.memberUids.size > 1 && targetUid in squad.memberUids) {
                    val remaining = squad.memberUids.filter { it != targetUid }
                    val newLeader = if (squad.leaderUid == targetUid) remaining.first() else squad.leaderUid
                    db.collection("squads").document(squad.id).update(
                        mapOf(
                            "memberUids" to remaining,
                            "memberCount" to remaining.size.toLong(),
                            "leaderUid" to newLeader,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    db.collection("squads").document(squad.id).collection("members").document(targetUid).delete().await()
                    if (newLeader != squad.leaderUid) {
                        db.collection("squads").document(squad.id).collection("members").document(newLeader).update(
                            mapOf("role" to "leader", "updatedAt" to FieldValue.serverTimestamp())
                        ).await()
                    }
                    syncSquadMemberUidsEverywhere(squad.id, squad.inviteCode, remaining)
                }
            }
        }

        postSquadSystemMessage(
            squadId = squad.id,
            senderUid = uid,
            senderName = actor.username,
            senderAvatarId = actor.avatarId,
            text = "Vote APPROVED & auto-executed: \"${proposal.title}\" (${proposal.approveUids.size}/${squad.memberUids.size} approved).",
            type = MessageType.VOTE_RESULT,
            memberUids = squad.memberUids
        )
    }

    suspend fun evaluateWeeklyCycle(squad: Squad, members: List<SquadMember>, actor: UserProfile): Result<String> {
        if (members.isEmpty()) return Result.failure(IllegalStateException("No squad members"))
        val path = "squads/${squad.id}"
        return try {
            val uid = requireUserId()
            val topMember = members.maxByOrNull { it.weeklyPoints } ?: members.first()
            val newCycle = squad.cycleNumber + 1L

            db.collection("squads").document(squad.id).update(
                mapOf(
                    "leaderUid" to topMember.userId,
                    "weeklyPoints" to 0L,
                    "cycleNumber" to newCycle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("leaderboard_squads").document(squad.id).update(
                mapOf(
                    "leaderUid" to topMember.userId,
                    "weeklyPoints" to 0L,
                    "cycleNumber" to newCycle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("squad_invites").document(squad.inviteCode).update(
                mapOf(
                    "leaderUid" to topMember.userId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            members.forEach { m ->
                val newRole = if (m.userId == topMember.userId) "leader" else "member"
                db.collection("squads").document(squad.id).collection("members").document(m.userId).update(
                    mapOf(
                        "role" to newRole,
                        "weeklyPoints" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            postSquadSystemMessage(
                squadId = squad.id,
                senderUid = uid,
                senderName = actor.username,
                senderAvatarId = actor.avatarId,
                text = "Cycle #$newCycle started! Crown shifted to ${topMember.username} (${topMember.weeklyPoints} pts last cycle).",
                type = MessageType.LEADERSHIP_SHIFT,
                memberUids = squad.memberUids
            )
            Result.success(topMember.username)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        squad: Squad,
        sender: UserProfile,
        text: String
    ): Result<Unit> {
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "squads/${squad.id}/messages"
        return try {
            val uid = requireUserId()
            postSquadSystemMessage(
                squadId = squad.id,
                senderUid = uid,
                senderName = sender.username,
                senderAvatarId = sender.avatarId,
                text = clean,
                type = MessageType.CHAT,
                memberUids = squad.memberUids
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun postSquadSystemMessage(
        squadId: String,
        senderUid: String,
        senderName: String,
        senderAvatarId: String,
        text: String,
        type: MessageType,
        memberUids: List<String>
    ) {
        db.collection("squads").document(squadId).collection("messages").document().set(
            mapOf(
                "squadId" to squadId,
                "senderUid" to senderUid,
                "senderName" to senderName.take(40),
                "senderAvatarId" to senderAvatarId.take(40),
                "text" to text.take(500),
                "messageType" to type.name,
                "memberUids" to memberUids,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }
}
