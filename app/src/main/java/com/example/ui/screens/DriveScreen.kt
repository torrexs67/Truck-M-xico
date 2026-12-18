package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CameraMode
import com.example.data.ControlElementLayout
import com.example.data.ControlSettings
import com.example.data.CustomHudLayout
import com.example.data.GraphicsSettings
import com.example.data.MexicoRoute
import com.example.data.MusicPlayerState
import com.example.data.PedalControlMode
import com.example.data.ScreenOrientationMode
import com.example.data.SteeringControlMode
import com.example.data.TrailerType
import com.example.data.TransmissionMode
import com.example.data.WeatherMode
import com.example.renderer.TruckGLRenderer
import com.example.renderer.TruckGLViewport
import com.example.simulation.BlinkerState
import com.example.simulation.SleepPhase
import com.example.simulation.TruckSimulationState
import com.example.simulation.WalkPhase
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
    onCabLookDelta: (Float, Float) -> Unit,
    onZoomDelta: (Float) -> Unit,
    onCycleCamera: () -> Unit,
    onToggleIgnition: () -> Unit,
    onExitTruck: () -> Unit,
    onEnterTruck: () -> Unit,
    onWalkMoveChanged: (Float, Float) -> Unit,
    onInspectService: () -> Unit,
    onJumpInspectZone: (Float, Float, Float, String) -> Unit,
    onSleepInCab: () -> Unit,
    onRefuelDiesel: () -> Unit,
    onRepairTruck: () -> Unit,
    onResetCabView: () -> Unit,
    onSteerChanged: (Float) -> Unit,
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    onClutchChanged: (Float) -> Unit,
    onHornChanged: (Boolean) -> Unit,
    onToggleBlinker: (BlinkerState) -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleWipers: () -> Unit,
    onCycleJakeBrake: () -> Unit,
    onToggleParkingBrake: () -> Unit,
    onShiftDown: () -> Unit,
    onShiftUp: () -> Unit,
    onSetReverse: () -> Unit,
    onSetNeutral: () -> Unit,
    onSelectWeather: (WeatherMode) -> Unit,
    onUpdateControls: (ControlSettings) -> Unit,
    onUpdateGraphics: (GraphicsSettings) -> Unit,
    onToggleMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onPauseChanged: (Boolean) -> Unit,
    onOpenQuickSettings: () -> Unit,
    onExitToMenu: () -> Unit
) {
    var showWeatherDialog by remember { mutableStateOf(false) }
    var isEditingControls by remember { mutableStateOf(false) }
    var selectedEditTarget by remember { mutableStateOf(EditableHudTarget.STEERING) }

    val showClutch = controls.transmissionMode == TransmissionMode.MANUAL_CLUTCH
    val hudLayout = controls.hudLayout
    val isSleeping = sim.sleepPhase != SleepPhase.NONE
    val isWalkingMode = sim.walkPhase != WalkPhase.INSIDE_CAB

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val compactLandscape = maxHeight < 440.dp && maxWidth > 540.dp

        if (renderer != null) {
            TruckGLViewport(
                renderer = renderer,
                renderScale = graphics.renderScale,
                onCabLookDelta = onCabLookDelta,
                onZoomDelta = onZoomDelta,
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
                onCycleCamera = onCycleCamera,
                onToggleIgnition = onToggleIgnition,
                onExitTruck = onExitTruck,
                onSleepInCab = onSleepInCab,
                onOpenWeatherPicker = { showWeatherDialog = true },
                onToggleMusic = onToggleMusic,
                onNextMusic = onNextMusic,
                onRefuelAndRepair = {
                    onRefuelDiesel()
                    onRepairTruck()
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
                onEnterTruck = onEnterTruck,
                onToggleIgnition = onToggleIgnition,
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
                            onSelect = { selectedEditTarget = EditableHudTarget.STEERING },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    steering = hudLayout.steering.copy(offsetX = hudLayout.steering.offsetX + dx, offsetY = hudLayout.steering.offsetY + dy)
                                )))
                            }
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
                            onSelect = { selectedEditTarget = EditableHudTarget.SWITCHES },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    switches = hudLayout.switches.copy(offsetX = hudLayout.switches.offsetX + dx, offsetY = hudLayout.switches.offsetY + dy)
                                )))
                            }
                        ) {
                            BigRigsLeftCabSwitches(
                                sim = sim,
                                onToggleLeftBlinker = { onToggleBlinker(BlinkerState.LEFT) },
                                onToggleRightBlinker = { onToggleBlinker(BlinkerState.RIGHT) },
                                onToggleHeadlights = onToggleHeadlights,
                                onToggleWipers = onToggleWipers,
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
                            onSelect = { selectedEditTarget = EditableHudTarget.SWITCHES },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    switches = hudLayout.switches.copy(offsetX = hudLayout.switches.offsetX + dx, offsetY = hudLayout.switches.offsetY + dy)
                                )))
                            }
                        ) {
                            BigRigsLeftCabSwitches(
                                sim = sim,
                                onToggleLeftBlinker = { onToggleBlinker(BlinkerState.LEFT) },
                                onToggleRightBlinker = { onToggleBlinker(BlinkerState.RIGHT) },
                                onToggleHeadlights = onToggleHeadlights,
                                onToggleWipers = onToggleWipers,
                                onCycleJakeBrake = onCycleJakeBrake,
                                compactLandscape = false
                            )
                        }
                        CustomizableControlWrapper(
                            layout = hudLayout.steering,
                            opacity = hudLayout.opacity,
                            isEditing = isEditingControls,
                            isSelected = selectedEditTarget == EditableHudTarget.STEERING,
                            onSelect = { selectedEditTarget = EditableHudTarget.STEERING },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    steering = hudLayout.steering.copy(offsetX = hudLayout.steering.offsetX + dx, offsetY = hudLayout.steering.offsetY + dy)
                                )))
                            }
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
                            onSelect = { selectedEditTarget = EditableHudTarget.GEARS },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    gears = hudLayout.gears.copy(offsetX = hudLayout.gears.offsetX + dx, offsetY = hudLayout.gears.offsetY + dy)
                                )))
                            }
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
                            onSelect = { selectedEditTarget = EditableHudTarget.PEDALS },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    pedals = hudLayout.pedals.copy(offsetX = hudLayout.pedals.offsetX + dx, offsetY = hudLayout.pedals.offsetY + dy)
                                )))
                            }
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
                            onSelect = { selectedEditTarget = EditableHudTarget.GEARS },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    gears = hudLayout.gears.copy(offsetX = hudLayout.gears.offsetX + dx, offsetY = hudLayout.gears.offsetY + dy)
                                )))
                            }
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
                            onSelect = { selectedEditTarget = EditableHudTarget.PEDALS },
                            onDragDelta = { dx, dy ->
                                onUpdateControls(controls.copy(hudLayout = hudLayout.copy(
                                    pedals = hudLayout.pedals.copy(offsetX = hudLayout.pedals.offsetX + dx, offsetY = hudLayout.pedals.offsetY + dy)
                                )))
                            }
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
    }

    if (showWeatherDialog) {
        AlertDialog(
            onDismissRequest = { showWeatherDialog = false },
            containerColor = CabSlate,
            title = { Text("Clima Dinámico", color = ChromeSilver) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeatherMode.entries.forEach { w ->
                        val active = sim.weatherMode == w
                        Surface(
                            onClick = {
                                onSelectWeather(w)
                                showWeatherDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) DieselAmber.copy(alpha = 0.22f) else CabPanel,
                            border = BorderStroke(1.dp, if (active) DieselAmber else ChromeSilver.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(w.label, color = if (active) DieselAmber else ChromeSilver)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWeatherDialog = false }) {
                    Text("Cerrar", color = DieselAmber)
                }
            }
        )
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
                        text = "Has llegado a ${route.destinationCity} completando los ${route.realWorldKm} km de la ${route.highwayCode}.",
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
    onEnterTruck: () -> Unit,
    onToggleIgnition: () -> Unit,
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
        // Left: Walk D-Pad (Forward / Back / Left / Right)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WalkHoldButton(
                icon = Icons.Default.KeyboardArrowUp,
                label = "Avanzar",
                onHoldChanged = { pressed -> onWalkMoveChanged(if (pressed) 1f else 0f, 0f) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                WalkHoldButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    label = "Izquierda",
                    onHoldChanged = { pressed -> onWalkMoveChanged(0f, if (pressed) 1f else 0f) }
                )
                WalkHoldButton(
                    icon = Icons.Default.KeyboardArrowDown,
                    label = "Atrás",
                    onHoldChanged = { pressed -> onWalkMoveChanged(if (pressed) -1f else 0f, 0f) }
                )
                WalkHoldButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    label = "Derecha",
                    onHoldChanged = { pressed -> onWalkMoveChanged(0f, if (pressed) -1f else 0f) }
                )
            }
        }

        // Right: Inspection quick zones + Service + Climb Back In
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun WalkHoldButton(
    icon: ImageVector,
    label: String,
    onHoldChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (pressed) SkyCyan.copy(alpha = 0.34f) else CabSlate.copy(alpha = 0.84f),
        border = BorderStroke(1.3.dp, if (pressed) SkyCyan else ChromeSilver.copy(alpha = 0.28f)),
        modifier = Modifier
            .size(48.dp)
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHoldChanged(true)
                    do {
                        val ev = awaitPointerEvent()
                    } while (ev.changes.any { it.pressed })
                    pressed = false
                    onHoldChanged(false)
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = if (pressed) SkyCyan else ChromeSilver)
        }
    }
}

@Composable
private fun CustomizableControlWrapper(
    layout: ControlElementLayout,
    opacity: Float,
    isEditing: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .offset { IntOffset(layout.offsetX.roundToInt(), layout.offsetY.roundToInt()) }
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
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onSelect() })
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onSelect() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDelta(dragAmount.x, dragAmount.y)
                            }
                        )
                    }
            )
        }
    }
}
