# LogPose implementation status

## Implemented

- [x] Compose, Material 3, Hilt, Room, WorkManager, and local-first architecture
- [x] Stitch Grand Line theme, navigation, and countryside dashboard
- [x] Transaction add/edit/delete, precise paise, and date/time selection
- [x] Search, type/category/date filters, sorting, date grouping, and review queue
- [x] Data-driven dashboard, category totals, period filters, daily average, and comparison
- [x] Budget create/edit/delete, category tracking, and progress alerts
- [x] Savings goal create/edit/delete, contributions, and progress
- [x] Recurring schedule CRUD, pause/resume, due reminders, and mark-paid/received action
- [x] Financial month calendar with transaction and recurring-date indicators
- [x] CSV and Excel (.xlsx) column mapping, import preview, common date/amount/debit/credit headers, and duplicate checks
- [x] CSV export for a user-selected date range
- [x] Custom income and expense categories
- [x] Learn and manage local merchant-to-category rules from manually saved transactions
- [x] Opt-in notification listener, app allowlist, local parsing, duplicate checks, and uncertain-item review
- [x] Privacy controls and confirmed transaction clearing
- [x] Local biometric app lock
- [x] Manual message share import with transaction review; no inbox/SMS permission
- [x] Android app backup disabled; no cloud backup or account service
- [x] Room migration chain through schema version 5

## Remaining platform limits and refinements

- Notification detection requires the user to select supported payment apps and grant Android notification access. Formats vary, so the heuristic parser cannot detect every transaction and uncertain direction requires review.
- Only messages the user explicitly shares with LogPose can be imported; automated inbox/SMS access is not supported.
- Statements must be CSV or Excel (.xlsx); PDF and older .xls files are not imported directly. Unusual formats may need cleanup. Balance reconciliation is not included.
- Recurring reminders run daily because WorkManager is not an exact-time scheduler.
- The biometric lock gates the app UI but does not encrypt the Room database. No cloud backup or restore exists by design.
- Final APK build verification should be run from Android Studio. The external Gradle command in this environment could not connect to its local Gradle daemon.
