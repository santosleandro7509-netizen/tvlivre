package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChannelEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiAssistantViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data object Success : AiResponseState
    data class Error(val message: String) : AiResponseState
}

data class AiAssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val responseState: AiResponseState = AiResponseState.Idle,
    val lastFailedPrompt: String? = null
)

class AiAssistantViewModel : ViewModel() {

    private val sharedSystemInstruction: Content = content {
        text(
            "Você é o Assistente Inteligente do BrasilTV+, um aplicativo brasileiro de TV Aberta Digital e listas M3U/HLS. " +
                "Responda sempre em português do Brasil, de forma clara, objetiva e amigável. " +
                "Ajude o usuário a escolher o que assistir com base nos canais carregados no aplicativo, " +
                "explique sobre emissoras brasileiras, categorias de programação, formatos HLS/M3U8 e TV digital ISDB-Tb. " +
                "Nunca invente links .m3u8 falsos; quando recomendar canais, dê preferência aos canais que estão na lista do usuário."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()
    private var activeJob: Job? = null

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendPrompt(
        userPrompt: String,
        currentChannel: ChannelEntity?,
        allChannels: List<ChannelEntity>,
        clockTime: String
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return

        activeJob?.cancel()

        val contextBlock = buildContextSummary(currentChannel, allChannels, clockTime)
        val augmentedPrompt = "$contextBlock\n\nPergunta do usuário: $trimmed"

        _uiState.update { state ->
            state.copy(
                messages = state.messages + AiChatMessage(isUser = true, text = trimmed),
                responseState = AiResponseState.Loading,
                lastFailedPrompt = null
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val historySnapshot = conversationHistory.toList()
                val fullReply = runWithFallback { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val buffer = StringBuilder()
                    var hasEmittedText = false
                    chat.sendMessageStream(augmentedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            hasEmittedText = true
                            buffer.append(delta)
                            _uiState.update {
                                it.copy(responseState = AiResponseState.Streaming(buffer.toString()))
                            }
                        }
                    }
                    if (!hasEmittedText) "" else buffer.toString()
                }

                if (fullReply.isNotBlank()) {
                    conversationHistory.add(content("user") { text(augmentedPrompt) })
                    conversationHistory.add(content("model") { text(fullReply) })
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + AiChatMessage(isUser = false, text = fullReply),
                            responseState = AiResponseState.Success
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            responseState = AiResponseState.Error("O modelo retornou uma resposta vazia."),
                            lastFailedPrompt = trimmed
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI streaming timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error("A resposta demorou mais que o esperado. Tente novamente."),
                        lastFailedPrompt = trimmed
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _uiState.update {
                    it.copy(
                        responseState = AiResponseState.Error(
                            e.localizedMessage ?: "Falha ao consultar o assistente Gemini."
                        ),
                        lastFailedPrompt = trimmed
                    )
                }
            }
        }
    }

    fun clearConversation() {
        activeJob?.cancel()
        conversationHistory.clear()
        _uiState.value = AiAssistantUiState()
    }

    private fun buildContextSummary(
        currentChannel: ChannelEntity?,
        allChannels: List<ChannelEntity>,
        clockTime: String
    ): String {
        val sb = StringBuilder()
        sb.append("[Contexto atual do BrasilTV+ | Horário local: $clockTime]")
        if (currentChannel != null) {
            sb.append("\nCanal assistido agora: ${currentChannel.number} - ${currentChannel.name} (Categoria: ${currentChannel.category})")
        } else {
            sb.append("\nNenhum canal sintonizado no momento.")
        }

        if (allChannels.isNotEmpty()) {
            val categories = allChannels.map { it.category }.distinct().take(12).joinToString(", ")
            val sampleChannels = allChannels.take(35).joinToString("; ") { "${it.number} ${it.name} [${it.category}]" }
            sb.append("\nTotal de canais carregados: ${allChannels.size}. Categorias: $categories.")
            sb.append("\nAmostra dos canais disponíveis: $sampleChannels")
        } else {
            sb.append("\nA lista de canais ainda está vazia.")
        }
        return sb.toString()
    }
}
