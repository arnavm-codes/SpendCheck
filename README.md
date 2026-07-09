  ______                                __   ______  __                    __       
.' ____ \                              |  ].' ___  |[  |                  [  |  _   
| (___ \_|_ .--.   .---.  _ .--.   .--.| |/ .'   \_| | |--.  .---.  .---.  | | / ]  
 _.____`.[ '/'`\ \/ /__\\[ `.-. |/ /'`\' || |        | .-. |/ /__\\/ /'`\] | '' <   
| \____) || \__/ || \__., | | | || \__/  |\ `.___.'\ | | | || \__.,| \__.  | |`\ \  
 \______.'| ;.__/  '.__.'[___||__]'.__.;__]`.____ .'[___]|__]'.__.''.___.'[__|  \_] 
         [__|                                                                       
# SpendCheck

A native Android prototype that passively reads transaction SMS (bank debits/credits, UPI
payments, etc.) and turns them into a local, on-device expense/income tracker — with a
list view, charts, and manual editing.

Built for personal use and sideloaded as an APK; not published to the Play Store.

## Core principles

- **Fully offline.** No network calls of any kind. The app never requests the `INTERNET`
  permission, so Android itself blocks any attempt to reach the network even if the code
  tried to. All parsing and storage happens entirely on-device.
- **Lightweight.** No background services, no polling, no scheduled jobs (no WorkManager).
  The app is idle — zero CPU/battery usage — except when actively processing an incoming
  SMS or when you have the app open.
- **Color-coded at a glance.** Credited/received transactions are shown in **green**,
  debited/spent transactions in **red**, consistently across the list, add/edit screen,
  and charts.

## Current features

- **SMS-based transaction detection**
  - Real-time capture of new SMS via a `BroadcastReceiver` (wakes only when a message
    arrives; no persistent process).
  - One-time backfill scan of the existing SMS inbox on first launch, so historical
    transactions are picked up too.
  - Runtime permission request (`RECEIVE_SMS`, `READ_SMS`) with an in-app rationale
    dialog shown before the system prompt.
- **Regex-based local parser**
  - Extracts amount, transaction type (credit/debit), and sender/merchant name from
    common Indian bank/UPI SMS formats (generic UPI debit/credit, bank account
    debit/credit, UPI sent/received, credit card spend).
  - Rule-based design (`SmsPatternRule` list) — new SMS formats can be added as
    additional rules without touching the parsing logic itself.
  - Keyword pre-filter to skip OTPs and other non-transaction SMS cheaply.
- **Local storage**
  - Room (SQLite) database, fully on-device.
  - Duplicate protection so the real-time receiver and backfill scan never double-insert
    the same message.
- **Transaction list screen**
  - Scrollable, color-coded list (green credit / red debit) with amount, sender, and date.
  - Reactive updates via Kotlin Flow — new transactions appear automatically.
- **Manual add / edit / delete**
  - Since automatic parsing won't catch everything, any transaction can be added,
    edited, or deleted by hand.
- **Charts & summary screen**
  - Monthly income vs. spend bar chart (grouped, credit vs. debit, last 6 months).
  - Top senders/merchants by spend.
  - Built with a small dependency-free Canvas-based chart (see note below).
- **Settings screen**
  - Light / Dark / System theme toggle, defaulting to the system setting.
  - Material 3 dynamic theming (Android 12+ "Material You" color extraction where
    available).

## Tech stack

| Layer            | Choice                                                   |
|-------------------|----------------------------------------------------------|
| Language          | Kotlin                                                    |
| Build             | Gradle (Kotlin DSL), minSdk 26, targetSdk 36              |
| UI                | Jetpack Compose + Material 3                              |
| Navigation        | Navigation Compose                                        |
| Storage           | Room (SQLite), local only                                 |
| Async             | Kotlin Coroutines + Flow                                  |
| SMS ingestion     | `BroadcastReceiver` (real-time) + `ContentResolver` (backfill) |
| Parsing           | Local regex-based rule engine, no ML/cloud                |
| Charts            | Hand-rolled Compose `Canvas` bar chart                     |
| Dependency injection | None — manual wiring only                              |
| Background jobs   | None — no `WorkManager`, no scheduled tasks                |

### Note on charts

The original plan was to use [Vico](https://github.com/patrykandpatrick/vico) for
charting. Its Cartesian-chart API changed across 2.0.0 alpha releases, and this project
couldn't verify the exact API surface against a real compiler in the environment it was
scaffolded in. Rather than risk a non-compiling dependency, the charts screen uses a
small, dependency-free bar chart built directly with Compose's `Canvas`. Vico (or another
charting library) can be swapped in later by adding the dependency back and replacing the
body of `MonthlyBarChart` in `ChartsScreen.kt`.

## Project structure

```
app/src/main/java/com/example/spendcheck/
├── data/            Room entity, DAO, database, repository
├── parser/           Regex-based SMS parsing rules and engine
├── sms/               BroadcastReceiver (real-time) + backfill scanner
├── settings/          SharedPreferences wrapper (theme, first-launch flag)
├── ui/
│   ├── screens/       Compose screens (list, add/edit, charts, settings)
│   ├── nav/           Navigation graph
│   ├── theme/         Material 3 theming, color-coding
│   └── viewmodel/      TransactionViewModel + factory
└── MainActivity.kt    Single entry point; permission flow, theme state
```

## Extending the SMS parser

To support a new bank/UPI wording, add one new `SmsPatternRule` to the list in
`parser/SmsPatternRule.kt` — no other file needs to change.

## Status

Prototype / personal-use. Built incrementally; SMS pattern coverage is a starting set and
will need tuning against real-world bank/UPI message formats as they're encountered.
