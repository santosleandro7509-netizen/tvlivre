package com.example.ui.components

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.ChannelEntity
import com.example.data.ChannelProgramGuide
import com.example.ui.SignalMode
import com.example.ui.TvUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBlue
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvLiveRed
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

@OptIn(UnstableApi::class)
@Composable
fun TvPlayerViewport(
    state: TvUiState,
    exoPlayer: ExoPlayer,
    onToggleControls: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleMute: () -> Unit,
    onSyncLive: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleSimulator: () -> Unit,
    onRetryStream: () -> Unit,
    onOpenRemote: () -> Unit,
    onLoadBrazilPreset: () -> Unit,
    onGoToPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .then(
                if (state.isFullscreen) Modifier.fillMaxSize()
                else Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
            )
            .background(Color.Black)
            .pointerInput(state.currentChannelId) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (verticalDragAccum < -80f) {
                            onNextChannel()
                        } else if (verticalDragAccum > 80f) {
                            onPrevChannel()
                        }
                        verticalDragAccum = 0f
                    },
                    onDragCancel = { verticalDragAccum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        verticalDragAccum += dragAmount
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls
            )
    ) {
        // 1. Native Media3 ExoPlayer Surface
        if (state.signalMode != SignalMode.EMPTY && state.signalMode != SignalMode.SIMULATED) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = true
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Simulated Digital Broadcast Fallback Overlay
        if (state.signalMode == SignalMode.SIMULATED && state.currentChannel != null) {
            SimulatedBroadcastView(
                channel = state.currentChannel!!,
                guide = state.currentGuide,
                notice = state.simNotice,
                onRetry = onRetryStream,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3. Empty Onboarding State inside Player
        if (state.signalMode == SignalMode.EMPTY) {
            EmptyPlayerOnboarding(
                isImporting = state.isImporting,
                onLoadBrazilPreset = onLoadBrazilPreset,
                onGoToPlaylists = onGoToPlaylists,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 4. Buffering / Tuning Overlay
        if (state.signalMode == SignalMode.TUNING && state.currentChannel != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = TvAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Sintonizando ${state.currentChannel!!.number} ${state.currentChannel!!.name}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 5. OSD Zapping Banner + Keypad Display
        AnimatedVisibility(
            visible = state.osdVisible && (state.currentChannel != null || state.typedChannelDigits.isNotEmpty()),
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            OsdZappingBanner(
                channel = state.currentChannel,
                guide = state.currentGuide,
                typedDigits = state.typedChannelDigits
            )
        }

        // 6. Intuitive Touch Controls Overlay
        AnimatedVisibility(
            visible = state.controlsVisible && state.signalMode != SignalMode.EMPTY,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            PlayerControlsOverlay(
                state = state,
                onPlayPause = onPlayPause,
                onPrevChannel = onPrevChannel,
                onNextChannel = onNextChannel,
                onToggleMute = onToggleMute,
                onSyncLive = onSyncLive,
                onToggleFullscreen = onToggleFullscreen,
                onToggleSimulator = onToggleSimulator,
                onOpenRemote = onOpenRemote
            )
        }
    }
}

@Composable
private fun EmptyPlayerOnboarding(
    isImporting: Boolean,
    onLoadBrazilPreset: () -> Unit,
    onGoToPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0A111F), TvBg, Color(0xFF06211A))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TvAccent.copy(alpha = 0.16f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = TvAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = TvTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Carregue canais abertos em 1 toque ou importe sua lista M3U",
                style = MaterialTheme.typography.bodyMedium,
                color = TvTextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onLoadBrazilPreset,
                    enabled = !isImporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TvAccent,
                        contentColor = Color(0xFF021A0E)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("player_quick_load_brazil")
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF021A0E)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Canais Brasil", fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onGoToPlaylists,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("player_open_playlists")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = TvAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Importar M3U", color = TvTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun SimulatedBroadcastView(
    channel: ChannelEntity,
    guide: ChannelProgramGuide?,
    notice: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F172A), Color(0xFF064E3B), TvBg)
                )
            )
    ) {
        // Subtle digital scanlines via Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            var y = 0f
            val step = 6f
            while (y < size.height) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.2f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(TvWarningAmber)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MODO SIMULADOR • 1080p60",
                            style = MaterialTheme.typography.labelSmall,
                            color = TvTextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = channel.number,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TvAccent,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.52f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TvAccent
                        ) {
                            Text(
                                text = "NO AR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF021A0E),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = guide?.current?.let { "${it.startTime} - ${it.endTime}" } ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = TvTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = guide?.current?.title ?: channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (notice.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TvAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRetry)
                        .testTag("retry_hls_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF021A0E),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_reconnect),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF021A0E)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OsdZappingBanner(
    channel: ChannelEntity?,
    guide: ChannelProgramGuide?,
    typedDigits: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        if (channel != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TvBg.copy(alpha = 0.92f),
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TvAccent,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = channel.name.take(2).uppercase(),
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF021A0E),
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = channel.number,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TvAccent,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TvTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = guide?.current?.title ?: "Ao Vivo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }

        if (typedDigits.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TvBg.copy(alpha = 0.95f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "CANAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvTextSecondary,
                        fontSize = 9.sp
                    )
                    Text(
                        text = typedDigits.padStart(2, '0'),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = TvAccent,
                        fontSize = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerControlsOverlay(
    state: TvUiState,
    onPlayPause: () -> Unit,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleMute: () -> Unit,
    onSyncLive: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleSimulator: () -> Unit,
    onOpenRemote: () -> Unit
) {
    val channel = state.currentChannel
    val guide = state.currentGuide

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.65f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.88f)
                    )
                )
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // Top status pill + Remote button
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SignalBadgePill(
                signalMode = state.signalMode,
                onClick = onSyncLive
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.forceSimulation) TvWarningAmber.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleSimulator)
                        .testTag("toggle_simulator_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = stringResource(R.string.action_simulator_mode),
                            tint = if (state.forceSimulation) TvWarningAmber else TvTextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Sim",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.forceSimulation) TvWarningAmber else TvTextPrimary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.5f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenRemote)
                        .testTag("player_remote_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsRemote,
                            contentDescription = stringResource(R.string.action_remote_control),
                            tint = TvBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Controle",
                            style = MaterialTheme.typography.labelMedium,
                            color = TvTextPrimary
                        )
                    }
                }
            }
        }

        // Bottom controls bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            if (channel != null && guide != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${channel.number} ${channel.name} • ${guide.current.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${guide.current.startTime}-${guide.current.endTime}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { guide.progressPercent / 100f },
                    color = TvAccent,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TvAccent,
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.testTag("play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.signalMode == SignalMode.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.action_play_pause),
                                tint = Color(0xFF021A0E)
                            )
                        }
                    }

                    IconButton(
                        onClick = onPrevChannel,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("prev_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = stringResource(R.string.action_prev_channel),
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = onNextChannel,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("next_channel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.action_next_channel),
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("mute_button")
                    ) {
                        Icon(
                            imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.action_mute_toggle),
                            tint = if (state.isMuted) TvLiveRed else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (state.isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(
                            if (state.isFullscreen) R.string.action_exit_fullscreen else R.string.action_fullscreen
                        ),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun SignalBadgePill(
    signalMode: SignalMode,
    onClick: () -> Unit
) {
    val (dotColor, label) = when (signalMode) {
        SignalMode.LIVE_HLS -> TvAccent to stringResource(R.string.badge_live_hls)
        SignalMode.TUNING -> TvBlue to stringResource(R.string.badge_buffering)
        SignalMode.PAUSED -> TvTextSecondary to "PAUSADO"
        SignalMode.SIMULATED -> TvWarningAmber to stringResource(R.string.badge_simulated)
        SignalMode.EMPTY -> TvTextSecondary to "SEM SINAL"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.55f),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
                fontSize = 10.sp
            )
        }
    }
}
