package com.mpscpyq.app.domain

import com.mpscpyq.app.data.model.PaletteStatus
import java.util.Locale
import kotlin.math.max

object TimerUtils {
    fun remainingSeconds(deadlineEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): Long {
        return max(0L, (deadlineEpochMs - nowEpochMs + 999L) / 1000L)
    }

    fun isExpired(deadlineEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        return nowEpochMs >= deadlineEpochMs
    }

    fun elapsedSeconds(
        startedAtEpochMs: Long,
        durationSeconds: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long {
        val raw = max(0L, (nowEpochMs - startedAtEpochMs) / 1000L)
        return raw.coerceAtMost(durationSeconds)
    }

    fun formatCountdown(totalSeconds: Long): String {
        val safe = max(0L, totalSeconds)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationReadable(totalSeconds: Long): String {
        val safe = max(0L, totalSeconds)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun computePaletteStatus(
        isVisited: Boolean,
        selectedOption: String?,
        isMarkedForReview: Boolean
    ): PaletteStatus {
        val answered = !selectedOption.isNullOrBlank()
        return when {
            answered && isMarkedForReview -> PaletteStatus.ANSWERED_AND_MARKED
            isMarkedForReview -> PaletteStatus.MARKED_FOR_REVIEW
            answered -> PaletteStatus.ANSWERED
            isVisited -> PaletteStatus.NOT_ANSWERED
            else -> PaletteStatus.NOT_VISITED
        }
    }
}
