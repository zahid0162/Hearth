package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyQuest
import com.example.data.FamilyHub
import com.example.data.FamilyMember
import com.example.data.FamilyReward
import com.example.data.FamilyRole
import com.example.data.FamilyShoutout
import com.example.data.HearthColorToken
import com.example.data.HearthRepository
import com.example.data.MemoryNote
import com.example.data.MemoryTag
import com.example.data.MoodTag
import com.example.data.QuestCategory
import com.example.data.RewardIconTag
import com.example.data.UserProfile
import com.example.data.WheelOption
import com.example.data.WheelType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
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

enum class HearthTab {
    HOME,
    QUESTS,
    MEMORY_JAR,
    SPIN_WHEELS
}

data class HearthDashboardData(
    val userProfile: UserProfile?,
    val myFamilies: List<FamilyHub>,
    val activeFamily: FamilyHub?,
    val members: List<FamilyMember>,
    val quests: List<DailyQuest>,
    val memories: List<MemoryNote>,
    val wheelOptions: List<WheelOption>,
    val rewards: List<FamilyReward>,
    val shoutouts: List<FamilyShoutout>
)

@OptIn(ExperimentalCoroutinesApi::class)
class HearthViewModel(
    private val repository: HearthRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _activeTab = MutableStateFlow(HearthTab.HOME)
    val activeTab: StateFlow<HearthTab> = _activeTab.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _spotlightMemory = MutableStateFlow<MemoryNote?>(null)
    val spotlightMemory: StateFlow<MemoryNote?> = _spotlightMemory.asStateFlow()

    private fun <T> Flow<T>.toUiState(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to sync $label"))
            }

    private val profileFlow = repository.observeUserProfile(currentUserId)
    private val myFamiliesFlow = repository.observeMyFamilies(currentUserId)

    private val activeFamilyIdFlow: Flow<String?> = combine(profileFlow, myFamiliesFlow) { profile, families ->
        val preferred = profile?.activeFamilyId
        when {
            preferred != null && families.any { it.id == preferred } -> preferred
            families.isNotEmpty() -> families.first().id
            else -> null
        }
    }.distinctUntilChanged()

    val dashboardState: StateFlow<UiState<HearthDashboardData>> =
        combine(profileFlow, myFamiliesFlow, activeFamilyIdFlow) { profile, families, activeId ->
            Triple(profile, families, activeId)
        }.flatMapLatest { (profile, families, activeId) ->
            if (activeId.isNullOrBlank()) {
                flowOf(
                    HearthDashboardData(
                        userProfile = profile,
                        myFamilies = families,
                        activeFamily = null,
                        members = emptyList(),
                        quests = emptyList(),
                        memories = emptyList(),
                        wheelOptions = emptyList(),
                        rewards = emptyList(),
                        shoutouts = emptyList()
                    )
                )
            } else {
                val baseStreams = combine(
                    repository.observeFamily(activeId, currentUserId),
                    repository.observeMembers(activeId, currentUserId),
                    repository.observeQuests(activeId, currentUserId),
                    repository.observeMemories(activeId, currentUserId),
                    repository.observeWheelOptions(activeId, currentUserId)
                ) { family, members, quests, memories, wheelOptions ->
                    HearthDashboardData(
                        userProfile = profile,
                        myFamilies = families,
                        activeFamily = family,
                        members = members,
                        quests = quests,
                        memories = memories,
                        wheelOptions = wheelOptions,
                        rewards = emptyList(),
                        shoutouts = emptyList()
                    )
                }
                combine(
                    baseStreams,
                    repository.observeRewards(activeId, currentUserId),
                    repository.observeShoutouts(activeId, currentUserId)
                ) { base, rewards, shoutouts ->
                    base.copy(rewards = rewards, shoutouts = shoutouts)
                }
            }
        }
            .toUiState("family hub")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(defaultDisplayName)
        }
        viewModelScope.launch {
            dashboardState.collect { state ->
                val data = (state as? UiState.Success)?.data ?: return@collect
                val family = data.activeFamily ?: return@collect
                if (family.memberUids.size > 1) {
                    val hasMismatch = data.members.any { it.memberUids != family.memberUids } ||
                        data.quests.any { it.memberUids != family.memberUids } ||
                        data.memories.any { it.memberUids != family.memberUids } ||
                        data.wheelOptions.any { it.memberUids != family.memberUids } ||
                        data.rewards.any { it.memberUids != family.memberUids } ||
                        data.shoutouts.any { it.memberUids != family.memberUids }
                    if (hasMismatch) {
                        repository.syncMemberUidsIfNeeded(
                            familyId = family.id,
                            targetMemberUids = family.memberUids,
                            members = data.members,
                            quests = data.quests,
                            memories = data.memories,
                            wheelOptions = data.wheelOptions,
                            rewards = data.rewards,
                            shoutouts = data.shoutouts
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: HearthTab) {
        _activeTab.value = tab
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun createFamily(
        familyName: String,
        memberName: String,
        role: FamilyRole,
        avatarColor: HearthColorToken
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createFamilyHub(familyName, memberName, role, avatarColor)
            _isBusy.value = false
            result.onSuccess { code ->
                _statusBanner.value = "Created Hearth! Share code $code with your family."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Could not create family Hearth."
            }
        }
    }

    fun joinFamily(
        inviteCode: String,
        memberName: String,
        role: FamilyRole,
        avatarColor: HearthColorToken
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinFamilyByCode(inviteCode, memberName, role, avatarColor)
            _isBusy.value = false
            result.onSuccess { code ->
                _statusBanner.value = "Joined Hearth $code!"
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Could not join family Hearth."
            }
        }
    }

    fun switchFamily(familyId: String) {
        viewModelScope.launch {
            repository.switchActiveFamily(familyId).onFailure {
                _statusBanner.value = it.message ?: "Could not switch Hearth."
            }
        }
    }

    fun updateMood(familyId: String, moodTag: MoodTag, moodNote: String) {
        viewModelScope.launch {
            repository.updateMyMood(familyId, moodTag, moodNote).onSuccess {
                _statusBanner.value = "Updated your Hearth vibe to ${moodTag.label}!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not update mood."
            }
        }
    }

    fun sendShoutout(
        family: FamilyHub,
        fromName: String,
        fromColor: HearthColorToken,
        toMember: FamilyMember,
        message: String,
        bonusEmbers: Long
    ) {
        viewModelScope.launch {
            repository.sendShoutout(
                familyId = family.id,
                fromName = fromName,
                fromColor = fromColor,
                toMember = toMember,
                message = message,
                bonusEmbers = bonusEmbers,
                memberUids = family.memberUids
            ).onSuccess {
                _statusBanner.value = "Sent +$bonusEmbers Embers & kudos to ${toMember.displayName}!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not send shoutout."
            }
        }
    }

    fun deleteShoutout(familyId: String, shoutoutId: String) {
        viewModelScope.launch {
            repository.deleteShoutout(familyId, shoutoutId).onFailure {
                _statusBanner.value = it.message ?: "Could not remove shoutout."
            }
        }
    }

    fun addReward(
        family: FamilyHub,
        title: String,
        description: String,
        costEmbers: Long,
        iconTag: RewardIconTag
    ) {
        viewModelScope.launch {
            repository.addReward(
                familyId = family.id,
                title = title,
                description = description,
                costEmbers = costEmbers,
                iconTag = iconTag,
                memberUids = family.memberUids
            ).onSuccess {
                _statusBanner.value = "Added \"$title\" to the Family Treat Shop!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not add reward."
            }
        }
    }

    fun redeemReward(familyId: String, reward: FamilyReward, member: FamilyMember) {
        viewModelScope.launch {
            repository.redeemReward(familyId, reward, member).onSuccess {
                _statusBanner.value = "${member.displayName} claimed \"${reward.title}\"!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not redeem reward."
            }
        }
    }

    fun deleteReward(familyId: String, rewardId: String) {
        viewModelScope.launch {
            repository.deleteReward(familyId, rewardId).onFailure {
                _statusBanner.value = it.message ?: "Could not remove reward."
            }
        }
    }

    fun addQuest(
        family: FamilyHub,
        title: String,
        category: QuestCategory,
        rewardEmbers: Long,
        assignedToName: String,
        assignedToUid: String?
    ) {
        viewModelScope.launch {
            repository.addQuest(
                familyId = family.id,
                title = title,
                category = category,
                rewardEmbers = rewardEmbers,
                assignedToName = assignedToName,
                assignedToUid = assignedToUid,
                memberUids = family.memberUids
            ).onFailure {
                _statusBanner.value = it.message ?: "Could not add quest."
            }
        }
    }

    fun completeQuest(familyId: String, quest: DailyQuest, completerName: String) {
        viewModelScope.launch {
            repository.completeQuest(familyId, quest, completerName).onSuccess {
                _statusBanner.value = "+${quest.rewardEmbers} Embers earned for \"${quest.title}\"!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not complete quest."
            }
        }
    }

    fun repeatQuest(family: FamilyHub, quest: DailyQuest) {
        viewModelScope.launch {
            repository.addQuest(
                familyId = family.id,
                title = quest.title,
                category = QuestCategory.fromRaw(quest.category),
                rewardEmbers = quest.rewardEmbers,
                assignedToName = quest.assignedToName,
                assignedToUid = quest.assignedToUid,
                memberUids = family.memberUids
            ).onSuccess {
                _statusBanner.value = "Added fresh quest \"${quest.title}\"."
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not repeat quest."
            }
        }
    }

    fun deleteQuest(familyId: String, questId: String) {
        viewModelScope.launch {
            repository.deleteQuest(familyId, questId).onFailure {
                _statusBanner.value = it.message ?: "Could not delete quest."
            }
        }
    }

    fun addMemory(
        family: FamilyHub,
        message: String,
        tag: MemoryTag,
        authorName: String,
        authorColor: HearthColorToken
    ) {
        viewModelScope.launch {
            repository.addMemory(
                familyId = family.id,
                message = message,
                tag = tag,
                authorName = authorName,
                authorColor = authorColor,
                memberUids = family.memberUids
            ).onSuccess {
                _statusBanner.value = "Tucked note into the Memory Jar!"
            }.onFailure {
                _statusBanner.value = it.message ?: "Could not drop note into jar."
            }
        }
    }

    fun toggleMemoryHeart(familyId: String, note: MemoryNote) {
        viewModelScope.launch {
            repository.toggleMemoryHeart(familyId, note).onFailure {
                _statusBanner.value = it.message ?: "Could not update reaction."
            }
        }
    }

    fun deleteMemory(familyId: String, memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(familyId, memoryId).onFailure {
                _statusBanner.value = it.message ?: "Could not delete note."
            }
        }
    }

    fun pullRandomMemory(memories: List<MemoryNote>) {
        if (memories.isEmpty()) {
            _statusBanner.value = "Drop a memory into the jar first!"
            return
        }
        _spotlightMemory.value = memories.random()
    }

    fun dismissSpotlightMemory() {
        _spotlightMemory.value = null
    }

    fun addWheelOption(
        family: FamilyHub,
        wheelType: WheelType,
        title: String,
        subtitle: String,
        colorToken: HearthColorToken
    ) {
        viewModelScope.launch {
            repository.addWheelOption(
                familyId = family.id,
                wheelType = wheelType,
                title = title,
                subtitle = subtitle,
                colorToken = colorToken,
                memberUids = family.memberUids
            ).onFailure {
                _statusBanner.value = it.message ?: "Could not add slice."
            }
        }
    }

    fun recordWheelWin(familyId: String, option: WheelOption) {
        viewModelScope.launch {
            repository.recordWheelWin(familyId, option).onFailure {
                _statusBanner.value = it.message ?: "Could not record wheel spin."
            }
        }
    }

    fun deleteWheelOption(familyId: String, optionId: String) {
        viewModelScope.launch {
            repository.deleteWheelOption(familyId, optionId).onFailure {
                _statusBanner.value = it.message ?: "Could not remove slice."
            }
        }
    }

    private companion object {
        const val TAG = "HearthVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
