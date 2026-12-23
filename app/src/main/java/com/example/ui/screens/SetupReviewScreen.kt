package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MediaQualityValidator
import com.example.core.REQUIRED_SETUP_TIMEFRAMES
import com.example.core.ReviewMode
import com.example.data.model.FourRoleAnalysisResult
import com.example.data.model.SetupRecord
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupReviewScreen(
    savedSetups: List<SetupRecord>,
    analysisState: UiState<FourRoleAnalysisResult>,
    onRunReview: (
        symbol: String,
        reviewMode: ReviewMode,
        parentSetupId: String,
        originalSetupText: String,
        imagesByTf: List<Pair<String, Bitmap>>,
        userNote: String
    ) -> Unit,
    onSaveReview: (
        result: FourRoleAnalysisResult,
        reviewMode: ReviewMode,
        parentSetupId: String,
        originalSnapshot: String,
        attachedTfs: List<String>,
        missingTfs: List<String>,
        infographicPath: String
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrService = remember(context) { OcrService(context) }

    var symbol by remember { mutableStateOf("EUR/USD") }
    var selectedParentId by remember { mutableStateOf("") }
    var originalText by remember { mutableStateOf("") }
    var reviewNote by remember { mutableStateOf("") }
    var targetTf by remember { mutableStateOf("H4") }
    var infographicFile by remember { mutableStateOf<File?>(null) }

    val optionalImages = remember { mutableStateMapOf<String, Bitmap>() }
    val attachedTfs = REQUIRED_SETUP_TIMEFRAMES.filter { optionalImages.containsKey(it) }
    val reviewValidation = remember(originalText, attachedTfs) {
        MediaQualityValidator.validateSetupReviewInput(
            hasOriginalSetup = originalText.isNotBlank(),
            attachedTimeframes = attachedTfs
        )
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = ocrService.decodeScaledBitmap(uri, maxDimension = 1280)
                if (bmp != null) {
                    val (clean, _) = MediaQualityValidator.stripExifAndCompressJpeg(bmp)
                    optionalImages[targetTf] = clean
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Setup Review", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Flexible Audit — Modes A / B / C (Screenshots Optional)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_review_back")) {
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
            // Active Mode Indicator
            item {
                val modeColor = when (reviewValidation.mode) {
                    ReviewMode.ORIGINAL_ONLY -> InfoTeal
                    ReviewMode.ORIGINAL_WITH_SCREENSHOTS -> BullishGreen
                    ReviewMode.SCREENSHOTS_ONLY -> AmberWarning
                    ReviewMode.INVALID_EMPTY -> BearishRed
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(label = reviewValidation.mode.label.uppercase(), color = modeColor, icon = Icons.Rounded.WarningAmber)
                        Text(reviewValidation.mode.description, style = MaterialTheme.typography.bodySmall)
                        Text(reviewValidation.limitationsDisclosure, style = MaterialTheme.typography.labelSmall, color = modeColor)
                    }
                }
            }

            // Pick an existing immutable setup (optional)
            if (savedSetups.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Load Immutable Original Setup (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                savedSetups.take(8).forEach { rec ->
                                    FilterChip(
                                        selected = selectedParentId == rec.id,
                                        onClick = {
                                            selectedParentId = rec.id
                                            symbol = rec.symbol
                                            originalText = "Original v${rec.versionNumber} (${rec.dataTimestamp}, ${rec.conclusion}, Gate ${rec.gateVerdict}):\n${rec.executiveSummary}\n\n${rec.reportContent.take(3000)}"
                                        },
                                        label = { Text("${rec.symbol} v${rec.versionNumber}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Original Setup Input
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = { symbol = it.uppercase().take(24) },
                            label = { Text("Instrument Symbol") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("review_symbol")
                        )
                        OutlinedTextField(
                            value = originalText,
                            onValueChange = { originalText = it.take(6000) },
                            label = { Text("Original Setup Text (Optional if attaching screenshots)") },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth().testTag("review_original_input")
                        )
                        OutlinedTextField(
                            value = reviewNote,
                            onValueChange = { reviewNote = it.take(1000) },
                            label = { Text("Review Focus (e.g., check invalidation, logic flaw vs market change)") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("review_focus_input")
                        )
                    }
                }
            }

            // Optional Screenshot Slots (Mode B / Mode C)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Optional Screenshots (${attachedTfs.size}/7 attached)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Mode A works with zero screenshots. Attach any subset of timeframes for Mode B or Mode C.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            REQUIRED_SETUP_TIMEFRAMES.forEach { tf ->
                                val has = optionalImages.containsKey(tf)
                                FilterChip(
                                    selected = targetTf == tf,
                                    onClick = { targetTf = tf },
                                    label = { Text(if (has) "$tf ✓" else tf) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).testTag("review_attach_screenshot")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Attach $targetTf")
                            }
                            if (optionalImages.containsKey(targetTf)) {
                                IconButton(onClick = { optionalImages.remove(targetTf) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove $targetTf", tint = BearishRed)
                                }
                            }
                        }
                    }
                }
            }

            // Run Review Button
            item {
                val isLoading = analysisState is UiState.Loading
                Button(
                    onClick = {
                        infographicFile = null
                        val imgs = REQUIRED_SETUP_TIMEFRAMES.mapNotNull { tf -> optionalImages[tf]?.let { tf to it } }
                        onRunReview(
                            symbol.ifBlank { "UNKNOWN" },
                            reviewValidation.mode,
                            selectedParentId,
                            originalText,
                            imgs,
                            reviewNote
                        )
                    },
                    enabled = reviewValidation.canRunReview && !isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("review_run_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Auditing Thesis...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Run ${reviewValidation.mode.label.substringBefore(" —")}")
                    }
                }
            }

            when (analysisState) {
                is UiState.Error -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(analysisState.message, color = BearishRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Success -> item {
                    val res = analysisState.data
                    FourRoleResultSection(
                        result = res,
                        workflowLabel = reviewValidation.mode.label.uppercase(),
                        attachedTimeframes = attachedTfs,
                        missingTimeframes = reviewValidation.missingTimeframes,
                        infographicFile = infographicFile,
                        onBuildInfographic = {
                            infographicFile = SetupInfographicRenderer.renderAndSave(
                                context = context,
                                result = res,
                                workflowLabel = reviewValidation.mode.label.uppercase(),
                                attachedTimeframes = attachedTfs,
                                missingTimeframes = reviewValidation.missingTimeframes
                            )
                        },
                        onShareInfographic = { f ->
                            SetupInfographicRenderer.shareFile(context, f, "image/png", "Share Setup Review Infographic")
                        },
                        onSaveRecord = {
                            onSaveReview(
                                res,
                                reviewValidation.mode,
                                selectedParentId,
                                originalText,
                                attachedTfs,
                                reviewValidation.missingTimeframes,
                                infographicFile?.absolutePath.orEmpty()
                            )
                        }
                    )
                }
                else -> {}
            }

            // Version / History List
            if (savedSetups.isNotEmpty()) {
                item {
                    Text("Saved Setup & Revision History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(savedSetups.take(10), key = { it.id }) { rec ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${rec.symbol} • v${rec.versionNumber} (${rec.mode})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                ScenarioConclusionBadge(rec.conclusion)
                            }
                            Text("Gate: ${rec.gateVerdict} • Verification: ${rec.verificationState} • ${rec.dataTimestamp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(rec.executiveSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }

            item { DisclaimerBanner() }
        }
    }
}
