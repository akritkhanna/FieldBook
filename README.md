# FieldBook

FieldBook is a small Compose Multiplatform app (Android + iOS) for field agents who visit shops all day. An agent logs each visit on their phone, sees today's visits, and can trust that nothing is lost when the signal drops.

> **Screen recording:** [Watch the 2-minute demo](docs/demo/fieldbook-demo.mp4), recorded on a Pixel 8 (Android 17). It shows a visit syncing, going offline, visits failing and retrying, the app being killed and reopened, and the visits syncing on their own.

## What it does
- **Today's visits:** today's visits (local date), newest first. Each row shows the shop, outcome, time and a sync badge (Pending / Syncing / Synced / Failed · retrying in Ns). A banner shows "N waiting to sync".
- **Log visit:** shop name (required), outcome (required, chips) and an optional note. Save is disabled until the form is valid, and inputs are trimmed.
- Visits are stored on the device with Room and survive the app being killed.

## How offline-first sync works
The app uses the outbox pattern: the local database is the source of truth, and the network is best-effort.

```
Save ──► Room (PENDING) ──► list updates instantly
              │
              ▼
         SyncEngine pass (one at a time, Mutex)
              │  oldest due PENDING/FAILED row
              ▼
         SYNCING ──► VisitApi.upload(visit)
              ├── ok    ──► SYNCED (syncedAt)
              └── error ──► FAILED, attempts+1, nextAttemptAt = now + backoff
                                 backoff: 2s, 4s, 8s … max 60s, + jitter
                                 a timer runs the next pass when it comes due
```

- **When sync runs:** on app start, right after a save, from **Sync now**, from the retry timer, and when "Simulate offline" is switched off.
- **Sync now:** makes every failed row due straight away instead of waiting out the backoff.
- **Retries never stop.** A visit is never dropped.
- **Crash recovery:** if the app dies mid-upload, the row stays `SYNCING`. On the next start it is reset to `PENDING`.
- **Idempotency:** each visit's id is a UUID generated on the device, and it doubles as the idempotency key. The fake server treats an id it has already seen as success, so a retry after a lost response never creates a duplicate.
- **FakeVisitApi** is the local stub. It waits 300–1200 ms, fails about 40% of calls, and has a "Simulate offline" switch that makes every call fail.

## Running it
**Android:** open the project in Android Studio and run `androidApp`, or:
```
./gradlew :androidApp:installDebug
```

**iOS:** open `iosApp/iosApp.xcodeproj` in Xcode on a Mac and run. The Xcode build phase builds the `shared` framework.

**Tests:** the sync engine tests live in `shared/src/commonTest`.
```
./gradlew :shared:testAndroidHostTest      # JVM, works on any OS
./gradlew :shared:iosSimulatorArm64Test    # macOS only
```
They cover: a save starts PENDING then becomes SYNCED, a failure is recorded and retried after the backoff, the backoff grows and caps at 60s, a retry of an already-received id doesn't duplicate, a SYNCING row is reset on start, concurrent triggers don't double-upload, and "Sync now" skips the backoff.

## Demoing offline
1. Log a visit while online. It goes **Pending → Syncing → Synced**.
2. Turn on **Simulate offline** on the list screen.
3. Log two more visits. They show **Failed · retrying in Ns**, and the banner shows "N waiting to sync".
4. Kill the app (swipe it away in recents), then reopen it. The visits are still there and still unsynced.
5. Watch them sync. "Simulate offline" is kept only in memory, so it resets to off when the app restarts, much like signal coming back. The visits retry on their own and go **Syncing → Synced**, and **Sync now** skips the backoff wait. Some may fail once or twice first, because the stub drops about 40% of calls.

To show recovery without killing the app, switch **Simulate offline** off instead. That retries everything straight away.

## Project layout
All app code is in the `shared` KMP module, under `com.example.fieldbook`:
- `core/`: database, `UiState` and shared UI components, date helpers
- `di/`: the single Koin module
- `feature/visits/`: `data` (Room, fake API, repository, `SyncEngine`), `domain` (models, repository interface) and `presentation` (screens and ViewModels)
- `theme/`: the Material 3 theme

Calls only go downward: screens → ViewModels → `VisitRepository` → DAO / API / sync engine. `androidApp` and `iosApp` are thin hosts. They build the platform Room builder and start Koin, which also starts sync.

## Trade-offs (1-hour box)
- **Sync only runs while the app is alive.** It uses an in-process timer, not WorkManager or BGTaskScheduler.
- **No real connectivity detection.** The "Simulate offline" switch stands in for it, and backoff plus retries handle real outages.
- **The list ticks every second** so the retry countdown is live. That's fine for one day's visits.
- **The fake API forgets what it received** on restart. A re-upload is still safe because it's idempotent.
- **FieldBook brand colours on the default Material 3 type scale**, with vector-drawable icons, to avoid extra dependencies.
- **"Simulate offline" isn't saved.** It resets to off when the app restarts.
- **Platform database builders aren't expect/actual.** `getDatabaseBuilder(context)` on Android and `getDatabaseBuilder()` on iOS are plain functions called by each host, because the Android one needs a `Context`.
- **No photos.** The photo stretch was left out of scope.

## What I'd do next
- A real backend over Ktor, sending the visit id as an `Idempotency-Key` header.
- WorkManager (Android) and BGTaskScheduler (iOS) to sync while the app is closed.
- A real connectivity observer that triggers sync when the network comes back.
- Photo of the shop front, uploaded as its own queued step after the metadata.
- Conflict handling and server-assigned ids.
- Editing and deleting visits.
- History beyond today, with pagination.

## Where I stopped
- The core and the sync tests are done. The Android build and all 9 tests pass.
- **Checked on Android:** the full offline demo was run on a Pixel 8 (Android 17). See the recording.
- **iOS is unverified:** it can't be built on Windows. The iOS code (database builder, `MainViewController`, display name) still needs a build on a Mac.
