package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val Context.tvDataStore by preferencesDataStore(name = "brasiltv_prefs")

class TvRepository(
    private val context: Context,
    private val channelDao: ChannelDao
) {
    private val lastChannelKey = stringPreferencesKey("last_channel_id")

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val probeClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    val channelsFlow: Flow<List<ChannelEntity>> = channelDao.observeAllChannels()

    val lastChannelIdFlow: Flow<String?> = context.tvDataStore.data.map { prefs ->
        prefs[lastChannelKey]
    }

    suspend fun saveLastChannelId(channelId: String?) {
        context.tvDataStore.edit { prefs ->
            if (channelId != null) {
                prefs[lastChannelKey] = channelId
            } else {
                prefs.remove(lastChannelKey)
            }
        }
    }

    suspend fun importFromUrl(url: String, customName: String?): Result<List<ChannelEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = M3uParser.sanitizeStreamUrl(url)
                require(cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)) {
                    "Informe uma URL válida começando com http:// ou https://"
                }

                val existing = channelDao.getAllChannelsSnapshot()
                val existingUrls = existing.map { it.streamUrl }.toSet()
                val existingFavIds = existing.filter { it.isFavorite }.map { it.id }.toSet()
                val nextIndex = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1

                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", "BrasilTVPlus/1.0 (Android; Media3)")
                    .build()

                val bodyText = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        // Even if GET fails with 403/405 for a stream URL, allow direct HLS playback attempt if .m3u8
                        if (cleanUrl.contains(".m3u8", ignoreCase = true) || cleanUrl.contains("jmp2.uk", ignoreCase = true)) {
                            ""
                        } else {
                            error("Servidor respondeu HTTP ${response.code}")
                        }
                    } else {
                        response.body?.string().orEmpty()
                    }
                }

                val parsedChannels = when {
                    bodyText.contains("#EXTINF", ignoreCase = true) -> {
                        M3uParser.parseExtM3u(
                            content = bodyText,
                            fallbackTitle = customName?.takeIf { it.isNotBlank() } ?: "Canal M3U",
                            startingIndex = nextIndex
                        )
                    }
                    bodyText.contains("#EXT-X-STREAM-INF", ignoreCase = true) ||
                        bodyText.contains("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                        bodyText.contains("#EXTM3U", ignoreCase = true) ||
                        cleanUrl.contains(".m3u8", ignoreCase = true) ||
                        cleanUrl.contains("jmp2.uk", ignoreCase = true) -> {
                        listOf(
                            M3uParser.buildSingleChannel(
                                name = customName,
                                streamUrl = cleanUrl,
                                startingIndex = nextIndex
                            )
                        )
                    }
                    else -> {
                        // Try line-by-line raw URLs if text contains links
                        val rawParsed = M3uParser.parseExtM3u(bodyText, customName ?: "Canal M3U", nextIndex)
                        if (rawParsed.isNotEmpty()) rawParsed
                        else error("Conteúdo M3U/M3U8 inválido ou vazio.")
                    }
                }

                val merged = parsedChannels
                    .filterNot { it.streamUrl in existingUrls }
                    .map { ch ->
                        if (ch.id in existingFavIds) ch.copy(isFavorite = true) else ch
                    }

                val toSave = merged.ifEmpty { parsedChannels }
                channelDao.insertAll(toSave)
                toSave
            }
        }

    suspend fun importFromText(rawText: String, fallbackTitle: String = "Canal M3U"): Result<List<ChannelEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existing = channelDao.getAllChannelsSnapshot()
                val existingFavIds = existing.filter { it.isFavorite }.map { it.id }.toSet()
                val nextIndex = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1

                val parsed = M3uParser.parseExtM3u(
                    content = rawText,
                    fallbackTitle = fallbackTitle,
                    startingIndex = nextIndex
                ).map { ch ->
                    if (ch.id in existingFavIds) ch.copy(isFavorite = true) else ch
                }

                require(parsed.isNotEmpty()) {
                    "Nenhum link http/https válido encontrado no texto ou arquivo."
                }
                channelDao.insertAll(parsed)
                parsed
            }
        }

    suspend fun toggleFavorite(channelId: String, isFavorite: Boolean) {
        withContext(Dispatchers.IO) {
            channelDao.setFavorite(channelId, isFavorite)
        }
    }

    suspend fun deleteChannel(channelId: String) {
        withContext(Dispatchers.IO) {
            channelDao.deleteChannel(channelId)
        }
    }

    suspend fun clearAllChannels() {
        withContext(Dispatchers.IO) {
            channelDao.clearAll()
            saveLastChannelId(null)
        }
    }

    suspend fun probeStreamHealth(streamUrl: String): StreamHealth = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", "BrasilTVPlus/1.0 (Android)")
                .get()
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) StreamHealth.ONLINE else StreamHealth.OFFLINE_OR_SIMULATED
            }
        } catch (_: Exception) {
            StreamHealth.OFFLINE_OR_SIMULATED
        }
    }

    suspend fun getLastChannelId(): String? = lastChannelIdFlow.first()
}
