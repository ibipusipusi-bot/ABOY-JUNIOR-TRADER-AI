package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.EconomicSurpriseEngine
import com.example.core.EconomicSurpriseInput
import com.example.core.EconomicSurpriseResult
import com.example.data.content.GlobalIntelligenceCatalog
import com.example.data.content.MacroReferenceCatalog
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal

@Composable
fun MacroCalendarScreen(
    initialTab: Int = 0,
    onBack: () -> Unit,
    onAskAi: (String) -> Unit
) {
    BackHandler { onBack() }
    val tabs = listOf(
        "Calendar",
        "Surprise Lab",
        "Central Banks",
        "Intel Graph",
        "Valuation",
        "News Guide",
        "Case Studies"
    )
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }

    // Economic Surprise calculator state
    var indicatorName by remember { mutableStateOf("US Core CPI MoM") }
    var unitStr by remember { mutableStateOf("%") }
    var actualStr by remember { mutableStateOf("0.4") }
    var forecastStr by remember { mutableStateOf("0.3") }
    var prevStr by remember { mutableStateOf("0.3") }
    var revPrevStr by remember { mutableStateOf("") }
    var stdStr by remember { mutableStateOf("") }
    var surpriseResult by remember { mutableStateOf<EconomicSurpriseResult?>(null) }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("macro_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Global Intelligence Hub", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Macro, 8 central banks, surprise engine & intel graph", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> items(MacroReferenceCatalog.economicEvents, key = { it.id }) { ev ->
                    val impColor = when (ev.importance) {
                        "HIGH" -> BearishRed
                        "MEDIUM" -> AmberWarning
                        else -> InfoTeal
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ev.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusBadge(ev.importance, impColor)
                            }
                            Text("${ev.country} (${ev.currency}) · ${ev.schedulePattern}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text("Source: ${ev.typicalSource}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Forecast / Revision: ${ev.forecastNote} · ${ev.revisionNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ev.marketImpactExplanation, style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = {
                                onAskAi("Explain the market transmission mechanism of ${ev.name} across FX, sovereign yields, equities, and gold, including surprise and revision risk.")
                            }) { Text("Analyze Impact with AI") }
                        }
                    }
                }

                1 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Economic Surprise Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("Unit-checked deterministic Actual vs Forecast vs Previous calculation with revision tracking. Never fabricates live consensus data.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(value = indicatorName, onValueChange = { indicatorName = it }, label = { Text("Indicator") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = unitStr, onValueChange = { unitStr = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.35f))
                                    OutlinedTextField(value = actualStr, onValueChange = { actualStr = it }, label = { Text("Actual") }, singleLine = true, modifier = Modifier.weight(0.65f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = forecastStr, onValueChange = { forecastStr = it }, label = { Text("Forecast") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = prevStr, onValueChange = { prevStr = it }, label = { Text("Previous") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = revPrevStr, onValueChange = { revPrevStr = it }, label = { Text("Revised Prev (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = stdStr, onValueChange = { stdStr = it }, label = { Text("Hist StdDev (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Button(
                                    onClick = {
                                        val act = actualStr.toDoubleOrNull() ?: 0.0
                                        val fc = forecastStr.toDoubleOrNull() ?: 0.0
                                        val pr = prevStr.toDoubleOrNull() ?: 0.0
                                        surpriseResult = EconomicSurpriseEngine.compute(
                                            EconomicSurpriseInput(
                                                indicator = indicatorName.ifBlank { "Indicator" },
                                                unit = unitStr.ifBlank { "units" },
                                                actual = act,
                                                forecast = fc,
                                                previous = pr,
                                                revisedPrevious = revPrevStr.toDoubleOrNull(),
                                                historicalSurpriseStdDev = stdStr.toDoubleOrNull()
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("surprise_compute_button")
                                ) { Text("Compute Economic Surprise") }
                            }
                        }
                    }
                    surpriseResult?.let { res ->
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(res.classification, if (res.surpriseDelta >= 0) BullishGreen else BearishRed)
                                    Text("Surprise (Actual − Forecast): ${String.format("%+.3f", res.surpriseDelta)} ${res.unit}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Change vs Effective Previous: ${String.format("%+.3f", res.vsPreviousDelta)} ${res.unit}", style = MaterialTheme.typography.bodySmall)
                                    res.revisionDelta?.let { Text("Prior Revision Delta: ${String.format("%+.3f", it)} ${res.unit}", style = MaterialTheme.typography.bodySmall, color = AmberWarning) }
                                    res.standardizedZScore?.let { Text("Standardized Z-Score: ${String.format("%+.2f", it)} σ", style = MaterialTheme.typography.bodySmall, color = InfoTeal) }
                                    Text(res.disclosure, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                2 -> items(GlobalIntelligenceCatalog.centralBanks, key = { it.code }) { bank ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(bank.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusBadge(bank.currency, InfoTeal)
                            }
                            Text("Mandate: ${bank.mandate}", style = MaterialTheme.typography.bodySmall)
                            Text("Schedule: ${bank.meetingCadence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Instruments: ${bank.keyInstruments}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Key Watch Points: ${bank.watchPoints}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Official Source: ${bank.primarySourceUrl} (live rate changes require official/licensed feed)", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                            TextButton(onClick = {
                                onAskAi("Summarize the analytical framework for tracking ${bank.name} (${bank.currency}): reaction function, key inflation/wage gauges, and cross-asset transmission.")
                            }) { Text("Research Policy Framework") }
                        }
                    }
                }

                3 -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Global Financial Intelligence Graph: shared entity model linking banks, macro releases, yields, FX, commodities & crypto. Correlation notes do NOT imply fixed causation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(GlobalIntelligenceCatalog.graphNodes, key = { it.id }) { node ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${node.label} (${node.nodeType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusBadge(node.verificationState.label.uppercase(), InfoTeal)
                                }
                                Text(node.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Text("Directed Channels & Caveats", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(GlobalIntelligenceCatalog.graphEdges) { edge ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${edge.fromId.uppercase()}  →  ${edge.toId.uppercase()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                StatusBadge(edge.relationship, AmberWarning)
                                Text(edge.caveat, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                4 -> {
                    items(GlobalIntelligenceCatalog.valuationFrameworks) { (title, metrics, guide) ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Metrics: $metrics", style = MaterialTheme.typography.labelSmall, color = InfoTeal)
                                Text(guide, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Text("Market Microstructure Research", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(GlobalIntelligenceCatalog.microstructureConcepts) { (title, body) ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Text("Global Financial Event Timeline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    items(GlobalIntelligenceCatalog.eventTimeline) { (era, title, detail) ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusBadge(era, BullishGreen)
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                5 -> items(MacroReferenceCatalog.newsIntelligenceFrameworks, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(item.status, InfoTeal)
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${item.source} · ${item.publishedLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(item.summary, style = MaterialTheme.typography.bodySmall)
                            Text("Markets Affected: ${item.marketsAffected.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            TextButton(onClick = {
                                onAskAi("Apply the '${item.title}' framework to evaluate how confirmed vs preliminary news affects ${item.marketsAffected.joinToString(", ")}.")
                            }) { Text("Run Research Prompt") }
                        }
                    }
                }

                else -> items(MacroReferenceCatalog.caseStudies, key = { it.id }) { cs ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(cs.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusBadge(cs.period, BullishGreen)
                            }
                            Text("Assets: ${cs.assetClasses}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(cs.triggerSummary, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(2.dp))
                            Text("Key Timeline:", style = MaterialTheme.typography.labelLarge)
                            cs.timeline.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Market Impact: ${cs.marketImpact}", style = MaterialTheme.typography.bodySmall)
                            Text("Quantitative Lesson: ${cs.quantitativeLesson}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Sources: ${cs.sources}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = {
                                onAskAi("Deep-dive into the historical case study '${cs.title}' (${cs.period}): causal chain, cross-asset correlations, liquidity breakdown, and lessons for risk management.")
                            }) { Text("Study with AI") }
                        }
                    }
                }
            }
        }
    }
}
