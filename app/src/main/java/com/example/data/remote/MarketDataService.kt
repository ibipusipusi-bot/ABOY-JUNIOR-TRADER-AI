package com.example.data.remote

import android.util.Log
import com.example.data.model.DataAvailability
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "MarketDataService"

data class LiveMarketSnapshot(
    val fxRates: Map<String, Double>,
    val fxDate: String,
    val fxHistory: Map<String, List<Double>>,
    val cryptoQuotes: Map<String, CryptoQuote>,
    val fetchedAtUtc: String,
    val errorSummary: String? = null
)

data class CryptoQuote(
    val price: Double,
    val change24h: Double?,
    val changePercent24h: Double?,
    val high24h: Double?,
    val low24h: Double?,
    val volume24h: Double?,
    val sparkline: List<Double>
)

class MarketDataService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun utcNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    suspend fun fetchLiveQuotes(): LiveMarketSnapshot = withContext(Dispatchers.IO) {
        val fetchedAt = utcNow()
        val errors = mutableListOf<String>()

        var fxDate = ""
        val fxRates = mutableMapOf<String, Double>("USD" to 1.0)
        val fxHistory = mutableMapOf<String, List<Double>>()
        try {
            val fxReq = Request.Builder()
                .url("https://api.frankfurter.app/latest?from=USD&to=EUR,GBP,JPY,CHF,AUD,NZD,CAD,ZAR,TRY,MXN,SGD,THB,SEK,NOK,PLN,HUF,CNY")
                .header("Accept", "application/json")
                .build()
            client.newCall(fxReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    fxDate = json.optString("date", fetchedAt)
                    val rates = json.optJSONObject("rates")
                    if (rates != null) {
                        val keys = rates.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            fxRates[k] = rates.getDouble(k)
                        }
                    }
                } else {
                    errors.add("FX feed HTTP ${resp.code}")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Frankfurter FX fetch failed", e)
            errors.add("FX feed unreachable")
        }

        // Fetch 14-day history for major FX trend sparklines
        if (fxRates.size > 1) {
            try {
                val startCal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))
                startCal.add(java.util.Calendar.DAY_OF_YEAR, -21)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val startStr = sdf.format(startCal.time)
                val histReq = Request.Builder()
                    .url("https://api.frankfurter.app/$startStr..?from=USD&to=EUR,GBP,JPY,CHF,AUD,CAD")
                    .header("Accept", "application/json")
                    .build()
                client.newCall(histReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        val ratesObj = json.optJSONObject("rates")
                        if (ratesObj != null) {
                            val sortedDates = mutableListOf<String>()
                            val dk = ratesObj.keys()
                            while (dk.hasNext()) sortedDates.add(dk.next())
                            sortedDates.sort()
                            val buckets = mutableMapOf<String, MutableList<Double>>()
                            for (dateKey in sortedDates) {
                                val dayObj = ratesObj.optJSONObject(dateKey) ?: continue
                                val ck = dayObj.keys()
                                while (ck.hasNext()) {
                                    val c = ck.next()
                                    buckets.getOrPut(c) { mutableListOf() }.add(dayObj.optDouble(c))
                                }
                            }
                            buckets.forEach { (k, v) -> fxHistory[k] = v }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Frankfurter FX history fetch failed", e)
            }
        }

        val cryptoQuotes = mutableMapOf<String, CryptoQuote>()
        try {
            val cgReq = Request.Builder()
                .url("https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=bitcoin,ethereum,solana,ripple,bnb,cardano,chainlink,tether,usd-coin&order=market_cap_desc&per_page=15&page=1&sparkline=true&price_change_percentage=24h")
                .header("Accept", "application/json")
                .build()
            client.newCall(cgReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val id = item.getString("id")
                        val price = item.optDouble("current_price", Double.NaN)
                        if (!price.isNaN()) {
                            val sparkObj = item.optJSONObject("sparkline_in_7d")
                            val sparkArr = sparkObj?.optJSONArray("price")
                            val sparkList = mutableListOf<Double>()
                            if (sparkArr != null) {
                                val step = (sparkArr.length() / 24).coerceAtLeast(1)
                                var idx = 0
                                while (idx < sparkArr.length()) {
                                    sparkList.add(sparkArr.optDouble(idx))
                                    idx += step
                                }
                            }
                            cryptoQuotes[id] = CryptoQuote(
                                price = price,
                                change24h = if (item.isNull("price_change_24h")) null else item.optDouble("price_change_24h"),
                                changePercent24h = if (item.isNull("price_change_percentage_24h")) null else item.optDouble("price_change_percentage_24h"),
                                high24h = if (item.isNull("high_24h")) null else item.optDouble("high_24h"),
                                low24h = if (item.isNull("low_24h")) null else item.optDouble("low_24h"),
                                volume24h = if (item.isNull("total_volume")) null else item.optDouble("total_volume"),
                                sparkline = sparkList
                            )
                        }
                    }
                } else {
                    errors.add("Crypto feed HTTP ${resp.code}")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "CoinGecko fetch failed", e)
            errors.add("Crypto feed unreachable")
        }

        LiveMarketSnapshot(
            fxRates = fxRates,
            fxDate = fxDate,
            fxHistory = fxHistory,
            cryptoQuotes = cryptoQuotes,
            fetchedAtUtc = fetchedAt,
            errorSummary = errors.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        )
    }

    fun applySnapshot(
        catalog: List<MarketInstrument>,
        snapshot: LiveMarketSnapshot
    ): List<MarketInstrument> {
        return catalog.map { inst ->
            when {
                inst.coinGeckoId != null -> {
                    val q = snapshot.cryptoQuotes[inst.coinGeckoId]
                    if (q != null) {
                        inst.copy(
                            availability = DataAvailability.LIVE_PUBLIC,
                            price = q.price,
                            change24h = q.change24h,
                            changePercent24h = q.changePercent24h,
                            high24h = q.high24h,
                            low24h = q.low24h,
                            volume24h = q.volume24h,
                            provider = "CoinGecko Public API",
                            timestampUtc = snapshot.fetchedAtUtc,
                            delayInfo = "Public spot (~1-5m cache)",
                            marketStatus = "24/7 Open",
                            historicalPoints = q.sparkline
                        )
                    } else inst
                }
                inst.category == MarketCategory.FOREX_MAJOR ||
                    inst.category == MarketCategory.FOREX_MINOR ||
                    inst.category == MarketCategory.FOREX_EXOTIC -> {
                    val base = inst.baseCurrency
                    val quote = inst.quoteCurrency
                    val baseRate = snapshot.fxRates[base]
                    val quoteRate = if (quote == "CNH") snapshot.fxRates["CNY"] else snapshot.fxRates[quote]
                    if (baseRate != null && quoteRate != null && baseRate > 0.0) {
                        val cross = quoteRate / baseRate
                        val baseHist = snapshot.fxHistory[base]
                        val quoteHist = snapshot.fxHistory[if (quote == "CNH") "CNY" else quote]
                        val histSeries = when {
                            base == "USD" && quoteHist != null -> quoteHist
                            quote == "USD" && baseHist != null -> baseHist.map { if (it > 0) 1.0 / it else 0.0 }
                            else -> emptyList()
                        }
                        val pctChange = if (histSeries.size >= 2 && histSeries[histSeries.lastIndex - 1] > 0.0) {
                            val prev = histSeries[histSeries.lastIndex - 1]
                            ((cross - prev) / prev) * 100.0
                        } else null
                        val chg = if (histSeries.size >= 2) cross - histSeries[histSeries.lastIndex - 1] else null
                        inst.copy(
                            availability = DataAvailability.DELAYED_PUBLIC,
                            price = cross,
                            change24h = chg,
                            changePercent24h = pctChange,
                            provider = if (quote == "CNH") "ECB/Frankfurter (CNY proxy)" else "ECB via Frankfurter",
                            timestampUtc = snapshot.fxDate.ifBlank { snapshot.fetchedAtUtc },
                            delayInfo = "Daily ECB Reference Rate",
                            marketStatus = "FX Reference",
                            historicalPoints = histSeries
                        )
                    } else inst
                }
                else -> inst
            }
        }
    }
}
