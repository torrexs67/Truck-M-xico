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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
        PedalControlMode.CLASSIC_BUTTONS -> {
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.spacedBy(pedalSpacing),
                verticalAlignment = Alignment.Bottom
            ) {
                if (showClutch) {
                    BigRigsMetallicPedal(
                        title = "EMBR",
                        accentColor = DieselAmber,
                        widthDp = 52,
                        heightDp = if (compactLandscape) 94 else 104,
                        testTag = "classic_clutch_pedal",
                        onPressedChange = { onClutchChanged(if (it) 1f else 0f) }
                    )
                }
                BigRigsMetallicPedal(
                    title = "FRENO",
                    accentColor = AirAlertRed,
                    widthDp = if (showClutch) 54 else 64,
                    heightDp = if (compactLandscape) 96 else 106,
                    testTag = "classic_brake_pedal",
                    onPressedChange = { onBrakeChanged(if (it) 1f else 0f) }
                )
                BigRigsMetallicPedal(
                    title = "GAS",
                    accentColor = HighwayGreen,
                    widthDp = if (showClutch) 52 else 58,
                    heightDp = if (compactLandscape) 124 else 146,
                    testTag = "classic_gas_pedal",
                    onPressedChange = { onThrottleChanged(if (it) 1f else 0f) }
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
