package com.example.domain.engine

import kotlin.math.max
import kotlin.math.roundToInt

data class TypingStatsSnapshot(
    val wpm: Int,
    val netWpm: Int,
    val accuracyPercent: Int,
    val correctChars: Int,
    val incorrectChars: Int,
    val totalKeystrokes: Int,
    val elapsedSeconds: Int
)

object TypingMetricsCalculator {

    fun calculateWpm(correctChars: Int, elapsedMs: Long): Int {
        if (correctChars <= 0 || elapsedMs <= 500L) return 0
        val minutes = elapsedMs / 60_000.0
        return ((correctChars / 5.0) / minutes).roundToInt().coerceAtLeast(0)
    }

    fun calculateNetWpm(correctChars: Int, uncorrectedErrors: Int, elapsedMs: Long): Int {
        if (elapsedMs <= 500L) return 0
        val minutes = elapsedMs / 60_000.0
        val gross = (correctChars / 5.0) / minutes
        val penalty = uncorrectedErrors / minutes
        return max(0.0, gross - penalty).roundToInt()
    }

    fun calculateAccuracy(correctChars: Int, totalKeystrokes: Int): Int {
        if (totalKeystrokes <= 0) return 100
        return ((correctChars.toDouble() / totalKeystrokes.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
    }

    fun snapshot(
        correctChars: Int,
        incorrectKeystrokes: Int,
        uncorrectedErrors: Int,
        elapsedMs: Long
    ): TypingStatsSnapshot {
        val totalKeystrokes = correctChars + incorrectKeystrokes
        return TypingStatsSnapshot(
            wpm = calculateWpm(correctChars, elapsedMs),
            netWpm = calculateNetWpm(correctChars, uncorrectedErrors, elapsedMs),
            accuracyPercent = calculateAccuracy(correctChars, totalKeystrokes),
            correctChars = correctChars,
            incorrectChars = incorrectKeystrokes,
            totalKeystrokes = totalKeystrokes,
            elapsedSeconds = (elapsedMs / 1000L).toInt()
        )
    }

    /**
     * Determines whether a chapter meets completion threshold.
     * Introduction chapters always pass on explicit completion.
     */
    fun isChapterPassed(chapterIndex: Int, accuracyPercent: Int, thresholdPercent: Int): Boolean {
        if (chapterIndex == 1) return true
        return accuracyPercent >= thresholdPercent
    }
}
