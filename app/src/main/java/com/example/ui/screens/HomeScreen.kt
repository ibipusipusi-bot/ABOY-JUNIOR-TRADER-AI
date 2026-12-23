package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.content.AcademyCurriculum
import com.example.data.content.MacroReferenceCatalog
import com.example.data.model.ChapterProgress
import com.example.data.model.MarketInstrument
import com.example.data.model.ResearchReport
import com.example.data.model.WatchlistItem
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.ScenarioConclusionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.formatSmartPrice

@Composable
fun HomeScreen(
    displayName: String,
    markets: List<MarketInstrument>,
    isRefreshing: Boolean,
    syncStatus: String,
    watchlist: List<WatchlistItem>,
    progressList: List<ChapterProgress>,
    recentReports: List<ResearchReport>,
    onRefreshMarkets: () -> Unit,
    onOpenMarkets: () -> Unit,
    onOpenInstrument: (MarketInstrument) -> Unit,
    onOpenAssistantCommand: (title: String, prompt: String) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenMacroCalendar: (initialTab: Int) -> Unit,
    onOpenQuantLab: () -> Unit,
    onOpenAcademy: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSetupGenerator: () -> Unit = {},
    onOpenSetupReview: () -> Unit = {},
    onOpenKnowledgeLibrary: () -> Unit = {},
    onOpenResearchJournal: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSystemHealth: () -> Unit = {}
) {
    val pulseInstruments = markets.filter {
        it.symbol in listOf("EUR/USD", "GBP/USD", "USD/JPY", "BTC/USD", "ETH/USD", "SOL/USD")
    }
    val completedCount = progressList.count { it.completed }
    val totalChapters = AcademyCurriculum.totalChapters
    val completionRatio = if (totalChapters > 0) completedCount.toFloat() / totalChapters else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.hero_market_banner_1797970336969),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianBg.copy(alpha = 0.25f),
                                    ObsidianBg.copy(alpha = 0.72f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = "ABOY JUNIOR TRADER AI",
                            color = MaterialTheme.colorScheme.primary,
                            icon = Icons.Rounded.AutoAwesome
                        )
                        IconButton(
                            onClick = onRefreshMarkets,
                            modifier = Modifier.testTag("home_refresh_markets_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = "Refresh market quotes",
                                    tint = Color(0xFFF7F9FC)
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = "Welcome back, ${displayName.substringBefore(" ")}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFF7F9FC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = syncStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFA7B5AE),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Quick Tools Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader("Setup & Verification Suite", "Strict 7-TF generator, flexible review, ACL library")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Setup Gen", "Strict 7/7 TFs", Icons.Rounded.ViewQuilt, Modifier.weight(1f), "tile_setup_gen", onOpenSetupGenerator)
                    QuickTile("Setup Review", "Modes A/B/C", Icons.Rounded.FactCheck, Modifier.weight(1f), "tile_setup_review", onOpenSetupReview)
                    QuickTile("Library", "Per-Doc ACLs", Icons.Rounded.LibraryBooks, Modifier.weight(1f), "tile_library", onOpenKnowledgeLibrary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Journal", "Replay & Lab", Icons.Rounded.EditNote, Modifier.weight(1f), "tile_journal", onOpenResearchJournal)
                    QuickTile("Alerts", "Alert Centre", Icons.Rounded.Notifications, Modifier.weight(1f), "tile_alerts", onOpenNotifications)
                    QuickTile("Health", "Gates & Feeds", Icons.Rounded.MonitorHeart, Modifier.weight(1f), "tile_health", onOpenSystemHealth)
                }
                SectionHeader("Intelligence Workbench", "AI vision, macro data, quant tools & reports")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Scan & OCR", "Charts & PDFs", Icons.Rounded.DocumentScanner, Modifier.weight(1f), "tile_scanner", onOpenScanner)
                    QuickTile("Quant Lab", "19 Calculators", Icons.Rounded.Calculate, Modifier.weight(1f), "tile_quant", onOpenQuantLab)
                    QuickTile("Reports", "PDF & Bundles", Icons.Rounded.Description, Modifier.weight(1f), "tile_reports", onOpenReports)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Global Intel", "Banks & Macro", Icons.Rounded.CalendarMonth, Modifier.weight(1f), "tile_calendar") { onOpenMacroCalendar(0) }
                    QuickTile("Surprise Lab", "Actual vs Fcst", Icons.Rounded.Newspaper, Modifier.weight(1f), "tile_news") { onOpenMacroCalendar(1) }
                    QuickTile("Case Studies", "11 Crises", Icons.Rounded.HistoryEdu, Modifier.weight(1f), "tile_cases") { onOpenMacroCalendar(6) }
                }
            }
        }

        // Market Pulse Horizontal Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = "Public Market Pulse",
                        subtitle = "Verified ECB FX & CoinGecko spot feeds",
                        actionLabel = "All Markets",
                        onAction = onOpenMarkets
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pulseInstruments, key = { it.symbol }) { inst ->
                        PulseCard(inst) { onOpenInstrument(inst) }
                    }
                }
            }
        }

        // Command Shortcuts
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader("Research Commands", "Triggers live Gemini analytical workflows")
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MacroReferenceCatalog.researchCommands) { (title, prompt) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable { onOpenAssistantCommand(title, prompt) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("cmd_${title.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // Academy Progress Card
        item {
            GlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .testTag("home_academy_card"),
                onClick = onOpenAcademy
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column {
                                Text("Trading Academy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("18 Volumes · $totalChapters Chapters", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = "$completedCount / $totalChapters",
                            style = MonoPriceMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { completionRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // Recent Reports
        if (recentReports.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Recent Research Reports",
                        actionLabel = "View All",
                        onAction = onOpenReports
                    )
                    recentReports.take(2).forEach { report ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenReports) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        report.symbol,
                                        style = MonoPriceMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    ScenarioConclusionBadge(report.conclusion)
                                }
                                Text(
                                    report.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    report.executiveSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Watchlist Preview
        if (watchlist.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader("Your Watchlist", "${watchlist.size} tracked instruments", "Manage", onOpenMarkets)
                    watchlist.take(4).forEach { item ->
                        val inst = markets.firstOrNull { it.docKey == item.id }
                        if (inst != null) {
                            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenInstrument(inst) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inst.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(inst.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Text(
                                        text = inst.price?.let { formatSmartPrice(it, inst.symbol) } ?: "Ref Only",
                                        style = MonoPriceMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                DisclaimerBanner()
            }
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.testTag(tag),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PulseCard(
    inst: MarketInstrument,
    onClick: () -> Unit
) {
    val pct = inst.changePercent24h
    val isPos = (pct ?: 0.0) >= 0.0
    val chgColor = if (pct == null) InfoTeal else if (isPos) BullishGreen else BearishRed

    GlassCard(
        modifier = Modifier
            .width(156.dp)
            .testTag("pulse_${inst.docKey}"),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(inst.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = pct?.let { String.format("%+.2f%%", it) } ?: "REF",
                    style = MaterialTheme.typography.labelSmall,
                    color = chgColor
                )
            }
            Text(
                text = inst.price?.let { formatSmartPrice(it, inst.symbol) } ?: "—",
                style = MonoPriceMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            SparklineChart(
                points = inst.historicalPoints,
                isPositive = isPos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )
            Text(
                text = inst.delayInfo.ifBlank { inst.marketStatus },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
