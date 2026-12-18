package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class MusicPlayerState(
    val tracks: List<Mp3Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isImporting: Boolean = false,
    val lastStatusMessage: String? = null
) {
    val currentTrack: Mp3Track?
        get() = tracks.getOrNull(currentIndex)
}

class MusicRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("tracto_mexico_music", Context.MODE_PRIVATE)
    private val musicDir = File(context.filesDir, "cab_music").apply { mkdirs() }

    private val _state = MutableStateFlow(MusicPlayerState(tracks = loadSavedTracks()))
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var volume: Float = 0.75f

    init {
        if (_state.value.tracks.isNotEmpty()) {
            _state.value = _state.value.copy(currentIndex = 0)
        }
    }

    /**
     * Option 1: Scans any selected phone folder (e.g. BitChord / Music / Download) via SAF
     * and plays directly from content:// URIs without copying or downloading MP3 files.
     */
    suspend fun scanLocalFolderTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(isImporting = true, lastStatusMessage = "Escaneando carpeta...")
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val discovered = mutableListOf<Mp3Track>()
        val existingUris = _state.value.tracks.mapTo(HashSet()) { it.filePath }
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        scanTreeRecursive(treeUri, rootDocId, depth = 0, out = discovered, existingPaths = existingUris)

        val updatedList = _state.value.tracks + discovered
        saveTracks(updatedList)
        val nextIndex = if (_state.value.currentIndex < 0 && updatedList.isNotEmpty()) 0 else _state.value.currentIndex
        val msg = if (discovered.isNotEmpty()) {
            "${discovered.size} canción(es) vinculadas sin copiar archivos"
        } else {
            "No se encontraron nuevas canciones MP3/audio en esa carpeta"
        }
        _state.value = _state.value.copy(
            tracks = updatedList,
            currentIndex = nextIndex,
            isImporting = false,
            lastStatusMessage = msg
        )
        discovered.size
    }

    private fun scanTreeRecursive(
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        out: MutableList<Mp3Track>,
        existingPaths: MutableSet<String>
    ) {
        if (depth > 3 || out.size >= 120) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext() && out.size < 120) {
                    val docId = cursor.getString(idCol) ?: continue
                    val name = cursor.getString(nameCol) ?: "Pista"
                    val mime = cursor.getString(mimeCol) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanTreeRecursive(treeUri, docId, depth + 1, out, existingPaths)
                    } else if (isSupportedAudioFile(name, mime)) {
                        val docUriStr = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                        if (existingPaths.add(docUriStr)) {
                            val cleanTitle = name.substringBeforeLast('.').replace('_', ' ')
                            out.add(
                                Mp3Track(
                                    id = UUID.randomUUID().toString().take(8),
                                    filePath = docUriStr,
                                    title = cleanTitle,
                                    artist = "Carpeta BitChord / Local",
                                    durationMs = 0L,
                                    isRemoteStream = false
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Option 2: Scans a BitChord / GitHub repository or direct audio/playlist URL via GitHub REST API
     * and streams directly without downloading MP3 files to the phone.
     */
    suspend fun scanBitChordGitHub(repoOrUrlInput: String): Int = withContext(Dispatchers.IO) {
        val trimmed = repoOrUrlInput.trim()
        if (trimmed.isEmpty()) return@withContext 0
        _state.value = _state.value.copy(isImporting = true, lastStatusMessage = "Escaneando BitChord en GitHub...")

        val existingPaths = _state.value.tracks.mapTo(HashSet()) { it.filePath }
        val discovered = mutableListOf<Mp3Track>()

        runCatching {
            when {
                // Direct audio file URL
                trimmed.startsWith("http", ignoreCase = true) && isSupportedAudioFile(trimmed, "") -> {
                    if (existingPaths.add(trimmed)) {
                        val name = Uri.parse(trimmed).lastPathSegment?.substringBeforeLast('.') ?: "BitChord Stream"
                        discovered.add(
                            Mp3Track(
                                id = UUID.randomUUID().toString().take(8),
                                filePath = trimmed,
                                title = Uri.decode(name).replace('_', ' '),
                                artist = "BitChord Stream",
                                durationMs = 0L,
                                isRemoteStream = true
                            )
                        )
                    }
                }
                // GitHub repository URL or owner/repo shorthand
                trimmed.contains("/") -> {
                    val repoSlug = extractRepoSlug(trimmed)
                    if (repoSlug != null) {
                        scanGitHubRepoTree(repoSlug.first, repoSlug.second, discovered, existingPaths)
                    }
                }
                // Keyword search (e.g. "bitchord")
                else -> {
                    val q = URLEncoder.encode(trimmed, "UTF-8")
                    val searchJson = httpGetText("https://api.github.com/search/repositories?q=$q&sort=stars&per_page=5")
                    if (searchJson != null) {
                        val items = JSONObject(searchJson).optJSONArray("items") ?: JSONArray()
                        for (i in 0 until items.length()) {
                            if (discovered.size >= 40) break
                            val fullName = items.getJSONObject(i).optString("full_name", "")
                            val parts = fullName.split("/")
                            if (parts.size == 2) {
                                scanGitHubRepoTree(parts[0], parts[1], discovered, existingPaths)
                            }
                        }
                    }
                }
            }
        }

        val updatedList = _state.value.tracks + discovered
        saveTracks(updatedList)
        val nextIndex = if (_state.value.currentIndex < 0 && updatedList.isNotEmpty()) 0 else _state.value.currentIndex
        val msg = if (discovered.isNotEmpty()) {
            "${discovered.size} pista(s) escaneada(s) desde GitHub (streaming sin descargar)"
        } else {
            "No se hallaron pistas reproducibles. Prueba con usuario/repo de BitChord"
        }
        _state.value = _state.value.copy(
            tracks = updatedList,
            currentIndex = nextIndex,
            isImporting = false,
            lastStatusMessage = msg
        )
        discovered.size
    }

    private fun scanGitHubRepoTree(
        owner: String,
        repo: String,
        out: MutableList<Mp3Track>,
        existingPaths: MutableSet<String>
    ) {
        val repoMeta = httpGetText("https://api.github.com/repos/$owner/$repo")
        val defaultBranch = repoMeta?.let {
            runCatching { JSONObject(it).optString("default_branch", "main") }.getOrNull()
        }.orEmpty().ifBlank { "main" }

        val treeJson = httpGetText("https://api.github.com/repos/$owner/$repo/git/trees/$defaultBranch?recursive=1")
            ?: return
        val tree = JSONObject(treeJson).optJSONArray("tree") ?: return

        val jsonManifestPaths = mutableListOf<String>()
        for (i in 0 until tree.length()) {
            if (out.size >= 60) break
            val item = tree.getJSONObject(i)
            if (item.optString("type") != "blob") continue
            val path = item.optString("path", "")
            when {
                isSupportedAudioFile(path, "") -> {
                    val rawUrl = buildRawGitHubUrl(owner, repo, defaultBranch, path)
                    if (existingPaths.add(rawUrl)) {
                        val fileName = path.substringAfterLast('/').substringBeforeLast('.')
                        val folderHint = path.substringBeforeLast('/', "").ifBlank { "$owner/$repo" }
                        out.add(
                            Mp3Track(
                                id = UUID.randomUUID().toString().take(8),
                                filePath = rawUrl,
                                title = fileName.replace('_', ' ').replace('-', ' '),
                                artist = "GitHub • $folderHint",
                                durationMs = 0L,
                                isRemoteStream = true
                            )
                        )
                    }
                }
                path.endsWith(".json", ignoreCase = true) &&
                    (path.contains("song", ignoreCase = true) ||
                        path.contains("track", ignoreCase = true) ||
                        path.contains("music", ignoreCase = true) ||
                        path.contains("playlist", ignoreCase = true) ||
                        path.contains("bitchord", ignoreCase = true)) -> {
                    if (jsonManifestPaths.size < 4) jsonManifestPaths.add(path)
                }
            }
        }

        for (manifestPath in jsonManifestPaths) {
            if (out.size >= 60) break
            val rawJson = httpGetText(buildRawGitHubUrl(owner, repo, defaultBranch, manifestPath)) ?: continue
            parseJsonPlaylistManifest(rawJson, owner, repo, out, existingPaths)
        }
    }

    private fun parseJsonPlaylistManifest(
        rawJson: String,
        owner: String,
        repo: String,
        out: MutableList<Mp3Track>,
        existingPaths: MutableSet<String>
    ) {
        runCatching {
            val trimmed = rawJson.trim()
            val arr = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    obj.optJSONArray("tracks")
                        ?: obj.optJSONArray("songs")
                        ?: obj.optJSONArray("items")
                        ?: obj.optJSONArray("playlist")
                        ?: return
                }
                else -> return
            }
            for (i in 0 until arr.length()) {
                if (out.size >= 60) break
                val entry = arr.optJSONObject(i) ?: continue
                val url = entry.optString("streamUrl")
                    .ifBlank { entry.optString("url") }
                    .ifBlank { entry.optString("audioUrl") }
                    .ifBlank { entry.optString("src") }
                    .ifBlank { entry.optString("mp3") }
                if (!url.startsWith("http", ignoreCase = true)) continue
                if (!existingPaths.add(url)) continue
                val title = entry.optString("title")
                    .ifBlank { entry.optString("name") }
                    .ifBlank { "Pista BitChord ${i + 1}" }
                val artist = entry.optString("artist")
                    .ifBlank { entry.optString("author") }
                    .ifBlank { "BitChord ($owner/$repo)" }
                out.add(
                    Mp3Track(
                        id = UUID.randomUUID().toString().take(8),
                        filePath = url,
                        title = title,
                        artist = artist,
                        durationMs = entry.optLong("durationMs", 0L),
                        isRemoteStream = true
                    )
                )
            }
        }
    }

    private fun extractRepoSlug(input: String): Pair<String, String>? {
        val cleaned = input.removePrefix("https://").removePrefix("http://")
            .removePrefix("github.com/").trim('/')
        val parts = cleaned.split("/").filter { it.isNotBlank() }
        return if (parts.size >= 2) parts[0] to parts[1].removeSuffix(".git") else null
    }

    private fun buildRawGitHubUrl(owner: String, repo: String, branch: String, path: String): String {
        val encodedPath = path.split("/").joinToString("/") { seg ->
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
        return "https://raw.githubusercontent.com/$owner/$repo/$branch/$encodedPath"
    }

    private fun httpGetText(urlStr: String): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 7000
                setRequestProperty("Accept", "application/vnd.github+json, application/json")
                setRequestProperty("User-Agent", "MexicoTruck-Android/1.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun isSupportedAudioFile(name: String, mime: String): Boolean {
        if (mime.startsWith("audio/")) return true
        val lower = name.substringBefore('?').lowercase()
        return lower.endsWith(".mp3") ||
            lower.endsWith(".m4a") ||
            lower.endsWith(".aac") ||
            lower.endsWith(".ogg") ||
            lower.endsWith(".opus") ||
            lower.endsWith(".flac") ||
            lower.endsWith(".wav")
    }

    suspend fun importAudioUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        _state.value = _state.value.copy(isImporting = true, lastStatusMessage = null)

        val imported = mutableListOf<Mp3Track>()
        for (uri in uris) {
            runCatching {
                val displayName = queryDisplayName(uri) ?: "pista_${System.currentTimeMillis()}.mp3"
                val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val id = UUID.randomUUID().toString().take(8)
                val destFile = File(musicDir, "${id}_$safeName")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (destFile.exists() && destFile.length() > 0L) {
                    val meta = extractMetadata(destFile, displayName)
                    imported.add(
                        Mp3Track(
                            id = id,
                            filePath = destFile.absolutePath,
                            title = meta.first,
                            artist = meta.second,
                            durationMs = meta.third,
                            isRemoteStream = false
                        )
                    )
                }
            }
        }

        val updatedList = _state.value.tracks + imported
        saveTracks(updatedList)
        val nextIndex = if (_state.value.currentIndex < 0 && updatedList.isNotEmpty()) 0 else _state.value.currentIndex
        val msg = if (imported.isNotEmpty()) {
            "${imported.size} pista(s) agregada(s) al estéreo"
        } else {
            "No se pudo cargar el archivo seleccionado"
        }
        _state.value = _state.value.copy(
            tracks = updatedList,
            currentIndex = nextIndex,
            isImporting = false,
            lastStatusMessage = msg
        )
        imported.size
    }

    fun playTrackAt(index: Int) {
        val tracks = _state.value.tracks
        if (index !in tracks.indices) return
        val track = tracks[index]
        val isContentUri = track.filePath.startsWith("content://")
        if (!track.isRemoteStream && !isContentUri && !File(track.filePath).exists()) {
            removeTrack(track.id)
            return
        }

        stopInternal()
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setVolume(volume, volume)
                setOnCompletionListener { nextTrack() }
                setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        lastStatusMessage = "No se pudo reproducir ${track.title}"
                    )
                    true
                }
                when {
                    track.isRemoteStream -> {
                        setDataSource(track.filePath)
                        setOnPreparedListener { mp ->
                            mp.start()
                            _state.value = _state.value.copy(
                                currentIndex = index,
                                isPlaying = true,
                                lastStatusMessage = "Reproduciendo stream: ${track.title}"
                            )
                        }
                        prepareAsync()
                    }
                    isContentUri -> {
                        setDataSource(context, Uri.parse(track.filePath))
                        prepare()
                        start()
                    }
                    else -> {
                        setDataSource(track.filePath)
                        prepare()
                        start()
                    }
                }
            }
            mediaPlayer = player
            _state.value = _state.value.copy(
                currentIndex = index,
                isPlaying = !track.isRemoteStream,
                lastStatusMessage = if (track.isRemoteStream) "Conectando ${track.title}..." else null
            )
        }.onFailure {
            _state.value = _state.value.copy(
                isPlaying = false,
                lastStatusMessage = "Error al reproducir ${track.title}"
            )
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val mp = mediaPlayer
        if (mp == null) {
            val idx = if (current.currentIndex in current.tracks.indices) current.currentIndex else 0
            playTrackAt(idx)
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = current.copy(isPlaying = false)
            } else {
                mp.start()
                _state.value = current.copy(isPlaying = true)
            }
        }
    }

    fun nextTrack() {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val next = (_state.value.currentIndex + 1) % tracks.size
        playTrackAt(next)
    }

    fun previousTrack() {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val prev = if (_state.value.currentIndex <= 0) tracks.lastIndex else _state.value.currentIndex - 1
        playTrackAt(prev)
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
        runCatching {
            mediaPlayer?.setVolume(volume, volume)
        }
    }

    fun removeTrack(trackId: String) {
        val current = _state.value
        val idx = current.tracks.indexOfFirst { it.id == trackId }
        if (idx < 0) return

        val removed = current.tracks[idx]
        if (!removed.isRemoteStream && !removed.filePath.startsWith("content://")) {
            runCatching { File(removed.filePath).delete() }
        }

        val updated = current.tracks.filterNot { it.id == trackId }
        saveTracks(updated)

        if (idx == current.currentIndex) {
            stopInternal()
            val newIdx = if (updated.isEmpty()) -1 else idx.coerceAtMost(updated.lastIndex)
            _state.value = current.copy(tracks = updated, currentIndex = newIdx, isPlaying = false)
        } else {
            val newIdx = if (idx < current.currentIndex) current.currentIndex - 1 else current.currentIndex
            _state.value = current.copy(tracks = updated, currentIndex = newIdx)
        }
    }

    fun release() {
        stopInternal()
    }

    private fun stopInternal() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (col >= 0) cursor.getString(col) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun extractMetadata(file: File, fallbackName: String): Triple<String, String, Long> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: fallbackName.substringBeforeLast('.')
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
                ?: "Música Local MP3"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            Triple(title, artist, duration)
        } catch (_: Exception) {
            Triple(fallbackName.substringBeforeLast('.'), "Música Local MP3", 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun loadSavedTracks(): List<Mp3Track> {
        val raw = prefs.getString("tracks_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.getString("filePath")
                    val isRemote = obj.optBoolean("isRemoteStream", path.startsWith("http"))
                    val isContent = path.startsWith("content://")
                    if (isRemote || isContent || File(path).exists()) {
                        add(
                            Mp3Track(
                                id = obj.getString("id"),
                                filePath = path,
                                title = obj.getString("title"),
                                artist = obj.getString("artist"),
                                durationMs = obj.optLong("durationMs", 0L),
                                isRemoteStream = isRemote
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTracks(tracks: List<Mp3Track>) {
        val arr = JSONArray()
        for (t in tracks) {
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("filePath", t.filePath)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("durationMs", t.durationMs)
                    put("isRemoteStream", t.isRemoteStream)
                }
            )
        }
        prefs.edit().putString("tracks_json", arr.toString()).apply()
    }
}
