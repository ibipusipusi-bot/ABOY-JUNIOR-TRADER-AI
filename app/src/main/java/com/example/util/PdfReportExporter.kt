package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.ResearchReport
import java.io.File
import java.io.FileOutputStream

object PdfReportExporter {

    fun exportAndShare(context: Context, report: ResearchReport): Result<File> {
        return try {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeName = report.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
            val file = File(dir, "aboy_${safeName}.pdf")

            val pdf = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f
            val contentWidth = pageWidth - (margin * 2)

            val titlePaint = Paint().apply {
                color = Color.parseColor("#047857")
                textSize = 18f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val metaPaint = Paint().apply {
                color = Color.parseColor("#3C5349")
                textSize = 10f
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                color = Color.parseColor("#07110E")
                textSize = 12f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1F2937")
                textSize = 10f
                isAntiAlias = true
            }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#10B981")
                strokeWidth = 1.5f
            }

            fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
                val out = mutableListOf<String>()
                for (paragraph in text.split("\n")) {
                    if (paragraph.isBlank()) {
                        out.add("")
                        continue
                    }
                    val words = paragraph.split(" ")
                    var current = StringBuilder()
                    for (word in words) {
                        val candidate = if (current.isEmpty()) word else "$current $word"
                        if (paint.measureText(candidate) <= maxWidth) {
                            current = StringBuilder(candidate)
                        } else {
                            if (current.isNotEmpty()) out.add(current.toString())
                            current = StringBuilder(word)
                        }
                    }
                    if (current.isNotEmpty()) out.add(current.toString())
                }
                return out
            }

            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 48f

            canvas.drawText("ABOY JUNIOR TRADER AI — RESEARCH REPORT", margin, y, metaPaint)
            y += 22f
            canvas.drawText(report.title.take(64), margin, y, titlePaint)
            y += 16f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 18f
            canvas.drawText("Instrument: ${report.symbol}   |   Type: ${report.reportType}   |   Classification: ${report.conclusion}", margin, y, metaPaint)
            y += 14f
            canvas.drawText("Data Timestamp: ${report.dataTimestamp}", margin, y, metaPaint)
            y += 14f
            canvas.drawText("Sources: ${report.sources.take(90)}", margin, y, metaPaint)
            y += 22f

            canvas.drawText("Executive Summary", margin, y, headingPaint)
            y += 14f
            val fullLines = wrapText(report.executiveSummary, bodyPaint, contentWidth) +
                listOf("", "=== FULL ANALYSIS ===") +
                wrapText(report.content, bodyPaint, contentWidth) +
                listOf(
                    "",
                    "Disclaimer: Educational research only. Not personalized investment advice or executable trade instructions."
                )

            for (line in fullLines) {
                if (y > pageHeight - 48f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
                val isHeading = line.startsWith("===") || line.endsWith(":") && line.length < 48
                canvas.drawText(line, margin, y, if (isHeading) headingPaint else bodyPaint)
                y += if (line.isEmpty()) 8f else 14f
            }
            pdf.finishPage(page)

            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, report.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Research Report PDF"))
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
