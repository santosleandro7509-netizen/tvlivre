package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.exoplayer.ExoPlayer
import com.example.R
import com.example.ai.AiAssistantViewModel
import com.example.data.StreamHealth
import com.example.ui.MainTab
import com.example.ui.TvUiState
import com.example.ui.TvViewModel
import com.example.ui.components.AiAssistantBottomSheet
import com.example.ui.components.CategoryFilterStrip
import com.example.ui.components.ChannelListCard
import com.example.ui.components.NowPlayingBannerCard
import com.example.ui.components.RemoteControlBottomSheet
import com.example.ui.components.TvPlayerViewport
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvAccentContainer
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBlue
import com.example.ui.theme.TvBorder
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun BrasilTvApp(
    viewModel: TvViewModel,
    aiViewModel: AiAssistantViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    // Handle fullscreen orientation + system bars cleanly
    LaunchedEffect(state.isFullscreen) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (state.isFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            WindowCompat.getInsetsController(window, window.decorView)
                .show(WindowInsetsCompat.Type.systemBars())
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler(enabled = state.isFullscreen) {
        viewModel.setFullscreen(false)
    }

    BackHandler(enabled = !state.isFullscreen && state.activeTab != MainTab.LIVE_TV) {
        viewModel.selectTab(MainTab.LIVE_TV)
    }

    if (state.isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            TvPlayerViewport(
                state = state,
                exoPlayer = viewModel.exoPlayer,
                onToggleControls = viewModel::toggleControlsVisibility,
                onPlayPause = viewModel::togglePlayPause,
                onPrevChannel = { viewModel.stepChannel(-1) },
                onNextChannel = { viewModel.stepChannel(1) },
                onToggleMute = viewModel::toggleMute,
                onSyncLive = viewModel::syncToLive,
                onToggleFullscreen = viewModel::toggleFullscreen,
                onToggleSimulator = viewModel::toggleSimulationMode,
                onRetryStream = viewModel::retryCurrentStream,
                onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                onLoadBrazilPreset = viewModel::loadPresetBrazil,
                onGoToPlaylists = {
                    viewModel.setFullscreen(false)
                    viewModel.selectTab(MainTab.PLAYLISTS)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            Scaffold(
                containerColor = TvBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    BrasilTvTopHeader(
                        clockTime = state.clockTime,
                        clockDate = state.clockDate,
                        channelCount = state.channels.size,
                        onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                        onOpenAi = { viewModel.setAiSheetOpen(true) }
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        BrasilTvBottomBar(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        BrasilTvNavRail(
                            activeTab = state.activeTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    when (state.activeTab) {
                        MainTab.LIVE_TV -> {
                            LiveTvTabContent(
                                state = state,
                                exoPlayer = viewModel.exoPlayer,
                                isExpanded = isExpanded,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        MainTab.EPG_GUIDE -> {
                            EpgGuideScreen(
                                state = state,
                                onWatchChannel = { id -> viewModel.tuneChannel(id, showOsd = true) },
                                onGoToPlaylists = { viewModel.selectTab(MainTab.PLAYLISTS) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        MainTab.PLAYLISTS -> {
                            PlaylistsScreen(
                                state = state,
                                onImportUrl = viewModel::importFromUrl,
                                onImportText = viewModel::importFromText,
                                onImportFileUri = { uri, label ->
                                    viewModel.importFromFileUri(context.contentResolver, uri, label)
                                },
                                onLoadBrazilPreset = viewModel::loadPresetBrazil,
                                onLoadPortuguesePreset = viewModel::loadPresetPortuguese,
                                onRunDiagnostics = viewModel::runStreamDiagnostics,
                                onClearAll = viewModel::clearAllChannels,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.isRemoteSheetOpen) {
        RemoteControlBottomSheet(
            state = state,
            onDismiss = { viewModel.setRemoteSheetOpen(false) },
            onPressDigit = viewModel::pressRemoteDigit,
            onPrevChannel = { viewModel.stepChannel(-1) },
            onNextChannel = { viewModel.stepChannel(1) },
            onPlayPause = viewModel::togglePlayPause,
            onToggleMute = viewModel::toggleMute,
            onVolumeChange = viewModel::setVolume,
            onSyncLive = viewModel::syncToLive,
            onToggleFullscreen = viewModel::toggleFullscreen
        )
    }

    if (state.isAiSheetOpen) {
        AiAssistantBottomSheet(
            aiViewModel = aiViewModel,
            currentChannel = state.currentChannel,
            allChannels = state.channels,
            clockTime = state.clockTime,
            onDismiss = { viewModel.setAiSheetOpen(false) }
        )
    }
}

@Composable
private fun BrasilTvTopHeader(
    clockTime: String,
    clockDate: String,
    channelCount: Int,
    onOpenRemote: () -> Unit,
    onOpenAi: () -> Unit
) {
    Surface(
        color = TvSurface.copy(alpha = 0.94f),
        border = BorderStroke(0.dp, Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TvAccent, Color(0xFF0EA5E9))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = stringResource(R.string.cd_app_logo),
                        tint = Color(0xFF021A0E),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TvTextPrimary, fontWeight = FontWeight.ExtraBold)) {
                                    append("Brasil")
                                }
                                withStyle(SpanStyle(color = TvAccent, fontWeight = FontWeight.ExtraBold)) {
                                    append("TV+")
                                }
                            },
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TvAccentContainer,
                            border = BorderStroke(1.dp, TvAccent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "ISDB-Tb HD",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = TvAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (channelCount > 0) "$channelCount canais carregados" else stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TvAccentContainer,
                    border = BorderStroke(1.dp, TvAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenAi)
                        .testTag("header_ai_button")
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(R.string.action_ask_ai),
                            tint = TvAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TvCard,
                    border = BorderStroke(1.dp, TvBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenRemote)
                        .testTag("header_remote_button")
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsRemote,
                            contentDescription = stringResource(R.string.action_remote_control),
                            tint = TvBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TvBg,
                    border = BorderStroke(1.dp, TvBorder)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = clockTime,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = TvTextPrimary
                        )
                        Text(
                            text = clockDate,
                            fontSize = 9.sp,
                            color = TvTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrasilTvBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationBar(
        containerColor = TvSurface,
        contentColor = TvTextPrimary
    ) {
        NavigationBarItem(
            selected = activeTab == MainTab.LIVE_TV,
            onClick = { onSelectTab(MainTab.LIVE_TV) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.LIVE_TV) Icons.Rounded.LiveTv else Icons.Outlined.LiveTv,
                    contentDescription = stringResource(R.string.nav_live_tv)
                )
            },
            label = { Text(stringResource(R.string.nav_live_tv)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            ),
            modifier = Modifier.testTag("nav_live_tv")
        )

        NavigationBarItem(
            selected = activeTab == MainTab.EPG_GUIDE,
            onClick = { onSelectTab(MainTab.EPG_GUIDE) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.EPG_GUIDE) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
                    contentDescription = stringResource(R.string.nav_epg_guide)
                )
            },
            label = { Text(stringResource(R.string.nav_epg_guide)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            ),
            modifier = Modifier.testTag("nav_epg_guide")
        )

        NavigationBarItem(
            selected = activeTab == MainTab.PLAYLISTS,
            onClick = { onSelectTab(MainTab.PLAYLISTS) },
            icon = {
                Icon(
                    imageVector = if (activeTab == MainTab.PLAYLISTS) Icons.Rounded.PlaylistPlay else Icons.Outlined.PlaylistPlay,
                    contentDescription = stringResource(R.string.nav_playlists)
                )
            },
            label = { Text(stringResource(R.string.nav_playlists)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            ),
            modifier = Modifier.testTag("nav_playlists")
        )
    }
}

@Composable
private fun BrasilTvNavRail(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationRail(
        containerColor = TvSurface,
        contentColor = TvTextPrimary
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        NavigationRailItem(
            selected = activeTab == MainTab.LIVE_TV,
            onClick = { onSelectTab(MainTab.LIVE_TV) },
            icon = { Icon(Icons.Rounded.LiveTv, contentDescription = stringResource(R.string.nav_live_tv)) },
            label = { Text(stringResource(R.string.nav_live_tv)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            )
        )
        NavigationRailItem(
            selected = activeTab == MainTab.EPG_GUIDE,
            onClick = { onSelectTab(MainTab.EPG_GUIDE) },
            icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = stringResource(R.string.nav_epg_guide)) },
            label = { Text(stringResource(R.string.nav_epg_guide)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            )
        )
        NavigationRailItem(
            selected = activeTab == MainTab.PLAYLISTS,
            onClick = { onSelectTab(MainTab.PLAYLISTS) },
            icon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = stringResource(R.string.nav_playlists)) },
            label = { Text(stringResource(R.string.nav_playlists)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color(0xFF021A0E),
                selectedTextColor = TvAccent,
                indicatorColor = TvAccent,
                unselectedIconColor = TvTextSecondary,
                unselectedTextColor = TvTextSecondary
            )
        )
    }
}

@Composable
private fun LiveTvTabContent(
    state: TvUiState,
    exoPlayer: ExoPlayer,
    isExpanded: Boolean,
    viewModel: TvViewModel,
    modifier: Modifier = Modifier
) {
    if (isExpanded) {
        // Canonical Tablet/Landscape Split View: Left Cinema Player + Right Channel Guide
        Row(
            modifier = modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TvPlayerViewport(
                    state = state,
                    exoPlayer = exoPlayer,
                    onToggleControls = viewModel::toggleControlsVisibility,
                    onPlayPause = viewModel::togglePlayPause,
                    onPrevChannel = { viewModel.stepChannel(-1) },
                    onNextChannel = { viewModel.stepChannel(1) },
                    onToggleMute = viewModel::toggleMute,
                    onSyncLive = viewModel::syncToLive,
                    onToggleFullscreen = viewModel::toggleFullscreen,
                    onToggleSimulator = viewModel::toggleSimulationMode,
                    onRetryStream = viewModel::retryCurrentStream,
                    onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                    onLoadBrazilPreset = viewModel::loadPresetBrazil,
                    onGoToPlaylists = { viewModel.selectTab(MainTab.PLAYLISTS) }
                )

                state.currentChannel?.let { active ->
                    NowPlayingBannerCard(
                        channel = active,
                        guide = state.currentGuide,
                        onToggleFavorite = { viewModel.toggleFavorite(active.id) },
                        onSyncLive = viewModel::syncToLive,
                        onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                        onAskAi = { viewModel.setAiSheetOpen(true) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
            ) {
                ChannelBrowserSection(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        // Intuitive Handheld Vertical Layout: Sticky Player + Channel List
        Column(modifier = modifier) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                TvPlayerViewport(
                    state = state,
                    exoPlayer = exoPlayer,
                    onToggleControls = viewModel::toggleControlsVisibility,
                    onPlayPause = viewModel::togglePlayPause,
                    onPrevChannel = { viewModel.stepChannel(-1) },
                    onNextChannel = { viewModel.stepChannel(1) },
                    onToggleMute = viewModel::toggleMute,
                    onSyncLive = viewModel::syncToLive,
                    onToggleFullscreen = viewModel::toggleFullscreen,
                    onToggleSimulator = viewModel::toggleSimulationMode,
                    onRetryStream = viewModel::retryCurrentStream,
                    onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                    onLoadBrazilPreset = viewModel::loadPresetBrazil,
                    onGoToPlaylists = { viewModel.selectTab(MainTab.PLAYLISTS) }
                )
            }

            state.currentChannel?.let { active ->
                NowPlayingBannerCard(
                    channel = active,
                    guide = state.currentGuide,
                    onToggleFavorite = { viewModel.toggleFavorite(active.id) },
                    onSyncLive = viewModel::syncToLive,
                    onOpenRemote = { viewModel.setRemoteSheetOpen(true) },
                    onAskAi = { viewModel.setAiSheetOpen(true) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            ChannelBrowserSection(
                state = state,
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun ChannelBrowserSection(
    state: TvUiState,
    viewModel: TvViewModel,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Quick Action Row: Title + Diagnostics + Search Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Canais (${state.filteredChannels.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TvTextPrimary
                )
                if (state.diagnosticSummary != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.diagnosticSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = TvAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { viewModel.dismissDiagnosticSummary() }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = viewModel::runStreamDiagnostics,
                    enabled = state.channels.isNotEmpty() && !state.isDiagnosing,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_diagnostics_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MedicalServices,
                        contentDescription = stringResource(R.string.action_test_signals),
                        tint = if (state.isDiagnosing) TvBlue else TvAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { showSearch = !showSearch },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_search_button")
                ) {
                    Icon(
                        imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_placeholder),
                        tint = if (showSearch || state.searchQuery.isNotBlank()) TvAccent else TvTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = showSearch || state.searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                placeholder = { Text(stringResource(R.string.search_placeholder), fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TvTextSecondary)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.clear_search),
                                tint = TvTextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TvAccent,
                    unfocusedBorderColor = TvBorder,
                    focusedTextColor = TvTextPrimary,
                    unfocusedTextColor = TvTextPrimary,
                    cursorColor = TvAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("channel_search_input")
            )
        }

        if (state.channels.isNotEmpty()) {
            CategoryFilterStrip(
                categories = state.categories,
                selectedCategory = state.selectedCategory,
                onSelectCategory = viewModel::selectCategory,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }

        if (state.filteredChannels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = TvTextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (state.channels.isEmpty()) {
                            "Toque em \"Canais Brasil\" acima ou vá para Listas M3U para começar."
                        } else {
                            "Nenhum canal encontrado para este filtro."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.filteredChannels, key = { it.id }) { channel ->
                    ChannelListCard(
                        channel = channel,
                        isSelected = channel.id == state.currentChannelId,
                        health = state.healthMap[channel.id] ?: StreamHealth.UNKNOWN,
                        onSelect = { viewModel.tuneChannel(channel.id, showOsd = true) },
                        onToggleFavorite = { viewModel.toggleFavorite(channel.id) }
                    )
                }
            }
        }
    }
}
