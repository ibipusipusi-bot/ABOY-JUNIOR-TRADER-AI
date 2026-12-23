package com.example.util

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

object QuantMath {

    fun parseSeries(raw: String): List<Double> =
        raw.split(Regex("[,;\\s]+"))
            .mapNotNull { it.trim().toDoubleOrNull() }

    fun percentChange(oldVal: Double, newVal: Double): Double? =
        if (oldVal == 0.0) null else ((newVal - oldVal) / oldVal) * 100.0

    fun logReturn(oldVal: Double, newVal: Double): Double? =
        if (oldVal <= 0.0 || newVal <= 0.0) null else ln(newVal / oldVal) * 100.0

    fun compoundFutureValue(principal: Double, annualRatePct: Double, years: Double, compPerYear: Int): Double {
        val n = compPerYear.coerceAtLeast(1)
        val r = annualRatePct / 100.0
        return principal * (1.0 + r / n).pow(n * years)
    }

    fun presentValue(futureVal: Double, annualRatePct: Double, years: Double): Double {
        val r = annualRatePct / 100.0
        return futureVal / (1.0 + r).pow(years)
    }

    fun discountFactor(annualRatePct: Double, years: Double): Double =
        1.0 / (1.0 + annualRatePct / 100.0).pow(years)

    fun pipValueConcept(lotUnits: Double, pipSize: Double, quoteToAccountRate: Double): Double =
        lotUnits * pipSize * quoteToAccountRate

    fun mean(values: List<Double>): Double =
        if (values.isEmpty()) 0.0 else values.average()

    fun variance(values: List<Double>, sample: Boolean = true): Double {
        if (values.size < if (sample) 2 else 1) return 0.0
        val m = mean(values)
        val denom = if (sample) values.size - 1 else values.size
        return values.sumOf { (it - m).pow(2) } / denom
    }

    fun stdDev(values: List<Double>, sample: Boolean = true): Double =
        sqrt(variance(values, sample))

    fun annualizedVolatility(periodicReturnsPct: List<Double>, periodsPerYear: Double = 252.0): Double =
        stdDev(periodicReturnsPct) * sqrt(periodsPerYear)

    fun covariance(x: List<Double>, y: List<Double>): Double? {
        val n = minOf(x.size, y.size)
        if (n < 2) return null
        val xs = x.take(n)
        val ys = y.take(n)
        val mx = mean(xs)
        val my = mean(ys)
        return (0 until n).sumOf { (xs[it] - mx) * (ys[it] - my) } / (n - 1)
    }

    fun correlation(x: List<Double>, y: List<Double>): Double? {
        val n = minOf(x.size, y.size)
        if (n < 2) return null
        val xs = x.take(n)
        val ys = y.take(n)
        val cov = covariance(xs, ys) ?: return null
        val sx = stdDev(xs)
        val sy = stdDev(ys)
        if (sx == 0.0 || sy == 0.0) return null
        return (cov / (sx * sy)).coerceIn(-1.0, 1.0)
    }

    data class RegressionResult(val slope: Double, val intercept: Double, val rSquared: Double)

    fun linearRegression(x: List<Double>, y: List<Double>): RegressionResult? {
        val n = minOf(x.size, y.size)
        if (n < 2) return null
        val xs = x.take(n)
        val ys = y.take(n)
        val vx = variance(xs)
        if (vx == 0.0) return null
        val cov = covariance(xs, ys) ?: return null
        val slope = cov / vx
        val intercept = mean(ys) - slope * mean(xs)
        val corr = correlation(xs, ys) ?: 0.0
        return RegressionResult(slope, intercept, corr * corr)
    }

    data class BondMetrics(
        val price: Double,
        val macaulayDuration: Double,
        val modifiedDuration: Double,
        val convexity: Double
    )

    fun bondAnalysis(face: Double, couponRatePct: Double, ytmPct: Double, years: Int, freq: Int = 2): BondMetrics? {
        if (years <= 0 || freq <= 0 || face <= 0) return null
        val periods = years * freq
        val c = face * (couponRatePct / 100.0) / freq
        val y = (ytmPct / 100.0) / freq
        if (1.0 + y <= 0.0) return null

        var price = 0.0
        var weightedTime = 0.0
        var convexitySum = 0.0
        for (t in 1..periods) {
            val cf = if (t == periods) c + face else c
            val df = (1.0 + y).pow(t)
            val pv = cf / df
            price += pv
            weightedTime += (t.toDouble() / freq) * pv
            convexitySum += cf * t * (t + 1) / (1.0 + y).pow(t + 2)
        }
        if (price == 0.0) return null
        val macDur = weightedTime / price
        val modDur = macDur / (1.0 + y)
        val conv = convexitySum / (price * freq * freq)
        return BondMetrics(price, macDur, modDur, conv)
    }

    data class DrawdownResult(val maxDrawdownPct: Double, val peak: Double, val trough: Double, val recoveryNeededPct: Double)

    fun maxDrawdown(equityCurve: List<Double>): DrawdownResult? {
        if (equityCurve.size < 2) return null
        var peak = equityCurve.first()
        var bestPeak = peak
        var bestTrough = peak
        var maxDd = 0.0
        for (v in equityCurve) {
            if (v > peak) peak = v
            if (peak > 0.0) {
                val dd = ((peak - v) / peak) * 100.0
                if (dd > maxDd) {
                    maxDd = dd
                    bestPeak = peak
                    bestTrough = v
                }
            }
        }
        val recovery = if (maxDd >= 100.0) Double.POSITIVE_INFINITY else (100.0 / (1.0 - maxDd / 100.0)) - 100.0
        return DrawdownResult(maxDd, bestPeak, bestTrough, recovery)
    }

    // Abramowitz & Stegun formula 7.1.26 (max error < 1.5e-7)
    private fun erfApprox(x: Double): Double {
        val sign = if (x >= 0.0) 1.0 else -1.0
        val ax = abs(x)
        val t = 1.0 / (1.0 + 0.3275911 * ax)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-ax * ax)
        return sign * y
    }

    fun normalCdf(z: Double): Double = 0.5 * (1.0 + erfApprox(z / sqrt(2.0)))

    fun normalPdf(z: Double): Double = (1.0 / sqrt(2.0 * Math.PI)) * exp(-0.5 * z * z)

    fun expectedValue(winProbPct: Double, avgWin: Double, avgLoss: Double): Double {
        val p = (winProbPct / 100.0).coerceIn(0.0, 1.0)
        return p * avgWin - (1.0 - p) * abs(avgLoss)
    }

    fun backtestSummary(tradeReturnsPct: List<Double>, costBpsPerTrade: Double): Map<String, String> {
        if (tradeReturnsPct.isEmpty()) return mapOf("Error" to "Provide at least 1 return value.")
        val costPct = costBpsPerTrade / 100.0
        val net = tradeReturnsPct.map { it - costPct }
        var equity = 100.0
        val curve = mutableListOf(equity)
        net.forEach { r ->
            equity *= (1.0 + r / 100.0)
            curve.add(equity)
        }
        val dd = maxDrawdown(curve)
        val wins = net.count { it > 0 }
        val winRate = (wins.toDouble() / net.size) * 100.0
        val meanR = mean(net)
        val sdR = stdDev(net)
        val sharpeProxy = if (sdR > 0.0) (meanR / sdR) * sqrt(net.size.toDouble()) else 0.0
        return linkedMapOf(
            "Trades Analyzed" to "${net.size}",
            "Net Win Rate" to String.format("%.1f%%", winRate),
            "Mean Net Return / Trade" to String.format("%.2f%%", meanR),
            "Total Ending Equity (Base 100)" to String.format("%.2f", equity),
            "Max Drawdown" to String.format("%.2f%%", dd?.maxDrawdownPct ?: 0.0),
            "Recovery Required" to String.format("%.2f%%", dd?.recoveryNeededPct ?: 0.0),
            "Return / StdDev (Sample)" to String.format("%.2f", sharpeProxy),
            "Cost Assumption Applied" to String.format("%.1f bps / trade", costBpsPerTrade)
        )
    }
}
