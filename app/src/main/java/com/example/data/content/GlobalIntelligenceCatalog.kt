package com.example.data.content

import com.example.core.VerificationState
import com.example.data.model.CentralBankProfile
import com.example.data.model.IntelligenceGraphEdge
import com.example.data.model.IntelligenceGraphNode

object GlobalIntelligenceCatalog {
    val centralBanks: List<CentralBankProfile> = listOf(
        CentralBankProfile(
            "FED", "Federal Reserve (FOMC)", "USD",
            "Dual mandate: maximum employment and price stability (2% PCE target).",
            "8 scheduled meetings/year; Summary of Economic Projections (Dot Plot) quarterly.",
            "Fed Funds target range, QE/QT balance sheet, IORB, reverse repo.",
            "federalreserve.gov",
            "Core PCE momentum, unemployment rate, FOMC dots, QT taper pace."
        ),
        CentralBankProfile(
            "ECB", "European Central Bank", "EUR",
            "Price stability (symmetric 2% HICP medium-term target).",
            "8 policy meetings/year (roughly every 6 weeks).",
            "Deposit Facility Rate, Refi Rate, APP/PEPP reinvestment, TPI.",
            "ecb.europa.eu",
            "Eurozone services inflation, wage tracker, sovereign spread fragmentation."
        ),
        CentralBankProfile(
            "BOE", "Bank of England (MPC)", "GBP",
            "2% CPI inflation target; secondary support for growth & employment.",
            "8 meetings/year; Monetary Policy Report quarterly.",
            "Bank Rate, APF gilt runoff (active sales + redemptions).",
            "bankofengland.co.uk",
            "MPC vote split, UK services CPI, average weekly earnings."
        ),
        CentralBankProfile(
            "BOJ", "Bank of Japan", "JPY",
            "2% CPI price stability target with sustainable wage-inflation cycle.",
            "8 meetings/year; Outlook Report quarterly.",
            "Short-term policy rate, JGB purchases, yield curve monitoring.",
            "boj.or.jp",
            "Shunto wage negotiations, Tokyo CPI, JGB volatility, FX intervention risk."
        ),
        CentralBankProfile(
            "SNB", "Swiss National Bank", "CHF",
            "Price stability (CPI inflation below 2%) while accounting for economic conditions.",
            "4 quarterly policy assessments/year.",
            "SNB Policy Rate and FX market operations.",
            "snb.ch",
            "Safe-haven CHF appreciation pressure, imported deflation, domestic rent CPI."
        ),
        CentralBankProfile(
            "BOC", "Bank of Canada", "CAD",
            "1–3% CPI inflation control range (2% midpoint).",
            "8 meetings/year; Monetary Policy Report quarterly.",
            "Overnight rate target, balance sheet runoff.",
            "bankofcanada.ca",
            "CPI-trim / CPI-median, housing leverage sensitivity, WTI oil terms of trade."
        ),
        CentralBankProfile(
            "RBA", "Reserve Bank of Australia", "AUD",
            "2–3% inflation target over time and full employment.",
            "8 meetings/year under refreshed Monetary Policy Board schedule.",
            "Cash rate target, Exchange Settlement balances.",
            "rba.gov.au",
            "Quarterly trimmed-mean CPI, China industrial demand, labor tightness."
        ),
        CentralBankProfile(
            "RBNZ", "Reserve Bank of New Zealand", "NZD",
            "1–3% CPI inflation medium-term target (2% midpoint).",
            "7 meetings/year; Monetary Policy Statement quarterly.",
            "Official Cash Rate (OCR).",
            "rbnz.govt.nz",
            "Non-tradables inflation, dairy export prices, mortgage reset cycle."
        )
    )

    val valuationFrameworks: List<Triple<String, String, String>> = listOf(
        Triple(
            "Equities Valuation",
            "P/E, EV/EBITDA, FCF Yield, DCF, Risk Premium (ERP)",
            "Compare real yield shifts vs forward earnings revisions. Avoid valuing cyclical peaks on trough multiples."
        ),
        Triple(
            "FX Macro Valuation",
            "Real Rate Differentials, PPP, Terms of Trade, Balance of Payments",
            "Short-horizon FX reacts heavily to expected rate differentials; long-horizon anchors lean on PPP and current account trends."
        ),
        Triple(
            "Commodities Valuation",
            "Marginal Cost Curve, Inventory-to-Use, Convenience Yield, Real Rates",
            "Gold tracks real yields & central bank demand; crude oil balances OPEC+ supply discipline, inventories, and demand elasticity."
        ),
        Triple(
            "Rates & Expectations",
            "OIS / Fed Funds Futures, Breakeven Inflation, Term Premium",
            "Compare current market-implied policy path against central bank guidance. Requires licensed curve feed for live pricing."
        )
    )

    val microstructureConcepts: List<Pair<String, String>> = listOf(
        "Bid-Ask Spread & Liquidity" to "Wider spreads around rollovers and macro releases raise execution cost and slippage risk.",
        "Depth & Slippage" to "Large notional orders consume multiple book levels; thin liquidity magnifies stop cascades.",
        "Order-Flow vs Noise" to "Short-term intraday spikes often reflect hedging flows rather than permanent fundamental repricing.",
        "Session Overlap Dynamics" to "London–NY overlap generally holds peak FX liquidity; Asian open can exhibit wider spreads."
    )

    val eventTimeline: List<Triple<String, String, String>> = listOf(
        Triple("2008", "Global Financial Crisis", "Credit freeze, Lehman collapse, coordinated central bank easing & Basel III reforms."),
        Triple("2011–12", "Eurozone Sovereign Debt Crisis", "Peripheral spread spike, 'Whatever it takes' speech, creation of OMT backstop."),
        Triple("2015", "SNB EUR/CHF Floor Removal", "Instant liquidity gap illustrating why leverage + stop-loss assumptions break in tail events."),
        Triple("2020", "COVID-19 Liquidity Shock", "Dash for cash, negative WTI front-month contract, rapid fiscal/monetary backstop."),
        Triple("2022–23", "Global Inflation & Rapid Tightening", "Fastest Fed/ECB tightening cycle in decades; bond duration drawdown & USD surge."),
        Triple("2024+", "AI Capex & Higher-for-Longer Transition", "Divergent central bank paths (BoJ exit vs Fed/ECB cuts) and equity concentration risks.")
    )

    val graphNodes: List<IntelligenceGraphNode> = listOf(
        IntelligenceGraphNode("fed", "Fed / FOMC", "BANK", VerificationState.VERIFIED, "Sets USD short-end policy rate & liquidity stance."),
        IntelligenceGraphNode("us_cpi", "US Core CPI / PCE", "MACRO", VerificationState.PARTIALLY_VERIFIED, "Primary US inflation input (live actuals require calendar API)."),
        IntelligenceGraphNode("us10y", "US Real Yields", "INDEX", VerificationState.MISSING, "Benchmark discount rate (licensed yield feed required)."),
        IntelligenceGraphNode("eurusd", "EUR/USD", "CURRENCY", VerificationState.PARTIALLY_VERIFIED, "ECB daily reference available; intraday requires licensed feed."),
        IntelligenceGraphNode("xauusd", "Gold (XAU/USD)", "COMMODITY", VerificationState.MISSING, "Tracks real rates & reserve demand (licensed quote required)."),
        IntelligenceGraphNode("btcusd", "Bitcoin (BTC/USD)", "CRYPTO", VerificationState.PARTIALLY_VERIFIED, "CoinGecko spot aggregate; liquidity-sensitive risk asset."),
        IntelligenceGraphNode("ecb", "ECB", "BANK", VerificationState.VERIFIED, "Sets EUR deposit facility rate & balance sheet policy.")
    )

    val graphEdges: List<IntelligenceGraphEdge> = listOf(
        IntelligenceGraphEdge("us_cpi", "fed", "POLICY_TRANSMISSION", "Higher surprise raises odds of tighter stance; watch revisions."),
        IntelligenceGraphEdge("fed", "us10y", "VALUATION_INPUT", "Policy expectations transmit along Treasury curve."),
        IntelligenceGraphEdge("us10y", "xauusd", "CORRELATED_REF", "Historically inverse real-rate link, NOT fixed causation."),
        IntelligenceGraphEdge("fed", "eurusd", "POLICY_TRANSMISSION", "US–EZ rate differential shapes EUR/USD macro bias."),
        IntelligenceGraphEdge("ecb", "eurusd", "POLICY_TRANSMISSION", "Hawkish ECB surprises can narrow USD yield advantage."),
        IntelligenceGraphEdge("us10y", "btcusd", "RISK_CHANNEL", "Tighter liquidity can pressure risk assets; regimes shift.")
    )
}
