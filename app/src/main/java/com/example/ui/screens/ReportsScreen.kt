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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CachedReportEntity
import com.example.data.model.ResearchReport
import com.example.ui.components.GlassCard
import com.example.ui.components.ScenarioConclusionBadge
import com.example.ui.theme.BearishRed
import com.example.util.PdfReportExporter

@Composable
fun ReportsScreen(
    onlineReports: List<ResearchReport>,
    cachedReports: List<CachedReportEntity>,
    isOnline: Boolean,
    onDeleteReport: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedReport by remember { mutableStateOf<ResearchReport?>(null) }

    val displayReports = remember(onlineReports, cachedReports, isOnline) {
        if (onlineReports.isNotEmpty() || isOnline) onlineReports
        else cachedReports.map {
            ResearchReport(
                id = it.id,
                title = it.title,
                symbol = it.symbol,
                reportType = it.reportType,
                conclusion = it.conclusion,
                executiveSummary = it.executiveSummary,
                content = it.content,
                dataTimestamp = "${it.dataTimestamp} (Offline Cache)",
                sources = it.sources
            )
        }
    }

    if (selectedReport != null) {
        val r = selectedReport!!
        BackHandler { selectedReport = null }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedReport = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to reports")
                }
                Text(r.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (isOnline && r.id.isNotBlank()) {
                    IconButton(onClick = {
                        onDeleteReport(r.id)
                        selectedReport = null
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete report", tint = BearishRed)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScenarioConclusionBadge(r.conclusion)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                PdfReportExporter.exportAndShare(context, r)
                                    .onSuccess { onNotify("PDF generated and ready to share") }
                                    .onFailure { onNotify("PDF export failed: ${it.localizedMessage}") }
                            }) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF")
                            }
                            Button(onClick = {
                                try {
                                    val file = com.example.util.SetupInfographicRenderer.exportReportBundleManifest(context, r)
                                    com.example.util.SetupInfographicRenderer.shareFile(context, file, "application/json", "Export PII-Redacted Bundle Manifest")
                                    onNotify("Reproducible JSON manifest exported (PII redacted)")
                                } catch (e: Exception) {
                                    onNotify("Bundle export failed: ${e.localizedMessage}")
                                }
                            }) {
                                Text("JSON Bundle")
                            }
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Instrument: ${r.symbol} · Type: ${r.reportType}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("Timestamp: ${r.dataTimestamp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Sources: ${r.sources}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("Executive Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(r.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(r.content, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Research Reports", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(if (isOnline) "Cloud synced · PDF export enabled" else "Offline cached reports", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (displayReports.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
                    Text("No saved reports yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Open any market instrument and tap 'Run Scenario' → 'Save Report' to build your library and export PDFs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayReports, key = { it.id.ifBlank { it.title } }) { report ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { selectedReport = report }) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(report.symbol, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                ScenarioConclusionBadge(report.conclusion)
                            }
                            Text(report.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(report.executiveSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            Text(report.dataTimestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
