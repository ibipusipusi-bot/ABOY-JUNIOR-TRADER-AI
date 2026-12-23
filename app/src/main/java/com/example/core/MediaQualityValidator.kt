package com.example.core

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

val REQUIRED_SETUP_TIMEFRAMES: List<String> = listOf("D1", "H4", "H1", "M30", "M15", "M5", "M1")

enum class ScreenshotSlotStatus(val label: String) {
    EMPTY("Missing"),
    VALID("Ready"),
    DUPLICATE("Duplicate"),
    LOW_RESOLUTION("Low Res"),
    BLURRY("Blurry"),
    DARK_OR_WASHED("Poor Exposure"),
    TIMEFRAME_MISMATCH("TF Mismatch"),
    SYMBOL_MISMATCH("Symbol Mismatch")
}

data class SetupSlotValidationInput(
    val timeframe: String,
    val hasImage: Boolean,
    val sha256: String = "",
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val blurVariance: Double = 100.0,
    val meanBrightness: Double = 128.0,
    val detectedTimeframeHint: String? = null,
    val detectedSymbolHint: String? = null,
    val expectedSymbol: String = "",
    val userConfirmedMismatchOverride: Boolean = false
)

data class EvaluatedSlot(
    val timeframe: String,
    val status: ScreenshotSlotStatus,
    val issueMessage: String,
    val isBlocking: Boolean
)

data class SetupValidationReport(
    val allSevenValid: Boolean,
    val validCount: Int,
    val missingTimeframes: List<String>,
    val duplicateTimeframes: List<String>,
    val blockingIssues: List<String>,
    val warnings: List<String>,
    val slotResults: List<EvaluatedSlot>
)

enum class ReviewMode(val label: String, val description: String) {
    ORIGINAL_ONLY(
        "Mode A — Original Setup Only",
        "No new screenshots attached. Evaluates internal logic, assumptions, invalidation, and data limits only — cannot verify live chart conditions."
    ),
    ORIGINAL_WITH_SCREENSHOTS(
        "Mode B — Setup + Chart Screenshots",
        "Compares immutable original thesis against newly attached timeframe screenshot(s) while separating original error from subsequent market change."
    ),
    SCREENSHOTS_ONLY(
        "Mode C — Screenshots Only",
        "No original setup attached. Treated transparently as a new chart review (not a retroactive audit of a prior thesis)."
    ),
    INVALID_EMPTY(
        "Incomplete Input",
        "Provide an original setup record/text and/or at least one chart screenshot to begin a Setup Review."
    )
}

data class SetupReviewValidationResult(
    val mode: ReviewMode,
    val canRunReview: Boolean,
    val limitationsDisclosure: String,
    val missingTimeframes: List<String>
)

object MediaQualityValidator {
    private const val MIN_WIDTH = 420
    private const val MIN_HEIGHT = 260
    private const val MIN_BLUR_VARIANCE = 28.0
    private const val MIN_BRIGHTNESS = 22.0
    private const val MAX_BRIGHTNESS = 248.0

    /**
     * STRICT Setup Generator rule: ALL 7 timeframes (D1, H4, H1, M30, M15, M5, M1)
     * must be present, unique, readable, and non-blocking. No partial mode permitted.
     */
    fun validateSetupGeneratorSlots(slots: List<SetupSlotValidationInput>): SetupValidationReport {
        val byTf = slots.associateBy { it.timeframe.uppercase() }
        val hashCounts = slots
            .filter { it.hasImage && it.sha256.isNotBlank() }
            .groupingBy { it.sha256 }
            .eachCount()

        val evaluated = mutableListOf<EvaluatedSlot>()
        val missing = mutableListOf<String>()
        val duplicates = mutableListOf<String>()
        val blocking = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        for (tf in REQUIRED_SETUP_TIMEFRAMES) {
            val input = byTf[tf]
            if (input == null || !input.hasImage) {
                missing.add(tf)
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.EMPTY, "Required $tf screenshot not attached.", true))
                continue
            }
            if (input.sha256.isNotBlank() && (hashCounts[input.sha256] ?: 0) > 1) {
                duplicates.add(tf)
                blocking.add("$tf matches another slot's exact image hash (duplicate upload).")
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.DUPLICATE, "Duplicate image detected across slots.", true))
                continue
            }
            if (input.widthPx < MIN_WIDTH || input.heightPx < MIN_HEIGHT) {
                blocking.add("$tf image resolution (${input.widthPx}x${input.heightPx}) is below readable minimum (${MIN_WIDTH}x${MIN_HEIGHT}).")
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.LOW_RESOLUTION, "Too small/cropped to read candles & axis.", true))
                continue
            }
            if (input.blurVariance < MIN_BLUR_VARIANCE) {
                warnings.add("$tf looks blurry/soft (edge score ${String.format("%.1f", input.blurVariance)}). Replace if candles or labels are unclear.")
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.BLURRY, "Low sharpness — verify readability.", !input.userConfirmedMismatchOverride))
                if (!input.userConfirmedMismatchOverride) {
                    blocking.add("$tf failed sharpness check. Replace image or confirm readability manually.")
                }
                continue
            }
            if (input.meanBrightness < MIN_BRIGHTNESS || input.meanBrightness > MAX_BRIGHTNESS) {
                warnings.add("$tf exposure may obscure labels (brightness ${String.format("%.0f", input.meanBrightness)}/255).")
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.DARK_OR_WASHED, "Very dark or washed out image.", !input.userConfirmedMismatchOverride))
                if (!input.userConfirmedMismatchOverride) {
                    blocking.add("$tf appears obscured or severely under/overexposed.")
                }
                continue
            }
            if (!input.detectedTimeframeHint.isNullOrBlank() && !input.detectedTimeframeHint.equals(tf, ignoreCase = true)) {
                warnings.add("$tf OCR detected '${input.detectedTimeframeHint}' label — double check you uploaded the right timeframe.")
                evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.TIMEFRAME_MISMATCH, "OCR hint: ${input.detectedTimeframeHint}", false))
                continue
            }
            if (!input.detectedSymbolHint.isNullOrBlank() && input.expectedSymbol.isNotBlank()) {
                val cleanExp = input.expectedSymbol.replace("/", "").uppercase()
                val cleanDet = input.detectedSymbolHint.replace("/", "").uppercase()
                if (cleanDet != cleanExp && !cleanDet.contains(cleanExp) && !cleanExp.contains(cleanDet)) {
                    warnings.add("$tf OCR detected symbol '${input.detectedSymbolHint}' vs selected '${input.expectedSymbol}'.")
                    evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.SYMBOL_MISMATCH, "Detected: ${input.detectedSymbolHint}", false))
                    continue
                }
            }
            evaluated.add(EvaluatedSlot(tf, ScreenshotSlotStatus.VALID, "Validated (${input.widthPx}x${input.heightPx})", false))
        }

        val validCount = evaluated.count { !it.isBlocking && it.status != ScreenshotSlotStatus.EMPTY }
        val allValid = missing.isEmpty() && duplicates.isEmpty() && blocking.isEmpty() && evaluated.size == REQUIRED_SETUP_TIMEFRAMES.size

        return SetupValidationReport(
            allSevenValid = allValid,
            validCount = validCount,
            missingTimeframes = missing,
            duplicateTimeframes = duplicates,
            blockingIssues = blocking,
            warnings = warnings,
            slotResults = evaluated
        )
    }

    /**
     * FLEXIBLE Setup Review rule: screenshots are OPTIONAL.
     * Supports Mode A (no screenshots), Mode B (original + 1..7 screenshots), Mode C (screenshots only).
     */
    fun validateSetupReviewInput(
        hasOriginalSetup: Boolean,
        attachedTimeframes: List<String>
    ): SetupReviewValidationResult {
        val normalized = attachedTimeframes.map { it.uppercase() }.distinct()
        val missing = REQUIRED_SETUP_TIMEFRAMES.filterNot { it in normalized }
        return when {
            hasOriginalSetup && normalized.isEmpty() -> SetupReviewValidationResult(
                mode = ReviewMode.ORIGINAL_ONLY,
                canRunReview = true,
                limitationsDisclosure = "No current chart screenshots attached: cannot verify current price action, live chart structure, or post-setup market movement.",
                missingTimeframes = REQUIRED_SETUP_TIMEFRAMES
            )
            hasOriginalSetup && normalized.isNotEmpty() -> SetupReviewValidationResult(
                mode = ReviewMode.ORIGINAL_WITH_SCREENSHOTS,
                canRunReview = true,
                limitationsDisclosure = if (missing.isEmpty()) {
                    "Full 7-timeframe comparison attached. Original setup remains immutable."
                } else {
                    "Partial screenshot review (${normalized.size}/7). Missing timeframes (${missing.joinToString(", ")}) are noted explicitly."
                },
                missingTimeframes = missing
            )
            !hasOriginalSetup && normalized.isNotEmpty() -> SetupReviewValidationResult(
                mode = ReviewMode.SCREENSHOTS_ONLY,
                canRunReview = true,
                limitationsDisclosure = "No original setup provided: labeled as a New Chart Review rather than a historical thesis audit.",
                missingTimeframes = missing
            )
            else -> SetupReviewValidationResult(
                mode = ReviewMode.INVALID_EMPTY,
                canRunReview = false,
                limitationsDisclosure = "Paste/select an original setup or attach at least one chart screenshot.",
                missingTimeframes = REQUIRED_SETUP_TIMEFRAMES
            )
        }
    }

    fun detectTimeframeHint(ocrText: String): String? {
        if (ocrText.isBlank()) return null
        val patterns = listOf(
            "D1" to Regex("\\b(D1|1D|DAILY)\\b", RegexOption.IGNORE_CASE),
            "H4" to Regex("\\b(H4|4H|240M|4\\s*HOUR)\\b", RegexOption.IGNORE_CASE),
            "H1" to Regex("\\b(H1|1H|60M|1\\s*HOUR)\\b", RegexOption.IGNORE_CASE),
            "M30" to Regex("\\b(M30|30M|30\\s*MIN)\\b", RegexOption.IGNORE_CASE),
            "M15" to Regex("\\b(M15|15M|15\\s*MIN)\\b", RegexOption.IGNORE_CASE),
            "M5" to Regex("\\b(M5|5M|5\\s*MIN)\\b", RegexOption.IGNORE_CASE),
            "M1" to Regex("\\b(M1|1M|1\\s*MIN)\\b", RegexOption.IGNORE_CASE)
        )
        for ((tf, rx) in patterns) {
            if (rx.containsMatchIn(ocrText)) return tf
        }
        return null
    }

    fun detectSymbolHint(ocrText: String, knownSymbols: List<String>): String? {
        if (ocrText.isBlank()) return null
        val upper = ocrText.uppercase().replace(" ", "")
        for (sym in knownSymbols) {
            val clean = sym.replace("/", "").uppercase()
            if (clean.length >= 3 && (upper.contains(sym.uppercase()) || upper.contains(clean))) {
                return sym
            }
        }
        return null
    }

    fun computeLaplacianVariance(gray: IntArray, width: Int, height: Int): Double {
        if (width < 3 || height < 3) return 0.0
        var sum = 0.0
        var sumSq = 0.0
        var count = 0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val c = gray[row + x]
                val lap = 4 * c - gray[row + x - 1] - gray[row + x + 1] - gray[row - width + x] - gray[row + width + x]
                sum += lap
                sumSq += lap * lap.toDouble()
                count++
            }
        }
        if (count == 0) return 0.0
        val mean = sum / count
        return (sumSq / count) - (mean * mean)
    }

    fun computeMeanBrightness(gray: IntArray): Double {
        if (gray.isEmpty()) return 0.0
        var sum = 0L
        for (v in gray) sum += v
        return sum.toDouble() / gray.size
    }

    /**
     * Strips EXIF metadata by re-encoding bitmap pixels cleanly to JPEG bytes.
     */
    fun stripExifAndCompressJpeg(bitmap: Bitmap, maxDim: Int = 1280, quality: Int = 82): Pair<Bitmap, ByteArray> {
        val largest = max(bitmap.width, bitmap.height)
        val scaled = if (largest > maxDim) {
            val ratio = maxDim.toFloat() / largest
            Bitmap.createScaledBitmap(
                bitmap,
                max(1, (bitmap.width * ratio).toInt()),
                max(1, (bitmap.height * ratio).toInt()),
                true
            )
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 95), out)
        return scaled to out.toByteArray()
    }

    fun inspectBitmap(
        bitmap: Bitmap,
        timeframe: String,
        ocrText: String,
        expectedSymbol: String,
        knownSymbols: List<String>
    ): Pair<SetupSlotValidationInput, String> {
        val (_, cleanBytes) = stripExifAndCompressJpeg(bitmap, maxDim = 960, quality = 80)
        val sha = Sha256Util.hex(cleanBytes)

        val thumbW = min(128, max(16, bitmap.width))
        val thumbH = min(128, max(16, bitmap.height))
        val thumb = Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
        val pixels = IntArray(thumbW * thumbH)
        thumb.getPixels(pixels, 0, thumbW, 0, 0, thumbW, thumbH)
        val gray = IntArray(pixels.size) { idx ->
            val p = pixels[idx]
            (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)).toInt()
        }
        val blur = computeLaplacianVariance(gray, thumbW, thumbH)
        val brightness = computeMeanBrightness(gray)

        val input = SetupSlotValidationInput(
            timeframe = timeframe,
            hasImage = true,
            sha256 = sha,
            widthPx = bitmap.width,
            heightPx = bitmap.height,
            blurVariance = blur,
            meanBrightness = brightness,
            detectedTimeframeHint = detectTimeframeHint(ocrText),
            detectedSymbolHint = detectSymbolHint(ocrText, knownSymbols),
            expectedSymbol = expectedSymbol
        )
        return input to sha
    }

    fun hammingDistance(a: String, b: String): Int {
        val n = min(a.length, b.length)
        var d = abs(a.length - b.length)
        for (i in 0 until n) if (a[i] != b[i]) d++
        return d
    }
}
