package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HearthColorToken
import com.example.data.WheelOption
import com.example.data.WheelType
import com.example.ui.components.EmptyHearthState
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SpinWheelsScreen(
    allOptions: List<WheelOption>,
    onAddOption: (wheelType: WheelType, title: String, subtitle: String, color: HearthColorToken) -> Unit,
    onRecordWin: (WheelOption) -> Unit,
    onLogMemory: (WheelOption) -> Unit,
    onDeleteOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWheel by remember { mutableStateOf(WheelType.ADVENTURE) }
    var showAddSheet by remember { mutableStateOf(false) }
    var lastWinnerId by remember(selectedWheel) { mutableStateOf<String?>(null) }
    var savedWinnerToJar by remember(selectedWheel, lastWinnerId) { mutableStateOf(false) }
    var isSpinning by remember { mutableStateOf(false) }

    val wheelOptions = remember(allOptions, selectedWheel) {
        allOptions.filter { WheelType.fromRaw(it.wheelType) == selectedWheel }
    }
    val winnerOption = remember(wheelOptions, lastWinnerId) {
        wheelOptions.firstOrNull { it.id == lastWinnerId }
    }

    val rotationAnim = remember(selectedWheel) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    fun spinWheel() {
        if (isSpinning || wheelOptions.isEmpty()) return
        scope.launch {
            isSpinning = true
            lastWinnerId = null
            savedWinnerToJar = false
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            val sliceCount = wheelOptions.size
            val sweepAngle = 360f / sliceCount
            val winnerIndex = Random.nextInt(sliceCount)
            val sliceCenterAngle = winnerIndex * sweepAngle + sweepAngle / 2f
            // Top pointer is at 270 degrees in Canvas coordinates (0 = right, 90 = bottom, 270 = top)
            val currentMod = ((rotationAnim.value % 360f) + 360f) % 360f
            val desiredMod = ((270f - sliceCenterAngle) % 360f + 360f) % 360f
            val deltaToAlign = ((desiredMod - currentMod) + 360f) % 360f
            val jitter = Random.nextFloat() * (sweepAngle * 0.4f) - (sweepAngle * 0.2f)
            val extraTurns = 360f * (5 + Random.nextInt(3))
            val targetAngle = rotationAnim.value + extraTurns + deltaToAlign + jitter

            rotationAnim.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(
                    durationMillis = 3400,
                    easing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1f)
                )
            )
            val winner = wheelOptions[winnerIndex]
            lastWinnerId = winner.id
            isSpinning = false
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onRecordWin(winner)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_adventure_compass),
                            contentDescription = "Weekend picnic and adventure compass banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = selectedWheel.label,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = selectedWheel.headline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    WheelType.entries.forEachIndexed { index, type ->
                        val icon = when (type) {
                            WheelType.ADVENTURE -> Icons.Rounded.Explore
                            WheelType.DINNER -> Icons.Rounded.Restaurant
                            WheelType.FAMILY_NIGHT -> Icons.Rounded.SportsEsports
                        }
                        SegmentedButton(
                            selected = selectedWheel == type,
                            onClick = { if (!isSpinning) selectedWheel = type },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = WheelType.entries.size
                            ),
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("wheel_tab_${type.name.lowercase()}")
                        ) {
                            Text(
                                text = type.shortLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (wheelOptions.isEmpty()) {
                item {
                    EmptyHearthState(
                        icon = Icons.Rounded.Casino,
                        title = "Add slices to spin!",
                        subtitle = "Add 2 or more family ideas below to spin the ${selectedWheel.label} wheel."
                    )
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 340.dp)
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SpinWheelCanvas(
                            options = wheelOptions,
                            rotationDegrees = rotationAnim.value,
                            borderColor = MaterialTheme.colorScheme.surface,
                            pointerColor = MaterialTheme.colorScheme.onBackground,
                            rimColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxSize()
                        )

                        Button(
                            onClick = { spinWheel() },
                            enabled = !isSpinning && wheelOptions.isNotEmpty(),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(80.dp)
                                .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .testTag("spin_wheel_button")
                        ) {
                            Text(
                                text = if (isSpinning) "..." else stringResource(R.string.spin_the_wheel),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    AnimatedVisibility(visible = winnerOption != null) {
                        winnerOption?.let { win ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                ),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wheel_winner_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = CircleShape,
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Celebration,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Winner: ${win.title}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            if (win.subtitle.isNotBlank()) {
                                                Text(
                                                    text = win.subtitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                            Text(
                                                text = "Pinned to Home • Picked ${win.winCount} ${if (win.winCount == 1L) "time" else "times"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.78f)
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            if (!savedWinnerToJar) {
                                                savedWinnerToJar = true
                                                onLogMemory(win)
                                            }
                                        },
                                        enabled = !savedWinnerToJar,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("save_winner_to_jar_button")
                                    ) {
                                        Icon(
                                            imageVector = if (savedWinnerToJar) Icons.Rounded.Check else Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            if (savedWinnerToJar) "Saved to Memory Jar" else "Save Tonight's Pick to Memory Jar"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wheel Slices (${wheelOptions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FilledTonalButton(
                        onClick = { showAddSheet = true },
                        modifier = Modifier.testTag("add_wheel_slice_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Idea")
                    }
                }
            }

            items(wheelOptions, key = { it.id }) { option ->
                val token = HearthColorToken.fromRaw(option.colorToken)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(token.color)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (option.subtitle.isNotBlank()) {
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (option.winCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = "${option.winCount}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteOption(option.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${option.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddWheelOptionSheet(
            wheelType = selectedWheel,
            onDismiss = { showAddSheet = false },
            onSubmit = { title, subtitle, color ->
                onAddOption(selectedWheel, title, subtitle, color)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun SpinWheelCanvas(
    options: List<WheelOption>,
    rotationDegrees: Float,
    borderColor: Color,
    pointerColor: Color,
    rimColor: Color,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.argb(120, 0, 0, 0))
        }
    }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension - 32f
        val radius = diameter / 2f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 10f)
        val center = Offset(topLeft.x + radius, topLeft.y + radius)
        val sweep = 360f / options.size

        // Soft drop shadow beneath wheel
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(center.x, center.y + 8f),
                radius = radius + 20f
            ),
            radius = radius + 20f,
            center = Offset(center.x, center.y + 8f)
        )

        // Warm walnut outer bezel
        drawCircle(
            color = Color(0xFF472719),
            radius = radius + 12f,
            center = center
        )

        rotate(degrees = rotationDegrees, pivot = center) {
            options.forEachIndexed { index, option ->
                val startAngle = index * sweep
                val sliceColor = HearthColorToken.fromRaw(option.colorToken).color

                drawArc(
                    color = sliceColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = Size(diameter, diameter)
                )

                drawArc(
                    color = borderColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = 4f)
                )

                // Draw radial label text along slice bisector
                val midAngleDeg = startAngle + sweep / 2f
                val midAngleRad = Math.toRadians(midAngleDeg.toDouble())
                val textRadius = radius * 0.63f
                val tx = center.x + (textRadius * cos(midAngleRad)).toFloat()
                val ty = center.y + (textRadius * sin(midAngleRad)).toFloat()

                labelPaint.textSize = (radius * 0.105f).coerceIn(22f, 34f)
                val shortLabel = if (option.title.length > 14) {
                    option.title.take(13) + "…"
                } else {
                    option.title
                }

                drawContext.canvas.nativeCanvas.save()
                drawContext.canvas.nativeCanvas.rotate(midAngleDeg, tx, ty)
                drawContext.canvas.nativeCanvas.drawText(
                    shortLabel,
                    tx,
                    ty + labelPaint.textSize / 3f,
                    labelPaint
                )
                drawContext.canvas.nativeCanvas.restore()
            }

            // Brass rim pegs at each slice boundary
            options.indices.forEach { index ->
                val angleRad = Math.toRadians((index * sweep).toDouble())
                val pegRadius = radius + 5f
                val px = center.x + (pegRadius * cos(angleRad)).toFloat()
                val py = center.y + (pegRadius * sin(angleRad)).toFloat()
                drawCircle(
                    color = Color(0xFFFFD88D),
                    radius = 5f,
                    center = Offset(px, py)
                )
            }
        }

        // Warm gold trim ring
        drawCircle(
            color = Color(0xFFE3AE52),
            radius = radius,
            center = center,
            style = Stroke(width = 6f)
        )
        drawCircle(
            color = rimColor.copy(alpha = 0.25f),
            radius = 48.dp.toPx(),
            center = center
        )

        // Top pointer triangle
        val pointerPath = Path().apply {
            moveTo(center.x, topLeft.y + 18f)
            lineTo(center.x - 19f, topLeft.y - 16f)
            lineTo(center.x + 19f, topLeft.y - 16f)
            close()
        }
        drawPath(path = pointerPath, color = pointerColor)
        drawCircle(color = Color(0xFFFFD88D), radius = 5f, center = Offset(center.x, topLeft.y - 5f))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddWheelOptionSheet(
    wheelType: WheelType,
    onDismiss: () -> Unit,
    onSubmit: (title: String, subtitle: String, color: HearthColorToken) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(HearthColorToken.TERRACOTTA) }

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
                text = "Add ${wheelType.label} Slice",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Idea Name") },
                placeholder = {
                    Text(
                        when (wheelType) {
                            WheelType.DINNER -> "e.g., Crispy Nacho Night"
                            WheelType.FAMILY_NIGHT -> "e.g., Cozy Blanket Fort & Movie"
                            WheelType.ADVENTURE -> "e.g., Creek Stone Skipping"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_wheel_title_input")
            )

            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it.take(120) },
                label = { Text("Quick Note (Optional)") },
                placeholder = { Text("e.g., Bring extra guacamole") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Slice Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HearthColorToken.wheelChoices.forEach { token ->
                        val isSelected = selectedColor == token
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(token.color)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = "Select ${token.label} slice color" }
                                .clickable { selectedColor = token },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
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
                    onClick = { onSubmit(title, subtitle, selectedColor) },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_wheel_option_button")
                ) {
                    Text("Add to Wheel")
                }
            }
        }
    }
}
