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
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    onScanFolderTree: (Uri) -> Unit,
    onScanBitChordGitHub: (String) -> Unit,
    onPlayAt: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRemoveTrack: (String) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onBack: () -> Unit
) {
    var showGitHubDialog by remember { mutableStateOf(false) }
    var githubInput by remember { mutableStateOf("bitchord") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                onImportUris(uris)
            }
        }
    )

    val folderTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { treeUri ->
            if (treeUri != null) {
                onScanFolderTree(treeUri)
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
                actions = {
                    IconButton(
                        onClick = { audioPicker.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*")) },
                        modifier = Modifier.testTag("btn_import_mp3")
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = "Agregar MP3", tint = DieselAmber)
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
                // 2 Small Compact Options: Scan BitChord / Local Folder OR BitChord GitHub (No MP3 download!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { folderTreePicker.launch(null) },
                        enabled = !musicState.isImporting,
                        shape = RoundedCornerShape(12.dp),
                        color = SkyCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, SkyCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_scan_folder")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (musicState.isImporting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SkyCyan)
                            } else {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Carpeta BitChord",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SkyCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { showGitHubDialog = true },
                        enabled = !musicState.isImporting,
                        shape = RoundedCornerShape(12.dp),
                        color = DieselAmber.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, DieselAmber.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_scan_bitchord_github")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = DieselAmber, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "BitChord GitHub",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DieselAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                musicState.lastStatusMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = HighwayGreen)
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
                                    text = musicState.currentTrack?.artist ?: "Escanea carpeta o BitChord GitHub sin descargar",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SteelMuted,
                                    maxLines = 1
                                )
                            }
                            Row {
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
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(musicState.tracks, key = { _, t -> t.id }) { idx, track ->
                            val isCurrent = idx == musicState.currentIndex
                            Surface(
                                onClick = { onPlayAt(idx) },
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
                                        imageVector = if (track.isRemoteStream) Icons.Default.Cloud else Icons.Default.MusicNote,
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
                                            text = "${track.artist} • ${formatDuration(track.durationMs, track.isRemoteStream)}",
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

    if (showGitHubDialog) {
        AlertDialog(
            onDismissRequest = { showGitHubDialog = false },
            containerColor = CabSlate,
            title = { Text("Escanear BitChord GitHub", color = ChromeSilver) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ingresa 'bitchord', un repo usuario/repositorio de GitHub o enlace directo para reproducir sin descargar MP3.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelMuted
                    )
                    OutlinedTextField(
                        value = githubInput,
                        onValueChange = { githubInput = it },
                        singleLine = true,
                        label = { Text("Repo BitChord o palabra clave", fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DieselAmber,
                            unfocusedBorderColor = SteelMuted,
                            focusedTextColor = ChromeSilver,
                            unfocusedTextColor = ChromeSilver
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("input_bitchord_github")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGitHubDialog = false
                        onScanBitChordGitHub(githubInput)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DieselAmber, contentColor = Color(0xFF1A1100))
                ) {
                    Text("Escanear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGitHubDialog = false }) {
                    Text("Cancelar", color = SteelMuted)
                }
            }
        )
    }
}

private fun formatDuration(ms: Long, isRemote: Boolean): String {
    if (isRemote && ms <= 0L) return "STREAM"
    if (ms <= 0L) return "LOCAL"
    val totalSec = ms / 1000L
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
