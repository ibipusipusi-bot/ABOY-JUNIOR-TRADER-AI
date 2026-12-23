package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.KnowledgeDocumentRecord
import com.example.core.KnowledgeFeature
import com.example.core.KnowledgeRetrievalService
import com.example.core.Sha256Util
import com.example.core.TimestampUtil
import com.example.data.remote.OcrService
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.AmberWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KnowledgeLibraryScreen(
    documents: List<KnowledgeDocumentRecord>,
    completedChaptersCount: Int,
    onAddDocument: (KnowledgeDocumentRecord) -> Unit,
    onUpdateAcl: (KnowledgeDocumentRecord) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ocrService = remember(context) { OcrService(context) }

    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var aclPreviewFeature by remember { mutableStateOf(KnowledgeFeature.AI_ASSISTANT) }
    var isImporting by remember { mutableStateOf(false) }
    var importNote by remember { mutableStateOf<String?>(null) }
    var showNoteComposer by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteTags by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    fun getFileName(uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) return c.getString(idx) ?: "document"
        }
        return uri.lastPathSegment ?: "document"
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isImporting = true
            importNote = null
            try {
                val fileName = getFileName(uri)
                val ext = fileName.substringAfterLast('.', "").lowercase()
                val cap = KnowledgeRetrievalService.capabilityForExtension(ext)
                if (!cap.supportedNatively) {
                    importNote = "${fileName}: ${cap.disclosure}"
                    return@launch
                }
                when (ext) {
                    "pdf" -> {
                        val extracted = ocrService.extractFromPdf(uri, maxPages = 4)
                        val text = extracted.extractedText.ifBlank { "No readable text found by OCR." }
                        onAddDocument(
                            KnowledgeDocumentRecord(
                                id = "doc_${System.currentTimeMillis()}",
                                title = fileName.removeSuffix(".pdf"),
                                fileType = "PDF",
                                sha256 = Sha256Util.hex(text),
                                pageCount = extracted.pageCount.coerceAtLeast(1),
                                fullText = text,
                                tags = "pdf,ocr",
                                createdAtUtc = TimestampUtil.nowUtc()
                            )
                        )
                        importNote = "Indexed $fileName (${extracted.pageCount} pages). ${extracted.note}"
                    }
                    else -> {
                        val rawText = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        }
                        if (rawText.isBlank()) {
                            importNote = "$fileName was empty."
                        } else {
                            val type = if (ext == "md" || ext == "markdown") "MD" else "TXT"
                            val pages = KnowledgeRetrievalService.extractIndexedPages(rawText).size.coerceAtLeast(1)
                            onAddDocument(
                                KnowledgeDocumentRecord(
                                    id = "doc_${System.currentTimeMillis()}",
                                    title = fileName,
                                    fileType = type,
                                    sha256 = Sha256Util.hex(rawText),
                                    pageCount = pages,
                                    fullText = rawText.take(25_000),
                                    tags = type.lowercase(),
                                    createdAtUtc = TimestampUtil.nowUtc()
                                )
                            )
                            importNote = "Indexed $fileName ($pages chunk/page(s)). Shared ACLs enabled by default — toggle per feature anytime."
                        }
                    }
                }
            } catch (e: Exception) {
                importNote = "Import failed: ${e.localizedMessage}"
            } finally {
                isImporting = false
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isImporting = true
            importNote = null
            try {
                val bmp = ocrService.decodeScaledBitmap(uri, maxDimension = 1280)
                if (bmp == null) {
                    importNote = "Could not decode image."
                    return@launch
                }
                val text = ocrService.recognizeBitmap(bmp).ifBlank { "No text detected in image." }
                onAddDocument(
                    KnowledgeDocumentRecord(
                        id = "img_${System.currentTimeMillis()}",
                        title = "Chart/Note OCR ${TimestampUtil.nowUtc().take(16)}",
                        fileType = "IMAGE",
                        sha256 = Sha256Util.hex(text),
                        pageCount = 1,
                        fullText = text,
                        tags = "image,ocr",
                        createdAtUtc = TimestampUtil.nowUtc()
                    )
                )
                importNote = "OCR note indexed. Verify numbers manually against original image."
            } catch (e: Exception) {
                importNote = "Image OCR failed: ${e.localizedMessage}"
            } finally {
                isImporting = false
            }
        }
    }

    val filteredDocs = remember(documents, searchQuery) {
        if (searchQuery.isBlank()) documents
        else {
            val q = searchQuery.lowercase()
            documents.filter {
                it.title.lowercase().contains(q) || it.tags.lowercase().contains(q) || it.fullText.lowercase().contains(q)
            }
        }
    }

    val gapItems = remember(documents, completedChaptersCount) {
        KnowledgeRetrievalService.detectKnowledgeGaps(documents, completedChaptersCount)
    }

    val contradictions = remember(documents, aclPreviewFeature) {
        KnowledgeRetrievalService.detectContradictions(documents, aclPreviewFeature)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Knowledge Library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Per-Document ACLs Enforced Before Retrieval", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("library_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(pad)
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Docs (${documents.size})") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Gap Detector") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Contradictions") })
            }

            when (activeTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Add Knowledge Sources", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Supported natively: PDF (OCR), TXT, MD, PNG/JPG (OCR). Office binary formats (.doc/.docx/.xls/.xlsx/.ppt/.pptx) require export to PDF/TXT first.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { filePicker.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "*/*")) },
                                        enabled = !isImporting,
                                        modifier = Modifier.weight(1f).testTag("library_import_file")
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF/TXT")
                                    }
                                    OutlinedButton(
                                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        enabled = !isImporting,
                                        modifier = Modifier.weight(1f).testTag("library_import_image")
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("OCR Img")
                                    }
                                    OutlinedButton(
                                        onClick = { showNoteComposer = !showNoteComposer },
                                        modifier = Modifier.testTag("library_add_note")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Add note", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (isImporting) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("Extracting & indexing on-device...", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                importNote?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = InfoTeal)
                                }
                            }
                        }
                    }

                    if (showNoteComposer) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Quick Markdown / Research Note", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = noteTags, onValueChange = { noteTags = it }, label = { Text("Tags (e.g., fed, cpi, eur/usd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = noteBody, onValueChange = { noteBody = it }, label = { Text("Content") }, minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            if (noteTitle.isNotBlank() && noteBody.isNotBlank()) {
                                                onAddDocument(
                                                    KnowledgeDocumentRecord(
                                                        id = "note_${System.currentTimeMillis()}",
                                                        title = noteTitle.trim(),
                                                        fileType = "MD",
                                                        sha256 = Sha256Util.hex(noteBody),
                                                        pageCount = 1,
                                                        fullText = noteBody.trim(),
                                                        tags = noteTags.trim(),
                                                        createdAtUtc = TimestampUtil.nowUtc()
                                                    )
                                                )
                                                noteTitle = ""
                                                noteTags = ""
                                                noteBody = ""
                                                showNoteComposer = false
                                                importNote = "Saved note with default shared ACLs."
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("library_save_note")
                                    ) { Text("Save to Library") }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            label = { Text("Search documents, tags, or indexed text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("library_search")
                        )
                    }

                    if (filteredDocs.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No documents indexed yet. Upload a PDF, TXT/Markdown file, OCR image, or add a research note above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(filteredDocs, key = { it.id }) { doc ->
                            KnowledgeDocAclCard(
                                doc = doc,
                                onToggleFeature = { updated -> onUpdateAcl(updated) },
                                onDelete = { onDeleteDocument(doc.id) }
                            )
                        }
                    }
                }

                1 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Compares your uploaded library & Academy progress ($completedChaptersCount/74 chapters) against all 10 core trading research domains.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(gapItems, key = { it.domain }) { item ->
                        val color = when (item.status) {
                            "COVERED" -> BullishGreen
                            "PARTIAL" -> AmberWarning
                            else -> BearishRed
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.domain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusBadge(item.status, color)
                                }
                                Text("${item.matchingDocs} library document(s) matched", style = MaterialTheme.typography.labelSmall, color = InfoTeal)
                                Text(item.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                2 -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ACL-Scoped Contradiction Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Only documents permitted for the selected feature are compared.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KnowledgeFeature.entries.forEach { feat ->
                                        FilterChip(
                                            selected = aclPreviewFeature == feat,
                                            onClick = { aclPreviewFeature = feat },
                                            label = { Text(feat.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (contradictions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No directional framing contradictions detected among documents allowed for ${aclPreviewFeature.label}.", style = MaterialTheme.typography.bodySmall, color = BullishGreen)
                            }
                        }
                    } else {
                        items(contradictions) { c ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                                        Text(c.topic.uppercase(), style = MaterialTheme.typography.labelLarge, color = AmberWarning)
                                    }
                                    Text("${c.docATitle}  ↔  ${c.docBTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(c.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KnowledgeDocAclCard(
    doc: KnowledgeDocumentRecord,
    onToggleFeature: (KnowledgeDocumentRecord) -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    GlassCard(modifier = Modifier.fillMaxWidth().testTag("kdoc_${doc.id}")) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${doc.fileType} • ${doc.pageCount} p. • Hash ${doc.sha256.take(10)}…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("kdoc_delete_${doc.id}")) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete document", tint = BearishRed)
                }
            }

            if (doc.tags.isNotBlank()) {
                Text("Tags: ${doc.tags}", style = MaterialTheme.typography.labelSmall, color = InfoTeal)
            }
            Text(doc.fullText.take(180), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)

            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "Hide Feature ACL Permissions" else "Manage Feature ACL Permissions (5 toggles)")
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Revoking a toggle immediately removes this doc from that feature's retrieval & derived caches.", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                    AclSwitchRow("AI Assistant", doc.allowAiAssistant) { onToggleFeature(doc.copy(allowAiAssistant = it)) }
                    AclSwitchRow("Setup Generator", doc.allowSetupGenerator) { onToggleFeature(doc.copy(allowSetupGenerator = it)) }
                    AclSwitchRow("Setup Review", doc.allowSetupReview) { onToggleFeature(doc.copy(allowSetupReview = it)) }
                    AclSwitchRow("Trading Academy", doc.allowTradingAcademy) { onToggleFeature(doc.copy(allowTradingAcademy = it)) }
                    AclSwitchRow("Research Intelligence", doc.allowResearchIntelligence) { onToggleFeature(doc.copy(allowResearchIntelligence = it)) }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KnowledgeFeature.entries.forEach { feat ->
                        val allowed = doc.isAllowedFor(feat)
                        StatusBadge(
                            label = if (allowed) "✓ ${feat.label}" else "✕ ${feat.label}",
                            color = if (allowed) BullishGreen else BearishRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AclSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
