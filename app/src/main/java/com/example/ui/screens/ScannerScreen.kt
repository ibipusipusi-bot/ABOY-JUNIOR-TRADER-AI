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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.core.content.FileProvider
import com.example.data.model.UiState
import com.example.data.remote.OcrService
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.BearishRed
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ScannerScreen(
    analysisState: UiState<String>,
    onAnalyzeMedia: (images: List<Bitmap>, ocrText: String, instruction: String) -> Unit,
    onClearAnalysis: () -> Unit,
    onSendToChat: (prompt: String, images: List<Bitmap>, ocrText: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrService = remember(context) { OcrService(context) }

    var images by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var ocrText by remember { mutableStateOf("") }
    var statusNote by remember { mutableStateOf("") }
    var processing by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf("Explain Chart") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val tasks = listOf(
        "Explain Chart",
        "Summarize Document",
        "Extract Formulas",
        "Compare Images",
        "Textbook Lesson"
    )

    val taskInstruction = when (selectedTask) {
        "Explain Chart" -> "Explain this financial chart carefully: read visible axis labels, timeframe, trend structure, potential support/resistance zones, indicators, and note anything unreadable or missing."
        "Summarize Document" -> "Summarize this financial document clearly: executive points, tables, figures, risks, and uncertainties."
        "Extract Formulas" -> "Identify every financial or mathematical formula visible, explain each variable, and work through one clean educational example."
        "Compare Images" -> "Compare the uploaded images side by side, highlighting agreements, divergences, key figures, and methodological differences."
        else -> "Interpret this textbook/note page for both a beginner and an advanced financial researcher, flagging any handwriting uncertainty."
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                processing = true
                val loaded = mutableListOf<Bitmap>()
                val sb = StringBuilder()
                for (uri in uris) {
                    val bmp = ocrService.decodeScaledBitmap(uri, 1280)
                    if (bmp != null) {
                        loaded.add(bmp)
                        val t = try { ocrService.recognizeBitmap(bmp) } catch (_: Exception) { "" }
                        if (t.isNotBlank()) sb.append(t).append("\n\n")
                    }
                }
                images = (images + loaded).take(4)
                ocrText = listOf(ocrText, sb.toString().trim()).filter { it.isNotBlank() }.joinToString("\n\n")
                statusNote = "Loaded ${loaded.size} image(s) · On-device ML Kit OCR completed."
                processing = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            scope.launch {
                processing = true
                val bmp = ocrService.decodeScaledBitmap(uri, 1280)
                if (bmp != null) {
                    images = (images + bmp).take(4)
                    val t = try { ocrService.recognizeBitmap(bmp) } catch (_: Exception) { "" }
                    if (t.isNotBlank()) ocrText = listOf(ocrText, t).filter { it.isNotBlank() }.joinToString("\n\n")
                    statusNote = "Camera capture added · Rotate or crop below before analyzing."
                }
                processing = false
            }
        }
    }

    fun openCamera() {
        val dir = File(context.cacheDir, "camera_images").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val camPerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) openCamera()
        else statusNote = "Camera permission denied — you can still upload from Gallery or PDF."
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processing = true
                try {
                    val res = ocrService.extractFromPdf(uri, maxPages = 4)
                    images = (images + res.previewBitmaps.take(3)).take(4)
                    ocrText = res.extractedText
                    statusNote = res.note
                } catch (e: Exception) {
                    statusNote = "PDF extraction failed: ${e.localizedMessage}"
                }
                processing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Image & Document Intelligence", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Camera scan · Multi-image · PDF · ML Kit OCR · Gemini Vision", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (ok) openCamera() else camPerm.launch(Manifest.permission.CAMERA)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("scan_camera_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera")
                    }
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("scan_gallery_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("scan_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF")
                    }
                }
            }

            if (processing) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Rendering document & running on-device OCR…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (statusNote.isNotBlank()) {
                item {
                    Text(statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            if (images.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(images.size) { idx ->
                            val bmp = images[idx]
                            GlassCard(modifier = Modifier.width(210.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Scanned page ${idx + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        IconButton(
                                            onClick = { images = images.toMutableList().also { it.removeAt(idx) } },
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = BearishRed)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val rotated = ocrService.rotateBitmap(bmp, 90f)
                                                images = images.toMutableList().also { it[idx] = rotated }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90°", modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val cropped = ocrService.cropCenter(bmp, 0.08f)
                                                images = images.toMutableList().also { it[idx] = cropped }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Crop, contentDescription = "Crop edges", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = ocrText,
                    onValueChange = { ocrText = it },
                    label = { Text("Extracted OCR Text (Editable)") },
                    placeholder = { Text("Scan a chart, textbook, handwritten note, or PDF — verify digits carefully.") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Analysis Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(tasks.size) { idx ->
                            val t = tasks[idx]
                            FilterChip(
                                selected = selectedTask == t,
                                onClick = { selectedTask = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onAnalyzeMedia(images, ocrText, taskInstruction) },
                            enabled = (images.isNotEmpty() || ocrText.isNotBlank()) && analysisState !is UiState.Loading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("scan_analyze_button")
                        ) {
                            if (analysisState is UiState.Loading) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Analyzing…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Analyze Vision")
                            }
                        }
                        OutlinedButton(
                            onClick = { onSendToChat(taskInstruction, images, ocrText) },
                            enabled = images.isNotEmpty() || ocrText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("To Chat")
                        }
                    }
                }
            }

            when (analysisState) {
                is UiState.Error -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = BearishRed.copy(alpha = 0.5f)) {
                        Text(analysisState.message, color = BearishRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
                is UiState.Success -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI Vision & OCR Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = onClearAnalysis) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                            Text(analysisState.data, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                else -> {}
            }

            item {
                DisclaimerBanner("OCR and visual recognition are never 100% accurate. Always verify extracted numbers, signs, and formulas against your original source.")
            }
        }
    }
}
