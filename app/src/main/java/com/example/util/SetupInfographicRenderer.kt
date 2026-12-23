package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.core.PiiRedactor
import com.example.core.RUBRIC_VERSION
import com.example.core.SCHEMA_VERSION
import com.example.core.Sha256Util
import com.example.data.model.FourRoleAnalysisResult
import com.example.data.model.ResearchReport
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object SetupInfographicRenderer {
    /**
     * Generates a phone-readable dark-emerald setup infographic PNG (1080x1920)
     * with clear separation of evidence, thesis, verification gate, and limitations.
     * Never fabricates entry/SL/TP prices or guaranteed profit claims.
     */
    fun renderAndSave(
        context: Context,
        result: FourRoleAnalysisResult,
        workflowLabel: String,
        attachedTimeframes: List<String>,
        missingTimeframes: List<String>
    ): File {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background gradient (Obsidian Emerald)
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#07110E"), Color.parseColor("#0B1A14"), Color.parseColor("#07110E")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Accent top border
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#10B981") }
        canvas.drawRect(0f, 0f, width.toFloat(), 12f, emeraldPaint)

        val pad = 54f
        var y = 64f

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("ABOY JUNIOR TRADER AI  •  $workflowLabel", pad, y + 24f, brandPaint)
        y += 58f

        val symbolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F7F9FC")
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(result.symbol.ifBlank { "MARKET" }, pad, y + 60f, symbolPaint)
        y += 86f

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7B5AE")
            textSize = 25f
        }
        canvas.drawText("${result.dataTimestamp}  •  Model: ${result.modelUsed}", pad, y + 20f, metaPaint)
        y += 46f

        // Verdict + Gate Pills
        val pillColor = when (result.conclusion) {
            "BULLISH SCENARIO" -> Color.parseColor("#10B981")
            "BEARISH SCENARIO" -> Color.parseColor("#EF4444")
            else -> Color.parseColor("#F59E0B")
        }
        y = drawPillRow(
            canvas, pad, y,
            listOf(
                result.conclusion to pillColor,
                "GATE: ${result.gateVerdict.label}" to Color.parseColor("#0D9488"),
                result.verificationState.label.uppercase() to Color.parseColor("#38BDF8")
            )
        )
        y += 28f

        // Timeframes strip
        val tfStatus = if (missingTimeframes.isEmpty()) {
            "Timeframes: ${attachedTimeframes.joinToString(" • ")} (7/7 Complete)"
        } else {
            val att = if (attachedTimeframes.isEmpty()) "None" else attachedTimeframes.joinToString(" ")
            "Attached: $att  |  Missing: ${missingTimeframes.joinToString(" ")}"
        }
        y = drawCard(canvas, pad, y, width - pad * 2, "TIMEFRAME COVERAGE", tfStatus, Color.parseColor("#0D1914"), Color.parseColor("#10B981"))
        y += 20f

        // Executive Summary
        y = drawCard(canvas, pad, y, width - pad * 2, "EXECUTIVE SUMMARY", result.executiveSummary.take(420), Color.parseColor("#0D1914"), Color.parseColor("#10B981"))
        y += 20f

        // Bullish & Bearish Thesis Cards side-by-side
        val halfW = (width - pad * 2 - 20f) / 2f
        val bullBottom = drawCard(
            canvas, pad, y, halfW, "BULLISH THESIS",
            result.bullishStage.content.take(360),
            Color.parseColor("#0B2018"), Color.parseColor("#10B981")
        )
        val bearBottom = drawCard(
            canvas, pad + halfW + 20f, y, halfW, "BEARISH THESIS",
            result.bearishStage.content.take(360),
            Color.parseColor("#211214"), Color.parseColor("#EF4444")
        )
        y = maxOf(bullBottom, bearBottom) + 20f

        // Confirmation / Invalidation
        val confBottom = drawCard(
            canvas, pad, y, halfW, "CONFIRMATION CONDITIONS",
            result.confirmationConditions.take(280),
            Color.parseColor("#0D1914"), Color.parseColor("#38BDF8")
        )
        val invBottom = drawCard(
            canvas, pad + halfW + 20f, y, halfW, "INVALIDATION CONDITIONS",
            result.invalidationConditions.take(280),
            Color.parseColor("#0D1914"), Color.parseColor("#F59E0B")
        )
        y = maxOf(confBottom, invBottom) + 20f

        // Supervisor Audit & Missing Info
        if (y < height - 290f) {
            y = drawCard(
                canvas, pad, y, width - pad * 2, "VERIFICATION SUPERVISOR & LIMITATIONS",
                "${result.gateSummary}\n${result.missingInformation}".take(420),
                Color.parseColor("#111D18"), Color.parseColor("#F59E0B")
            )
            y += 18f
        }

        // Footer hash & educational disclaimer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7D8F87")
            textSize = 21f
        }
        val footerText = "Rubric: $RUBRIC_VERSION  •  Hash: ${result.contentHash}\n" +
            "Educational & analytical research only. Not financial advice or an executable trade order.\n" +
            "All derived levels & chart interpretations require independent verification."
        val layout = StaticLayout.Builder.obtain(footerText, 0, footerText.length, footerPaint, (width - pad * 2).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(pad, (height - 135f).coerceAtLeast(y))
        layout.draw(canvas)
        canvas.restore()

        val dir = File(context.cacheDir, "infographics").apply { mkdirs() }
        val safeSym = result.symbol.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "setup" }
        val file = File(dir, "aboy_${safeSym}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file
    }

    private fun drawPillRow(canvas: Canvas, startX: Float, startY: Float, pills: List<Pair<String, Int>>): Float {
        var x = startX
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#F7F9FC")
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for ((label, color) in pills) {
            val w = textPaint.measureText(label) + 42f
            val rect = RectF(x, startY, x + w, startY + 48f)
            bgPaint.color = Color.argb(48, Color.red(color), Color.green(color), Color.blue(color))
            canvas.drawRoundRect(rect, 24f, 24f, bgPaint)
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                this.color = color
            }
            canvas.drawRoundRect(rect, 24f, 24f, stroke)
            textPaint.color = color
            canvas.drawText(label, x + 21f, startY + 32f, textPaint)
            x += w + 14f
        }
        return startY + 54f
    }

    private fun drawCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        title: String,
        body: String,
        bgColor: Int,
        accentColor: Int
    ): Float {
        val innerPad = 24f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8F0EC")
            textSize = 24f
        }
        val cleanBody = body.ifBlank { "No additional details recorded." }
        val bodyLayout = StaticLayout.Builder.obtain(cleanBody, 0, cleanBody.length, bodyPaint, (width - innerPad * 2).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.15f)
            .setMaxLines(9)
            .build()

        val cardH = innerPad + 30f + 12f + bodyLayout.height + innerPad
        val rect = RectF(x, y, x + width, y + cardH)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(rect, 20f, 20f, cardPaint)
        canvas.drawRoundRect(rect, 20f, 20f, borderPaint)
        canvas.drawText(title, x + innerPad, y + innerPad + 20f, titlePaint)
        canvas.save()
        canvas.translate(x + innerPad, y + innerPad + 42f)
        bodyLayout.draw(canvas)
        canvas.restore()
        return y + cardH
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    /**
     * Generates a reproducible JSON export manifest (with PII redaction and SHA-256 hash).
     */
    fun exportReportBundleManifest(context: Context, report: ResearchReport): File {
        val redactedContent = PiiRedactor.redact(report.content)
        val redactedSummary = PiiRedactor.redact(report.executiveSummary)
        val manifest = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("rubricVersion", RUBRIC_VERSION)
            put("reportId", report.id)
            put("title", PiiRedactor.redact(report.title))
            put("symbol", report.symbol)
            put("reportType", report.reportType)
            put("conclusion", report.conclusion)
            put("dataTimestampUtc", report.dataTimestamp)
            put("sources", PiiRedactor.redact(report.sources))
            put("piiRedacted", true)
            put("disclaimer", "Educational & analytical research only. Not financial advice.")
            put("contentSha256", Sha256Util.hex(redactedContent))
            put("executiveSummary", redactedSummary)
            put("content", redactedContent)
        }
        val dir = File(context.cacheDir, "bundles").apply { mkdirs() }
        val safeSym = report.symbol.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "report" }
        val file = File(dir, "aboy_manifest_${safeSym}_${System.currentTimeMillis()}.json")
        file.writeText(manifest.toString(2), Charsets.UTF_8)
        return file
    }
}
