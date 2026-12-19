package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MexicoRoute
import com.example.data.SavedTripProgress
import com.example.data.TruckCatalog
import kotlin.math.hypot
import com.example.ui.theme.AirAlertRed
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabPanel
import com.example.ui.theme.CabSlate
import com.example.ui.theme.ChromeSilver
import com.example.ui.theme.DieselAmber
import com.example.ui.theme.HighwayGreen
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SteelMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MexicoMapScreen(
    currentCity: String,
    selectedRouteId: String,
    savedTrip: SavedTripProgress? = null,
    onRelocateCity: (String) -> Unit,
    onSelectRoute: (String) -> Unit,
    onStartRoute: (MexicoRoute) -> Unit,
    onBack: () -> Unit
) {
    val routes = TruckCatalog.routesFromCity(currentCity)
    val cities = TruckCatalog.availableCities

    Scaffold(
        containerColor = AsphaltDark,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_mexico_map)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_map")) {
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MexicoInteractiveMapCanvas(
                        routes = routes,
                        selectedRouteId = selectedRouteId,
                        savedTrip = savedTrip,
                        onSelectRoute = onSelectRoute
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = DieselAmber.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DieselAmber)
                            ) {
                                Text(
                                    text = "Ubicación: $currentCity",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DieselAmber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = "${routes.size} rutas saliendo",
                                style = MaterialTheme.typography.labelSmall,
                                color = SkyCyan
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(cities, key = { it }) { city ->
                                val active = city.equals(currentCity, ignoreCase = true)
                                Surface(
                                    onClick = { onRelocateCity(city) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) HighwayGreen.copy(alpha = 0.24f) else CabSlate,
                                    border = BorderStroke(1.dp, if (active) HighwayGreen else ChromeSilver.copy(alpha = 0.18f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hub_city_${city.lowercase().replace(" ", "_")}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = city,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            color = if (active) HighwayGreen else ChromeSilver
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(routes, key = { it.id }) { route ->
                    val isSelected = route.id == selectedRouteId
                    Surface(
                        onClick = { onSelectRoute(route.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("route_card_${route.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) CabPanel else CabSlate,
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) DieselAmber else ChromeSilver.copy(alpha = 0.14f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = HighwayGreen.copy(alpha = 0.20f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, HighwayGreen)
                                ) {
                                    Text(
                                        text = route.highwayCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HighwayGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "$${route.basePayoutMxn} MXN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DieselAmber
                                )
                            }

                            Text(
                                text = "${route.originCity} → ${route.destinationCity}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChromeSilver
                            )
                            Text(
                                text = "${route.originCompany} → ${route.destinationCompany}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SkyCyan
                            )
                            Text(
                                text = "${route.routeTitle} • ${route.biome.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMuted
                            )
                            Text(
                                text = route.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelMuted
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val diffColor = when (route.difficultyLabel) {
                                    "Extrema" -> AirAlertRed
                                    "Difícil" -> DieselAmber
                                    else -> HighwayGreen
                                }
                                Text(
                                    text = "${route.realWorldKm} km • Pendiente ${route.maxGradePercent}% • ${route.tollBoothCount} Casetas • ${route.difficultyLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = diffColor
                                )
                            }

                            if (isSelected) {
                                Spacer(Modifier.height(4.dp))
                                val hasSavedHere = savedTrip?.routeId == route.id
                                Button(
                                    onClick = { onStartRoute(route) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_launch_route_${route.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (hasSavedHere) HighwayGreen else DieselAmber,
                                        contentColor = Color(0xFF1A1100)
                                    )
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (hasSavedHere) "CONTINUAR RUTA (${(savedTrip!!.distanceMeters / 1000f).toInt()} KM)" else "INICIAR RUTA",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MexicoInteractiveMapCanvas(
    routes: List<MexicoRoute>,
    selectedRouteId: String,
    savedTrip: SavedTripProgress?,
    onSelectRoute: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CabSlate,
        border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(235.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mexico_interactive_map_canvas")
                    .pointerInput(routes) {
                        detectTapGestures { tap ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            var bestRoute: MexicoRoute? = null
                            var bestDist = 42f
                            for (r in routes) {
                                val ax = w * r.startMapX
                                val ay = h * r.startMapY
                                val bx = w * r.endMapX
                                val by = h * r.endMapY
                                val dx = bx - ax
                                val dy = by - ay
                                val lenSq = (dx * dx + dy * dy).coerceAtLeast(1f)
                                val t = (((tap.x - ax) * dx + (tap.y - ay) * dy) / lenSq).coerceIn(0f, 1f)
                                val px = ax + dx * t
                                val py = ay + dy * t
                                val d = hypot(tap.x - px, tap.y - py)
                                if (d < bestDist) {
                                    bestDist = d
                                    bestRoute = r
                                }
                            }
                            bestRoute?.let { onSelectRoute(it.id) }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Subtle grid lines for a real GPS atlas look
                for (i in 1..4) {
                    val gx = w * (i * 0.2f)
                    val gy = h * (i * 0.2f)
                    drawLine(Color(0xFF223045), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                    drawLine(Color(0xFF223045), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                }

                // Silhouette of Mexico
                val mexicoPath = Path().apply {
                    moveTo(w * 0.08f, h * 0.12f) // Baja California North
                    lineTo(w * 0.24f, h * 0.12f) // Sonora
                    lineTo(w * 0.44f, h * 0.20f) // Chihuahua
                    lineTo(w * 0.58f, h * 0.26f) // Coahuila / Laredo
                    lineTo(w * 0.61f, h * 0.44f) // Tamaulipas
                    lineTo(w * 0.66f, h * 0.66f) // Veracruz
                    lineTo(w * 0.78f, h * 0.70f) // Tabasco
                    lineTo(w * 0.90f, h * 0.56f) // Yucatan
                    lineTo(w * 0.88f, h * 0.74f) // Quintana Roo
                    lineTo(w * 0.74f, h * 0.88f) // Chiapas
                    lineTo(w * 0.54f, h * 0.84f) // Oaxaca / Guerrero
                    lineTo(w * 0.36f, h * 0.66f) // Jalisco / Colima
                    lineTo(w * 0.28f, h * 0.46f) // Sinaloa
                    lineTo(w * 0.17f, h * 0.28f) // Sonora coast
                    lineTo(w * 0.18f, h * 0.48f) // Baja Sur
                    lineTo(w * 0.12f, h * 0.36f)
                    close()
                }
                drawPath(mexicoPath, color = Color(0xFF1A2536))
                drawPath(mexicoPath, color = HighwayGreen.copy(alpha = 0.65f), style = Stroke(width = 3f))

                // Draw clickable highway corridors
                for (r in routes) {
                    val isSel = r.id == selectedRouteId
                    val start = Offset(w * r.startMapX, h * r.startMapY)
                    val end = Offset(w * r.endMapX, h * r.endMapY)
                    drawLine(
                        color = if (isSel) DieselAmber else SkyCyan.copy(alpha = 0.50f),
                        start = start,
                        end = end,
                        strokeWidth = if (isSel) 8f else 4f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = if (isSel) DieselAmber else ChromeSilver.copy(alpha = 0.75f),
                        radius = if (isSel) 10f else 6f,
                        center = start
                    )
                    drawCircle(
                        color = if (isSel) HighwayGreen else ChromeSilver.copy(alpha = 0.75f),
                        radius = if (isSel) 10f else 6f,
                        center = end
                    )

                    // Saved trip GPS position marker
                    if (savedTrip != null && savedTrip.routeId == r.id) {
                        val frac = (savedTrip.distanceMeters / (r.realWorldKm * 1000f).coerceAtLeast(1000f)).coerceIn(0f, 1f)
                        val markerPos = Offset(
                            start.x + (end.x - start.x) * frac,
                            start.y + (end.y - start.y) * frac
                        )
                        drawCircle(color = Color.White, radius = 12f, center = markerPos)
                        drawCircle(color = HighwayGreen, radius = 8f, center = markerPos)
                    }
                }
            }
            Column(modifier = Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
                Text(
                    text = "RED FEDERAL DE CARRETERAS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChromeSilver
                )
                Text(
                    text = "Toca una ruta para seleccionarla",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyCyan
                )
            }
        }
    }
}
