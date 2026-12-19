package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioSettings
import com.example.data.ControlSettings
import com.example.data.CustomHudLayout
import com.example.data.GraphicsQuality
import com.example.data.GraphicsSettings
import com.example.data.PedalControlMode
import com.example.data.ScreenOrientationMode
import com.example.data.SteeringControlMode
import com.example.data.TransmissionMode
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabPanel
import com.example.ui.theme.CabSlate
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SteelMuted
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    graphics: GraphicsSettings,
    controls: ControlSettings,
    audio: AudioSettings,
    onApplyPreset: (GraphicsQuality) -> Unit,
    onUpdateGraphics: (GraphicsSettings) -> Unit,
    onUpdateControls: (ControlSettings) -> Unit,
    onUpdateAudio: (AudioSettings) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = AsphaltDark,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_settings")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CabSlate,
                    titleContentColor = ChromeSilver,
                    navigationIconContentColor = ChromeSilver
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: GRAPHICS
                Text("OPCIONES GRÁFICAS 3D", style = MaterialTheme.typography.labelLarge, color = DieselAmber)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CabSlate,
                    border = BorderStroke(1.dp, CabPanel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Perfil de Rendimiento (${graphics.quality.label})", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GraphicsQuality.entries.forEach { preset ->
                                val selected = graphics.quality == preset
                                Surface(
                                    onClick = { onApplyPreset(preset) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gfx_preset_${preset.name}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) DieselAmber.copy(alpha = 0.24f) else CabPanel,
                                    border = BorderStroke(1.2.dp, if (selected) DieselAmber else ChromeSilver.copy(alpha = 0.14f))
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = when (preset) {
                                                GraphicsQuality.LOW_OPTIMIZED -> "1 GB RAM"
                                                GraphicsQuality.MEDIUM -> "2 GB RAM"
                                                GraphicsQuality.HIGH -> "Alto 3+ GB"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) DieselAmber else ChromeSilver
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Distancia de Visión: ${graphics.drawDistanceMeters.roundToInt()} m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = graphics.drawDistanceMeters,
                            onValueChange = { onUpdateGraphics(graphics.copy(drawDistanceMeters = it)) },
                            valueRange = 180f..550f,
                            colors = SliderDefaults.colors(thumbColor = DieselAmber, activeTrackColor = DieselAmber)
                        )

                        Text(
                            text = "Escala de Resolución 3D: ${(graphics.renderScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = graphics.renderScale,
                            onValueChange = { onUpdateGraphics(graphics.copy(renderScale = it)) },
                            valueRange = 0.65f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = SkyCyan, activeTrackColor = SkyCyan)
                        )

                        SettingSwitchRow(
                            title = "Límite 60 FPS (Desactivar para ahorrar batería a 30 FPS)",
                            checked = graphics.targetFps >= 60,
                            onCheckedChange = { onUpdateGraphics(graphics.copy(targetFps = if (it) 60 else 30)) }
                        )
                        SettingSwitchRow(
                            title = "Mostrar contador de FPS en cabina",
                            checked = graphics.showFpsCounter,
                            onCheckedChange = { onUpdateGraphics(graphics.copy(showFpsCounter = it)) }
                        )
                        SettingSwitchRow(
                            title = "Clima dinámico y ciclo día/noche",
                            checked = graphics.dynamicWeatherEnabled,
                            onCheckedChange = { onUpdateGraphics(graphics.copy(dynamicWeatherEnabled = it)) }
                        )
                        SettingSwitchRow(
                            title = "Espejos retrovisores 3D en tiempo real",
                            checked = graphics.mirrorsEnabled,
                            onCheckedChange = { onUpdateGraphics(graphics.copy(mirrorsEnabled = it)) }
                        )

                        Spacer(Modifier.height(4.dp))
                        Text("Orientación de Pantalla", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScreenOrientationMode.entries.forEach { mode ->
                                val selected = graphics.orientationMode == mode
                                Surface(
                                    onClick = { onUpdateGraphics(graphics.copy(orientationMode = mode)) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("orient_${mode.name}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) SkyCyan.copy(alpha = 0.22f) else CabPanel,
                                    border = BorderStroke(1.2.dp, if (selected) SkyCyan else ChromeSilver.copy(alpha = 0.14f))
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) SkyCyan else ChromeSilver
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: TOUCH CONTROLS
                Text("OPCIONES TÁCTILES DE CONDUCCIÓN", style = MaterialTheme.typography.labelLarge, color = DieselAmber)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CabSlate,
                    border = BorderStroke(1.dp, CabPanel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Modo de Dirección", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        SteeringControlMode.entries.forEach { mode ->
                            val selected = controls.steeringMode == mode
                            SelectableOptionRow(
                                title = mode.label,
                                subtitle = mode.description,
                                selected = selected,
                                accent = DieselAmber,
                                testTag = "steer_mode_${mode.name}",
                                onClick = { onUpdateControls(controls.copy(steeringMode = mode)) }
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text("Modo de Pedales", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        PedalControlMode.entries.forEach { mode ->
                            val selected = controls.pedalMode == mode
                            SelectableOptionRow(
                                title = mode.label,
                                subtitle = mode.description,
                                selected = selected,
                                accent = HighwayGreen,
                                testTag = "pedal_mode_${mode.name}",
                                onClick = { onUpdateControls(controls.copy(pedalMode = mode)) }
                            )
                        }

                        Text(
                            text = "Sensibilidad del Volante: ${(controls.steeringSensitivity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = controls.steeringSensitivity,
                            onValueChange = { onUpdateControls(controls.copy(steeringSensitivity = it)) },
                            valueRange = 0.5f..1.8f,
                            colors = SliderDefaults.colors(thumbColor = DieselAmber, activeTrackColor = DieselAmber)
                        )

                        Text(
                            text = "Retorno del Volante: ${(controls.steeringReturnSpeed * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = controls.steeringReturnSpeed,
                            onValueChange = { onUpdateControls(controls.copy(steeringReturnSpeed = it)) },
                            valueRange = 0.4f..2.2f,
                            colors = SliderDefaults.colors(thumbColor = DieselAmber, activeTrackColor = DieselAmber)
                        )

                        Text(
                            text = "Sensibilidad de Pedales: ${(controls.pedalSensitivity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = controls.pedalSensitivity,
                            onValueChange = { onUpdateControls(controls.copy(pedalSensitivity = it)) },
                            valueRange = 0.5f..1.8f,
                            colors = SliderDefaults.colors(thumbColor = HighwayGreen, activeTrackColor = HighwayGreen)
                        )

                        Text(
                            text = "Sensibilidad de Cámara: ${(controls.cameraLookSensitivity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChromeSilver
                        )
                        Slider(
                            value = controls.cameraLookSensitivity,
                            onValueChange = { onUpdateControls(controls.copy(cameraLookSensitivity = it)) },
                            valueRange = 0.4f..2.2f,
                            colors = SliderDefaults.colors(thumbColor = SkyCyan, activeTrackColor = SkyCyan)
                        )

                        SettingSwitchRow(
                            title = "Humo de Escapes (blanco lento, negro acelerando)",
                            checked = controls.exhaustSmokeEnabled,
                            onCheckedChange = { onUpdateControls(controls.copy(exhaustSmokeEnabled = it)) }
                        )

                        Spacer(Modifier.height(4.dp))
                        Text("Tipo de Caja de Cambios", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        TransmissionMode.entries.forEach { tMode ->
                            val selected = controls.transmissionMode == tMode
                            SelectableOptionRow(
                                title = tMode.label,
                                subtitle = tMode.description,
                                selected = selected,
                                accent = SkyCyan,
                                testTag = "trans_mode_${tMode.name}",
                                onClick = { onUpdateControls(controls.copy(transmissionMode = tMode)) }
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text("Personalización de Controles (Tamaño y Opacidad)", style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        Text(
                            text = "Tamaño Volante: ${(controls.hudLayout.steering.scale * 100).roundToInt()}% • Pedales: ${(controls.hudLayout.pedals.scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                        Slider(
                            value = controls.hudLayout.steering.scale,
                            onValueChange = { s ->
                                onUpdateControls(controls.copy(hudLayout = controls.hudLayout.copy(
                                    steering = controls.hudLayout.steering.copy(scale = s),
                                    switches = controls.hudLayout.switches.copy(scale = s)
                                )))
                            },
                            valueRange = 0.70f..1.40f
                        )
                        Slider(
                            value = controls.hudLayout.pedals.scale,
                            onValueChange = { s ->
                                onUpdateControls(controls.copy(hudLayout = controls.hudLayout.copy(
                                    pedals = controls.hudLayout.pedals.copy(scale = s),
                                    gears = controls.hudLayout.gears.copy(scale = s)
                                )))
                            },
                            valueRange = 0.70f..1.40f
                        )
                        Text("Opacidad de Botones: ${(controls.hudLayout.opacity * 100).roundToInt()}%", color = ChromeSilver)
                        Slider(
                            value = controls.hudLayout.opacity,
                            onValueChange = { op ->
                                onUpdateControls(controls.copy(hudLayout = controls.hudLayout.copy(opacity = op)))
                            },
                            valueRange = 0.45f..1.0f
                        )
                        OutlinedButton(
                            onClick = { onUpdateControls(controls.copy(hudLayout = CustomHudLayout())) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Restaurar Posiciones y Tamaños", color = SkyCyan)
                        }
                    }
                }

                // SECTION 3: AUDIO
                Text("SONIDO DE TRACTOCAMIÓN Y ESTÉREO", style = MaterialTheme.typography.labelLarge, color = DieselAmber)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CabSlate,
                    border = BorderStroke(1.dp, CabPanel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Motor Diésel y Freno de Motor: ${(audio.engineVolume * 100).roundToInt()}%", color = ChromeSilver)
                        Slider(
                            value = audio.engineVolume,
                            onValueChange = { onUpdateAudio(audio.copy(engineVolume = it)) },
                            valueRange = 0f..1f
                        )
                        Text("Frenos de Aire, Corneta y Clima: ${(audio.effectsVolume * 100).roundToInt()}%", color = ChromeSilver)
                        Slider(
                            value = audio.effectsVolume,
                            onValueChange = { onUpdateAudio(audio.copy(effectsVolume = it)) },
                            valueRange = 0f..1f
                        )
                        Text("Música MP3 en Cabina: ${(audio.musicVolume * 100).roundToInt()}%", color = ChromeSilver)
                        Slider(
                            value = audio.musicVolume,
                            onValueChange = { onUpdateAudio(audio.copy(musicVolume = it)) },
                            valueRange = 0f..1f
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else CabPanel,
        border = BorderStroke(1.2.dp, if (selected) accent else ChromeSilver.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (selected) accent else ChromeSilver)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = ChromeSilver,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
