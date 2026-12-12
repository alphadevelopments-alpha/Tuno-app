package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.RewardedDownloadDialog
import com.example.ads.TunoAdManager
import com.example.audio.PlaybackState
import com.example.audio.TunoPlaybackController
import com.example.audio.TunoPlaybackService
import com.example.data.local.SongEntity
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.example.ui.AppScreen
import com.example.ui.ConsumerTab
import com.example.ui.TunoUiState
import com.example.ui.TunoViewModel
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.PersistentMiniPlayerBar
import com.example.ui.components.TunoGeometricLogo
import com.example.ui.components.TunoObsidianBackground
import com.example.ui.components.TunoToastOverlay
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AlbumUploadScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FullScreenPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LikedSongsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MyPlaylistsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SingleSongUploadScreen
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TunoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TunoAdManager.initialize(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            TunoTheme {
                TunoRootApp()
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            TunoAdManager.destroyNativeAd()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(TunoPlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            TunoPlaybackController.requestOpenFullPlayer()
            intent.removeExtra(TunoPlaybackService.EXTRA_OPEN_PLAYER)
        }
    }
}

private data class NavItemSpec(
    val tab: ConsumerTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val consumerNavItems = listOf(
    NavItemSpec(ConsumerTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavItemSpec(ConsumerTab.SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    NavItemSpec(ConsumerTab.LIKED, R.string.nav_liked, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_liked"),
    NavItemSpec(ConsumerTab.PLAYLISTS, R.string.nav_playlists, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_playlists"),
    NavItemSpec(ConsumerTab.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile")
)

@Composable
fun TunoRootApp(
    viewModel: TunoViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val isAdSdkReady by TunoAdManager.isSdkInitialized.collectAsStateWithLifecycle()
    val isRewardedAdReady by TunoAdManager.isRewardedReady.collectAsStateWithLifecycle()
    val isRewardedAdLoading by TunoAdManager.isRewardedLoading.collectAsStateWithLifecycle()
    val homeNativeAd by TunoAdManager.homeNativeAd.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val incompleteAdMessage = stringResource(R.string.rewarded_download_incomplete)

    var pendingDownloadSong by remember { mutableStateOf<SongEntity?>(null) }

    val requestSongDownload: (SongEntity) -> Unit = { song ->
        if (song.id !in uiState.downloadingSongIds) {
            if (song.isDownloaded) {
                viewModel.downloadSong(song)
            } else {
                TunoAdManager.preloadRewardedAd(context)
                pendingDownloadSong = song
            }
        }
    }

    var askedNotificationPermission by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && playbackState.currentSong != null) {
            TunoPlaybackController.ensureServiceRunning(context)
        }
    }

    LaunchedEffect(uiState.session.isLoggedIn) {
        if (uiState.session.isLoggedIn &&
            !askedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner, uiState.isCloudConfigured) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                TunoAdManager.refreshIfNeeded(context)
                if (uiState.isCloudConfigured) {
                    viewModel.refreshCloudCatalog(silent = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !uiState.session.isLoaded -> {
                TunoObsidianBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            TunoGeometricLogo(size = 64.dp, animate = true)
                            Spacer(Modifier.height(16.dp))
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                    }
                }
            }

            !uiState.session.isLoggedIn -> {
                LoginScreen(
                    errorMessage = uiState.loginError,
                    isLoading = uiState.isAuthenticating,
                    onLoginSubmit = { email, password -> viewModel.login(email, password) },
                    onClearError = { viewModel.clearLoginError() }
                )
            }

            uiState.currentScreen == AppScreen.ADMIN_DASHBOARD && uiState.session.isAdmin -> {
                AdminDashboardScreen(
                    allSongs = uiState.allSongs,
                    albums = uiState.albums,
                    showUploadChoiceSheet = uiState.showUploadChoiceSheet,
                    isCloudConfigured = uiState.isCloudConfigured,
                    isSyncingCloud = uiState.isSyncingCloud,
                    onSyncNow = { viewModel.refreshCloudCatalog(silent = false) },
                    onNavigateHome = { viewModel.openHomeFromAdmin() },
                    onOpenUploadChoice = { viewModel.setUploadChoiceSheetVisible(true) },
                    onDismissUploadChoice = { viewModel.setUploadChoiceSheetVisible(false) },
                    onChooseSingleSong = { viewModel.openSingleSongUpload() },
                    onChooseAlbum = { viewModel.openAlbumUpload() },
                    onPlaySong = { song ->
                        viewModel.openHomeFromAdmin()
                        viewModel.playSong(song, uiState.allSongs, openPlayer = true)
                    },
                    onDeleteSong = { song -> viewModel.deleteSongAsAdmin(song) },
                    onDeleteAlbum = { album -> viewModel.deleteAlbumAsAdmin(album) },
                    onLogout = { viewModel.logout() }
                )
            }

            uiState.currentScreen == AppScreen.ADMIN_UPLOAD_SINGLE && uiState.session.isAdmin -> {
                SingleSongUploadScreen(
                    isUploading = uiState.isUploading,
                    uploadStatusText = uiState.uploadStatusText,
                    onBack = { viewModel.openAdminDashboard() },
                    onImportAudio = { uri -> viewModel.importAudioUri(uri) },
                    onImportImage = { uri -> viewModel.importImageUri(uri) },
                    onPublishSong = { draft ->
                        viewModel.publishSingleSong(draft) {}
                    }
                )
            }

            uiState.currentScreen == AppScreen.ADMIN_UPLOAD_ALBUM && uiState.session.isAdmin -> {
                AlbumUploadScreen(
                    isUploading = uiState.isUploading,
                    uploadStatusText = uiState.uploadStatusText,
                    onBack = { viewModel.openAdminDashboard() },
                    onImportAudio = { uri -> viewModel.importAudioUri(uri) },
                    onImportImage = { uri -> viewModel.importImageUri(uri) },
                    onPublishAlbum = { title, cover, tracks ->
                        viewModel.publishAlbum(title, cover, tracks) {}
                    }
                )
            }

            else -> {
                ConsumerMainShell(
                    uiState = uiState,
                    playbackState = playbackState,
                    isAdSdkReady = isAdSdkReady,
                    homeNativeAd = homeNativeAd,
                    onSelectTab = { viewModel.selectTab(it) },
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onRefreshCloud = {
                        TunoAdManager.refreshIfNeeded(context)
                        viewModel.refreshCloudCatalog(silent = false)
                    },
                    onOpenAdminDashboard = { viewModel.openAdminDashboard() },
                    onOpenAlbum = { viewModel.openAlbumDetail(it) },
                    onCloseAlbum = { viewModel.closeAlbumDetail() },
                    onOpenPlaylist = { viewModel.openPlaylistDetail(it) },
                    onClosePlaylist = { viewModel.closePlaylistDetail() },
                    onOpenDownloads = { viewModel.openDownloads() },
                    onCloseDownloads = { viewModel.closeDownloads() },
                    onCreatePlaylist = { viewModel.createPlaylist(it) },
                    onDeletePlaylist = { viewModel.deletePlaylist(it) },
                    onAddSongToPlaylist = { pl, song -> viewModel.addSongToPlaylist(pl, song) },
                    onRemoveSongFromPlaylist = { plId, song -> viewModel.removeSongFromPlaylist(plId, song) },
                    onPlaySong = { song, queue -> viewModel.playSong(song, queue, openPlayer = true) },
                    onLikeSong = { viewModel.toggleLike(it) },
                    onDownloadSong = requestSongDownload,
                    onShareSong = { viewModel.shareSong(context, it) },
                    onOpenAddToPlaylistSheet = { viewModel.openAddToPlaylistSheet(it) },
                    onOpenFullPlayer = { viewModel.openFullPlayer() },
                    onPrevious = { viewModel.previousTrack() },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onNext = { viewModel.nextTrack() },
                    onLogout = { viewModel.logout() }
                )
            }
        }

        // Full-Screen Cinematic Player Overlay (keeps consumer tab state intact underneath)
        AnimatedVisibility(
            visible = uiState.isFullPlayerOpen && playbackState.currentSong != null && uiState.session.isLoggedIn,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut()
        ) {
            val activeSongId = playbackState.currentSong?.id
            FullScreenPlayerScreen(
                playbackState = playbackState,
                isDownloading = activeSongId != null && activeSongId in uiState.downloadingSongIds,
                onDismiss = { viewModel.closeFullPlayer() },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onSeek = { viewModel.seekTo(it) },
                onPrevious = { viewModel.previousTrack() },
                onNext = { viewModel.nextTrack() },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onLike = { viewModel.toggleLike(it) },
                onDownload = requestSongDownload,
                onShare = { viewModel.shareSong(context, it) },
                onAddToPlaylist = { viewModel.openAddToPlaylistSheet(it) }
            )
        }

        // Rewarded Ad Confirmation Dialog for Offline Song Downloads
        val downloadTarget = pendingDownloadSong
        if (downloadTarget != null) {
            RewardedDownloadDialog(
                song = downloadTarget,
                isRewardedAdReady = isRewardedAdReady,
                isRewardedAdLoading = isRewardedAdLoading,
                onDismiss = { pendingDownloadSong = null },
                onConfirmWatchAndDownload = {
                    pendingDownloadSong = null
                    val activity = context as? Activity
                    if (activity != null && isRewardedAdReady) {
                        val wasPlaying = playbackState.isPlaying
                        if (wasPlaying) {
                            viewModel.pauseForAd()
                        }
                        TunoAdManager.showRewardedAdForDownload(
                            activity = activity,
                            onRewardEarned = { viewModel.downloadSong(downloadTarget) },
                            onDismissedWithoutReward = { viewModel.notifyToast(incompleteAdMessage) },
                            onUnavailable = { viewModel.downloadSong(downloadTarget) },
                            onFinished = {
                                if (wasPlaying) {
                                    viewModel.resumeAfterAd()
                                }
                            }
                        )
                    } else {
                        viewModel.downloadSong(downloadTarget)
                    }
                }
            )
        }

        // Add-to-Playlist Bottom Sheet
        val targetSong = uiState.songForPlaylistSheet
        if (targetSong != null) {
            AddToPlaylistBottomSheet(
                song = targetSong,
                playlists = uiState.playlists,
                onDismiss = { viewModel.dismissAddToPlaylistSheet() },
                onSelectPlaylist = { pl -> viewModel.addSongToPlaylist(pl, targetSong) },
                onCreateAndAdd = { name -> viewModel.createPlaylist(name, targetSong) }
            )
        }

        // Floating Glassmorphic Toast Notification
        TunoToastOverlay(
            message = uiState.toastMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        )
    }
}

@Composable
private fun ConsumerMainShell(
    uiState: TunoUiState,
    playbackState: PlaybackState,
    isAdSdkReady: Boolean,
    homeNativeAd: NativeAdDetails?,
    onSelectTab: (ConsumerTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefreshCloud: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onCloseAlbum: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onOpenDownloads: () -> Unit,
    onCloseDownloads: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (com.example.data.local.PlaylistEntity) -> Unit,
    onAddSongToPlaylist: (com.example.data.local.PlaylistEntity, com.example.data.local.SongEntity) -> Unit,
    onRemoveSongFromPlaylist: (Long, com.example.data.local.SongEntity) -> Unit,
    onPlaySong: (com.example.data.local.SongEntity, List<com.example.data.local.SongEntity>) -> Unit,
    onLikeSong: (com.example.data.local.SongEntity) -> Unit,
    onDownloadSong: (com.example.data.local.SongEntity) -> Unit,
    onShareSong: (com.example.data.local.SongEntity) -> Unit,
    onOpenAddToPlaylistSheet: (com.example.data.local.SongEntity) -> Unit,
    onOpenFullPlayer: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onLogout: () -> Unit
) {
    val hasMiniPlayer = playbackState.currentSong != null

    TunoObsidianBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 680.dp

            if (isWideScreen) {
                // Adaptive Tablet / Foldable Layout with NavigationRail
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    NavigationRail(
                        containerColor = MidnightSlate.copy(alpha = 0.92f),
                        contentColor = TextPure,
                        header = {
                            Box(modifier = Modifier.padding(vertical = 12.dp)) {
                                TunoGeometricLogo(size = 34.dp, animate = true)
                            }
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                    ) {
                        consumerNavItems.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = DeepIndigoSurface,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        ConsumerTabContent(
                            uiState = uiState,
                            activeSongId = playbackState.currentSong?.id,
                            isAdSdkReady = isAdSdkReady,
                            homeNativeAd = homeNativeAd,
                            bottomContentPadding = if (hasMiniPlayer) 104.dp else 28.dp,
                            onSearchQueryChange = onSearchQueryChange,
                            onRefreshCloud = onRefreshCloud,
                            onOpenAdminDashboard = onOpenAdminDashboard,
                            onSelectTab = onSelectTab,
                            onOpenAlbum = onOpenAlbum,
                            onCloseAlbum = onCloseAlbum,
                            onOpenPlaylist = onOpenPlaylist,
                            onClosePlaylist = onClosePlaylist,
                            onOpenDownloads = onOpenDownloads,
                            onCloseDownloads = onCloseDownloads,
                            onCreatePlaylist = onCreatePlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onAddSongToPlaylist = onAddSongToPlaylist,
                            onRemoveSongFromPlaylist = onRemoveSongFromPlaylist,
                            onPlaySong = onPlaySong,
                            onLikeSong = onLikeSong,
                            onDownloadSong = onDownloadSong,
                            onShareSong = onShareSong,
                            onOpenAddToPlaylistSheet = onOpenAddToPlaylistSheet,
                            onLogout = onLogout
                        )

                        if (hasMiniPlayer) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .widthIn(max = 720.dp)
                                    .navigationBarsPadding()
                                    .padding(bottom = 8.dp)
                            ) {
                                PersistentMiniPlayerBar(
                                    playbackState = playbackState,
                                    onOpenFullPlayer = onOpenFullPlayer,
                                    onPrevious = onPrevious,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onNext = onNext
                                )
                            }
                        }
                    }
                }
            } else {
                // Compact Handheld Layout with Persistent Mini-Player + Bottom NavigationBar
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ObsidianVoid.copy(alpha = 0.88f))
                        ) {
                            AnimatedVisibility(
                                visible = hasMiniPlayer,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut()
                            ) {
                                PersistentMiniPlayerBar(
                                    playbackState = playbackState,
                                    onOpenFullPlayer = onOpenFullPlayer,
                                    onPrevious = onPrevious,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onNext = onNext
                                )
                            }
                            NavigationBar(
                                containerColor = MidnightSlate.copy(alpha = 0.96f),
                                contentColor = TextPure,
                                tonalElevation = 0.dp
                            ) {
                                consumerNavItems.forEach { item ->
                                    val selected = uiState.activeTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { onSelectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = DeepIndigoSurface,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        ConsumerTabContent(
                            uiState = uiState,
                            activeSongId = playbackState.currentSong?.id,
                            isAdSdkReady = isAdSdkReady,
                            homeNativeAd = homeNativeAd,
                            bottomContentPadding = 24.dp,
                            onSearchQueryChange = onSearchQueryChange,
                            onRefreshCloud = onRefreshCloud,
                            onOpenAdminDashboard = onOpenAdminDashboard,
                            onSelectTab = onSelectTab,
                            onOpenAlbum = onOpenAlbum,
                            onCloseAlbum = onCloseAlbum,
                            onOpenPlaylist = onOpenPlaylist,
                            onClosePlaylist = onClosePlaylist,
                            onOpenDownloads = onOpenDownloads,
                            onCloseDownloads = onCloseDownloads,
                            onCreatePlaylist = onCreatePlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onAddSongToPlaylist = onAddSongToPlaylist,
                            onRemoveSongFromPlaylist = onRemoveSongFromPlaylist,
                            onPlaySong = onPlaySong,
                            onLikeSong = onLikeSong,
                            onDownloadSong = onDownloadSong,
                            onShareSong = onShareSong,
                            onOpenAddToPlaylistSheet = onOpenAddToPlaylistSheet,
                            onLogout = onLogout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsumerTabContent(
    uiState: TunoUiState,
    activeSongId: Long?,
    isAdSdkReady: Boolean,
    homeNativeAd: NativeAdDetails?,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onSearchQueryChange: (String) -> Unit,
    onRefreshCloud: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSelectTab: (ConsumerTab) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onCloseAlbum: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onOpenDownloads: () -> Unit,
    onCloseDownloads: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (com.example.data.local.PlaylistEntity) -> Unit,
    onAddSongToPlaylist: (com.example.data.local.PlaylistEntity, com.example.data.local.SongEntity) -> Unit,
    onRemoveSongFromPlaylist: (Long, com.example.data.local.SongEntity) -> Unit,
    onPlaySong: (com.example.data.local.SongEntity, List<com.example.data.local.SongEntity>) -> Unit,
    onLikeSong: (com.example.data.local.SongEntity) -> Unit,
    onDownloadSong: (com.example.data.local.SongEntity) -> Unit,
    onShareSong: (com.example.data.local.SongEntity) -> Unit,
    onOpenAddToPlaylistSheet: (com.example.data.local.SongEntity) -> Unit,
    onLogout: () -> Unit
) {
    when (uiState.activeTab) {
        ConsumerTab.HOME -> HomeScreen(
            isAdmin = uiState.session.isAdmin,
            isCloudConfigured = uiState.isCloudConfigured,
            isSyncingCloud = uiState.isSyncingCloud,
            allSongs = uiState.allSongs,
            albums = uiState.albums,
            selectedAlbumId = uiState.selectedAlbumId,
            activeSongId = activeSongId,
            downloadingSongIds = uiState.downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onRefreshCloud = onRefreshCloud,
            onOpenAdminDashboard = onOpenAdminDashboard,
            onOpenAlbum = onOpenAlbum,
            onCloseAlbum = onCloseAlbum,
            onPlaySong = onPlaySong,
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToPlaylist = onOpenAddToPlaylistSheet,
            isAdSdkReady = isAdSdkReady,
            nativeAd = homeNativeAd
        )

        ConsumerTab.SEARCH -> SearchScreen(
            searchQuery = uiState.searchQuery,
            searchResults = uiState.searchResults,
            activeSongId = activeSongId,
            downloadingSongIds = uiState.downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onSearchQueryChange = onSearchQueryChange,
            onPlaySong = onPlaySong,
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToPlaylist = onOpenAddToPlaylistSheet
        )

        ConsumerTab.LIKED -> LikedSongsScreen(
            likedSongs = uiState.likedSongs,
            activeSongId = activeSongId,
            downloadingSongIds = uiState.downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onPlaySong = onPlaySong,
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToPlaylist = onOpenAddToPlaylistSheet
        )

        ConsumerTab.PLAYLISTS -> MyPlaylistsScreen(
            playlists = uiState.playlists,
            allSongs = uiState.allSongs,
            selectedPlaylistId = uiState.selectedPlaylistId,
            activeSongId = activeSongId,
            downloadingSongIds = uiState.downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onOpenPlaylist = onOpenPlaylist,
            onClosePlaylist = onClosePlaylist,
            onCreatePlaylist = onCreatePlaylist,
            onDeletePlaylist = onDeletePlaylist,
            onAddSongToPlaylist = onAddSongToPlaylist,
            onRemoveSongFromPlaylist = onRemoveSongFromPlaylist,
            onPlaySong = onPlaySong,
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToPlaylistSheet = onOpenAddToPlaylistSheet
        )

        ConsumerTab.PROFILE -> if (uiState.isDownloadsOpen) {
            DownloadsScreen(
                downloadedSongs = uiState.downloadedSongs,
                activeSongId = activeSongId,
                downloadingSongIds = uiState.downloadingSongIds,
                bottomContentPadding = bottomContentPadding,
                onBack = onCloseDownloads,
                onPlaySong = onPlaySong,
                onLikeSong = onLikeSong,
                onDownloadSong = onDownloadSong,
                onShareSong = onShareSong,
                onAddToPlaylist = onOpenAddToPlaylistSheet
            )
        } else {
            ProfileScreen(
                session = uiState.session,
                likedCount = uiState.likedSongs.size,
                downloadedCount = uiState.downloadedSongs.size,
                playlistsCount = uiState.playlists.size,
                bottomContentPadding = bottomContentPadding,
                onOpenLikedSongs = { onSelectTab(ConsumerTab.LIKED) },
                onOpenDownloads = onOpenDownloads,
                onOpenPlaylists = { onSelectTab(ConsumerTab.PLAYLISTS) },
                onOpenAdminDashboard = onOpenAdminDashboard,
                onLogout = onLogout
            )
        }
    }
}
