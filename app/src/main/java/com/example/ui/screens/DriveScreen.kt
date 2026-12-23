package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CameraMode
import com.example.data.CargoJobPhase
import com.example.data.ControlElementLayout
import com.example.data.ControlSettings
import com.example.data.CustomHudLayout
import com.example.data.GraphicsSettings
import com.example.data.MexicoRoute
import com.example.data.MusicPlayerState
import com.example.data.PedalControlMode
import com.example.data.SteeringControlMode
import com.example.data.TrailerCouplingPhase
import com.example.data.TrailerType
import com.example.data.TransmissionMode
import com.example.data.WeatherMode
import com.example.renderer.TruckGLRenderer
import com.example.renderer.TruckGLViewport
import com.example.simulation.BlinkerState
import com.example.simulation.FuelHoseState
import com.example.simulation.MexicoRoadWorld
import com.example.simulation.MutableRoadSample
import com.example.simulation.SleepPhase
import com.example.simulation.TruckSimulationState
import com.example.simulation.WalkPhase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import com.example.ui.components.BigRigsLeftCabSwitches
import com.example.ui.components.BigRigsRightGearAndAirCluster
import com.example.ui.components.BigRigsTopHud
import com.example.ui.components.PedalsControlPad
import com.example.ui.components.SteeringControlPad
import com.example.ui.components.TruckDashboardCluster
import com.example.ui.theme.AirAlertRed
import com.example.ui.theme.CabPanel
import com.example.ui.theme.CabSlate
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SteelMuted
import kotlin.math.roundToInt

private enum class EditableHudTarget(val label: String) {
    STEERING("Volante"),
    SWITCHES("Luces/F.M."),
    GEARS("Cambios"),
    PEDALS("Pedales")
}

@Composable
fun DriveScreen(
    renderer: TruckGLRenderer?,
    roadWorld: MexicoRoadWorld? = null,
    route: MexicoRoute,
    trailer: TrailerType,
    sim: TruckSimulationState,
    fps: Int,
    cameraMode: CameraMode,
    freeCamZoom: Float,
    graphics: GraphicsSettings,
    controls: ControlSettings,
    musicState: MusicPlayerState,
    isPaused: Boolean,
    lastAutoSaveEpochMs: Long = 0L,
    onCabLookDelta: (Float, Float) -> Unit,
    onZoomDelta: (Float) -> Unit,
    onCycleCamera: () -> Unit,
    onToggleIgnition: () -> Unit,
    onToggleHood: () -> Unit = {},
    onExitTruck: () -> Unit,
    onEnterTruck: () -> Unit,
    onWalkMoveChanged: (Float, Float) -> Unit,
    onInspectService: () -> Unit,
    onJumpInspectZone: (Float, Float, Float, String) -> Unit,
    onSleepInCab: () -> Unit,
    onRepairTruck: () -> Unit,
    onGrabFuelHose: () -> Unit,
    onHangFuelHose: () -> Unit,
    onRefuelHoldChanged: (Boolean) -> Unit,
    onJumpToFuelPump: () -> Unit,
    onResetCabView: () -> Unit,
    onSteerChanged: (Float) -> Unit,
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    onClutchChanged: (Float) -> Unit,
    onHornChanged: (Boolean) -> Unit,
    onToggleBlinker: (BlinkerState) -> Unit,
    onToggleHazards: () -> Unit,
    onCycleHeadlights: () -> Unit,
    onToggleFogLights: () -> Unit,
    onToggleBeaconLights: () -> Unit,
    onToggleCabDomeLight: () -> Unit,
    onCycleWipers: () -> Unit,
    onCycleWeather: () -> Unit = {},
    onPerformCargoAction: () -> Unit,
    onToggleCruise: () -> Unit = {},
    onAdjustCruiseSpeed: (Float) -> Unit = {},
    onConnectHoses: () -> Unit = {},
    onRaiseLandingGear: () -> Unit = {},
    onLowerLandingGear: () -> Unit = {},
    onDisconnectHoses: () -> Unit = {},
    onJumpToFifthWheel: () -> Unit = {},
    onPayPoliceFine: () -> Unit = {},
    onCycleJakeBrake: () -> Unit,
    onToggleParkingBrake: () -> Unit,
    onShiftDown: () -> Unit,
    onShiftUp: () -> Unit,
    onSetReverse: () -> Unit,
    onSetNeutral: () -> Unit,
    onSetGearDirect: (Int) -> Unit = {},
    onUpdateControls: (ControlSettings) -> Unit,
    onUpdateGraphics: (GraphicsSettings) -> Unit,
    onToggleMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExitToMenu: () -> Unit,
    soundMuted: Boolean = false,
    onToggleSoundMuted: () -> Unit = {}
) {
    var showFullMap by remember { mutableStateOf(false) }
    var isEditingControls by remember { mutableStateOf(false) }
    var selectedEditTarget by remember { mutableStateOf(EditableHudTarget.STEERING) }

    val latestControls by rememberUpdatedState(controls)
    val latestOnUpdateControls by rememberUpdatedState(onUpdateControls)

    val showClutch = controls.transmissionMode == TransmissionMode.MANUAL_CLUTCH
    val hudLayout = controls.hudLayout
    val isSleeping = sim.sleepPhase != SleepPhase.NONE
    val isWalkingMode = sim.walkPhase != WalkPhase.INSIDE_CAB

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val compactLandscape = maxHeight < 440.dp && maxWidth > 540.dp
        val density = LocalDensity.current
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }

        val commitControlOffset: (EditableHudTarget, Float, Float) -> Unit = remember {
            { target, x, y ->
                val cur = latestControls
                val hl = cur.hudLayout
                val updated = when (target) {
                    EditableHudTarget.STEERING -> hl.copy(steering = hl.steering.copy(offsetX = x, offsetY = y))
                    EditableHudTarget.SWITCHES -> hl.copy(switches = hl.switches.copy(offsetX = x, offsetY = y))
                    EditableHudTarget.GEARS -> hl.copy(gears = hl.gears.copy(offsetX = x, offsetY = y))
                    EditableHudTarget.PEDALS -> hl.copy(pedals = hl.pedals.copy(offsetX = x, offsetY = y))
                }
                latestOnUpdateControls(cur.copy(hudLayout = updated))
            }
        }

        if (renderer != null) {
            TruckGLViewport(
                renderer = renderer,
                renderScale = graphics.renderScale,
                onCabLookDelta = onCabLookDelta,
                onZoomDelta = onZoomDelta,
                enableTouchHandlers = false,
                modifier = Modifier.fillMaxSize()
            )
            // Pure Compose multi-touch camera-look & pinch-zoom layer so holding the walking joystick
            // or any steering/pedal/switch button NEVER blocks rotating the camera with another finger!
            val latestLookDelta by rememberUpdatedState(onCabLookDelta)
            val latestZoomDelta by rememberUpdatedState(onZoomDelta)
            val latestDisableLook by rememberUpdatedState(isEditingControls || isSleeping)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            var activeLookId: PointerId? = null
                            var lastLookPos = Offset.Zero
                            var lastPinchDist = 0f
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                if (latestDisableLook) {
                                    activeLookId = null
                                    lastPinchDist = 0f
                                    continue
                                }
                                val pressed = event.changes.filter { it.pressed && !it.isConsumed }
                                if (pressed.isEmpty()) {
                                    activeLookId = null
                                    lastPinchDist = 0f
                                    continue
                                }
                                if (pressed.size >= 2) {
                                    val p0 = pressed[0].position
                                    val p1 = pressed[1].position
                                    val dist = hypot(p1.x - p0.x, p1.y - p0.y)
                                    if (lastPinchDist > 10f && dist > 10f) {
                                        val factor = (dist / lastPinchDist).coerceIn(0.85f, 1.18f)
                                        if (abs(factor - 1f) > 0.012f) {
                                            latestZoomDelta(factor)
                                        }
                                    }
                                    lastPinchDist = dist
                                    activeLookId = pressed[0].id
                                    lastLookPos = pressed[0].position
                                    pressed.forEach { it.consume() }
                                } else {
                                    lastPinchDist = 0f
                                    val p = pressed[0]
                                    if (activeLookId != p.id) {
                                        activeLookId = p.id
                                        lastLookPos = p.position
                                    } else {
                                        val dx = p.position.x - lastLookPos.x
                                        val dy = p.position.y - lastLookPos.y
                                        lastLookPos = p.position
                                        if (abs(dx) > 0.1f || abs(dy) > 0.1f) {
                                            latestLookDelta(dx * 0.28f, -dy * 0.20f)
                                        }
                                    }
                                    p.consume()
                                }
                            }
                        }
                    }
            )
        }

        // Blinding sun glare burst, volumetric shafts & subtle lens flare ghosts when facing the sun
        if (renderer != null && !isSleeping && !isEditingControls) {
            SunGlareOverlay(
                renderer = renderer,
                isPaused = isPaused,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Animated rain droplets strictly on 3D cab windshield glass (cleared dynamically by left/right wiper arcs)
        if (cameraMode == CameraMode.CAB_DRIVER && !isWalkingMode && !isSleeping && !isEditingControls && sim.rainIntensity > 0.05f) {
            WindshieldRainOverlay(
                renderer = renderer,
                rainIntensity = sim.rainIntensity,
                speedKmh = sim.speedKmh,
                wiperAngleNorm = sim.wiperAngleNorm,
                wipersOn = sim.wipersOn,
                isPaused = isPaused,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Eyelid blackout overlay during 3D Sleep animation
        if (sim.sleepEyelidAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = sim.sleepEyelidAlpha.coerceIn(0f, 1f)))
            )
        }

        if (isSleeping) {
            val sleepLabel = when (sim.sleepPhase) {
                SleepPhase.STANDING_UP -> "Levantándose del asiento..."
                SleepPhase.LYING_DOWN -> "Acostándose en el camarote..."
                SleepPhase.SLEEPING -> "Durmiendo en el camarote... Descanso 100%"
                SleepPhase.WAKING_UP -> "Despertando y levantándose..."
                SleepPhase.SITTING_BACK -> "Sentándose frente al volante..."
                SleepPhase.NONE -> ""
            }
            Surface(
                color = CabSlate.copy(alpha = 0.86f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = sleepLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = SkyCyan,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        // Top HUD (hidden while sleeping or editing controls)
        if (!isSleeping && !isEditingControls) {
            BigRigsTopHud(
                route = route,
                sim = sim,
                fps = fps,
                showFps = graphics.showFpsCounter,
                cameraMode = cameraMode,
                musicState = musicState,
                roadWorld = roadWorld,
                onOpenFullMap = { showFullMap = true },
                onCycleCamera = onCycleCamera,
                onToggleIgnition = onToggleIgnition,
                onExitTruck = onExitTruck,
                onSleepInCab = onSleepInCab,
                onToggleMusic = onToggleMusic,
                onNextMusic = onNextMusic,
                onRefuelAndRepair = {
                    // Repair quick service; diesel refueling is manual (exit cab -> grab pump hose -> fill tank)
                    onRepairTruck()
                    onExitTruck()
                },
                onPause = { onPauseChanged(true) },
                soundMuted = soundMuted,
                onToggleSoundMuted = onToggleSoundMuted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            )
        }

        // Live Custom Control Editor Bar
        if (isEditingControls && !isWalkingMode) {
            val activeLayout = when (selectedEditTarget) {
                EditableHudTarget.STEERING -> hudLayout.steering
                EditableHudTarget.SWITCHES -> hudLayout.switches
                EditableHudTarget.GEARS -> hudLayout.gears
                EditableHudTarget.PEDALS -> hudLayout.pedals
            }
            Surface(
                color = CabSlate.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, DieselAmber),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(8.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Arrastra los controles • ${selectedEditTarget.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DieselAmber
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = {
                                onUpdateControls(controls.copy(hudLayout = CustomHudLayout()))
                            }) {
                                Text("Restaurar", color = SkyCyan)
                            }
                            Button(
                                onClick = { isEditingControls = false },
                                colors = ButtonDefaults.buttonColors(containerColor = HighwayGreen, contentColor = Color(0xFF002013))
                            ) {
                                Text("Guardar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        EditableHudTarget.entries.forEach { tgt ->
                            val sel = selectedEditTarget == tgt
                            Surface(
                                onClick = { selectedEditTarget = tgt },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) DieselAmber.copy(alpha = 0.25f) else CabPanel,
                                border = BorderStroke(1.dp, if (sel) DieselAmber else ChromeSilver.copy(alpha = 0.16f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(tgt.label, style = MaterialTheme.typography.labelSmall, color = if (sel) DieselAmber else ChromeSilver)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tamaño: ${(activeLayout.scale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ChromeSilver)
                            Slider(
                                value = activeLayout.scale,
                                onValueChange = { s ->
                                    val updated = activeLayout.copy(scale = s.coerceIn(0.70f, 1.40f))
                                    val hl = when (selectedEditTarget) {
                                        EditableHudTarget.STEERING -> hudLayout.copy(steering = updated)
                                        EditableHudTarget.SWITCHES -> hudLayout.copy(switches = updated)
                                        EditableHudTarget.GEARS -> hudLayout.copy(gears = updated)
                                        EditableHudTarget.PEDALS -> hudLayout.copy(pedals = updated)
                                    }
                                    onUpdateControls(controls.copy(hudLayout = hl))
                                },
                                valueRange = 0.70f..1.40f,
                                colors = SliderDefaults.colors(thumbColor = DieselAmber, activeTrackColor = DieselAmber)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Opacidad: ${(hudLayout.opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ChromeSilver)
                            Slider(
                                value = hudLayout.opacity,
                                onValueChange = { op ->
                                    onUpdateControls(controls.copy(hudLayout = hudLayout.copy(opacity = op.coerceIn(0.45f, 1.0f))))
                                },
                                valueRange = 0.45f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = SkyCyan, activeTrackColor = SkyCyan)
                            )
                        }
                    }
                }
            }
        }

        // Walk-around Exterior Inspection HUD (Door opening/closing animation + walking D-pad + Enter/Inspect)
        if (!isSleeping && isWalkingMode) {
            WalkAroundInspectionOverlay(
                sim = sim,
                onWalkMoveChanged = onWalkMoveChanged,
                onInspectService = onInspectService,
                onJumpInspectZone = onJumpInspectZone,
                onJumpToFuelPump = onJumpToFuelPump,
                onGrabFuelHose = onGrabFuelHose,
                onHangFuelHose = onHangFuelHose,
                onRefuelHoldChanged = onRefuelHoldChanged,
                onEnterTruck = onEnterTruck,
                onToggleIgnition = onToggleIgnition,
                onToggleHood = onToggleHood,
                onConnectHoses = onConnectHoses,
                onRaiseLandingGear = onRaiseLandingGear,
                onLowerLandingGear = onLowerLandingGear,
                onDisconnectHoses = onDisconnectHoses,
                onJumpToFifthWheel = onJumpToFifthWheel,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        // Bottom Driving Controls + Center Semi-Truck Speed/RPM Dashboard Cluster
        if (!isSleeping && !isWalkingMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                if (compactLandscape) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        CustomizableControlWrapper(
                            layout = hudLayout.steering,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.STEERING,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.STEERING },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.STEERING, x, y) }
                        ) {
                            SteeringControlPad(
                                mode = controls.steeringMode,
                                currentSteerNorm = sim.steeringAngleNorm,
                                onSteerChanged = onSteerChanged,
                                compactLandscape = true
                            )
                        }
                        CustomizableControlWrapper(
                            layout = hudLayout.switches,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.SWITCHES,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.SWITCHES },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.SWITCHES, x, y) }
                        ) {
                            BigRigsLeftCabSwitches(
                                sim = sim,
                                onToggleLeftBlinker = { onToggleBlinker(BlinkerState.LEFT) },
                                onToggleRightBlinker = { onToggleBlinker(BlinkerState.RIGHT) },
                                onToggleHazards = onToggleHazards,
                                onCycleHeadlights = onCycleHeadlights,
                                onToggleFogLights = onToggleFogLights,
                                onToggleBeaconLights = onToggleBeaconLights,
                                onToggleCabDomeLight = onToggleCabDomeLight,
                                onCycleWipers = onCycleWipers,
                                onCycleJakeBrake = onCycleJakeBrake,
                                onCycleWeather = onCycleWeather,
                                compactLandscape = true
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        CustomizableControlWrapper(
                            layout = hudLayout.switches,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.SWITCHES,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.SWITCHES },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.SWITCHES, x, y) }
                        ) {
                            BigRigsLeftCabSwitches(
                                sim = sim,
                                onToggleLeftBlinker = { onToggleBlinker(BlinkerState.LEFT) },
                                onToggleRightBlinker = { onToggleBlinker(BlinkerState.RIGHT) },
                                onToggleHazards = onToggleHazards,
                                onCycleHeadlights = onCycleHeadlights,
                                onToggleFogLights = onToggleFogLights,
                                onToggleBeaconLights = onToggleBeaconLights,
                                onToggleCabDomeLight = onToggleCabDomeLight,
                                onCycleWipers = onCycleWipers,
                                onCycleJakeBrake = onCycleJakeBrake,
                                onCycleWeather = onCycleWeather,
                                compactLandscape = false
                            )
                        }
                        CustomizableControlWrapper(
                            layout = hudLayout.steering,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.STEERING,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.STEERING },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.STEERING, x, y) }
                        ) {
                            SteeringControlPad(
                                mode = controls.steeringMode,
                                currentSteerNorm = sim.steeringAngleNorm,
                                onSteerChanged = onSteerChanged,
                                compactLandscape = false
                            )
                        }
                    }
                }

                // Bottom-Center: Speed/RPM Dashboard Instrument Cluster (EXTERIOR CAMERAS ONLY) + Free-Cam Zoom / Center View
                val isExteriorCam = cameraMode != CameraMode.CAB_DRIVER && cameraMode != CameraMode.CAB_SLEEPER
                if (!isEditingControls) {
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isExteriorCam) {
                            TruckDashboardCluster(
                                sim = sim,
                                compactLandscape = compactLandscape
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (cameraMode == CameraMode.FREE_ORBIT || cameraMode == CameraMode.EXTERIOR_CHASE) {
                                Surface(
                                    onClick = { onZoomDelta(0.82f) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CabSlate.copy(alpha = 0.84f),
                                    border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.30f)),
                                    modifier = Modifier.height(48.dp).testTag("btn_zoom_out")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Icon(Icons.Default.Remove, contentDescription = "Alejar cámara", tint = ChromeSilver)
                                    }
                                }
                                Surface(
                                    onClick = { onZoomDelta(1.22f) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CabSlate.copy(alpha = 0.84f),
                                    border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.55f)),
                                    modifier = Modifier.height(48.dp).testTag("btn_zoom_in")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = "Acercar cámara", tint = DieselAmber)
                                    }
                                }
                            }
                            if (cameraMode == CameraMode.CAB_DRIVER || cameraMode == CameraMode.CAB_SLEEPER || cameraMode == CameraMode.FREE_ORBIT) {
                                Surface(
                                    onClick = onResetCabView,
                                    shape = RoundedCornerShape(12.dp),
                                    color = CabSlate.copy(alpha = 0.80f),
                                    border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_center_cab_view")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        val zoomPct = (100f / freeCamZoom.coerceAtLeast(0.32f)).roundToInt()
                                        Text(
                                            text = if (cameraMode == CameraMode.FREE_ORBIT) "LIBRE ${zoomPct}%" else "VISTA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SkyCyan
                                        )
                                    }
                                }
                            }
                            if (abs(sim.speedKmh) < 10f || sim.hoodOpen) {
                                Surface(
                                    onClick = onToggleHood,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sim.hoodOpen) DieselAmber.copy(alpha = 0.28f) else CabSlate.copy(alpha = 0.82f),
                                    border = BorderStroke(1.dp, if (sim.hoodOpen) DieselAmber else ChromeSilver.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_toggle_hood")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = if (sim.hoodOpen) "Cerrar Cofre" else "Abrir Cofre",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (sim.hoodOpen) DieselAmber else ChromeSilver
                                        )
                                    }
                                }
                            }
                            if (sim.cruiseControlEnabled) {
                                Surface(
                                    onClick = { onAdjustCruiseSpeed(-5f) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CabSlate.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, HighwayGreen.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(48.dp).testTag("btn_cruise_minus")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text("-5", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HighwayGreen)
                                    }
                                }
                            }
                            Surface(
                                onClick = onToggleCruise,
                                shape = RoundedCornerShape(12.dp),
                                color = if (sim.cruiseControlEnabled) HighwayGreen.copy(alpha = 0.28f) else CabSlate.copy(alpha = 0.82f),
                                border = BorderStroke(1.2.dp, if (sim.cruiseControlEnabled) HighwayGreen else ChromeSilver.copy(alpha = 0.35f)),
                                modifier = Modifier.height(48.dp).testTag("btn_cruise_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = if (sim.cruiseControlEnabled) "CC ${sim.cruiseTargetSpeedKmh.roundToInt()}" else "CC",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sim.cruiseControlEnabled) HighwayGreen else ChromeSilver
                                    )
                                }
                            }
                            if (sim.cruiseControlEnabled) {
                                Surface(
                                    onClick = { onAdjustCruiseSpeed(5f) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CabSlate.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, HighwayGreen.copy(alpha = 0.65f)),
                                    modifier = Modifier.height(48.dp).testTag("btn_cruise_plus")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text("+5", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = HighwayGreen)
                                    }
                                }
                            }
                        }
                    }
                }

                if (compactLandscape) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        CustomizableControlWrapper(
                            layout = hudLayout.gears,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.GEARS,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.GEARS },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.GEARS, x, y) }
                        ) {
                            BigRigsRightGearAndAirCluster(
                                sim = sim,
                                showNeutralButton = controls.transmissionMode != TransmissionMode.AUTOMATIC,
                                isManualClutch = showClutch,
                                onToggleParkingBrake = onToggleParkingBrake,
                                onHornChanged = onHornChanged,
                                onSetReverse = onSetReverse,
                                onSetNeutral = onSetNeutral,
                                onSetGearDirect = onSetGearDirect,
                                onShiftDown = onShiftDown,
                                onShiftUp = onShiftUp
                            )
                        }
                        CustomizableControlWrapper(
                            layout = hudLayout.pedals,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.PEDALS,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.PEDALS },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.PEDALS, x, y) }
                        ) {
                            PedalsControlPad(
                                mode = controls.pedalMode,
                                showClutch = showClutch,
                                onThrottleChanged = onThrottleChanged,
                                onBrakeChanged = onBrakeChanged,
                                onClutchChanged = onClutchChanged,
                                compactLandscape = true
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.align(Alignment.BottomEnd),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        CustomizableControlWrapper(
                            layout = hudLayout.gears,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.GEARS,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.GEARS },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.GEARS, x, y) }
                        ) {
                            BigRigsRightGearAndAirCluster(
                                sim = sim,
                                showNeutralButton = controls.transmissionMode != TransmissionMode.AUTOMATIC,
                                isManualClutch = showClutch,
                                onToggleParkingBrake = onToggleParkingBrake,
                                onHornChanged = onHornChanged,
                                onSetReverse = onSetReverse,
                                onSetNeutral = onSetNeutral,
                                onSetGearDirect = onSetGearDirect,
                                onShiftDown = onShiftDown,
                                onShiftUp = onShiftUp
                            )
                        }
                        CustomizableControlWrapper(
                            layout = hudLayout.pedals,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.PEDALS,
                            screenWidthPx = screenWidthPx,
                            screenHeightPx = screenHeightPx,
                            onSelect = { selectedEditTarget = EditableHudTarget.PEDALS },
                            onCommitOffset = { x, y -> commitControlOffset(EditableHudTarget.PEDALS, x, y) }
                        ) {
                            PedalsControlPad(
                                mode = controls.pedalMode,
                                showClutch = showClutch,
                                onThrottleChanged = onThrottleChanged,
                                onBrakeChanged = onBrakeChanged,
                                onClutchChanged = onClutchChanged,
                                compactLandscape = false
                            )
                        }
                    }
                }
            }
        }

        // Unified Top Banner Stack (Cargo guidance, CAPUFE Toll Plaza, Checkpoints & Police Stop)
        if (!isSleeping && !isEditingControls && !showFullMap) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 60.dp, start = 12.dp, end = 12.dp)
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (sim.policeStopActive) {
                    Surface(
                        color = CabSlate.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, AirAlertRed.copy(alpha = 0.90f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ALTO DE PATRULLA FEDERAL",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AirAlertRed
                                )
                                Text(
                                    text = "${sim.policeStopReason.ifBlank { "Detención en retén federal." }} • Multa: \$${sim.policeFineMxn} MXN",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChromeSilver
                                )
                            }
                            Button(
                                onClick = onPayPoliceFine,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DieselAmber,
                                    contentColor = Color(0xFF1A1100)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("police_pay_button")
                            ) {
                                Text("Pagar y Continuar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (sim.policeNearby) {
                    Surface(
                        color = CabSlate.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.3.dp, AirAlertRed.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("police_checkpoint_badge")
                    ) {
                        Text(
                            text = "RETÉN FEDERAL • Máx ${sim.policeSpeedLimitKmh} km/h",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AirAlertRed,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                if (sim.tollBannerTimer > 0f && sim.tollPlazaName.isNotBlank()) {
                    Surface(
                        color = CabSlate.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, HighwayGreen.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("toll_paid_banner")
                    ) {
                        Text(
                            text = "CASETA ${sim.tollPlazaName} • Peaje pagado: \$${sim.tollFeeMxn} MXN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = HighwayGreen,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else if (sim.tollNearby && sim.tollPlazaName.isNotBlank()) {
                    Surface(
                        color = CabSlate.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, DieselAmber.copy(alpha = 0.80f)),
                        modifier = Modifier.testTag("toll_nearby_banner")
                    ) {
                        Text(
                            text = "PRÓXIMA CASETA: ${sim.tollPlazaName} • Cuota \$${sim.tollFeeMxn} MXN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DieselAmber,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Live loading / unloading progress banner with hard departure lock message
                if (sim.isLoadingActive) {
                    val loadPct = (sim.loadingProgress * 100f).roundToInt().coerceIn(0, 99)
                    Surface(
                        color = CabSlate.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, DieselAmber),
                        modifier = Modifier.widthIn(max = 360.dp).testTag("loading_progress_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Cargando remolque en rampa: $loadPct% • Espera para salir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = DieselAmber
                            )
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { sim.loadingProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = DieselAmber,
                                trackColor = Color(0xFF1D2938)
                            )
                        }
                    }
                } else if (sim.isUnloadingActive) {
                    val unloadPct = (sim.unloadingProgress * 100f).roundToInt().coerceIn(0, 99)
                    Surface(
                        color = CabSlate.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, SkyCyan),
                        modifier = Modifier.widthIn(max = 360.dp).testTag("unloading_progress_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Descargando remolque en rampa: $unloadPct% • Espera para desenganchar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SkyCyan
                            )
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { sim.unloadingProgress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = SkyCyan,
                                trackColor = Color(0xFF1D2938)
                            )
                        }
                    }
                }

                if (!isWalkingMode) {
                    when (sim.trailerCouplingPhase) {
                        TrailerCouplingPhase.DETACHED_AT_ORIGIN -> {
                            Surface(
                                color = CabSlate.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, DieselAmber.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = if (sim.isLoadingActive) {
                                        "Puedes alinear en reversa (${sim.tractorToKingpinMeters.roundToInt()} m) mientras termina la carga"
                                    } else {
                                        "¡Carga lista! Reversa al remolque (${sim.tractorToKingpinMeters.roundToInt()} m • ${sim.alignHeadingDiffDeg.roundToInt()}°) para enganchar"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselAmber,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                            if (sim.loadingCompleted) {
                                Button(
                                    onClick = onPerformCargoAction,
                                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGreen, contentColor = Color(0xFF002013)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_exit_to_couple")
                                ) {
                                    Text("Bajar para conectar mangueras", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> {
                            if (sim.loadingCompleted) {
                                Button(
                                    onClick = onPerformCargoAction,
                                    colors = ButtonDefaults.buttonColors(containerColor = DieselAmber, contentColor = Color(0xFF1A1100)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_exit_to_raise_legs")
                                ) {
                                    Text("Bajar para subir patas", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        TrailerCouplingPhase.COUPLED_IN_TRANSIT -> {
                            if (sim.hasCompanyBay && sim.trailerToBayMeters < 220f) {
                                Surface(
                                    color = CabSlate.copy(alpha = 0.90f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.2.dp, HighwayGreen.copy(alpha = 0.80f))
                                ) {
                                    Text(
                                        text = "Estaciona el remolque en el andén (${sim.trailerToBayMeters.roundToInt()} m • ${sim.alignHeadingDiffDeg.roundToInt()}°)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = HighwayGreen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        TrailerCouplingPhase.PARKED_IN_DROP_BAY -> {
                            Button(
                                onClick = onPerformCargoAction,
                                colors = ButtonDefaults.buttonColors(containerColor = DieselAmber, contentColor = Color(0xFF1A1100)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_exit_to_lower_legs")
                            ) {
                                Text("Bajar para bajar patas", fontWeight = FontWeight.Bold)
                            }
                        }
                        TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE -> {
                            if (sim.unloadingCompleted) {
                                Button(
                                    onClick = onPerformCargoAction,
                                    colors = ButtonDefaults.buttonColors(containerColor = AirAlertRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("btn_exit_to_uncouple")
                                ) {
                                    Text("Bajar para desenganchar", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        TrailerCouplingPhase.DELIVERED -> Unit
                    }
                }
            }
        }

        // Expandable Functional GPS Route Map Overlay
        if (showFullMap) {
            FullGpsMapOverlay(
                route = route,
                roadWorld = roadWorld,
                sim = sim,
                onDismiss = { showFullMap = false }
            )
        }
    }

    if (isPaused) {
        AlertDialog(
            onDismissRequest = { onPauseChanged(false) },
            containerColor = CabSlate,
            title = { Text(stringResource(R.string.pause_title), color = ChromeSilver) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${route.highwayCode}: ${route.originCity} → ${route.destinationCity}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelMuted
                    )
                    if (lastAutoSaveEpochMs > 0L) {
                        Text(
                            text = "● Autoguardado activo (${(sim.distanceMeters / 1000f).roundToInt()} km guardados)",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayGreen
                        )
                    }

                    Text("Espejos", style = MaterialTheme.typography.labelSmall, color = SkyCyan)

                    Surface(
                        onClick = { onUpdateGraphics(graphics.copy(mirrorsEnabled = !graphics.mirrorsEnabled)) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (graphics.mirrorsEnabled) HighwayGreen.copy(alpha = 0.20f) else CabPanel,
                        border = BorderStroke(1.dp, if (graphics.mirrorsEnabled) HighwayGreen else ChromeSilver.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = if (graphics.mirrorsEnabled) "Espejos 3D Activos: SÍ" else "Espejos 3D Activos: NO",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (graphics.mirrorsEnabled) HighwayGreen else ChromeSilver
                            )
                        }
                    }

                    Text("Caja de Cambios", style = MaterialTheme.typography.labelSmall, color = DieselAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        TransmissionMode.entries.forEach { tm ->
                            val sel = controls.transmissionMode == tm
                            Surface(
                                onClick = { onUpdateControls(controls.copy(transmissionMode = tm)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) DieselAmber.copy(alpha = 0.24f) else CabPanel,
                                border = BorderStroke(1.dp, if (sel) DieselAmber else ChromeSilver.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = when (tm) {
                                            TransmissionMode.AUTOMATIC -> "Auto"
                                            TransmissionMode.MANUAL -> "Manual"
                                            TransmissionMode.MANUAL_CLUTCH -> "Embrague"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) DieselAmber else ChromeSilver
                                    )
                                }
                            }
                        }
                    }

                    Text("Estilo de Dirección", style = MaterialTheme.typography.labelSmall, color = DieselAmber)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        SteeringControlMode.entries.forEach { m ->
                            val sel = controls.steeringMode == m
                            Surface(
                                onClick = { onUpdateControls(controls.copy(steeringMode = m)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) DieselAmber.copy(alpha = 0.25f) else CabPanel,
                                border = BorderStroke(1.dp, if (sel) DieselAmber else ChromeSilver.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = when (m) {
                                            SteeringControlMode.VIRTUAL_WHEEL -> "Volante"
                                            SteeringControlMode.TOUCH_ARROWS -> "Flechas"
                                            SteeringControlMode.STEERING_SLIDER -> "Barra"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) DieselAmber else ChromeSilver
                                    )
                                }
                            }
                        }
                    }

                    Text("Estilo de Pedales", style = MaterialTheme.typography.labelSmall, color = HighwayGreen)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        PedalControlMode.entries.forEach { p ->
                            val sel = controls.pedalMode == p
                            Surface(
                                onClick = { onUpdateControls(controls.copy(pedalMode = p)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) HighwayGreen.copy(alpha = 0.25f) else CabPanel,
                                border = BorderStroke(1.dp, if (sel) HighwayGreen else ChromeSilver.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = when (p) {
                                            PedalControlMode.SLIDING_PEDALS -> "Deslizantes"
                                            PedalControlMode.COMBINED_SLIDER -> "Único"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) HighwayGreen else ChromeSilver
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = { onPauseChanged(false) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DieselAmber, contentColor = Color(0xFF1A1100))
                    ) {
                        Text("Reanudar Ruta", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onPauseChanged(false)
                            showFullMap = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_pause_open_map")
                    ) {
                        Text("Ver Mapa Completo de la Ruta", color = HighwayGreen, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            onPauseChanged(false)
                            isEditingControls = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Personalizar Controles (Mover / Escalar)", color = SkyCyan)
                    }
                    OutlinedButton(
                        onClick = {
                            onPauseChanged(false)
                            onOpenQuickSettings()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Más Opciones Gráficas", color = ChromeSilver)
                    }
                    OutlinedButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Salir al Menú Principal", color = AirAlertRed)
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (sim.deliveryCompleted) {
        val payout = (route.basePayoutMxn * trailer.payoutMultiplier).toInt()
        AlertDialog(
            onDismissRequest = {},
            containerColor = CabSlate,
            title = { Text(stringResource(R.string.delivery_complete), color = HighwayGreen) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Descarga completada en ${route.destinationCompany} (${route.destinationCity}), completando los ${route.realWorldKm} km de la ${route.highwayCode}. Tu nueva base es ${route.destinationCity}.",
                        color = ChromeSilver
                    )
                    Text(
                        text = "Pago recibido: +$$payout MXN",
                        style = MaterialTheme.typography.titleLarge,
                        color = DieselAmber
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onExitToMenu,
                    colors = ButtonDefaults.buttonColors(containerColor = HighwayGreen, contentColor = Color(0xFF001F14))
                ) {
                    Text("Cobrar y Volver", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

}

@Composable
private fun WalkAroundInspectionOverlay(
    sim: TruckSimulationState,
    onWalkMoveChanged: (Float, Float) -> Unit,
    onInspectService: () -> Unit,
    onJumpInspectZone: (Float, Float, Float, String) -> Unit,
    onJumpToFuelPump: () -> Unit,
    onGrabFuelHose: () -> Unit,
    onHangFuelHose: () -> Unit,
    onRefuelHoldChanged: (Boolean) -> Unit,
    onEnterTruck: () -> Unit,
    onToggleIgnition: () -> Unit,
    onToggleHood: () -> Unit = {},
    onConnectHoses: () -> Unit = {},
    onRaiseLandingGear: () -> Unit = {},
    onLowerLandingGear: () -> Unit = {},
    onDisconnectHoses: () -> Unit = {},
    onJumpToFifthWheel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (sim.walkPhase != WalkPhase.WALKING_INSPECT) {
        Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
            Surface(
                color = CabSlate.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, DieselAmber.copy(alpha = 0.65f))
            ) {
                Text(
                    text = when (sim.walkPhase) {
                        WalkPhase.OPENING_DOOR_EXIT -> "Abriendo puerta del tráiler..."
                        WalkPhase.STEPPING_OUT -> "Bajando al asfalto..."
                        WalkPhase.OPENING_DOOR_ENTER -> "Abriendo puerta del conductor..."
                        WalkPhase.STEPPING_IN -> "Subiendo a la cabina..."
                        WalkPhase.CLOSING_DOOR_ENTER -> "Cerrando puerta..."
                        else -> "Transición..."
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = DieselAmber,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
        return
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Left: 360-degree analog virtual joystick for smooth character movement
        VirtualWalkJoystick(
            onMoveChanged = onWalkMoveChanged
        )

        // Right: Contextual Manual Refueling Hose controls + Inspection quick zones + Service + Climb Back In
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Contextual Manual Diesel Pump & Nozzle actions
            if (sim.nearFuelPump && sim.fuelHoseState == FuelHoseState.HOLSTERED) {
                Surface(
                    onClick = onGrabFuelHose,
                    shape = RoundedCornerShape(12.dp),
                    color = HighwayGreen.copy(alpha = 0.92f),
                    border = BorderStroke(1.4.dp, Color(0xFFB7FFD6)),
                    modifier = Modifier.height(48.dp).testTag("btn_grab_hose")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = "Agarrar manguera", tint = Color(0xFF002013), modifier = Modifier.size(18.dp))
                        Text("Agarrar manguera", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF002013))
                    }
                }
            } else if (sim.fuelHoseState != FuelHoseState.HOLSTERED) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onHangFuelHose,
                        shape = RoundedCornerShape(12.dp),
                        color = CabSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.2.dp, AirAlertRed.copy(alpha = 0.85f)),
                        modifier = Modifier.height(48.dp).testTag("btn_hang_hose")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text("Colgar manguera", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AirAlertRed)
                        }
                    }
                    if (sim.nearFuelTank) {
                        var fillPressed by remember { mutableStateOf(false) }
                        val fuelPctInt = sim.fuelPercent.roundToInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (fillPressed || sim.fuelHoseState == FuelHoseState.REFUELING) HighwayGreen else DieselAmber.copy(alpha = 0.92f),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("btn_hold_refuel")
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        fillPressed = true
                                        onRefuelHoldChanged(true)
                                        do {
                                            val ev = awaitPointerEvent()
                                        } while (ev.changes.any { it.pressed })
                                        fillPressed = false
                                        onRefuelHoldChanged(false)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.LocalGasStation, contentDescription = "Mantener para llenar diésel", tint = Color(0xFF1A1000), modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (sim.refuelCostMxn > 0) "Llenar $fuelPctInt% • \$${sim.refuelCostMxn}" else "Llenar diésel ($fuelPctInt%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A1000)
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = CabSlate.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.65f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("Lleva al Tanque", style = MaterialTheme.typography.labelSmall, color = DieselAmber)
                            }
                        }
                    }
                }
            }

            // Contextual Manual Fifth-Wheel Coupling, Air Hoses & Landing Gear Crank Controls (strictly when standing near the fifth wheel!)
            if (sim.nearCouplingZone) {
                when (sim.trailerCouplingPhase) {
                    TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                        if (sim.loadingCompleted) {
                            Surface(
                                onClick = onConnectHoses,
                                shape = RoundedCornerShape(12.dp),
                                color = HighwayGreen.copy(alpha = 0.94f),
                                border = BorderStroke(1.5.dp, Color(0xFFB7FFD6)),
                                modifier = Modifier.height(48.dp).testTag("btn_couple_hoses")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = "Conectar mangueras",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF002013)
                                    )
                                }
                            }
                        }
                    }
                    TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> {
                        if (sim.loadingCompleted) {
                            Surface(
                                onClick = onRaiseLandingGear,
                                shape = RoundedCornerShape(12.dp),
                                color = DieselAmber.copy(alpha = 0.94f),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                modifier = Modifier.height(48.dp).testTag("btn_raise_legs")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = "Subir patas del remolque",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1A1100)
                                    )
                                }
                            }
                        }
                    }
                    TrailerCouplingPhase.PARKED_IN_DROP_BAY -> {
                        Surface(
                            onClick = onLowerLandingGear,
                            shape = RoundedCornerShape(12.dp),
                            color = DieselAmber.copy(alpha = 0.94f),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier.height(48.dp).testTag("btn_lower_legs")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(
                                    text = "Bajar patas del remolque",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A1100)
                                )
                            }
                        }
                    }
                    TrailerCouplingPhase.GEAR_DOWN_NEEDS_UNCOUPLE -> {
                        if (sim.unloadingCompleted) {
                            Surface(
                                onClick = onDisconnectHoses,
                                shape = RoundedCornerShape(12.dp),
                                color = AirAlertRed.copy(alpha = 0.94f),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                modifier = Modifier.height(48.dp).testTag("btn_uncouple_hoses")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = "Desconectar y desenganchar",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }

            // Strictly proximity-based interactive buttons — hidden until walking next to each component!
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sim.nearHood) {
                    Surface(
                        onClick = onToggleHood,
                        shape = RoundedCornerShape(12.dp),
                        color = if (sim.hoodOpen) DieselAmber.copy(alpha = 0.28f) else CabSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.3.dp, if (sim.hoodOpen) DieselAmber else SkyCyan.copy(alpha = 0.75f)),
                        modifier = Modifier.height(48.dp).testTag("btn_toggle_hood_walk")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = if (sim.hoodOpen) "Cerrar Cofre" else "Abrir Cofre",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sim.hoodOpen) DieselAmber else SkyCyan
                            )
                        }
                    }
                }
                if (sim.nearServiceZone) {
                    Surface(
                        onClick = onInspectService,
                        shape = RoundedCornerShape(12.dp),
                        color = DieselAmber.copy(alpha = 0.28f),
                        border = BorderStroke(1.3.dp, DieselAmber),
                        modifier = Modifier.height(48.dp).testTag("btn_inspect_service")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Build, contentDescription = "Revisar", tint = DieselAmber, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (sim.nearHood) "Revisar Motor" else "Revisar Llantas",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DieselAmber
                            )
                        }
                    }
                }
                if (sim.nearCabDoor) {
                    Surface(
                        onClick = onToggleIgnition,
                        shape = RoundedCornerShape(12.dp),
                        color = CabSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.2.dp, if (sim.engineRunning) HighwayGreen else AirAlertRed),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                            Text(
                                text = if (sim.engineRunning) "Apagar Motor" else "Encender",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sim.engineRunning) HighwayGreen else AirAlertRed
                            )
                        }
                    }
                    Surface(
                        onClick = onEnterTruck,
                        shape = RoundedCornerShape(12.dp),
                        color = HighwayGreen.copy(alpha = 0.30f),
                        border = BorderStroke(1.4.dp, HighwayGreen),
                        modifier = Modifier.height(48.dp).testTag("btn_enter_truck")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = "Subir", tint = HighwayGreen, modifier = Modifier.size(16.dp))
                            Text("Subir", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = HighwayGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = CabSlate.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f)),
        modifier = Modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = SkyCyan)
        }
    }
}

@Composable
private fun VirtualWalkJoystick(
    onMoveChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCallback by rememberUpdatedState(onMoveChanged)
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }

    val outerSize = 132.dp
    val knobRadiusPx = with(LocalDensity.current) { 24.dp.toPx() }
    val maxTravelPx = with(LocalDensity.current) { 42.dp.toPx() }

    Box(
        modifier = modifier
            .size(outerSize)
            .testTag("walk_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)

                    fun updateKnob(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxTravelPx && dist > 0.001f) {
                            Offset(delta.x / dist * maxTravelPx, delta.y / dist * maxTravelPx)
                        } else {
                            delta
                        }
                        knobOffset = clamped
                        // Forward is -Y on screen, Left is -X on screen (walkStrafeLeftInput > 0 = left)
                        val normFwd = (-clamped.y / maxTravelPx).coerceIn(-1f, 1f)
                        val normLeft = (-clamped.x / maxTravelPx).coerceIn(-1f, 1f)
                        val deadZone = 0.08f
                        val outFwd = if (abs(normFwd) < deadZone) 0f else normFwd
                        val outLeft = if (abs(normLeft) < deadZone) 0f else normLeft
                        latestCallback(outFwd, outLeft)
                    }

                    isDragging = true
                    updateKnob(down.position)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            break
                        }
                        updateKnob(change.position)
                        change.consume()
                    }
                    isDragging = false
                    knobOffset = Offset.Zero
                    latestCallback(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val baseR = size.minDimension * 0.46f

            // Outer joystick base ring
            drawCircle(
                color = CabSlate.copy(alpha = 0.72f),
                radius = baseR,
                center = c
            )
            drawCircle(
                color = if (isDragging) SkyCyan.copy(alpha = 0.90f) else ChromeSilver.copy(alpha = 0.35f),
                radius = baseR,
                center = c,
                style = Stroke(width = if (isDragging) 3f else 2f)
            )
            // Subtle directional tick guides
            val tick = 9f
            drawLine(ChromeSilver.copy(alpha = 0.30f), Offset(c.x, c.y - baseR + 6f), Offset(c.x, c.y - baseR + 6f + tick), strokeWidth = 2f)
            drawLine(ChromeSilver.copy(alpha = 0.30f), Offset(c.x, c.y + baseR - 6f - tick), Offset(c.x, c.y + baseR - 6f), strokeWidth = 2f)
            drawLine(ChromeSilver.copy(alpha = 0.30f), Offset(c.x - baseR + 6f, c.y), Offset(c.x - baseR + 6f + tick, c.y), strokeWidth = 2f)
            drawLine(ChromeSilver.copy(alpha = 0.30f), Offset(c.x + baseR - 6f - tick, c.y), Offset(c.x + baseR - 6f, c.y), strokeWidth = 2f)

            // Thumbstick knob
            val knobCenter = c + knobOffset
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = knobRadiusPx * 1.06f,
                center = knobCenter + Offset(0f, 4f)
            )
            drawCircle(
                color = if (isDragging) SkyCyan.copy(alpha = 0.88f) else DieselAmber.copy(alpha = 0.78f),
                radius = knobRadiusPx,
                center = knobCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = knobRadiusPx * 0.45f,
                center = knobCenter - Offset(knobRadiusPx * 0.16f, knobRadiusPx * 0.16f),
                style = Stroke(width = 2f)
            )
        }
    }
}

private class GlassDrop(
    var u: Float,
    var v: Float,
    val radius: Float,
    val speedMul: Float,
    var streak: Float,
    var alpha: Float,
    var clearedCooldown: Float = 0f
)

@Composable
private fun WindshieldRainOverlay(
    renderer: TruckGLRenderer?,
    rainIntensity: Float,
    speedKmh: Float,
    wiperAngleNorm: Float,
    wipersOn: Boolean,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    // Layered translucent flowing water-sheet ribbons (no discrete circular beads)
    val sheetBands = remember {
        val rng = Random(2026)
        Array(18) { idx ->
            GlassDrop(
                u = (idx / 18f) + (rng.nextFloat() - 0.5f) * 0.04f,
                v = rng.nextFloat(),
                radius = 0.07f + rng.nextFloat() * 0.10f, // Normalized ribbon width
                speedMul = 0.45f + rng.nextFloat() * 0.90f,
                streak = 0.34f + rng.nextFloat() * 0.42f, // Normalized vertical flow length
                alpha = 0.14f + rng.nextFloat() * 0.16f,
                clearedCooldown = rng.nextFloat() * 6.28318f // Phase offset for gentle lateral wave
            )
        }
    }
    // Polar arc clarity memory for left & right wiper blades (-84 deg to +24 deg -> 36 smooth slots)
    val arcSlots = 36
    val leftClearMap = remember { FloatArray(arcSlots) }
    val rightClearMap = remember { FloatArray(arcSlots) }
    val clipGlassPath = remember { Path() }
    var flowTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }
    val latestRenderer by rememberUpdatedState(renderer)
    val latestIntensity by rememberUpdatedState(rainIntensity)
    val latestSpeed by rememberUpdatedState(speedKmh)
    val latestWiper by rememberUpdatedState(wiperAngleNorm)
    val latestWipersOn by rememberUpdatedState(wipersOn)
    val latestPaused by rememberUpdatedState(isPaused)

    LaunchedEffect(Unit) {
        var lastNs = System.nanoTime()
        while (true) {
            withFrameNanos { now ->
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = now
                if (latestPaused) return@withFrameNanos

                val intensity = latestIntensity.coerceIn(0f, 1f)
                val speedFactor = (0.35f + latestSpeed / 58f).coerceIn(0.35f, 2.2f)
                flowTime += dt * (0.85f + intensity * 1.45f) * speedFactor

                for (i in sheetBands.indices) {
                    val b = sheetBands[i]
                    b.v += dt * (0.30f + intensity * 0.55f) * b.speedMul * speedFactor
                    if (b.v - b.streak > 1.08f) {
                        b.v = -0.06f - (i % 4) * 0.07f
                    }
                }

                // Refill cleared wiper arcs continuously as thick water pours back over the glass
                val refillRate = (0.34f + intensity * 0.62f) * (0.75f + (latestSpeed / 120f).coerceAtMost(0.65f))
                for (s in 0 until arcSlots) {
                    leftClearMap[s] = (leftClearMap[s] - refillRate * dt).coerceAtLeast(0f)
                    rightClearMap[s] = (rightClearMap[s] - refillRate * dt).coerceAtLeast(0f)
                }

                if (latestWipersOn) {
                    val slotF = ((latestWiper + 1f) * 0.5f * (arcSlots - 1)).coerceIn(0f, (arcSlots - 1).toFloat())
                    val center = slotF.toInt()
                    for (off in -2..2) {
                        val idx = center + off
                        if (idx in 0 until arcSlots) {
                            val clearAmt = if (abs(off) <= 1) 1.0f else 0.72f
                            if (clearAmt > leftClearMap[idx]) leftClearMap[idx] = clearAmt
                            if (clearAmt > rightClearMap[idx]) rightClearMap[idx] = clearAmt
                        }
                    }
                }
                frameTick++
            }
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        if (frameTick < 0) return@Canvas
        val quad = renderer?.windshieldScreenQuad ?: return@Canvas
        val w = size.width
        val h = size.height

        val tlX = quad[0] * w; val tlY = quad[1] * h
        val trX = quad[2] * w; val trY = quad[3] * h
        val brX = quad[4] * w; val brY = quad[5] * h
        val blX = quad[6] * w; val blY = quad[7] * h

        val minX = minOf(tlX, trX, brX, blX)
        val maxX = maxOf(tlX, trX, brX, blX)
        val minY = minOf(tlY, trY, brY, blY)
        val maxY = maxOf(tlY, trY, brY, blY)
        if (maxX < 0f || minX > w || maxY < 0f || minY > h) return@Canvas
        val spanW = (maxX - minX).coerceAtLeast(24f)
        val spanH = (maxY - minY).coerceAtLeast(24f)

        clipGlassPath.rewind()
        clipGlassPath.moveTo(tlX, tlY)
        clipGlassPath.lineTo(trX, trY)
        clipGlassPath.lineTo(brX, brY)
        clipGlassPath.lineTo(blX, blY)
        clipGlassPath.close()

        val intensity = rainIntensity.coerceIn(0f, 1f)
        val wetTintAlpha = (0.06f + intensity * 0.14f).coerceIn(0f, 0.22f)
        val shimmer = sin(flowTime * 1.9f) * 0.015f

        clipPath(clipGlassPath) {
            // 1. Transparent dark-blue wet glass tint (ZERO milky white film — keeps world visible & soaked)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1622).copy(alpha = (wetTintAlpha * 1.15f + shimmer).coerceIn(0f, 0.24f)),
                        Color(0xFF102233).copy(alpha = (wetTintAlpha * 0.65f).coerceIn(0f, 0.16f)),
                        Color(0xFF081420).copy(alpha = (wetTintAlpha * 1.05f - shimmer).coerceIn(0f, 0.22f))
                    ),
                    startY = minY,
                    endY = maxY
                ),
                topLeft = Offset(minX, minY),
                size = androidx.compose.ui.geometry.Size(spanW, spanH)
            )

            // 2. Soft transparent refractive water patches (cool dark-edge lens warping feel, never white haze)
            for (p in 0 until 8) {
                val uDrift = ((p * 0.135f + 0.06f + sin(flowTime * 0.45f + p * 1.4f) * 0.05f)).coerceIn(0.05f, 0.95f)
                val vDrift = ((p * 0.19f + flowTime * (0.11f + (p % 3) * 0.035f)) % 1.0f)
                val cx = minX + spanW * uDrift
                val cy = minY + spanH * vDrift
                val rad = spanW * (0.09f + (p % 3) * 0.045f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF0D1E2E).copy(alpha = 0.05f + intensity * 0.06f),
                            Color(0xFF4F82A8).copy(alpha = 0.04f + intensity * 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = rad
                    ),
                    radius = rad,
                    center = Offset(cx, cy)
                )
            }

            // 3. Clear glassy flowing water rivulets & refraction streaks with faint dark rim + specular edge
            val windShear = (speedKmh / 140f).coerceIn(0f, 0.14f)
            for (i in sheetBands.indices) {
                val b = sheetBands[i]
                val uWave = (b.u + sin(flowTime * 1.8f + b.clearedCooldown) * 0.016f).coerceIn(0f, 1f)
                val vEnd = b.v.coerceIn(-0.1f, 1.15f)
                val vStart = (b.v - b.streak * 0.85f).coerceIn(-0.2f, 1.15f)
                val uTop = (uWave - (if (uWave < 0.5f) -1f else 1f) * windShear * 0.35f).coerceIn(0f, 1f)

                val topX = tlX + (trX - tlX) * uTop
                val topY = tlY + (trY - tlY) * uTop
                val botX = blX + (brX - blX) * uWave
                val botY = blY + (brY - blY) * uWave
                val p0 = Offset(topX + (botX - topX) * vStart, topY + (botY - topY) * vStart)
                val p1 = Offset(topX + (botX - topX) * vEnd, topY + (botY - topY) * vEnd)
                val streamW = (b.radius * spanW * 0.42f).coerceIn(4f, 22f)
                val rimAlpha = (0.10f + intensity * 0.16f).coerceIn(0f, 0.28f)

                // Soft dark refraction shadow edge
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF07131E).copy(alpha = rimAlpha * 0.85f),
                            Color(0xFF0B1C2B).copy(alpha = rimAlpha * 0.55f),
                            Color.Transparent
                        ),
                        start = Offset(p0.x + 1.5f, p0.y),
                        end = Offset(p1.x + 1.5f, p1.y)
                    ),
                    start = Offset(p0.x + 1.5f, p0.y),
                    end = Offset(p1.x + 1.5f, p1.y),
                    strokeWidth = streamW * 1.15f,
                    cap = StrokeCap.Round
                )
                // Crisp clear glassy interior glint
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF9ACAE8).copy(alpha = rimAlpha * 0.62f),
                            Color(0xFFCDE9FC).copy(alpha = rimAlpha * 0.38f),
                            Color.Transparent
                        ),
                        start = p0,
                        end = p1
                    ),
                    start = p0,
                    end = p1,
                    strokeWidth = (streamW * 0.36f).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round
                )
                // Leading water bead with transparent center, dark rim & tiny sky highlight
                val beadR = (streamW * 0.42f).coerceIn(2.5f, 8.5f)
                drawCircle(
                    color = Color(0xFF0A1B2A).copy(alpha = rimAlpha * 0.95f),
                    radius = beadR,
                    center = p1
                )
                drawCircle(
                    color = Color(0xFF9CD0F2).copy(alpha = rimAlpha * 0.72f),
                    radius = beadR * 0.44f,
                    center = Offset(p1.x - beadR * 0.25f, p1.y - beadR * 0.25f)
                )
            }

            // 4. Crisp squeegee-cleared fan arcs erased smoothly through the wet film (DstOut)
            val pivots = renderer.wiperPivotsScreen
            val lpX = (pivots?.get(0) ?: 0.36f) * w
            val lpY = (pivots?.get(1) ?: 0.62f) * h
            val rpX = (pivots?.get(2) ?: 0.72f) * w
            val rpY = (pivots?.get(3) ?: 0.62f) * h
            val bladeLen = spanH * 0.96f
            val innerStart = spanH * 0.08f
            val strokeW = (spanW / arcSlots) * 2.25f

            for (s in 0 until arcSlots) {
                val lClear = leftClearMap[s]
                val rClear = rightClearMap[s]
                if (lClear <= 0.02f && rClear <= 0.02f) continue
                val norm = (s.toFloat() / (arcSlots - 1f)) * 2f - 1f
                val rad = Math.toRadians((-84f + (norm + 1f) * 54f).toDouble()).toFloat()
                val dx = sin(rad)
                val dy = -cos(rad)
                if (lClear > 0.02f) {
                    drawLine(
                        color = Color.Black.copy(alpha = (lClear * 0.96f).coerceIn(0f, 0.98f)),
                        start = Offset(lpX + dx * innerStart, lpY + dy * innerStart),
                        end = Offset(lpX + dx * bladeLen, lpY + dy * bladeLen),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.DstOut
                    )
                }
                if (rClear > 0.02f) {
                    drawLine(
                        color = Color.Black.copy(alpha = (rClear * 0.96f).coerceIn(0f, 0.98f)),
                        start = Offset(rpX + dx * innerStart, rpY + dy * innerStart),
                        end = Offset(rpX + dx * bladeLen, rpY + dy * bladeLen),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.DstOut
                    )
                }
            }

            // 5. Subtle translucent glassy wake ahead of moving wiper blades
            if (wipersOn) {
                val wRad = Math.toRadians((-84f + (wiperAngleNorm + 1f) * 54f).toDouble()).toFloat()
                val wdx = sin(wRad)
                val wdy = -cos(wRad)
                val wakeColor = Color(0xFFBFE2FA).copy(alpha = 0.16f + intensity * 0.18f)
                drawLine(
                    color = wakeColor,
                    start = Offset(lpX + wdx * innerStart, lpY + wdy * innerStart),
                    end = Offset(lpX + wdx * bladeLen, lpY + wdy * bladeLen),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = wakeColor,
                    start = Offset(rpX + wdx * innerStart, rpY + wdy * innerStart),
                    end = Offset(rpX + wdx * bladeLen, rpY + wdy * bladeLen),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun SunGlareOverlay(
    renderer: TruckGLRenderer,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    var sunX by remember { mutableFloatStateOf(0.5f) }
    var sunY by remember { mutableFloatStateOf(0.2f) }
    var glare by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(renderer, isPaused) {
        if (isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos {
                val target = renderer.sunGlareStrength
                glare += (target - glare) * 0.25f
                if (glare > 0.015f) {
                    sunX = renderer.sunScreenX
                    sunY = renderer.sunScreenY
                }
            }
        }
    }

    if (glare <= 0.025f) return

    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val g = glare.coerceIn(0f, 1f)
        val sx = sunX * size.width
        val sy = sunY * size.height
        val maxDim = maxOf(size.width, size.height)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        // Warm blinding atmospheric haze washing across the windshield toward the sun
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF6DC).copy(alpha = g * 0.42f),
                    Color(0xFFFFC978).copy(alpha = g * 0.20f),
                    Color.Transparent
                ),
                center = Offset(sx, sy),
                radius = maxDim * (0.55f + g * 0.35f)
            ),
            blendMode = BlendMode.Screen
        )

        // Bright solar corona burst
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (g * 0.85f).coerceAtMost(0.92f)),
                    Color(0xFFFFE59E).copy(alpha = g * 0.48f),
                    Color(0xFFFF9E44).copy(alpha = g * 0.14f),
                    Color.Transparent
                ),
                center = Offset(sx, sy),
                radius = maxDim * 0.28f
            ),
            radius = maxDim * 0.28f,
            center = Offset(sx, sy),
            blendMode = BlendMode.Screen
        )

        // Diagonal volumetric sunbeam rays radiating outward
        val rayCount = 8
        for (i in 0 until rayCount) {
            val deg = i * (360f / rayCount) + 14f
            val rayLen = maxDim * (if (i % 2 == 0) 0.52f else 0.34f)
            val rayWidth = if (i % 2 == 0) 26f + g * 18f else 14f + g * 10f
            rotate(degrees = deg, pivot = Offset(sx, sy)) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFF3C4).copy(alpha = g * (if (i % 2 == 0) 0.24f else 0.15f)),
                            Color.Transparent
                        ),
                        startX = sx,
                        endX = sx + rayLen
                    ),
                    start = Offset(sx, sy),
                    end = Offset(sx + rayLen, sy),
                    strokeWidth = rayWidth,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Screen
                )
            }
        }

        // Subtle horizontal anamorphic streak
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFE0A3).copy(alpha = g * 0.26f),
                    Color.White.copy(alpha = g * 0.42f),
                    Color(0xFFFFE0A3).copy(alpha = g * 0.26f),
                    Color.Transparent
                ),
                startX = (sx - maxDim * 0.42f),
                endX = (sx + maxDim * 0.42f)
            ),
            topLeft = Offset(sx - maxDim * 0.42f, sy - 10f),
            size = androidx.compose.ui.geometry.Size(maxDim * 0.84f, 20f),
            blendMode = BlendMode.Screen
        )

        // Chromatic lens flare ghosts along the optical axis through screen center
        val dx = cx - sx
        val dy = cy - sy
        val ghosts = listOf(
            Triple(0.45f, 32f, Color(0xFFFFD180)),
            Triple(0.88f, 18f, Color(0xFF80E5FF)),
            Triple(1.32f, 46f, Color(0xFFFFB27D)),
            Triple(1.75f, 24f, Color(0xFFC5F6FA))
        )
        for ((factor, radius, col) in ghosts) {
            val gx = sx + dx * factor
            val gy = sy + dy * factor
            drawCircle(
                color = col.copy(alpha = g * 0.16f),
                radius = radius,
                center = Offset(gx, gy),
                blendMode = BlendMode.Screen
            )
            drawCircle(
                color = col.copy(alpha = g * 0.22f),
                radius = radius,
                center = Offset(gx, gy),
                style = Stroke(width = 1.6f),
                blendMode = BlendMode.Screen
            )
        }
    }
}

@Composable
private fun FullGpsMapOverlay(
    route: MexicoRoute,
    roadWorld: MexicoRoadWorld?,
    sim: TruckSimulationState,
    onDismiss: () -> Unit
) {
    val roadSample = remember { MutableRoadSample() }
    var isExpanded by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var followTruck by remember { mutableStateOf(true) }

    val drivenKm = (sim.distanceMeters / 1000f).roundToInt().coerceAtMost(route.realWorldKm)
    val remainingKm = (route.realWorldKm - drivenKm).coerceAtLeast(0)
    val progressPct = (sim.progressFraction * 100f).roundToInt().coerceIn(0, 100)
    val nextGas = roadWorld?.nextGasStationDistance(sim.distanceMeters) ?: -1f
    val gasText = if (nextGas >= 0f) {
        "Próx. gasolinera: ${String.format(java.util.Locale.US, "%.1f", nextGas / 1000f)} km"
    } else {
        "Sin gasolinera cercana"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE0050A12))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(if (isExpanded) 6.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(if (isExpanded) 14.dp else 22.dp),
            color = Color(0xFF0E1622),
            border = BorderStroke(1.5.dp, SkyCyan.copy(alpha = 0.65f)),
            modifier = (if (isExpanded) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .height(350.dp)
            }).testTag("full_gps_map_overlay")
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(if (isExpanded) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = SkyCyan.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = route.highwayCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "${route.originCity} → ${route.destinationCity}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChromeSilver,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "$drivenKm km recorridos • Faltan $remainingKm km ($progressPct%) • $gasText",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayGreen,
                            maxLines = 1
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { isExpanded = !isExpanded },
                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.7f)),
                            modifier = Modifier.height(48.dp).testTag("btn_toggle_expand_gps_map")
                        ) {
                            Text(
                                text = if (isExpanded) "Reducir" else "Extender",
                                color = SkyCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = DieselAmber, contentColor = Color(0xFF1A1100)),
                            modifier = Modifier.height(48.dp).testTag("btn_close_full_gps_map")
                        ) {
                            Text("Cerrar", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Route completion bar
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { sim.progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = HighwayGreen,
                    trackColor = Color(0xFF1B2B3D)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF070F18), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF20384E), RoundedCornerShape(14.dp))
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val newZoom = (zoom * gestureZoom).coerceIn(1.0f, 5.0f)
                                if (gestureZoom != 1.0f) {
                                    zoom = newZoom
                                }
                                if (pan.x != 0f || pan.y != 0f) {
                                    followTruck = false
                                    panX = (panX + pan.x).coerceIn(-1200f, 1200f)
                                    panY = (panY + pan.y).coerceIn(-1200f, 1200f)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        val pts = roadWorld?.mapPoints
                        if (pts.isNullOrEmpty()) return@Canvas

                        var minX = Float.MAX_VALUE
                        var maxX = -Float.MAX_VALUE
                        var minZ = Float.MAX_VALUE
                        var maxZ = -Float.MAX_VALUE
                        for ((px, pz) in pts) {
                            if (px < minX) minX = px
                            if (px > maxX) maxX = px
                            if (pz < minZ) minZ = pz
                            if (pz > maxZ) maxZ = pz
                        }
                        val spanX = (maxX - minX).coerceAtLeast(100f)
                        val spanZ = (maxZ - minZ).coerceAtLeast(100f)
                        val pad = 22f
                        val baseScale = minOf((size.width - pad * 2f) / spanX, (size.height - pad * 2f) / spanZ)
                        val scale = baseScale * zoom
                        val centerScreenX = size.width * 0.5f
                        val centerScreenY = size.height * 0.5f
                        val anchorWX = if (followTruck && zoom > 1.05f) sim.worldX else (minX + maxX) * 0.5f
                        val anchorWZ = if (followTruck && zoom > 1.05f) sim.worldZ else (minZ + maxZ) * 0.5f

                        fun toScreen(wx: Float, wz: Float): Offset = Offset(
                            centerScreenX + (wx - anchorWX) * scale + panX,
                            centerScreenY - (wz - anchorWZ) * scale + panY
                        )

                        // Subtle navigation radar grid
                        for (g in 1..6) {
                            val gx = size.width * (g / 7f)
                            val gy = size.height * (g / 7f)
                            drawLine(Color(0xFF122334), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            drawLine(Color(0xFF122334), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        }

                        // Remaining full route outline + bright cyan line
                        val splitIdx = ((pts.lastIndex) * sim.progressFraction.coerceIn(0f, 1f)).roundToInt()
                        val fullPath = Path()
                        for (i in pts.indices) {
                            val p = toScreen(pts[i].first, pts[i].second)
                            if (i == 0) fullPath.moveTo(p.x, p.y) else fullPath.lineTo(p.x, p.y)
                        }
                        drawPath(fullPath, color = Color(0xFF1A3E59), style = Stroke(width = 11f, cap = StrokeCap.Round))
                        drawPath(fullPath, color = SkyCyan.copy(alpha = 0.85f), style = Stroke(width = 4.5f, cap = StrokeCap.Round))

                        // Completed portion highlighted in vivid HighwayGreen
                        if (splitIdx >= 1) {
                            val donePath = Path()
                            for (i in 0..splitIdx.coerceAtMost(pts.lastIndex)) {
                                val p = toScreen(pts[i].first, pts[i].second)
                                if (i == 0) donePath.moveTo(p.x, p.y) else donePath.lineTo(p.x, p.y)
                            }
                            drawPath(donePath, color = HighwayGreen, style = Stroke(width = 5.5f, cap = StrokeCap.Round))
                        }

                        // Toll booths (amber diamond/ring)
                        for (tb in roadWorld.tollBoothDistances) {
                            roadWorld.sampleInto(tb, roadSample)
                            val tp = toScreen(roadSample.x, roadSample.z)
                            drawCircle(color = Color(0xFF070F18), radius = 8f, center = tp)
                            drawCircle(color = DieselAmber, radius = 6f, center = tp)
                        }

                        // Gas stations (green circle with white ring)
                        for (gs in roadWorld.gasStationDistances) {
                            roadWorld.sampleInto(gs, roadSample)
                            val gp = toScreen(roadSample.x, roadSample.z)
                            drawCircle(color = Color.White, radius = 7.5f, center = gp)
                            drawCircle(color = HighwayGreen, radius = 5.5f, center = gp)
                        }

                        // Active traffic dots across route
                        for (car in roadWorld.traffic) {
                            roadWorld.sampleInto(car.s, roadSample)
                            val cp = toScreen(roadSample.x, roadSample.z)
                            drawCircle(color = Color(0xFFFF6B6B).copy(alpha = 0.82f), radius = 3.6f, center = cp)
                        }

                        // Origin (white) & Destination (green target) markers
                        val startP = toScreen(pts.first().first, pts.first().second)
                        val endP = toScreen(pts.last().first, pts.last().second)
                        drawCircle(color = ChromeSilver, radius = 8f, center = startP)
                        drawCircle(color = Color.White, radius = 11f, center = endP, style = Stroke(width = 2.5f))
                        drawCircle(color = HighwayGreen, radius = 8.5f, center = endP)

                        // Player truck heading arrow + glow ring
                        val playerP = toScreen(sim.worldX, sim.worldZ)
                        drawCircle(color = DieselAmber.copy(alpha = 0.25f), radius = 18f, center = playerP)
                        val hRad = sim.truckHeadingRad
                        val fx = sin(hRad)
                        val fz = -cos(hRad)
                        val rx = -fz
                        val rz = fx
                        val arrow = Path().apply {
                            moveTo(playerP.x + fx * 14f, playerP.y + fz * 14f)
                            lineTo(playerP.x - fx * 9f + rx * 8.5f, playerP.y - fz * 9f + rz * 8.5f)
                            lineTo(playerP.x - fx * 9f - rx * 8.5f, playerP.y - fz * 9f - rz * 8.5f)
                            close()
                        }
                        drawPath(arrow, color = DieselAmber)
                        drawPath(arrow, color = Color.White, style = Stroke(width = 1.8f))
                    }

                    // Zoom & Re-center floating toolbar (48.dp touch targets)
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            onClick = { zoom = (zoom + 0.6f).coerceAtMost(5.0f) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xDC0E1826),
                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp).testTag("btn_map_zoom_in")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Acercar mapa", tint = ChromeSilver)
                            }
                        }
                        Surface(
                            onClick = {
                                zoom = (zoom - 0.6f).coerceAtLeast(1.0f)
                                if (zoom <= 1.05f) {
                                    panX = 0f
                                    panY = 0f
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xDC0E1826),
                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp).testTag("btn_map_zoom_out")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = "Alejar mapa", tint = ChromeSilver)
                            }
                        }
                        Surface(
                            onClick = {
                                followTruck = true
                                panX = 0f
                                panY = 0f
                                zoom = if (zoom < 1.8f) 2.2f else 1.0f
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xDC0E1826),
                            border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.7f)),
                            modifier = Modifier.height(48.dp).testTag("btn_map_center")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (zoom < 1.8f) "Seguir" else "Ver todo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselAmber
                                )
                            }
                        }
                    }

                    // Zoom indicator pill
                    Surface(
                        color = Color(0xC80A1520),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, ChromeSilver.copy(alpha = 0.3f)),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    ) {
                        Text(
                            text = "Zoom ${String.format(java.util.Locale.US, "%.1f", zoom)}x • Arrastra para mover",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = ChromeSilver.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("▲ Tu Tráiler", style = MaterialTheme.typography.labelSmall, color = DieselAmber)
                        Text("━ Recorrido", style = MaterialTheme.typography.labelSmall, color = HighwayGreen)
                        Text("━ Pendiente", style = MaterialTheme.typography.labelSmall, color = SkyCyan)
                        Text("● Gas", style = MaterialTheme.typography.labelSmall, color = HighwayGreen)
                        Text("● Caseta", style = MaterialTheme.typography.labelSmall, color = DieselAmber)
                        Text("● Tráfico", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF6B6B))
                    }
                    Text(
                        text = "Meta: ${route.destinationCity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChromeSilver,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomizableControlWrapper(
    layout: ControlElementLayout,
    opacity: Float,
    isEditing: Boolean,
    isSelected: Boolean,
    screenWidthPx: Float,
    screenHeightPx: Float,
    onSelect: () -> Unit,
    onCommitOffset: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val latestLayout by rememberUpdatedState(layout)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnCommit by rememberUpdatedState(onCommitOffset)
    val latestMaxW by rememberUpdatedState(screenWidthPx.coerceAtLeast(320f))
    val latestMaxH by rememberUpdatedState(screenHeightPx.coerceAtLeast(240f))

    val displayX = layout.offsetX + dragX
    val displayY = layout.offsetY + dragY

    Box(
        modifier = Modifier
            .offset { IntOffset(displayX.roundToInt(), displayY.roundToInt()) }
            .graphicsLayer {
                scaleX = layout.scale
                scaleY = layout.scale
                alpha = opacity
            }
            .then(
                if (isEditing) {
                    Modifier
                        .border(
                            width = if (isSelected) 2.2.dp else 1.2.dp,
                            color = if (isSelected) DieselAmber else SkyCyan.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .background(
                            if (isSelected) DieselAmber.copy(alpha = 0.14f) else SkyCyan.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(3.dp)
                } else Modifier
            )
    ) {
        content()
        if (isEditing) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(isEditing) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            latestOnSelect()
                            var accX = 0f
                            var accY = 0f
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val delta = change.positionChange()
                                change.consume()
                                val scale = latestLayout.scale.coerceAtLeast(0.5f)
                                accX += delta.x * scale
                                accY += delta.y * scale
                                dragX = accX
                                dragY = accY
                            }
                            if (accX != 0f || accY != 0f) {
                                val maxX = latestMaxW * 0.85f
                                val minY = -latestMaxH * 0.78f
                                val maxY = latestMaxH * 0.35f
                                val finalX = (latestLayout.offsetX + accX).coerceIn(-maxX, maxX)
                                val finalY = (latestLayout.offsetY + accY).coerceIn(minY, maxY)
                                dragX = 0f
                                dragY = 0f
                                latestOnCommit(finalX, finalY)
                            }
                        }
                    }
            )
        }
    }
}
