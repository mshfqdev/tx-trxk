# tx trxk

An offline-first Android monthly budget and receipt tracker built with Kotlin and Jetpack Compose, focused on groceries and eating out.

- **Download Page:** https://mshfqdev.github.io/tx-trxk/
- **Latest APK (`tx-tc-app.apk`):** https://github.com/mshfqdev/tx-trxk/releases/latest/download/tx-tc-app.apk
- **Releases:** https://github.com/mshfqdev/tx-trxk/releases

## Features

- **100% On-Device Receipt OCR:** Uses Google ML Kit Text Recognition (`com.google.mlkit:text-recognition:16.0.1`) completely offline with no API keys or cloud uploads.
- **Multi-Line Supermarket Parser:** Pairs product names with following barcode, weight, and unit-price lines (e.g. `0.5xRM3/kg RM1.50` or `2100571000421 KG @ 0.184x22.90 4.21`), subtracts per-item negative discount lines automatically, and strips unnecessary SKUs, weights, origin tags, and pack codes.
- **Live Total Verification:** Extracts the printed receipt total and verifies the parsed item sum in real time inside the Receipt Review sheet.
- **8 Spending Categories:** Automatically classifies items into Fresh Groceries, Vegetable Groceries, Fruits, Dry Pantry, Snacks, Beverages, Eating Out, and Other, including local Malaysian snack and dry pantry brands.
- **Overview Dashboard:** Displays monthly spend against your configurable budget cap, symmetric Groceries vs. Eating Out breakdown, an expandable Daily Average card (showing Top 3 Categories and Top 3 Shops when expanded), category bars, and the latest 3 receipts.
- **Insights & Drill-Down:** Filter spending by **Today**, **This Week**, **This Month**, or **This Year**, narrow down via a hierarchical dropdown (**All Items**, **Eating Out**, or **Groceries** and its subcategories), and tap any category card to view and sort all items by Recent, Cost ascending, or Cost descending.
- **Quick Search:** Shows the latest 5 receipts by default and searches across shop name, receipt notes, item name, category, or price.
- **Direct Month-Year Picker:** Tap the month-year header on Overview or Insights to jump directly to any month and year.
- **Private Local Storage:** Persists all receipts, line items, currency symbol, budget cap, and theme preference locally in SQLite (WAL mode) and SharedPreferences.

## Tech Stack

- **Language:** Kotlin 2.3.20
- **UI:** Jetpack Compose (BOM 2026.03.01), Material 3, Antigravity Dark & Light themes, slim frosted-glass bottom navigation bar
- **OCR:** Google ML Kit Text Recognition v2 (on-device bundled Latin model)
- **Storage:** Android SQLite (`SQLiteOpenHelper` with WAL mode and indexed foreign keys)
- **CI/CD:** GitHub Actions (`.github/workflows/release.yml`) runs unit tests, builds `tx-tc-app.apk`, and publishes GitHub Releases on `v*` tags

## Project Structure

```text
app/src/main/kotlin/com/antigravity/budget/
├── MainActivity.kt                  # App shell & slim frosted-glass bottom bar
├── model/BudgetModels.kt            # Domain models, categories, filters, settings
├── ocr/
│   ├── ReceiptOcrEngine.kt          # On-device ML Kit text recognition wrapper
│   ├── ReceiptParser.kt             # Geometry-aware multi-line receipt parser
│   └── ItemCategorizer.kt           # Keyword & local brand category classifier
├── data/
│   ├── BudgetDatabaseHelper.kt      # Local SQLite schema & indices
│   └── BudgetRepository.kt          # Reactive StateFlow repository & preferences
├── domain/SpendingAggregator.kt     # Overview, Insights, and top-merchant analytics
└── ui/
    ├── BudgetViewModel.kt           # App state & OCR/editor orchestration
    ├── theme/                       # Antigravity Dark/Light color & type tokens
    ├── components/                  # BentoCard, CategoryBadge, MonthYearPicker, BarChart
    └── screens/                     # Overview, Search, Scan, Insights, Settings, ReviewSheet
```

## Build & Test

Run all JVM unit tests (including real supermarket receipt regression tests) and build the debug APK:

```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

Install directly onto a connected Android device via ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Roadmap

See [TODO.md](TODO.md) for upcoming enhancements, including optional on-device Gemini Nano parsing via Android AICore.
