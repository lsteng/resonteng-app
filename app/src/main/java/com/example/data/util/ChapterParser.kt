package com.example.data.util

import com.example.data.model.Chapter

/**
 * Parses chapter timestamps from YouTube video descriptions.
 *
 * Supported common formats:
 * - "00:00 開場白"
 * - "02:35 - 第一章：核心觀念"
 * - "[05:10] 第二章"
 * - "(08:45) 結語"
 * - "1:02:15 延伸思考"
 * - "第一章：核心觀念 02:35"
 */
object ChapterParser {

    // Matches leading timestamp like "00:00 Title", "[01:23] - Title", "(1:02:03) Title"
    private val leadingTimestampRegex = Regex(
        """^\s*[\[\(【（]?\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})\s*[\]\)】）]?\s*[-–—:|：•·]?\s*(.+?)\s*$"""
    )

    // Matches trailing timestamp like "Title - 02:35" or "Title (02:35)"
    private val trailingTimestampRegex = Regex(
        """^\s*(.+?)\s*[-–—:|：•·]?\s*[\[\(【（]?\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})\s*[\]\)】）]?\s*$"""
    )

    fun parse(description: String, totalDurationSeconds: Int = 0): List<Chapter> {
        if (description.isBlank()) return emptyList()

        val rawChapters = mutableListOf<Pair<Int, String>>()

        description.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            val leadingMatch = leadingTimestampRegex.matchEntire(line)
            if (leadingMatch != null) {
                val seconds = toSeconds(
                    hoursStr = leadingMatch.groupValues[1],
                    minutesStr = leadingMatch.groupValues[2],
                    secondsStr = leadingMatch.groupValues[3]
                )
                val title = cleanChapterTitle(leadingMatch.groupValues[4])
                if (seconds != null && title.isNotBlank()) {
                    rawChapters.add(seconds to title)
                }
                return@forEach
            }

            val trailingMatch = trailingTimestampRegex.matchEntire(line)
            if (trailingMatch != null) {
                val title = cleanChapterTitle(trailingMatch.groupValues[1])
                val seconds = toSeconds(
                    hoursStr = trailingMatch.groupValues[2],
                    minutesStr = trailingMatch.groupValues[3],
                    secondsStr = trailingMatch.groupValues[4]
                )
                if (seconds != null && title.isNotBlank()) {
                    rawChapters.add(seconds to title)
                }
            }
        }

        val sortedUnique = rawChapters
            .filter { (start, _) -> totalDurationSeconds <= 0 || start < totalDurationSeconds }
            .sortedBy { it.first }
            .distinctBy { it.first }

        return sortedUnique.mapIndexed { idx, (startSec, title) ->
            val nextStart = sortedUnique.getOrNull(idx + 1)?.first
                ?: totalDurationSeconds.takeIf { it > startSec }
            Chapter(
                index = idx,
                title = title,
                startSeconds = startSec,
                endSeconds = nextStart
            )
        }
    }

    /**
     * Finds the index of the active chapter for the given playback position.
     */
    fun findCurrentChapterIndex(chapters: List<Chapter>, currentSeconds: Int): Int {
        if (chapters.isEmpty()) return -1
        var activeIdx = 0
        for (i in chapters.indices) {
            if (currentSeconds >= chapters[i].startSeconds) {
                activeIdx = i
            } else {
                break
            }
        }
        return activeIdx
    }

    private fun toSeconds(hoursStr: String, minutesStr: String, secondsStr: String): Int? {
        val hours = if (hoursStr.isEmpty()) 0 else hoursStr.toIntOrNull() ?: return null
        val minutes = minutesStr.toIntOrNull() ?: return null
        val seconds = secondsStr.toIntOrNull() ?: return null
        if (seconds >= 60) return null
        if (hoursStr.isNotEmpty() && minutes >= 60) return null
        return hours * 3600 + minutes * 60 + seconds
    }

    private fun cleanChapterTitle(raw: String): String {
        return raw.trim()
            .trimStart('-', '–', '—', ':', '：', '|', '•', '·', ' ')
            .trimEnd('-', '–', '—', ':', '：', '|', ' ')
            .trim()
    }
}
