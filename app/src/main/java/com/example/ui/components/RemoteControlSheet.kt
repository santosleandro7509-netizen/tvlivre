package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.SignalMode
import com.example.ui.TvUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBorder
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvLiveRed
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteControlBottomSheet(
    state: TvUiState,
    onDismiss: () -> Unit,
    onPressDigit: (Char) -> Unit,
    onPrevChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onPlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSyncLive: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TvSurface,
        contentColor = TvTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Digital Number Display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.remote_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TvTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.remote_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextSecondary,
                        fontSize = 12.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TvBg,
                    border = BorderStroke(1.dp, TvAccent.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.typedChannelDigits.ifBlank {
                            state.currentChannel?.shortNum ?: "--"
                        }.padStart(2, '0'),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = TvAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Quick Zapping + Playback Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RemoteActionTile(
                    label = "CH -",
                    icon = Icons.Rounded.ChevronLeft,
                    onClick = onPrevChannel,
                    modifier = Modifier.weight(1f).testTag("remote_ch_prev")
                )
                RemoteActionTile(
                    label = if (state.signalMode == SignalMode.PAUSED) "Play" else "Pausar",
                    icon = if (state.signalMode == SignalMode.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    highlighted = true,
                    onClick = onPlayPause,
                    modifier = Modifier.weight(1f).testTag("remote_play_pause")
                )
                RemoteActionTile(
                    label = "CH +",
                    icon = Icons.Rounded.ChevronRight,
                    onClick = onNextChannel,
                    modifier = Modifier.weight(1f).testTag("remote_ch_next")
                )
            }

            // Volume Control Slider
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TvBg,
                border = BorderStroke(1.dp, TvBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TvCard,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleMute)
                            .testTag("remote_mute_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.action_mute_toggle),
                                tint = if (state.isMuted) TvLiveRed else TvAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Slider(
                        value = if (state.isMuted) 0f else state.volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = TvAccent,
                            activeTrackColor = TvAccent,
                            inactiveTrackColor = TvCard
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Numeric Keypad 1..9 + 0 + Sync + Fullscreen
            val rows = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9')
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowDigits ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowDigits.forEach { digit ->
                            NumericKeyButton(
                                digit = digit,
                                onClick = { onPressDigit(digit) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemoteActionTile(
                        label = "Ao Vivo",
                        icon = Icons.Rounded.Refresh,
                        onClick = onSyncLive,
                        modifier = Modifier.weight(1f).testTag("remote_sync_live")
                    )
                    NumericKeyButton(
                        digit = '0',
                        onClick = { onPressDigit('0') },
                        modifier = Modifier.weight(1f)
                    )
                    RemoteActionTile(
                        label = "Tela Cheia",
                        icon = Icons.Rounded.Fullscreen,
                        onClick = {
                            onDismiss()
                            onToggleFullscreen()
                        },
                        modifier = Modifier.weight(1f).testTag("remote_fullscreen")
                    )
                }
            }
        }
    }
}

@Composable
private fun NumericKeyButton(
    digit: Char,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TvCard,
        border = BorderStroke(1.dp, TvBorder),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("remote_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TvTextPrimary
            )
        }
    }
}

@Composable
private fun RemoteActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) TvAccent else TvCard,
        border = if (highlighted) null else BorderStroke(1.dp, TvBorder),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) Color(0xFF021A0E) else TvTextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 12.sp,
                color = if (highlighted) Color(0xFF021A0E) else TvTextPrimary
            )
        }
    }
}
