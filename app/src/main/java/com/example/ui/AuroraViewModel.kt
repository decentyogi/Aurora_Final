package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.MusicLocation
import com.example.model.MusicTrack
import com.example.server.AuroraServerService
import com.example.server.NetworkUtils
import com.example.storage.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class AuroraViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>().applicationContext
    private val storageManager = StorageManager(context)

    private val _locations = MutableStateFlow<List<MusicLocation>>(emptyList())
    val locations: StateFlow<List<MusicLocation>> = _locations.asStateFlow()

    private val _tracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val tracks: StateFlow<List<MusicTrack>> = _tracks.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val isServerRunning: StateFlow<Boolean> = AuroraServerService.isRunning
    val serverUrl: StateFlow<String?> = AuroraServerService.serverUrl

    private val _localIp = MutableStateFlow(NetworkUtils.getLocalIpAddress(context))
    val localIp: StateFlow<String> = _localIp.asStateFlow()

    private val _showQrDialog = MutableStateFlow(false)
    val showQrDialog: StateFlow<Boolean> = _showQrDialog.asStateFlow()

    private val _hasStoragePermission = MutableStateFlow(false)
    val hasStoragePermission: StateFlow<Boolean> = _hasStoragePermission.asStateFlow()

    // Search, Filter, and Navigation Tab State
    private val _activeTab = MutableStateFlow(0) // 0 = Server Hub, 1 = Music Library
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFormatFilter = MutableStateFlow("all")
    val selectedFormatFilter: StateFlow<String> = _selectedFormatFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow("title") // "title", "artist", "size", "duration"
    val sortOrder: StateFlow<String> = _sortOrder.asStateFlow()

    val filteredTracks: StateFlow<List<MusicTrack>> = combine(
        _tracks,
        _searchQuery,
        _selectedFormatFilter,
        _sortOrder
    ) { all, query, filter, sort ->
        val q = query.trim().lowercase()
        val filtered = all.filter { track ->
            val matchesQuery = q.isEmpty() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.album.lowercase().contains(q)
            if (!matchesQuery) return@filter false

            when (filter) {
                "alac" -> track.format == "alac" || track.isAlac || track.format == "m4a"
                "flac" -> track.format == "flac"
                "mp3" -> track.format == "mp3"
                "lossless" -> track.format == "flac" || track.format == "alac" || track.isAlac || track.format == "wav"
                else -> true
            }
        }
        when (sort) {
            "artist" -> filtered.sortedBy { it.artist.lowercase() }
            "size" -> filtered.sortedByDescending { it.sizeBytes }
            "duration" -> filtered.sortedByDescending { it.durationMs }
            else -> filtered.sortedBy { it.title.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Native Local Audio Preview Player State
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _nowPlayingTrack = MutableStateFlow<MusicTrack?>(null)
    val nowPlayingTrack: StateFlow<MusicTrack?> = _nowPlayingTrack.asStateFlow()

    private val _nowPlayingCover = MutableStateFlow<Bitmap?>(null)
    val nowPlayingCover: StateFlow<Bitmap?> = _nowPlayingCover.asStateFlow()

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackDurationMs = MutableStateFlow(0L)
    val playbackDurationMs: StateFlow<Long> = _playbackDurationMs.asStateFlow()

    init {
        loadLocations()
        _tracks.value = storageManager.getCachedTracks()
        updateIpAddress()
    }

    fun setActiveTab(tab: Int) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFormatFilter(filter: String) {
        _selectedFormatFilter.value = filter
    }

    fun setSortOrder(order: String) {
        _sortOrder.value = order
    }

    fun updateIpAddress() {
        _localIp.value = NetworkUtils.getLocalIpAddress(context)
    }

    private fun loadLocations() {
        val list = storageManager.getSavedLocations()
        _locations.value = list
    }

    fun refreshLibrary() {
        if (_isScanning.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isScanning.value = true
            loadLocations()
            val scanned = storageManager.scanAllLocations()
            _tracks.value = scanned
            loadLocations()
            _isScanning.value = false
        }
    }

    fun toggleServer() {
        val running = isServerRunning.value
        val intent = Intent(context, AuroraServerService::class.java).apply {
            action = if (running) AuroraServerService.ACTION_STOP else AuroraServerService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        updateIpAddress()
    }

    fun addFolderLocation(uri: Uri, folderName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            storageManager.addFolderLocation(uri, folderName)
            loadLocations()
            refreshLibrary()
        }
    }

    fun addSystemMusicLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            storageManager.addSystemMusicLibrary()
            loadLocations()
            refreshLibrary()
        }
    }

    fun removeLocation(locationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            storageManager.removeLocation(locationId)
            loadLocations()
            _tracks.value = storageManager.getCachedTracks()
        }
    }

    fun deleteTrack(trackId: String) {
        if (_nowPlayingTrack.value?.id == trackId) {
            stopLocalPlayback()
        }
        viewModelScope.launch(Dispatchers.IO) {
            storageManager.deleteTrack(trackId)
            _tracks.value = _tracks.value.filter { it.id != trackId }
            loadLocations()
        }
    }

    fun setShowQrDialog(show: Boolean) {
        _showQrDialog.value = show
    }

    fun setHasStoragePermission(hasPerm: Boolean) {
        _hasStoragePermission.value = hasPerm
        if (hasPerm) {
            val locs = storageManager.getSavedLocations()
            if (locs.none { it.isSystemLibrary }) {
                addSystemMusicLibrary()
            } else {
                refreshLibrary()
            }
        }
    }

    // --- Native Local Audio Playback ---
    fun playTrackLocally(track: MusicTrack) {
        _nowPlayingTrack.value = track
        _playbackPositionMs.value = 0L
        _playbackDurationMs.value = track.durationMs.coerceAtLeast(1000L)

        // Load thumbnail bitmap in background
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = storageManager.getAlbumArtThumbnail(track)
            _nowPlayingCover.value = try {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                releaseMediaPlayer()
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )

                val trackUri = Uri.parse(track.uriString)
                var prepared = false
                try {
                    mp.setDataSource(context, trackUri)
                    mp.prepare()
                    prepared = true
                } catch (_: Exception) {
                    mp.reset()
                }

                // Fallback for ALAC tracks if native MediaPlayer requires decoded PCM WAV
                if (!prepared) {
                    val decodedStream = storageManager.openDecodedWavStream(track, 0L)
                    if (decodedStream != null) {
                        val tempWav = File(context.cacheDir, "preview_now_playing.wav")
                        FileOutputStream(tempWav).use { out ->
                            decodedStream.use { input ->
                                input.copyTo(out)
                            }
                        }
                        mp.setDataSource(tempWav.absolutePath)
                        mp.prepare()
                        prepared = true
                    }
                }

                if (prepared) {
                    mediaPlayer = mp
                    val realDur = mp.duration.toLong()
                    if (realDur > 0) {
                        _playbackDurationMs.value = realDur
                    }
                    mp.setOnCompletionListener {
                        playNextLocalTrack()
                    }
                    mp.start()
                    _isPlayingAudio.value = true
                    startProgressUpdater()
                }
            } catch (_: Exception) {
                _isPlayingAudio.value = false
            }
        }
    }

    fun toggleLocalPlayPause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _isPlayingAudio.value = false
            } else {
                mp.start()
                _isPlayingAudio.value = true
                startProgressUpdater()
            }
        } catch (_: Exception) {}
    }

    fun seekLocalTo(fraction: Float) {
        val mp = mediaPlayer ?: return
        val dur = _playbackDurationMs.value
        if (dur <= 0L) return
        val targetMs = (fraction.coerceIn(0f, 1f) * dur).toLong()
        try {
            mp.seekTo(targetMs.toInt())
            _playbackPositionMs.value = targetMs
        } catch (_: Exception) {}
    }

    fun playNextLocalTrack() {
        val list = filteredTracks.value.ifEmpty { _tracks.value }
        if (list.isEmpty()) return
        val currentId = _nowPlayingTrack.value?.id
        val idx = list.indexOfFirst { it.id == currentId }
        val nextIdx = if (idx in 0 until list.size - 1) idx + 1 else 0
        playTrackLocally(list[nextIdx])
    }

    fun playPreviousLocalTrack() {
        val list = filteredTracks.value.ifEmpty { _tracks.value }
        if (list.isEmpty()) return
        if (_playbackPositionMs.value > 3500L) {
            seekLocalTo(0f)
            return
        }
        val currentId = _nowPlayingTrack.value?.id
        val idx = list.indexOfFirst { it.id == currentId }
        val prevIdx = if (idx > 0) idx - 1 else list.size - 1
        playTrackLocally(list[prevIdx])
    }

    fun stopLocalPlayback() {
        releaseMediaPlayer()
        _nowPlayingTrack.value = null
        _nowPlayingCover.value = null
        _isPlayingAudio.value = false
        _playbackPositionMs.value = 0L
    }

    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive && _isPlayingAudio.value) {
                try {
                    val pos = mediaPlayer?.currentPosition?.toLong() ?: 0L
                    _playbackPositionMs.value = pos
                } catch (_: Exception) {}
                delay(200L)
            }
        }
    }

    private fun releaseMediaPlayer() {
        progressJob?.cancel()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
    }

    fun getTrackThumbnailBitmap(track: MusicTrack): Bitmap? {
        return try {
            val bytes = storageManager.getAlbumArtThumbnail(track)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    override fun onCleared() {
        releaseMediaPlayer()
        super.onCleared()
    }
}
