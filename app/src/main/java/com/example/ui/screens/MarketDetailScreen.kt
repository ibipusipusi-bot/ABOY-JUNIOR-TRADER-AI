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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MarketInstrument
import com.example.data.model.ScenarioAnalysisResult
import com.example.data.model.UiState
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.ScenarioConclusionBadge
import com.example.ui.components.SparklineChart
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.viewmodel.formatSmartPrice

@Composable
fun MarketDetailScreen(
    instrument: MarketInstrument,
    isWatchlisted: Boolean,
    scenarioState: UiState<ScenarioAnalysisResult>,
    onBack: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onGenerateScenario: (reportType: String) -> Unit,
    onSaveReport: (ScenarioAnalysisResult, String) -> Unit,
    onAskAi: (String) -> Unit
) {
    BackHandler { onBack() }

    val timeframes = listOf("D1", "H4", "H1", "M30", "M15", "M5", "M1")
    var selectedTf by remember { mutableStateOf("H4") }
    var selectedReportType by remember { mutableStateOf("ASSET") }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(instrument.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(instrument.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleWatchlist, modifier = Modifier.testTag("detail_watchlist_button")) {
                Icon(
                    if (isWatchlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Toggle watchlist",
                    tint = if (isWatchlisted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Price & Provider Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = instrument.price?.let { formatSmartPrice(it, instrument.symbol) } ?: "No Live Quote",
                                    style = MonoPriceLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                instrument.changePercent24h?.let { pct ->
                                    Text(
                                        text = String.format("%+.2f%% (Recent)", pct),
                                        style = MonoPriceMedium,
                                        color = if (pct >= 0) BullishGreen else BearishRed
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(instrument.marketStatus, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(instrument.delayInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (instrument.historicalPoints.size >= 2) {
                            SparklineChart(
                                points = instrument.historicalPoints,
                                isPositive = (instrument.changePercent24h ?: 0.0) >= 0.0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Intraday OHLC candles require a licensed market-data provider. No synthetic candles are displayed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Provider: ${instrument.provider}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (instrument.timestampUtc.isNotBlank()) {
                                Text(instrument.timestampUtc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (instrument.high24h != null && instrument.low24h != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("24h Low: ${formatSmartPrice(instrument.low24h, instrument.symbol)}", style = MaterialTheme.typography.labelSmall)
                                Text("24h High: ${formatSmartPrice(instrument.high24h, instrument.symbol)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(instrument.summaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Multi-Timeframe Evidence Framework
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Multi-Timeframe Research Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(timeframes) { tf ->
                                FilterChip(
                                    selected = selectedTf == tf,
                                    onClick = { selectedTf = tf },
                                    label = { Text(tf) }
                                )
                            }
                        }
                        val tfNote = when (selectedTf) {
                            "D1" -> "Daily (D1): Governs macro trend direction, sovereign yield alignment, and major structural support/resistance."
                            "H4" -> "4-Hour (H4): Captures swing cycles, multi-day Break of Structure, and session accumulation/distribution."
                            "H1" -> "1-Hour (H1): Monitors London/NY reaction to economic prints and whether lower-TF moves agree with H4."
                            "M30" -> "30-Min (M30): Tracks intraday momentum balance and volatility expansion around session opens."
                            "M15" -> "15-Min (M15): Observes short-term displacement and liquidity sweeps — higher noise and false-break risk."
                            "M5" -> "5-Min (M5): Micro-structure view; frequently contradicts D1/H4 during news releases and spread widening."
                            else -> "1-Min (M1): Extremely noisy; candle data is unavailable without a licensed low-latency tick feed."
                        }
                        Text(tfNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Note: Higher/lower timeframe candles are not fabricated when live intraday OHLC feeds are disconnected.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Mandatory Scenario Engine Trigger
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Mandatory Market Scenario Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Generates all 15 required scenario evaluations (Bullish, Bearish, HTF/LTF, Fundamentals, Technicals, Event Risks, Volatility, Missing Data, Confirmation & Invalidation) via Gemini AI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ASSET", "DAILY", "WEEKLY", "EVENT")) { rt ->
                                FilterChip(
                                    selected = selectedReportType == rt,
                                    onClick = { selectedReportType = rt },
                                    label = { Text(rt) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onGenerateScenario(selectedReportType) },
                                enabled = scenarioState !is UiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_scenario_button")
                            ) {
                                if (scenarioState is UiState.Loading) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Analyzing…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Run Scenario")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onAskAi("Discuss ${instrument.symbol} (${instrument.name}) across D1, H4, and macro fundamentals. Explain both bullish and bearish possibilities without inventing missing candles.")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("ask_ai_instrument_button")
                            ) {
                                Text("Ask AI")
                            }
                        }
                    }
                }
            }

            // Scenario Result Render
            when (scenarioState) {
                is UiState.Error -> {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = BearishRed.copy(alpha = 0.5f)
                        ) {
                            Text("Scenario analysis failed: ${scenarioState.message}", color = BearishRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is UiState.Success -> {
                    val res = scenarioState.data
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ScenarioConclusionBadge(res.conclusion)
                                    OutlinedButton(
                                        onClick = { onSaveReport(res, selectedReportType) },
                                        modifier = Modifier.testTag("save_scenario_report_button")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Report")
                                    }
                                }
                                Text(res.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                                ScenarioBlock("1. Bullish Scenario", res.bullishScenario, BullishGreen)
                                ScenarioBlock("2. Bearish Scenario", res.bearishScenario, BearishRed)
                                ScenarioBlock("3. Relative Evidence Strength", res.relativeStrength)
                                ScenarioBlock("4. Higher-Timeframe Conditions (D1 / H4)", res.higherTimeframe)
                                ScenarioBlock("5. Lower-Timeframe Evidence (H1–M1)", res.lowerTimeframe)
                                ScenarioBlock("6. Fundamental Influences", res.fundamentalDrivers)
                                ScenarioBlock("7. Technical Influences & Limitations", res.technicalDrivers)
                                ScenarioBlock("8. News & Economic-Event Risks", res.newsAndEventRisks)
                                ScenarioBlock("9. Volatility Assessment", res.volatilityAssessment)
                                ScenarioBlock("10. Missing Information", res.missingInformation)
                                ScenarioBlock("11. Confirmation Conditions", res.confirmationConditions)
                                ScenarioBlock("12. Invalidation Conditions", res.invalidationConditions)
                                ScenarioBlock("13. Research Tips", res.researchTips)
                                Text(
                                    "Timestamp: ${res.dataTimestamp} · Sources: ${res.sources}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                else -> {}
            }

            item { DisclaimerBanner() }
        }
    }
}

@Composable
private fun ScenarioBlock(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
        Text(body.ifBlank { "No additional data provided." }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
    }
}
