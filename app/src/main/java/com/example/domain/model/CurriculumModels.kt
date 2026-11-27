package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FingerLeftIndex
import com.example.ui.theme.FingerLeftMiddle
import com.example.ui.theme.FingerLeftPinky
import com.example.ui.theme.FingerLeftRing
import com.example.ui.theme.FingerRightIndex
import com.example.ui.theme.FingerRightMiddle
import com.example.ui.theme.FingerRightPinky
import com.example.ui.theme.FingerRightRing
import com.example.ui.theme.FingerThumb

enum class FingerZone(
    val displayName: String,
    val shortName: String,
    val color: Color,
    val homeKey: String
) {
    LEFT_PINKY("Left Pinky", "L-Pinky", FingerLeftPinky, "A"),
    LEFT_RING("Left Ring", "L-Ring", FingerLeftRing, "S"),
    LEFT_MIDDLE("Left Middle", "L-Mid", FingerLeftMiddle, "D"),
    LEFT_INDEX("Left Index", "L-Idx", FingerLeftIndex, "F"),
    THUMB("Thumbs", "Thumb", FingerThumb, "Space"),
    RIGHT_INDEX("Right Index", "R-Idx", FingerRightIndex, "J"),
    RIGHT_MIDDLE("Right Middle", "R-Mid", FingerRightMiddle, "K"),
    RIGHT_RING("Right Ring", "R-Ring", FingerRightRing, "L"),
    RIGHT_PINKY("Right Pinky", "R-Pinky", FingerRightPinky, ";")
}

enum class ChapterType(
    val chapterIndex: Int,
    val label: String,
    val description: String
) {
    INTRODUCTION(1, "Introduction", "Finger placement, hand posture & key map"),
    BASIC_LETTERS(2, "Basic Letters", "Simple sequences with newly learned keys"),
    MORE_LETTERS(3, "More Letters", "Challenging combinations & finger alternation"),
    WORDS(4, "Words", "Real words built strictly from learned keys"),
    SENTENCES(5, "Sentences", "Complete sentences using learned letters & punctuation")
}

data class Chapter(
    val lessonId: Int,
    val chapterIndex: Int,
    val type: ChapterType,
    val title: String,
    val subtitle: String,
    val targetWpm: Int,
    val introTips: List<String> = emptyList(),
    val fingerGuideKeys: List<Char> = emptyList(),
    val exercises: List<String>
) {
    val primaryExercise: String
        get() = exercises.joinToString(" ")
}

data class Lesson(
    val id: Int,
    val order: Int,
    val title: String,
    val subtitle: String,
    val badge: String,
    val newlyIntroducedChars: Set<Char>,
    val allowedChars: Set<Char>,
    val chapters: List<Chapter>
) {
    init {
        require(chapters.size == 5) { "Every lesson must contain exactly 5 chapters, found ${chapters.size} in $title" }
    }
}
