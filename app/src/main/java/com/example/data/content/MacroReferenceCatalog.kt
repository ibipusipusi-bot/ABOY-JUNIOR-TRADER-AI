package com.example.data.content

import com.example.data.model.CaseStudy
import com.example.data.model.EconomicEvent
import com.example.data.model.NewsBrief

object MacroReferenceCatalog {

    val researchCommands: List<Pair<String, String>> = listOf(
        "FULL MARKET INTELLIGENCE" to "Provide a structured FULL MARKET INTELLIGENCE briefing covering global FX, commodities, indices, bonds, and digital assets. Distinguish verified live feeds from unavailable licensed exchange feeds.",
        "SCAN ALL MARKETS" to "Run a SCAN ALL MARKETS research overview highlighting which asset classes show asymmetric macro or technical catalysts right now, clearly stating data limitations.",
        "DAILY MARKET REPORT" to "Generate a structured DAILY MARKET REPORT template filled with our verified reference rates, key macro drivers, bullish and bearish scenarios, and risk checklist.",
        "H4 MARKET REPORT" to "Conduct an H4 MARKET REPORT framework evaluation focusing on swing structure, higher-timeframe alignment (D1 vs H4), and invalidation concepts. Do not invent intraday candles.",
        "ECONOMIC CALENDAR" to "Summarize the critical high-impact economic calendar releases (CPI, PCE, PPI, NFP, GDP, PMI, Central Bank rates, Treasury auctions) and explain their cross-asset transmission mechanisms.",
        "NEWS ANALYSIS" to "Deliver a NEWS ANALYSIS framework explaining how to separate confirmed institutional releases from preliminary reporting across central banks, tariffs, geopolitics, and energy supply.",
        "MARKET SHIFT" to "Evaluate signs of a macroeconomic or structural MARKET SHIFT (regime change in inflation, yield curve, volatility, or D1/H4 structure) and explain confirmation vs false-break risk.",
        "GENERATE SETUP ANALYSIS" to "GENERATE SETUP ANALYSIS for educational study comparing bullish and bearish scenarios, confirmation conditions, invalidation concepts, and missing live data.",
        "REVIEW MY RESEARCH" to "Help me REVIEW MY RESEARCH objectively: audit for confirmation bias, missing macro drivers, look-ahead bias, overfitting, and ignored transaction costs.",
        "DATA VERIFICATION" to "Perform a DATA VERIFICATION checklist explaining how to cross-check market quotes, ECB/FRED official prints, timestamps, and revision histories.",
        "PREVIOUS ANALYSIS AUDIT" to "Walk through a PREVIOUS ANALYSIS AUDIT scorecard measuring hypothesis accuracy, invalidation respect, process discipline, and hindsight-bias traps."
    )

    val economicEvents: List<EconomicEvent> = listOf(
        EconomicEvent(
            id = "cpi",
            name = "Consumer Price Index (CPI)",
            country = "United States / Global",
            currency = "USD",
            category = "Inflation",
            schedulePattern = "Monthly (~10th–15th, 13:30 UTC)",
            importance = "HIGH",
            typicalSource = "U.S. Bureau of Labor Statistics (BLS)",
            previousExample = "Verify on BLS.gov",
            forecastNote = "Consensus published via primary dealers",
            actualStatus = "Reference Guide — Check live official release",
            revisionNote = "Annual seasonal-adjustment revisions each February",
            marketImpactExplanation = "Hotter-than-expected Core CPI pushes Treasury yields higher, strengthens USD, pressures non-yielding gold and long-duration growth stocks. Cooler prints often ease rate expectations."
        ),
        EconomicEvent(
            id = "pce",
            name = "Core PCE Price Index",
            country = "United States",
            currency = "USD",
            category = "Inflation",
            schedulePattern = "Monthly (last week, 13:30 UTC)",
            importance = "HIGH",
            typicalSource = "Bureau of Economic Analysis (BEA)",
            previousExample = "Verify on BEA.gov",
            forecastNote = "Federal Reserve's preferred inflation gauge",
            actualStatus = "Reference Guide — Check live official release",
            revisionNote = "Prior months revised simultaneously with personal income",
            marketImpactExplanation = "Accounts for consumer substitution effects. Strongly shapes FOMC dot-plot expectations and 2-year Treasury yields."
        ),
        EconomicEvent(
            id = "ppi",
            name = "Producer Price Index (PPI)",
            country = "United States / Eurozone",
            currency = "USD",
            category = "Inflation",
            schedulePattern = "Monthly (mid-month)",
            importance = "MEDIUM",
            typicalSource = "U.S. BLS / Eurostat",
            previousExample = "Verify official print",
            forecastNote = "Leading input to PCE components (healthcare, airfare)",
            actualStatus = "Reference Guide — Check live official release",
            revisionNote = "Revised over subsequent 4 months",
            marketImpactExplanation = "Tracks wholesale pipeline price pressure. Markets parse sub-components that feed directly into Core PCE estimates."
        ),
        EconomicEvent(
            id = "nfp",
            name = "Non-Farm Payrolls (NFP) & Unemployment",
            country = "United States",
            currency = "USD",
            category = "Employment",
            schedulePattern = "First Friday monthly (13:30 UTC)",
            importance = "HIGH",
            typicalSource = "U.S. BLS Employment Situation",
            previousExample = "Verify on BLS.gov",
            forecastNote = "Watch payrolls, unemployment rate, & avg hourly earnings",
            actualStatus = "Reference Guide — Check live official release",
            revisionNote = "Two-month net revisions often move markets more than headline",
            marketImpactExplanation = "Drives sharp volatility across EUR/USD, USD/JPY, Gold, and SPX as markets reprice Fed policy, recession odds, and wage-push inflation."
        ),
        EconomicEvent(
            id = "fomc",
            name = "Central Bank Rate Decision (FOMC / ECB / BoE / BoJ)",
            country = "Global Major Central Banks",
            currency = "USD/EUR/GBP/JPY",
            category = "Monetary Policy",
            schedulePattern = "Every 6–8 weeks",
            importance = "HIGH",
            typicalSource = "Federal Reserve, ECB, Bank of England, Bank of Japan",
            previousExample = "Verify official central bank site",
            forecastNote = "Statement tone + press conference + SEP/projections",
            actualStatus = "Reference Guide — Check official announcement",
            revisionNote = "Meeting minutes released 3–4 weeks later",
            marketImpactExplanation = "Forward guidance and balance-sheet policy (QT/QE) frequently drive bigger multi-week trends than the policy rate change itself."
        ),
        EconomicEvent(
            id = "gdp",
            name = "Gross Domestic Product (GDP)",
            country = "US / EU / UK / JP / CN",
            currency = "MULTI",
            category = "Growth",
            schedulePattern = "Quarterly (Advance, Preliminary, Final)",
            importance = "HIGH",
            typicalSource = "BEA / Eurostat / ONS / NBS",
            previousExample = "Verify official statistics agency",
            forecastNote = "Real annualized QoQ vs YoY growth",
            actualStatus = "Reference Guide — Check official print",
            revisionNote = "Three sequential releases with benchmark revisions",
            marketImpactExplanation = "Lagging but authoritative indicator of economic cycle, corporate earnings backdrop, and fiscal debt-to-GDP trajectory."
        ),
        EconomicEvent(
            id = "pmi",
            name = "Purchasing Managers' Index (PMI — Mfg & Services)",
            country = "Global",
            currency = "MULTI",
            category = "Leading Activity",
            schedulePattern = "Start of month (Flash & Final)",
            importance = "MEDIUM",
            typicalSource = "ISM / S&P Global",
            previousExample = "50.0 expansion/contraction threshold",
            forecastNote = "Track new orders, prices paid, and employment sub-indices",
            actualStatus = "Reference Guide — Check official release",
            revisionNote = "Flash estimates revised in Final release",
            marketImpactExplanation = "Timely leading gauge of corporate demand; sustained readings below 50 warn of cyclical contraction."
        ),
        EconomicEvent(
            id = "auctions",
            name = "US Treasury Bond Auctions (10Y / 30Y)",
            country = "United States",
            currency = "USD",
            category = "Fixed Income",
            schedulePattern = "Monthly / Quarterly Refunding",
            importance = "MEDIUM",
            typicalSource = "U.S. TreasuryDirect",
            previousExample = "Watch tail (bps), bid-to-cover, indirect bidders",
            forecastNote = "Measures real market appetite for sovereign debt",
            actualStatus = "Reference Guide — Check TreasuryDirect.gov",
            revisionNote = "No revisions; final auction stop yield",
            marketImpactExplanation = "Weak demand (large tail) spikes bond yields, pressures equities and EM FX, and highlights fiscal supply pressure."
        ),
        EconomicEvent(
            id = "retail",
            name = "Retail Sales & Control Group",
            country = "US / UK / Eurozone",
            currency = "MULTI",
            category = "Consumer",
            schedulePattern = "Monthly (mid-month)",
            importance = "MEDIUM",
            typicalSource = "U.S. Census Bureau / ONS",
            previousExample = "Verify official print",
            forecastNote = "Control group feeds directly into GDP consumption",
            actualStatus = "Reference Guide — Check official release",
            revisionNote = "Prior month often revised significantly",
            marketImpactExplanation = "Tracks consumer resilience — roughly 68–70% of US economic output. Strong prints lift yields and cyclicals."
        ),
        EconomicEvent(
            id = "trade",
            name = "Trade Balance & Current Account",
            country = "US / DE / CN / JP",
            currency = "MULTI",
            category = "External",
            schedulePattern = "Monthly",
            importance = "LOW",
            typicalSource = "National Customs / Statistical Agencies",
            previousExample = "Verify official release",
            forecastNote = "Monitors net exports, tariffs, and FX demand",
            actualStatus = "Reference Guide — Check official print",
            revisionNote = "Updated with goods/services revisions",
            marketImpactExplanation = "Structural current-account surpluses vs deficits shape long-term equilibrium currency valuation and tariff vulnerability."
        )
    )

    val newsIntelligenceFrameworks: List<NewsBrief> = listOf(
        NewsBrief(
            id = "cb_framework",
            title = "Central Bank Policy Divergence Research Guide",
            category = "Monetary Policy",
            source = "Official Institutional Framework (Fed / ECB / BoJ / BoE)",
            publishedLabel = "Evergreen Reference · Not breaking news",
            status = "EDUCATIONAL ANALYSIS",
            summary = "Always cross-check headline rate decisions against the policy statement, dot-plot medians, press conference Q&A, and 2Y sovereign yield repricing before forming a directional hypothesis.",
            marketsAffected = listOf("EUR/USD", "USD/JPY", "XAU/USD", "US02Y")
        ),
        NewsBrief(
            id = "geo_tariff",
            title = "Tariffs, Sanctions & Supply-Chain Shock Checklist",
            category = "Geopolitics",
            source = "Macro Risk Research Library",
            publishedLabel = "Evergreen Reference · Verify current events",
            status = "EDUCATIONAL ANALYSIS",
            summary = "Distinguish enacted executive orders/legislation from campaign proposals or anonymous leaks. Trade barriers typically boost domestic FX near-term while raising input inflation and weighing on export indices.",
            marketsAffected = listOf("USD/CNH", "USD/MXN", "DAX", "ZC")
        ),
        NewsBrief(
            id = "energy_opec",
            title = "Energy Supply & OPEC+ Production Briefings",
            category = "Energy",
            source = "EIA / IEA / OPEC Official Releases",
            publishedLabel = "Evergreen Reference · Check weekly EIA",
            status = "CONFIRMED SOURCE GUIDE",
            summary = "Separate headline quota targets from actual compliance and export tanker flows. Track US EIA weekly crude inventories alongside global crack spreads to gauge real demand vs supply shocks.",
            marketsAffected = listOf("WTI", "BRENT", "USD/CAD", "USD/NOK")
        ),
        NewsBrief(
            id = "election_risk",
            title = "Elections & Fiscal Deficit Volatility Framework",
            category = "Government Policy",
            source = "Sovereign Debt Research Guide",
            publishedLabel = "Evergreen Reference · Check official calendars",
            status = "PRELIMINARY VS CONFIRMED GUIDE",
            summary = "Before assuming market reactions to election polls, examine implied FX/bond volatility, sovereign CDS spreads, and whether fiscal spending plans alter long-end Treasury issuance expectations.",
            marketsAffected = listOf("US10Y", "EUR/GBP", "SPX", "GBP/USD")
        )
    )

    val caseStudies: List<CaseStudy> = listOf(
        CaseStudy(
            id = "gfc_2008",
            title = "2008 Global Financial Crisis",
            period = "2007–2009",
            assetClasses = "Equities, MBS, Credit, USD, JPY, Gold",
            triggerSummary = "Subprime mortgage delinquencies exposed extreme leverage and opaque structured credit (CDOs) across globally interconnected banks.",
            timeline = listOf(
                "Feb–Aug 2007: Subprime lenders fail; BNP Paribas freezes redemptions.",
                "Mar 2008: Bear Stearns emergency rescue by JPMorgan & Federal Reserve.",
                "Sep 2008: Lehman Brothers files bankruptcy; money-market fund breaks the buck.",
                "Oct 2008–Mar 2009: TARP, coordinated central bank rate cuts, and QE1 launched."
            ),
            marketImpact = "S&P 500 fell ~57% peak-to-trough. Global USD funding squeeze drove parabolic USD and JPY strength as carry trades unwound; credit spreads exploded.",
            quantitativeLesson = "Correlations converge toward 1.0 during liquidity crises. Value-at-Risk (VaR) built on calm regimes dramatically underestimates fat-tail drawdowns.",
            sources = "Federal Reserve History; Financial Crisis Inquiry Commission (FCIC) Report (2011)."
        ),
        CaseStudy(
            id = "chf_2015",
            title = "Swiss Franc Shock of 2015",
            period = "January 15, 2015",
            assetClasses = "EUR/CHF, USD/CHF, Swiss Equities, Brokers",
            triggerSummary = "The Swiss National Bank abruptly scrapped its 1.2000 EUR/CHF currency floor without advance warning ahead of ECB QE.",
            timeline = listOf(
                "Sep 2011: SNB establishes 1.20 EUR/CHF floor to stop deflationary appreciation.",
                "Jan 12, 2015: SNB officials publicly reaffirm commitment to the floor.",
                "Jan 15, 2015 (09:30 UTC): Floor removed instantly; negative rates cut to -0.75%."
            ),
            marketImpact = "EUR/CHF gapped nearly 30% within minutes as liquidity vanished completely, creating massive negative-balance losses for leveraged traders and brokerages.",
            quantitativeLesson = "Fixed price stops cannot protect against discontinuous gap risk during central-bank regime breaks. Tail-risk stress testing is mandatory.",
            sources = "Swiss National Bank Press Release (15 Jan 2015); BIS Quarterly Review."
        ),
        CaseStudy(
            id = "brexit_2016",
            title = "UK Brexit Referendum (2016)",
            period = "June 23–24, 2016",
            assetClasses = "GBP/USD, EUR/GBP, FTSE, Gilts, Gold",
            triggerSummary = "Unexpected 51.9% Leave vote contradicted pre-referendum financial market pricing and late polling averages.",
            timeline = listOf(
                "Jun 23 evening: GBP/USD rallied near 1.50 on optimistic Remain expectations.",
                "Jun 24 early hours: Early Sunderland results triggered sharp sterling repricing.",
                "Jun 24 close: GBP/USD experienced one of its largest single-day drops on record."
            ),
            marketImpact = "GBP/USD plunged ~11% intraday from peak to trough; UK bank stocks sank while Gold and safe-haven Gilts surged.",
            quantitativeLesson = "Binary political events create asymmetric implied-volatility pricing where consensus probability estimates can misprice surprise outcomes.",
            sources = "Bank of England Financial Stability Report (2016); UK Electoral Commission."
        ),
        CaseStudy(
            id = "covid_2020",
            title = "COVID-19 Global Liquidity Shock",
            period = "Feb–Apr 2020",
            assetClasses = "Equities, WTI Oil, Treasuries, USD, Crypto",
            triggerSummary = "Global lockdowns triggered a simultaneous sudden stop in supply and demand, sparking a worldwide 'dash for cash'.",
            timeline = listOf(
                "Feb 19–Mar 23, 2020: Fastest 34% equity bear market in S&P 500 history.",
                "Mar 2020: Even US Treasuries briefly sold off during forced deleveraging before Fed intervention.",
                "Apr 20, 2020: Front-month May WTI crude futures settled negative (-$37.63/bbl) on storage exhaustion."
            ),
            marketImpact = "Unprecedented monetary and fiscal stimulus reversed risk assets sharply over Q2–Q4 2020 while launching multi-year inflation risks.",
            quantitativeLesson = "Futures physical delivery mechanics matter: commodity prices can go negative when storage capacity hits hard physical limits.",
            sources = "Federal Reserve Monetary Policy Report (2020); CME Group WTI Notice."
        ),
        CaseStudy(
            id = "inflation_2022",
            title = "2021–2023 Inflation & Tightening Cycle",
            period = "2021–2023",
            assetClasses = "Bonds, Equities, DXY, USD/JPY, Crypto",
            triggerSummary = "Post-pandemic stimulus, supply bottlenecks, and the 2022 energy shock drove multi-decade-high inflation, forcing historic rate hikes.",
            timeline = listOf(
                "2021: Central banks describe inflation as 'transitory' while CPI climbs steadily.",
                "Mar 2022–Jul 2023: Federal Reserve raises rates over 500 bps at rapid pace.",
                "2022: Rare simultaneous double-digit drop in both stocks and long-duration Treasuries."
            ),
            marketImpact = "60/40 stock-bond diversification temporarily broke down as inflation shifted stock-bond correlation from negative to positive.",
            quantitativeLesson = "Modified duration measures bond interest-rate sensitivity accurately for small shifts, while convexity adjusts for large yield shocks.",
            sources = "U.S. BLS CPI Archives; Federal Reserve FOMC Historical Statements."
        ),
        CaseStudy(
            id = "banks_2023",
            title = "2023 Regional Banking Stress",
            period = "March 2023",
            assetClasses = "US Regional Banks, 2Y Treasury, Gold, BTC",
            triggerSummary = "Rapid rate hikes created large unrealized mark-to-market losses on long-duration bonds held by concentrated uninsured-deposit banks.",
            timeline = listOf(
                "Mar 8–10, 2023: Rapid digital bank run hits Silicon Valley Bank; FDIC steps in.",
                "Mar 12, 2023: Fed launches Bank Term Funding Program (BTFP).",
                "Mar 19, 2023: UBS agrees to acquire Credit Suisse in Swiss-brokered rescue."
            ),
            marketImpact = "US 2Y Treasury yield logged its steepest 3-day plunge since 1987 as traders priced immediate policy relief; gold and Bitcoin rallied.",
            quantitativeLesson = "Asset-liability duration mismatch and uninsured deposit concentration can trigger solvency crises within hours in the mobile-banking era.",
            sources = "Federal Reserve SVB Post-Mortem Review (Apr 2023); SNB/FINMA Statements."
        ),
        CaseStudy(
            id = "oil_shocks",
            title = "Historical Oil Shocks (1973, 1979, 2022)",
            period = "1973–2022",
            assetClasses = "Crude Oil, CPI, Bonds, Equities, FX",
            triggerSummary = "Geopolitical embargoes, revolutions, and wars abruptly curtailed energy supply while demand remained inelastic short term.",
            timeline = listOf(
                "1973: OPEC embargo quadruples oil prices, triggering global stagflation.",
                "1979: Iranian Revolution spurs second supply spike and Volcker tightening.",
                "2022: Europe LNG/gas and Brent crude spike following Ukraine invasion."
            ),
            marketImpact = "Energy importers (EUR, JPY) suffered severe terms-of-trade deterioration while energy exporters (CAD, NOK) outperformed.",
            quantitativeLesson = "Supply-driven stagflation creates the hardest central-bank tradeoff: tightening slows growth, easing risks entrenching inflation.",
            sources = "Federal Reserve History; IEA Historical Energy Data."
        ),
        CaseStudy(
            id = "gold_events",
            title = "Major Gold Regime Events (1971, 1980, 2011, 2020)",
            period = "1971–Present",
            assetClasses = "Gold, Real Yields, USD, Miners",
            triggerSummary = "Gold's pricing transitioned from fixed convertibility to a floating macro asset driven by real interest rates, FX reserves, and fiscal credibility.",
            timeline = listOf(
                "Aug 1971: Bretton Woods gold window closed; free-floating fiat era begins.",
                "Jan 1980: Gold peaks near $850 before Volcker drives real yields strongly positive.",
                "2011–2015: Post-GFC peak gives way as tapering raises US real yields.",
                "2022–Present: Central-bank reserve diversification partially decouples gold from real yields."
            ),
            marketImpact = "Illustrates how long-term structural buyers (central banks) can shift historical regression relationships.",
            quantitativeLesson = "Regime stability must never be assumed permanently: historical inverse correlations can evolve when buyer composition changes.",
            sources = "World Gold Council; Federal Reserve History (Bretton Woods)."
        ),
        CaseStudy(
            id = "fx_crises",
            title = "Emerging-Market Currency Crises (1997 Asia, 1998 Russia)",
            period = "1997–1998",
            assetClasses = "EM FX, Sovereign Debt, Commodities, Global Credit",
            triggerSummary = "Fixed exchange-rate pegs combined with large foreign-currency corporate debt collapsed once FX reserves were exhausted.",
            timeline = listOf(
                "Jul 1997: Thailand floats the baht, triggering regional Asian contagion.",
                "Aug 1998: Russia defaults on domestic debt and devalues the ruble.",
                "Sep 1998: LTCM hedge-fund collapse forces Fed-coordinated rescue."
            ),
            marketImpact = "Currency pegs broke violently; debt denominated in USD exploded in local-currency terms, deepening contractions.",
            quantitativeLesson = "Monitor FX reserves vs short-term external debt, current-account deficits, and currency mismatches ('original sin').",
            sources = "IMF Working Papers on 1997 Asian Crisis; BIS Annual Reports."
        ),
        CaseStudy(
            id = "euro_debt",
            title = "European Sovereign Debt Crisis",
            period = "2010–2012",
            assetClasses = "EUR, Italian/Spanish/Greek Bonds, Bank Stocks",
            triggerSummary = "Shared monetary policy without fiscal union exposed sovereign-bank doom loops as Greek deficits forced restructuring.",
            timeline = listOf(
                "2010: Greek bailout triggers sharp widening in peripheral bond spreads.",
                "2011–2012: Contagion spreads to Italy, Spain, Ireland, and Portugal.",
                "Jul 2012: ECB President Draghi pledges 'whatever it takes' (OMT framework)."
            ),
            marketImpact = "EUR/USD depreciated sharply while Bund yields fell to record lows; credible central-bank backstop stabilized spreads immediately.",
            quantitativeLesson = "Credit risk on sovereign bonds can re-emerge rapidly when the issuer cannot independently print its debt currency.",
            sources = "ECB Speeches Archive (26 Jul 2012); European Stability Mechanism History."
        ),
        CaseStudy(
            id = "crypto_cycles",
            title = "Cryptocurrency Market Cycles (2013, 2017, 2021, 2022)",
            period = "2013–Present",
            assetClasses = "BTC, ETH, Stablecoins, DeFi, Global Liquidity",
            triggerSummary = "Repeated boom-bust cycles shaped by halving supply shocks, retail/institutional leverage, global liquidity, and counterparty failures.",
            timeline = listOf(
                "2013–2014: Early retail surge followed by Mt. Gox exchange collapse.",
                "2017–2018: ICO boom reverses sharply as global policy tightens.",
                "2021–2022: Institutional cycle ends amid Fed hikes, Terra/Luna & FTX failures."
            ),
            marketImpact = "Drawdowns of 70–85% historically recurred even inside multi-year adoption uptrends.",
            quantitativeLesson = "High volatility demands severe position-sizing discipline and zero counterparty complacency on custody and stablecoin reserves.",
            sources = "Public Blockchain Ledgers; U.S. Bankruptcy Court Filings (FTX, 2022–2023)."
        )
    )
}
