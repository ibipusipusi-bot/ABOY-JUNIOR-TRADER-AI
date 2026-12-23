package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.content.MacroReferenceCatalog
import com.example.data.model.AiConversation
import com.example.data.model.AiMessage
import com.example.data.remote.OcrService
import com.example.ui.components.BrandDotHeader
import com.example.ui.components.GlassCard
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AiAssistantScreen(
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    streamingText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    initialPendingPrompt: String?,
    onConsumeInitialPrompt: () -> Unit,
    onSelectConversation: (String?) -> Unit,
    onNewConversation: () -> Unit,
    onToggleSaveConversation: (AiConversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSetFeedback: (messageId: String, feedback: String) -> Unit,
    onSendMessage: (prompt: String, images: List<Bitmap>, attachmentSummary: String, ocrText: String) -> Unit,
    onClearError: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrService = remember(context) { OcrService(context) }
    val listState = rememberLazyListState()

    var promptText by remember { mutableStateOf("") }
    var attachedImages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var extractedOcr by remember { mutableStateOf("") }
    var attachmentNote by remember { mutableStateOf("") }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var ocrBusy by remember { mutableStateOf(false) }

    LaunchedEffect(initialPendingPrompt) {
        if (!initialPendingPrompt.isNullOrBlank()) {
            onSendMessage(initialPendingPrompt, emptyList(), "", "")
            onConsumeInitialPrompt()
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty() || !streamingText.isNullOrEmpty()) {
            listState.animateScrollToItem((messages.size + if (streamingText != null) 1 else 0).coerceAtLeast(0))
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                ocrBusy = true
                val bitmaps = mutableListOf<Bitmap>()
                val ocrSb = StringBuilder(extractedOcr)
                for (uri in uris) {
                    val bmp = ocrService.decodeScaledBitmap(uri, 1024)
                    if (bmp != null) {
                        bitmaps.add(bmp)
                        val txt = try { ocrService.recognizeBitmap(bmp) } catch (_: Exception) { "" }
                        if (txt.isNotBlank()) {
                            ocrSb.append("\n[Image OCR]: ").append(txt)
                        }
                    }
                }
                attachedImages = (attachedImages + bitmaps).take(4)
                extractedOcr = ocrSb.toString().trim()
                attachmentNote = "${attachedImages.size} image(s) attached (OCR extracted where legible)"
                ocrBusy = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            scope.launch {
                ocrBusy = true
                val bmp = ocrService.decodeScaledBitmap(uri, 1200)
                if (bmp != null) {
                    attachedImages = (attachedImages + bmp).take(4)
                    val txt = try { ocrService.recognizeBitmap(bmp) } catch (_: Exception) { "" }
                    if (txt.isNotBlank()) {
                        extractedOcr = listOf(extractedOcr, "[Camera OCR]: $txt").filter { it.isNotBlank() }.joinToString("\n")
                    }
                    attachmentNote = "${attachedImages.size} image(s) attached"
                }
                ocrBusy = false
            }
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "camera_images").apply { mkdirs() }
        val file = File(dir, "chat_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
    }

    val pdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ocrBusy = true
                try {
                    val res = ocrService.extractFromPdf(uri, maxPages = 3)
                    attachedImages = (attachedImages + res.previewBitmaps.take(2)).take(4)
                    extractedOcr = res.extractedText
                    attachmentNote = "PDF (${res.pageCount}p): ${res.note}"
                } catch (e: Exception) {
                    attachmentNote = "PDF failed: ${e.localizedMessage}"
                }
                ocrBusy = false
            }
        }
    }

    val activeConversation = conversations.firstOrNull { it.id == activeConversationId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                BrandDotHeader(
                    title = "AI Assistant",
                    subtitle = activeConversation?.title ?: "New research session · Gemini AI"
                )
            }
            Row {
                if (activeConversation != null) {
                    IconButton(onClick = { onToggleSaveConversation(activeConversation) }) {
                        Icon(
                            if (activeConversation.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Save conversation",
                            tint = if (activeConversation.saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = { showHistoryDialog = true }, modifier = Modifier.testTag("ai_history_button")) {
                    Icon(Icons.Rounded.History, contentDescription = "Conversation history")
                }
                IconButton(onClick = onNewConversation, modifier = Modifier.testTag("ai_new_chat_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "New conversation")
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText == null && !isLoading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                        }
                        Text("Institutional Financial Research AI", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Ask technical or macro questions, attach chart screenshots, scan textbook pages, upload PDFs, or run a command workflow below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MacroReferenceCatalog.researchCommands.take(6)) { (label, cmdPrompt) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSendMessage(cmdPrompt, emptyList(), "", "")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onFeedback = { fb -> onSetFeedback(msg.id, fb) }
                )
            }

            if (isLoading && streamingText.isNullOrEmpty()) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text("Analyzing verified context & reasoning…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (!streamingText.isNullOrEmpty()) {
                item {
                    ChatBubble(
                        message = AiMessage(role = "model", text = streamingText),
                        onFeedback = {}
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = BearishRed.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(errorMessage, color = BearishRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearError) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = BearishRed)
                            }
                        }
                    }
                }
            }
        }

        // Attachment Preview Bar
        if (attachedImages.isNotEmpty() || attachmentNote.isNotBlank() || ocrBusy) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (ocrBusy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text("Processing media & on-device OCR…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (attachedImages.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(attachedImages.size) { idx ->
                            val bmp = attachedImages[idx]
                            Box(modifier = Modifier.size(56.dp)) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Attached image ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(BearishRed)
                                        .clickable {
                                            attachedImages = attachedImages.toMutableList().also { it.removeAt(idx) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = MaterialTheme.colorScheme.onError, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
                if (attachmentNote.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(attachmentNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            attachedImages = emptyList()
                            extractedOcr = ""
                            attachmentNote = ""
                        }) { Text("Clear") }
                    }
                }
            }
        }

        // Input Composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("ai_attach_image_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = "Attach images", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchCameraCapture() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.testTag("ai_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture chart or document", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.testTag("ai_attach_pdf_button")
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = "Attach PDF", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Ask AI or paste a research question…") },
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                IconButton(
                    enabled = !isLoading && (promptText.isNotBlank() || attachedImages.isNotEmpty() || extractedOcr.isNotBlank()),
                    onClick = {
                        val p = promptText.trim()
                        val imgs = attachedImages.toList()
                        val note = attachmentNote
                        val ocr = extractedOcr
                        promptText = ""
                        attachedImages = emptyList()
                        extractedOcr = ""
                        attachmentNote = ""
                        onSendMessage(p, imgs, note, ocr)
                    },
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send prompt",
                        tint = if (!isLoading && (promptText.isNotBlank() || attachedImages.isNotEmpty())) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Conversation History") },
            text = {
                if (conversations.isEmpty()) {
                    Text("No saved conversations yet.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(conversations, key = { it.id }) { conv ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onSelectConversation(conv.id)
                                    showHistoryDialog = false
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (conv.saved) {
                                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                            }
                                            Text(conv.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(conv.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete conversation", tint = BearishRed)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: AiMessage,
    onFeedback: (String) -> Unit
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    1.dp,
                    if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (message.attachmentSummary.isNotBlank()) {
                    Text(
                        text = message.attachmentSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        if (!isUser && message.id.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onFeedback("HELPFUL") }) {
                    Icon(
                        Icons.Rounded.ThumbUp,
                        contentDescription = "Mark helpful",
                        tint = if (message.feedback == "HELPFUL") BullishGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = { onFeedback("NEEDS_WORK") }) {
                    Icon(
                        Icons.Rounded.ThumbDown,
                        contentDescription = "Mark needs work",
                        tint = if (message.feedback == "NEEDS_WORK") BearishRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
