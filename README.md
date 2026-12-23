# ABOY JUNIOR TRADER AI

Complete Android Financial Education, Multimodal AI Research & Market Intelligence Platform built with Kotlin, Jetpack Compose, Material 3, Firebase AI Logic (Gemini), Firebase Auth (Google Sign-In), Cloud Firestore, Room offline caching, DataStore, ML Kit OCR, OkHttp, and Android PDF export.

## Core Modules
- **Home Hub**: Hero banner, verified public market pulse sparklines, 11 command shortcuts, intelligence workbench tiles, Academy progress tracker, recent reports, and watchlist preview.
- **Global Markets**: 68+ instruments across FX Majors/Minors/Exotics, Precious Metals, Energy, Agriculture, Global Indices, Equities, Bonds, and Crypto/Stablecoins. Pulls live public ECB FX rates (Frankfurter) and CoinGecko spot data with timestamps and honest licensing disclosures for exchange-licensed assets.
- **Mandatory Market Scenario Engine**: Uses structured Gemini JSON output (`Schema.obj`) evaluating Bullish/Bearish scenarios, HTF/LTF alignment (D1–M1), fundamentals, technicals, volatility, missing info, confirmation/invalidation concepts, and research tips without inventing confidence scores or trade execution orders.
- **AI Assistant & Scanner**: Streaming multi-turn Gemini chat with persistent Firestore history, feedback, multi-image gallery upload (`PickVisualMedia`), camera capture (`FileProvider` + runtime `CAMERA` permission), PDF page rendering (`PdfRenderer`), rotate/crop controls, and on-device ML Kit OCR.
- **Trading Academy**: 18 Volumes and 74 Chapters covering beginner & advanced explanations, mathematical formulas & derivations, worked examples, historical context, data tables, exercises, graded exams, bookmarks, glossary, and Room offline downloads.
- **Quantitative Research Lab**: Local calculators for Returns, Compounding/PV/Discounting, FX & Pip Value, Volatility/StdDev, Correlation/Covariance/Regression, Bond Price/Duration/Convexity, Drawdown/Normal CDF/EV, and Educational Backtest Audit with bias warnings.
- **Reports & PDF Export**: Cloud + Room offline report archive with formatted Android `PdfDocument` export & sharing via `FileProvider`.
- **Macro, News & History**: Economic calendar guide (CPI, PCE, PPI, NFP, GDP, PMI, Central Banks, Treasury Auctions), global news verification frameworks, and 11 historical crisis case studies.

## Security & Architecture
- **No hardcoded API keys**: Gemini runs through Firebase AI Logic + App Check.
- **Zero-trust Firestore rules**: `/firestore.rules` enforces strict owner isolation under `/users/{userId}/...` verified by `firestore.test.js` against the Firestore emulator.
- **Offline honesty**: Offline cached quotes and lessons are explicitly labeled and never presented as live data.

## Optional Extensions Requiring External Configuration
- Exchange-licensed intraday OHLC feeds (Metals, Energy, Agriculture, Global Indices, Equities, Bonds).
- Firebase Cloud Messaging (FCM) server-side push triggers for live event alerts.
