package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DataEntitlementRegistry
import com.example.core.DataEntitlementStatus
import com.example.core.DataIntegrityMonitor
import com.example.core.RUBRIC_VERSION
import com.example.core.SCHEMA_VERSION
import com.example.data.local.AuditEventEntity
import com.example.data.model.MarketInstrument
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.MonoPriceMedium

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemHealthScreen(
    markets: List<MarketInstrument>,
    auditEvents: List<AuditEventEntity>,
    knowledgeDocCount: Int,
    setupCount: Int,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val passCount = auditEvents.count { it.eventType == "GATE_PASS" }
    val downgradeCount = auditEvents.count { it.eventType == "GATE_DOWNGRADE" }
    val abstainCount = auditEvents.count { it.eventType == "GATE_ABSTAIN" }
    val avgLatencyMs = remember(auditEvents) {
        val timed = auditEvents.filter { it.latencyMs > 0L }
        if (timed.isEmpty()) null else timed.map { it.latencyMs }.average().toLong()
    }
    val quoteIssues = remember(markets) {
        DataIntegrityMonitor.auditQuotes(
            markets.map { Triple(it.symbol, it.price, if (it.timestampUtc.isBlank()) 0L else 10L) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("System Health & Benchmarks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Schema $SCHEMA_VERSION • Rubric $RUBRIC_VERSION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("health_back")) {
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
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.MonitorHeart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Transparent component metrics only — no single fabricated 'AI Accuracy %' score is displayed. Real-world forecast reliability depends on external data feeds, market regimes, and independent verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("Gate PASS", "$passCount", BullishGreen, Modifier.weight(1f))
                    MetricBox("DOWNGRADE", "$downgradeCount", AmberWarning, Modifier.weight(1f))
                    MetricBox("ABSTAIN", "$abstainCount", BearishRed, Modifier.weight(1f))
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricBox("Avg AI ms", avgLatencyMs?.toString() ?: "—", InfoTeal, Modifier.weight(1f))
                    MetricBox("Library Docs", "$knowledgeDocCount", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricBox("Setups", "$setupCount", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Data Integrity Monitor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val liveCount = markets.count { it.price != null }
                        Text("Public quotes loaded: $liveCount / ${markets.size} catalog instruments", style = MaterialTheme.typography.bodySmall)
                        Text("Integrity warnings detected: ${quoteIssues.size}", style = MaterialTheme.typography.bodySmall, color = if (quoteIssues.isEmpty()) BullishGreen else AmberWarning)
                        quoteIssues.take(5).forEach { iss ->
                            Text("• [${iss.severity}] ${iss.symbol}: ${iss.message}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                    }
                }
            }

            item {
                Text("Data Entitlement & Provider Registry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(DataEntitlementRegistry.entries, key = { it.providerId }) { entry ->
                val color = when (entry.status) {
                    DataEntitlementStatus.LIVE_PUBLIC, DataEntitlementStatus.DELAYED_PUBLIC -> BullishGreen
                    DataEntitlementStatus.LICENSED_REQUIRED -> AmberWarning
                    DataEntitlementStatus.UNAVAILABLE -> BearishRed
                    else -> InfoTeal
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusBadge(entry.status.label.uppercase(), color)
                        }
                        Text(entry.scope, style = MaterialTheme.typography.bodySmall)
                        Text("${entry.latencyNote} • ${entry.licenseNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (auditEvents.isNotEmpty()) {
                item { Text("Recent Audit Log (${auditEvents.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(auditEvents.take(20), key = { it.id }) { ev ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.eventType, style = MaterialTheme.typography.labelLarge, color = InfoTeal)
                                Text(ev.timestampUtc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${ev.feature}: ${ev.summary}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, style = MonoPriceMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
