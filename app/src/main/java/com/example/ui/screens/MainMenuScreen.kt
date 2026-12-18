package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AmericanTruckSpec
import com.example.data.CareerStats
import com.example.data.MexicoRoute
import com.example.data.SavedTripProgress
import com.example.data.TrailerType
import com.example.data.TruckCatalog
import com.example.data.TruckPaintLivery
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabPanel
import com.example.ui.theme.CabSlate
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SteelMuted
import com.example.viewmodel.AppScreen
import kotlin.math.roundToInt

@Composable
fun MainMenuScreen(
    selectedTruck: AmericanTruckSpec,
    selectedLivery: TruckPaintLivery,
    selectedTrailer: TrailerType,
    selectedRoute: MexicoRoute,
    careerStats: CareerStats,
    mp3Count: Int,
    savedTrip: SavedTripProgress? = null,
    onStartDrive: () -> Unit,
    onResumeSavedTrip: () -> Unit = onStartDrive,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltDark),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner Card with generated low-poly Mexican highway art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mexico_highway_hero),
                    contentDescription = "Tractocamión americano en carretera de México",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x220D1117), Color(0xCC0D1117))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Surface(
                        color = DieselAmber.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, DieselAmber)
                    ) {
                        Text(
                            text = "SIMULADOR 3D HD",
                            style = MaterialTheme.typography.labelSmall,
                            color = DieselAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = ChromeSilver
                    )
                    Text(
                        text = "Rutas de México • Cabina 3D y Camarote • Frenos de Aire",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChromeSilver.copy(alpha = 0.85f)
                    )
                }
            }

            // Career Stats & Balance Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatBadgeCard(
                    title = "CAPITAL",
                    value = "$${careerStats.balanceMxn} MXN",
                    accent = HighwayGreen,
                    modifier = Modifier.weight(1f)
                )
                StatBadgeCard(
                    title = "RECORRIDO",
                    value = "${careerStats.totalKmDriven.roundToInt()} km",
                    accent = DieselAmber,
                    modifier = Modifier.weight(1f)
                )
                StatBadgeCard(
                    title = "ENTREGAS",
                    value = "${careerStats.deliveriesCompleted}",
                    accent = SkyCyan,
                    modifier = Modifier.weight(1f)
                )
            }

            // Active Rig & Route Summary Card + Primary Launch CTA
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CabSlate,
                border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CARGA ACTUAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = DieselAmber
                            )
                            Text(
                                text = "${selectedRoute.highwayCode}: ${selectedRoute.originCity} → ${selectedRoute.destinationCity}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChromeSilver
                            )
                            Text(
                                text = "${selectedTruck.name} (${selectedLivery.name}) • ${selectedTrailer.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = selectedLivery.primaryColor,
                            modifier = Modifier.size(34.dp),
                            border = BorderStroke(1.5.dp, selectedLivery.accentColor)
                        ) {}
                    }

                    if (savedTrip != null) {
                        val savedRoute = TruckCatalog.routeById(savedTrip.routeId)
                        val savedKm = (savedTrip.distanceMeters / 1000f).roundToInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HighwayGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HighwayGreen.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AUTOGUARDADO EN RUTA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HighwayGreen
                                    )
                                    Text(
                                        text = "${savedRoute.originCity} → ${savedRoute.destinationCity} • $savedKm km",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChromeSilver,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "${savedTrip.fuelPercent.roundToInt()}% Diesel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DieselAmber
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onResumeSavedTrip,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(54.dp)
                                    .testTag("btn_resume_saved_trip"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayGreen,
                                    contentColor = Color(0xFF041A0E)
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "CONTINUAR RUTA",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = onStartDrive,
                                shape = RoundedCornerShape(14.dp),
                                color = DieselAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, DieselAmber),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(54.dp)
                                    .testTag("btn_drive_now")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "NUEVA",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DieselAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onStartDrive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("btn_drive_now"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DieselAmber,
                                contentColor = Color(0xFF1A1100)
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_drive_now),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2x2 Menu Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTileCard(
                    title = stringResource(R.string.btn_mexico_map),
                    subtitle = "${selectedRoute.realWorldKm} km • ${selectedRoute.biome.label}",
                    icon = Icons.Default.Map,
                    accent = HighwayGreen,
                    testTag = "menu_mexico_map",
                    onClick = { onNavigate(AppScreen.MEXICO_MAP) },
                    modifier = Modifier.weight(1f)
                )
                MenuTileCard(
                    title = stringResource(R.string.btn_garage),
                    subtitle = "${selectedTruck.horsePower} HP • ${selectedTruck.sleeperLengthInches}\" Camarote",
                    icon = Icons.Default.LocalShipping,
                    accent = DieselAmber,
                    testTag = "menu_garage",
                    onClick = { onNavigate(AppScreen.GARAGE) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTileCard(
                    title = stringResource(R.string.btn_music_mp3),
                    subtitle = if (mp3Count == 0) "Exportar MP3 del teléfono" else "$mp3Count pistas en cabina",
                    icon = Icons.Default.LibraryMusic,
                    accent = SkyCyan,
                    testTag = "menu_music_mp3",
                    onClick = { onNavigate(AppScreen.MUSIC_STUDIO) },
                    modifier = Modifier.weight(1f)
                )
                MenuTileCard(
                    title = stringResource(R.string.btn_settings),
                    subtitle = "Gráficos, Volante y Pedales",
                    icon = Icons.Default.Tune,
                    accent = ChromeSilver,
                    testTag = "menu_settings",
                    onClick = { onNavigate(AppScreen.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatBadgeCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CabSlate,
        border = BorderStroke(1.dp, CabPanel)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.labelLarge, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun MenuTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(114.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = CabSlate,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ChromeSilver, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted, maxLines = 1)
            }
        }
    }
}
