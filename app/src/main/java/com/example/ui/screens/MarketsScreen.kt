package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.DataAvailability
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import com.example.data.model.WatchlistItem
import com.example.ui.components.BrandDotHeader
import com.example.ui.components.GlassCard
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BearishRed
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.viewmodel.formatSmartPrice

@Composable
fun MarketsScreen(
    markets: List<MarketInstrument>,
    watchlist: List<WatchlistItem>,
    isRefreshing: Boolean,
    syncStatus: String,
    onRefresh: () -> Unit,
    onToggleWatchlist: (MarketInstrument) -> Unit,
    onSelectInstrument: (MarketInstrument) -> Unit,
    onCompareWithAi: (MarketInstrument, MarketInstrument) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var compareMode by remember { mutableStateOf(false) }
    var compareSelection by remember { mutableStateOf<List<MarketInstrument>>(emptyList()) }
    var showCompareDialog by remember { mutableStateOf(false) }

    val watchlistIds = remember(watchlist) { watchlist.map { it.id }.toSet() }

    val filters = remember {
        listOf("ALL" to "All (${markets.size})", "WATCHLIST" to "Watchlist") +
            MarketCategory.entries.map { it.name to it.label }
    }

    val filtered = remember(markets, searchQuery, selectedFilter, watchlistIds) {
        markets.filter { inst ->
            val matchesCat = when (selectedFilter) {
                "ALL" -> true
                "WATCHLIST" -> inst.docKey in watchlistIds
                else -> inst.category.name == selectedFilter
            }
            val q = searchQuery.trim().lowercase()
            val matchesQ = q.isEmpty() ||
                inst.symbol.lowercase().contains(q) ||
                inst.name.lowercase().contains(q) ||
                inst.category.label.lowercase().contains(q)
            matchesCat && matchesQ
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
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandDotHeader("Global Markets", "${markets.size} instruments · FX, Metals, Energy, Indices, Crypto")
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        compareMode = !compareMode
                        compareSelection = emptyList()
                    },
                    modifier = Modifier.testTag("markets_compare_button")
                ) {
                    Icon(
                        Icons.Rounded.CompareArrows,
                        contentDescription = "Compare two assets",
                        tint = if (compareMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("markets_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh quotes")
                    }
                }
            }
        }

        Text(
            text = syncStatus,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
            maxLines = 2
        )

        if (compareMode) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Compare mode: selected ${compareSelection.size}/2 instruments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (compareSelection.size == 2) {
                    TextButton(onClick = { showCompareDialog = true }) {
                        Text("Compare")
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search symbol or name (EUR/USD, Gold, SPX, BTC)…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("markets_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters, key = { it.first }) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("filter_$key")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.symbol }) { inst ->
                val isSaved = inst.docKey in watchlistIds
                val isSelectedForCompare = compareSelection.any { it.symbol == inst.symbol }
                MarketRowCard(
                    inst = inst,
                    isSaved = isSaved,
                    isHighlighted = isSelectedForCompare,
                    onClick = {
                        if (compareMode) {
                            compareSelection = when {
                                isSelectedForCompare -> compareSelection.filterNot { it.symbol == inst.symbol }
                                compareSelection.size < 2 -> compareSelection + inst
                                else -> listOf(compareSelection.last(), inst)
                            }
                        } else {
                            onSelectInstrument(inst)
                        }
                    },
                    onToggleWatchlist = { onToggleWatchlist(inst) }
                )
            }
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (selectedFilter == "WATCHLIST") "No watchlisted instruments yet. Tap the bookmark icon on any market."
                            else "No instruments match \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCompareDialog && compareSelection.size == 2) {
        val a = compareSelection[0]
        val b = compareSelection[1]
        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            title = { Text("${a.symbol} vs ${b.symbol}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompareSummaryRow(a)
                    CompareSummaryRow(b)
                    Text(
                        "Send this pair to the AI Assistant for macro correlation, relative volatility, and intermarket driver analysis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showCompareDialog = false
                    compareMode = false
                    onCompareWithAi(a, b)
                }) {
                    Text("Analyze with AI")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompareDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CompareSummaryRow(inst: MarketInstrument) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(inst.symbol, fontWeight = FontWeight.Bold)
            Text(inst.provider, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            inst.price?.let { formatSmartPrice(it, inst.symbol) } ?: "No Live Feed",
            style = MonoPriceMedium
        )
    }
}

@Composable
private fun MarketRowCard(
    inst: MarketInstrument,
    isSaved: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    onToggleWatchlist: () -> Unit
) {
    val pct = inst.changePercent24h
    val isPos = (pct ?: 0.0) >= 0.0
    val badgeColor = when (inst.availability) {
        DataAvailability.LIVE_PUBLIC -> BullishGreen
        DataAvailability.DELAYED_PUBLIC -> InfoTeal
        DataAvailability.REQUIRES_LICENSED_FEED -> AmberWarning
    }
    val badgeText = when (inst.availability) {
        DataAvailability.LIVE_PUBLIC -> "PUBLIC SPOT"
        DataAvailability.DELAYED_PUBLIC -> "ECB REF"
        DataAvailability.REQUIRES_LICENSED_FEED -> "LICENSED REQ."
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("market_row_${inst.docKey}"),
        borderColor = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        inst.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(badgeText, badgeColor)
                }
                Text(
                    inst.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${inst.provider}${if (inst.timestampUtc.isNotBlank()) " · ${inst.timestampUtc}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (inst.historicalPoints.size >= 2) {
                SparklineChart(
                    points = inst.historicalPoints,
                    isPositive = isPos,
                    modifier = Modifier
                        .width(56.dp)
                        .height(30.dp)
                        .padding(horizontal = 4.dp)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = inst.price?.let { formatSmartPrice(it, inst.symbol) } ?: "—",
                    style = MonoPriceMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (pct != null) {
                    Text(
                        text = String.format("%+.2f%%", pct),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPos) BullishGreen else BearishRed
                    )
                } else {
                    Text(
                        text = inst.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onToggleWatchlist,
                modifier = Modifier.testTag("bookmark_${inst.docKey}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Remove from watchlist" else "Add to watchlist",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
