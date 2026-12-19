package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AudioSettings
import com.example.data.MusicPlayerState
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
fun MusicManagerScreen(
    musicState: MusicPlayerState,
    audioSettings: AudioSettings,
    onImportUris: (List<Uri>) -> Unit,
    onPlayAt: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekTo: (Long) -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    onClearAllTracks: () -> Unit = {},
    onRemoveTrack: (String) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportUris(uris)
            }
        }
    )

    Scaffold(
        containerColor = AsphaltDark,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_music)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("btn_back_music")) {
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Only local device MP3 import option + clear list
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { audioPicker.launch(arrayOf("audio/mpeg", "audio/mp3")) },
                        enabled = !musicState.isImporting,
                        shape = RoundedCornerShape(12.dp),
                        color = DieselAmber.copy(alpha = 0.20f),
                        border = BorderStroke(1.3.dp, DieselAmber.copy(alpha = 0.78f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_import_mp3")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (musicState.isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = DieselAmber
                                )
                            } else {
                                Icon(
                                    Icons.Default.AudioFile,
                                    contentDescription = "Agregar archivos MP3",
                                    tint = DieselAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.music_import_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DieselAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { onClearAllTracks() },
                        enabled = musicState.tracks.isNotEmpty() && !musicState.isImporting,
                        shape = RoundedCornerShape(12.dp),
                        color = AirAlertRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AirAlertRed.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("btn_clear_music_list")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Limpiar lista",
                                tint = AirAlertRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                musicState.lastStatusMessage?.let { msg ->
                    val isError = msg.contains("Error", true) || msg.contains("No se", true)
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) DieselAmber else HighwayGreen
                    )
                }

                // Cab Stereo Head-Unit Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CabSlate,
                    border = BorderStroke(1.dp, DieselAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = DieselAmber)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = musicState.currentTrack?.title ?: "Estéreo en Espera",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChromeSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = musicState.currentTrack?.artist ?: "Selecciona archivos MP3 del dispositivo",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SteelMuted,
                                    maxLines = 1
                                )
                            }
                            Row {
                                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("music_shuffle")) {
                                    Icon(
                                        Icons.Default.Shuffle,
                                        contentDescription = "Aleatorio",
                                        tint = if (musicState.isShuffle) HighwayGreen else SteelMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = onPrev, modifier = Modifier.testTag("music_prev")) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = ChromeSilver)
                                }
                                IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("music_play_pause")) {
                                    Icon(
                                        imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Reproducir o pausar",
                                        tint = DieselAmber
                                    )
                                }
                                IconButton(onClick = onNext, modifier = Modifier.testTag("music_next")) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Siguiente", tint = ChromeSilver)
                                }
                                IconButton(onClick = onToggleRepeat, modifier = Modifier.testTag("music_repeat")) {
                                    Icon(
                                        Icons.Default.RepeatOne,
                                        contentDescription = "Repetir",
                                        tint = if (musicState.isRepeatOne) SkyCyan else SteelMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (musicState.durationMs > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(formatDuration(musicState.currentPositionMs), style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                                Slider(
                                    value = (musicState.currentPositionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { frac -> onSeekTo((frac * musicState.durationMs).toLong()) },
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = SkyCyan,
                                        activeTrackColor = SkyCyan
                                    )
                                )
                                Text(formatDuration(musicState.durationMs), style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("VOL MP3", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                            Slider(
                                value = audioSettings.musicVolume,
                                onValueChange = onMusicVolumeChange,
                                valueRange = 0f..1f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = DieselAmber,
                                    activeTrackColor = DieselAmber
                                )
                            )
                        }
                    }
                }

                if (musicState.tracks.size > 3) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SteelMuted) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar filtro", tint = SteelMuted)
                                }
                            }
                        },
                        placeholder = { Text("Buscar canción o artista (${musicState.tracks.size})", fontSize = 12.sp, color = SteelMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyCyan,
                            unfocusedBorderColor = CabPanel,
                            focusedTextColor = ChromeSilver,
                            unfocusedTextColor = ChromeSilver
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("input_music_search")
                    )
                }

                // Track list or Empty State
                if (musicState.tracks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CabSlate,
                        border = BorderStroke(1.dp, CabPanel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.AudioFile,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.music_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChromeSilver
                            )
                            Text(
                                text = stringResource(R.string.music_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelMuted
                            )
                        }
                    }
                } else {
                    val filteredTracks = remember(musicState.tracks, searchQuery) {
                        val q = searchQuery.trim()
                        if (q.isEmpty()) musicState.tracks.mapIndexed { idx, t -> idx to t }
                        else musicState.tracks.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
                            t.title.contains(q, ignoreCase = true) || t.artist.contains(q, ignoreCase = true)
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(filteredTracks, key = { _, pair -> pair.second.id }) { _, (originalIdx, track) ->
                            val isCurrent = originalIdx == musicState.currentIndex
                            Surface(
                                onClick = { onPlayAt(originalIdx) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) CabPanel else CabSlate,
                                border = BorderStroke(1.dp, if (isCurrent) HighwayGreen else CabPanel),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mp3_track_${track.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = if (isCurrent) HighwayGreen else SteelMuted
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ChromeSilver,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SteelMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveTrack(track.id) },
                                        modifier = Modifier.testTag("delete_mp3_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar canción",
                                            tint = AirAlertRed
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
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "MP3"
    val totalSec = ms / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
