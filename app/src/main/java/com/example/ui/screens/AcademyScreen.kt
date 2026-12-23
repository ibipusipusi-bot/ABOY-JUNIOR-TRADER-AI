package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.content.AcademyCurriculum
import com.example.data.content.AcademyGlossary
import com.example.data.model.AcademyChapter
import com.example.data.model.ChapterProgress
import com.example.ui.components.BrandDotHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoPriceSmall

@Composable
fun AcademyScreen(
    progressList: List<ChapterProgress>,
    downloadedVolumes: Set<String>,
    onToggleDownloadVolume: (Int) -> Unit,
    onSaveChapterProgress: (volumeNumber: Int, chapterNumber: Int, title: String, completed: Boolean, bookmarked: Boolean, quizScore: Int, quizTotal: Int) -> Unit,
    onAskAi: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedVolume by remember { mutableStateOf<Int?>(1) }
    var openChapter by remember { mutableStateOf<AcademyChapter?>(null) }

    val progressMap = remember(progressList) {
        progressList.associateBy { "vol_${it.volumeNumber}_ch_${it.chapterNumber}" }
    }

    if (openChapter != null) {
        val ch = openChapter!!
        val existing = progressMap["vol_${ch.volumeNumber}_ch_${ch.chapterNumber}"]
        ChapterReaderScreen(
            chapter = ch,
            existingProgress = existing,
            onBack = { openChapter = null },
            onSaveProgress = { comp, bm, score, total ->
                onSaveChapterProgress(ch.volumeNumber, ch.chapterNumber, ch.title, comp, bm, score, total)
            },
            onAskAi = {
                openChapter = null
                onAskAi("Teach me deeper about Academy Chapter ${ch.chapterNumber}: '${ch.title}' (Volume ${ch.volumeNumber}). Include a worked quantitative example and common misconceptions.")
            }
        )
        return
    }

    val totalCh = AcademyCurriculum.totalChapters
    val completedCh = progressList.count { it.completed }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
            BrandDotHeader("Trading Academy", "18 Volumes · $totalCh Chapters · $completedCh completed")
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (totalCh > 0) completedCh.toFloat() / totalCh else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Curriculum") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Bookmarks") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Glossary") })
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(if (selectedTab == 2) "Search glossary & formulas…" else "Search volumes or chapters…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    val q = searchQuery.trim().lowercase()
                    val vols = AcademyCurriculum.volumes.filter { v ->
                        q.isEmpty() ||
                            v.title.lowercase().contains(q) ||
                            v.chapters.any { it.title.lowercase().contains(q) }
                    }
                    items(vols, key = { it.volumeNumber }) { vol ->
                        val isExpanded = expandedVolume == vol.volumeNumber || q.isNotEmpty()
                        val isDownloaded = downloadedVolumes.contains(vol.volumeNumber.toString())
                        val volDone = vol.chapters.count { c -> progressMap["vol_${vol.volumeNumber}_ch_${c.chapterNumber}"]?.completed == true }

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { expandedVolume = if (expandedVolume == vol.volumeNumber) null else vol.volumeNumber }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Volume ${vol.volumeNumber} · ${vol.chapterRange}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(vol.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(vol.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        IconButton(onClick = { onToggleDownloadVolume(vol.volumeNumber) }) {
                                            Icon(
                                                if (isDownloaded) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                                                contentDescription = if (isDownloaded) "Cached offline" else "Download for offline",
                                                tint = if (isDownloaded) BullishGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("$volDone/${vol.chapters.size}", style = MonoPriceSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                if (isExpanded) {
                                    Spacer(Modifier.height(2.dp))
                                    vol.chapters.forEach { ch ->
                                        val prog = progressMap["vol_${ch.volumeNumber}_ch_${ch.chapterNumber}"]
                                        GlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("academy_ch_${ch.chapterNumber}"),
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            onClick = { openChapter = ch }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "Ch. ${ch.chapterNumber}: ${ch.title}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        "${ch.readingMinutes} min read" + (if ((prog?.quizTotal ?: 0L) > 0L) " · Quiz ${prog?.quizScore}/${prog?.quizTotal}" else ""),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    if (prog?.bookmarked == true) {
                                                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                    }
                                                    if (prog?.completed == true) {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = BullishGreen, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val bookmarked = progressList.filter { it.bookmarked }
                    if (bookmarked.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No bookmarked chapters yet. Open any chapter and tap the bookmark icon.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        items(bookmarked, key = { it.id }) { p ->
                            val ch = AcademyCurriculum.findChapter(p.volumeNumber.toInt(), p.chapterNumber.toInt())
                            if (ch != null) {
                                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { openChapter = ch }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Vol. ${ch.volumeNumber} · Ch. ${ch.chapterNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            Text(ch.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        if (p.completed) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BullishGreen)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = AcademyGlossary.entries.filter {
                        q.isEmpty() || it.term.lowercase().contains(q) || it.definition.lowercase().contains(q)
                    }
                    items(filtered, key = { it.term }) { g ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(g.term, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusBadge(g.category)
                                }
                                Text(g.definition, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (g.formula.isNotBlank()) {
                                    Text(g.formula, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterReaderScreen(
    chapter: AcademyChapter,
    existingProgress: ChapterProgress?,
    onBack: () -> Unit,
    onSaveProgress: (completed: Boolean, bookmarked: Boolean, quizScore: Int, quizTotal: Int) -> Unit,
    onAskAi: () -> Unit
) {
    BackHandler { onBack() }

    var bookmarked by remember(chapter) { mutableStateOf(existingProgress?.bookmarked ?: false) }
    var completed by remember(chapter) { mutableStateOf(existingProgress?.completed ?: false) }
    val selectedAnswers = remember(chapter) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(chapter) { mutableStateOf(false) }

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
            Column(modifier = Modifier.weight(1f)) {
                Text("Volume ${chapter.volumeNumber} · Chapter ${chapter.chapterNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(chapter.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = {
                bookmarked = !bookmarked
                onSaveProgress(completed, bookmarked, existingProgress?.quizScore?.toInt() ?: 0, existingProgress?.quizTotal?.toInt() ?: chapter.quiz.size)
            }) {
                Icon(
                    if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark chapter",
                    tint = if (bookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Beginner Explanation", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.beginnerSummary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Advanced Institutional Explanation", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.advancedExplanation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Key Formula & Derivation", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.keyFormula, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleSmall, color = BullishGreen)
                        Text(chapter.formulaDerivation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Worked Example", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.workedExample, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text("Historical Context", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.historicalExample, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Reference Table", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        chapter.tableRows.forEach { (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.45f))
                                Text(v, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.55f))
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Research Exercise", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(chapter.exercisePrompt, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = onAskAi) { Text("Discuss Exercise with AI") }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Chapter Examination (${chapter.quiz.size} Questions)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        chapter.quiz.forEachIndexed { qIdx, q ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${qIdx + 1}. ${q.prompt}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                q.options.forEachIndexed { oIdx, opt ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(
                                            selected = selectedAnswers[qIdx] == oIdx,
                                            onClick = { if (!quizSubmitted) selectedAnswers[qIdx] = oIdx }
                                        )
                                        Text(opt, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (quizSubmitted) {
                                    val correct = selectedAnswers[qIdx] == q.correctIndex
                                    Text(
                                        text = (if (correct) "Correct — " else "Review — ") + q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (correct) BullishGreen else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    quizSubmitted = true
                                    val score = chapter.quiz.indices.count { selectedAnswers[it] == chapter.quiz[it].correctIndex }
                                    completed = true
                                    onSaveProgress(true, bookmarked, score, chapter.quiz.size)
                                },
                                modifier = Modifier.weight(1f).testTag("academy_submit_quiz_button")
                            ) {
                                Text(if (quizSubmitted) "Submitted" else "Grade Exam & Complete")
                            }
                            OutlinedButton(onClick = {
                                completed = !completed
                                onSaveProgress(completed, bookmarked, existingProgress?.quizScore?.toInt() ?: 0, chapter.quiz.size)
                            }) {
                                Text(if (completed) "Done" else "Mark Done")
                            }
                        }
                    }
                }
            }
        }
    }
}
