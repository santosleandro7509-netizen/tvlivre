package com.example.data

import java.net.URI
import java.util.UUID

object M3uParser {

    private val logoRegex = Regex("""tvg-logo="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val groupRegex = Regex("""group-title="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val chnoRegex = Regex("""tvg-chno="([^"]*)"""", RegexOption.IGNORE_CASE)

    fun sanitizeStreamUrl(raw: String): String {
        return raw.trim().trimEnd(')', ']', '.', ' ')
    }

    fun inferChannelName(streamUrl: String, index: Int): String {
        return try {
            val uri = URI(streamUrl)
            val segment = uri.path?.split("/")?.lastOrNull { it.isNotBlank() }
                ?: uri.host
                ?: "Canal $index"
            segment.replace(Regex("""\.m3u8?$""", RegexOption.IGNORE_CASE), "")
                .ifBlank { "Canal $index" }
        } catch (_: Exception) {
            "Canal $index"
        }
    }

    fun parseExtM3u(
        content: String,
        fallbackTitle: String = "Canal M3U",
        startingIndex: Int = 1
    ): List<ChannelEntity> {
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val result = mutableListOf<ChannelEntity>()
        var pendingName: String? = null
        var pendingLogo = ""
        var pendingCategory = "Importados M3U"
        var pendingChno = ""

        for (line in lines) {
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                pendingCategory = groupRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                    ?.ifBlank { "Importados M3U" } ?: "Importados M3U"
                pendingChno = chnoRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()

                val commaIdx = line.lastIndexOf(',')
                val title = if (commaIdx != -1) line.substring(commaIdx + 1).trim() else ""
                pendingName = title.ifBlank { fallbackTitle }
            } else if (!line.startsWith("#") &&
                (line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true))
            ) {
                val cleanUrl = sanitizeStreamUrl(line)
                if (cleanUrl.isNotBlank()) {
                    val idx = startingIndex + result.size
                    val shortNum = pendingChno.filter { it.isDigit() }.ifBlank { idx.toString() }
                    val displayNumber = if (pendingChno.contains('.')) pendingChno else "$shortNum.1"
                    val finalName = pendingName?.takeIf { it.isNotBlank() }
                        ?: fallbackTitle.takeIf { it.isNotBlank() && it != "Canal M3U" }
                        ?: inferChannelName(cleanUrl, idx)

                    result += ChannelEntity(
                        id = "ch_${UUID.nameUUIDFromBytes(cleanUrl.toByteArray())}",
                        number = displayNumber,
                        shortNum = shortNum,
                        name = finalName,
                        category = pendingCategory,
                        description = "Transmissão digital via lista M3U / HLS.",
                        logoUrl = pendingLogo,
                        streamUrl = cleanUrl,
                        isFavorite = false,
                        sortOrder = idx,
                        addedAt = System.currentTimeMillis()
                    )
                    pendingName = null
                    pendingLogo = ""
                    pendingCategory = "Importados M3U"
                    pendingChno = ""
                }
            }
        }
        return result
    }

    fun buildSingleChannel(
        name: String?,
        streamUrl: String,
        category: String = "Importados M3U",
        startingIndex: Int = 1
    ): ChannelEntity {
        val cleanUrl = sanitizeStreamUrl(streamUrl)
        val finalName = name?.trim()?.takeIf { it.isNotBlank() }
            ?: inferChannelName(cleanUrl, startingIndex)
        return ChannelEntity(
            id = "ch_${UUID.nameUUIDFromBytes(cleanUrl.toByteArray())}",
            number = "$startingIndex.1",
            shortNum = startingIndex.toString(),
            name = finalName,
            category = category,
            description = "Stream HLS direto importado pelo usuário.",
            logoUrl = "",
            streamUrl = cleanUrl,
            isFavorite = false,
            sortOrder = startingIndex,
            addedAt = System.currentTimeMillis()
        )
    }
}
