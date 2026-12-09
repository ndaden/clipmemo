package com.danstudios.reelnotes.domain.util

data class DetectedStepTimer(
    val totalSeconds: Int,
    val displayLabel: String
)

/**
 * Extracts actionable cooking or workout durations from step instructions
 * in French and English (e.g., "10 min", "45 secondes", "1h30", "1 min 30").
 */
object StepTimerDetector {

    // Pattern 1: Combined hours + minutes, e.g. "1h30", "1 h 15 min", "2 heures 30"
    private val HOUR_MIN_REGEX = Regex(
        """\b(\d{1,2})\s*(?:h|heures?|hours?|hr|hrs)\s*(\d{1,2})?\s*(?:min|minutes?|mn)?\b""",
        RegexOption.IGNORE_CASE
    )

    // Pattern 2: Combined minutes + seconds, e.g. "1 min 30", "2 minutes 45 s"
    private val MIN_SEC_REGEX = Regex(
        """\b(\d{1,3})\s*(?:min|minutes?|mn)\s*(?:et\s*|and\s*)?(\d{1,2})\s*(?:s|sec|secs|secondes?|seconds?)?\b""",
        RegexOption.IGNORE_CASE
    )

    // Pattern 3: Standalone range or single minutes, e.g. "10-12 min", "15 minutes", "8 mn"
    private val MINUTES_REGEX = Regex(
        """\b(?:\d{1,3}\s*[-–àto]+\s*)?(\d{1,3})\s*(?:minutes?|mins?|mn)\b""",
        RegexOption.IGNORE_CASE
    )

    // Pattern 4: Standalone seconds, e.g. "45 secondes", "30s", "45 sec"
    private val SECONDS_REGEX = Regex(
        """\b(?:\d{1,3}\s*[-–àto]+\s*)?(\d{1,3})\s*(?:secondes?|seconds?|secs?|s)\b""",
        RegexOption.IGNORE_CASE
    )

    fun detectTimers(instruction: String): List<DetectedStepTimer> {
        if (instruction.isBlank()) return emptyList()
        val foundSeconds = linkedSetOf<Int>()

        // Track matched ranges so sub-patterns don't double-count "1h30" as "30"
        val consumedRanges = mutableListOf<IntRange>()

        fun overlaps(range: IntRange): Boolean =
            consumedRanges.any { it.first <= range.last && range.first <= it.last }

        for (m in HOUR_MIN_REGEX.findAll(instruction)) {
            val h = m.groupValues[1].toIntOrNull() ?: continue
            val min = m.groupValues[2].takeIf { it.isNotBlank() }?.toIntOrNull() ?: 0
            val total = h * 3600 + min * 60
            if (total in 60..86_400) {
                foundSeconds.add(total)
                consumedRanges.add(m.range)
            }
        }

        for (m in MIN_SEC_REGEX.findAll(instruction)) {
            if (overlaps(m.range)) continue
            val min = m.groupValues[1].toIntOrNull() ?: continue
            val sec = m.groupValues[2].toIntOrNull() ?: continue
            if (sec in 1..59) {
                val total = min * 60 + sec
                if (total in 5..86_400) {
                    foundSeconds.add(total)
                    consumedRanges.add(m.range)
                }
            }
        }

        for (m in MINUTES_REGEX.findAll(instruction)) {
            if (overlaps(m.range)) continue
            val min = m.groupValues[1].toIntOrNull() ?: continue
            val total = min * 60
            if (total in 30..86_400) {
                foundSeconds.add(total)
                consumedRanges.add(m.range)
            }
        }

        for (m in SECONDS_REGEX.findAll(instruction)) {
            if (overlaps(m.range)) continue
            val sec = m.groupValues[1].toIntOrNull() ?: continue
            if (sec in 5..600) {
                foundSeconds.add(sec)
                consumedRanges.add(m.range)
            }
        }

        return foundSeconds.map { secs ->
            DetectedStepTimer(
                totalSeconds = secs,
                displayLabel = formatCountdown(secs)
            )
        }
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
