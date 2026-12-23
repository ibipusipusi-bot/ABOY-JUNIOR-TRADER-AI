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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.GlassCard
import com.example.ui.theme.MonoPriceMedium
import com.example.util.QuantMath

@Composable
fun QuantLabScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val tools = listOf(
        "Returns & %",
        "Compounding / PV",
        "FX & Pip Value",
        "Volatility & Stats",
        "Corr / Regression",
        "Bond Math",
        "Drawdown & Prob",
        "Backtest Audit"
    )
    var selectedTool by remember { mutableStateOf(tools.first()) }

    var inputA by remember(selectedTool) {
        mutableStateOf(
            when (selectedTool) {
                "Returns & %" -> "100"
                "Compounding / PV" -> "10000"
                "FX & Pip Value" -> "10000"
                "Volatility & Stats" -> "0.8, -0.4, 1.2, 0.3, -1.1, 0.9, 0.5, -0.2"
                "Corr / Regression" -> "1, 2, 3, 4, 5, 6"
                "Bond Math" -> "1000"
                "Drawdown & Prob" -> "100, 108, 103, 94, 88, 99, 112"
                else -> "1.5, -0.8, 2.1, -1.0, 0.9, -0.6, 1.8"
            }
        )
    }
    var inputB by remember(selectedTool) {
        mutableStateOf(
            when (selectedTool) {
                "Returns & %" -> "112.5"
                "Compounding / PV" -> "8.0"
                "FX & Pip Value" -> "0.0001"
                "Corr / Regression" -> "1.2, 2.1, 2.9, 4.3, 5.2, 5.9"
                "Bond Math" -> "4.5"
                "Drawdown & Prob" -> "1.5"
                else -> "3.0"
            }
        )
    }
    var inputC by remember(selectedTool) {
        mutableStateOf(
            when (selectedTool) {
                "Compounding / PV" -> "10"
                "FX & Pip Value" -> "1.0"
                "Bond Math" -> "5.2"
                "Drawdown & Prob" -> "55"
                else -> "4"
            }
        )
    }
    var inputD by remember(selectedTool) {
        mutableStateOf(if (selectedTool == "Bond Math") "10" else "2")
    }
    var results by remember(selectedTool) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    fun compute() {
        results = when (selectedTool) {
            "Returns & %" -> {
                val oldV = inputA.toDoubleOrNull() ?: 0.0
                val newV = inputB.toDoubleOrNull() ?: 0.0
                val pct = QuantMath.percentChange(oldV, newV)
                val logR = QuantMath.logReturn(oldV, newV)
                listOf(
                    "Absolute Change" to String.format("%+.4f", newV - oldV),
                    "Simple Return (%)" to (pct?.let { String.format("%+.3f%%", it) } ?: "N/A"),
                    "Log Return (%)" to (logR?.let { String.format("%+.3f%%", it) } ?: "N/A")
                )
            }
            "Compounding / PV" -> {
                val p = inputA.toDoubleOrNull() ?: 0.0
                val r = inputB.toDoubleOrNull() ?: 0.0
                val y = inputC.toDoubleOrNull() ?: 1.0
                val n = inputD.toIntOrNull() ?: 1
                val fv = QuantMath.compoundFutureValue(p, r, y, n)
                val pv = QuantMath.presentValue(p, r, y)
                val df = QuantMath.discountFactor(r, y)
                listOf(
                    "Future Value (Compounded)" to String.format("%,.2f", fv),
                    "Total Growth" to String.format("%+,.2f", fv - p),
                    "Present Value (of $p)" to String.format("%,.2f", pv),
                    "Discount Factor" to String.format("%.5f", df)
                )
            }
            "FX & Pip Value" -> {
                val units = inputA.toDoubleOrNull() ?: 0.0
                val pipSize = inputB.toDoubleOrNull() ?: 0.0001
                val quoteRate = inputC.toDoubleOrNull() ?: 1.0
                val pv = QuantMath.pipValueConcept(units, pipSize, quoteRate)
                listOf(
                    "Estimated Pip Value" to String.format("%.4f (Account Currency)", pv),
                    "Converted Notional" to String.format("%,.2f", units * quoteRate),
                    "10-Pip Move Value" to String.format("%.2f", pv * 10.0)
                )
            }
            "Volatility & Stats" -> {
                val s = QuantMath.parseSeries(inputA)
                listOf(
                    "Count (N)" to "${s.size}",
                    "Mean" to String.format("%.4f", QuantMath.mean(s)),
                    "Sample Std Dev (σ)" to String.format("%.4f", QuantMath.stdDev(s)),
                    "Variance (σ²)" to String.format("%.4f", QuantMath.variance(s)),
                    "Annualized Vol (×√252)" to String.format("%.2f%%", QuantMath.annualizedVolatility(s, 252.0)),
                    "Crypto Ann. Vol (×√365)" to String.format("%.2f%%", QuantMath.annualizedVolatility(s, 365.0))
                )
            }
            "Corr / Regression" -> {
                val x = QuantMath.parseSeries(inputA)
                val y = QuantMath.parseSeries(inputB)
                val cov = QuantMath.covariance(x, y)
                val corr = QuantMath.correlation(x, y)
                val reg = QuantMath.linearRegression(x, y)
                listOf(
                    "Covariance" to (cov?.let { String.format("%.4f", it) } ?: "Need ≥2 pairs"),
                    "Pearson Correlation (ρ)" to (corr?.let { String.format("%+.4f", it) } ?: "N/A"),
                    "Regression Slope (β)" to (reg?.let { String.format("%.4f", it.slope) } ?: "N/A"),
                    "Intercept (α)" to (reg?.let { String.format("%.4f", it.intercept) } ?: "N/A"),
                    "R² Goodness of Fit" to (reg?.let { String.format("%.4f", it.rSquared) } ?: "N/A")
                )
            }
            "Bond Math" -> {
                val face = inputA.toDoubleOrNull() ?: 1000.0
                val coupon = inputB.toDoubleOrNull() ?: 4.0
                val ytm = inputC.toDoubleOrNull() ?: 5.0
                val yrs = inputD.toIntOrNull() ?: 10
                val m = QuantMath.bondAnalysis(face, coupon, ytm, yrs, 2)
                if (m == null) listOf("Error" to "Check positive years and face value.")
                else listOf(
                    "Estimated Dirty/Clean Price" to String.format("%,.2f", m.price),
                    "Macaulay Duration" to String.format("%.3f years", m.macaulayDuration),
                    "Modified Duration" to String.format("%.3f%% per 100bps", m.modifiedDuration),
                    "Convexity" to String.format("%.3f", m.convexity)
                )
            }
            "Drawdown & Prob" -> {
                val curve = QuantMath.parseSeries(inputA)
                val dd = QuantMath.maxDrawdown(curve)
                val z = inputB.toDoubleOrNull() ?: 0.0
                val winP = inputC.toDoubleOrNull() ?: 50.0
                val ev = QuantMath.expectedValue(winP, 2.0, 1.0)
                listOf(
                    "Max Drawdown" to (dd?.let { String.format("%.2f%% (%.2f → %.2f)", it.maxDrawdownPct, it.peak, it.trough) } ?: "Need ≥2 points"),
                    "Recovery Required" to (dd?.let { String.format("%.2f%%", it.recoveryNeededPct) } ?: "N/A"),
                    "Normal CDF Φ(z=$z)" to String.format("%.4f (%.2f%%)", QuantMath.normalCdf(z), QuantMath.normalCdf(z) * 100),
                    "EV (2R win / 1R loss @ $winP%)" to String.format("%+.3f R / trade", ev)
                )
            }
            else -> {
                val trades = QuantMath.parseSeries(inputA)
                val costBps = inputB.toDoubleOrNull() ?: 2.0
                QuantMath.backtestSummary(trades, costBps).toList()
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
                Text("Quantitative Research Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Educational calculators, distributions & backtest audit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tools) { t ->
                FilterChip(
                    selected = selectedTool == t,
                    onClick = { selectedTool = t },
                    label = { Text(t) }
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedTool, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        OutlinedTextField(
                            value = inputA,
                            onValueChange = { inputA = it },
                            label = {
                                Text(
                                    when (selectedTool) {
                                        "Returns & %" -> "Starting Value (P₀)"
                                        "Compounding / PV" -> "Principal / Future Amount"
                                        "FX & Pip Value" -> "Position Units (e.g., 10000)"
                                        "Volatility & Stats" -> "Return Series % (comma-separated)"
                                        "Corr / Regression" -> "Series X (comma-separated)"
                                        "Bond Math" -> "Face Value"
                                        "Drawdown & Prob" -> "Equity Curve (comma-separated)"
                                        else -> "Trade Returns % (comma-separated)"
                                    }
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("quant_input_a")
                        )
                        if (selectedTool != "Volatility & Stats") {
                            OutlinedTextField(
                                value = inputB,
                                onValueChange = { inputB = it },
                                label = {
                                    Text(
                                        when (selectedTool) {
                                            "Returns & %" -> "Ending Value (P₁)"
                                            "Compounding / PV" -> "Annual Rate (%)"
                                            "FX & Pip Value" -> "Pip Size (0.0001 or 0.01)"
                                            "Corr / Regression" -> "Series Y (comma-separated)"
                                            "Bond Math" -> "Annual Coupon Rate (%)"
                                            "Drawdown & Prob" -> "Normal Z-Score"
                                            else -> "Transaction Cost (bps / trade)"
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (selectedTool in listOf("Compounding / PV", "FX & Pip Value", "Bond Math", "Drawdown & Prob")) {
                            OutlinedTextField(
                                value = inputC,
                                onValueChange = { inputC = it },
                                label = {
                                    Text(
                                        when (selectedTool) {
                                            "Compounding / PV" -> "Years (t)"
                                            "FX & Pip Value" -> "Quote-to-Account FX Rate"
                                            "Bond Math" -> "Yield to Maturity (%)"
                                            else -> "Win Probability (%) for EV"
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (selectedTool in listOf("Compounding / PV", "Bond Math")) {
                            OutlinedTextField(
                                value = inputD,
                                onValueChange = { inputD = it },
                                label = {
                                    Text(if (selectedTool == "Bond Math") "Years to Maturity" else "Compounding Periods / Year")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Button(
                            onClick = { compute() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("quant_calculate_button")
                        ) {
                            Text("Calculate")
                        }
                    }
                }
            }

            if (results.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Computed Output", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            results.forEach { (label, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    Text(value, style = MonoPriceMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTool == "Backtest Audit") {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Mandatory Research Warnings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("• Look-Ahead Bias: Ensure signals use only data actually published prior to decision time.", style = MaterialTheme.typography.bodySmall)
                            Text("• Overfitting: Optimizing rules repeatedly on one sample degrades out-of-sample performance.", style = MaterialTheme.typography.bodySmall)
                            Text("• Data Leakage: Keep validation/test periods strictly separated from feature scaling.", style = MaterialTheme.typography.bodySmall)
                            Text("• Transaction Costs: Spreads, swaps, financing, and slippage erode high-turnover strategies.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(4.dp)); DisclaimerBanner("All calculations run locally on-device for educational research purposes.") }
        }
    }
}
