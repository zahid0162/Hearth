package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyQuest
import com.example.data.FamilyHub
import com.example.data.FamilyMember
import com.example.data.FamilyReward
import com.example.data.FamilyShoutout
import com.example.data.HearthColorToken
import com.example.data.MemoryNote
import com.example.data.MoodTag
import com.example.data.QuestStatus
import com.example.data.RewardIconTag
import com.example.data.WheelType
import com.example.ui.components.EmptyHearthState
import com.example.ui.components.MemberAvatarBadge
import java.util.Calendar

@Composable
fun HearthHomeScreen(
    family: FamilyHub,
    currentUserId: String,
    currentMember: FamilyMember?,
    members: List<FamilyMember>,
    quests: List<DailyQuest>,
    memories: List<MemoryNote>,
    rewards: List<FamilyReward>,
    shoutouts: List<FamilyShoutout>,
    onNavigateTab: (HearthTab) -> Unit,
    onCompleteQuest: (DailyQuest) -> Unit,
    onPullRandomMemory: () -> Unit,
    onUpdateMood: (MoodTag, String) -> Unit,
    onSendShoutout: (toMember: FamilyMember, message: String, bonusEmbers: Long) -> Unit,
    onDeleteShoutout: (String) -> Unit,
    onAddReward: (title: String, description: String, costEmbers: Long, iconTag: RewardIconTag) -> Unit,
    onRedeemReward: (FamilyReward, FamilyMember) -> Unit,
    onDeleteReward: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMoodSheet by remember { mutableStateOf(false) }
    var showShoutoutSheet by remember { mutableStateOf(false) }
    var showAddRewardSheet by remember { mutableStateOf(false) }

    val openQuests = remember(quests) {
        quests.filter { QuestStatus.fromRaw(it.status) == QuestStatus.OPEN }
    }
    val myEmbers = currentMember?.embers ?: 0L
    val myName = currentMember?.displayName ?: "Friend"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HearthLivingRoomHero(
                greetingName = myName,
                family = family,
                openQuestsCount = openQuests.size,
                myEmbers = myEmbers,
                onNavigateWheels = { onNavigateTab(HearthTab.SPIN_WHEELS) }
            )
        }

        // Daily Mood & Vibe Check-Ins
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Family Check-In",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "How everyone is feeling today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showMoodSheet = true },
                        modifier = Modifier.testTag("update_mood_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("My Vibe")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(members, key = { it.uid }) { member ->
                        val isMe = member.uid == currentUserId
                        MoodMemberCard(
                            member = member,
                            isMe = isMe,
                            onClick = { if (isMe) showMoodSheet = true }
                        )
                    }
                }
            }
        }

        // Quick Action Pulse Cards (Quests + Memory Jar)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickPulseCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "${openQuests.size} Open Quests",
                    subtitle = openQuests.firstOrNull()?.title ?: "All caught up today!",
                    actionLabel = if (openQuests.isNotEmpty()) "Done +${openQuests.first().rewardEmbers}" else "Open Quests",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onCardClick = { onNavigateTab(HearthTab.QUESTS) },
                    onActionClick = {
                        val first = openQuests.firstOrNull()
                        if (first != null) onCompleteQuest(first) else onNavigateTab(HearthTab.QUESTS)
                    },
                    modifier = Modifier.weight(1f)
                )

                QuickPulseCard(
                    icon = Icons.Rounded.Favorite,
                    title = "${memories.size} Jar Notes",
                    subtitle = memories.firstOrNull()?.message ?: "Drop a sweet note today",
                    actionLabel = "Pull Memory",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onCardClick = { onNavigateTab(HearthTab.MEMORY_JAR) },
                    onActionClick = {
                        onPullRandomMemory()
                        onNavigateTab(HearthTab.MEMORY_JAR)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Family Shoutouts & Kudos
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Warm Shoutouts",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Celebrate someone & gift bonus Embers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showShoutoutSheet = true },
                        enabled = members.isNotEmpty(),
                        modifier = Modifier.testTag("send_shoutout_button")
                    ) {
                        Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send Kudos")
                    }
                }

                if (shoutouts.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Send a quick thank-you shoutout to brighten someone's day and gift bonus Embers!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(shoutouts, key = { it.id }) { shoutout ->
                            ShoutoutCard(
                                shoutout = shoutout,
                                canDelete = shoutout.fromUid == currentUserId || family.ownerId == currentUserId,
                                onDelete = { onDeleteShoutout(shoutout.id) }
                            )
                        }
                    }
                }
            }
        }

        // Family Treat Shop (Spend Embers!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_family_treats),
                            contentDescription = "Cookies, hot cocoa, movie tickets, and family board game treats",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.72f),
                                            Color.Black.copy(alpha = 0.28f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Family Treat Shop",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Redeem your $myEmbers Embers for real-life treats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAddRewardSheet = true },
                                modifier = Modifier.testTag("add_reward_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Treat")
                            }
                        }
                    }
                }

                if (rewards.isEmpty()) {
                    EmptyHearthState(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "Create family treats",
                        subtitle = "Add rewards like Movie Pick, Extra Screen Time, or Ice Cream Run to spend Embers."
                    )
                }
            }
        }

        items(rewards, key = { it.id }) { reward ->
            val me = currentMember
            RewardShopCard(
                reward = reward,
                myEmbers = myEmbers,
                canRedeem = me != null && myEmbers >= reward.costEmbers,
                onRedeem = { if (me != null) onRedeemReward(reward, me) },
                onDelete = { onDeleteReward(reward.id) }
            )
        }
    }

    if (showMoodSheet && currentMember != null) {
        UpdateMoodBottomSheet(
            initialMood = MoodTag.fromRaw(currentMember.moodTag),
            initialNote = currentMember.moodNote,
            onDismiss = { showMoodSheet = false },
            onSubmit = { mood, note ->
                onUpdateMood(mood, note)
                showMoodSheet = false
            }
        )
    }

    if (showShoutoutSheet) {
        SendShoutoutBottomSheet(
            members = members,
            currentUserId = currentUserId,
            onDismiss = { showShoutoutSheet = false },
            onSubmit = { target, msg, bonus ->
                onSendShoutout(target, msg, bonus)
                showShoutoutSheet = false
            }
        )
    }

    if (showAddRewardSheet) {
        AddRewardBottomSheet(
            onDismiss = { showAddRewardSheet = false },
            onSubmit = { title, desc, cost, iconTag ->
                onAddReward(title, desc, cost, iconTag)
                showAddRewardSheet = false
            }
        )
    }
}

@Composable
private fun HearthLivingRoomHero(
    greetingName: String,
    family: FamilyHub,
    openQuestsCount: Int,
    myEmbers: Long,
    onNavigateWheels: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Cozy evening"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "emberGlow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f * pulse),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.88f, size.height * 0.2f)
                )
                drawCircle(
                    color = Color(0xFFFFE1A8).copy(alpha = 0.12f * pulse),
                    radius = size.maxDimension * 0.24f,
                    center = Offset(size.width * 0.82f, size.height * 0.78f)
                )
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greeting, $greetingName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${family.hearthStreak} family quests completed together",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFFE1A8),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$myEmbers",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (!family.pinnedPickTitle.isNullOrBlank()) {
                    val wheelLabel = WheelType.fromRaw(family.pinnedPickWheel).shortLabel
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onNavigateWheels)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = Color(0xFFFFE1A8),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$wheelLabel Pick",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = family.pinnedPickTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else if (openQuestsCount > 0) {
                    Text(
                        text = "$openQuestsCount quests waiting • Spin a wheel to pin tonight's plan!",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodMemberCard(
    member: FamilyMember,
    isMe: Boolean,
    onClick: () -> Unit
) {
    val mood = MoodTag.fromRaw(member.moodTag)
    val colorToken = HearthColorToken.fromRaw(member.avatarColor)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .width(172.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = isMe, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MemberAvatarBadge(
                    name = member.displayName,
                    colorToken = colorToken,
                    size = 34.dp
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = moodIcon(mood),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = mood.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Column {
                Text(
                    text = if (isMe) "${member.displayName} (You)" else member.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = member.moodNote.ifBlank { member.roleLabel },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickPulseCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    containerColor: Color,
    contentColor: Color,
    onCardClick: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onCardClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(34.dp)
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onActionClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ShoutoutCard(
    shoutout: FamilyShoutout,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val colorToken = HearthColorToken.fromRaw(shoutout.fromColor)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.width(268.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MemberAvatarBadge(
                        name = shoutout.fromName,
                        colorToken = colorToken,
                        size = 28.dp
                    )
                    Text(
                        text = "${shoutout.fromName} → ${shoutout.toName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = "+${shoutout.bonusEmbers}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "“${shoutout.message}”",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (canDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete shoutout",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardShopCard(
    reward: FamilyReward,
    myEmbers: Long,
    canRedeem: Boolean,
    onRedeem: () -> Unit,
    onDelete: () -> Unit
) {
    val iconTag = RewardIconTag.fromRaw(reward.iconTag)
    val progress = (myEmbers.toFloat() / reward.costEmbers.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = rewardIcon(iconTag),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reward.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (reward.description.isNotBlank()) {
                        Text(
                            text = reward.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete reward ${reward.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (canRedeem) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${reward.costEmbers} Embers",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (reward.redeemedCount > 0) {
                        val last = reward.lastRedeemedByName?.let { " • Last: $it" } ?: ""
                        Text(
                            text = "Claimed ${reward.redeemedCount}x$last",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (canRedeem) {
                    Button(
                        onClick = onRedeem,
                        modifier = Modifier.testTag("redeem_reward_${reward.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Claim Treat")
                    }
                } else {
                    OutlinedButton(onClick = {}, enabled = false) {
                        Text("Need ${reward.costEmbers - myEmbers} more")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun UpdateMoodBottomSheet(
    initialMood: MoodTag,
    initialNote: String,
    onDismiss: () -> Unit,
    onSubmit: (MoodTag, String) -> Unit
) {
    var selectedMood by remember { mutableStateOf(initialMood) }
    var note by remember { mutableStateOf(initialNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Check In with Your Family",
                style = MaterialTheme.typography.headlineMedium
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoodTag.entries.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { selectedMood = mood },
                        leadingIcon = {
                            Icon(moodIcon(mood), contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text(mood.label) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                label = { Text("What are you up to? (Optional)") },
                placeholder = { Text("e.g., Ready for taco night!") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mood_note_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSubmit(selectedMood, note) },
                    modifier = Modifier.testTag("save_mood_button")
                ) {
                    Text("Save Check-In")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SendShoutoutBottomSheet(
    members: List<FamilyMember>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSubmit: (FamilyMember, String, Long) -> Unit
) {
    val candidates = remember(members, currentUserId) {
        val others = members.filter { it.uid != currentUserId }
        others.ifEmpty { members }
    }
    var selectedMember by remember(candidates) { mutableStateOf(candidates.firstOrNull()) }
    var message by remember { mutableStateOf("") }
    var bonus by remember { mutableLongStateOf(10L) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Send a Warm Shoutout",
                style = MaterialTheme.typography.headlineMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("To", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { member ->
                        FilterChip(
                            selected = selectedMember?.uid == member.uid,
                            onClick = { selectedMember = member },
                            label = { Text(member.displayName) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(200) },
                label = { Text("Shoutout Message") },
                placeholder = { Text("e.g., Thanks for making everyone laugh at dinner!") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shoutout_message_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gift Bonus Embers", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5L, 10L, 25L, 50L).forEach { amount ->
                        FilterChip(
                            selected = bonus == amount,
                            onClick = { bonus = amount },
                            label = { Text("+$amount") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        selectedMember?.let { onSubmit(it, message, bonus) }
                    },
                    enabled = selectedMember != null && message.isNotBlank(),
                    modifier = Modifier.testTag("submit_shoutout_button")
                ) {
                    Text("Send Spark")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddRewardBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (title: String, desc: String, cost: Long, iconTag: RewardIconTag) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var costEmbers by remember { mutableLongStateOf(80L) }
    var iconTag by remember { mutableStateOf(RewardIconTag.TREAT) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Add a Family Treat",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Treat Title") },
                placeholder = { Text("e.g., Ice Cream Walk After Dinner") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_reward_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(140) },
                label = { Text("Details (Optional)") },
                placeholder = { Text("e.g., Two scoops with sprinkles") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RewardIconTag.entries.forEach { tag ->
                        FilterChip(
                            selected = iconTag == tag,
                            onClick = { iconTag = tag },
                            leadingIcon = { Icon(rewardIcon(tag), contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(tag.label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ember Cost", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(40L, 80L, 120L, 200L).forEach { cost ->
                        FilterChip(
                            selected = costEmbers == cost,
                            onClick = { costEmbers = cost },
                            label = { Text("$cost") }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSubmit(title, description, costEmbers, iconTag) },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_reward_button")
                ) {
                    Text("Add Treat")
                }
            }
        }
    }
}

private fun moodIcon(mood: MoodTag): ImageVector = when (mood) {
    MoodTag.SUNNY -> Icons.Rounded.WbSunny
    MoodTag.COZY -> Icons.Rounded.Coffee
    MoodTag.ENERGIZED -> Icons.Rounded.Bolt
    MoodTag.SLEEPY -> Icons.Rounded.Bedtime
    MoodTag.GRATEFUL -> Icons.Rounded.Favorite
    MoodTag.CREATIVE -> Icons.Rounded.Brush
}

private fun rewardIcon(tag: RewardIconTag): ImageVector = when (tag) {
    RewardIconTag.MOVIE -> Icons.Rounded.Movie
    RewardIconTag.TREAT -> Icons.Rounded.Cookie
    RewardIconTag.OUTING -> Icons.Rounded.Explore
    RewardIconTag.PRIVILEGE -> Icons.Rounded.Star
    RewardIconTag.GAME -> Icons.Rounded.SportsEsports
}
