# Project Tracker — handoff

Read this first when resuming work (after a context compaction or in a new session).
Product spec and per-phase history: `DEVELOPMENT_PLAN.md` (see "Data conventions",
Phase 8 to Phase 10). This file is the working memory: what exists, how to work on it,
and what to watch out for.

Last updated: 2026-12-14 · app v2.2 (versionCode 4) · DB schema v5 · backup format v3.

## The user and the app

- Personal Android app for tracking spending on projects (house renovation, trips).
  Used by the owner on their own Samsung phone; not on the Play Store.
- The owner organises a project by **trade** categories (Plastering, Electrical, ...)
  with generic subcategories (Labor, Materials). That is why expense rows are titled by
  category, and why estimates exist per category and per subcategory.
- Non-negotiable: **the database must stay backward compatible** and old backups must
  keep restoring. Migrations are additive; never destructive fallback.
- Commits go straight to `master`, one commit per piece of work, pushed to `origin`
  (github.com/StrangerYounes/projectTracker). No Co-Authored-By trailer.
- Global preferences (in `~/.claude/CLAUDE.md`): end every working reply with the elapsed
  time line ("This response: … · Total: …"); public contact email is hello@younes.app;
  never put moujahed97@gmail.com anywhere public.

## Tech stack

Kotlin, Jetpack Compose Material3 1.4, Room 2.8 (KSP, exported schemas in
`app/schemas/`), Navigation Compose with string routes, kotlinx.serialization,
coroutines 1.11. minSdk 24 (no java.time: dates are epoch days formatted in UTC).
Money is `Long` minor units of the project currency (BigDecimal for parsing/format).
Manual DI: `AppContainer` built by `ProjectTrackerApp`; ViewModels use
`viewModelFactory { initializer { … createSavedStateHandle() } }`.

## Code map (`app/src/main/java/com/unes/projecttracker/`)

- `data/local/` — entities, DAOs, `AppDatabase` (migrations 1→2→3→4→5, `ALL_MIGRATIONS`).
  `EstimateEntity`/`EstimateDao` (v5). Stats POJOs in `ProjectStatisticsEntity.kt`.
- `data/model/` — domain models; `BackupModels.kt` (format v3); `ProjectStatistics.kt`
  (buckets, cumulative); `Estimates.kt` (`EstimateReport.build` joins estimates + spending; `impactOf` for the
  expense editor; `overEstimate`).
- `data/repository/` — Project/Expense/Category/Estimate/Backup repositories,
  `CsvExporter`, `DocumentIo`, `DataTransfer` (user-facing export/restore messages). `CsvExporter.EstimateLookup` fills
  the two estimate columns (appended last; never reorder CSV columns).
- `data/preferences/SettingsRepository` — theme, dynamic color, last project, last backup.
- `ui/` — `home`, `project` (detail screen, expense editor sheet, project editor sheet),
  `stats`, `estimates` (screen, editor sheet, VM), `category`, `settings`, `navigation`
  (`AppNavigation.kt`, `Routes`), `components` (badges, budget bar, pickers, dialogs),
  `theme` (Evergreen palette, `ExtendedColors` warning/positive), `util` (money, dates,
  amount expressions, colors, icons, snackbar messages).
- `MainActivity` handles theme, edge-to-edge system bars and the "Add expense" launcher
  shortcut (`res/xml/shortcuts.xml`).

## Data rules that bite

- Inserts use ABORT plus explicit `@Upsert`. **Never REPLACE on `projects`**: SQLite
  REPLACE = delete + insert, which cascades and deletes the project's expenses.
- Restore is an idempotent merge: by id, newer `updatedAt` wins; categories/subcategories
  missing by id are matched by name (case-insensitive); an unused local category adopts the
  backup's icon/color/archived state; estimates are remapped through those matches; all in
  one transaction. Restoring the same file twice changes nothing.
- Backup files: v1 (no `formatVersion` key) and v2 decode because every later field has a
  default. When adding fields, add defaults and bump `BackupData.CURRENT_VERSION`.
- Estimates: id = `projectId/categoryId/(subcategoryId|*)` via `EstimateEntity.keyFor`.
  Category estimate = own estimate, else sum of subcategory estimates. Merging categories
  folds the source's effective estimate into the target's own estimate.
- Schema change checklist: bump `@Database(version)`, write `MIGRATION_n_n+1`, add it to
  `ALL_MIGRATIONS`, build (exports `schemas/…/n+1.json`), add a `MigrationTest` case and
  update `migrateAllTheWayFrom1`'s target version, update `FakeDatabase`.

## Testing

- JVM: `./gradlew testDebugUnitTest` (78 tests). `testutil/FakeDatabase` mirrors the DAOs
  in memory, including FK checks and cascades. Keep it in sync with every DAO change.
- Instrumented (real SQL and migrations): `ANDROID_SERIAL=<device> ./gradlew connectedDebugAndroidTest`
  (18 tests). Note: this uninstalls the app from that device afterwards.

## Devices, emulators and tooling

- **Emulators are shared with other agent sessions** (Daftari, SpendWise, ...). Run
  ListAgents and check what each emulator is showing before touching one. AVDs
  `Daftari_Test`/`Daftari_Test2`/`SpendWise_*` belong to other projects. For this app, start
  your own headless one:
  `~/Android/Sdk/emulator/emulator -avd Medium_Phone -port 5580 -no-window -no-audio -no-boot-anim &`
  and kill it afterwards (`adb -s emulator-5580 emu kill`).
- `tools/ui.py` drives the emulator (`shot NAME`, `tap TEXT [n]`, `xy X Y` in 900×2000
  screenshot coordinates, `text`, `key CODE`, `back`, `swipe`, `dump`). It refuses input
  unless this app (or the system file picker) is focused. A past mistake sent taps to
  another app: never chain input commands blindly. Env: `SERIAL`, `SHOTS`.
  In bottom sheets, the keyboard moves the fields: use `key 61` (Tab/Next) between fields
  instead of tapping coordinates.
- Seeding sample data: push a v3/v4 database into the debug app with
  `adb push x.db /data/local/tmp/seed.db` then
  `run-as com.unes.projecttracker cp /data/local/tmp/seed.db databases/project_tracker.db`
  (app must have been launched once, then force-stopped). Migrations run on next start.
- **The owner's phone**: Samsung, adb serial `R5CT12KQWZZ`. Install with
  `adb -s R5CT12KQWZZ install -r app/build/outputs/apk/debug/app-debug.apk` (keeps data;
  debug-signed, same key as before). A copy of the phone's v3 database from before the
  v2.0 upgrade is kept at `~/Documents/Dev/projectTracker/local/projectTracker-phone-backup-2026-10-14/`
  (and the v4 one from before v2.1 in `…-2026-10-23/`). Before each install, copy the
  DB off the phone: `adb exec-out run-as com.unes.projecttracker cat databases/<file>`.
  If adb doesn't list the phone while `lsusb` shows "Samsung … MTP mode", USB debugging
  is off or the authorization prompt on the phone is pending; ask the owner.

## History

- Phases 0–7: original app (projects, expenses, categories, backup v1, stats).
- `e9429d1` v2.0 overhaul: redesign, budgets, payee, archive, faster expense entry, CSV,
  idempotent restore, new launcher icon (generated by a script: receipt + rising bars,
  teal gradient; adaptive + monochrome + PNG mipmaps), light-mode contrast fixes.
  Installed on the phone on 2026-10-14; migration verified (38 expenses kept).
- `ef2268d` expense rows titled by category; subcategory · payee underneath.
- `898d3b2` v2.1 estimates (schema v5, backup v3, Estimates screen). Installed on the
  phone on 2026-10-23; migration 4→5 verified (38 expenses, sum 3015100 minor units kept).
  Pre-upgrade copy of the phone DB: `~/Documents/Dev/projectTracker/local/projectTracker-phone-backup-2026-10-23/`.
- v2.2 estimates everywhere (Phase 10): editor estimate card, Statistics "Estimates vs actual"
  card, CSV estimate columns. No schema or backup change.

## Open items / ideas not done

- Done in v2.2 (see Phase 10): estimate in the expense editor, estimates in Statistics,
  estimate columns in the CSV export. Not yet installed on the phone (see status below).
- The owner once sent a question about a friend's Excel sheet here by mistake and asked
  to forget it. It is unrelated to this app; don't act on it.

## Status 2026-12-14 — v2.2 built, not installed

- v2.2 (versionCode 4) committed and pushed. 78 JVM tests pass. No Room schema change (still
  v5), so the install needs no migration; backups unchanged (v3).
- APK: `~/Documents/Dev/projectTracker/app/build/outputs/apk/debug/app-debug.apk`
  (debug-signed, same key as the installed v2.1, so it upgrades in place and keeps data).
- Emulator check done (Medium_Phone, light + dark): editor estimate card (under/over, edit not
  double counted), Statistics card + hidden under a filter, "Open estimates" link, CSV's last two
  columns all correct. Fixed: editor card was invisible (same colour as the sheet), Statistics
  headline wrapped mid-sentence, filter chip said "1 categories". Screenshots: `docs/screenshots/v2.2/`.
- Not tried on a device or emulator (none was running): check the three screens by hand
  after installing: Statistics with an estimated project, the expense editor with an
  estimated category (new, edit, duplicate), and a CSV export opened in a spreadsheet.
- Install steps (owner's Samsung, `R5CT12KQWZZ`, USB debugging on):
  1. `adb devices` lists the phone.
  2. Back up the DB first: `mkdir -p ~/Documents/Dev/projectTracker/local/projectTracker-phone-backup-2026-12-14 &&
     for f in project_tracker.db project_tracker.db-wal project_tracker.db-shm; do adb -s R5CT12KQWZZ exec-out run-as com.unes.projecttracker cat databases/$f > ~/Documents/Dev/projectTracker/local/projectTracker-phone-backup-2026-12-14/$f; done`
     (or export a backup from Settings in the app).
  3. `adb -s R5CT12KQWZZ install -r ~/Documents/Dev/projectTracker/app/build/outputs/apk/debug/app-debug.apk`
  4. Open the app and check the expense count and totals are unchanged.
