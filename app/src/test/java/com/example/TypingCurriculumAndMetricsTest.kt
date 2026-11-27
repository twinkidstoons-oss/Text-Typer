package com.example

import com.example.data.repository.ProgressionRules
import com.example.domain.curriculum.ChapterExerciseGenerator
import com.example.domain.curriculum.CurriculumValidator
import com.example.domain.curriculum.TypingCurriculum
import com.example.domain.engine.TypingMetricsCalculator
import com.example.domain.model.ChapterType
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingCurriculumAndMetricsTest {

    @Test
    fun `every lesson has exactly 5 chapters in canonical order`() {
        val expectedTypes = listOf(
            ChapterType.INTRODUCTION,
            ChapterType.BASIC_LETTERS,
            ChapterType.MORE_LETTERS,
            ChapterType.WORDS,
            ChapterType.SENTENCES
        )

        assertTrue(TypingCurriculum.lessons.isNotEmpty())
        for (lesson in TypingCurriculum.lessons) {
            assertEquals("Lesson ${lesson.id} must have 5 chapters", 5, lesson.chapters.size)
            assertEquals(expectedTypes, lesson.chapters.map { it.type })
            assertEquals(listOf(1, 2, 3, 4, 5), lesson.chapters.map { it.chapterIndex })
        }
    }

    @Test
    fun `every exercise strictly obeys its lesson character whitelist`() {
        for (lesson in TypingCurriculum.lessons) {
            for (chapter in lesson.chapters) {
                for (exercise in chapter.exercises) {
                    val disallowed = CurriculumValidator.findDisallowedChars(exercise, lesson.allowedChars)
                    assertTrue(
                        "Lesson ${lesson.id} (${lesson.title}) Chapter ${chapter.chapterIndex} has unlearned chars $disallowed in '$exercise'",
                        disallowed.isEmpty()
                    )
                    assertTrue(CurriculumValidator.isExerciseValid(exercise, lesson.allowedChars))
                }
            }
        }
    }

    @Test
    fun `chapter generator enforces 5-minute duration and strictly obeys whitelist across all 40 chapters`() {
        assertEquals(300, ChapterExerciseGenerator.CHAPTER_DURATION_SECONDS)

        for (lesson in TypingCurriculum.lessons) {
            for (chapter in lesson.chapters) {
                val batch = ChapterExerciseGenerator.generateRandomBatch(
                    chapter = chapter,
                    allowedChars = lesson.allowedChars,
                    minLength = 220,
                    random = Random(lesson.id * 100 + chapter.chapterIndex)
                )
                assertTrue(
                    "Generated batch for Lesson ${lesson.id} Ch ${chapter.chapterIndex} should be >= 220 chars",
                    batch.length >= 220
                )
                val disallowed = CurriculumValidator.findDisallowedChars(batch, lesson.allowedChars)
                assertTrue(
                    "Generated batch for Lesson ${lesson.id} Ch ${chapter.chapterIndex} has disallowed chars $disallowed",
                    disallowed.isEmpty()
                )
            }
        }

        // Verify different random seeds vary order for multi-token chapters
        val l1c2 = TypingCurriculum.getChapter(1, 2)!!
        val l1Allowed = TypingCurriculum.getLesson(1)!!.allowedChars
        val batchA = ChapterExerciseGenerator.generateRandomBatch(l1c2, l1Allowed, minLength = 220, random = Random(1))
        val batchB = ChapterExerciseGenerator.generateRandomBatch(l1c2, l1Allowed, minLength = 220, random = Random(99))
        assertNotEquals(batchA, batchB)
    }

    @Test
    fun `progressive chapter and lesson unlocking works as designed`() {
        val empty = emptySet<Pair<Int, Int>>()
        assertTrue(ProgressionRules.isChapterUnlocked(1, 1, empty))
        assertFalse(ProgressionRules.isChapterUnlocked(1, 2, empty))
        assertFalse(ProgressionRules.isChapterUnlocked(2, 1, empty))

        val ch1Done = setOf(1 to 1)
        assertTrue(ProgressionRules.isChapterUnlocked(1, 1, ch1Done)) // replayable
        assertTrue(ProgressionRules.isChapterUnlocked(1, 2, ch1Done))
        assertFalse(ProgressionRules.isChapterUnlocked(1, 3, ch1Done))

        val lesson1Done = setOf(1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5)
        assertTrue(ProgressionRules.isLessonUnlocked(2, lesson1Done))
        assertTrue(ProgressionRules.isChapterUnlocked(2, 1, lesson1Done))
        assertFalse(ProgressionRules.isChapterUnlocked(2, 2, lesson1Done))
    }

    @Test
    fun `wpm and accuracy calculations are accurate`() {
        // 100 correct chars = 20 standard words in 60s = 20 WPM
        assertEquals(20, TypingMetricsCalculator.calculateWpm(100, 60_000L))
        assertEquals(90, TypingMetricsCalculator.calculateAccuracy(90, 100))
        assertTrue(TypingMetricsCalculator.isChapterPassed(2, 85, 85))
        assertFalse(TypingMetricsCalculator.isChapterPassed(2, 84, 85))
        assertTrue(TypingMetricsCalculator.isChapterPassed(1, 0, 85))
    }
}
