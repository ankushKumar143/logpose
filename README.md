# LogPose

LogPose is a local-first Android finance journal. It helps record transactions, review spending, set limits and goals, and keep reminders on the phone.

Built with Kotlin, Jetpack Compose, Material 3, Room, Coroutines, StateFlow, Navigation Compose, Hilt, and WorkManager.

## Screenshots

| Home dashboard | Logbook | Voyage report |
| --- | --- | --- |
| <img src="screenshots/home-dashboard.jpg" alt="LogPose home dashboard" width="190"> | <img src="screenshots/logbook.jpg" alt="Transaction logbook" width="190"> | <img src="screenshots/voyage-report.jpg" alt="Voyage analytics report" width="190"> |

| Treasure Limits | Recharge reminders | Captain's Cabin |
| --- | --- | --- |
| <img src="screenshots/treasure-limits.jpg" alt="Spending limits and category budgets" width="190"> | <img src="screenshots/recurring-recharges.jpg" alt="Recharge and renewal reminders" width="190"> | <img src="screenshots/captains-cabin.jpg" alt="Profile and notification settings" width="190"> |

## Features

- Five-section navigation with the Grand Line visual theme.
- Create, edit, and delete income and expense entries with date and time.
- Search, filter, sort, and group the transaction log.
- Dashboard and month, quarter, and year analytics from saved transactions.
- Monthly and category spending limits, savings goals, recurring schedules, and a financial calendar.
- Local reminders for budgets, recurring payments, and recharge expiry tracking.
- Import CSV and Excel (.xlsx) statements with mapped columns and a preview; suppress duplicate imports.
- Export selected transaction ranges as CSV.
- Custom categories and locally learned merchant-category rules.
- Optional payment notification detection with review for uncertain entries.
- Optional biometric app lock and user-selected SMS/message sharing with a review step.

## Build and run

1. Open this folder in Android Studio.
2. Let Gradle sync finish.
3. Select an Android phone or emulator and the `app` run configuration.
4. Press **Run**.

Requirements:

- Android SDK Platform 35
- JDK 21 for the Gradle daemon; app bytecode targets Java 17
- Android Gradle Plugin 8.13.2 and Gradle 8.13 (provided by the wrapper)

Command-line build:

```powershell
.\gradlew.bat assembleDebug
```

## Privacy

LogPose stores its data in the local Room database. It has no account, cloud backup, or cloud service, and Android app backup is disabled. Notification detection starts off and requires the user to enable it and grant notification access in Android Settings. Notification text is parsed locally and is not logged or uploaded.

The app does not request SMS permission. A user can share one message into LogPose and review it before saving. CSV and Excel statements are processed on-device. PDF statements are not imported directly; export Excel from the bank app first. CSV export creates a file only when the user requests it.

## Notes

- Notification parsing uses message wording and may need review when details are unclear.
- Recharge expiry updates require a matching enabled reminder and a visible successful recharge notification.
- WorkManager reminders are approximate; Android does not guarantee exact-time delivery.
- Reminder actions do not silently create transactions. Tap **Mark paid/received** to record one.
- The biometric lock uses Android's biometric prompt; it does not encrypt the Room database.

See [ROADMAP.md](ROADMAP.md) for remaining limitations. Stitch reference screens and design tokens are under `design-reference/stitch_grand_line_finance_ui/`.
