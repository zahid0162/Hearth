package com.example.data

import android.content.Context
import com.example.R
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class HearthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Hearth.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        op: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        if (userId.isBlank()) return flowOf(null)
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(userId, OperationType.GET, path)
    }

    fun observeMyFamilies(userId: String): Flow<List<FamilyHub>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val path = "families"
        return db.collection("families")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyHub::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeFamily(familyId: String, userId: String): Flow<FamilyHub?> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(null)
        val path = "families/$familyId"
        return db.collection("families").document(familyId)
            .snapshots()
            .map { snap ->
                snap.toObject(FamilyHub::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logFirestoreErrors(userId, OperationType.GET, path)
    }

    fun observeMembers(familyId: String, userId: String): Flow<List<FamilyMember>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/members"
        return db.collection("families").document(familyId).collection("members")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.embers }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeQuests(familyId: String, userId: String): Flow<List<DailyQuest>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/quests"
        return db.collection("families").document(familyId).collection("quests")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DailyQuest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<DailyQuest> { QuestStatus.fromRaw(it.status) == QuestStatus.COMPLETED }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeMemories(familyId: String, userId: String): Flow<List<MemoryNote>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/memories"
        return db.collection("families").document(familyId).collection("memories")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MemoryNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeWheelOptions(familyId: String, userId: String): Flow<List<WheelOption>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/wheelOptions"
        return db.collection("families").document(familyId).collection("wheelOptions")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WheelOption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeRewards(familyId: String, userId: String): Flow<List<FamilyReward>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/rewards"
        return db.collection("families").document(familyId).collection("rewards")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyReward::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.costEmbers }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    fun observeShoutouts(familyId: String, userId: String): Flow<List<FamilyShoutout>> {
        if (familyId.isBlank() || userId.isBlank()) return flowOf(emptyList())
        val path = "families/$familyId/shoutouts"
        return db.collection("families").document(familyId).collection("shoutouts")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FamilyShoutout::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(userId, OperationType.LIST, path)
    }

    suspend fun ensureUserProfile(defaultName: String): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    return Result.success(existing)
                }
            }
            val cleanName = defaultName.trim().ifBlank { "Family Member" }.take(60)
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "avatarColor" to HearthColorToken.TERRACOTTA.name,
                "totalEmbers" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = cleanName,
                    avatarColor = HearthColorToken.TERRACOTTA.name,
                    totalEmbers = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createFamilyHub(
        familyName: String,
        memberName: String,
        role: FamilyRole,
        avatarColor: HearthColorToken
    ): Result<String> {
        var path = "families"
        return try {
            val uid = requireUserId()
            val cleanFamily = familyName.trim().take(60)
            val cleanMember = memberName.trim().take(60)
            require(cleanFamily.isNotEmpty()) { "Please enter a family name." }
            require(cleanMember.isNotEmpty()) { "Please enter your display name." }

            ensureUserProfile(cleanMember).getOrThrow()

            val code = generateUniqueInviteCode()
            val familyRef = db.collection("families").document(code)
            path = familyRef.path

            val familyPayload = mapOf(
                "name" to cleanFamily,
                "inviteCode" to code,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "hearthStreak" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            familyRef.set(familyPayload).await()

            val memberRef = familyRef.collection("members").document(uid)
            path = memberRef.path
            memberRef.set(
                mapOf(
                    "uid" to uid,
                    "displayName" to cleanMember,
                    "roleLabel" to role.label,
                    "avatarColor" to avatarColor.name,
                    "embers" to 50L,
                    "moodTag" to MoodTag.SUNNY.name,
                    "moodNote" to "Lit our family Hearth!",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanMember,
                    "avatarColor" to avatarColor.name,
                    "activeFamilyId" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            seedStarterContent(familyRef.id, uid, cleanMember, avatarColor)
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyByCode(
        rawCode: String,
        memberName: String,
        role: FamilyRole,
        avatarColor: HearthColorToken
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        var path = "families/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..16 && code.all { it.isLetterOrDigit() }) {
                "Invite codes are 4-16 letters or numbers."
            }
            val cleanMember = memberName.trim().take(60)
            require(cleanMember.isNotEmpty()) { "Please enter your display name." }

            ensureUserProfile(cleanMember).getOrThrow()

            val familyRef = db.collection("families").document(code)
            path = familyRef.path
            val familySnap = familyRef.get().await()
            if (!familySnap.exists()) {
                return Result.failure(IllegalArgumentException("No family Hearth found with code $code."))
            }
            val family = familySnap.toObject(FamilyHub::class.java)
                ?: return Result.failure(IllegalStateException("Unable to read family hub."))

            val updatedMembers = if (uid in family.memberUids) {
                family.memberUids
            } else {
                require(family.memberUids.size < 12) { "This family Hearth already has 12 members." }
                val next = family.memberUids + uid
                familyRef.update(
                    mapOf(
                        "memberUids" to next,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                next
            }

            val memberRef = familyRef.collection("members").document(uid)
            path = memberRef.path
            val existingMember = memberRef.get().await()
            if (!existingMember.exists()) {
                memberRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to cleanMember,
                        "roleLabel" to role.label,
                        "avatarColor" to avatarColor.name,
                        "embers" to 50L,
                        "moodTag" to MoodTag.SUNNY.name,
                        "moodNote" to "Joined the Hearth!",
                        "memberUids" to updatedMembers,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                memberRef.update(
                    mapOf(
                        "displayName" to cleanMember,
                        "roleLabel" to role.label,
                        "avatarColor" to avatarColor.name,
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanMember,
                    "avatarColor" to avatarColor.name,
                    "activeFamilyId" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchActiveFamily(familyId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(familyId.isNotBlank()) { "Family ID cannot be blank." }
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "activeFamilyId" to familyId,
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

    suspend fun updateMyMood(
        familyId: String,
        moodTag: MoodTag,
        moodNote: String
    ): Result<Unit> {
        var path = "families/$familyId/members"
        return try {
            val uid = requireUserId()
            val cleanNote = moodNote.trim().take(80)
            val memberRef = db.collection("families").document(familyId).collection("members").document(uid)
            path = memberRef.path
            memberRef.update(
                mapOf(
                    "moodTag" to moodTag.name,
                    "moodNote" to cleanNote,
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

    suspend fun sendShoutout(
        familyId: String,
        fromName: String,
        fromColor: HearthColorToken,
        toMember: FamilyMember,
        message: String,
        bonusEmbers: Long,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "families/$familyId/shoutouts"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim().take(200)
            require(cleanMessage.isNotEmpty()) { "Write a quick shoutout message first." }
            val clampedBonus = bonusEmbers.coerceIn(5L, 50L)

            val docRef = db.collection("families").document(familyId).collection("shoutouts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to fromName.trim().ifBlank { "Family Member" }.take(60),
                    "fromColor" to fromColor.name,
                    "toUid" to toMember.uid,
                    "toName" to toMember.displayName.take(60),
                    "message" to cleanMessage,
                    "bonusEmbers" to clampedBonus,
                    "memberUids" to memberUids.ifEmpty { listOf(uid) }.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val targetMemberRef = db.collection("families").document(familyId)
                .collection("members").document(toMember.uid)
            path = targetMemberRef.path
            targetMemberRef.update(
                mapOf(
                    "embers" to FieldValue.increment(clampedBonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoutout(familyId: String, shoutoutId: String): Result<Unit> {
        val path = "families/$familyId/shoutouts/$shoutoutId"
        return try {
            requireUserId()
            require(shoutoutId.isNotBlank()) { "Shoutout ID missing." }
            db.collection("families").document(familyId).collection("shoutouts").document(shoutoutId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addReward(
        familyId: String,
        title: String,
        description: String,
        costEmbers: Long,
        iconTag: RewardIconTag,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "families/$familyId/rewards"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Reward title cannot be empty." }
            val cleanDesc = description.trim().take(140)
            val clampedCost = costEmbers.coerceIn(10L, 1000L)
            val docRef = db.collection("families").document(familyId).collection("rewards").document()
            path = docRef.path

            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "costEmbers" to clampedCost,
                    "iconTag" to iconTag.name,
                    "redeemedCount" to 0L,
                    "createdByUid" to uid,
                    "memberUids" to memberUids.ifEmpty { listOf(uid) }.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemReward(
        familyId: String,
        reward: FamilyReward,
        member: FamilyMember
    ): Result<Unit> {
        var path = "families/$familyId/rewards/${reward.id}"
        return try {
            val uid = requireUserId()
            require(reward.id.isNotBlank()) { "Reward ID missing." }
            require(member.embers >= reward.costEmbers) {
                "Need ${reward.costEmbers - member.embers} more Embers to claim this treat!"
            }

            val rewardRef = db.collection("families").document(familyId).collection("rewards").document(reward.id)
            path = rewardRef.path
            rewardRef.update(
                mapOf(
                    "redeemedCount" to FieldValue.increment(1L),
                    "lastRedeemedByName" to member.displayName.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val memberRef = db.collection("families").document(familyId).collection("members").document(uid)
            path = memberRef.path
            memberRef.update(
                mapOf(
                    "embers" to FieldValue.increment(-reward.costEmbers),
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

    suspend fun deleteReward(familyId: String, rewardId: String): Result<Unit> {
        val path = "families/$familyId/rewards/$rewardId"
        return try {
            requireUserId()
            require(rewardId.isNotBlank()) { "Reward ID missing." }
            db.collection("families").document(familyId).collection("rewards").document(rewardId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addQuest(
        familyId: String,
        title: String,
        category: QuestCategory,
        rewardEmbers: Long,
        assignedToName: String,
        assignedToUid: String?,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "families/$familyId/quests"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Quest title cannot be empty." }
            val clampedEmbers = rewardEmbers.coerceIn(5L, 200L)
            val cleanAssignee = assignedToName.trim().ifBlank { "Anyone" }.take(60)
            val docRef = db.collection("families").document(familyId).collection("quests").document()
            path = docRef.path

            val payload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "category" to category.name,
                "rewardEmbers" to clampedEmbers,
                "assignedToName" to cleanAssignee,
                "status" to QuestStatus.OPEN.name,
                "createdByUid" to uid,
                "memberUids" to memberUids.ifEmpty { listOf(uid) }.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            assignedToUid?.takeIf { it.isNotBlank() }?.let { payload["assignedToUid"] = it }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeQuest(
        familyId: String,
        quest: DailyQuest,
        completerName: String
    ): Result<Unit> {
        var path = "families/$familyId/quests/${quest.id}"
        return try {
            val uid = requireUserId()
            require(quest.id.isNotBlank()) { "Quest ID missing." }
            require(QuestStatus.fromRaw(quest.status) == QuestStatus.OPEN) {
                "Quest is already completed."
            }
            val cleanName = completerName.trim().ifBlank { "Family Member" }.take(60)

            val questRef = db.collection("families").document(familyId).collection("quests").document(quest.id)
            path = questRef.path
            questRef.update(
                mapOf(
                    "status" to QuestStatus.COMPLETED.name,
                    "completedByUid" to uid,
                    "completedByName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val memberRef = db.collection("families").document(familyId).collection("members").document(uid)
            path = memberRef.path
            memberRef.update(
                mapOf(
                    "embers" to FieldValue.increment(quest.rewardEmbers),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "totalEmbers" to FieldValue.increment(quest.rewardEmbers),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val familyRef = db.collection("families").document(familyId)
            path = familyRef.path
            familyRef.update(
                mapOf(
                    "hearthStreak" to FieldValue.increment(1L),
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

    suspend fun deleteQuest(familyId: String, questId: String): Result<Unit> {
        val path = "families/$familyId/quests/$questId"
        return try {
            requireUserId()
            require(questId.isNotBlank()) { "Quest ID cannot be blank." }
            db.collection("families").document(familyId).collection("quests").document(questId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemory(
        familyId: String,
        message: String,
        tag: MemoryTag,
        authorName: String,
        authorColor: HearthColorToken,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "families/$familyId/memories"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim().take(500)
            require(cleanMessage.isNotEmpty()) { "Write a short memory or gratitude note first." }
            val cleanAuthor = authorName.trim().ifBlank { "Family Member" }.take(60)
            val docRef = db.collection("families").document(familyId).collection("memories").document()
            path = docRef.path

            val payload = mapOf(
                "message" to cleanMessage,
                "authorUid" to uid,
                "authorName" to cleanAuthor,
                "authorColor" to authorColor.name,
                "tag" to tag.name,
                "heartsCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "memberUids" to memberUids.ifEmpty { listOf(uid) }.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryHeart(familyId: String, note: MemoryNote): Result<Unit> {
        val path = "families/$familyId/memories/${note.id}"
        return try {
            val uid = requireUserId()
            require(note.id.isNotBlank()) { "Memory ID missing." }
            val nextLiked = if (uid in note.likedByUids) {
                note.likedByUids - uid
            } else {
                (note.likedByUids + uid).distinct().take(12)
            }
            db.collection("families").document(familyId).collection("memories").document(note.id)
                .update(
                    mapOf(
                        "heartsCount" to nextLiked.size.toLong(),
                        "likedByUids" to nextLiked,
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

    suspend fun deleteMemory(familyId: String, memoryId: String): Result<Unit> {
        val path = "families/$familyId/memories/$memoryId"
        return try {
            requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID missing." }
            db.collection("families").document(familyId).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addWheelOption(
        familyId: String,
        wheelType: WheelType,
        title: String,
        subtitle: String,
        colorToken: HearthColorToken,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "families/$familyId/wheelOptions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Slice title cannot be empty." }
            val cleanSubtitle = subtitle.trim().take(120)
            val docRef = db.collection("families").document(familyId).collection("wheelOptions").document()
            path = docRef.path

            val payload = mapOf(
                "wheelType" to wheelType.name,
                "title" to cleanTitle,
                "subtitle" to cleanSubtitle,
                "colorToken" to colorToken.name,
                "createdByUid" to uid,
                "winCount" to 0L,
                "memberUids" to memberUids.ifEmpty { listOf(uid) }.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordWheelWin(
        familyId: String,
        option: WheelOption
    ): Result<Unit> {
        var path = "families/$familyId/wheelOptions/${option.id}"
        return try {
            requireUserId()
            require(option.id.isNotBlank()) { "Option ID missing." }
            db.collection("families").document(familyId).collection("wheelOptions").document(option.id)
                .update(
                    mapOf(
                        "winCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val familyRef = db.collection("families").document(familyId)
            path = familyRef.path
            familyRef.update(
                mapOf(
                    "pinnedPickTitle" to option.title.take(80),
                    "pinnedPickWheel" to WheelType.fromRaw(option.wheelType).name,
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

    suspend fun deleteWheelOption(familyId: String, optionId: String): Result<Unit> {
        val path = "families/$familyId/wheelOptions/$optionId"
        return try {
            requireUserId()
            require(optionId.isNotBlank()) { "Option ID missing." }
            db.collection("families").document(familyId).collection("wheelOptions").document(optionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMemberUidsIfNeeded(
        familyId: String,
        targetMemberUids: List<String>,
        members: List<FamilyMember>,
        quests: List<DailyQuest>,
        memories: List<MemoryNote>,
        wheelOptions: List<WheelOption>,
        rewards: List<FamilyReward>,
        shoutouts: List<FamilyShoutout>
    ): Result<Unit> {
        val path = "families/$familyId"
        return try {
            val uid = requireUserId()
            if (uid !in targetMemberUids || targetMemberUids.isEmpty()) return Result.success(Unit)

            val familyRef = db.collection("families").document(familyId)
            val batch = db.batch()
            var ops = 0

            members.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("members").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }
            quests.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("quests").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }
            memories.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("memories").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }
            wheelOptions.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("wheelOptions").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }
            rewards.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("rewards").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }
            shoutouts.filter { it.memberUids != targetMemberUids && it.id.isNotBlank() }.forEach { item ->
                batch.update(
                    familyRef.collection("shoutouts").document(item.id),
                    mapOf("memberUids" to targetMemberUids, "updatedAt" to FieldValue.serverTimestamp())
                )
                ops++
            }

            if (ops > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun generateUniqueInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(8) {
            val code = buildString {
                repeat(6) {
                    append(alphabet[Random.nextInt(alphabet.length)])
                }
            }
            val exists = db.collection("families").document(code).get().await().exists()
            if (!exists) return code
        }
        return "HRTH" + Random.nextInt(10, 99).toString()
    }

    private suspend fun seedStarterContent(
        familyId: String,
        uid: String,
        creatorName: String,
        creatorColor: HearthColorToken
    ) {
        val familyRef = db.collection("families").document(familyId)
        val batch = db.batch()
        val memberList = listOf(uid)

        val starterQuests = listOf(
            Triple("Make beds & open sunny curtains", QuestCategory.MORNING, 15L),
            Triple("Clear dinner dishes together", QuestCategory.CHORES, 25L),
            Triple("Leave a kind note for someone at home", QuestCategory.KINDNESS, 30L),
            Triple("20 minutes of cozy reading", QuestCategory.LEARNING, 20L)
        )
        starterQuests.forEach { (title, cat, embers) ->
            batch.set(
                familyRef.collection("quests").document(),
                mapOf(
                    "title" to title,
                    "category" to cat.name,
                    "rewardEmbers" to embers,
                    "assignedToName" to "Anyone",
                    "status" to QuestStatus.OPEN.name,
                    "createdByUid" to uid,
                    "memberUids" to memberList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.set(
            familyRef.collection("memories").document(),
            mapOf(
                "message" to "Opened our family Hearth today! Drop little moments, funny quotes, and gratitude notes here.",
                "authorUid" to uid,
                "authorName" to creatorName,
                "authorColor" to creatorColor.name,
                "tag" to MemoryTag.MILESTONE.name,
                "heartsCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "memberUids" to memberList,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val starterOptions = listOf(
            Triple(WheelType.ADVENTURE, "Botanical Garden Picnic" to "Pack sandwiches & sketchbooks", HearthColorToken.SAGE),
            Triple(WheelType.ADVENTURE, "Bike Trail & Ice Cream" to "Easy loop plus sprinkles", HearthColorToken.TERRACOTTA),
            Triple(WheelType.ADVENTURE, "Sunset Park Stargazing" to "Hot cocoa in a thermos", HearthColorToken.PLUM),
            Triple(WheelType.ADVENTURE, "Farmers Market Hunt" to "Pick 3 colorful fruits together", HearthColorToken.PINE),
            Triple(WheelType.ADVENTURE, "Museum Treasure Hunt" to "Find the coolest artifact", HearthColorToken.AMBER),
            Triple(WheelType.DINNER, "Build-Your-Own Pizza" to "Crispy dough & custom toppings", HearthColorToken.TERRACOTTA),
            Triple(WheelType.DINNER, "Taco Fiesta Night" to "Warm tortillas & fresh salsa", HearthColorToken.AMBER),
            Triple(WheelType.DINNER, "Breakfast for Dinner" to "Fluffy pancakes & berries", HearthColorToken.CORAL),
            Triple(WheelType.DINNER, "Ramen Bowl Bar" to "Soft eggs, scallions & broth", HearthColorToken.SAGE),
            Triple(WheelType.DINNER, "Pasta & Garlic Bread" to "One-pot simmering marinara", HearthColorToken.OCHRE),
            Triple(WheelType.FAMILY_NIGHT, "Board Game Tournament" to "Winner gets the golden spoon", HearthColorToken.PINE),
            Triple(WheelType.FAMILY_NIGHT, "Living Room Campout" to "Blanket fort & flashlight stories", HearthColorToken.TERRACOTTA),
            Triple(WheelType.FAMILY_NIGHT, "Classic Movie & Popcorn" to "Double butter & cozy blankets", HearthColorToken.AMBER),
            Triple(WheelType.FAMILY_NIGHT, "Family Cook-Off" to "Team dessert decorating", HearthColorToken.PLUM)
        )

        starterOptions.forEach { (wheelType, labelPair, color) ->
            batch.set(
                familyRef.collection("wheelOptions").document(),
                mapOf(
                    "wheelType" to wheelType.name,
                    "title" to labelPair.first,
                    "subtitle" to labelPair.second,
                    "colorToken" to color.name,
                    "createdByUid" to uid,
                    "winCount" to 0L,
                    "memberUids" to memberList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        val starterRewards = listOf(
            Triple("Pick Friday Movie + Popcorn", "Full control of the family watchlist", 80L to RewardIconTag.MOVIE),
            Triple("Sunday Pancake Toppings", "Chocolate chips, berries & whipped cream", 60L to RewardIconTag.TREAT),
            Triple("Stay Up 30 Min Late", "Extra reading or board game time", 120L to RewardIconTag.PRIVILEGE),
            Triple("One-Time Chore Swap", "Trade a chore with a parent or sibling", 150L to RewardIconTag.GAME)
        )
        starterRewards.forEach { (title, desc, costAndIcon) ->
            batch.set(
                familyRef.collection("rewards").document(),
                mapOf(
                    "title" to title,
                    "description" to desc,
                    "costEmbers" to costAndIcon.first,
                    "iconTag" to costAndIcon.second.name,
                    "redeemedCount" to 0L,
                    "createdByUid" to uid,
                    "memberUids" to memberList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit().await()
    }
}
