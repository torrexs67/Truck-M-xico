package com.example.data

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import kotlin.random.Random

data class MusicPlayerState(
    val tracks: List<Mp3Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isImporting: Boolean = false,
    val isShuffle: Boolean = false,
    val isRepeatOne: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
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

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var volume: Float = 0.75f
    private var lastHttpError: String? = null
    private var wasPlayingBeforeGamePause = false
    private var isGamePaused = false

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
        val existingTitles = _state.value.tracks.mapTo(HashSet()) { normalizeTrackTitle(it.title).lowercase() }
        val scannedFolders = intArrayOf(0)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        scanTreeRecursive(treeUri, rootDocId, depth = 0, out = discovered, existingPaths = existingUris, existingTitles = existingTitles, folderCounter = scannedFolders)

        val updatedList = _state.value.tracks + discovered
        saveTracks(updatedList)
        val nextIndex = if (_state.value.currentIndex < 0 && updatedList.isNotEmpty()) 0 else _state.value.currentIndex
        val msg = if (discovered.isNotEmpty()) {
            "${discovered.size} canción(es) en ${scannedFolders[0]} carpeta(s) sin copiar archivos"
        } else {
            "No se encontraron nuevas canciones MP3/audio (${scannedFolders[0]} carpeta(s) revisadas)"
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
        existingPaths: MutableSet<String>,
        existingTitles: MutableSet<String>,
        folderCounter: IntArray
    ) {
        if (depth > 6 || out.size >= 400) return
        folderCounter[0]++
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
                while (cursor.moveToNext() && out.size < 400) {
                    val docId = cursor.getString(idCol) ?: continue
                    val name = cursor.getString(nameCol) ?: "Pista"
                    val mime = cursor.getString(mimeCol) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanTreeRecursive(treeUri, docId, depth + 1, out, existingPaths, existingTitles, folderCounter)
                    } else if (isSupportedAudioFile(name, mime)) {
                        val docUriStr = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                        val cleanTitle = normalizeTrackTitle(name.substringBeforeLast('.'))
                        if (existingPaths.add(docUriStr) && existingTitles.add(cleanTitle.lowercase())) {
                            out.add(
                                Mp3Track(
                                    id = UUID.randomUUID().toString().take(8),
                                    filePath = docUriStr,
                                    title = cleanTitle,
                                    artist = "Carpeta Local",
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

    private fun normalizeTrackTitle(raw: String): String {
        return raw
            .replace('_', ' ')
            .replace(Regex("^\\d{1,3}[\\s._-]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { "Pista" }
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
        lastHttpError = null

        runCatching {
            when {
                // Direct M3U / M3U8 playlist URL
                trimmed.startsWith("http", ignoreCase = true) &&
                    (trimmed.substringBefore('?').endsWith(".m3u", true) ||
                        trimmed.substringBefore('?').endsWith(".m3u8", true)) -> {
                    val playlistText = httpGetText(trimmed)
                    if (playlistText != null) {
                        parseM3uPlaylist(playlistText, discovered, existingPaths)
                    }
                }
                // Direct audio file URL
                trimmed.startsWith("http", ignoreCase = true) && isSupportedAudioFile(trimmed, "") -> {
                    if (existingPaths.add(trimmed)) {
                        val name = Uri.parse(trimmed).lastPathSegment?.substringBeforeLast('.') ?: "BitChord Stream"
                        discovered.add(
                            Mp3Track(
                                id = UUID.randomUUID().toString().take(8),
                                filePath = trimmed,
                                title = normalizeTrackTitle(Uri.decode(name)),
                                artist = "BitChord Stream",
                                durationMs = 0L,
                                isRemoteStream = true
                            )
                        )
                    }
                }
                // GitHub repository URL (supports /tree/branch/subpath) or owner/repo shorthand
                trimmed.contains("/") -> {
                    val parsed = extractRepoAndSubpath(trimmed)
                    if (parsed != null) {
                        scanGitHubRepoTree(
                            owner = parsed.owner,
                            repo = parsed.repo,
                            branchOverride = parsed.branch,
                            subPathFilter = parsed.subPath,
                            out = discovered,
                            existingPaths = existingPaths
                        )
                    }
                }
                // Keyword search (e.g. "bitchord")
                else -> {
                    val q = URLEncoder.encode(trimmed, "UTF-8")
                    val searchJson = httpGetText("https://api.github.com/search/repositories?q=$q&sort=stars&per_page=5")
                    if (searchJson != null) {
                        val items = JSONObject(searchJson).optJSONArray("items") ?: JSONArray()
                        for (i in 0 until items.length()) {
                            if (discovered.size >= 60) break
                            val fullName = items.getJSONObject(i).optString("full_name", "")
                            val parts = fullName.split("/")
                            if (parts.size == 2) {
                                scanGitHubRepoTree(parts[0], parts[1], null, null, discovered, existingPaths)
                            }
                        }
                    }
                }
            }
        }

        val updatedList = _state.value.tracks + discovered
        saveTracks(updatedList)
        val nextIndex = if (_state.value.currentIndex < 0 && updatedList.isNotEmpty()) 0 else _state.value.currentIndex
        val msg = when {
            discovered.isNotEmpty() -> "${discovered.size} pista(s) escaneada(s) desde GitHub (streaming sin descargar)"
            lastHttpError != null -> lastHttpError!!
            else -> "No se hallaron pistas reproducibles. Prueba con usuario/repo, enlace .m3u o Carpeta Local"
        }
        _state.value = _state.value.copy(
            tracks = updatedList,
            currentIndex = nextIndex,
            isImporting = false,
            lastStatusMessage = msg
        )
        discovered.size
    }

    private data class ParsedRepoRef(
        val owner: String,
        val repo: String,
        val branch: String?,
        val subPath: String?
    )

    private fun extractRepoAndSubpath(input: String): ParsedRepoRef? {
        val cleaned = input.removePrefix("https://").removePrefix("http://")
            .removePrefix("github.com/").trim('/')
        val parts = cleaned.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1].removeSuffix(".git")
        return if (parts.size >= 4 && parts[2] == "tree") {
            val branch = parts[3]
            val sub = if (parts.size > 4) parts.subList(4, parts.size).joinToString("/") else null
            ParsedRepoRef(owner, repo, branch, sub)
        } else {
            ParsedRepoRef(owner, repo, null, null)
        }
    }

    private fun scanGitHubRepoTree(
        owner: String,
        repo: String,
        branchOverride: String?,
        subPathFilter: String?,
        out: MutableList<Mp3Track>,
        existingPaths: MutableSet<String>
    ) {
        val defaultBranch = branchOverride ?: run {
            val repoMeta = httpGetText("https://api.github.com/repos/$owner/$repo")
            repoMeta?.let {
                runCatching { JSONObject(it).optString("default_branch", "main") }.getOrNull()
            }.orEmpty().ifBlank { "main" }
        }

        val treeJson = httpGetText("https://api.github.com/repos/$owner/$repo/git/trees/$defaultBranch?recursive=1")
        if (treeJson != null) {
            val tree = JSONObject(treeJson).optJSONArray("tree") ?: JSONArray()
            val jsonManifestPaths = mutableListOf<String>()
            val m3uManifestPaths = mutableListOf<String>()

            for (i in 0 until tree.length()) {
                if (out.size >= 80) break
                val item = tree.getJSONObject(i)
                if (item.optString("type") != "blob") continue
                val path = item.optString("path", "")
                if (!subPathFilter.isNullOrBlank() && !path.startsWith(subPathFilter, ignoreCase = true)) continue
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
                                    title = normalizeTrackTitle(fileName.replace('-', ' ')),
                                    artist = "GitHub • $folderHint",
                                    durationMs = 0L,
                                    isRemoteStream = true
                                )
                            )
                        }
                    }
                    path.endsWith(".m3u", true) || path.endsWith(".m3u8", true) -> {
                        if (m3uManifestPaths.size < 4) m3uManifestPaths.add(path)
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

            for (m3uPath in m3uManifestPaths) {
                if (out.size >= 80) break
                val text = httpGetText(buildRawGitHubUrl(owner, repo, defaultBranch, m3uPath)) ?: continue
                parseM3uPlaylist(text, out, existingPaths)
            }

            for (manifestPath in jsonManifestPaths) {
                if (out.size >= 80) break
                val rawJson = httpGetText(buildRawGitHubUrl(owner, repo, defaultBranch, manifestPath)) ?: continue
                parseJsonPlaylistManifest(rawJson, owner, repo, out, existingPaths)
            }
        }

        // Also scan latest GitHub Release assets (many music/BitChord repos publish audio there)
        if (out.size < 80) {
            val relJson = httpGetText("https://api.github.com/repos/$owner/$repo/releases/latest")
            if (relJson != null) {
                runCatching {
                    val assets = JSONObject(relJson).optJSONArray("assets") ?: return
                    for (i in 0 until assets.length()) {
                        if (out.size >= 80) break
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "")
                        val dlUrl = a.optString("browser_download_url", "")
                        if (dlUrl.startsWith("http") && isSupportedAudioFile(name, "") && existingPaths.add(dlUrl)) {
                            out.add(
                                Mp3Track(
                                    id = UUID.randomUUID().toString().take(8),
                                    filePath = dlUrl,
                                    title = normalizeTrackTitle(name.substringBeforeLast('.')),
                                    artist = "GitHub Release • $owner/$repo",
                                    durationMs = 0L,
                                    isRemoteStream = true
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun parseM3uPlaylist(
        rawM3u: String,
        out: MutableList<Mp3Track>,
        existingPaths: MutableSet<String>
    ) {
        var pendingTitle: String? = null
        for (lineRaw in rawM3u.lineSequence()) {
            if (out.size >= 80) break
            val line = lineRaw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingTitle = line.substringAfter(',', "").trim().ifBlank { null }
            } else if (!line.startsWith("#") && line.startsWith("http", ignoreCase = true)) {
                if (existingPaths.add(line)) {
                    val fallback = Uri.parse(line).lastPathSegment?.substringBeforeLast('.') ?: "Pista M3U"
                    out.add(
                        Mp3Track(
                            id = UUID.randomUUID().toString().take(8),
                            filePath = line,
                            title = pendingTitle ?: normalizeTrackTitle(Uri.decode(fallback)),
                            artist = "Playlist M3U",
                            durationMs = 0L,
                            isRemoteStream = true
                        )
                    )
                }
                pendingTitle = null
            }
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
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6500
                readTimeout = 7500
                setRequestProperty("Accept", "application/vnd.github+json, application/json, text/plain")
                setRequestProperty("User-Agent", "MexicoTruck-Android/1.0")
            }
            try {
                val code = conn.responseCode
                when {
                    code in 200..299 -> conn.inputStream.bufferedReader().use { it.readText() }
                    code == 403 -> {
                        lastHttpError = "Límite temporal de GitHub API alcanzado. Intenta en unos minutos."
                        null
                    }
                    code == 404 -> {
                        lastHttpError = "Repositorio o enlace no encontrado en GitHub."
                        null
                    }
                    else -> {
                        lastHttpError = "Error HTTP $code al consultar GitHub."
                        null
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            lastHttpError = "Sin conexión a internet o GitHub no responde."
            null
        }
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
                setOnCompletionListener {
                    if (_state.value.isRepeatOne) {
                        playTrackAt(index)
                    } else {
                        nextTrack()
                    }
                }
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
                            if (isGamePaused) {
                                wasPlayingBeforeGamePause = true
                                _state.value = _state.value.copy(
                                    currentIndex = index,
                                    isPlaying = false,
                                    durationMs = mp.duration.toLong().coerceAtLeast(0L),
                                    currentPositionMs = 0L,
                                    lastStatusMessage = "En pausa: ${track.title}"
                                )
                            } else {
                                mp.start()
                                _state.value = _state.value.copy(
                                    currentIndex = index,
                                    isPlaying = true,
                                    durationMs = mp.duration.toLong().coerceAtLeast(0L),
                                    currentPositionMs = 0L,
                                    lastStatusMessage = "Reproduciendo stream: ${track.title}"
                                )
                                startProgressPolling()
                            }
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
                durationMs = if (!track.isRemoteStream) runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L) else 0L,
                currentPositionMs = 0L,
                lastStatusMessage = if (track.isRemoteStream) "Conectando ${track.title}..." else null
            )
            if (!track.isRemoteStream) startProgressPolling()
        }.onFailure {
            _state.value = _state.value.copy(
                isPlaying = false,
                lastStatusMessage = "Error al reproducir ${track.title}"
            )
        }
    }

    fun togglePlayPause() {
        wasPlayingBeforeGamePause = false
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
                isGamePaused = false
                mp.start()
                _state.value = current.copy(isPlaying = true)
            }
        }
    }

    fun pauseForGamePause() {
        isGamePaused = true
        val mp = mediaPlayer
        val currentlyPlaying = mp != null && runCatching { mp.isPlaying }.getOrDefault(false)
        if (currentlyPlaying || _state.value.isPlaying) {
            wasPlayingBeforeGamePause = true
            runCatching { mp?.pause() }
            _state.value = _state.value.copy(isPlaying = false)
        }
    }

    fun resumeAfterGamePause() {
        isGamePaused = false
        if (wasPlayingBeforeGamePause) {
            wasPlayingBeforeGamePause = false
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    mp.start()
                    _state.value = _state.value.copy(isPlaying = true)
                    startProgressPolling()
                }
            }
        }
    }

    fun nextTrack() {
        val st = _state.value
        val tracks = st.tracks
        if (tracks.isEmpty()) return
        val next = if (st.isShuffle && tracks.size > 1) {
            var candidate = Random.nextInt(tracks.size)
            if (candidate == st.currentIndex) candidate = (candidate + 1) % tracks.size
            candidate
        } else {
            (st.currentIndex + 1) % tracks.size
        }
        playTrackAt(next)
    }

    fun previousTrack() {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val prev = if (_state.value.currentIndex <= 0) tracks.lastIndex else _state.value.currentIndex - 1
        playTrackAt(prev)
    }

    fun toggleShuffle() {
        _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
    }

    fun toggleRepeat() {
        _state.value = _state.value.copy(isRepeatOne = !_state.value.isRepeatOne)
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        runCatching {
            val dur = mp.duration.toLong().coerceAtLeast(0L)
            if (dur > 0L) {
                val target = positionMs.coerceIn(0L, dur)
                mp.seekTo(target.toInt())
                _state.value = _state.value.copy(currentPositionMs = target, durationMs = dur)
            }
        }
    }

    fun clearAllTracks() {
        stopInternal()
        for (t in _state.value.tracks) {
            if (!t.isRemoteStream && !t.filePath.startsWith("content://")) {
                runCatching { File(t.filePath).delete() }
            }
        }
        saveTracks(emptyList())
        _state.value = _state.value.copy(
            tracks = emptyList(),
            currentIndex = -1,
            isPlaying = false,
            currentPositionMs = 0L,
            durationMs = 0L,
            lastStatusMessage = "Lista de música limpiada"
        )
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
            _state.value = current.copy(tracks = updated, currentIndex = newIdx, isPlaying = false, currentPositionMs = 0L, durationMs = 0L)
        } else {
            val newIdx = if (idx < current.currentIndex) current.currentIndex - 1 else current.currentIndex
            _state.value = current.copy(tracks = updated, currentIndex = newIdx)
        }
    }

    fun release() {
        stopInternal()
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = repoScope.launch {
            while (isActive) {
                delay(400L)
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    _state.value = _state.value.copy(
                        currentPositionMs = pos,
                        durationMs = dur,
                        isPlaying = true
                    )
                }
            }
        }
    }

    private fun stopInternal() {
        wasPlayingBeforeGamePause = false
        progressJob?.cancel()
        progressJob = null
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
