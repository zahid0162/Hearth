package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BadgeAmber
import com.example.ui.theme.BadgeCoral
import com.example.ui.theme.BadgeOcean
import com.example.ui.theme.BadgeOchre
import com.example.ui.theme.BadgePine
import com.example.ui.theme.BadgePlum
import com.example.ui.theme.BadgeSage
import com.example.ui.theme.BadgeTerracotta
import com.example.ui.theme.NoteApricot
import com.example.ui.theme.NoteButtercup
import com.example.ui.theme.NoteCream
import com.example.ui.theme.NoteSage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HearthColorToken(val label: String, val color: Color, val softTint: Color) {
    TERRACOTTA("Terracotta", BadgeTerracotta, NoteApricot),
    SAGE("Sage", BadgeSage, NoteSage),
    AMBER("Amber", BadgeAmber, NoteButtercup),
    CORAL("Coral", BadgeCoral, NoteApricot),
    PINE("Pine", BadgePine, NoteSage),
    OCEAN("Ocean", BadgeOcean, NoteCream),
    PLUM("Plum", BadgePlum, NoteCream),
    OCHRE("Ochre", BadgeOchre, NoteButtercup);

    companion object {
        fun fromRaw(raw: String?): HearthColorToken =
            entries.firstOrNull { it.name == raw } ?: TERRACOTTA

        val avatarChoices: List<HearthColorToken> = listOf(
            TERRACOTTA, SAGE, AMBER, CORAL, PINE, OCEAN, PLUM
        )

        val wheelChoices: List<HearthColorToken> = listOf(
            TERRACOTTA, SAGE, AMBER, CORAL, PINE, OCHRE, OCEAN, PLUM
        )
    }
}

enum class FamilyRole(val label: String) {
    PARENT("Parent"),
    KID("Kid"),
    GRANDPARENT("Grandparent"),
    EXPLORER("Explorer");

    companion object {
        fun fromRaw(raw: String?): FamilyRole =
            entries.firstOrNull { it.label == raw || it.name == raw } ?: EXPLORER
    }
}

enum class MoodTag(val label: String) {
    SUNNY("Sunny"),
    COZY("Cozy"),
    ENERGIZED("Energized"),
    SLEEPY("Sleepy"),
    GRATEFUL("Grateful"),
    CREATIVE("Creative");

    companion object {
        fun fromRaw(raw: String?): MoodTag =
            entries.firstOrNull { it.name == raw } ?: SUNNY
    }
}

enum class RewardIconTag(val label: String) {
    MOVIE("Movie"),
    TREAT("Treat"),
    OUTING("Outing"),
    PRIVILEGE("Pass"),
    GAME("Game");

    companion object {
        fun fromRaw(raw: String?): RewardIconTag =
            entries.firstOrNull { it.name == raw } ?: TREAT
    }
}

enum class QuestCategory(val label: String) {
    MORNING("Morning"),
    CHORES("Chores"),
    KINDNESS("Kindness"),
    LEARNING("Learning"),
    EVENING("Evening");

    companion object {
        fun fromRaw(raw: String?): QuestCategory =
            entries.firstOrNull { it.name == raw } ?: CHORES
    }
}

enum class QuestStatus {
    OPEN,
    COMPLETED;

    companion object {
        fun fromRaw(raw: String?): QuestStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class MemoryTag(val label: String) {
    GRATITUDE("Gratitude"),
    LAUGH("Laugh"),
    MILESTONE("Milestone"),
    KINDNESS("Kindness");

    companion object {
        fun fromRaw(raw: String?): MemoryTag =
            entries.firstOrNull { it.name == raw } ?: GRATITUDE
    }
}

enum class WheelType(val label: String, val shortLabel: String, val headline: String) {
    ADVENTURE("Weekend Adventure", "Adventure", "Where will Saturday take us?"),
    DINNER("Dinner Tonight", "Dinner", "What's simmering on the stove?"),
    FAMILY_NIGHT("Family Night", "Game & Movie", "What brings everyone to the living room?");

    companion object {
        fun fromRaw(raw: String?): WheelType =
            entries.firstOrNull { it.name == raw } ?: ADVENTURE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarColor: String = HearthColorToken.TERRACOTTA.name,
    val activeFamilyId: String? = null,
    val totalEmbers: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyHub(
    @DocumentId val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val hearthStreak: Long = 0L,
    val pinnedPickTitle: String? = null,
    val pinnedPickWheel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val roleLabel: String = FamilyRole.EXPLORER.label,
    val avatarColor: String = HearthColorToken.TERRACOTTA.name,
    val embers: Long = 0L,
    val moodTag: String = MoodTag.SUNNY.name,
    val moodNote: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyQuest(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = QuestCategory.CHORES.name,
    val rewardEmbers: Long = 25L,
    val assignedToName: String = "Anyone",
    val assignedToUid: String? = null,
    val status: String = QuestStatus.OPEN.name,
    val completedByUid: String? = null,
    val completedByName: String? = null,
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryNote(
    @DocumentId val id: String = "",
    val message: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorColor: String = HearthColorToken.AMBER.name,
    val tag: String = MemoryTag.GRATITUDE.name,
    val heartsCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WheelOption(
    @DocumentId val id: String = "",
    val wheelType: String = WheelType.ADVENTURE.name,
    val title: String = "",
    val subtitle: String = "",
    val colorToken: String = HearthColorToken.TERRACOTTA.name,
    val createdByUid: String = "",
    val winCount: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyReward(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val costEmbers: Long = 50L,
    val iconTag: String = RewardIconTag.TREAT.name,
    val redeemedCount: Long = 0L,
    val lastRedeemedByName: String? = null,
    val createdByUid: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyShoutout(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromColor: String = HearthColorToken.TERRACOTTA.name,
    val toUid: String = "",
    val toName: String = "",
    val message: String = "",
    val bonusEmbers: Long = 10L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
