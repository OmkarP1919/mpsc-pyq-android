# MPSC PYQ — Smart Previous Year Test Android App

Production-grade, offline-first Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database**, **DataStore**, **Navigation Compose**, and **Kotlinx Serialization**.

## Bundled Question Bank (`bankVersion: 2`)
Extracted from the supplied 557-page MPSC Group B & Group C Prelims compilation (`2017–2024`, all Set A booklets, `100 Qs / 100 marks / 60 min / -0.25 negative marking`):

- **14 Exam Papers:**
  - **Group B:** 2017, 2018, 2019, 2020, 2021, 2022, 2024
  - **Group C:** 2017 (ESI), 2018, 2019, 2021, 2022, 2024
  - **Combined Group B & C:** 2023 (shown under both tabs)
- **1,323 Extracted Questions (0 duplicates):**
  - `1,128` **VERIFIED** (clean bilingual/single-language text + 4 options + official Set A answer key)
  - `163` **UNCLEAR_OCR** (flagged in-app under the **Unclear OCR** filter with exact PDF page number)
  - `32` **MISSING_KEY** (officially cancelled `#` by MPSC; excluded from negative marking and scoring)
- **1,323 Bilingual Explanations & Solutions:**
  - Every question includes a concise English + Marathi study explanation aligned to the official MPSC Set A answer key (with step-by-step math/reasoning where applicable).
  - *Note:* The original PDF contains question papers and official answer keys without printed explanations. These are AI-generated study explanations; cancelled (`#`), diagram-dependent, and key-nuance items are transparently flagged instead of guessing.
- **Refined MPSC Subject Distribution:** General Science (202), Economics (200), Current Affairs (198), History (191), Geography (188), Indian Polity (144), Reasoning (119), Mathematics (81).

See [EXTRACTION_AUDIT.md](EXTRACTION_AUDIT.md) for the full paper-by-paper breakdown and missing question numbers.

## Key Features
- **Group B & Group C Mock Tests (2017–2024)** with year filtering, per-paper duration, marks, negative marking, attempt status, and best score.
- **Realistic CBT Exam Engine:** Background-safe countdown timer (`deadlineEpochMs`), 5-state question palette bottom sheet, Mark for Review, Clear Response, Save & Next, pre-submission summary dialog, auto-submit on expiry, and resume unfinished test across restarts.
- **Scorecard & PDF Export:** Exact negative-marking calculation (cancelled/unverified keys safely excluded), Donut chart, subject-wise breakdown, and offline `PdfDocument` scorecard export.
- **Detailed Question Analysis:** Filter by All / Correct / Incorrect / Unattempted / Marked for Review, view time spent, read/edit bilingual explanations, bookmark, and add personal notes.
- **Subject-wise Practice & Mistake Notebook:** Practice Mode (instant feedback) and Exam Mode (timed), Year/Group/Attempted filters, Random Practice, Bookmarks, and Mistake Notebook drills.
- **Performance Analytics:** Real-data Score Progression & Accuracy Trend charts, overall distribution donut, strongest/weakest subjects, and actionable insights.
- **Question Bank & Verification Editor:** Search Marathi/English text, filter by verification status (`Verified`, `Unclear OCR`, `Cancelled / No Key`), edit/verify/publish questions, and import/export JSON backups.
- **Bilingual UI & Theming:** English and Marathi (`मराठी`) UI with Devanagari-friendly line heights, plus System / Light / Dark Material 3 themes.

## Download & Install APK
Grab the latest APK directly from the **Releases** page on GitHub, or install via ADB:
```bash
adb install -r MPSC-PYQ-v1.0.0.apk
```

## Build from Source
Requires JDK 17+, Gradle 8.8+, and Android SDK 35.
```bash
gradle testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
