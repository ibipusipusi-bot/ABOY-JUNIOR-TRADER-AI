package com.example.data.content

import com.example.data.model.AcademyChapter
import com.example.data.model.AcademyVolume
import com.example.data.model.GlossaryEntry
import com.example.data.model.QuizQuestion

object AcademyGlossary {
    val entries: List<GlossaryEntry> = listOf(
        GlossaryEntry("Bid-Ask Spread", "Market Structure", "The difference between the highest price a buyer will pay (bid) and the lowest price a seller accepts (ask); represents immediate liquidity cost.", "Spread = Ask - Bid"),
        GlossaryEntry("Pip", "Forex", "Standardized smallest quoted price increment for most FX pairs (0.0001, or 0.01 for JPY pairs).", "Pip Value = Units × Pip Size × Quote-to-Account"),
        GlossaryEntry("Carry Trade", "Macro & FX", "Borrowing in a lower-yielding currency to hold a higher-yielding currency; earns interest differential while carrying severe crash risk during risk-off shocks.", "Carry = r_quote - r_base"),
        GlossaryEntry("Real Yield", "Bonds & Macro", "Nominal sovereign bond yield minus expected inflation; primary macro opportunity-cost driver for gold and growth equities.", "Real Yield ≈ Nominal Yield - Breakeven Inflation"),
        GlossaryEntry("Modified Duration", "Fixed Income", "Measures percentage sensitivity of a bond's price to a 1% (100 bps) shift in yield-to-maturity.", "D_mod = D_mac / (1 + y/k)"),
        GlossaryEntry("Convexity", "Fixed Income", "Second-order curvature term correcting duration's linear approximation when bond yields move sharply.", "ΔP/P ≈ -D_mod·Δy + 0.5·Convexity·(Δy)²"),
        GlossaryEntry("ATR (Average True Range)", "Volatility", "Measures average realized price range over N periods including overnight gaps.", "TR = max(H-L, |H-C_prev|, |L-C_prev|)"),
        GlossaryEntry("VWAP", "Technical", "Volume-Weighted Average Price resetting each session; benchmark for institutional execution quality.", "VWAP = Σ(P_i × V_i) / Σ(V_i)"),
        GlossaryEntry("Break of Structure (BOS)", "Market Structure", "Price closing beyond a prior swing high (uptrend) or swing low (downtrend) confirming trend continuation. Subjective across swing definitions.", ""),
        GlossaryEntry("Change of Character (CHoCH)", "Market Structure", "First structural break against an established swing sequence signaling a possible transition or deeper retracement — not a guaranteed reversal.", ""),
        GlossaryEntry("Fair Value Gap (FVG)", "Market Structure", "Three-candle price imbalance where candle 1's wick and candle 3's wick fail to overlap. Useful context, though frequently violated in strong trends.", ""),
        GlossaryEntry("Maximum Drawdown", "Risk & Quant", "Largest peak-to-trough percentage decline in an equity curve before a new peak is reached.", "MDD = max((Peak - Trough) / Peak)"),
        GlossaryEntry("Overfitting", "Quant Research", "Tuning a model's parameters so tightly to historical noise that it looks impressive in-sample but fails out-of-sample.", ""),
        GlossaryEntry("Look-Ahead Bias", "Quant Research", "Accidentally incorporating future data (unrevised prints, future highs/lows) into historical backtest decisions.", ""),
        GlossaryEntry("Purchasing Power Parity", "Macroeconomics", "Long-run FX equilibrium theory stating exchange rates adjust to equalize a comparable basket of goods across countries.", "S = P_domestic / P_foreign"),
        GlossaryEntry("Quantitative Tightening (QT)", "Central Banks", "Central bank shrinking its balance sheet by letting bonds mature or selling assets, draining reserve liquidity.", ""),
        GlossaryEntry("Contango / Backwardation", "Commodities", "Futures curve shapes: contango means longer-dated futures trade above spot (storage/carry costs); backwardation signals tight immediate supply.", ""),
        GlossaryEntry("Sharpe Ratio", "Portfolio Theory", "Excess return earned per unit of total return volatility (standard deviation).", "Sharpe = (R_p - R_f) / σ_p")
    )
}

/**
 * Generates all 18 Volumes and 74 structured Chapters of the ABOY JUNIOR TRADER curriculum.
 * Each chapter contains beginner & advanced prose, formulas, derivations, worked examples,
 * historical context, reference tables, exercises, and graded quizzes.
 */
object AcademyCurriculum {

    private data class ChapterSpec(val title: String, val focus: String, val formula: String, val derivation: String, val worked: String, val historical: String, val table: List<Pair<String, String>>, val quizQ: String, val quizOpts: List<String>, val quizAns: Int, val quizExp: String)

    private data class VolSpec(val num: Int, val title: String, val subtitle: String, val specs: List<ChapterSpec>)

    private fun ch(
        title: String,
        focus: String,
        formula: String = "Δ% = (P₁ - P₀) / P₀ × 100",
        derivation: String = "Divide the net change (P₁ - P₀) by the starting reference value P₀ to normalize comparisons across different asset price scales.",
        worked: String = "Example: If an index rises from 4,000 to 4,200, net change = +200. Normalized return = 200 / 4,000 = 0.05 = +5.0%.",
        historical: String = "Across major market cycles (1971–present), disciplined research separates structural trends from short-term price noise using normalized metrics.",
        table: List<Pair<String, String>> = listOf("Horizon" to "Research Focus", "Short-Term" to "Liquidity & execution", "Medium-Term" to "Momentum & macro data", "Long-Term" to "Valuation & policy cycle"),
        quizQ: String = "Why do analysts normalize price changes into percentages or log returns?",
        quizOpts: List<String> = listOf("To compare assets fairly across different price levels", "To hide volatility completely", "To guarantee future profit", "To eliminate transaction costs"),
        quizAns: Int = 0,
        quizExp: String = "Percentage and log returns make comparisons meaningful across instruments trading at completely different nominal price levels."
    ) = ChapterSpec(title, focus, formula, derivation, worked, historical, table, quizQ, quizOpts, quizAns, quizExp)

    // Exact total: 74 chapters across 18 volumes!
    private val volumeSpecs: List<VolSpec> = listOf(
        VolSpec(1, "Understanding Financial Markets from Zero", "Foundations, participants, order books, and risk discipline", listOf(
            ch("What Financial Markets Are", "How markets allocate capital, transfer risk, and discover prices through continuous supply and demand.",
                "Price = Equilibrium(Supply, Demand)", "At equilibrium, marginal buyer valuation matches marginal seller reservation price.",
                "If buyers submit 1,200 units at 100.00 and sellers offer 800 units, unfilled demand pushes bids higher until quantities balance.",
                "Organized exchanges evolved from 17th-century Amsterdam equity trading to today's global electronic limit order books.",
                listOf("Primary Market" to "New capital issuance (IPO/bonds)", "Secondary Market" to "Ongoing investor-to-investor trading", "OTC Market" to "Decentralized dealer quotes (FX/swaps)"),
                "What is the primary economic function of secondary financial markets?",
                listOf("Price discovery and liquidity for existing assets", "Eliminating all investment risk", "Setting fixed government wages", "Guaranteeing positive annual returns"), 0,
                "Secondary markets let participants transfer risk efficiently and continuously discover fair prices."),
            ch("Market Participants & Incentives", "Retail participants, pension funds, hedge funds, market makers, corporates, and central banks operate with distinct horizons and constraints.",
                "Market Flow = Hedgers + Investors + Speculators + Arbitrageurs", "Different utility functions create liquidity: a corporate hedging FX risk gladly trades against a liquidity provider.",
                "An airline hedging jet fuel buys crude futures regardless of short-term RSI because its goal is earnings stability, not chart timing.",
                "Central bank interventions (e.g., SNB 2011–2015) demonstrate how non-profit-maximizing players can dominate prices for years.",
                listOf("Market Maker" to "Earns spread, manages inventory", "Pension Fund" to "Multi-decade liability matching", "Central Bank" to "Price stability & employment mandate")),
            ch("Order Books, Bids, Asks & Liquidity", "Limit orders supply liquidity; market orders consume liquidity. Depth determines slippage during volatility.",
                "Spread = Best Ask - Best Bid", "Mid-price sits halfway between top bid and ask; effective cost widens when size exceeds top-of-book depth.",
                "Buying 100 shares at 50.02 (ask) when bid is 50.00 incurs a $0.02/share immediate spread cost ($2.00 total).",
                "During March 2020 and January 2015 shocks, order books thinned violently, widening spreads 10x–50x normal levels.",
                listOf("Limit Order" to "Sets max buy / min sell price", "Market Order" to "Immediate fill at available depth", "Slippage" to "Gap between expected & actual fill")),
            ch("Risk, Uncertainty & Capital Preservation", "Known probability distributions represent risk; unknown structural breaks represent uncertainty (Knightian risk).",
                "Recovery % = [1 / (1 - Drawdown)] - 1", "Because losses reduce the remaining capital base, percentage recovery must always exceed the original loss percentage.",
                "A 50% drawdown reduces $10,000 to $5,000. Returning to $10,000 requires gaining $5,000 on $5,000 = +100%.",
                "Institutional risk desks cap drawdown tolerances tightly because severe losses destroy compounding efficiency.",
                listOf("-10% Drawdown" to "+11.1% recovery needed", "-25% Drawdown" to "+33.3% recovery needed", "-50% Drawdown" to "+100.0% recovery needed"),
                "After a 50% drawdown, what percentage gain is required to return to break-even?",
                listOf("100%", "50%", "75%", "25%"), 0,
                "From 50 back to 100 is an increase of 50 on a base of 50, which equals 100%.")
        )),
        VolSpec(2, "Complete Forex Education", "Currency pairs, pip math, carry, sessions, and central-bank drivers", listOf(
            ch("How Currency Pairs Work", "FX always prices one currency against another: Base / Quote. Buying EUR/USD expresses relative strength of EUR versus USD.",
                "Cross(A/C) = (A/B) × (B/C)", "No-arbitrage links bilateral rates through a common pivot currency (typically USD).",
                "If EUR/USD = 1.0800 and USD/JPY = 150.00, implied EUR/JPY = 1.0800 × 150.00 = 162.00.",
                "The modern floating FX market began after the 1971–1973 collapse of the Bretton Woods fixed-exchange system."),
            ch("Pip Value, Lot Sizing & Spread Mechanics", "Standardized unit sizing converts raw FX price movement into account currency exposure.",
                "Pip Value = Units × Pip Size × (Quote→Account Rate)", "For USD-quoted pairs (EUR/USD) on a USD account, each 0.0001 pip on 100,000 units equals $10.",
                "Micro lot (1,000 units) on EUR/USD: 1,000 × 0.0001 = $0.10 per pip. Always verify conversion rates for non-USD quote pairs.",
                "Electronic retail aggregation tightened major-pair spreads dramatically compared to 1990s phone-dealer quotes."),
            ch("Global FX Sessions & Liquidity Cycles", "Tokyo, London, and New York overlap drives the day's deepest liquidity and narrowest spreads.",
                "Session Depth ∝ Active Dealer & Corporate Overlap", "London–New York overlap concentrates European, UK, and US economic releases alongside institutional fixings.",
                "Rollover (21:00–22:00 UTC) typically widens spreads sharply as banks clear daily settlement books."),
            ch("Major, Minor & Exotic Currency Dynamics", "Majors offer deepest liquidity; exotics carry wider spreads, higher carry, and heightened political or liquidity-gap risk.",
                "Real Carry ≈ (i_base - i_quote) - (π_base - π_quote)", "Nominal interest differentials mean little if domestic inflation erodes purchasing power faster.",
                "High-yielding EM currencies can generate steady carry until sudden global risk-off sparks violent unwinds."),
            ch("Purchasing Power Parity & Valuation", "Long-run equilibrium anchors currencies around tradeable goods prices and productivity differentials.",
                "S_PPP = P_domestic / P_foreign", "Over multi-year horizons, severely overvalued currencies face headwinds from widening current-account deficits.",
                "The Economist's Big Mac Index offers an intuitive informal illustration of PPP deviations across economies.")
        )),
        VolSpec(3, "Precious Metals and Commodities", "Gold, silver, crude oil, natural gas, agriculture, and curves", listOf(
            ch("Gold & Real Interest Rates", "Gold generates zero coupon cash flow, so its opportunity cost tracks inflation-adjusted sovereign yields.",
                "Opportunity Cost ≈ Nominal Yield - Expected Inflation", "When real yields fall, holding non-yielding monetary metals becomes comparatively more attractive.",
                "Note: Since 2022, persistent central-bank reserve purchases partially buffered gold during elevated US real yields."),
            ch("Silver, Platinum & Palladium", "Industrial demand cycles overlay monetary sentiment in the wider precious metals complex.",
                "Gold/Silver Ratio = Price(XAU) / Price(XAG)", "Ratio spikes during deflationary panics and compresses during cyclical reflation expansions.",
                "Platinum and palladium react acutely to automotive catalyst demand and concentrated South African/Russian mining supply."),
            ch("Crude Oil: WTI vs Brent & Inventory Cycles", "Quality (sulfur/API gravity), pipeline bottlenecks, and seaborne access create the Brent–WTI spread.",
                "Crack Spread = Refined Product Value - Crude Cost", "Refinery margins signal real end-user demand for gasoline, diesel, and jet fuel.",
                "In April 2020, landlocked Cushing storage saturation drove WTI negative while seaborne Brent held positive."),
            ch("Natural Gas, LNG & Agricultural Markets", "Weather, seasonality, storage constraints, and crop reports (USDA WASDE) drive extreme convexity in physical commodities.",
                "Forward Price ≈ Spot × e^((r + storage - convenience_yield)·T)", "High convenience yield during scarcity creates backwardation; surplus inventory drives contango.",
                "Global LNG arbitrage links US Henry Hub, European TTF, and Asian JKM hubs during winter supply shocks.")
        )),
        VolSpec(4, "Global Stock Markets and Indices", "Index construction, valuation, earnings cycles, and factor regimes", listOf(
            ch("Index Weighting: Price vs Market Cap", "Dow Jones & Nikkei use price weighting; S&P 500, Nasdaq-100, and Euro Stoxx 50 use float-adjusted market capitalization.",
                "Weight_i = Float Market Cap_i / Σ Float Market Cap", "Market-cap weighting automatically concentrates exposure in winning mega-cap corporations over time."),
            ch("Equity Valuation & Earnings Multiples", "Stock prices discount expected future free cash flows relative to required return and growth.",
                "P/E = Price / EPS  |  P₀ = D₁ / (r - g)", "Gordon Growth Model reveals high sensitivity to changes in the discount rate (r) when growth (g) is high."),
            ch("Global Equity Benchmarks & Regional Drivers", "Compare US tech/growth weighting against UK energy/banks (FTSE 100), German exporters (DAX), and Japanese cyclicals (Nikkei 225).",
                "Earnings Yield Gap = (E/P) - US10Y Yield", "Rising sovereign yields challenge lofty equity multiples unless corporate earnings accelerate concurrently."),
            ch("Market Breadth, Style Factors & Cycles", "Value, growth, momentum, quality, and small-cap (Russell 2000) rotate systematically with credit conditions and PMI trends.",
                "Breadth = Advancing Issues - Declining Issues", "Healthy bull trends typically show broad participation rather than narrowing leadership.")
        )),
        VolSpec(5, "Cryptocurrency and Digital Assets", "Blockchain consensus, tokenomics, stablecoins, and extreme volatility", listOf(
            ch("Blockchain Settlement & Consensus", "Proof-of-Work and Proof-of-Stake coordinate decentralized ledgers without centralized clearing houses.",
                "Security Budget ≈ Block Rewards + Transaction Fees", "Economic finality depends on the cost required to attack consensus."),
            ch("Bitcoin Cycles & Monetary Issuance", "Algorithmic halvings reduce new BTC issuance every ~4 years, interacting strongly with global fiat liquidity regimes.",
                "Annual Inflation = New Coins Issued / Circulating Supply", "Supply schedules explain issuance scarcity, though demand remains overwhelmingly macro- and sentiment-driven."),
            ch("Smart Contracts, Layer-2s & Stablecoins", "Ethereum and Solana host programmable finance; stablecoins anchor on-chain USD liquidity while introducing reserve & peg risks.",
                "TVL & Stablecoin Supply = On-Chain Liquidity Proxy", "Always review independent reserve attestations and redemption mechanics for stablecoins."),
            ch("Digital Asset Risk, Custody & Drawdowns", "70–85% historical drawdowns and exchange insolvencies demand strict custody awareness and risk caps.",
                "Log Volatility = σ(ln(P_t/P_{t-1})) × √365", "Crypto trades 24/7/365, so annualized volatility scales with √365 rather than equities' √252.")
        )),
        VolSpec(6, "Complete Macroeconomics", "GDP, inflation, labor markets, business cycles, and fiscal policy", listOf(
            ch("National Accounting & GDP Identity", "GDP measures total domestic final goods and services produced within a period.",
                "GDP = C + I + G + (X - M)", "Consumption (C) dominates developed economies (~68% of US output); net exports (X-M) drive mercantilist hubs."),
            ch("Inflation Anatomy: CPI, PCE & PPI", "Separate demand-pull, cost-push, shelter lag, and core services ex-housing ('supercore') inflation.",
                "Real Return ≈ Nominal Return - Inflation Rate", "Sticky wage and services inflation concerns central banks more than volatile energy spikes."),
            ch("Labor Markets & Wage Dynamics", "Track payroll growth, unemployment rate, labor-force participation, job openings, and average hourly earnings.",
                "Unit Labor Costs = Hourly Compensation / Productivity", "Productivity gains allow rising wages without fueling persistent consumer inflation."),
            ch("Business Cycle Regimes & Fiscal Policy", "Growth/inflation quadrants (expansion, overheating, stagflation, recession) guide cross-asset performance expectations.",
                "Debt/GDP Change ≈ Primary Deficit + (r - g) × Debt/GDP", "When interest rates (r) exceed nominal GDP growth (g), debt dynamics become harder to stabilize.")
        )),
        VolSpec(7, "Central Banks and Monetary Policy", "Mandates, policy tools, QE/QT, forward guidance, and credibility", listOf(
            ch("Mandates: Inflation Targeting vs Dual Mandate", "ECB focuses primarily on price stability; Federal Reserve balances price stability and maximum employment.",
                "Taylor Rule: i = r* + π + 0.5(π - π*) + 0.5(y - y*)", "Links policy rate to inflation gap and economic output gap as a conceptual benchmark."),
            ch("Policy Tools: Rates, QE, QT & Liquidity Facilities", "Beyond overnight rates, balance-sheet expansion/contraction and repo operations govern system reserves.",
                "Reserves = CB Assets - Currency - Treasury General Acct", "Sharp swings in Treasury cash balances can tighten or inject liquidity independently of rates."),
            ch("Reading Policy Statements & Press Conferences", "Track delta word changes across sequential statements; markets price future paths, not past decisions.",
                "Forward Guidance = Expectation Management", "Even a 'hawkish cut' or 'dovish hike' can move FX and bonds opposite the headline rate change."),
            ch("Currency Pegs, Interventions & Credibility", "Defending a currency peg requires credible FX reserves; breaking pegs creates violent discontinuous repricing.",
                "Impossible Trinity: Pick 2 of 3 (Fixed FX, Free Capital, Independent Rates)", "Countries cannot simultaneously fix exchange rates, allow free capital flows, and set domestic interest rates.")
        )),
        VolSpec(8, "Bonds and Interest-Rate Markets", "Pricing, yield curves, duration, convexity, and credit spreads", listOf(
            ch("Bond Pricing & Yield-to-Maturity", "Bond prices move inversely to market interest rates because future coupon cash flows are fixed.",
                "P = Σ C/(1+y)^t + Face/(1+y)^N", "Higher coupons or shorter maturities reduce price sensitivity to yield changes."),
            ch("Macaulay Duration, Modified Duration & Convexity", "Quantify first-order and second-order price changes when yields shift.",
                "ΔP/P ≈ -D_mod·Δy + 0.5·C·(Δy)²", "For example, a bond with modified duration 8 drops roughly 8% if yields jump 100 bps (before positive convexity cushion)."),
            ch("Yield Curve Shapes & Recession Signals", "Compare 2s10s and 3m10y spreads: inversions signal restrictive policy relative to long-term growth expectations.",
                "Slope = Y_10Y - Y_2Y", "Steepenings come in two flavors: 'bull steepener' (short rates plunging) and 'bear steepener' (long yields surging)."),
            ch("Sovereign vs Corporate Credit Spreads", "Investment-grade and high-yield spreads price default probability and liquidity stress above Treasuries.",
                "Credit Spread = Y_corporate - Y_Treasury", "Widening HY spreads frequently lead equity drawdowns by flagging tightening corporate refinancing.")
        )),
        VolSpec(9, "Economic Calendars and Global News", "Surprises, revisions, transmission channels, and headline discipline", listOf(
            ch("Consensus, Surprises & Prior Revisions", "Markets reprice against expected values, not absolute numbers. Always inspect prior-month revisions.",
                "Surprise = (Actual - Consensus) / σ_forecast", "Normalized Z-score surprises help compare sensitivity across CPI, NFP, and PMI releases."),
            ch("News Verification: Confirmed vs Preliminary", "Distinguish official primary-agency documents from anonymous wire rumors and opinion commentary.",
                "Signal Quality = Source Authority × Independently Verified", "Never trade or finalize research off single unconfirmed social-media screenshots."),
            ch("Geopolitics, Tariffs & Supply-Chain Risks", "Map policy shocks through specific import/export exposures, commodity corridors, and currency terms of trade.",
                "Terms of Trade = Export Price Index / Import Price Index", "Energy shocks worsen terms of trade for net importers and improve them for net exporters."),
            ch("Event-Day Volatility & Liquidity Risks", "Spreads widen dramatically seconds before Tier-1 releases as market makers pull resting liquidity.",
                "Expected Move ≈ Price × IV × √(T/365)", "Options implied volatility reflects the market's priced event-day range beforehand.")
        )),
        VolSpec(10, "Technical Analysis", "Trends, S/R, candlesticks, moving averages, oscillators, and limitations", listOf(
            ch("Trends, Market Phases & Candlesticks", "Categorize markets into trending, ranging, accumulation, and distribution phases. Candlesticks summarize OHLC auction battles.",
                "Body = |Close - Open|  |  Range = High - Low", "Always evaluate candlestick patterns within broader location and volume context."),
            ch("Support, Resistance & Supply/Demand Zones", "Levels reflect zones of prior institutional agreement or memory rather than razor-thin magic lines.",
                "Zone Width ≈ k × ATR", "Volatility-adjusted zones prevent false precision on noisy intraday charts."),
            ch("Moving Averages, MACD & Trend Indicators", "SMA weights equally; EMA responds faster to recent data. All moving averages lag price by construction.",
                "EMA_t = α·P_t + (1-α)·EMA_{t-1}, α = 2/(N+1)", "Crossovers excel in sustained trends but whipsaw repeatedly in sideways consolidation."),
            ch("RSI, Stochastic, ADX & Momentum", "Oscillators measure velocity relative to recent history; 'overbought' can persist throughout powerful trends.",
                "RSI = 100 - [100 / (1 + RS)]", "Use ADX to assess trend strength before trusting mean-reversion oscillator extremes."),
            ch("Bollinger Bands, ATR, VWAP & Fibonacci", "Combine volatility envelopes, volume-weighted benchmarks, and retracement ratios objectively — recognizing subjectivity limits.",
                "BB = SMA(20) ± 2·σ(20)", "Band squeezes highlight low-volatility regimes that often precede directional expansion.")
        )),
        VolSpec(11, "Advanced Market Structure", "BOS, CHoCH, liquidity pools, FVGs, order blocks, and critical limitations", listOf(
            ch("Swing Sequences: BOS & CHoCH", "Break of Structure marks trend continuation; Change of Character flags potential phase shift — subjectivity across swing selection is key.",
                "Uptrend: HH + HL  |  Downtrend: LH + LL", "Document explicit objective rules for defining swings to avoid hindsight bias."),
            ch("Liquidity Pools & Stop-Run Concepts", "Equal highs/lows and session extremes concentrate resting orders where rapid sweeps often spark reversals or breakouts.",
                "Sweep ≠ Reversal (Requires Follow-Through)", "Never assume every wick beyond a high is deliberate manipulation; genuine trend breakouts also pierce highs."),
            ch("Fair Value Gaps, Order Blocks & Displacement", "Imbalance candles show aggressive one-sided order flow; evaluate them alongside higher-timeframe macro drivers.",
                "Displacement ≈ Candle Body > 1.5 × ATR", "Unvalidated FVGs frequently fail during high-impact economic news events."),
            ch("Premium/Discount & Multi-Timeframe Alignment", "Higher timeframes (D1/H4) establish structural context; lower timeframes (H1/M15/M5/M1) reveal micro alignment or disagreement.",
                "Equilibrium = (Range High + Range Low) / 2", "Recognize confirmation bias: you can always find a pattern on M1 that supports any bias.")
        )),
        VolSpec(12, "Volatility, Correlation and Intermarket Analysis", "Regimes, covariance, cross-asset linkages, and diversification", listOf(
            ch("Realized vs Implied Volatility", "Historical volatility looks backward; implied volatility (e.g., VIX/MOVE) looks forward via options pricing.",
                "Annualized σ = Periodic σ × √252", "Volatility clusters: calm regimes persist until sudden spikes decay slowly."),
            ch("Pearson Correlation & Covariance", "Measure linear co-movement between assets across rolling windows to spot regime breaks.",
                "ρ = Cov(X,Y) / (σ_X · σ_Y)", "Always compute rolling correlations; static lifetime averages mask crisis spikes."),
            ch("Intermarket Triangles: Bonds, FX, Commodities & Equities", "Trace how shifts in US 2Y/10Y yields transmit simultaneously to USD, Gold, Nasdaq, and Copper/Oil.",
                "Copper/Gold Ratio ≈ Global Growth Sentiment", "Intermarket divergence warns that one market may be mispricing macro developments."),
            ch("Diversification Limits & Crisis Convergence", "Assets uncorrelated during normal growth periods often sell off together during forced deleveraging.",
                "σ_p² = w₁²σ₁² + w₂²σ₂² + 2w₁w₂ρσ₁σ₂", "True diversification requires distinct economic-driver exposures plus strict leverage limits.")
        )),
        VolSpec(13, "Derivatives and Advanced Financial Products", "Futures, forwards, options Greeks, swaps, and hedging mechanics", listOf(
            ch("Futures, Forwards & Margin", "Standardized exchange futures mark-to-market daily; forwards carry bilateral counterparty risk.",
                "Futures Basis = Futures Price - Spot Price", "Basis converges to zero at expiration as delivery approaches."),
            ch("Options Payoffs & Put-Call Parity", "Options create asymmetric nonlinear payoffs separating direction, volatility, and time decay.",
                "C - P = S - K·e^(-rT)", "No-arbitrage links call and put prices strictly for European options sharing strike and expiry."),
            ch("Option Greeks: Delta, Gamma, Theta, Vega", "Sensitivities quantify exposure to spot price, curvature, time decay, and implied volatility.",
                "ΔOption ≈ Δ·ΔS + 0.5·Γ·(ΔS)² + ν·Δσ + Θ·Δt", "Option buyers pay Theta decay in exchange for convexity (Gamma) and capped loss."),
            ch("Interest-Rate Swaps & Corporate Hedging", "Fixed-for-floating swaps allow institutions to transform duration and currency liabilities cleanly.",
                "Swap Rate = Par Yield of Matching Maturity", "Swap spreads reflect bank funding conditions and balance-sheet capacity.")
        )),
        VolSpec(14, "Financial Mathematics and Risk", "Compounding, PV/FV, distributions, regression, and risk of ruin", listOf(
            ch("Time Value of Money: PV, FV & Discounting", "Capital today holds greater value than identical nominal capital tomorrow due to opportunity cost and inflation.",
                "FV = PV × (1 + r/n)^(n·t)", "Continuous compounding converges to PV × e^(rt)."),
            ch("Returns, Log Returns & Expectancy", "Log returns are time-additive; arithmetic returns exceed geometric CAGR by approximately half the variance.",
                "EV = P(win)·AvgWin - P(loss)·AvgLoss", "Positive expectancy does not eliminate losing streaks or variance risk."),
            ch("Distributions, Fat Tails & Normal Approximations", "Financial returns exhibit excess kurtosis (fat tails) and negative skewness compared to Gaussian bell curves.",
                "Z = (x - μ) / σ", "3-sigma and 5-sigma market shocks occur far more frequently than normal distributions predict."),
            ch("Regression, Backtesting & Bias Avoidance", "Guard every quantitative model against look-ahead bias, overfitting, survivorship bias, data leakage, and ignored costs.",
                "y = α + β·x + ε", "Always test hypotheses out-of-sample with realistic spread, commission, and slippage assumptions.")
        )),
        VolSpec(15, "Historical Financial Case Studies", "Stress-testing research discipline against real crisis regimes", listOf(
            ch("2008 GFC & 2023 Banking Stress", "Compare opaque credit contagion (2008) against duration mismatch + digital bank runs (2023).",
                "Leverage = Total Assets / Equity", "At 30x leverage, a mere 3.3% drop in asset value completely wipes out equity."),
            ch("2015 CHF Shock & 2016 Brexit", "Study discontinuous gap risk, central-bank floor breaks, and binary election mispricing.",
                "Gap Loss = Size × |Fill - Stop Price|", "Liquidity evaporates exactly when crowded consensus positions rush the same exit."),
            ch("COVID-19 Shock & 2021–2023 Inflation", "Examine negative oil futures, supply/demand halts, and positive stock-bond correlation shocks.",
                "Real Rate = Fed Funds - Core PCE", "Policy shifts from QE to rapid tightening reshape every discount-rate-sensitive asset."),
            ch("Oil Shocks, Sovereign Debt & Crypto Cycles", "Cross-examine physical scarcity (1973/2022), sovereign solvency (2012), and 80% crypto drawdowns.",
                "Drawdown Discipline > Return Prediction", "Long-term survival depends on limiting tail exposure before crises begin.")
        )),
        VolSpec(16, "Professional Market Research", "Structured scenario writing, evidence weighting, and auditing", listOf(
            ch("Separating Facts, Calculations & Interpretations", "Every professional memo explicitly tags verified facts, computed figures, hypotheses, and unknowns.",
                "Research Integrity = Verifiability + Transparency", "Never disguise speculation or opinion as established empirical fact."),
            ch("Bullish vs Bearish Scenario Architecture", "Evaluating BOTH sides rigorously reduces anchoring and confirmation bias.",
                "Setup Quality = Evidence Clarity - Data Gaps", "Invalidation criteria define precisely when a research thesis becomes outdated."),
            ch("Data Verification & Primary Sourcing", "Prefer official statistical agencies, central banks, audited filings, and timestamped feeds over secondary summaries.",
                "Freshness Check = Now UTC - Data Timestamp", "Never present stale cached quotes or old news as live market information."),
            ch("Research Audits & Process Journals", "Review historical research logs to measure calibration, disciplined invalidation, and blind spots without hindsight bias.",
                "Process Score ≠ Outcome Luck", "A flawed process that got lucky still poses catastrophic future risk.")
        )),
        VolSpec(17, "Research Technology and AI", "OCR, multimodal chart analysis, data pipelines, and AI limits", listOf(
            ch("Multimodal AI & Vision in Financial Research", "AI synthesizes text, formulas, charts, and PDFs quickly — yet can hallucinate unlabeled numbers or misread dense tables.",
                "Trust Level = Verify Against Primary Source", "Treat AI as a rigorous research collaborator, never an unverified oracle."),
            ch("OCR Limitations on Charts & Handwriting", "Automated text extraction accelerates digitization of textbooks and statements while remaining imperfect on small decimals.",
                "Error Risk ∝ Skew / Low Contrast / Handwriting", "Always double-check critical digits (decimal points, minus signs, units) visually."),
            ch("Data Architecture: APIs, Latency & Offline Caches", "Production platforms separate live licensed feeds, local offline caches, and timestamped audit logs.",
                "Never Label Cached Data as Live", "Explicit delay badges protect researchers from acting on stale prices."),
            ch("Security, Privacy & Model Governance", "Zero-trust auth, encrypted transit, API-key hygiene, and explicit human disclaimers protect users and institutions.",
                "Least Privilege = Minimum Required Access", "Keep user documents isolated and provide full account deletion controls.")
        )),
        VolSpec(18, "Financial Intelligence Capstone", "Integrated multi-asset research synthesis and institutional reporting", listOf(
            ch("Multi-Asset Synthesis Framework", "Integrate macro regime, central bank path, bond curve, FX flows, commodities, and equities into one cohesive thesis.",
                "Macro Thesis → Asset Expression → Risk Budget", "Start with the big picture before inspecting granular lower-timeframe charts."),
            ch("Scenario Matrix & Risk Communication", "Communicate bullish, bearish, developing, and no-setup states honestly without inventing fake confidence percentages.",
                "Clarity = Actionable Conditions + Honest Limits", "Clear uncertainty statements elevate rather than weaken research credibility."),
            ch("Capstone Research Report Standards", "Deliver executive summaries, timestamps, sources, evidence comparisons, quantitative checks, and objective research tips.",
                "Complete Report = Fact + Math + Dual Scenarios + Audit", "Exportable, reproducible reports build lasting institutional discipline."),
            ch("Independent Research Governance & Continuous Review", "Build a repeatable annual review cycle covering journal audits, model drift checks, risk limits, and continuing macro study.",
                "Mastery = Discipline × Iteration × Humility", "Markets evolve continuously; structured humility protects capital across every unseen future regime.")
        ))
    )

    val volumes: List<AcademyVolume> by lazy {
        var globalChapter = 1
        volumeSpecs.map { vs ->
            val start = globalChapter
            val builtChapters = vs.specs.map { cs ->
                val chNum = globalChapter++
                AcademyChapter(
                    chapterNumber = chNum,
                    volumeNumber = vs.num,
                    title = cs.title,
                    readingMinutes = 8 + (chNum % 6),
                    beginnerSummary = "${cs.focus} For beginners, focus first on the core cause-and-effect relationship and how it connects to real economic incentives before memorizing terminology.",
                    advancedExplanation = "Institutional Perspective: ${cs.focus} Advanced researchers stress-test assumptions across multiple liquidity regimes, verify whether relationships hold out-of-sample, and monitor cross-asset confirmation rather than relying on a single indicator or narrative. Always distinguish observed empirical evidence from theoretical models and note where live licensed data is absent.",
                    keyFormula = cs.formula,
                    formulaDerivation = cs.derivation,
                    workedExample = cs.worked,
                    historicalExample = cs.historical,
                    tableRows = cs.table,
                    exercisePrompt = "Write a brief 3-sentence research note applying '${cs.title}' to an instrument on your watchlist. Include one supporting fact, one counter-argument, and one missing data point you would check next.",
                    quiz = listOf(
                        QuizQuestion(cs.quizQ, cs.quizOpts, cs.quizAns, cs.quizExp),
                        QuizQuestion(
                            "Which practice best aligns with objective financial research on ${cs.title}?",
                            listOf("Verify primary data and evaluate both bullish and bearish cases", "Ignore timestamps and rely on social media", "Assume historical relationships never change", "Use maximum leverage whenever confident"),
                            0,
                            "Professional research requires verified timestamps, primary sources, and dual-scenario evaluation."
                        ),
                        QuizQuestion(
                            "How should researchers treat uncertainty when applying this concept?",
                            listOf("Explicitly state limitations and missing evidence", "Invent a 95% confidence score", "Hide contradicting indicators", "Delete prior failed analyses"),
                            0,
                            "Honest disclosure of data gaps and uncertainty prevents overconfidence and biased conclusions."
                        )
                    )
                )
            }
            val end = globalChapter - 1
            AcademyVolume(
                volumeNumber = vs.num,
                title = vs.title,
                subtitle = vs.subtitle,
                chapterRange = "Ch. $start–$end",
                chapters = builtChapters
            )
        }
    }

    val totalChapters: Int get() = volumes.sumOf { it.chapters.size }

    fun findChapter(volumeNumber: Int, chapterNumber: Int): AcademyChapter? =
        volumes.firstOrNull { it.volumeNumber == volumeNumber }
            ?.chapters?.firstOrNull { it.chapterNumber == chapterNumber }
}
