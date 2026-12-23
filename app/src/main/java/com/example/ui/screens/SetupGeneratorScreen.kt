package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.EvaluatedSlot
import com.example.core.GateVerdict
import com.example.core.MediaQualityValidator
import com.example.core.REQUIRED_SETUP_TIMEFRAMES
import com.example.core.ScreenshotSlotStatus
import com.example.core.SetupSlotValidationInput
import com.example.data.content.GlobalMarketsCatalog
import com.example.data.model.FourRoleAnalysisResult
import com.example.data.model.UiState
import com.example.data.remote.OcrService
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.ScenarioConclusionBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.AmberWarning
import com.example.util.SetupInfographicRenderer
import kotlinx.coroutines.launch
import java.io.File

data class SetupSlotState(
    val timeframe: String,
    val bitmap: Bitmap? = null,
    val ocrText: String = "",
    val validation: SetupSlotValidationInput = SetupSlotValidationInput(timeframe = timeframe, hasImage = false),
    val sha256: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupGeneratorScreen(
    analysisState: UiState<FourRoleAnalysisResult>,
    onGenerateSetup: (
        symbol: String,
        imagesByTf: List<Pair<String, Bitmap>>,
        hashes: List<String>,
        userNote: String
    ) -> Unit,
    onSaveSetup: (result: FourRoleAnalysisResult, hashes: List<String>, infographicPath: String) -> Unit,
    onClearResult: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrService = remember(context) { OcrService(context) }
    val knownSymbols = remember { GlobalMarketsCatalog.allInstruments.map { it.symbol } }

    var symbol by remember { mutableStateOf("EUR/USD") }
    var userNote by remember { mutableStateOf("") }
    var activeTargetTf by remember { mutableStateOf<String?>(null) }
    var inspectingTf by remember { mutableStateOf<String?>(null) }
    var infographicFile by remember { mutableStateOf<File?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val slots = remember {
        mutableStateMapOf<String, SetupSlotState>().apply {
            REQUIRED_SETUP_TIMEFRAMES.forEach { tf -> put(tf, SetupSlotState(timeframe = tf)) }
        }
    }

    val validationReport = remember(slots.values.toList(), symbol) {
        MediaQualityValidator.validateSetupGeneratorSlots(
            REQUIRED_SETUP_TIMEFRAMES.map { tf ->
                slots[tf]?.validation?.copy(expectedSymbol = symbol)
                    ?: SetupSlotValidationInput(tf, hasImage = false, expectedSymbol = symbol)
            }
        )
    }

    fun processBitmapForSlot(tf: String, bmp: Bitmap) {
        scope.launch {
            inspectingTf = tf
            localError = null
            try {
                val ocr = try { ocrService.recognizeBitmap(bmp) } catch (_: Exception) { "" }
                val (cleanBmp, _) = MediaQualityValidator.stripExifAndCompressJpeg(bmp)
                val (valInput, sha) = MediaQualityValidator.inspectBitmap(
                    bitmap = cleanBmp,
                    timeframe = tf,
                    ocrText = ocr,
                    expectedSymbol = symbol,
                    knownSymbols = knownSymbols
                )
                slots[tf] = SetupSlotState(
                    timeframe = tf,
                    bitmap = cleanBmp,
                    ocrText = ocr,
                    validation = valInput,
                    sha256 = sha
                )
            } catch (e: Exception) {
                localError = "Failed to inspect $tf image: ${e.localizedMessage}"
            } finally {
                inspectingTf = null
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val tf = activeTargetTf ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val bmp = ocrService.decodeScaledBitmap(uri, maxDimension = 1280)
                if (bmp != null) processBitmapForSlot(tf, bmp)
                else localError = "Could not decode image for $tf."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        val tf = activeTargetTf ?: return@rememberLauncherForActivityResult
        if (bmp != null) processBitmapForSlot(tf, bmp)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else localError = "Camera permission is required to capture chart photos directly."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Setup Generator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Strict 7-Timeframe Requirement (No Partial Mode)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_gen_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Readiness Header
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Mandatory 7/7 Readiness", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusBadge(
                                label = "${validationReport.validCount} / 7 READY",
                                color = if (validationReport.allSevenValid) BullishGreen else AmberWarning,
                                icon = if (validationReport.allSevenValid) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber
                            )
                        }
                        LinearProgressIndicator(
                            progress = { validationReport.validCount / 7f },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                            color = if (validationReport.allSevenValid) BullishGreen else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                        if (validationReport.missingTimeframes.isNotEmpty()) {
                            Text(
                                "Missing required slots: ${validationReport.missingTimeframes.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberWarning
                            )
                        }
                        validationReport.blockingIssues.forEach { msg ->
                            Text("• $msg", style = MaterialTheme.typography.labelSmall, color = BearishRed)
                        }
                        validationReport.warnings.forEach { msg ->
                            Text("• $msg", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                        localError?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = BearishRed)
                        }
                    }
                }
            }

            // Instrument & context
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = { symbol = it.uppercase().take(24) },
                            label = { Text("Instrument Symbol (e.g., EUR/USD, XAU/USD, BTC/USD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_gen_symbol")
                        )
                        OutlinedTextField(
                            value = userNote,
                            onValueChange = { userNote = it.take(800) },
                            label = { Text("Optional research focus or hypothesis note") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("setup_gen_note")
                        )
                    }
                }
            }

            // 7 Independent Timeframe Slots
            items(REQUIRED_SETUP_TIMEFRAMES, key = { it }) { tf ->
                val state = slots[tf] ?: SetupSlotState(tf)
                val evaluated = validationReport.slotResults.firstOrNull { it.timeframe == tf }
                TimeframeSlotCard(
                    slotState = state,
                    evaluated = evaluated,
                    isInspecting = inspectingTf == tf,
                    onPickGallery = {
                        activeTargetTf = tf
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onCaptureCamera = {
                        activeTargetTf = tf
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) cameraLauncher.launch(null)
                        else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onRemove = {
                        slots[tf] = SetupSlotState(tf)
                        onClearResult()
                    },
                    onConfirmReadability = {
                        slots[tf] = state.copy(validation = state.validation.copy(userConfirmedMismatchOverride = true))
                    }
                )
            }

            // Generate Button — STRICTLY DISABLED until all 7 valid!
            item {
                val isLoading = analysisState is UiState.Loading
                Button(
                    onClick = {
                        infographicFile = null
                        val imgs = REQUIRED_SETUP_TIMEFRAMES.mapNotNull { tf ->
                            slots[tf]?.bitmap?.let { tf to it }
                        }
                        val hashes = REQUIRED_SETUP_TIMEFRAMES.mapNotNull { tf ->
                            slots[tf]?.sha256?.takeIf { it.isNotBlank() }?.let { "$tf:${it.take(12)}" }
                        }
                        onGenerateSetup(symbol.ifBlank { "UNKNOWN" }, imgs, hashes, userNote)
                    },
                    enabled = validationReport.allSevenValid && !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("setup_gen_submit")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Running 4-Role Pipeline...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (validationReport.allSevenValid) "Generate 7-Timeframe Setup & Infographic"
                            else "Attach All 7 Valid Screenshots (${validationReport.validCount}/7)"
                        )
                    }
                }
            }

            // Result Output
            when (analysisState) {
                is UiState.Error -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = BearishRed)
                            Text(analysisState.message, style = MaterialTheme.typography.bodySmall, color = BearishRed)
                        }
                    }
                }
                is UiState.Success -> item {
                    val res = analysisState.data
                    val hashes = REQUIRED_SETUP_TIMEFRAMES.mapNotNull { tf ->
                        slots[tf]?.sha256?.takeIf { it.isNotBlank() }?.let { "$tf:${it.take(12)}" }
                    }
                    FourRoleResultSection(
                        result = res,
                        workflowLabel = "SETUP GENERATOR (7/7)",
                        attachedTimeframes = REQUIRED_SETUP_TIMEFRAMES,
                        missingTimeframes = emptyList(),
                        infographicFile = infographicFile,
                        onBuildInfographic = {
                            val file = SetupInfographicRenderer.renderAndSave(
                                context = context,
                                result = res,
                                workflowLabel = "SETUP GENERATOR • 7/7",
                                attachedTimeframes = REQUIRED_SETUP_TIMEFRAMES,
                                missingTimeframes = emptyList()
                            )
                            infographicFile = file
                        },
                        onShareInfographic = { file ->
                            SetupInfographicRenderer.shareFile(context, file, "image/png", "Share Setup Infographic")
                        },
                        onSaveRecord = {
                            val path = infographicFile?.absolutePath.orEmpty()
                            onSaveSetup(res, hashes, path)
                        }
                    )
                }
                else -> {}
            }

            item { DisclaimerBanner() }
        }
    }
}

@Composable
fun TimeframeSlotCard(
    slotState: SetupSlotState,
    evaluated: EvaluatedSlot?,
    isInspecting: Boolean,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRemove: () -> Unit,
    onConfirmReadability: () -> Unit
) {
    val status = evaluated?.status ?: ScreenshotSlotStatus.EMPTY
    val badgeColor = when (status) {
        ScreenshotSlotStatus.VALID -> BullishGreen
        ScreenshotSlotStatus.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        ScreenshotSlotStatus.TIMEFRAME_MISMATCH, ScreenshotSlotStatus.SYMBOL_MISMATCH -> AmberWarning
        else -> BearishRed
    }

    GlassCard(modifier = Modifier.fillMaxWidth().testTag("slot_${slotState.timeframe}")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (status == ScreenshotSlotStatus.VALID) Icons.Rounded.CheckCircle else Icons.Rounded.Image,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("${slotState.timeframe} Chart", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                StatusBadge(label = status.label.uppercase(), color = badgeColor)
            }

            if (isInspecting) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Checking hash, sharpness, exposure & OCR...", style = MaterialTheme.typography.labelSmall)
                }
            } else if (slotState.bitmap != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = slotState.bitmap.asImageBitmap(),
                        contentDescription = "${slotState.timeframe} chart preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 110.dp, height = 72.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${slotState.bitmap.width}×${slotState.bitmap.height}px • EXIF stripped",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "SHA-256: ${slotState.sha256.take(14)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = InfoTeal
                        )
                        evaluated?.let {
                            Text(it.issueMessage, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                        }
                    }
                }
                if (status == ScreenshotSlotStatus.BLURRY || status == ScreenshotSlotStatus.DARK_OR_WASHED) {
                    TextButton(onClick = onConfirmReadability) {
                        Text("I verified labels are readable — allow slot", color = AmberWarning)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onPickGallery,
                    modifier = Modifier.weight(1f).testTag("slot_${slotState.timeframe}_gallery")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (slotState.bitmap == null) "Gallery" else "Replace")
                }
                OutlinedButton(
                    onClick = onCaptureCamera,
                    modifier = Modifier.weight(1f).testTag("slot_${slotState.timeframe}_camera")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
                if (slotState.bitmap != null) {
                    IconButton(onClick = onRemove, modifier = Modifier.testTag("slot_${slotState.timeframe}_remove")) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove ${slotState.timeframe}", tint = BearishRed)
                    }
                }
            }
        }
    }
}

@Composable
fun FourRoleResultSection(
    result: FourRoleAnalysisResult,
    workflowLabel: String,
    attachedTimeframes: List<String>,
    missingTimeframes: List<String>,
    infographicFile: File?,
    onBuildInfographic: () -> Unit,
    onShareInfographic: (File) -> Unit,
    onSaveRecord: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(workflowLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    ScenarioConclusionBadge(result.conclusion)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val gateColor = when (result.gateVerdict) {
                        GateVerdict.PASS -> BullishGreen
                        GateVerdict.DOWNGRADE -> AmberWarning
                        GateVerdict.ABSTAIN -> BearishRed
                    }
                    StatusBadge("GATE: ${result.gateVerdict.label}", gateColor)
                    StatusBadge(result.verificationState.label.uppercase(), InfoTeal)
                }
                Text(result.gateSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (result.gateIssues.isNotEmpty()) {
                    result.gateIssues.forEach { issue ->
                        Text("• $issue", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                    }
                }
                Text("Executive Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(result.executiveSummary, style = MaterialTheme.typography.bodySmall)
                Text(
                    "Model: ${result.modelUsed} • Hash: ${result.contentHash} • ${result.dataTimestamp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        RoleCard("1. ${result.evidenceStage.roleTitle}", result.evidenceStage.verificationNote, result.evidenceStage.content, InfoTeal)
        RoleCard("2. ${result.bullishStage.roleTitle}", result.bullishStage.verificationNote, result.bullishStage.content, BullishGreen)
        RoleCard("3. ${result.bearishStage.roleTitle}", result.bearishStage.verificationNote, result.bearishStage.content, BearishRed)
        RoleCard("4. ${result.supervisorStage.roleTitle}", result.supervisorStage.verificationNote, result.supervisorStage.content, AmberWarning)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Timeframe Coverage & Conditions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Timeframes: ${result.timeframesSummary}", style = MaterialTheme.typography.bodySmall)
                Text("Confirmation: ${result.confirmationConditions}", style = MaterialTheme.typography.bodySmall)
                Text("Invalidation: ${result.invalidationConditions}", style = MaterialTheme.typography.bodySmall)
                Text("Missing Data / Limits: ${result.missingInformation}", style = MaterialTheme.typography.bodySmall, color = AmberWarning)
                Text("Sources & Claims: ${result.sourcesAndClaims}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onBuildInfographic,
                modifier = Modifier.weight(1f).testTag("build_infographic_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (infographicFile == null) "Infographic" else "Regenerate")
            }
            Button(
                onClick = onSaveRecord,
                modifier = Modifier.weight(1f).testTag("save_setup_record_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Record")
            }
        }

        if (infographicFile != null) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark-Emerald Infographic Ready", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BullishGreen)
                        Text(infographicFile.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onShareInfographic(infographicFile) }, modifier = Modifier.testTag("share_infographic_button")) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PNG")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleCard(title: String, note: String, body: String, color: androidx.compose.ui.graphics.Color) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.weight(1f))
                Text(note, style = MaterialTheme.typography.labelSmall, color = color)
            }
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}
