package com.example.data.content

import com.example.data.model.DataAvailability
import com.example.data.model.MarketCategory
import com.example.data.model.MarketInstrument

object GlobalMarketsCatalog {

    val allInstruments: List<MarketInstrument> = listOf(
        // --- FOREX MAJORS (7) ---
        fx("EUR/USD", "Euro / US Dollar", MarketCategory.FOREX_MAJOR, "EUR", "USD", "Most liquid FX pair globally; driven by ECB vs Federal Reserve rate differentials."),
        fx("GBP/USD", "British Pound / US Dollar", MarketCategory.FOREX_MAJOR, "GBP", "USD", "Cable; sensitive to BoE policy, UK CPI, and risk sentiment."),
        fx("USD/JPY", "US Dollar / Japanese Yen", MarketCategory.FOREX_MAJOR, "USD", "JPY", "Carry-trade benchmark heavily correlated with US 10Y yields vs BoJ YCC."),
        fx("USD/CHF", "US Dollar / Swiss Franc", MarketCategory.FOREX_MAJOR, "USD", "CHF", "Safe-haven franc pair responding to European risk and SNB policy."),
        fx("AUD/USD", "Australian Dollar / US Dollar", MarketCategory.FOREX_MAJOR, "AUD", "USD", "Commodity currency tied to iron ore, China growth, and RBA policy."),
        fx("NZD/USD", "New Zealand Dollar / US Dollar", MarketCategory.FOREX_MAJOR, "NZD", "USD", "Dairy export & risk-sensitive pair driven by RBNZ interest rate path."),
        fx("USD/CAD", "US Dollar / Canadian Dollar", MarketCategory.FOREX_MAJOR, "USD", "CAD", "Petrodollar pair influenced by WTI crude dynamics and BoC vs Fed."),

        // --- FOREX MINORS (11) ---
        fx("EUR/GBP", "Euro / British Pound", MarketCategory.FOREX_MINOR, "EUR", "GBP", "Measures relative Eurozone vs UK growth and central-bank divergence."),
        fx("EUR/JPY", "Euro / Japanese Yen", MarketCategory.FOREX_MINOR, "EUR", "JPY", "Risk-barometer cross reflecting Eurozone yields versus JPY funding."),
        fx("GBP/JPY", "British Pound / Japanese Yen", MarketCategory.FOREX_MINOR, "GBP", "JPY", "High-volatility cross commonly watched for risk-on / risk-off shifts."),
        fx("EUR/CHF", "Euro / Swiss Franc", MarketCategory.FOREX_MINOR, "EUR", "CHF", "European stress gauge closely watched for SNB intervention risk."),
        fx("AUD/JPY", "Australian Dollar / Japanese Yen", MarketCategory.FOREX_MINOR, "AUD", "JPY", "Classic global equity risk-sentiment proxy FX cross."),
        fx("GBP/CHF", "British Pound / Swiss Franc", MarketCategory.FOREX_MINOR, "GBP", "CHF", "Combines UK rate volatility with Swiss safe-haven flows."),
        fx("CAD/JPY", "Canadian Dollar / Japanese Yen", MarketCategory.FOREX_MINOR, "CAD", "JPY", "Energy-exporter versus energy-importer FX spread."),
        fx("NZD/JPY", "New Zealand Dollar / Japanese Yen", MarketCategory.FOREX_MINOR, "NZD", "JPY", "High-beta carry cross sensitive to global liquidity conditions."),
        fx("EUR/AUD", "Euro / Australian Dollar", MarketCategory.FOREX_MINOR, "EUR", "AUD", "Contrasts European industrial cycle against Pacific commodities."),
        fx("GBP/AUD", "British Pound / Australian Dollar", MarketCategory.FOREX_MINOR, "GBP", "AUD", "Wide-range cross sensitive to both risk sentiment and BoE/RBA spreads."),
        fx("EUR/CAD", "Euro / Canadian Dollar", MarketCategory.FOREX_MINOR, "EUR", "CAD", "Reflects energy import/export terms of trade between EU and Canada."),

        // --- FOREX EXOTIC & EM (10) ---
        fx("USD/ZAR", "US Dollar / South African Rand", MarketCategory.FOREX_EXOTIC, "USD", "ZAR", "EM commodity FX linked to gold/platinum exports and SARB rates."),
        fx("USD/TRY", "US Dollar / Turkish Lira", MarketCategory.FOREX_EXOTIC, "USD", "TRY", "High-inflation emerging market currency with policy-rate risk."),
        fx("USD/MXN", "US Dollar / Mexican Peso", MarketCategory.FOREX_EXOTIC, "USD", "MXN", "Nearshoring & high-carry EM pair sensitive to US growth and Banxico."),
        fx("USD/SGD", "US Dollar / Singapore Dollar", MarketCategory.FOREX_EXOTIC, "USD", "SGD", "Managed-basket FX overseen by the Monetary Authority of Singapore."),
        fx("USD/THB", "US Dollar / Thai Baht", MarketCategory.FOREX_EXOTIC, "USD", "THB", "Tourism, current-account, and ASEAN manufacturing currency."),
        fx("USD/SEK", "US Dollar / Swedish Krona", MarketCategory.FOREX_EXOTIC, "USD", "SEK", "Nordic export currency sensitive to European industrial PMI and Riksbank."),
        fx("USD/NOK", "US Dollar / Norwegian Krone", MarketCategory.FOREX_EXOTIC, "USD", "NOK", "Oil-exporting Nordic currency driven by Brent crude and Norges Bank."),
        fx("USD/PLN", "US Dollar / Polish Zloty", MarketCategory.FOREX_EXOTIC, "USD", "PLN", "Central European growth proxy sensitive to EU capital flows and EUR/USD."),
        fx("USD/HUF", "US Dollar / Hungarian Forint", MarketCategory.FOREX_EXOTIC, "USD", "HUF", "High-beta Central European currency linked to MNB rates and gas prices."),
        fx("USD/CNH", "US Dollar / Offshore Chinese Yuan", MarketCategory.FOREX_EXOTIC, "USD", "CNH", "Offshore yuan; ECB/Frankfurter reference uses onshore CNY as proxy."),

        // --- PRECIOUS METALS (4) ---
        ref("XAU/USD", "Gold Spot", MarketCategory.METALS, "COMEX/LBMA Licensed Feed Required", "Safe-haven monetary metal inversely tied to real US yields and USD strength."),
        ref("XAG/USD", "Silver Spot", MarketCategory.METALS, "COMEX/LBMA Licensed Feed Required", "Hybrid monetary and industrial metal (solar, electronics) with higher volatility than gold."),
        ref("XPT/USD", "Platinum Spot", MarketCategory.METALS, "Licensed Commodity Feed Required", "Industrial catalytic metal sensitive to South African supply and auto demand."),
        ref("XPD/USD", "Palladium Spot", MarketCategory.METALS, "Licensed Commodity Feed Required", "Gasoline autocatalyst metal with concentrated mine supply."),

        // --- ENERGY (4) ---
        ref("WTI", "WTI Crude Oil", MarketCategory.ENERGY, "NYMEX/ICE Licensed Feed Required", "US benchmark light sweet crude; sensitive to EIA inventories, OPEC+, and USD."),
        ref("BRENT", "Brent Crude Oil", MarketCategory.ENERGY, "ICE Licensed Feed Required", "Global seaborne crude benchmark pricing geopolitical supply risk."),
        ref("NATGAS", "Natural Gas (Henry Hub)", MarketCategory.ENERGY, "NYMEX Licensed Feed Required", "Weather-driven, highly volatile energy benchmark tied to storage reports."),
        ref("LNG", "LNG Research Benchmark", MarketCategory.ENERGY, "Platts/JKM/TTF Licensed Feed Required", "Global liquefied natural gas arbitrage between US, Europe (TTF), and Asia (JKM)."),

        // --- AGRICULTURAL COMMODITIES (7) ---
        ref("ZW", "Wheat", MarketCategory.AGRICULTURE, "CBOT Licensed Feed Required", "Global staple grain sensitive to Black Sea logistics and weather shocks."),
        ref("ZC", "Corn", MarketCategory.AGRICULTURE, "CBOT Licensed Feed Required", "Feed and ethanol grain tracked via USDA WASDE crop reports."),
        ref("ZS", "Soybeans", MarketCategory.AGRICULTURE, "CBOT Licensed Feed Required", "Oilseed complex driven by Brazil/US harvests and China import demand."),
        ref("KC", "Coffee (Arabica)", MarketCategory.AGRICULTURE, "ICE Licensed Feed Required", "Soft commodity heavily sensitive to Brazilian frost and rainfall."),
        ref("SB", "Sugar #11", MarketCategory.AGRICULTURE, "ICE Licensed Feed Required", "Bi-linked to ethanol economics and India/Brazil export quotas."),
        ref("CC", "Cocoa", MarketCategory.AGRICULTURE, "ICE Licensed Feed Required", "West African supply concentration drives extreme volatility regimes."),
        ref("CT", "Cotton #2", MarketCategory.AGRICULTURE, "ICE Licensed Feed Required", "Textiles cycle commodity influenced by global retail demand and droughts."),

        // --- GLOBAL INDICES (10) ---
        ref("DJI", "Dow Jones Industrial Average", MarketCategory.INDICES, "S&P Dow Jones Licensed Feed", "Price-weighted 30 US blue-chip industrial and financial corporations."),
        ref("NDX", "Nasdaq-100", MarketCategory.INDICES, "Nasdaq Licensed Feed", "Growth & technology-heavy index highly sensitive to real interest rates."),
        ref("SPX", "S&P 500", MarketCategory.INDICES, "S&P Dow Jones Licensed Feed", "Broad large-cap US equity benchmark tracking corporate earnings."),
        ref("DAX", "DAX 40", MarketCategory.INDICES, "Deutsche Börse Licensed Feed", "German blue-chip export index reflecting European industrial strength."),
        ref("FTSE", "FTSE 100", MarketCategory.INDICES, "LSE Licensed Feed", "UK large-cap index weighted toward energy, mining, and global banks."),
        ref("N225", "Nikkei 225", MarketCategory.INDICES, "Nikkei Licensed Feed", "Japanese price-weighted benchmark inversely sensitive to sharp JPY rallies."),
        ref("HSI", "Hang Seng Index", MarketCategory.INDICES, "HSI Licensed Feed", "Hong Kong equities reflecting China policy stimulus and global flows."),
        ref("CAC40", "CAC 40", MarketCategory.INDICES, "Euronext Licensed Feed", "French benchmark featuring global luxury, aerospace, and financials."),
        ref("SX5E", "Euro Stoxx 50", MarketCategory.INDICES, "STOXX Licensed Feed", "Core Eurozone blue-chip index spanning major European economies."),
        ref("RUT", "Russell 2000", MarketCategory.INDICES, "FTSE Russell Licensed Feed", "US small-cap barometer sensitive to domestic credit and financing rates."),

        // --- EQUITIES & BONDS ---
        ref("AAPL", "Apple Inc. (Equity Example)", MarketCategory.EQUITIES, "Exchange Equity Feed Required", "Mega-cap consumer tech; watch earnings, margins, and services revenue."),
        ref("MSFT", "Microsoft Corp. (Equity Example)", MarketCategory.EQUITIES, "Exchange Equity Feed Required", "Enterprise cloud & software bellwether; sensitive to capex and guidance."),
        ref("NVDA", "NVIDIA Corp. (Equity Example)", MarketCategory.EQUITIES, "Exchange Equity Feed Required", "Semiconductor compute leader; high beta to data-center demand."),
        ref("US10Y", "US 10-Year Treasury Note", MarketCategory.BONDS, "Treasury/TRACE Licensed Feed", "Global risk-free rate anchor driving equity valuations, FX, and gold."),
        ref("US02Y", "US 2-Year Treasury Note", MarketCategory.BONDS, "Treasury/TRACE Licensed Feed", "Market pricing proxy for Federal Reserve policy over the next 24 months."),
        ref("IG_CORP", "Investment-Grade Corp Bonds", MarketCategory.BONDS, "FINRA TRACE Licensed Feed", "Credit spread benchmark comparing corporate default risk to Treasuries."),
        ref("HY_CORP", "High-Yield Corp Bonds", MarketCategory.BONDS, "FINRA TRACE Licensed Feed", "Sub-investment-grade credit; widening spreads signal tightening financial stress."),

        // --- CRYPTOCURRENCIES & STABLECOINS (Live CoinGecko Public API) ---
        crypto("BTC/USD", "Bitcoin", "bitcoin", "Leading decentralized digital asset; analyzed via liquidity cycles and halvings."),
        crypto("ETH/USD", "Ethereum", "ethereum", "Smart-contract settlement network sensitive to L2 usage and staking yields."),
        crypto("SOL/USD", "Solana", "solana", "High-throughput smart-contract network with elevated beta and volatility."),
        crypto("XRP/USD", "XRP", "ripple", "Cross-border payments digital asset sensitive to regulatory developments."),
        crypto("BNB/USD", "BNB", "bnb", "Exchange-ecosystem token reflecting trading volume and chain activity."),
        crypto("ADA/USD", "Cardano", "cardano", "Proof-of-stake research-driven smart-contract platform."),
        crypto("LINK/USD", "Chainlink", "chainlink", "Decentralized oracle infrastructure connecting off-chain data to blockchains."),
        crypto("USDT/USD", "Tether (Stablecoin)", "tether", "USD-pegged stablecoin; monitor peg deviations and reserve attestations."),
        crypto("USDC/USD", "USD Coin (Stablecoin)", "usd-coin", "Regulated USD-pegged stablecoin used heavily in institutional settlement.")
    )

    private fun fx(
        symbol: String,
        name: String,
        category: MarketCategory,
        base: String,
        quote: String,
        note: String
    ) = MarketInstrument(
        symbol = symbol,
        name = name,
        category = category,
        baseCurrency = base,
        quoteCurrency = quote,
        availability = DataAvailability.DELAYED_PUBLIC,
        provider = "ECB via Frankfurter (Tap Refresh)",
        delayInfo = "Daily reference rate",
        marketStatus = "Awaiting Sync",
        summaryNote = note
    )

    private fun crypto(
        symbol: String,
        name: String,
        cgId: String,
        note: String
    ) = MarketInstrument(
        symbol = symbol,
        name = name,
        category = MarketCategory.CRYPTO,
        coinGeckoId = cgId,
        availability = DataAvailability.LIVE_PUBLIC,
        provider = "CoinGecko Public API (Tap Refresh)",
        delayInfo = "Public spot",
        marketStatus = "Awaiting Sync",
        summaryNote = note
    )

    private fun ref(
        symbol: String,
        name: String,
        category: MarketCategory,
        providerLabel: String,
        note: String
    ) = MarketInstrument(
        symbol = symbol,
        name = name,
        category = category,
        availability = DataAvailability.REQUIRES_LICENSED_FEED,
        provider = providerLabel,
        delayInfo = "No live feed connected",
        marketStatus = "Research Only",
        summaryNote = note
    )
}
