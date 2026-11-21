package com.example

import com.example.model.AnswerMatcher
import com.example.model.AnswerType
import com.example.model.QuestionBank
import com.example.model.QuestionCategory
import com.example.model.QuestionDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerMatcherTest {

    @Test
    fun shortText_isCaseInsensitiveAndTrimmed() {
        assertTrue(AnswerMatcher.evaluate("  green ", "Green", AnswerType.SHORT_TEXT))
        assertTrue(AnswerMatcher.evaluate("Pizza!", "pizza", AnswerType.SHORT_TEXT))
        assertFalse(AnswerMatcher.evaluate("White", "Green", AnswerType.SHORT_TEXT))
    }

    @Test
    fun number_supportsTolerance() {
        assertTrue(AnswerMatcher.evaluate("2", "2", AnswerType.NUMBER, numericTolerance = 0.0))
        assertFalse(AnswerMatcher.evaluate("3", "2", AnswerType.NUMBER, numericTolerance = 0.0))
        assertTrue(AnswerMatcher.evaluate("3", "2", AnswerType.NUMBER, numericTolerance = 1.0))
        assertFalse(AnswerMatcher.evaluate("5", "2", AnswerType.NUMBER, numericTolerance = 1.0))
    }

    @Test
    fun aliases_matchAcceptableAlternatives() {
        assertTrue(
            AnswerMatcher.evaluate(
                guess = "No team",
                actual = "None",
                answerType = AnswerType.SHORT_TEXT,
                acceptableAliases = listOf("none", "no team", "don't watch")
            )
        )
    }

    @Test
    fun questionSelection_excludesIntimateUnlessBothAgreed() {
        val withoutConsent = QuestionBank.selectQuestions(
            categories = listOf(QuestionCategory.KNOW_ME, QuestionCategory.INTIMATE),
            difficulty = QuestionDifficulty.ALL,
            includeIntimate = false,
            customQuestions = emptyList(),
            count = 15
        )
        assertEquals(15, withoutConsent.size)
        assertTrue(withoutConsent.none { it.category == QuestionCategory.INTIMATE })

        val withConsent = QuestionBank.selectQuestions(
            categories = listOf(QuestionCategory.INTIMATE),
            difficulty = QuestionDifficulty.ALL,
            includeIntimate = true,
            customQuestions = emptyList(),
            count = 5
        )
        assertEquals(5, withConsent.size)
        assertTrue(withConsent.all { it.category == QuestionCategory.INTIMATE })
    }
}
