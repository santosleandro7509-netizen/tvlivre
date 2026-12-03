package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistTracker
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.AppDatabase
import com.example.data.ChannelEntity
import com.example.data.ChannelProgramGuide
import com.example.data.ProgramGuideHelper
import com.example.data.StreamHealth
import com.example.data.TvRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab {
    LIVE_TV,
    EPG_GUIDE,
    PLAYLISTS
}

enum class SignalMode {
    EMPTY,
    TUNING,
    LIVE_HLS,
    PAUSED,
    SIMULATED
}

data class TvUiState(
    val channels: List<ChannelEntity> = emptyList(),
    val currentChannelId: String? = null,
    val selectedCategory: String = "Todos",
    val searchQuery: String = "",
    val activeTab: MainTab = MainTab.LIVE_TV,
    val signalMode: SignalMode = SignalMode.EMPTY,
    val forceSimulation: Boolean = false,
    val isMuted: Boolean = false,
    val volume: Float = 0.85f,
    val isFullscreen: Boolean = false,
    val controlsVisible: Boolean = true,
    val osdVisible: Boolean = false,
    val typedChannelDigits: String = "",
    val healthMap: Map<String, StreamHealth> = emptyMap(),
    val isDiagnosing: Boolean = false,
    val diagnosticSummary: String? = null,
    val isImporting: Boolean = false,
    val toastMessage: String? = null,
    val simNotice: String = "",
    val clockTime: String = "00:00",
    val clockDate: String = "HOJE",
    val currentGuide: ChannelProgramGuide? = null,
    val isRemoteSheetOpen: Boolean = false,
    val isAiSheetOpen: Boolean = false
) {
    val currentChannel: ChannelEntity?
        get() = channels.firstOrNull { it.id == currentChannelId }

    val categories: List<String>
        get() {
            val dynamic = channels.map { it.category }.filter { it.isNotBlank() }.distinct()
            return listOf("Todos", "Favoritos") + dynamic
        }

    val filteredChannels: List<ChannelEntity>
        get() = channels.filter { ch ->
            val catMatch = when (selectedCategory) {
                "Todos" -> true
                "Favoritos" -> ch.isFavorite
                else -> ch.category == selectedCategory
            }
            val queryMatch = if (searchQuery.isBlank()) {
                true
            } else {
                val q = searchQuery.trim().lowercase()
                ch.name.lowercase().contains(q) ||
                    ch.number.lowercase().contains(q) ||
                    ch.category.lowercase().contains(q)
            }
            catMatch && queryMatch
        }
}

@OptIn(UnstableApi::class)
class TvViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = TvRepository(application, database.channelDao())

    private val _uiState = MutableStateFlow(TvUiState())
    val uiState: StateFlow<TvUiState> = _uiState.asStateFlow()

    val exoPlayer: ExoPlayer

    private var osdJob: Job? = null
    private var digitJob: Job? = null
    private var controlsHideJob: Job? = null
    private var recoveryJob: Job? = null
    private var stabilityResetJob: Job? = null
    private var consecutiveRecoveryAttempts = 0
    private var initialTuneAttempted = false

    init {
        val okHttpFactory = OkHttpDataSource.Factory(repository.httpClient)
            .setUserAgent("BrasilTVPlus/1.0 (Android; Media3)")
        val dataSourceFactory = DefaultDataSource.Factory(application, okHttpFactory)

        exoPlayer = ExoPlayer.Builder(application)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()
            .apply {
                volume = 0.85f
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val state = _uiState.value
                        if (state.currentChannelId == null || state.forceSimulation) return
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                _uiState.update { it.copy(signalMode = SignalMode.TUNING) }
                            }
                            Player.STATE_READY -> {
                                val chId = state.currentChannelId
                                _uiState.update {
                                    it.copy(
                                        signalMode = if (playWhenReady) SignalMode.LIVE_HLS else SignalMode.PAUSED,
                                        healthMap = it.healthMap + (chId to StreamHealth.ONLINE),
                                        simNotice = ""
                                    )
                                }
                                scheduleRecoveryCounterReset()
                            }
                            Player.STATE_ENDED -> {
                                _uiState.update { it.copy(signalMode = SignalMode.PAUSED) }
                            }
                            Player.STATE_IDLE -> Unit
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        val state = _uiState.value
                        if (state.currentChannelId == null || state.forceSimulation) return
                        if (playbackState == Player.STATE_READY) {
                            _uiState.update {
                                it.copy(
                                    signalMode = if (isPlaying) SignalMode.LIVE_HLS else SignalMode.PAUSED
                                )
                            }
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val chId = _uiState.value.currentChannelId ?: return
                        if (_uiState.value.forceSimulation) return

                        val isLivePlaylistResetOrBehind = isRecoverableLiveError(error)
                        if (isLivePlaylistResetOrBehind && consecutiveRecoveryAttempts < MAX_LIVE_RECOVERY_ATTEMPTS) {
                            consecutiveRecoveryAttempts++
                            val delayMs = if (hasCause<HlsPlaylistTracker.PlaylistStuckException>(error)) 1000L else 300L
                            stabilityResetJob?.cancel()
                            recoveryJob?.cancel()
                            _uiState.update { it.copy(signalMode = SignalMode.TUNING) }
                            recoveryJob = viewModelScope.launch {
                                delay(delayMs)
                                if (_uiState.value.currentChannelId == chId && !_uiState.value.forceSimulation) {
                                    exoPlayer.seekToDefaultPosition()
                                    exoPlayer.prepare()
                                    exoPlayer.playWhenReady = true
                                }
                            }
                            return
                        }

                        _uiState.update {
                            it.copy(
                                signalMode = SignalMode.SIMULATED,
                                healthMap = it.healthMap + (chId to StreamHealth.OFFLINE_OR_SIMULATED),
                                simNotice = "Sinal instável ou reiniciado pelo servidor (${error.errorCodeName}). Toque em Reconectar HLS."
                            )
                        }
                    }
                })
            }

        observeChannels()
        startClockLoop()
    }

    private fun observeChannels() {
        viewModelScope.launch {
            repository.channelsFlow.collect { list ->
                val currentId = _uiState.value.currentChannelId
                _uiState.update { state ->
                    val validCurrent = list.firstOrNull { it.id == currentId }?.id
                        ?: list.firstOrNull()?.id
                    state.copy(
                        channels = list,
                        currentChannelId = validCurrent,
                        signalMode = if (list.isEmpty()) SignalMode.EMPTY else state.signalMode,
                        currentGuide = list.firstOrNull { it.id == validCurrent }?.let {
                            ProgramGuideHelper.buildGuide(it)
                        }
                    )
                }

                if (!initialTuneAttempted && list.isNotEmpty()) {
                    initialTuneAttempted = true
                    val savedId = repository.getLastChannelId()
                    val target = list.firstOrNull { it.id == savedId } ?: list.first()
                    tuneChannel(target.id, showOsd = false)
                } else if (list.isEmpty()) {
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
                }
            }
        }
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            while (true) {
                val (time, date) = ProgramGuideHelper.formatClock()
                _uiState.update { state ->
                    state.copy(
                        clockTime = time,
                        clockDate = date,
                        currentGuide = state.currentChannel?.let { ProgramGuideHelper.buildGuide(it) }
                    )
                }
                delay(15_000L)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun tuneChannel(channelId: String, showOsd: Boolean = true) {
        val channel = _uiState.value.channels.firstOrNull { it.id == channelId } ?: return
        val guide = ProgramGuideHelper.buildGuide(channel)

        recoveryJob?.cancel()
        stabilityResetJob?.cancel()
        consecutiveRecoveryAttempts = 0

        _uiState.update {
            it.copy(
                currentChannelId = channel.id,
                currentGuide = guide,
                activeTab = MainTab.LIVE_TV,
                signalMode = if (it.forceSimulation) SignalMode.SIMULATED else SignalMode.TUNING,
                simNotice = if (it.forceSimulation) "Modo Simulador Digital ativado manualmente." else ""
            )
        }

        viewModelScope.launch {
            repository.saveLastChannelId(channel.id)
        }

        if (showOsd) {
            triggerOsd()
        }

        if (_uiState.value.forceSimulation) {
            exoPlayer.stop()
            return
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(channel.streamUrl)
        if (channel.streamUrl.contains(".m3u8", ignoreCase = true) ||
            channel.streamUrl.contains("jmp2.uk", ignoreCase = true)
        ) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        exoPlayer.setMediaItem(mediaItemBuilder.build())
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        scheduleControlsAutoHide()
    }

    fun stepChannel(delta: Int) {
        val list = _uiState.value.filteredChannels.ifEmpty { _uiState.value.channels }
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == _uiState.value.currentChannelId }
        val nextIdx = if (idx == -1) 0 else (idx + delta + list.size) % list.size
        tuneChannel(list[nextIdx].id, showOsd = true)
    }

    fun pressRemoteDigit(digit: Char) {
        if (!digit.isDigit()) return
        val updated = (_uiState.value.typedChannelDigits + digit).takeLast(3)
        _uiState.update { it.copy(typedChannelDigits = updated, osdVisible = true) }

        digitJob?.cancel()
        digitJob = viewModelScope.launch {
            delay(1250L)
            val targetNum = updated.toIntOrNull()?.toString() ?: ""
            val match = _uiState.value.channels.firstOrNull {
                it.shortNum == targetNum || it.number.startsWith("$targetNum.")
            }
            _uiState.update { it.copy(typedChannelDigits = "") }
            if (match != null) {
                tuneChannel(match.id, showOsd = true)
            } else {
                showToast("Canal $targetNum não encontrado na grade")
                delay(1500L)
                _uiState.update { it.copy(osdVisible = false) }
            }
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.signalMode == SignalMode.SIMULATED) {
            retryCurrentStream()
            return
        }
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
            _uiState.update { it.copy(signalMode = SignalMode.PAUSED) }
        } else {
            exoPlayer.play()
            _uiState.update { it.copy(signalMode = SignalMode.LIVE_HLS) }
        }
        scheduleControlsAutoHide()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        exoPlayer.volume = if (nextMuted) 0f else _uiState.value.volume
        _uiState.update { it.copy(isMuted = nextMuted) }
        scheduleControlsAutoHide()
    }

    fun setVolume(newVolume: Float) {
        val clamped = newVolume.coerceIn(0f, 1f)
        val muted = clamped == 0f
        exoPlayer.volume = clamped
        _uiState.update { it.copy(volume = clamped, isMuted = muted) }
    }

    fun syncToLive() {
        val currentId = _uiState.value.currentChannelId ?: return
        if (exoPlayer.isCurrentMediaItemLive) {
            exoPlayer.seekToDefaultPosition()
            exoPlayer.play()
            showToast("Sincronizado com o sinal Ao Vivo")
        } else {
            tuneChannel(currentId, showOsd = false)
            showToast("Sinal resintonizado")
        }
    }

    fun toggleSimulationMode() {
        val nextSim = !_uiState.value.forceSimulation
        _uiState.update {
            it.copy(
                forceSimulation = nextSim,
                simNotice = if (nextSim) "Modo Simulador Digital ativado." else ""
            )
        }
        val chId = _uiState.value.currentChannelId ?: return
        tuneChannel(chId, showOsd = false)
    }

    fun retryCurrentStream() {
        val chId = _uiState.value.currentChannelId ?: return
        _uiState.update { it.copy(forceSimulation = false, simNotice = "") }
        tuneChannel(chId, showOsd = false)
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen, controlsVisible = true) }
        scheduleControlsAutoHide()
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreen = fullscreen) }
    }

    fun toggleControlsVisibility() {
        val next = !_uiState.value.controlsVisible
        _uiState.update { it.copy(controlsVisible = next) }
        if (next) scheduleControlsAutoHide()
    }

    private fun scheduleControlsAutoHide() {
        controlsHideJob?.cancel()
        controlsHideJob = viewModelScope.launch {
            delay(4500L)
            if (_uiState.value.signalMode == SignalMode.LIVE_HLS) {
                _uiState.update { it.copy(controlsVisible = false) }
            }
        }
    }

    private fun triggerOsd() {
        _uiState.update { it.copy(osdVisible = true) }
        osdJob?.cancel()
        osdJob = viewModelScope.launch {
            delay(3200L)
            if (_uiState.value.typedChannelDigits.isEmpty()) {
                _uiState.update { it.copy(osdVisible = false) }
            }
        }
    }

    fun setRemoteSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isRemoteSheetOpen = open) }
    }

    fun setAiSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isAiSheetOpen = open) }
    }

    fun toggleFavorite(channelId: String) {
        val ch = _uiState.value.channels.firstOrNull { it.id == channelId } ?: return
        val nextFav = !ch.isFavorite
        viewModelScope.launch {
            repository.toggleFavorite(channelId, nextFav)
            showToast(if (nextFav) "Adicionado aos favoritos" else "Removido dos favoritos")
        }
    }

    fun deleteChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteChannel(channelId)
            showToast("Canal removido")
        }
    }

    fun clearAllChannels() {
        viewModelScope.launch {
            repository.clearAllChannels()
            _uiState.update {
                it.copy(
                    currentChannelId = null,
                    signalMode = SignalMode.EMPTY,
                    healthMap = emptyMap(),
                    diagnosticSummary = null
                )
            }
            showToast("Lista de canais limpa")
        }
    }

    fun importFromUrl(url: String, customName: String = "") {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val result = repository.importFromUrl(url, customName)
            result.onSuccess { imported ->
                _uiState.update { it.copy(isImporting = false, activeTab = MainTab.LIVE_TV) }
                showToast("${imported.size} ${if (imported.size == 1) "canal importado" else "canais importados"}!")
                imported.firstOrNull()?.let { tuneChannel(it.id, showOsd = true) }
            }.onFailure { err ->
                _uiState.update { it.copy(isImporting = false) }
                showToast(err.message ?: "Não foi possível importar a URL.")
            }
        }
    }

    fun importFromText(rawText: String, fallbackTitle: String = "Canal Personalizado") {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val result = repository.importFromText(rawText, fallbackTitle)
            result.onSuccess { imported ->
                _uiState.update { it.copy(isImporting = false, activeTab = MainTab.LIVE_TV) }
                showToast("${imported.size} ${if (imported.size == 1) "canal importado" else "canais importados"}!")
                imported.firstOrNull()?.let { tuneChannel(it.id, showOsd = true) }
            }.onFailure { err ->
                _uiState.update { it.copy(isImporting = false) }
                showToast(err.message ?: "Falha ao processar lista M3U.")
            }
        }
    }

    fun importFromFileUri(contentResolver: ContentResolver, uri: Uri, fallbackName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            val textResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Não foi possível ler o arquivo selecionado.")
                }
            }
            textResult.onSuccess { content ->
                val result = repository.importFromText(content, fallbackName)
                result.onSuccess { imported ->
                    _uiState.update { it.copy(isImporting = false, activeTab = MainTab.LIVE_TV) }
                    showToast("${imported.size} canais carregados do arquivo!")
                    imported.firstOrNull()?.let { tuneChannel(it.id, showOsd = true) }
                }.onFailure { err ->
                    _uiState.update { it.copy(isImporting = false) }
                    showToast(err.message ?: "Arquivo M3U inválido.")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isImporting = false) }
                showToast(err.message ?: "Erro ao abrir arquivo.")
            }
        }
    }

    fun loadPresetBrazil() {
        importFromUrl("https://iptv-org.github.io/iptv/countries/br.m3u", "Brasil IPTV-org")
    }

    fun loadPresetPortuguese() {
        importFromUrl("https://iptv-org.github.io/iptv/languages/por.m3u", "Português IPTV-org")
    }

    fun runStreamDiagnostics() {
        val list = _uiState.value.channels
        if (list.isEmpty() || _uiState.value.isDiagnosing) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDiagnosing = true,
                    diagnosticSummary = "Testando sinais de ${list.size} canais…"
                )
            }

            val updatedMap = mutableMapOf<String, StreamHealth>()
            // Probe in batches of 8 to avoid socket saturation
            list.chunked(8).forEach { batch ->
                val results = batch.map { ch ->
                    async {
                        ch.id to repository.probeStreamHealth(ch.streamUrl)
                    }
                }.awaitAll()
                results.forEach { (id, health) -> updatedMap[id] = health }
                _uiState.update { state ->
                    state.copy(healthMap = state.healthMap + updatedMap)
                }
            }

            val onlineCount = updatedMap.values.count { it == StreamHealth.ONLINE }
            val offlineCount = updatedMap.size - onlineCount
            _uiState.update {
                it.copy(
                    isDiagnosing = false,
                    diagnosticSummary = "$onlineCount canais HLS online • $offlineCount instáveis/simulados"
                )
            }
        }
    }

    fun dismissDiagnosticSummary() {
        _uiState.update { it.copy(diagnosticSummary = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun scheduleRecoveryCounterReset() {
        stabilityResetJob?.cancel()
        stabilityResetJob = viewModelScope.launch {
            delay(10_000L)
            consecutiveRecoveryAttempts = 0
        }
    }

    private fun isRecoverableLiveError(error: PlaybackException): Boolean {
        return error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW ||
            hasCause<HlsPlaylistTracker.PlaylistResetException>(error) ||
            hasCause<HlsPlaylistTracker.PlaylistStuckException>(error)
    }

    private inline fun <reified T : Throwable> hasCause(throwable: Throwable): Boolean {
        var current: Throwable? = throwable
        while (current != null) {
            if (current is T) return true
            current = current.cause
        }
        return false
    }

    override fun onCleared() {
        super.onCleared()
        recoveryJob?.cancel()
        stabilityResetJob?.cancel()
        exoPlayer.release()
    }

    private companion object {
        const val MAX_LIVE_RECOVERY_ATTEMPTS = 3
    }
}
