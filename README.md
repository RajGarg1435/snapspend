<p align="center">
  <img src="docs/snapspend_logo_512.png" alt="SnapSpend logo" width="140" />
</p>

<h1 align="center">SnapSpend</h1>
<p align="center">
  <a href="https://github.com/RajGarg1435/snapspend/actions/workflows/ci.yml">
    <img src="https://github.com/RajGarg1435/snapspend/actions/workflows/ci.yml/badge.svg" alt="CI status" />
  </a>
  <a href="https://github.com/RajGarg1435/snapspend/releases/latest">
    <img src="https://img.shields.io/github/v/release/RajGarg1435/snapspend" alt="Latest release" />
  </a>
</p>

<p align="center">
  An offline expense tracker for Android that reads your receipts for you.<br/>
  Built with Kotlin, Jetpack Compose, MVVM, Hilt and Room.
</p>

---

## What it does

SnapSpend is made for students who want to know where their money goes, without signing up for anything. Everything stays on your phone.

- **Scan a receipt:** take a photo or pick one from the gallery. The total is read on the device with ML Kit and filled into the form. It never saves by itself, you always check it first.
- **Add expenses by hand:** amount, category, date and an optional note. Quick "Today" and "Yesterday" chips.
- **Monthly home screen:** browse month by month, see the total, edit or delete any entry (with a confirmation).
- **Stats:** spending per month (3, 6 or 12 months) and a breakdown by category.
- **Monthly reminder:** a notification on the day you choose, showing what you have spent so far.
- **Student categories:** Food, Travel, Shopping, Bills, Health, Entertainment, Stationery, "Lent to friend" and Other.
- **Small details:** sound effects and haptics (sound can be switched off), a splash screen, an adaptive and themed launcher icon, and TalkBack labels.

Amounts are in Indian rupees (INR) only, by design. The first version has no login and no cloud sync.

## Screenshots

| Home | Add expense | Scan result | Stats | Settings |
|---|---|---|---|---|
| ![Home](docs/screenshots/01-home.png) | ![Add expense](docs/screenshots/02-add-expense.png) | ![Scan](docs/screenshots/03-scan.png) | ![Stats](docs/screenshots/04-stats.png) | ![Settings](docs/screenshots/05-settings.png) |

## Download

Download `SnapSpend-v1.0.0.apk` from the [latest release](https://github.com/RajGarg1435/snapspend/releases/latest) and install it on an Android 8.0 (API 26) or newer phone. You may need to allow installs from your browser or file manager.

## Architecture

MVVM with a Repository. State flows down, events flow up.

```mermaid
flowchart LR
    UI["Compose screens<br/>(Home, Add/Edit, Stats, Settings)"] -->|user events| VM["ViewModels<br/>(StateFlow UiState)"]
    VM -->|UiState| UI
    VM --> Repo["ExpenseRepository"]
    Repo --> DB[("Room database<br/>single source of truth")]
    VM --> OCR["ML Kit text recognition"]
    VM --> Parser["ReceiptParser<br/>(finds the total)"]
    VM --> Prefs["SettingsRepository<br/>(DataStore)"]
    Worker["WorkManager<br/>(monthly reminder)"] --> Repo
    Worker --> Prefs
```

- **Room is the single source of truth.** The database emits a `Flow`, the ViewModel turns it into a `StateFlow`, and the screen collects it with `collectAsStateWithLifecycle()`.
- **Money is stored as whole paise (`Long`)**, never as `Double`, so there are no rounding errors.
- **The receipt parser is a small pure class**, easy to unit test. It returns a confident total or a best guess, and the UI tells the user which one it is.
- **One-time events** (close the screen, vibrate) use a `Channel`, so they never replay after rotation.
- **The Add/Edit form survives process death** through `SavedStateHandle`.

Package layout: `data` (Room, DataStore, OCR, reminders, sound), `domain` (receipt parser), `ui` (screens, ViewModels, navigation, components) and `di` (Hilt modules).

## Tech stack

| Area | Library |
|---|---|
| Language and UI | Kotlin, Jetpack Compose, Material 3 |
| Navigation | Navigation 3 |
| Architecture | ViewModel, StateFlow, Coroutines and Flow |
| Dependency injection | Hilt (with KSP) |
| Database | Room |
| Settings | DataStore (Preferences) |
| Background work | WorkManager |
| Receipt scanning | ML Kit Text Recognition (on device) |
| Tests | JUnit, MockK, Turbine, kotlinx-coroutines-test, Compose UI tests |
| CI | GitHub Actions (unit tests on every push) |

Min SDK 26, target SDK 37.

## Tests

- **95 unit tests** (ViewModels, repository, money formatting, stats, reminder timing, receipt parser, state restore after process death).
- **20 instrumented tests** (Room DAOs on an in-memory database and the Add/Edit screen with Compose UI tests).

Run the unit tests with:

```
./gradlew testDebugUnitTest
```

On Windows use `gradlew.bat testDebugUnitTest`. The same command runs on GitHub Actions for every push to `main`.

Instrumented tests need an emulator or a device, and will uninstall the app from a physical phone when they finish, so use an emulator.

## Build from source

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync, choose the `app` configuration and run it on a device or emulator. The debug build needs nothing else.
3. To build a signed release, create your own `keystore.properties` in the project root (it is git-ignored) with `storeFile`, `storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assembleRelease`. The APK is created in `app/build/outputs/apk/release/`.

## Notes

- The name "SnapSpend" is only the name of this project. It is not related to any other app with a similar name.
- Sound effects are from [Mixkit](https://mixkit.co/) (free license).
- Receipt photos and expense data never leave the phone. The ML Kit library may send anonymous usage and performance metrics to Google.
- Planned for v1.1: an Undo option after deleting an expense.

## Author

Built by **Raj Garg**, MCA student at Manipal University Jaipur, as a learning project.

[GitHub](https://github.com/RajGarg1435)

## License

Released under the [MIT License](LICENSE).
