package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PedalControlMode
import com.example.data.SteeringControlMode
import com.example.ui.theme.AirAlertRed
import com.example.ui.theme.CabPanel
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SteelMuted
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun SteeringControlPad(
    mode: SteeringControlMode,
    currentSteerNorm: Float,
    onSteerChanged: (Float) -> Unit,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (mode) {
        SteeringControlMode.VIRTUAL_WHEEL -> {
            VirtualSteeringWheel(
                steerNorm = currentSteerNorm,
                onSteerChanged = onSteerChanged,
                wheelSizeDp = if (compactLandscape) 114 else 128,
                modifier = modifier
            )
        }
        SteeringControlMode.TOUCH_ARROWS -> {
            BigRigsArrowSteering(
                onSteerChanged = onSteerChanged,
                modifier = modifier
            )
        }
        SteeringControlMode.STEERING_SLIDER -> {
            HorizontalSteeringSlider(
                steerNorm = currentSteerNorm,
                onSteerChanged = onSteerChanged,
                modifier = modifier
            )
        }
    }
}

@Composable
fun VirtualSteeringWheel(
    steerNorm: Float,
    onSteerChanged: (Float) -> Unit,
    wheelSizeDp: Int = 128,
    modifier: Modifier = Modifier
) {
    var wheelAngleDeg by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val displayAngle = if (isDragging) wheelAngleDeg else steerNorm * 270f

    Box(
        modifier = modifier
            .size(wheelSizeDp.dp)
            .testTag("virtual_steering_wheel")
            .pointerInput(Unit) {
                var prevAngle = 0f
                detectDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        prevAngle = Math.toDegrees(
                            atan2((startOffset.y - cy).toDouble(), (startOffset.x - cx).toDouble())
                        ).toFloat()
                    },
                    onDragEnd = {
                        isDragging = false
                        wheelAngleDeg = 0f
                        onSteerChanged(0f)
                    },
                    onDragCancel = {
                        isDragging = false
                        wheelAngleDeg = 0f
                        onSteerChanged(0f)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val currAngle = Math.toDegrees(
                            atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                        ).toFloat()
                        var delta = currAngle - prevAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        prevAngle = currAngle
                        wheelAngleDeg = (wheelAngleDeg + delta).coerceIn(-270f, 270f)
                        onSteerChanged((wheelAngleDeg / 270f).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.43f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = Color(0x880B0F17),
                radius = radius + 8f,
                center = center
            )

            rotate(degrees = displayAngle, pivot = center) {
                // Big Rigs leather & chrome 4-spoke rim
                drawCircle(
                    color = Color(0xFF181E28),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 21f)
                )
                drawCircle(
                    color = ChromeSilver.copy(alpha = 0.55f),
                    radius = radius + 10f,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
                drawLine(
                    color = DieselAmber,
                    start = Offset(center.x, center.y - radius - 9f),
                    end = Offset(center.x, center.y - radius + 9f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                // Brushed aluminum horizontal + lower spokes
                drawLine(
                    color = ChromeSilver.copy(alpha = 0.88f),
                    start = Offset(center.x - radius + 14f, center.y + 4f),
                    end = Offset(center.x + radius - 14f, center.y + 4f),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = ChromeSilver.copy(alpha = 0.88f),
                    start = center,
                    end = Offset(center.x, center.y + radius - 14f),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color(0xFF111827), radius = 19f, center = center)
                drawCircle(color = DieselAmber, radius = 7f, center = center)
            }
        }
    }
}

@Composable
fun BigRigsArrowSteering(
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BigRigsSteerButton(
            tag = "steer_left_button",
            contentDescription = "Girar izquierda",
            onPressChange = { pressed -> onSteerChanged(if (pressed) -1f else 0f) },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = ChromeSilver,
                    modifier = Modifier.size(40.dp)
                )
            }
        )
        BigRigsSteerButton(
            tag = "steer_right_button",
            contentDescription = "Girar derecha",
            onPressChange = { pressed -> onSteerChanged(if (pressed) 1f else 0f) },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ChromeSilver,
                    modifier = Modifier.size(40.dp)
                )
            }
        )
    }
}

@Composable
private fun BigRigsSteerButton(
    tag: String,
    contentDescription: String,
    onPressChange: (Boolean) -> Unit,
    icon: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .size(width = 66.dp, height = 68.dp)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    do {
                        val ev = awaitPointerEvent()
                    } while (ev.changes.any { it.pressed })
                    pressed = false
                    onPressChange(false)
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = if (pressed) DieselAmber.copy(alpha = 0.85f) else Color(0xBA141B26),
        border = BorderStroke(1.8.dp, if (pressed) DieselAmber else ChromeSilver.copy(alpha = 0.40f))
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            icon()
        }
    }
}

@Composable
fun HorizontalSteeringSlider(
    steerNorm: Float,
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(156.dp)
            .testTag("steering_slider_box"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xBA141B26),
        border = BorderStroke(1.2.dp, ChromeSilver.copy(alpha = 0.30f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = "VOLANTE ${(steerNorm * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = SteelMuted
            )
            Slider(
                value = steerNorm,
                onValueChange = onSteerChanged,
                onValueChangeFinished = { onSteerChanged(0f) },
                valueRange = -1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = DieselAmber,
                    activeTrackColor = DieselAmber.copy(alpha = 0.65f)
                )
            )
        }
    }
}

@Composable
fun PedalsControlPad(
    mode: PedalControlMode,
    showClutch: Boolean,
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    onClutchChanged: (Float) -> Unit,
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pedalSpacing = if (showClutch) 6.dp else 8.dp
    val clutchH = if (compactLandscape) 98 else 114
    val brakeH = if (compactLandscape) 104 else 122
    val gasH = if (compactLandscape) 132 else 154
    when (mode) {
        PedalControlMode.SLIDING_PEDALS -> {
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(pedalSpacing),
                verticalAlignment = Alignment.Bottom
            ) {
                if (showClutch) {
                    BigRigsSlidingPedal(
                        title = "EMBR",
                        accentColor = DieselAmber,
                        widthDp = 52,
                        heightDp = clutchH,
                        testTag = "sliding_clutch_pedal",
                        onValueChanged = onClutchChanged
                    )
                }
                BigRigsSlidingPedal(
                    title = "FRENO",
                    accentColor = AirAlertRed,
                    widthDp = if (showClutch) 54 else 62,
                    heightDp = brakeH,
                    testTag = "sliding_brake_pedal",
                    onValueChanged = onBrakeChanged
                )
                BigRigsSlidingPedal(
                    title = "ACEL",
                    accentColor = HighwayGreen,
                    widthDp = if (showClutch) 52 else 58,
                    heightDp = gasH,
                    testTag = "sliding_gas_pedal",
                    onValueChanged = onThrottleChanged
                )
            }
        }
        PedalControlMode.COMBINED_SLIDER -> {
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(pedalSpacing),
                verticalAlignment = Alignment.Bottom
            ) {
                if (showClutch) {
                    BigRigsSlidingPedal(
                        title = "EMBR",
                        accentColor = DieselAmber,
                        widthDp = 54,
                        heightDp = if (compactLandscape) 106 else 124,
                        testTag = "sliding_clutch_pedal",
                        onValueChanged = onClutchChanged
                    )
                }
                CombinedVerticalSlidingPedal(
                    heightDp = if (compactLandscape) 136 else 166,
                    onThrottleChanged = onThrottleChanged,
                    onBrakeChanged = onBrakeChanged
                )
            }
        }
    }
}

@Composable
fun BigRigsSlidingPedal(
    title: String,
    accentColor: Color,
    widthDp: Int,
    heightDp: Int,
    testTag: String,
    onValueChanged: (Float) -> Unit
) {
    var level by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xC8111722))
            .border(1.8.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val updateFromY: (Float) -> Unit = { y ->
                        val norm = (1f - (y / size.height.toFloat())).coerceIn(0f, 1f)
                        level = norm
                        onValueChanged(norm)
                    }
                    updateFromY(down.position.y)
                    do {
                        val event = awaitPointerEvent()
                        val pos = event.changes.firstOrNull()?.position
                        if (pos != null && event.changes.any { it.pressed }) {
                            updateFromY(pos.y)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    level = 0f
                    onValueChanged(0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Metallic pedal tread grooves (Big Rigs style)
            val grooveCount = 6
            for (g in 1..grooveCount) {
                val gy = size.height * (g.toFloat() / (grooveCount + 1))
                drawLine(
                    color = ChromeSilver.copy(alpha = 0.22f),
                    start = Offset(14f, gy),
                    end = Offset(size.width - 14f, gy),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            val fillH = size.height * level
            if (fillH > 2f) {
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.40f),
                    topLeft = Offset(3f, size.height - fillH),
                    size = Size(size.width - 6f, fillH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
            val thumbY = (size.height - 24f - (size.height - 36f) * level).coerceIn(8f, size.height - 24f)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(7f, thumbY),
                size = Size(size.width - 14f, 16f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${(level * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ChromeSilver
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = accentColor
            )
        }
    }
}

@Composable
fun CombinedVerticalSlidingPedal(
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    heightDp: Int = 166,
    modifier: Modifier = Modifier
) {
    var value by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(width = 78.dp, height = heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xC8111722))
            .border(1.8.dp, DieselAmber.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .testTag("combined_sliding_pedal")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val applyY: (Float) -> Unit = { y ->
                        val norm = ((0.5f - (y / size.height.toFloat())) * 2f).coerceIn(-1f, 1f)
                        value = norm
                        if (norm >= 0f) {
                            onThrottleChanged(norm)
                            onBrakeChanged(0f)
                        } else {
                            onThrottleChanged(0f)
                            onBrakeChanged(-norm)
                        }
                    }
                    applyY(down.position.y)
                    do {
                        val event = awaitPointerEvent()
                        val pos = event.changes.firstOrNull()?.position
                        if (pos != null && event.changes.any { it.pressed }) {
                            applyY(pos.y)
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    value = 0f
                    onThrottleChanged(0f)
                    onBrakeChanged(0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height * 0.5f
            drawLine(
                color = ChromeSilver.copy(alpha = 0.35f),
                start = Offset(8f, midY),
                end = Offset(size.width - 8f, midY),
                strokeWidth = 2f
            )
            val thumbY = midY - value * (size.height * 0.42f)
            val activeColor = if (value >= 0f) HighwayGreen else AirAlertRed
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(10f, thumbY - 12f),
                size = Size(size.width - 20f, 24f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("GAS ▲", style = MaterialTheme.typography.labelSmall, color = HighwayGreen)
            Text(
                text = if (value >= 0f) "+${(value * 100).roundToInt()}%" else "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = ChromeSilver
            )
            Text("FRENO ▼", style = MaterialTheme.typography.labelSmall, color = AirAlertRed)
        }
    }
}

@Composable
private fun BigRigsMetallicPedal(
    title: String,
    accentColor: Color,
    widthDp: Int,
    heightDp: Int,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) accentColor.copy(alpha = 0.72f) else Color(0xC8141B26))
            .border(2.dp, if (pressed) ChromeSilver else accentColor, RoundedCornerShape(14.dp))
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    do {
                        val ev = awaitPointerEvent()
                    } while (ev.changes.any { it.pressed })
                    pressed = false
                    onPressedChange(false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = 5
            for (i in 1..count) {
                val y = size.height * (i.toFloat() / (count + 1))
                drawLine(
                    color = ChromeSilver.copy(alpha = if (pressed) 0.65f else 0.28f),
                    start = Offset(12f, y),
                    end = Offset(size.width - 12f, y),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = ChromeSilver,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}

/**
 * Interactive drag/tap H-pattern manual gear shifter lever with optional range selector
 * (BAJA 1-6, MEDIA 7-12, ALTA 13-18) designed for real clutch-gated shifting.
 */
@Composable
fun ManualHPatternShifter(
    currentGear: Int,
    maxGears: Int,
    onSetGearDirect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalRanges = ((maxGears.coerceAtLeast(6) - 1) / 6) + 1
    var rangeIndex by remember(maxGears) {
        mutableIntStateOf(
            if (currentGear > 0) ((currentGear - 1) / 6).coerceIn(0, totalRanges - 1) else 0
        )
    }
    LaunchedEffect(currentGear, totalRanges) {
        if (currentGear > 0) {
            rangeIndex = ((currentGear - 1) / 6).coerceIn(0, totalRanges - 1)
        }
    }

    val latestOnSetGear by rememberUpdatedState(onSetGearDirect)
    val latestCurrentGear by rememberUpdatedState(currentGear)
    val latestRangeIndex by rememberUpdatedState(rangeIndex)
    val latestMaxGears by rememberUpdatedState(maxGears)

    var knobNormX by remember { mutableFloatStateOf(0.50f) }
    var knobNormY by remember { mutableFloatStateOf(0.50f) }
    var isDragging by remember { mutableStateOf(false) }

    val rangeBase = rangeIndex * 6
    val colXs = remember { floatArrayOf(0.14f, 0.38f, 0.62f, 0.86f) }
    val topY = 0.21f
    val midY = 0.50f
    val botY = 0.79f

    fun gearToSlot(g: Int, base: Int): Pair<Float, Float> = when {
        g < 0 -> colXs[0] to topY
        g == 0 -> colXs[1] to midY
        else -> {
            val local = ((g - 1) % 6) + 1
            val _unused = base
            when (local) {
                1 -> colXs[1] to topY
                2 -> colXs[1] to botY
                3 -> colXs[2] to topY
                4 -> colXs[2] to botY
                5 -> colXs[3] to topY
                else -> colXs[3] to botY
            }
        }
    }

    LaunchedEffect(currentGear, rangeIndex, isDragging) {
        if (!isDragging) {
            val (sx, sy) = gearToSlot(currentGear, rangeBase)
            knobNormX = sx
            knobNormY = sy
        }
    }

    fun nearestGear(nx: Float, ny: Float, base: Int, maxG: Int): Int {
        // Middle horizontal band is Neutral (except far left R if pushed slightly high)
        if (ny in 0.38f..0.62f) {
            return if (nx < 0.24f && ny < 0.44f) -1 else 0
        }
        val isTop = ny < 0.50f
        if (nx < 0.26f) {
            return if (isTop) -1 else 0
        }
        val col = when {
            nx < 0.50f -> 0
            nx < 0.74f -> 1
            else -> 2
        }
        val local = col * 2 + if (isTop) 1 else 2
        return (base + local).coerceIn(1, maxG.coerceAtLeast(1))
    }

    val rangeLabel = when {
        totalRanges <= 1 -> "1–$maxGears"
        totalRanges == 2 -> if (rangeIndex == 0) "BAJA 1–6" else "ALTA 7–$maxGears"
        else -> when (rangeIndex) {
            0 -> "BAJA 1–6"
            1 -> "MEDIA 7–12"
            else -> "ALTA 13–$maxGears"
        }
    }
    val rangeColor = when (rangeIndex) {
        0 -> DieselAmber
        1 -> Color(0xFF4FC3F7)
        else -> HighwayGreen
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (totalRanges > 1) {
            Surface(
                onClick = {
                    val nextRange = (rangeIndex + 1) % totalRanges
                    rangeIndex = nextRange
                },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC131B26),
                border = BorderStroke(1.2.dp, rangeColor.copy(alpha = 0.8f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_shifter_range")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "RANGO",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp,
                        color = ChromeSilver.copy(alpha = 0.78f)
                    )
                    Text(
                        text = rangeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = rangeColor
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(width = 166.dp, height = 116.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xDC1C2533), Color(0xEC0D131D))
                    )
                )
                .border(1.5.dp, ChromeSilver.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                .testTag("manual_h_shifter")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isDragging = true
                        var lastAttemptedGear = latestCurrentGear
                        fun handlePos(pos: Offset) {
                            val nx = (pos.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                            val ny = (pos.y / size.height.toFloat()).coerceIn(0.14f, 0.86f)
                            // Visually snap smoothly inside H channels
                            val snappedY = if (nx < 0.25f && ny > midY) midY else ny
                            knobNormX = nx
                            knobNormY = snappedY
                            val target = nearestGear(nx, ny, latestRangeIndex * 6, latestMaxGears)
                            if (target != lastAttemptedGear) {
                                lastAttemptedGear = target
                                latestOnSetGear(target)
                            }
                        }
                        handlePos(down.position)
                        down.consume()
                        do {
                            val ev = awaitPointerEvent()
                            val active = ev.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                handlePos(active.position)
                                active.consume()
                            }
                        } while (ev.changes.any { it.pressed })
                        isDragging = false
                        val (sx, sy) = gearToSlot(latestCurrentGear, latestRangeIndex * 6)
                        knobNormX = sx
                        knobNormY = sy
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val slotStroke = 15f
                val grooveBg = Color(0xFF06090F)
                val grooveRim = ChromeSilver.copy(alpha = 0.24f)

                // Horizontal neutral crossbar
                drawLine(
                    color = grooveRim,
                    start = Offset(w * colXs[0], h * midY),
                    end = Offset(w * colXs[3], h * midY),
                    strokeWidth = slotStroke + 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = grooveBg,
                    start = Offset(w * colXs[0], h * midY),
                    end = Offset(w * colXs[3], h * midY),
                    strokeWidth = slotStroke,
                    cap = StrokeCap.Round
                )

                // Vertical leg for R (top half down to neutral crossbar)
                drawLine(
                    color = grooveRim,
                    start = Offset(w * colXs[0], h * topY),
                    end = Offset(w * colXs[0], h * midY),
                    strokeWidth = slotStroke + 3f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = grooveBg,
                    start = Offset(w * colXs[0], h * topY),
                    end = Offset(w * colXs[0], h * midY),
                    strokeWidth = slotStroke,
                    cap = StrokeCap.Round
                )

                // Three full vertical legs for 1-2, 3-4, 5-6
                for (c in 1..3) {
                    val x = w * colXs[c]
                    drawLine(
                        color = grooveRim,
                        start = Offset(x, h * topY),
                        end = Offset(x, h * botY),
                        strokeWidth = slotStroke + 3f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = grooveBg,
                        start = Offset(x, h * topY),
                        end = Offset(x, h * botY),
                        strokeWidth = slotStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Metallic center rubber boot + shaft toward knob
                val baseX = w * 0.50f
                val baseY = h * 0.50f
                val kx = w * knobNormX
                val ky = h * knobNormY

                // Subtle dark shadow under knob
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = 22f,
                    center = Offset(kx + 2f, ky + 4f)
                )
                // Chrome lever shaft
                drawLine(
                    color = Color(0xFFB8C4D4),
                    start = Offset(baseX, baseY),
                    end = Offset(kx, ky),
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(baseX, baseY),
                    end = Offset(kx, ky),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )

                // Glossy truck shift knob
                val knobColor = when {
                    currentGear < 0 -> AirAlertRed
                    currentGear == 0 -> DieselAmber
                    else -> HighwayGreen
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF3E4A5C), Color(0xFF141820)),
                        center = Offset(kx - 5f, ky - 5f),
                        radius = 24f
                    ),
                    radius = 21f,
                    center = Offset(kx, ky)
                )
                drawCircle(
                    color = knobColor,
                    radius = 21f,
                    center = Offset(kx, ky),
                    style = Stroke(width = 3.2f)
                )
            }

            // Crisp gear labels sitting directly above/below slots
            val labels = listOf(
                Triple("R", colXs[0], 0.03f) to (currentGear < 0),
                Triple("${rangeBase + 1}", colXs[1], 0.03f) to (currentGear == rangeBase + 1),
                Triple("${rangeBase + 2}", colXs[1], 0.84f) to (currentGear == rangeBase + 2),
                Triple("${rangeBase + 3}", colXs[2], 0.03f) to (currentGear == rangeBase + 3),
                Triple("${rangeBase + 4}", colXs[2], 0.84f) to (currentGear == rangeBase + 4),
                Triple("${rangeBase + 5}", colXs[3], 0.03f) to (currentGear == rangeBase + 5),
                Triple("${rangeBase + 6}", colXs[3], 0.84f) to (currentGear == rangeBase + 6)
            )
            for ((spec, active) in labels) {
                val (txt, fx, fy) = spec
                val xDp = (166f * fx - 10f).dp
                val yDp = (116f * fy).dp
                Text(
                    text = txt,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        active && txt == "R" -> AirAlertRed
                        active -> HighwayGreen
                        txt == "R" -> AirAlertRed.copy(alpha = 0.72f)
                        else -> ChromeSilver.copy(alpha = 0.78f)
                    },
                    modifier = Modifier
                        .offset(x = xDp, y = yDp)
                        .width(20.dp)
                )
            }

            // Current gear badge centered on the knob
            val knobText = when {
                currentGear < 0 -> "R"
                currentGear == 0 -> "N"
                else -> "$currentGear"
            }
            Text(
                text = knobText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = if (knobText.length > 1) 10.sp else 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.offset(
                    x = (166f * knobNormX - if (knobText.length > 1) 7f else 4f).dp,
                    y = (116f * knobNormY - 7f).dp
                )
            )
        }
    }
}

