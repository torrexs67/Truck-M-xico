package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TrailerType
import com.example.data.TruckCatalog
import com.example.data.TruckModelId
import com.example.renderer.TruckShowcaseGLRenderer
import com.example.renderer.TruckShowcaseViewport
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
fun GarageScreen(
    selectedTruckId: TruckModelId,
    selectedLiveryId: String,
    selectedTrailer: TrailerType,
    onSelectTruck: (TruckModelId) -> Unit,
    onSelectLivery: (String) -> Unit,
    onSelectTrailer: (TrailerType) -> Unit,
    onBack: () -> Unit
) {
    val selectedTruck = TruckCatalog.truckById(selectedTruckId)
    val selectedLivery = TruckCatalog.liveryById(selectedLiveryId)

    val showcaseRenderer = remember {
        TruckShowcaseGLRenderer(
            initialTruck = selectedTruck,
            initialLivery = selectedLivery,
            initialTrailer = selectedTrailer
        )
    }

    LaunchedEffect(selectedTruck, selectedLivery, selectedTrailer) {
        showcaseRenderer.updateSelection(selectedTruck, selectedLivery, selectedTrailer)
    }

    Scaffold(
        containerColor = AsphaltDark,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_garage)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_garage")) {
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val wideTwoPane = maxWidth > 700.dp

            if (wideTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    GarageShowcaseCard(
                        renderer = showcaseRenderer,
                        truckName = selectedTruck.name,
                        truckSub = "${selectedTruck.horsePower} HP • ${selectedTruck.maxSpeedKmh.toInt()} km/h • ${selectedTrailer.title}",
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    )
                    GarageSelectionList(
                        selectedTruckId = selectedTruckId,
                        selectedLiveryId = selectedLiveryId,
                        selectedTrailer = selectedTrailer,
                        onSelectTruck = onSelectTruck,
                        onSelectLivery = onSelectLivery,
                        onSelectTrailer = onSelectTrailer,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GarageShowcaseCard(
                        renderer = showcaseRenderer,
                        truckName = selectedTruck.name,
                        truckSub = "${selectedTruck.horsePower} HP • ${selectedTruck.maxSpeedKmh.toInt()} km/h • ${selectedTrailer.title}",
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .height(235.dp)
                    )
                    GarageSelectionList(
                        selectedTruckId = selectedTruckId,
                        selectedLiveryId = selectedLiveryId,
                        selectedTrailer = selectedTrailer,
                        onSelectTruck = onSelectTruck,
                        onSelectLivery = onSelectLivery,
                        onSelectTrailer = onSelectTrailer,
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageShowcaseCard(
    renderer: TruckShowcaseGLRenderer,
    truckName: String,
    truckSub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("garage_3d_showcase"),
        shape = RoundedCornerShape(18.dp),
        color = CabSlate,
        border = BorderStroke(1.3.dp, DieselAmber.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TruckShowcaseViewport(
                renderer = renderer,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
            )

            Surface(
                color = AsphaltDark.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(truckName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DieselAmber)
                    Text(truckSub, style = MaterialTheme.typography.labelSmall, color = ChromeSilver)
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = AsphaltDark.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ChromeSilver.copy(alpha = 0.25f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            renderer.camZoom = (renderer.camZoom * 1.18f).coerceIn(0.40f, 1.85f)
                        }) {
                            Icon(Icons.Default.Remove, contentDescription = "Alejar", tint = ChromeSilver)
                        }
                        IconButton(onClick = {
                            renderer.camZoom = (renderer.camZoom * 0.84f).coerceIn(0.40f, 1.85f)
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Acercar", tint = DieselAmber)
                        }
                        IconButton(onClick = {
                            renderer.autoSpin = true
                            renderer.camZoom = 1.0f
                            renderer.orbitPitchDeg = 14f
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Auto-girar", tint = SkyCyan)
                        }
                    }
                }
            }

            Surface(
                color = AsphaltDark.copy(alpha = 0.70f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Arrastra 360° • Pellizca zoom",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = SteelMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun GarageSelectionList(
    selectedTruckId: TruckModelId,
    selectedLiveryId: String,
    selectedTrailer: TrailerType,
    onSelectTruck: (TruckModelId) -> Unit,
    onSelectLivery: (String) -> Unit,
    onSelectTrailer: (TrailerType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("TRACTOCAMIONES AMERICANOS Y EUROPEOS (3D)", style = MaterialTheme.typography.labelLarge, color = DieselAmber)

        var originFilter by remember { mutableStateOf<com.example.data.TruckOrigin?>(null) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(null to "Todos (${TruckCatalog.trucks.size})", com.example.data.TruckOrigin.AMERICAN to "EE. UU.", com.example.data.TruckOrigin.EUROPEAN to "Europa").forEach { (filterVal, label) ->
                val active = originFilter == filterVal
                Surface(
                    onClick = { originFilter = filterVal },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) DieselAmber.copy(alpha = 0.24f) else CabSlate,
                    border = BorderStroke(1.dp, if (active) DieselAmber else ChromeSilver.copy(alpha = 0.18f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) DieselAmber else ChromeSilver)
                    }
                }
            }
        }

        val visibleTrucks = if (originFilter == null) TruckCatalog.trucks else TruckCatalog.trucks.filter { it.origin == originFilter }
        visibleTrucks.forEach { truck ->
            val selected = truck.id == selectedTruckId
            val originColor = if (truck.origin == com.example.data.TruckOrigin.EUROPEAN) SkyCyan else DieselAmber
            Surface(
                onClick = { onSelectTruck(truck.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("truck_card_${truck.id.name}"),
                shape = RoundedCornerShape(18.dp),
                color = if (selected) CabPanel else CabSlate,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) DieselAmber else ChromeSilver.copy(alpha = 0.14f))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = originColor)
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(truck.name, style = MaterialTheme.typography.titleLarge, color = ChromeSilver)
                                    Surface(
                                        color = originColor.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, originColor.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = truck.origin.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = originColor,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(truck.nickname, style = MaterialTheme.typography.bodyMedium, color = SkyCyan)
                            }
                        }
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Seleccionado", tint = HighwayGreen)
                        }
                    }
                    Text(truck.description, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    Text(
                        text = "${truck.horsePower} HP • Máx ${truck.maxSpeedKmh.toInt()} km/h • ${truck.torqueLbFt} lb-ft • ${truck.gearCount} vel.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DieselAmber
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("PINTURA Y ACABADO", style = MaterialTheme.typography.labelLarge, color = DieselAmber)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TruckCatalog.liveries.forEach { livery ->
                val selected = livery.id == selectedLiveryId
                Surface(
                    onClick = { onSelectLivery(livery.id) },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("livery_${livery.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = livery.primaryColor,
                    border = BorderStroke(
                        if (selected) 3.dp else 1.5.dp,
                        if (selected) ChromeSilver else livery.accentColor
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Surface(shape = CircleShape, color = AsphaltDark.copy(alpha = 0.7f)) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = livery.name,
                                    tint = ChromeSilver,
                                    modifier = Modifier.padding(4.dp).size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("SEMIRREMOLQUE Y CARGA", style = MaterialTheme.typography.labelLarge, color = DieselAmber)

        TrailerType.entries.forEach { trailer ->
            val selected = trailer == selectedTrailer
            Surface(
                onClick = { onSelectTrailer(trailer) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trailer_${trailer.name}"),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) CabPanel else CabSlate,
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) HighwayGreen else ChromeSilver.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(trailer.title, style = MaterialTheme.typography.titleMedium, color = ChromeSilver)
                        Text(
                            text = "${trailer.cargoDescription} • ${(trailer.cargoMassKg / 1000f).toInt()} Ton",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                    }
                    Text(
                        text = "x${trailer.payoutMultiplier} MXN",
                        style = MaterialTheme.typography.labelLarge,
                        color = HighwayGreen
                    )
                }
            }
        }
    }
}
