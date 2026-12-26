package com.mpscpyq.app

import com.mpscpyq.app.data.model.PaletteStatus
import com.mpscpyq.app.domain.ContentHasher
import com.mpscpyq.app.domain.TimerUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerAndHashTest {

    @Test
    fun calculatesBackgroundRemainingTimeAndExpiry() {
        val start = 1_000_000L
        val deadline = start + 60_000L // 60 seconds
        assertEquals(60L, TimerUtils.remainingSeconds(deadline, start))
        assertEquals(30L, TimerUtils.remainingSeconds(deadline, start + 30_000L))
        assertFalse(TimerUtils.isExpired(deadline, start + 59_999L))
        assertTrue(TimerUtils.isExpired(deadline, deadline))
        assertEquals(0L, TimerUtils.remainingSeconds(deadline, deadline + 5_000L))
    }

    @Test
    fun formatsCountdownCorrectly() {
        assertEquals("05:09", TimerUtils.formatCountdown(309))
        assertEquals("1:00:05", TimerUtils.formatCountdown(3605))
    }

    @Test
    fun mapsAllFivePaletteStates() {
        assertEquals(PaletteStatus.NOT_VISITED, TimerUtils.computePaletteStatus(false, null, false))
        assertEquals(PaletteStatus.NOT_ANSWERED, TimerUtils.computePaletteStatus(true, null, false))
        assertEquals(PaletteStatus.ANSWERED, TimerUtils.computePaletteStatus(true, "B", false))
        assertEquals(PaletteStatus.MARKED_FOR_REVIEW, TimerUtils.computePaletteStatus(true, null, true))
        assertEquals(PaletteStatus.ANSWERED_AND_MARKED, TimerUtils.computePaletteStatus(true, "C", true))
    }

    @Test
    fun deduplicatesMarathiAndWhitespaceVariations() {
        val h1 = ContentHasher.computeQuestionHash(
            "भारतीय संविधानाचे  शिल्पकार कोण?", "डॉ. आंबेडकर", "नेहरू", "गांधी", "पटेल"
        )
        val h2 = ContentHasher.computeQuestionHash(
            "  भारतीय संविधानाचे शिल्पकार कोण? ", "डॉ. आंबेडकर", "नेहरू", "गांधी", "पटेल"
        )
        val h3 = ContentHasher.computeQuestionHash(
            "महाराष्ट्राची राजधानी कोणती?", "मुंबई", "पुणे", "नागपूर", "नाशिक"
        )
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }
}
