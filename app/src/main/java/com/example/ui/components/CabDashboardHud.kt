package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AirlineSeatFlat
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.MexicoRoute
import com.example.data.MusicPlayerState
import com.example.data.WeatherMode
import com.example.simulation.BlinkerState
import com.example.simulation.MexicoRoadWorld
import com.example.simulation.TruckSimulationState
import com.example.ui.theme.AirAlertRed
import com.example.ui.theme.CabPanel
import com.example.ui.theme.CabSlate
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SteelMuted
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact Big Rigs style top telemetry bar: GPS Mini-Map Radar, Speed/Gear/Air PSI & survival status,
 * plus a corner quick-drawer button that cleanly hides Radio MP3, Exit/Inspect Truck, Engine Ignition, and Sleep.
 */
@Composable
fun BigRigsTopHud(
    route: MexicoRoute,
    sim: TruckSimulationState,
    fps: Int,
    showFps: Boolean,
    cameraMode: CameraMode,
    musicState: MusicPlayerState,
    roadWorld: MexicoRoadWorld? = null,
    onOpenFullMap: () -> Unit = {},
    onCycleCamera: () -> Unit,
    onToggleIgnition: () -> Unit,
    onExitTruck: () -> Unit,
    onSleepInCab: () -> Unit,
    onToggleMusic: () -> Unit,
    onNextMusic: () -> Unit,
    onRefuelAndRepair: () -> Unit,
    onPause: () -> Unit,
    soundMuted: Boolean = false,
    onToggleSoundMuted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var cornerMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
            // 1. Top-Left: Interactive live GPS Mini-Radar (tap to open full map)
            BigRigsGpsMiniRadar(
                sim = sim,
                route = route,
                roadWorld = roadWorld,
                onClick = onOpenFullMap
            )

            // 2. Top-Center: Telemetry & Survival Bars (Fuel, Sleep, Damage, Temp)
            val airBorder by animateColorAsState(
                targetValue = if (sim.lowAirWarning) AirAlertRed else ChromeSilver.copy(alpha = 0.22f),
                label = "airBorder"
            )
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = CabSlate.copy(alpha = 0.80f),
                border = BorderStroke(1.2.dp, airBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)) {
                    val isInteriorView = cameraMode == CameraMode.CAB_DRIVER || cameraMode == CameraMode.CAB_SLEEPER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isInteriorView) {
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${sim.speedKmh.roundToInt()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ChromeSilver
                                )
                                Text("KM/H", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = SteelMuted)
                            }
                        }

                        val gearLabel = when {
                            sim.gear < 0 -> "R"
                            sim.gear == 0 -> "N"
                            else -> "M${sim.gear}"
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = DieselAmber.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, DieselAmber)
                            ) {
                                Text(
                                    text = gearLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 11.sp,
                                    color = DieselAmber,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                color = when {
                                    sim.engineCranking -> DieselAmber.copy(alpha = 0.24f)
                                    sim.engineRunning -> HighwayGreen.copy(alpha = 0.18f)
                                    else -> AirAlertRed.copy(alpha = 0.22f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = when {
                                        sim.engineCranking -> "ARRANQUE"
                                        !sim.engineRunning -> "APAGADO"
                                        isInteriorView -> "MOTOR ON"
                                        else -> "${sim.rpm.roundToInt()} RPM"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = when {
                                        sim.engineCranking -> DieselAmber
                                        sim.engineRunning -> HighwayGreen
                                        else -> AirAlertRed
                                    },
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (sim.lowAirWarning) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AirAlertRed, modifier = Modifier.size(11.dp))
                                }
                                Text(
                                    text = "${sim.primaryAirPsi.roundToInt()} PSI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (sim.lowAirWarning) AirAlertRed else SkyCyan
                                )
                            }
                            if (showFps) {
                                Text("$fps FPS", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = HighwayGreen)
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniGaugeBar(
                            icon = Icons.Default.LocalGasStation,
                            label = "${sim.fuelPercent.roundToInt()}%",
                            fraction = (sim.fuelPercent / 100f).coerceIn(0f, 1f),
                            color = if (sim.fuelPercent < 20f) AirAlertRed else HighwayGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MiniGaugeBar(
                            icon = Icons.Default.Bedtime,
                            label = "${sim.fatiguePercent.roundToInt()}%",
                            fraction = ((100f - sim.fatiguePercent) / 100f).coerceIn(0f, 1f),
                            color = if (sim.fatiguePercent > 75f) AirAlertRed else SkyCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MiniGaugeBar(
                            icon = Icons.Default.Build,
                            label = "${sim.damagePercent.roundToInt()}%",
                            fraction = ((100f - sim.damagePercent) / 100f).coerceIn(0f, 1f),
                            color = if (sim.damagePercent > 45f) AirAlertRed else DieselAmber,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Default.Thermostat, contentDescription = "Temperatura", tint = if (sim.engineTempC > 99f) AirAlertRed else SteelMuted, modifier = Modifier.size(11.dp))
                            Text("${sim.engineTempC.roundToInt()}°", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = ChromeSilver)
                        }
                    }
                }
            }

            // Optional compact Gas Station chip tucked cleanly in top row (zero windshield overlap)
            if (sim.nearGasStation) {
                Surface(
                    onClick = onRefuelAndRepair,
                    color = HighwayGreen.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_gas_station_service")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalGasStation,
                            contentDescription = "Estación de diésel: baja a cargar manguera",
                            tint = Color(0xFF002013),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Estación",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF002013)
                        )
                    }
                }
            }

            // 3. Top-Right: Camera / Pause + Corner Expand Button (Radio + Bajar + Motor + Dormir) — Weather is automatic
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CabSlate.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.18f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleSoundMuted, modifier = Modifier.testTag("btn_toggle_sound_muted")) {
                        Icon(
                            imageVector = if (soundMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (soundMuted) "Activar sonido del tráiler" else "Silenciar sonido del tráiler",
                            tint = if (soundMuted) AirAlertRed else ChromeSilver
                        )
                    }
                    IconButton(onClick = onCycleCamera, modifier = Modifier.testTag("btn_cycle_camera")) {
                        Icon(Icons.Default.Videocam, contentDescription = "Cámara: ${cameraMode.label}", tint = DieselAmber)
                    }
                    IconButton(onClick = onPause, modifier = Modifier.testTag("btn_pause_drive")) {
                        Icon(Icons.Default.Pause, contentDescription = "Pausar", tint = ChromeSilver)
                    }
                    IconButton(
                        onClick = { cornerMenuExpanded = !cornerMenuExpanded },
                        modifier = Modifier.testTag("btn_corner_cab_actions")
                    ) {
                        Icon(
                            imageVector = if (cornerMenuExpanded) Icons.Default.Close else Icons.Default.MoreVert,
                            contentDescription = "Radio, Motor y Bajar del Tráiler",
                            tint = if (cornerMenuExpanded || !sim.engineRunning || musicState.isPlaying) DieselAmber else SkyCyan
                        )
                    }
                }
            }
        }

        // Single ultra-compact top status micro-pill (replaces stacked windshield banners)
        val isWalkingMode = sim.walkPhase != com.example.simulation.WalkPhase.INSIDE_CAB
        val topAlert: Pair<String, Color>? = when {
            sim.walkHintTimer > 0f && !isWalkingMode ->
                sim.inspectionReport.ifEmpty { "Detente para bajar" } to DieselAmber
            sim.sleepHintTimer > 0f ->
                "Detente para dormir" to SkyCyan
            sim.clutchWarningTimer > 0f ->
                "Pisa embrague" to DieselAmber
            isWalkingMode && sim.inspectionReport.isNotEmpty() ->
                sim.inspectionReport to SkyCyan
            sim.springBrakeLocked ->
                "Freno emergencia (${sim.primaryAirPsi.roundToInt()} PSI)" to AirAlertRed
            sim.lowAirWarning ->
                "Aire bajo (${sim.primaryAirPsi.roundToInt()} PSI)" to AirAlertRed
            sim.fatiguePercent >= 85f ->
                "Sueño ${sim.fatiguePercent.roundToInt()}% • Dormir" to AirAlertRed
            sim.fuelPercent <= 15f ->
                "Diésel ${sim.fuelPercent.roundToInt()}%" to DieselAmber
            !sim.engineRunning && !sim.engineCranking && !isWalkingMode ->
                "Motor apagado • ⋮ Prender" to AirAlertRed
            else -> null
        }
        if (topAlert != null) {
            Surface(
                color = CabSlate.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, topAlert.second.copy(alpha = 0.70f)),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 260.dp)
            ) {
                Text(
                    text = topAlert.first,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = topAlert.second,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Compact Corner Mini-Drawer (Radio + Motor + Bajar + Dormir)
        AnimatedVisibility(visible = cornerMenuExpanded) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CabSlate.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.55f)),
                modifier = Modifier.widthIn(max = 250.dp)
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Slim Radio Strip
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CabPanel,
                        border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.12f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (musicState.isPlaying) HighwayGreen else SteelMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = musicState.currentTrack?.title ?: "Radio",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = ChromeSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onToggleMusic, modifier = Modifier.testTag("hud_music_play")) {
                                Icon(
                                    imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pausa",
                                    tint = DieselAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onNextMusic, modifier = Modifier.testTag("hud_music_next")) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Siguiente",
                                    tint = ChromeSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Single compact row for Motor / Bajar / Dormir
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CornerDrawerActionButton(
                            icon = Icons.Default.PowerSettingsNew,
                            label = if (sim.engineRunning) "Apagar" else "Prender",
                            active = sim.engineRunning,
                            activeColor = HighwayGreen,
                            inactiveColor = AirAlertRed,
                            testTag = "btn_toggle_ignition",
                            onClick = onToggleIgnition,
                            modifier = Modifier.weight(1f)
                        )
                        CornerDrawerActionButton(
                            icon = Icons.Default.DirectionsWalk,
                            label = "Bajar",
                            active = false,
                            activeColor = SkyCyan,
                            inactiveColor = SkyCyan,
                            testTag = "btn_exit_truck_inspect",
                            onClick = {
                                cornerMenuExpanded = false
                                onExitTruck()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        CornerDrawerActionButton(
                            icon = Icons.Default.AirlineSeatFlat,
                            label = "Dormir",
                            active = sim.fatiguePercent > 65f,
                            activeColor = DieselAmber,
                            inactiveColor = ChromeSilver,
                            testTag = "btn_sleep_camarote",
                            onClick = {
                                cornerMenuExpanded = false
                                onSleepInCab()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerDrawerActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (active) activeColor else inactiveColor
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.50f)),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = ChromeSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Real-time semi-truck instrument cluster showing circular Speedometer (KM/H) & Tachometer (RPM x1000),
 * plus gear indicator, engine state, and blinkers/brake telltales.
 */
@Composable
fun TruckDashboardCluster(
    sim: TruckSimulationState,
    compactLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val speedInt = sim.speedKmh.roundToInt()
    val speedColor = when {
        !sim.engineRunning -> SteelMuted
        speedInt >= 110 -> DieselAmber
        else -> Color(0xFFF2F7FC)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xDC070B12),
        border = BorderStroke(1.3.dp, Color(0xFF2B4660)),
        modifier = modifier.testTag("truck_dashboard_cluster")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (compactLandscape) 20.dp else 26.dp, vertical = if (compactLandscape) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (sim.engineRunning) speedInt.toString() else "--",
                fontSize = if (compactLandscape) 30.sp else 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                color = speedColor,
                lineHeight = if (compactLandscape) 32.sp else 40.sp
            )
            Text(
                text = if (sim.engineRunning) "KM/H" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
                color = if (sim.engineRunning) SkyCyan else AirAlertRed
            )
        }
    }
}

@Composable
private fun AnalogGaugeDial(
    value: Float,
    maxValue: Float,
    title: String,
    digitalText: String,
    accentColor: Color,
    redlineFraction: Float,
    greenBandStart: Float?,
    greenBandEnd: Float?,
    sizeDp: Dp
) {
    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.46f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val startAngle = 135f
            val sweepTotal = 270f

            // Dial face & chrome ring
            drawCircle(color = Color(0xFF0A0F18), radius = r, center = center)
            drawCircle(
                color = ChromeSilver.copy(alpha = 0.35f),
                radius = r,
                center = center,
                style = Stroke(width = 2.5f)
            )

            // Green eco torque band (for RPM)
            if (greenBandStart != null && greenBandEnd != null) {
                drawArc(
                    color = HighwayGreen.copy(alpha = 0.65f),
                    startAngle = startAngle + sweepTotal * greenBandStart,
                    sweepAngle = sweepTotal * (greenBandEnd - greenBandStart),
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.82f, center.y - r * 0.82f),
                    size = Size(r * 1.64f, r * 1.64f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Butt)
                )
            }

            // Redline zone
            drawArc(
                color = AirAlertRed.copy(alpha = 0.85f),
                startAngle = startAngle + sweepTotal * redlineFraction,
                sweepAngle = sweepTotal * (1f - redlineFraction),
                useCenter = false,
                topLeft = Offset(center.x - r * 0.82f, center.y - r * 0.82f),
                size = Size(r * 1.64f, r * 1.64f),
                style = Stroke(width = 4.5f, cap = StrokeCap.Butt)
            )

            // Major tick marks (10 segments)
            for (i in 0..10) {
                val frac = i / 10f
                val angDeg = startAngle + sweepTotal * frac
                val rad = Math.toRadians(angDeg.toDouble()).toFloat()
                val inner = r * 0.72f
                val outer = r * 0.90f
                drawLine(
                    color = if (frac >= redlineFraction) AirAlertRed else ChromeSilver.copy(alpha = 0.78f),
                    start = Offset(center.x + cos(rad) * inner, center.y + sin(rad) * inner),
                    end = Offset(center.x + cos(rad) * outer, center.y + sin(rad) * outer),
                    strokeWidth = 2f
                )
            }

            // Needle
            val vFrac = (value / maxValue).coerceIn(0f, 1f)
            val needleAng = Math.toRadians((startAngle + sweepTotal * vFrac).toDouble()).toFloat()
            val needleLen = r * 0.78f
            drawLine(
                color = if (vFrac >= redlineFraction) AirAlertRed else accentColor,
                start = center,
                end = Offset(center.x + cos(needleAng) * needleLen, center.y + sin(needleAng) * needleLen),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(color = ChromeSilver, radius = 4f, center = center)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = sizeDp * 0.42f)
        ) {
            Text(
                text = digitalText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = ChromeSilver
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 7.sp,
                color = accentColor
            )
        }
    }
}

@Composable
private fun MiniGaugeBar(
    icon: ImageVector,
    label: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = ChromeSilver)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape),
            color = color,
            trackColor = CabPanel
        )
    }
}

@Composable
private fun BigRigsGpsMiniRadar(
    sim: TruckSimulationState,
    route: MexicoRoute,
    roadWorld: MexicoRoadWorld?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CabSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, if (sim.isOffRoad) DieselAmber else HighwayGreen.copy(alpha = 0.65f)),
        modifier = Modifier
            .size(width = 86.dp, height = 88.dp)
            .testTag("btn_open_full_gps_map")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val roadPath = remember { Path() }
            val arrowPath = remember { Path() }
            val radarSample = remember { com.example.simulation.MutableRoadSample() }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.72f
                    val curveBend = (sim.aheadCurveStrength * 2800f).coerceIn(-24f, 24f)

                    // Subtle radar background ring
                    drawCircle(
                        color = Color(0xFF1E3244),
                        radius = size.minDimension * 0.46f,
                        center = Offset(cx, size.height * 0.48f),
                        style = Stroke(width = 1.2f)
                    )

                    roadPath.rewind()
                    if (roadWorld != null) {
                        val heading = sim.truckHeadingRad
                        val cosH = cos(heading)
                        val sinH = sin(heading)
                        val rangeMeters = 240f
                        val pxPerMeter = (size.height * 0.65f) / rangeMeters
                        for (i in 0..10) {
                            val ds = -40f + i * 28f
                            roadWorld.sampleInto(sim.distanceMeters + ds, radarSample)
                            val dx = radarSample.x - sim.worldX
                            val dz = radarSample.z - sim.worldZ
                            val localRight = -dx * cosH + dz * sinH
                            val localFwd = dx * sinH + dz * cosH
                            val sx = (cx + localRight * pxPerMeter * 1.4f).coerceIn(4f, size.width - 4f)
                            val sy = (cy - localFwd * pxPerMeter).coerceIn(2f, size.height - 2f)
                            if (i == 0) roadPath.moveTo(sx, sy) else roadPath.lineTo(sx, sy)
                        }

                        // Gas station blip if nearby
                        for (gs in roadWorld.gasStationDistances) {
                            val ds = gs - sim.distanceMeters
                            if (ds in -40f..260f) {
                                roadWorld.sampleInto(gs, radarSample)
                                val dx = radarSample.x - sim.worldX
                                val dz = radarSample.z - sim.worldZ
                                val localRight = -dx * cosH + dz * sinH
                                val localFwd = dx * sinH + dz * cosH
                                val gx = (cx + localRight * pxPerMeter * 1.4f + 7f).coerceIn(5f, size.width - 5f)
                                val gy = (cy - localFwd * pxPerMeter).coerceIn(5f, size.height - 5f)
                                drawCircle(color = HighwayGreen, radius = 4.5f, center = Offset(gx, gy))
                            }
                        }

                        // Nearby AI traffic blips
                        for (car in roadWorld.traffic) {
                            val ds = car.s - sim.distanceMeters
                            if (ds in -55f..220f) {
                                roadWorld.sampleInto(car.s, radarSample)
                                val rx = -cos(radarSample.headingRad)
                                val rz = sin(radarSample.headingRad)
                                val dx = (radarSample.x + rx * car.laneOffset) - sim.worldX
                                val dz = (radarSample.z + rz * car.laneOffset) - sim.worldZ
                                val localRight = -dx * cosH + dz * sinH
                                val localFwd = dx * sinH + dz * cosH
                                val tx = (cx + localRight * pxPerMeter * 1.4f).coerceIn(4f, size.width - 4f)
                                val ty = (cy - localFwd * pxPerMeter).coerceIn(4f, size.height - 4f)
                                drawCircle(color = Color(0xFFFF6B6B), radius = 2.6f, center = Offset(tx, ty))
                            }
                        }
                    } else {
                        roadPath.moveTo(cx, size.height)
                        roadPath.quadraticTo(cx, cy * 0.55f, cx + curveBend, 2f)
                    }
                    drawPath(roadPath, color = SkyCyan, style = Stroke(width = 6f, cap = StrokeCap.Round))

                    // Truck heading arrow
                    arrowPath.rewind()
                    arrowPath.moveTo(cx, cy - 8f)
                    arrowPath.lineTo(cx - 5.5f, cy + 5f)
                    arrowPath.lineTo(cx + 5.5f, cy + 5f)
                    arrowPath.close()
                    drawPath(arrowPath, color = DieselAmber)
                }
                Surface(
                    color = Color(0xD80A1520),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.6.dp, SkyCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "AMPLIAR",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 6.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = SkyCyan,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
            LinearProgressIndicator(
                progress = { sim.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = HighwayGreen,
                trackColor = CabPanel
            )
            val drivenKm = (sim.distanceMeters / 1000f).roundToInt()
            Text(
                text = when {
                    sim.isOffRoad -> "LIBRE ${drivenKm}km"
                    abs(sim.aheadGradePercent) >= 3 -> "PEND ${sim.aheadGradePercent}%"
                    else -> "$drivenKm/${route.realWorldKm}km"
                },
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.sp,
                color = if (sim.isOffRoad) DieselAmber else ChromeSilver,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BigRigsLeftCabSwitches(
    sim: TruckSimulationState,
    onToggleLeftBlinker: () -> Unit,
    onToggleRightBlinker: () -> Unit,
    onToggleHazards: () -> Unit,
    onCycleHeadlights: () -> Unit,
    onToggleFogLights: () -> Unit,
    onToggleBeaconLights: () -> Unit,
    onToggleCabDomeLight: () -> Unit,
    onCycleWipers: () -> Unit,
    onCycleJakeBrake: () -> Unit,
    onCycleWeather: () -> Unit = {},
    compactLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val lightLabel = sim.headlightMode.shortLabel
    val wiperLabel = sim.wiperMode.shortLabel
    val (weatherShort, weatherIcon, weatherColor) = when (sim.weatherMode) {
        WeatherMode.AUTO_DYNAMIC -> Triple("AUTO", Icons.Default.Cloud, SkyCyan)
        WeatherMode.CLEAR_SUNNY -> Triple("SOL", Icons.Default.WbSunny, DieselAmber)
        WeatherMode.SUNSET_NIGHT -> Triple("NOCHE", Icons.Default.Bedtime, Color(0xFFB39DDB))
        WeatherMode.RAIN_STORM -> Triple("LLUVIA", Icons.Default.WaterDrop, SkyCyan)
        WeatherMode.MOUNTAIN_FOG -> Triple("BRUMA", Icons.Default.Cloud, Color(0xFFB0BEC5))
    }
    val weatherActive = sim.weatherMode != WeatherMode.AUTO_DYNAMIC
    val isHazards = sim.blinkerState == BlinkerState.HAZARDS
    val leftActive = (sim.blinkerState == BlinkerState.LEFT || isHazards) && sim.blinkerLit
    val rightActive = (sim.blinkerState == BlinkerState.RIGHT || isHazards) && sim.blinkerLit

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.Start
    ) {
        if (compactLandscape) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "◄",
                    active = leftActive,
                    activeColor = HighwayGreen,
                    testTag = "btn_blinker_left",
                    onClick = onToggleLeftBlinker
                )
                BigRigsSwitchButton(
                    label = "⚠",
                    active = isHazards && sim.blinkerLit,
                    activeColor = AirAlertRed,
                    testTag = "btn_hazards",
                    onClick = onToggleHazards
                )
                BigRigsSwitchButton(
                    label = "►",
                    active = rightActive,
                    activeColor = HighwayGreen,
                    testTag = "btn_blinker_right",
                    onClick = onToggleRightBlinker
                )
                BigRigsSwitchButton(
                    label = "LUZ $lightLabel",
                    icon = Icons.Default.Highlight,
                    active = sim.headlightMode != com.example.data.HeadlightMode.OFF,
                    activeColor = if (sim.headlightMode == com.example.data.HeadlightMode.HIGH) SkyCyan else DieselAmber,
                    testTag = "btn_headlights",
                    onClick = onCycleHeadlights
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "NIEBLA",
                    active = sim.fogLightsOn,
                    activeColor = DieselAmber,
                    testTag = "btn_fog_lights",
                    onClick = onToggleFogLights
                )
                BigRigsSwitchButton(
                    label = "TORRETA",
                    active = sim.beaconLightsOn,
                    activeColor = DieselAmber,
                    testTag = "btn_beacon_lights",
                    onClick = onToggleBeaconLights
                )
                BigRigsSwitchButton(
                    label = "INT.",
                    active = sim.cabDomeLightOn,
                    activeColor = Color(0xFFFFD180),
                    testTag = "btn_cab_dome",
                    onClick = onToggleCabDomeLight
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "LIMP $wiperLabel",
                    icon = Icons.Default.WaterDrop,
                    active = sim.wipersOn,
                    activeColor = SkyCyan,
                    testTag = "btn_wipers",
                    onClick = onCycleWipers
                )
                BigRigsSwitchButton(
                    label = if (sim.jakeBrakeStage == 0) "F.MOTOR" else "F.M ${sim.jakeBrakeStage}",
                    active = sim.jakeBrakeStage > 0,
                    activeColor = DieselAmber,
                    testTag = "btn_jake_brake",
                    onClick = onCycleJakeBrake
                )
                BigRigsSwitchButton(
                    label = "CLIMA $weatherShort",
                    icon = weatherIcon,
                    active = weatherActive,
                    activeColor = weatherColor,
                    testTag = "btn_weather",
                    onClick = onCycleWeather
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "◄",
                    active = leftActive,
                    activeColor = HighwayGreen,
                    testTag = "btn_blinker_left",
                    onClick = onToggleLeftBlinker
                )
                BigRigsSwitchButton(
                    label = "⚠",
                    active = isHazards && sim.blinkerLit,
                    activeColor = AirAlertRed,
                    testTag = "btn_hazards",
                    onClick = onToggleHazards
                )
                BigRigsSwitchButton(
                    label = "►",
                    active = rightActive,
                    activeColor = HighwayGreen,
                    testTag = "btn_blinker_right",
                    onClick = onToggleRightBlinker
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "LUZ $lightLabel",
                    icon = Icons.Default.Highlight,
                    active = sim.headlightMode != com.example.data.HeadlightMode.OFF,
                    activeColor = if (sim.headlightMode == com.example.data.HeadlightMode.HIGH) SkyCyan else DieselAmber,
                    testTag = "btn_headlights",
                    onClick = onCycleHeadlights
                )
                BigRigsSwitchButton(
                    label = "LIMP $wiperLabel",
                    icon = Icons.Default.WaterDrop,
                    active = sim.wipersOn,
                    activeColor = SkyCyan,
                    testTag = "btn_wipers",
                    onClick = onCycleWipers
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "NIEBLA",
                    active = sim.fogLightsOn,
                    activeColor = DieselAmber,
                    testTag = "btn_fog_lights",
                    onClick = onToggleFogLights
                )
                BigRigsSwitchButton(
                    label = "TORRETA",
                    active = sim.beaconLightsOn,
                    activeColor = DieselAmber,
                    testTag = "btn_beacon_lights",
                    onClick = onToggleBeaconLights
                )
                BigRigsSwitchButton(
                    label = "INT.",
                    active = sim.cabDomeLightOn,
                    activeColor = Color(0xFFFFD180),
                    testTag = "btn_cab_dome",
                    onClick = onToggleCabDomeLight
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = if (sim.jakeBrakeStage == 0) "F.MOTOR" else "F.MOTOR ${sim.jakeBrakeStage}",
                    active = sim.jakeBrakeStage > 0,
                    activeColor = DieselAmber,
                    testTag = "btn_jake_brake",
                    onClick = onCycleJakeBrake
                )
                BigRigsSwitchButton(
                    label = "CLIMA $weatherShort",
                    icon = weatherIcon,
                    active = weatherActive,
                    activeColor = weatherColor,
                    testTag = "btn_weather",
                    onClick = onCycleWeather
                )
            }
        }
    }
}

@Composable
fun BigRigsRightGearAndAirCluster(
    sim: TruckSimulationState,
    showNeutralButton: Boolean,
    isManualClutch: Boolean = false,
    onToggleParkingBrake: () -> Unit,
    onHornChanged: (Boolean) -> Unit,
    onSetReverse: () -> Unit,
    onSetNeutral: () -> Unit,
    onSetGearDirect: (Int) -> Unit = {},
    onShiftDown: () -> Unit,
    onShiftUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.End
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BigRigsHornButton(onHornChanged = onHornChanged)
            BigRigsSwitchButton(
                label = if (sim.parkingBrakeEngaged) "(P) ON" else "(P)",
                active = sim.parkingBrakeEngaged,
                activeColor = AirAlertRed,
                testTag = "btn_parking_brake",
                onClick = onToggleParkingBrake
            )
        }
        if (isManualClutch) {
            ManualHPatternShifter(
                currentGear = sim.gear,
                maxGears = sim.maxGears,
                onSetGearDirect = onSetGearDirect
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                BigRigsSwitchButton(
                    label = "R",
                    active = sim.gear < 0,
                    activeColor = AirAlertRed,
                    testTag = "btn_reverse_gear",
                    onClick = onSetReverse
                )
                if (showNeutralButton) {
                    BigRigsSwitchButton(
                        label = "N",
                        active = sim.gear == 0,
                        activeColor = DieselAmber,
                        testTag = "btn_neutral_gear",
                        onClick = onSetNeutral
                    )
                }
                BigRigsSwitchButton(
                    label = "−",
                    active = false,
                    activeColor = SkyCyan,
                    testTag = "btn_shift_down",
                    onClick = onShiftDown
                )
                BigRigsSwitchButton(
                    label = "+",
                    active = false,
                    activeColor = HighwayGreen,
                    testTag = "btn_shift_up",
                    onClick = onShiftUp
                )
            }
        }
    }
}

@Composable
private fun BigRigsSwitchButton(
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeColor.copy(alpha = 0.28f) else Color(0xBA141B26),
        border = BorderStroke(1.3.dp, if (active) activeColor else ChromeSilver.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) activeColor else ChromeSilver,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) activeColor else ChromeSilver
            )
        }
    }
}

@Composable
private fun BigRigsHornButton(
    onHornChanged: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag("btn_air_horn")
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onHornChanged(true)
                    do {
                        val ev = awaitPointerEvent()
                    } while (ev.changes.any { it.pressed })
                    pressed = false
                    onHornChanged(false)
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = if (pressed) DieselAmber.copy(alpha = 0.35f) else Color(0xBA141B26),
        border = BorderStroke(1.3.dp, if (pressed) DieselAmber else ChromeSilver.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Campaign,
                contentDescription = "Corneta de aire",
                tint = if (pressed) DieselAmber else ChromeSilver,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "CLAXON",
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) DieselAmber else ChromeSilver
            )
        }
    }
}
