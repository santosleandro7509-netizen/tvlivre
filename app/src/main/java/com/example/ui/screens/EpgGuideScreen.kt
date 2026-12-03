package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChannelEntity
import com.example.data.ProgramGuideHelper
import com.example.ui.TvUiState
import com.example.ui.components.ChannelLogoBadge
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
fun EpgGuideScreen(
    state: TvUiState,
    onWatchChannel: (String) -> Unit,
    onGoToPlaylists: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.channels.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = TvAccent,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Guia de Programação vazio",
                    style = MaterialTheme.typography.titleMedium,
                    color = TvTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Importe uma lista de canais para visualizar a grade ao vivo e os próximos programas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onGoToPlaylists,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TvAccent,
                        contentColor = Color(0xFF021A0E)
                    )
                ) {
                    Text("Carregar Canais", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.currentChannel?.let { active ->
            item(key = "current_epg_spotlight") {
                val guide = state.currentGuide ?: ProgramGuideHelper.buildGuide(active)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TvSurface,
                    border = BorderStroke(1.5.dp, TvAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChannelLogoBadge(name = active.name, logoUrl = active.logoUrl, size = 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${active.number} • ${active.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TvTextPrimary
                                )
                                Text(
                                    text = "Sintonizado agora",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TvAccent
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EpgSlotMiniCard(
                                badge = stringResource(R.string.epg_now),
                                badgeColor = TvAccent,
                                title = guide.current.title,
                                time = "${guide.current.startTime}–${guide.current.endTime}",
                                progress = guide.progressPercent / 100f,
                                modifier = Modifier.weight(1f)
                            )
                            EpgSlotMiniCard(
                                badge = stringResource(R.string.epg_next),
                                badgeColor = TvBlue,
                                title = guide.next.title,
                                time = "${guide.next.startTime}–${guide.next.endTime}",
                                progress = null,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Grade Completa (${state.channels.size} canais)",
                style = MaterialTheme.typography.titleSmall,
                color = TvTextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(state.channels, key = { it.id }) { channel ->
            EpgChannelRowCard(
                channel = channel,
                isCurrent = channel.id == state.currentChannelId,
                onWatch = { onWatchChannel(channel.id) }
            )
        }
    }
}

@Composable
private fun EpgSlotMiniCard(
    badge: String,
    badgeColor: Color,
    title: String,
    time: String,
    progress: Float?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TvBg,
        border = BorderStroke(1.dp, TvBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor,
                    fontSize = 10.sp
                )
                Text(
                    text = time,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = TvTextSecondary
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = TvTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress != null) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = TvAccent,
                    trackColor = TvCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun EpgChannelRowCard(
    channel: ChannelEntity,
    isCurrent: Boolean,
    onWatch: () -> Unit
) {
    val guide = ProgramGuideHelper.buildGuide(channel)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrent) TvSurface else TvCard,
        border = BorderStroke(1.dp, if (isCurrent) TvAccent.copy(alpha = 0.6f) else TvBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onWatch)
            .testTag("epg_row_${channel.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChannelLogoBadge(name = channel.name, logoUrl = channel.logoUrl, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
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
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${guide.current.startTime} • ${guide.current.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "A seguir (${guide.next.startTime}): ${guide.next.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvTextSecondary.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isCurrent) TvAccentContainer else TvAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onWatch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isCurrent) TvAccent else Color(0xFF021A0E),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isCurrent) "No Ar" else stringResource(R.string.epg_watch_now),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCurrent) TvAccent else Color(0xFF021A0E)
                    )
                }
            }
        }
    }
}
