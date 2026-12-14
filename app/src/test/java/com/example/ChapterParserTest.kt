package com.example

import com.example.data.util.ChapterParser
import com.example.data.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterParserTest {

    @Test
    fun parse_standardYouTubeDescriptionChapters() {
        val description = """
            今天帶你聽這本經典好書！
            
            章節目錄：
            00:00 開場白
            02:15 - 第一章：為什麼我們總是焦慮
            [05:40] 第二章：建立深夜儀式感
            (09:10) 結語與行動建議
            
            歡迎訂閱 ResonTeng 頻道。
        """.trimIndent()

        val chapters = ChapterParser.parse(description, totalDurationSeconds = 660)

        assertEquals(4, chapters.size)
        assertEquals(0, chapters[0].startSeconds)
        assertEquals("開場白", chapters[0].title)
        assertEquals(135, chapters[1].startSeconds)
        assertEquals("第一章：為什麼我們總是焦慮", chapters[1].title)
        assertEquals(340, chapters[2].startSeconds)
        assertEquals("第二章：建立深夜儀式感", chapters[2].title)
        assertEquals(550, chapters[3].startSeconds)
        assertEquals("結語與行動建議", chapters[3].title)
        assertEquals(660, chapters[3].endSeconds)
    }

    @Test
    fun findCurrentChapterIndex_tracksActiveChapterAccurately() {
        val chapters = ChapterParser.parse(
            """
            00:00 序章
            03:00 核心觀點
            07:30 總結
            """.trimIndent(),
            totalDurationSeconds = 600
        )

        assertEquals(0, ChapterParser.findCurrentChapterIndex(chapters, 45))
        assertEquals(1, ChapterParser.findCurrentChapterIndex(chapters, 180))
        assertEquals(1, ChapterParser.findCurrentChapterIndex(chapters, 449))
        assertEquals(2, ChapterParser.findCurrentChapterIndex(chapters, 450))
    }

    @Test
    fun formatters_parseDurationAndFormatViewsCorrectly() {
        assertEquals(624, Formatters.parseIso8601Duration("PT10M24S"))
        assertEquals(3725, Formatters.parseIso8601Duration("PT1H2M5S"))
        assertEquals("10:24", Formatters.formatTime(624))
        assertEquals("1:02:05", Formatters.formatTime(3725))
        assertEquals("1.2 萬次觀看", Formatters.formatViewCount(12_340))
        assertEquals("8,430 次觀看", Formatters.formatViewCount(8_430))
        assertEquals("2026/12/10", Formatters.formatPublishDate("2026-12-10T14:30:00Z"))
    }
}
