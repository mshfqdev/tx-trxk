# tx trxk — TODO

## OCR Parser Improvements (`ReceiptParser.kt`)

- [x] **Multi-line item buffer**: Replaced the single `pendingItemName` variable with a buffer that accumulates wrapped product names, skips pure barcode/SKU lines in between, and binds them when the price line appears 1–2 lines below.
- [x] **Standalone price-line pairing & item discounts**: Paired SKU/weight/unit-price lines with buffered item names and subtracted per-item negative discount lines (e.g. `-1.50`) from the preceding item.
- [x] **Clean up embedded IDs, weights, and quantities**: Stripped 13-digit barcodes, weights (`275G`, `1.3KG`), origin tags (`(MYS)`, `(AUS)`), pack/shelf codes (`K5`, `P15`, `P40`, `XL`, `PACK`), and inline prices, plus added local Malaysian snack & dry pantry brands in `ItemCategorizer.kt`.
- [ ] **Tilt-aware row clustering**: Basic 0.72x line-height tolerance is in place; implement full slope-based row alignment or deskewing if angled receipt photos cause row-splitting bugs.
- [x] **Regression unit tests & total verification**: Added both real Jaya Grocer receipts to `ReceiptParserTest.kt` and added live printed-total verification in `ReceiptReviewSheet.kt`.

## Optional On-Device AI Parsing

- [ ] **Gemini Nano via Android AICore (Optional)**: Check AICore / Gemini Nano availability at runtime; on supported flagship devices, pass raw ML Kit OCR text to Gemini Nano locally to extract structured JSON (item name, category, total price) for messy or abbreviated receipts, with automatic fallback to the rule-based `ReceiptParser` on unsupported or budget phones.
