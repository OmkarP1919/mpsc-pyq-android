package com.mpscpyq.app.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.mpscpyq.app.data.local.TestAttemptEntity
import com.mpscpyq.app.data.model.ScoreEvaluation
import com.mpscpyq.app.domain.ScoringEngine
import com.mpscpyq.app.domain.TimerUtils
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    fun exportScorecard(
        context: Context,
        attempt: TestAttemptEntity,
        evaluation: ScoreEvaluation,
        candidateName: String
    ): android.net.Uri {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 width in points
        val pageHeight = 842 // A4 height in points

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(31, 41, 55)
            textSize = 20f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(47, 82, 200)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            isFakeBoldText = true
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(47, 82, 200)
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 247, 250)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Top accent bar
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 10f, accentPaint)

        var y = 46f
        canvas.drawText("MPSC PYQ — Test Scorecard", 40f, y, titlePaint)
        y += 20f
        canvas.drawText(attempt.title, 40f, y, boldBodyPaint)
        y += 16f
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
            .format(Date(attempt.submittedAtEpochMs ?: System.currentTimeMillis()))
        val candidateLabel = if (candidateName.isNotBlank()) "Candidate: $candidateName  •  " else ""
        canvas.drawText("${candidateLabel}Submitted: $dateStr", 40f, y, subtitlePaint)
        y += 24f

        // Hero score box
        canvas.drawRoundRect(40f, y, pageWidth - 40f, y + 86f, 12f, 12f, cardBgPaint)
        val scoreText = "${ScoringEngine.formatMarks(evaluation.score)} / ${ScoringEngine.formatMarks(evaluation.maxMarks)}"
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(47, 82, 200)
            textSize = 26f
            isFakeBoldText = true
        }
        canvas.drawText("TOTAL SCORE", 60f, y + 26f, subtitlePaint)
        canvas.drawText(scoreText, 60f, y + 58f, scorePaint)

        val rightX = 300f
        canvas.drawText("Accuracy: ${ScoringEngine.formatMarks(evaluation.accuracyPercent)}%", rightX, y + 28f, boldBodyPaint)
        canvas.drawText("Attempt Rate: ${ScoringEngine.formatMarks(evaluation.attemptPercent)}%", rightX, y + 48f, bodyPaint)
        canvas.drawText("Time Taken: ${TimerUtils.formatDurationReadable(attempt.elapsedSeconds)}", rightX, y + 68f, bodyPaint)
        y += 110f

        // Metrics row
        canvas.drawText("Attempt Summary", 40f, y, sectionPaint)
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f

        val rows = listOf(
            "Total Questions" to evaluation.totalQuestions.toString(),
            "Correct Answers" to evaluation.correctCount.toString(),
            "Incorrect Answers" to evaluation.incorrectCount.toString(),
            "Unattempted" to evaluation.unattemptedCount.toString(),
            "Marks per Correct" to "+${ScoringEngine.formatMarks(attempt.positiveMarks)}",
            "Negative Marking" to "-${ScoringEngine.formatMarks(attempt.negativeMarks)}",
            "Negative Deducted" to "-${ScoringEngine.formatMarks(evaluation.negativeDeducted)}",
            "Average Time / Question" to "${ScoringEngine.formatMarks(evaluation.avgTimePerQuestionSec)}s"
        )
        rows.forEachIndexed { idx, (label, value) ->
            val colX = if (idx % 2 == 0) 40f else 310f
            if (idx % 2 == 0 && idx > 0) y += 22f
            canvas.drawText(label, colX, y, subtitlePaint)
            canvas.drawText(value, colX + 160f, y, boldBodyPaint)
        }
        y += 38f

        // Subject-wise breakdown table
        canvas.drawText("Subject-wise Performance", 40f, y, sectionPaint)
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 20f

        canvas.drawText("Subject", 40f, y, boldBodyPaint)
        canvas.drawText("Correct", 270f, y, boldBodyPaint)
        canvas.drawText("Wrong", 340f, y, boldBodyPaint)
        canvas.drawText("Skipped", 405f, y, boldBodyPaint)
        canvas.drawText("Accuracy", 480f, y, boldBodyPaint)
        y += 10f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 18f

        for (subj in evaluation.subjectBreakdown) {
            if (y > pageHeight - 60f) break
            canvas.drawText(subj.subject.take(28), 40f, y, bodyPaint)
            canvas.drawText(subj.correct.toString(), 280f, y, bodyPaint)
            canvas.drawText(subj.incorrect.toString(), 350f, y, bodyPaint)
            canvas.drawText(subj.unattempted.toString(), 418f, y, bodyPaint)
            canvas.drawText("${ScoringEngine.formatMarks(subj.accuracyPercent)}%", 480f, y, boldBodyPaint)
            y += 20f
        }

        if (evaluation.unverifiedCount > 0 && y < pageHeight - 60f) {
            y += 14f
            canvas.drawText(
                "Note: ${evaluation.unverifiedCount} question(s) lacked a verified answer key and were excluded from scoring.",
                40f,
                y,
                subtitlePaint
            )
        }

        // Footer
        canvas.drawLine(40f, pageHeight - 44f, pageWidth - 40f, pageHeight - 44f, linePaint)
        canvas.drawText(
            "Generated offline by MPSC PYQ Android App • Actual exam pattern & marking applied",
            40f,
            pageHeight - 26f,
            subtitlePaint
        )

        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "mpsc_scorecard_${attempt.id}.pdf")
        FileOutputStream(file).use { pdfDocument.writeTo(it) }
        pdfDocument.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
