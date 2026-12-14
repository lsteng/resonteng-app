package com.example.data.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {

    private val isoDurationRegex = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")

    /**
     * Parses YouTube ISO-8601 duration strings (e.g., "PT10M24S", "PT1H2M5S") into total seconds.
     */
    fun parseIso8601Duration(isoDuration: String?): Int {
        if (isoDuration.isNullOrBlank()) return 0
        val match = isoDurationRegex.matchEntire(isoDuration.trim()) ?: return 0
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toIntOrNull() ?: 0
        val seconds = match.groupValues[3].toIntOrNull() ?: 0
        return hours * 3600 + minutes * 60 + seconds
    }

    /**
     * Formats seconds into "MM:SS" or "H:MM:SS".
     */
    fun formatTime(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Formats remaining time in human-friendly Traditional Chinese (e.g., "4 分 12 秒" or "45 秒").
     */
    fun formatRemainingChinese(remainingSeconds: Int): String {
        val safe = remainingSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return when {
            minutes >= 60 -> {
                val hours = minutes / 60
                val remMin = minutes % 60
                "${hours} 小時 ${remMin} 分"
            }
            minutes > 0 -> "${minutes} 分 ${seconds} 秒"
            else -> "${seconds} 秒"
        }
    }

    /**
     * Formats view counts into Traditional Chinese readable style (e.g., "1.2 萬次觀看", "3,450 次觀看").
     */
    fun formatViewCount(views: Long): String {
        if (views <= 0L) return "0 次觀看"
        return when {
            views >= 100_000_000L -> {
                val num = DecimalFormat("0.#").format(views / 100_000_000.0)
                "$num 億次觀看"
            }
            views >= 10_000L -> {
                val num = DecimalFormat("0.#").format(views / 10_000.0)
                "$num 萬次觀看"
            }
            else -> {
                val num = DecimalFormat("#,###").format(views)
                "$num 次觀看"
            }
        }
    }

    /**
     * Formats YouTube RFC 3339 timestamp (e.g., "2026-11-18T12:00:00Z") into "2026/11/18".
     */
    fun formatPublishDate(isoDate: String): String {
        if (isoDate.isBlank()) return ""
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            try {
                val parser = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed: Date = parser.parse(isoDate) ?: continue
                val output = SimpleDateFormat("yyyy/MM/dd", Locale.TRADITIONAL_CHINESE)
                return output.format(parsed)
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return isoDate.take(10).replace("-", "/")
    }
}
