package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.ChannelEntity
import com.example.data.ChannelProgramGuide
import com.example.data.StreamHealth
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvAccentContainer
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBlue
import com.example.ui.theme.TvBorder
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvHover
import com.example.ui.theme.TvRoseFavorite
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.ui.theme.TvWarningAmber

@Composable
fun ChannelLogoBadge(
    name: String,
    logoUrl: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "TV" }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = TvBg,
        border = BorderStroke(1.dp, TvBorder),
        modifier = modifier.size(size)
    ) {
        if (logoUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = stringResource(R.string.cd_channel_logo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                loading = {
                    MonogramPlaceholder(initials = initials)
                },
                error = {
                    MonogramPlaceholder(initials = initials)
                }
            )
        } else {
            MonogramPlaceholder(initials = initials)
        }
    }
}

@Composable
private fun MonogramPlaceholder(initials: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF162033), Color(0xFF0E1726))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = TvTextPrimary
        )
    }
}

@Composable
fun CategoryFilterStrip(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories, key = { it }) { cat ->
            val selected = cat == selectedCategory
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) TvAccent else TvCard,
                border = if (selected) null else BorderStroke(1.dp, TvBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectCategory(cat) }
                    .testTag("category_chip_$cat")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cat == "Favoritos") {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF021A0E) else TvRoseFavorite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp,
                        color = if (selected) Color(0xFF021A0E) else TvTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun NowPlayingBannerCard(
    channel: ChannelEntity,
    guide: ChannelProgramGuide?,
    onToggleFavorite: () -> Unit,
    onSyncLive: () -> Unit,
    onOpenRemote: () -> Unit,
    onAskAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TvSurface,
        border = BorderStroke(1.dp, TvBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelLogoBadge(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    size = 46.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TvAccentContainer
                        ) {
                            Text(
                                text = channel.number,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TvAccent,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = guide?.current?.let { "${it.title} • ${it.startTime}–${it.endTime}" }
                            ?: channel.category,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_favorite_button")
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.action_favorite),
                        tint = if (channel.isFavorite) TvRoseFavorite else TvTextSecondary
                    )
                }

                IconButton(
                    onClick = onSyncLive,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_sync_live),
                        tint = TvAccent
                    )
                }

                IconButton(
                    onClick = onAskAi,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_ai_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.action_ask_ai),
                        tint = TvAccent
                    )
                }

                IconButton(
                    onClick = onOpenRemote,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_remote_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SettingsRemote,
                        contentDescription = stringResource(R.string.action_remote_control),
                        tint = TvBlue
                    )
                }
            }

            if (guide != null) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { guide.progressPercent / 100f },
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
fun ChannelListCard(
    channel: ChannelEntity,
    isSelected: Boolean,
    health: StreamHealth,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) TvHover else TvCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) TvAccent.copy(alpha = 0.75f) else TvBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelect)
            .testTag("channel_card_${channel.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChannelLogoBadge(
                name = channel.name,
                logoUrl = channel.logoUrl,
                size = 42.dp
            )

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
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = TvTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = channel.category,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    color = TvTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                LiveEqualizerIndicator(modifier = Modifier.padding(end = 6.dp))
            }

            when (health) {
                StreamHealth.ONLINE -> HealthTag(label = "HLS", color = TvAccent)
                StreamHealth.OFFLINE_OR_SIMULATED -> HealthTag(label = "SIM", color = TvWarningAmber)
                StreamHealth.TESTING -> HealthTag(label = "…", color = TvBlue)
                StreamHealth.UNKNOWN -> Unit
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_channel_${channel.id}")
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.action_favorite),
                    tint = if (channel.isFavorite) TvRoseFavorite else TvTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HealthTag(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier.padding(end = 4.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun LiveEqualizerIndicator(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(TvAccent)
            )
        }
    }
}
