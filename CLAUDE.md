# FieldBook: notes for Claude

FieldBook is a Compose Multiplatform demo app for Android and iOS. Field agents use it to log shop visits while offline. It's built in about one hour, so keep everything **simple and demo-sized**. Don't add production-level structure.

## Working rules
- **Ask before deciding.** Any choice the brief doesn't settle (a library, a version, a structural change, a scope trade-off) goes to the user first.
- **Never add a dependency** that isn't in the stack list below without asking.
- The core comes first. The only stretches are the sync tests and the README recording placeholder. The photo stretch is out of scope.
- Commit in small steps with clear messages.
- No secrets and no employer code. The repo is public.
- Reuse components before adding new ones, and keep composables small.
- Keep this file up to date when a convention changes.

## Tech stack (exactly these)
- Kotlin Multiplatform + Compose Multiplatform (Material 3), targeting Android and iOS
- One version catalog: `gradle/libs.versions.toml`
- Navigation Compose (multiplatform) with `@Serializable` route objects
- Koin (core, compose, compose-viewmodel)
- Room KMP + bundled SQLite driver (KSP for each target)
- kotlinx.coroutines, kotlinx.serialization, kotlinx-datetime
- Kermit for logging
- Compose Resources for strings
- Tests: kotlin-test + kotlinx-coroutines-test

**Not in scope:** Ktor, Sentry, Firebase, paging, flavours/white-label, auth, photos (FileKit/Coil).

Icons are small vector drawables in `composeResources/drawable`. Don't add Material Icons.

## Naming
- App name **FieldBook**: Android label, iOS display name and the `app_name` string resource.
- `rootProject.name` stays `Fieldbook`, matching the folder name. A case-only difference (`FieldBook`) breaks Android Studio sync on Windows with "Can't find module entity for Fieldbook.androidApp".
- Base package: `com.example.fieldbook`. The Android `applicationId` and iOS bundle id stay as they are.
- The KMP module is called `shared`. Don't rename it.

## Project layout
```
gradle/libs.versions.toml
shared/                KMP module (all app code)
  src/commonMain/kotlin/com/example/fieldbook/
  src/commonMain/composeResources/values/strings.xml
  src/androidMain/     Room DB builder (needs Context)
  src/iosMain/         Room DB builder + MainViewController
  src/commonTest/      sync engine tests
androidApp/            thin Android host
iosApp/                thin Xcode host
```

Package layout:
```
App.kt                      FieldBookTheme + NavHost + routes
core/database/              AppDatabase, buildDatabase()
core/ui/                    UiState, shared components (status badge, empty state)
core/util/                  clock/date helpers
di/AppModule.kt             the single Koin module
feature/visits/data/local/       VisitEntity, VisitDao
feature/visits/data/remote/      VisitApi + FakeVisitApi
feature/visits/data/repository/  VisitRepositoryImpl
feature/visits/data/sync/        SyncEngine
feature/visits/domain/model/     Visit, Outcome, SyncStatus
feature/visits/domain/repository/ VisitRepository
feature/visits/presentation/list/ TodayVisitsScreen + ViewModel
feature/visits/presentation/form/ LogVisitScreen + ViewModel
feature/visits/presentation/components/
theme/                      FieldBookTheme (Theme.kt, Typography.kt)
```

## Architecture rules
- Calls only go **downward**: Screen → ViewModel → `VisitRepository` (domain interface) → DAO / API / SyncEngine.
- Screens never touch the DAO or the API. They get ViewModels via `koinViewModel()`.
- Koin builds everything, from one module in `di/AppModule.kt`.
- Keep platform code minimal. The Room DB builder is a plain function per platform, not expect/actual, because Android needs a `Context`: `getDatabaseBuilder(context)` in androidMain and `getDatabaseBuilder()` in iosMain. Each host passes it to `initKoin()`, which also starts sync. Android calls it in `FieldBookApplication`, iOS in `MainViewController`. The only expect/actual is the KSP-generated `AppDatabaseConstructor`.
- ViewModels expose `StateFlow<UiState<T>>` (Idle / Loading / Success / Error).
- `Clock` and the coroutine dispatcher are injected through Koin, so tests control time.
- The list ViewModel reaches the "Simulate offline" flag through `VisitRepository`, never the API directly.
- Times are stored as epoch-millis `Long` and enums as strings, so there are no custom Room converters.
- Use `kotlin.uuid.Uuid` for ids and `kotlin.time.Clock`/`Instant` for time.

## UI rules
- Use MaterialTheme colours and typography only: no hard-coded colours or text sizes. There is no custom font.
- Every user-facing string lives in `Res.string.*` (Compose Resources).
- Status badges use an icon plus text, never colour alone.
- The outcome picker uses FilterChips.

## Sync (outbox pattern)
- Room is the source of truth. A save writes the visit as `PENDING` and never waits on the network.
- `SyncEngine` (commonMain only) takes PENDING/FAILED rows with `nextAttemptAt <= now`, oldest first, one at a time: SYNCING → `upload` → SYNCED, or FAILED with `attempts+1`, `lastError` and backoff.
- Backoff: 2s, 4s, 8s … capped at 60s, plus small jitter. Retries never stop.
- Sync is triggered on app start, after a save, by "Sync now", and by a timer when the next `nextAttemptAt` comes due.
- A `Mutex` allows only one pass at a time. On start, rows stuck in SYNCING are reset to PENDING.
- The visit `id` (a UUID made on the device) is the idempotency key. `FakeVisitApi` treats a repeated id as success.
- `FakeVisitApi` has a random 300–1200 ms delay, a ~40% failure rate, and a "Simulate offline" flag that the list screen toggles.

## Commands
- Android: `./gradlew :androidApp:installDebug`
- Common tests: `./gradlew :shared:testAndroidHostTest` (on a Mac also `:shared:iosSimulatorArm64Test`)
- iOS: open `iosApp/` in Xcode on a Mac. iOS can't be built on Windows, so iOS code is checked on a Mac.

## Testing notes
- Sync tests use `FakeVisitDao` and `ControllableApi` (commonTest). Keep the fake DAO's queries in step with the SQL in `VisitDao`.
- `SyncEngine` runs in `backgroundScope` in tests. `advanceUntilIdle()` ignores that scope, so use `runBackgroundWork()` or `advanceTimeBy` + `runCurrent`.
