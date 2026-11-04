package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.MusicTrack
import com.example.ui.components.AuroraTopBar
import com.example.ui.components.LocationItemCard
import com.example.ui.components.NativeMiniPlayerCard
import com.example.ui.components.PermissionBanner
import com.example.ui.components.QrCodeDialog
import com.example.ui.components.ServerStatusCard
import com.example.ui.components.TrackItemRow
import com.example.ui.theme.AuroraBgDark
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraLavender
import com.example.ui.theme.AuroraPurple
import com.example.ui.theme.AuroraRed
import com.example.ui.theme.AuroraSurfaceDark
import com.example.ui.theme.AuroraSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AuroraApp(
    viewModel: AuroraViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val locations by viewModel.locations.collectAsState()
    val tracks by viewModel.tracks.collectAsState()
    val filteredTracks by viewModel.filteredTracks.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val isServerRunning by viewModel.isServerRunning.collectAsState()
    val serverUrl by viewModel.serverUrl.collectAsState()
    val localIp by viewModel.localIp.collectAsState()
    val showQrDialog by viewModel.showQrDialog.collectAsState()
    val hasStoragePermission by viewModel.hasStoragePermission.collectAsState()

    val activeTab by viewModel.activeTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedFormatFilter by viewModel.selectedFormatFilter.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()

    val nowPlayingTrack by viewModel.nowPlayingTrack.collectAsState()
    val nowPlayingCover by viewModel.nowPlayingCover.collectAsState()
    val isPlayingAudio by viewModel.isPlayingAudio.collectAsState()
    val playbackPositionMs by viewModel.playbackPositionMs.collectAsState()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsState()

    var trackPendingDelete by remember { mutableStateOf<MusicTrack?>(null) }

    // Back handler when on the Library tab
    BackHandler(enabled = activeTab != 0) {
        viewModel.setActiveTab(0)
    }

    // SAF Document Tree Folder Picker launcher
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val folderName = uri.lastPathSegment?.substringAfterLast(':') ?: "Music Folder"
            viewModel.addFolderLocation(uri, folderName)
            scope.launch {
                snackbarHostState.showSnackbar("Added location: $folderName")
            }
        }
    }

    // Permission launcher for storage and notifications
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        viewModel.setHasStoragePermission(granted)
        if (granted) {
            viewModel.addSystemMusicLibrary()
            scope.launch {
                snackbarHostState.showSnackbar("Storage access granted. Music library scanned.")
            }
        }
    }

    var hasAllFilesAccess by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.os.Environment.isExternalStorageManager()
            } else true
        )
    }

    val allFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            hasAllFilesAccess = android.os.Environment.isExternalStorageManager()
        }
    }

    fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !android.os.Environment.isExternalStorageManager()) {
            try {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                allFilesLauncher.launch(intent)
            } catch (_: Exception) {
                try {
                    val fallback = android.content.Intent(
                        android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                    )
                    allFilesLauncher.launch(fallback)
                } catch (_: Exception) {}
            }
        }
    }

    fun requestPermissions() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.READ_MEDIA_AUDIO)
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(Unit) {
        val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val isGranted = ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED
        viewModel.setHasStoragePermission(isGranted)

        if (!isGranted) {
            requestPermissions()
        } else if (locations.isEmpty()) {
            viewModel.addSystemMusicLibrary()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AuroraBgDark)
            ) {
                AuroraTopBar(
                    isServerRunning = isServerRunning,
                    onToggleServer = { viewModel.toggleServer() }
                )

                // Segmented Navigation Pill Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AuroraSurfaceDark)
                        .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "Server & Folders", Icons.Default.Dns),
                        Triple(1, "Music Library (${tracks.size})", Icons.Default.LibraryMusic)
                    )
                    tabs.forEach { (index, label, icon) ->
                        val selected = activeTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) {
                                        Brush.horizontalGradient(
                                            listOf(AuroraCyan.copy(alpha = 0.22f), AuroraEmerald.copy(alpha = 0.18f))
                                        )
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) AuroraCyan.copy(alpha = 0.5f) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.setActiveTab(index) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("nav_tab_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) AuroraCyan else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (activeTab == 0) {
                FloatingActionButton(
                    onClick = { folderPickerLauncher.launch(null) },
                    containerColor = AuroraCyan,
                    contentColor = AuroraBgDark,
                    shape = CircleShape,
                    modifier = Modifier
                        .padding(bottom = if (nowPlayingTrack != null) 96.dp else 0.dp)
                        .size(60.dp)
                        .testTag("fab_add_location")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Music Location",
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        containerColor = AuroraBgDark
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeTab == 0) {
                // TAB 0: SERVER & FOLDERS HUB
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(
                        top = 10.dp,
                        bottom = if (nowPlayingTrack != null) 180.dp else 120.dp
                    )
                ) {
                    if (!hasStoragePermission) {
                        item {
                            PermissionBanner(
                                onRequestPermission = { requestPermissions() }
                            )
                        }
                    }

                    if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AuroraSurfaceDark)
                                    .border(1.dp, Color(0x4000F2FE), RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                                    .testTag("all_files_access_banner")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Enable Web File Deletion",
                                            fontSize = 14.sp,
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Allow All Files Access so you can permanently delete songs from the browser web player.",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = { requestAllFilesAccess() },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AuroraCyan,
                                            contentColor = AuroraBgDark
                                        ),
                                        modifier = Modifier.testTag("btn_grant_all_files")
                                    ) {
                                        Text("Allow", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        ServerStatusCard(
                            isServerRunning = isServerRunning,
                            serverUrl = serverUrl,
                            localIp = localIp,
                            tracks = tracks,
                            onShowQr = { viewModel.setShowQrDialog(true) }
                        )
                    }

                    // Storage Locations Section Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "MOUNTED AUDIO FOLDERS",
                                    fontSize = 14.sp,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Directories indexed and streamed over Wi-Fi",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        color = AuroraCyan,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.refreshLibrary() },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("btn_refresh_library")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Refresh Library",
                                        tint = AuroraCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (locations.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(AuroraSurfaceDark)
                                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.FolderOpen,
                                        contentDescription = null,
                                        tint = AuroraCyan,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No Music Folders Mounted",
                                        fontSize = 16.sp,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Tap the + button in the bottom right to mount any folder containing FLAC, ALAC (M4A), WAV, or MP3 files.",
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    TextButton(
                                        onClick = { viewModel.addSystemMusicLibrary() }
                                    ) {
                                        Icon(
                                            Icons.Default.LibraryMusic,
                                            contentDescription = null,
                                            tint = AuroraEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "Scan Device Music Library",
                                            color = AuroraEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(locations, key = { _, loc -> loc.id }) { index, loc ->
                        LocationItemCard(
                            location = loc,
                            locationIndex = index,
                            onRemove = {
                                viewModel.removeLocation(loc.id)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Removed folder: ${loc.name}")
                                }
                            }
                        )
                    }

                    // Hosted Tracks Preview with Instant Local Play
                    if (tracks.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "QUICK PLAY PREVIEW (${tracks.size})",
                                        fontSize = 13.sp,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Tap any track to test playback directly on device",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.setActiveTab(1) },
                                    modifier = Modifier.testTag("btn_view_all_tracks")
                                ) {
                                    Text(
                                        text = "Browse All →",
                                        fontSize = 12.sp,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = AuroraCyan
                                    )
                                }
                            }
                        }

                        items(tracks.take(6), key = { it.id }) { track ->
                            TrackItemRow(
                                track = track,
                                isActive = nowPlayingTrack?.id == track.id,
                                loadThumbnail = { viewModel.getTrackThumbnailBitmap(it) },
                                onPlayClick = { viewModel.playTrackLocally(track) }
                            )
                        }
                    }
                }
            } else {
                // TAB 1: FULL MUSIC LIBRARY BROWSER
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // Search & Play All Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = {
                                Text(
                                    "Search title, artist, album...",
                                    fontSize = 13.sp,
                                    color = TextSecondary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = AuroraCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AuroraCyan,
                                unfocusedBorderColor = Color(0x26FFFFFF),
                                focusedContainerColor = AuroraSurfaceDark,
                                unfocusedContainerColor = AuroraSurfaceDark,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("library_search_input")
                        )

                        if (filteredTracks.isNotEmpty()) {
                            Button(
                                onClick = { viewModel.playTrackLocally(filteredTracks.first()) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraCyan,
                                    contentColor = AuroraBgDark
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("btn_play_all_local")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play All",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Play",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Filter Chips + Sort Cycle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filters = listOf(
                            "all" to "All (${tracks.size})",
                            "lossless" to "Lossless",
                            "alac" to "ALAC / M4A",
                            "flac" to "FLAC",
                            "mp3" to "MP3"
                        )
                        filters.forEach { (key, label) ->
                            val active = selectedFormatFilter == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (active) {
                                            if (key == "alac") Color(0x389D4EDD) else Color(0x2800F2FE)
                                        } else {
                                            AuroraSurfaceDark
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) {
                                            if (key == "alac") AuroraPurple else AuroraCyan
                                        } else {
                                            Color(0x1FFFFFFF)
                                        },
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { viewModel.setFormatFilter(key) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("filter_chip_$key")
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) {
                                        if (key == "alac") AuroraLavender else AuroraCyan
                                    } else {
                                        TextSecondary
                                    }
                                )
                            }
                        }

                        // Sort button
                        val sortLabels = mapOf(
                            "title" to "Sort: Title",
                            "artist" to "Sort: Artist",
                            "size" to "Sort: Size",
                            "duration" to "Sort: Length"
                        )
                        val sortOrderKeys = listOf("title", "artist", "size", "duration")
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(AuroraSurfaceHigh)
                                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(18.dp))
                                .clickable {
                                    val nextIdx = (sortOrderKeys.indexOf(sortOrder) + 1) % sortOrderKeys.size
                                    viewModel.setSortOrder(sortOrderKeys[nextIdx])
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("btn_cycle_sort")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sort,
                                    contentDescription = null,
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = sortLabels[sortOrder] ?: "Sort: Title",
                                    fontSize = 11.sp,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = AuroraEmerald
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredTracks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching tracks found.",
                                fontSize = 14.sp,
                                color = TextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(
                                top = 4.dp,
                                bottom = if (nowPlayingTrack != null) 160.dp else 40.dp
                            )
                        ) {
                            items(filteredTracks, key = { it.id }) { track ->
                                TrackItemRow(
                                    track = track,
                                    isActive = nowPlayingTrack?.id == track.id,
                                    loadThumbnail = { viewModel.getTrackThumbnailBitmap(it) },
                                    onPlayClick = { viewModel.playTrackLocally(track) },
                                    onDeleteClick = { trackPendingDelete = track }
                                )
                            }
                        }
                    }
                }
            }

            // Floating Glassmorphic Native Mini-Player Dock at Bottom
            AnimatedVisibility(
                visible = nowPlayingTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                nowPlayingTrack?.let { currentTrack ->
                    NativeMiniPlayerCard(
                        track = currentTrack,
                        coverBitmap = nowPlayingCover,
                        isPlaying = isPlayingAudio,
                        positionMs = playbackPositionMs,
                        durationMs = playbackDurationMs,
                        onPlayPause = { viewModel.toggleLocalPlayPause() },
                        onNext = { viewModel.playNextLocalTrack() },
                        onPrevious = { viewModel.playPreviousLocalTrack() },
                        onSeek = { viewModel.seekLocalTo(it) },
                        onClose = { viewModel.stopLocalPlayback() }
                    )
                }
            }
        }
    }

    // Delete Track Confirmation Dialog
    trackPendingDelete?.let { track ->
        AlertDialog(
            onDismissRequest = { trackPendingDelete = null },
            containerColor = AuroraSurfaceHigh,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete Audio File?",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Remove \"${track.title}\" from your library and storage?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTrack(track.id)
                        trackPendingDelete = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Removed: ${track.title}")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuroraRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { trackPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // QR Code Dialog
    if (showQrDialog) {
        val effectiveUrl = serverUrl ?: "http://$localIp:8080"
        QrCodeDialog(
            url = effectiveUrl,
            onDismiss = { viewModel.setShowQrDialog(false) }
        )
    }
}
