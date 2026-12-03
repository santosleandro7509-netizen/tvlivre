package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.AiAssistantViewModel
import com.example.ai.AiChatMessage
import com.example.ai.AiResponseState
import com.example.data.ChannelEntity
import com.example.ui.theme.TvAccent
import com.example.ui.theme.TvAccentContainer
import com.example.ui.theme.TvBg
import com.example.ui.theme.TvBlue
import com.example.ui.theme.TvBorder
import com.example.ui.theme.TvCard
import com.example.ui.theme.TvLiveRed
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantBottomSheet(
    aiViewModel: AiAssistantViewModel,
    currentChannel: ChannelEntity?,
    allChannels: List<ChannelEntity>,
    clockTime: String,
    onDismiss: () -> Unit
) {
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = remember(currentChannel?.id, allChannels.size) {
        buildList {
            if (currentChannel != null) {
                add("Sobre o canal ${currentChannel.name}")
            }
            add("O que assistir agora?")
            add("Recomende canais de notícias ou esportes")
            add("Como importar listas M3U8?")
        }
    }

    LaunchedEffect(aiState.messages.size, aiState.responseState) {
        val totalItems = aiState.messages.size + if (aiState.responseState !is AiResponseState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TvSurface,
        contentColor = TvTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TvAccentContainer,
                        border = BorderStroke(1.dp, TvAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TvAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.ai_assistant_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TvTextPrimary
                        )
                        Text(
                            text = currentChannel?.let { "Assistindo: ${it.number} ${it.name}" }
                                ?: stringResource(R.string.ai_assistant_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TvTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                if (aiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = aiViewModel::clearConversation,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_clear_chat")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.ai_clear_chat),
                            tint = TvTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Suggestion Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(quickPrompts) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TvCard,
                        border = BorderStroke(1.dp, TvBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = aiState.responseState !is AiResponseState.Loading) {
                                aiViewModel.sendPrompt(suggestion, currentChannel, allChannels, clockTime)
                            }
                            .testTag("ai_chip_${suggestion.hashCode()}")
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = TvAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Chat Messages / Empty State
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (aiState.messages.isEmpty() && aiState.responseState is AiResponseState.Idle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = TvAccent.copy(alpha = 0.7f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Pergunte sobre canais, horários ou peça recomendações personalizadas da sua grade.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TvTextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        items(aiState.messages, key = { it.id }) { msg ->
                            ChatBubble(message = msg)
                        }

                        when (val resp = aiState.responseState) {
                            is AiResponseState.Loading -> {
                                item(key = "ai_loading") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = TvCard,
                                        border = BorderStroke(1.dp, TvBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = TvAccent
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = "Consultando Guia IA…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TvTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            is AiResponseState.Streaming -> {
                                item(key = "ai_streaming") {
                                    ChatBubble(
                                        message = AiChatMessage(
                                            id = "streaming_live",
                                            isUser = false,
                                            text = resp.text
                                        )
                                    )
                                }
                            }
                            is AiResponseState.Error -> {
                                item(key = "ai_error") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = TvLiveRed.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, TvLiveRed.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = resp.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TvTextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val retryPrompt = aiState.lastFailedPrompt
                                            if (retryPrompt != null) {
                                                IconButton(
                                                    onClick = {
                                                        aiViewModel.sendPrompt(
                                                            retryPrompt,
                                                            currentChannel,
                                                            allChannels,
                                                            clockTime
                                                        )
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = "Tentar novamente",
                                                        tint = TvAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.ai_input_placeholder),
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TvAccent,
                        unfocusedBorderColor = TvBorder,
                        focusedTextColor = TvTextPrimary,
                        unfocusedTextColor = TvTextPrimary,
                        cursorColor = TvAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                val isBusy = aiState.responseState is AiResponseState.Loading ||
                    aiState.responseState is AiResponseState.Streaming

                Surface(
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isBusy) TvAccent else TvCard,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            val toSend = inputText
                            inputText = ""
                            aiViewModel.sendPrompt(toSend, currentChannel, allChannels, clockTime)
                        },
                        enabled = inputText.isNotBlank() && !isBusy,
                        modifier = Modifier.testTag("ai_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.ai_send),
                            tint = if (inputText.isNotBlank() && !isBusy) Color(0xFF021A0E) else TvTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (message.isUser) 14.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 14.dp
            ),
            color = if (message.isUser) TvBlue.copy(alpha = 0.25f) else TvBg,
            border = BorderStroke(
                1.dp,
                if (message.isUser) TvBlue.copy(alpha = 0.5f) else TvBorder
            ),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = TvTextPrimary,
                fontWeight = if (message.isUser) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
