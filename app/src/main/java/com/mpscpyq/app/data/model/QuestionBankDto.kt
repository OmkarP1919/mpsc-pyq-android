package com.mpscpyq.app.data.model

import kotlinx.serialization.Serializable

/**
 * Versioned JSON interchange schema for importing/exporting real MPSC PYQ question banks.
 * Both the PDF extraction pipeline and the in-app JSON importer/exporter use this exact schema.
 */
@Serializable
data class QuestionBankDto(
    val schemaVersion: Int = 1,
    val bankVersion: Int = 1,
    val sourceName: String = "",
    val generatedAt: String = "",
    val papers: List<ExamPaperDto> = emptyList(),
    val questions: List<QuestionDto> = emptyList()
)

@Serializable
data class ExamPaperDto(
    val id: String,
    val groupType: String, // "GROUP_B" or "GROUP_C"
    val year: Int,
    val paperCode: String = "",
    val titleEn: String,
    val titleMr: String = "",
    val examDate: String = "",
    val totalQuestions: Int,
    val maxMarks: Double,
    val positiveMarks: Double = 1.0,
    val negativeMarks: Double = 0.25,
    val durationMinutes: Int = 60,
    val language: String = "bilingual",
    val sourcePdfName: String = "",
    val isPublished: Boolean = true,
    val description: String = ""
)

@Serializable
data class QuestionDto(
    val id: String,
    val paperId: String,
    val questionNumber: Int,
    val groupType: String, // "GROUP_B" or "GROUP_C"
    val year: Int,
    val paperName: String,
    val subject: String,
    val topic: String = "",
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOption: String? = null, // "A", "B", "C", "D" or null if missing in PDF
    val explanation: String = "",
    val sourcePdfPage: Int? = null,
    val language: String = "mr",
    val verificationStatus: String = "NEEDS_VERIFICATION",
    val difficulty: String? = null,
    val isPublished: Boolean = true
)
