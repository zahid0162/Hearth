package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FamilyHub
import com.example.data.HearthColorToken
import com.example.data.MemoryNote
import com.example.data.MemoryTag
import com.example.ui.components.EmptyHearthState
import com.example.ui.components.MemberAvatarBadge
import java.text.SimpleDateFormat
import java.util.Locale

private data class MemoryPromptIdea(
    val label: String,
    val starterText: String,
    val tag: MemoryTag
)

private val MemoryPromptIdeas = listOf(
    MemoryPromptIdea("Something funny", "Made us all laugh today: ", MemoryTag.LAUGH),
    MemoryPromptIdea("Grateful for", "So thankful today for ", MemoryTag.GRATITUDE),
    MemoryPromptIdea("Kind moment", "Big shoutout to ", MemoryTag.KINDNESS),
    MemoryPromptIdea("Tiny win", "Small milestone we celebrated: ", MemoryTag.MILESTONE)
)

@Composable
fun MemoryJarScreen(
    family: FamilyHub,
    memories: List<MemoryNote>,
    currentUserId: String,
    spotlightMemory: MemoryNote?,
    onPullRandomMemory: () -> Unit,
    onDismissSpotlight: () -> Unit,
    onAddMemory: (message: String, tag: MemoryTag) -> Unit,
    onToggleHeart: (MemoryNote) -> Unit,
    onDeleteMemory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTag by remember { mutableStateOf<MemoryTag?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val filteredMemories = remember(memories, selectedTag) {
        if (selectedTag == null) memories
        else memories.filter { MemoryTag.fromRaw(it.tag) == selectedTag }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Drop a Note") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_memory_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MemoryJarHeroCard(
                    noteCount = memories.size,
                    onPullRandom = onPullRandomMemory
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTag == null,
                            onClick = { selectedTag = null },
                            label = { Text("All Notes") }
                        )
                    }
                    items(MemoryTag.entries) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag.label) }
                        )
                    }
                }
            }

            if (filteredMemories.isEmpty()) {
                item {
                    EmptyHearthState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "The Memory Jar is ready",
                        subtitle = "Capture today's gratitude, a funny dinner quote, or a tiny milestone to revisit later."
                    )
                }
            } else {
                items(filteredMemories, key = { it.id }) { note ->
                    MemoryNoteCard(
                        note = note,
                        isLikedByMe = currentUserId in note.likedByUids,
                        canDelete = note.authorUid == currentUserId || family.ownerId == currentUserId,
                        onToggleHeart = { onToggleHeart(note) },
                        onDelete = { onDeleteMemory(note.id) }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddMemoryBottomSheet(
            onDismiss = { showAddSheet = false },
            onSubmit = { msg, tag ->
                onAddMemory(msg, tag)
                showAddSheet = false
            }
        )
    }

    if (spotlightMemory != null) {
        MemorySpotlightDialog(
            note = spotlightMemory,
            onDrawAnother = onPullRandomMemory,
            onDismiss = onDismissSpotlight
        )
    }
}

@Composable
private fun MemoryJarHeroCard(
    noteCount: Int,
    onPullRandom: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_memory_jar),
                contentDescription = "Glass family gratitude and memory jar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(MaterialTheme.shapes.large)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Gratitude & Memory Jar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$noteCount ${if (noteCount == 1) "note" else "notes"} tucked inside",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onPullRandom,
                    shape = CircleShape,
                    modifier = Modifier.testTag("pull_random_memory_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.pull_random_memory))
                }
            }
        }
    }
}

@Composable
private fun MemoryNoteCard(
    note: MemoryNote,
    isLikedByMe: Boolean,
    canDelete: Boolean,
    onToggleHeart: () -> Unit,
    onDelete: () -> Unit
) {
    val colorToken = HearthColorToken.fromRaw(note.authorColor)
    val tag = MemoryTag.fromRaw(note.tag)
    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val dateLabel = note.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Today"
    val isDark = isSystemInDarkTheme()
    val tintAlpha = if (isDark) 0.16f else 0.58f

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, colorToken.color.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorToken.softTint.copy(alpha = tintAlpha),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MemberAvatarBadge(
                        name = note.authorName,
                        colorToken = colorToken,
                        size = 34.dp
                    )
                    Column {
                        Text(
                            text = note.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = colorToken.color.copy(alpha = 0.12f),
                    shape = CircleShape
                ) {
                    Text(
                        text = tag.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorToken.color,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "“${note.message}”",
                style = MaterialTheme.typography.titleMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleHeart,
                        modifier = Modifier.testTag("heart_memory_${note.id}")
                    ) {
                        Icon(
                            imageVector = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isLikedByMe) "Remove heart" else "Heart memory",
                            tint = if (isLikedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${note.heartsCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete memory note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemorySpotlightDialog(
    note: MemoryNote,
    onDrawAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorToken = HearthColorToken.fromRaw(note.authorColor)
    var popped by remember(note.id) { mutableStateOf(false) }
    LaunchedEffect(note.id) { popped = true }
    val popScale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "memorySpotlightPop"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.graphicsLayer(scaleX = popScale, scaleY = popScale),
        icon = {
            MemberAvatarBadge(
                name = note.authorName,
                colorToken = colorToken,
                size = 48.dp
            )
        },
        title = {
            Text(
                text = "From ${note.authorName}",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "“${note.message}”",
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = MemoryTag.fromRaw(note.tag).label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onDrawAnother) {
                Text("Draw Another")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMemoryBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (message: String, tag: MemoryTag) -> Unit
) {
    var message by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf(MemoryTag.GRATITUDE) }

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
                text = "Drop a Note in the Jar",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Need a spark?",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MemoryPromptIdeas, key = { it.label }) { prompt ->
                        AssistChip(
                            onClick = {
                                message = prompt.starterText
                                selectedTag = prompt.tag
                            },
                            label = { Text(prompt.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(500) },
                label = { Text("What made today special?") },
                placeholder = { Text("e.g., Thankful for Leo helping bake banana bread...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_memory_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Memory Tag", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryTag.entries.forEach { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = tag },
                            label = { Text(tag.label) }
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
                    onClick = { onSubmit(message, selectedTag) },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.testTag("save_memory_button")
                ) {
                    Text("Tuck into Jar")
                }
            }
        }
    }
}
