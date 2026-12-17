package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DailyQuest
import com.example.data.FamilyHub
import com.example.data.FamilyMember
import com.example.data.HearthColorToken
import com.example.data.QuestCategory
import com.example.data.QuestStatus
import com.example.ui.components.EmptyHearthState
import com.example.ui.components.MemberAvatarBadge

private enum class QuestFilter(val label: String) {
    ALL("All"),
    OPEN("Open"),
    COMPLETED("Done")
}

private data class QuickQuestPreset(
    val title: String,
    val category: QuestCategory,
    val rewardEmbers: Long
)

private val QuickQuestPresets = listOf(
    QuickQuestPreset("Tidy playroom", QuestCategory.CHORES, 25L),
    QuickQuestPreset("15-min reading", QuestCategory.LEARNING, 25L),
    QuickQuestPreset("Walk the dog", QuestCategory.MORNING, 30L),
    QuickQuestPreset("Set the table", QuestCategory.CHORES, 20L),
    QuickQuestPreset("Kind note to someone", QuestCategory.KINDNESS, 35L),
    QuickQuestPreset("Brush & PJ prep", QuestCategory.EVENING, 20L)
)

@Composable
fun QuestsScreen(
    family: FamilyHub,
    members: List<FamilyMember>,
    quests: List<DailyQuest>,
    currentMemberName: String,
    onAddQuest: (title: String, category: QuestCategory, rewardEmbers: Long, assignedToName: String, assignedToUid: String?) -> Unit,
    onCompleteQuest: (DailyQuest) -> Unit,
    onRepeatQuest: (DailyQuest) -> Unit,
    onDeleteQuest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(QuestFilter.ALL) }
    var showAddSheet by remember { mutableStateOf(false) }

    val openCount = remember(quests) { quests.count { QuestStatus.fromRaw(it.status) == QuestStatus.OPEN } }
    val completedCount = remember(quests) { quests.count { QuestStatus.fromRaw(it.status) == QuestStatus.COMPLETED } }
    val rawProgress = remember(quests.size, completedCount) {
        if (quests.isEmpty()) 0f else completedCount.toFloat() / quests.size.toFloat()
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "questProgress"
    )

    val sortedMembers = remember(members) {
        members.sortedByDescending { it.embers }
    }

    val filteredQuests = remember(quests, selectedFilter) {
        when (selectedFilter) {
            QuestFilter.ALL -> quests
            QuestFilter.OPEN -> quests.filter { QuestStatus.fromRaw(it.status) == QuestStatus.OPEN }
            QuestFilter.COMPLETED -> quests.filter { QuestStatus.fromRaw(it.status) == QuestStatus.COMPLETED }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Quest") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_quest_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                QuestProgressHeroCard(
                    openCount = openCount,
                    completedCount = completedCount,
                    totalCount = quests.size,
                    totalQuestsCompleted = family.hearthStreak,
                    progress = animatedProgress
                )
            }

            if (sortedMembers.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ember Leaderboard",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(sortedMembers, key = { _, m -> m.uid }) { index, member ->
                                val isLeader = index == 0 && member.embers > 0L
                                val isMe = member.displayName.equals(currentMemberName, ignoreCase = true)
                                Surface(
                                    color = if (isLeader) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = MaterialTheme.shapes.large,
                                    border = BorderStroke(
                                        width = if (isMe || isLeader) 1.5.dp else 1.dp,
                                        color = if (isMe) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        } else if (isLeader) {
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.BottomEnd) {
                                            MemberAvatarBadge(
                                                name = member.displayName,
                                                colorToken = HearthColorToken.fromRaw(member.avatarColor),
                                                size = 36.dp
                                            )
                                            Surface(
                                                color = if (isLeader) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant
                                                },
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = "#${index + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isLeader) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = member.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (isLeader) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.EmojiEvents,
                                                        contentDescription = "Top Ember earner",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${member.embers} Embers",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "1-Tap Quick Quests",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(QuickQuestPresets, key = { it.title }) { preset ->
                            AssistChip(
                                onClick = {
                                    onAddQuest(
                                        preset.title,
                                        preset.category,
                                        preset.rewardEmbers,
                                        "Anyone",
                                        null
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("${preset.title} (+${preset.rewardEmbers})") },
                                modifier = Modifier.testTag("quick_quest_${preset.title.lowercase().replace(' ', '_')}")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuestFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("quest_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredQuests.isEmpty()) {
                item {
                    EmptyHearthState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = if (selectedFilter == QuestFilter.COMPLETED) {
                            "No completed quests yet"
                        } else {
                            "All clear for today!"
                        },
                        subtitle = "Tap a 1-tap preset above or + New Quest to add a morning habit, chore, or kindness mission."
                    )
                }
            } else {
                items(filteredQuests, key = { it.id }) { quest ->
                    QuestCard(
                        quest = quest,
                        onComplete = { onCompleteQuest(quest) },
                        onRepeat = { onRepeatQuest(quest) },
                        onDelete = { onDeleteQuest(quest.id) }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddQuestBottomSheet(
            members = members,
            onDismiss = { showAddSheet = false },
            onSubmit = { title, cat, reward, assigneeName, assigneeUid ->
                onAddQuest(title, cat, reward, assigneeName, assigneeUid)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun QuestProgressHeroCard(
    openCount: Int,
    completedCount: Int,
    totalCount: Int,
    totalQuestsCompleted: Long,
    progress: Float
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF5A2110),
                            Color(0xFFAA4220),
                            Color(0xFFCA7526)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Total family quests completed",
                                tint = Color(0xFFFFD88D),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "$totalQuestsCompleted all-time",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = "Daily Family Quests",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )

                    Text(
                        text = if (openCount == 0 && completedCount > 0) {
                            "Every quest completed — great teamwork!"
                        } else {
                            "$openCount open • $completedCount completed today"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier.size(78.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 9.dp.toPx()
                        drawArc(
                            color = Color.White.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color(0xFFFFDF9B),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (totalCount == 0) "0" else "$completedCount/$totalCount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "done",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestCard(
    quest: DailyQuest,
    onComplete: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompleted = QuestStatus.fromRaw(quest.status) == QuestStatus.COMPLETED
    val category = QuestCategory.fromRaw(quest.category)
    val cardColor by animateColorAsState(
        targetValue = if (isCompleted) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "questCardBg"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (!isCompleted) onComplete() },
                enabled = !isCompleted,
                modifier = Modifier.testTag("complete_quest_${quest.id}")
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isCompleted) "Quest completed" else "Complete quest ${quest.title}",
                    tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = quest.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "+${quest.rewardEmbers}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = if (isCompleted && !quest.completedByName.isNullOrBlank()) {
                            "By ${quest.completedByName}"
                        } else {
                            "For ${quest.assignedToName}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCompleted) {
                IconButton(onClick = onRepeat) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = "Repeat quest ${quest.title}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete quest ${quest.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddQuestBottomSheet(
    members: List<FamilyMember>,
    onDismiss: () -> Unit,
    onSubmit: (title: String, category: QuestCategory, reward: Long, assignedName: String, assignedUid: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(QuestCategory.CHORES) }
    var rewardEmbers by remember { mutableLongStateOf(25L) }
    var selectedAssignee by remember { mutableStateOf<Pair<String, String?>>("Anyone" to null) }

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
                text = "Create Family Quest",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(QuickQuestPresets, key = { it.title }) { preset ->
                    AssistChip(
                        onClick = {
                            title = preset.title
                            category = preset.category
                            rewardEmbers = preset.rewardEmbers
                        },
                        label = { Text(preset.title) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100) },
                label = { Text("Quest Description") },
                placeholder = { Text("e.g., Water the porch plants") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_quest_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ember Reward", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10L, 25L, 50L, 100L).forEach { value ->
                        FilterChip(
                            selected = rewardEmbers == value,
                            onClick = { rewardEmbers = value },
                            label = { Text("+$value") }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Assign To", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedAssignee.second == null,
                        onClick = { selectedAssignee = "Anyone" to null },
                        label = { Text("Anyone") }
                    )
                    members.forEach { member ->
                        FilterChip(
                            selected = selectedAssignee.second == member.uid,
                            onClick = { selectedAssignee = member.displayName to member.uid },
                            label = { Text(member.displayName) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSubmit(
                            title,
                            category,
                            rewardEmbers,
                            selectedAssignee.first,
                            selectedAssignee.second
                        )
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_quest_button")
                ) {
                    Text("Add Quest")
                }
            }
        }
    }
}
