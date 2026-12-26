package com.mpscpyq.app

import com.mpscpyq.app.data.model.QuestionBankDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BundledBankTest {

    @Test
    fun bundledQuestionBankDeserializesCleanlyWithExactSchema() {
        val assetFile = File("src/main/assets/question_bank.json")
        assertTrue("Bundled question_bank.json must exist", assetFile.exists())

        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val dto = json.decodeFromString<QuestionBankDto>(assetFile.readText(Charsets.UTF_8))

        assertEquals(14, dto.papers.size)
        assertTrue("Expected >1300 real questions, got ${dto.questions.size}", dto.questions.size > 1300)

        val paperIds = dto.papers.map { it.id }.toSet()
        for (p in dto.papers) {
            assertTrue(p.groupType in setOf("GROUP_B", "GROUP_C", "BOTH"))
            assertTrue(p.durationMinutes > 0)
            assertTrue(p.maxMarks > 0.0)
            assertTrue(p.negativeMarks >= 0.0)
        }
        for (q in dto.questions) {
            assertTrue("Orphan question ${q.id}", q.paperId in paperIds)
            assertTrue("Bad key on ${q.id}: ${q.correctOption}", q.correctOption == null || q.correctOption in setOf("A", "B", "C", "D"))
            assertTrue("Empty stem on ${q.id}", q.questionText.isNotBlank())
            assertTrue("Missing source page on ${q.id}", (q.sourcePdfPage ?: 0) > 0)
        }
    }
}
