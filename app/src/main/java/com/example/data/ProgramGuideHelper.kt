package com.example.data

import java.util.Calendar
import java.util.Locale

data class ProgramSlot(
    val title: String,
    val startTime: String,
    val endTime: String,
    val description: String
)

data class ChannelProgramGuide(
    val progressPercent: Int,
    val current: ProgramSlot,
    val next: ProgramSlot,
    val later: ProgramSlot
)

object ProgramGuideHelper {
    fun buildGuide(channel: ChannelEntity, nowMillis: Long = System.currentTimeMillis()): ChannelProgramGuide {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val progress = ((minute / 60f) * 100f).toInt().coerceIn(5, 98)

        val h0 = String.format(Locale.ROOT, "%02d:00", hour)
        val h1 = String.format(Locale.ROOT, "%02d:00", (hour + 1) % 24)
        val h2 = String.format(Locale.ROOT, "%02d:00", (hour + 2) % 24)
        val h3 = String.format(Locale.ROOT, "%02d:00", (hour + 3) % 24)

        val categoryLabel = channel.category.ifBlank { "TV Aberta" }

        return ChannelProgramGuide(
            progressPercent = progress,
            current = ProgramSlot(
                title = "${channel.name} Ao Vivo",
                startTime = h0,
                endTime = h1,
                description = channel.description.ifBlank { "Transmissão digital ao vivo • $categoryLabel" }
            ),
            next = ProgramSlot(
                title = "Programação ${channel.name}",
                startTime = h1,
                endTime = h2,
                description = "Continuação da grade oficial ao vivo."
            ),
            later = ProgramSlot(
                title = "Especial $categoryLabel",
                startTime = h2,
                endTime = h3,
                description = "Destaques da programação nacional e regional."
            )
        )
    }

    fun formatClock(nowMillis: Long = System.currentTimeMillis()): Pair<String, String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val timeText = String.format(
            Locale.ROOT,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        val days = arrayOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SÁB")
        val months = arrayOf("JAN", "FEV", "MAR", "ABR", "MAI", "JUN", "JUL", "AGO", "SET", "OUT", "NOV", "DEZ")
        val dayName = days[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val dayNum = String.format(Locale.ROOT, "%02d", cal.get(Calendar.DAY_OF_MONTH))
        val monthName = months[cal.get(Calendar.MONTH)]
        return timeText to "$dayName, $dayNum $monthName"
    }
}
