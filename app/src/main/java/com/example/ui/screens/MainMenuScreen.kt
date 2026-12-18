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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AmericanTruckSpec
import com.example.data.CareerStats
import com.example.data.MexicoRoute
import com.example.data.SavedTripProgress
import com.example.data.TrailerType
import com.example.data.TruckCatalog
import com.example.data.TruckPaintLivery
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
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF060A11),
            Color(0xFF0D1420),
            Color(0xFF070B12)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Modern Full-Bleed Hero Banner with embedded floating telemetry pills
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mexico_highway_hero),
                    contentDescription = "Tractocamión americano en carretera de México",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Sleek atmospheric vignette + amber sunset sheen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x44050910),
                                0.45f to Color(0x28050910),
                                1.0f to Color(0xF0070B12)
                            )
                        )
                )

                // Top floating glass telemetry strip
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xAA0A111B),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(DieselAmber)
                            )
                            Text(
                                text = "SIMULADOR 3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = DieselAmber
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeroStatPill(text = "$${careerStats.balanceMxn}", accent = HighwayGreen)
                        HeroStatPill(text = "${careerStats.totalKmDriven.roundToInt()} km", accent = ChromeSilver)
                        HeroStatPill(text = "${careerStats.deliveriesCompleted} rutas", accent = SkyCyan)
                    }
                }

                // Bottom title block
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color(0xFFF5F8FC)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Carreteras de México • Cabina Digital • Frenos de Aire",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD0DAE6)
                    )
                }
            }

            // Modern Command Rig & Active Route Launch Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xCC111926),
                border = BorderStroke(1.2.dp, Color(0xFF28394F))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with colored livery accent bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(selectedLivery.primaryColor, selectedLivery.accentColor)
                                    )
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = selectedRoute.highwayCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselAmber,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "• ${selectedRoute.realWorldKm} km • ${selectedRoute.biome.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelMuted
                                )
                            }
                            Text(
                                text = "${selectedRoute.originCity} → ${selectedRoute.destinationCity}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF2F6FA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedTruck.name} (${selectedLivery.name}) • ${selectedTrailer.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = selectedLivery.primaryColor,
                            border = BorderStroke(1.5.dp, selectedLivery.accentColor),
                            modifier = Modifier.size(38.dp)
                        ) {}
                    }

                    // Compact technical rig chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecChip(label = "${selectedTruck.horsePower} HP", color = DieselAmber)
                        SpecChip(label = "${selectedTruck.sleeperLengthInches}\" Camarote", color = SkyCyan)
                        SpecChip(label = "${selectedTruck.maxSpeedKmh.roundToInt()} km/h", color = HighwayGreen)
                    }

                    // Autosaved route progress strip
                    if (savedTrip != null) {
                        val savedRoute = TruckCatalog.routeById(savedTrip.routeId)
                        val savedKm = (savedTrip.distanceMeters / 1000f).roundToInt()
                        val pct = (savedTrip.distanceMeters / (savedRoute.realWorldKm * 1000f)).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = HighwayGreen.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, HighwayGreen.copy(alpha = 0.48f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "● RUTA AUTOGUARDADA • ${savedRoute.originCity} → ${savedRoute.destinationCity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HighwayGreen,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$savedKm/${savedRoute.realWorldKm} km",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChromeSilver
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = HighwayGreen,
                                    trackColor = Color(0xFF172736)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onResumeSavedTrip,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .height(54.dp)
                                    .testTag("btn_resume_saved_trip"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayGreen,
                                    contentColor = Color(0xFF031A0F)
                                )
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "CONTINUAR",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = onStartDrive,
                                shape = RoundedCornerShape(16.dp),
                                color = DieselAmber.copy(alpha = 0.16f),
                                border = BorderStroke(1.2.dp, DieselAmber),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(54.dp)
                                    .testTag("btn_drive_now")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "NUEVA",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DieselAmber,
                                        fontWeight = FontWeight.ExtraBold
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
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DieselAmber,
                                contentColor = Color(0xFF1A1000)
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_drive_now),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }
            }

            // Modern 2x2 Glass Action Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuTileCard(
                    title = stringResource(R.string.btn_mexico_map),
                    subtitle = "${selectedRoute.realWorldKm} km • ${selectedRoute.highwayCode}",
                    icon = Icons.Default.Map,
                    accent = HighwayGreen,
                    testTag = "menu_mexico_map",
                    onClick = { onNavigate(AppScreen.MEXICO_MAP) },
                    modifier = Modifier.weight(1f)
                )
                MenuTileCard(
                    title = stringResource(R.string.btn_garage),
                    subtitle = "${selectedTruck.horsePower} HP • 3D",
                    icon = Icons.Default.LocalShipping,
                    accent = DieselAmber,
                    testTag = "menu_garage",
                    onClick = { onNavigate(AppScreen.GARAGE) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuTileCard(
                    title = stringResource(R.string.btn_music_mp3),
                    subtitle = if (mp3Count == 0) "BitChord o carpeta" else "$mp3Count pistas listas",
                    icon = Icons.Default.LibraryMusic,
                    accent = SkyCyan,
                    testTag = "menu_music_mp3",
                    onClick = { onNavigate(AppScreen.MUSIC_STUDIO) },
                    modifier = Modifier.weight(1f)
                )
                MenuTileCard(
                    title = stringResource(R.string.btn_settings),
                    subtitle = "Gráficos y controles",
                    icon = Icons.Default.Tune,
                    accent = ChromeSilver,
                    testTag = "menu_settings",
                    onClick = { onNavigate(AppScreen.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun HeroStatPill(text: String, accent: Color) {
    Surface(
        color = Color(0xB809101A),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun SpecChip(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.34f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1
        )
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
            .height(116.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xCC111926),
        border = BorderStroke(1.1.dp, accent.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = SteelMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF2F6FA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
