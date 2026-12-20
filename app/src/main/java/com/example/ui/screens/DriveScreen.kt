package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import com.example.data.ScreenOrientationMode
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
    onUpdateControls: (ControlSettings) -> Unit,
    onUpdateGraphics: (GraphicsSettings) -> Unit,
    onToggleMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExitToMenu: () -> Unit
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
                                onToggleParkingBrake = onToggleParkingBrake,
                                onHornChanged = onHornChanged,
                                onSetReverse = onSetReverse,
                                onSetNeutral = onSetNeutral,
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
                                onToggleParkingBrake = onToggleParkingBrake,
                                onHornChanged = onHornChanged,
                                onSetReverse = onSetReverse,
                                onSetNeutral = onSetNeutral,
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

                if (!isWalkingMode) {
                    when (sim.trailerCouplingPhase) {
                        TrailerCouplingPhase.DETACHED_AT_ORIGIN -> {
                            Surface(
                                color = CabSlate.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, DieselAmber.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = "Reversa al remolque (${sim.tractorToKingpinMeters.roundToInt()} m • ${sim.alignHeadingDiffDeg.roundToInt()}°) para enganchar",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselAmber,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                            Button(
                                onClick = onPerformCargoAction,
                                colors = ButtonDefaults.buttonColors(containerColor = HighwayGreen, contentColor = Color(0xFF002013)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_exit_to_couple")
                            ) {
                                Text("Bajar para enganchar mangueras", fontWeight = FontWeight.Bold)
                            }
                        }
                        TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> {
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

                    Text("Orientación y Espejos", style = MaterialTheme.typography.labelSmall, color = SkyCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ScreenOrientationMode.entries.forEach { o ->
                            val sel = graphics.orientationMode == o
                            Surface(
                                onClick = { onUpdateGraphics(graphics.copy(orientationMode = o)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) SkyCyan.copy(alpha = 0.22f) else CabPanel,
                                border = BorderStroke(1.dp, if (sel) SkyCyan else ChromeSilver.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(o.label, style = MaterialTheme.typography.labelSmall, color = if (sel) SkyCyan else ChromeSilver)
                                }
                            }
                        }
                    }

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
                                            PedalControlMode.CLASSIC_BUTTONS -> "Big Rigs"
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

            // Contextual Manual Fifth-Wheel Coupling, Air Hoses & Landing Gear Crank Controls
            when (sim.trailerCouplingPhase) {
                TrailerCouplingPhase.ALIGNED_FOR_COUPLING -> {
                    Surface(
                        onClick = onConnectHoses,
                        shape = RoundedCornerShape(12.dp),
                        color = HighwayGreen.copy(alpha = 0.94f),
                        border = BorderStroke(1.5.dp, Color(0xFFB7FFD6)),
                        modifier = Modifier.height(48.dp).testTag("btn_couple_hoses")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = "Conectar mangueras y enganchar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF002013)
                            )
                        }
                    }
                }
                TrailerCouplingPhase.HOSES_CONNECTED_GEAR_DOWN -> {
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
                else -> Unit
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sim.nearGasStation) {
                    InspectChip("Bomba") { onJumpToFuelPump() }
                    InspectChip("Tanque") {
                        onJumpInspectZone(2.15f, -0.35f, -88f, "Tanque de diésel • Mantén 'Llenar diésel'")
                    }
                }
                InspectChip("Quinta Rueda") { onJumpToFifthWheel() }
                InspectChip("Motor") {
                    onJumpInspectZone(2.3f, 2.7f, 128f, "Inspección de motor y radiador")
                }
                InspectChip("Ejes") {
                    onJumpInspectZone(2.5f, -2.5f, 92f, "Revisión de ejes y quinta rueda")
                }
                InspectChip("Remolque") {
                    onJumpInspectZone(-2.6f, -9.8f, -68f, "Revisión de llantas y carga trasera")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onToggleIgnition,
                    shape = RoundedCornerShape(12.dp),
                    color = CabSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, if (sim.engineRunning) HighwayGreen else AirAlertRed),
                    modifier = Modifier.height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = if (sim.engineRunning) "Motor ON" else "Motor OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sim.engineRunning) HighwayGreen else AirAlertRed
                        )
                    }
                }
                Surface(
                    onClick = onToggleHood,
                    shape = RoundedCornerShape(12.dp),
                    color = if (sim.hoodOpen) DieselAmber.copy(alpha = 0.28f) else CabSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, if (sim.hoodOpen) DieselAmber else SkyCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.height(48.dp).testTag("btn_toggle_hood_walk")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        Text(
                            text = if (sim.hoodOpen) "Cerrar Cofre" else "Abrir Cofre",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sim.hoodOpen) DieselAmber else SkyCyan
                        )
                    }
                }
                Surface(
                    onClick = onInspectService,
                    shape = RoundedCornerShape(12.dp),
                    color = DieselAmber.copy(alpha = 0.25f),
                    border = BorderStroke(1.3.dp, DieselAmber),
                    modifier = Modifier.height(48.dp).testTag("btn_inspect_service")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = "Revisar", tint = DieselAmber, modifier = Modifier.size(16.dp))
                        Text("Revisar y Reparar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = DieselAmber)
                    }
                }
                Surface(
                    onClick = onEnterTruck,
                    shape = RoundedCornerShape(12.dp),
                    color = HighwayGreen.copy(alpha = 0.28f),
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
    val drops = remember {
        val rng = Random(2026)
        Array(78) {
            GlassDrop(
                u = rng.nextFloat(),
                v = rng.nextFloat(),
                radius = 2.4f + rng.nextFloat() * 4.0f,
                speedMul = 0.55f + rng.nextFloat() * 1.15f,
                streak = 6f + rng.nextFloat() * 13f,
                alpha = 0.25f + rng.nextFloat() * 0.55f,
                clearedCooldown = 0f
            )
        }
    }
    val clipGlassPath = remember { Path() }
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
                val speedFactor = (0.16f + latestSpeed / 72f).coerceIn(0.16f, 2.0f)
                val wOn = latestWipersOn
                val wiperRad = Math.toRadians((-84f + (latestWiper + 1f) * 54f).toDouble()).toFloat()
                // Exact normalized blade axis matching 3D wiper sweep (upward blade tilts screen-right for +wiperAngleNorm)
                val bladeDirX = sin(wiperRad)
                val bladeDirY = -cos(wiperRad)

                val quad = latestRenderer?.windshieldScreenQuad
                val pivots = latestRenderer?.wiperPivotsScreen

                for (i in drops.indices) {
                    val d = drops[i]
                    if (d.clearedCooldown > 0f) {
                        d.clearedCooldown = (d.clearedCooldown - dt).coerceAtLeast(0f)
                        if (d.clearedCooldown <= 0f) {
                            d.alpha = 0.16f + intensity * 0.42f
                        }
                    } else {
                        d.v += dt * (0.12f + intensity * 0.30f) * d.speedMul * speedFactor
                        d.alpha = (d.alpha + dt * (0.42f + intensity * 0.85f)).coerceAtMost(0.88f)
                        if (d.v > 1.02f) {
                            d.v = -0.04f - (i % 6) * 0.03f
                            d.u = ((d.u + 0.37f) % 1f)
                            d.alpha = 0.32f + intensity * 0.5f
                        }
                    }

                    // Accurate polar arc wiper clearing mapped directly against projected glass UV coords
                    if (wOn && d.alpha > 0.04f) {
                        val sx: Float
                        val sy: Float
                        if (quad != null) {
                            val topX = quad[0] + (quad[2] - quad[0]) * d.u
                            val topY = quad[1] + (quad[3] - quad[1]) * d.u
                            val botX = quad[6] + (quad[4] - quad[6]) * d.u
                            val botY = quad[7] + (quad[5] - quad[7]) * d.u
                            sx = topX + (botX - topX) * d.v
                            sy = topY + (botY - topY) * d.v
                        } else {
                            sx = 0.14f + d.u * 0.72f
                            sy = 0.15f + d.v * 0.42f
                        }

                        val lpX = pivots?.get(0) ?: 0.36f
                        val lpY = pivots?.get(1) ?: 0.62f
                        val rpX = pivots?.get(2) ?: 0.72f
                        val rpY = pivots?.get(3) ?: 0.62f

                        val clearedByLeft = isDropHitByWiper(sx, sy, lpX, lpY, bladeDirX, bladeDirY)
                        val clearedByRight = isDropHitByWiper(sx, sy, rpX, rpY, bladeDirX, bladeDirY)
                        if (clearedByLeft || clearedByRight) {
                            d.alpha = 0f
                            d.clearedCooldown = (0.72f - intensity * 0.25f).coerceAtLeast(0.38f) + (i % 5) * 0.11f
                        }
                    }
                }
                frameTick++
            }
        }
    }

    Canvas(modifier = modifier) {
        if (frameTick < 0) return@Canvas
        val quad = renderer?.windshieldScreenQuad ?: return@Canvas
        val w = size.width
        val h = size.height

        val tlX = quad[0] * w; val tlY = quad[1] * h
        val trX = quad[2] * w; val trY = quad[3] * h
        val brX = quad[4] * w; val brY = quad[5] * h
        val blX = quad[6] * w; val blY = quad[7] * h

        // Skip drawing if the windshield is off-screen (e.g. driver turned completely backward)
        val minX = minOf(tlX, trX, brX, blX)
        val maxX = maxOf(tlX, trX, brX, blX)
        val minY = minOf(tlY, trY, brY, blY)
        val maxY = maxOf(tlY, trY, brY, blY)
        if (maxX < 0f || minX > w || maxY < 0f || minY > h) return@Canvas

        clipGlassPath.rewind()
        clipGlassPath.moveTo(tlX, tlY)
        clipGlassPath.lineTo(trX, trY)
        clipGlassPath.lineTo(brX, brY)
        clipGlassPath.lineTo(blX, blY)
        clipGlassPath.close()

        val intensity = rainIntensity.coerceIn(0f, 1f)
        val activeCount = (20 + intensity * (drops.size - 20)).toInt().coerceIn(0, drops.size)

        clipPath(clipGlassPath) {
            for (i in 0 until activeCount) {
                val d = drops[i]
                if (d.alpha < 0.05f || d.clearedCooldown > 0.01f) continue

                val topX = tlX + (trX - tlX) * d.u
                val topY = tlY + (trY - tlY) * d.u
                val botX = blX + (brX - blX) * d.u
                val botY = blY + (brY - blY) * d.u
                val px = topX + (botX - topX) * d.v
                val py = topY + (botY - topY) * d.v
                val streakLen = d.streak * (0.55f + (speedKmh / 100f).coerceAtMost(1.7f))

                // Soft vertical rain trail strictly on glass
                drawLine(
                    color = Color(0xFFBFE6FF).copy(alpha = d.alpha * 0.34f),
                    start = Offset(px, py - streakLen),
                    end = Offset(px, py),
                    strokeWidth = d.radius * 0.62f,
                    cap = StrokeCap.Round
                )
                // Translucent outer droplet bead
                drawCircle(
                    color = Color(0xFFE0F4FF).copy(alpha = d.alpha * 0.56f),
                    radius = d.radius,
                    center = Offset(px, py)
                )
                // Bright specular highlight
                drawCircle(
                    color = Color.White.copy(alpha = d.alpha * 0.80f),
                    radius = d.radius * 0.40f,
                    center = Offset(px - d.radius * 0.28f, py - d.radius * 0.28f)
                )
            }
        }
    }
}

private fun isDropHitByWiper(
    dropX: Float,
    dropY: Float,
    pivotX: Float,
    pivotY: Float,
    bladeDirX: Float,
    bladeDirY: Float
): Boolean {
    val dx = dropX - pivotX
    val dy = dropY - pivotY
    // Project onto wiper blade arm (swept radius covers glass height)
    val along = dx * bladeDirX + dy * bladeDirY
    if (along !in 0.03f..0.49f) return false
    val perp = abs(-dx * bladeDirY + dy * bladeDirX)
    return perp < 0.056f
}

@Composable
private fun FullGpsMapOverlay(
    route: MexicoRoute,
    roadWorld: MexicoRoadWorld?,
    sim: TruckSimulationState,
    onDismiss: () -> Unit
) {
    val roadSample = remember { MutableRoadSample() }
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
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0E1622),
            border = BorderStroke(1.5.dp, SkyCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .height(370.dp)
                .testTag("full_gps_map_overlay")
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            color = HighwayGreen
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
                        .padding(10.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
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
                        val scale = minOf((size.width - pad * 2f) / spanX, (size.height - pad * 2f) / spanZ)
                        val offX = (size.width - spanX * scale) * 0.5f
                        val offY = (size.height - spanZ * scale) * 0.5f

                        fun toScreen(wx: Float, wz: Float): Offset =
                            Offset(offX + (wx - minX) * scale, size.height - (offY + (wz - minZ) * scale))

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
                            drawCircle(color = Color(0xFFFF6B6B).copy(alpha = 0.82f), radius = 3.2f, center = cp)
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
