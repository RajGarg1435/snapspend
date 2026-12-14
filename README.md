# SnapSpend

SnapSpend is a personal, offline-first expense tracker for Android. It is written in Kotlin with Jetpack Compose and can read the total from a photographed receipt using on-device text recognition, so no receipt image ever leaves the phone.

## Features (planned for version 1)

- Add, edit and delete expenses by hand, with an amount, category, date and note
- Scan a receipt with ML Kit text recognition and get the total pre-filled for review (nothing is saved without confirmation)
- Works fully offline: the local database is the single source of truth
- Default categories built for student life, including a special "Lent to friend" category that is kept out of monthly totals and charts
- Monthly statistics with a category breakdown and a 3, 6 or 12 month trend chart
- Optional display of amounts in another currency, using live exchange rates when the phone is online
- A monthly reminder notification and a small settings screen
- No login and no analytics. All data stays on the device

## Project status

Requirements are complete (see the SRS below). The Android project skeleton is in place and implementation is in progress. Screenshots and a demo will be added once the main screens are working.

## Tech stack (planned)

| Area | Choice |
|---|---|
| Language and UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM with a Repository layer, Hilt for dependency injection |
| Local data | Room (single source of truth), DataStore for settings |
| Async | Kotlin Coroutines, Flow and StateFlow |
| Network | Retrofit, OkHttp, kotlinx.serialization (exchange rates from frankfurter.app, no API key) |
| Background work | WorkManager |
| Receipt scanning | ML Kit Text Recognition (on-device) |
| Testing | JUnit, MockK, Turbine, coroutines-test, in-memory Room tests, a Compose UI test |
| CI | GitHub Actions (planned) |

Minimum Android version is 8.0 (API 26). The app targets Android 16 (API 36).

## Architecture

```
UI (Compose screens)
      |  observes StateFlow / sends user actions
      v
ViewModel
      |  calls
      v
Repository
      |            \
      v             v
Room database     Retrofit (exchange rates)
```

Money is stored as whole minor units (paise) in a `Long`, never as a floating-point number. The receipt parser will be a small, separate class with its own unit tests.

## Documentation

The full [Software Requirements Specification](docs/SRS.pdf) describes the scope, functional and non-functional requirements, and the data model.

## Repository layout

- `app/` : the Android application
- `docs/` : requirements and design documents
- `gradle/` : version catalog and Gradle wrapper

## Build and run

1. Install the latest stable Android Studio.
2. Clone the repository: `git clone https://github.com/RajGarg1435/snapspend.git`
3. Open the folder in Android Studio and let Gradle sync finish.
4. Run the `app` configuration on a device or emulator running Android 8.0 or higher.

## About this project

SnapSpend is a personal portfolio project and is not published on Google Play. Other apps with a similar name exist; this project is not related to them.

## License

MIT. See [LICENSE](LICENSE).
