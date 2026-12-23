# Design: Eave: Home Maintenance

## Context

See `proposal.md` for motivation and `specs/home-maintenance-ledger/spec.md` for the behavior contract. The slot is new and independent — built from its own plans (`docs/ideation/plans/eave-home-maintenance.{economics,differentiators,naming}.json`), the recon at `docs/ideation/2026-12-16-eave-home-maintenance.md` and the shared harness only; no sibling slot's code is read. Baseline package `com.gexetr.eavehomemaintenance`, Kotlin + Jetpack Compose + Material 3, Navigation 3, AGP 9 / Gradle 9.7.1 / Compose BOM 2026.09.00 per the Dark Factory toolchain.

## Goals / Non-Goals

**Goals:**

- One offline ledger for arbitrary home equipment and systems: homes, custom assets, service/warranty entries, recurring due dates.
- Photos of nameplates and receipts through the system camera (`TakePicture`) and Photo Picker (`PickVisualMedia`); import from CSV/clipboard.
- Local reminders through `NotificationChannel` + `WorkManager` + `NotificationManagerCompat`; no server.
- PDF (`PdfDocument`) and CSV export, shared through `FileProvider` + `ACTION_SEND` or saved through SAF; JSON backup/restore through SAF.
- One-time `billing` unlock at $6.99, honest free tier (1 home, 4 assets, 1 entry, view history).
- Born multilingual (en-US, ru-RU), slot-owned visual identity, reachable settings, in-app privacy policy.

**Non-Goals:**

- No account, cloud sync, server, analytics, ads, subscription, client secret or paid API key.
- No solar/inverter telemetry pairing, no punch-list walk, no home-screen widget in v1.
- No exact-alarm permission: due-date reminders use inexact WorkManager scheduling.

## Decisions

### 1. Data model and persistence

- `Home(id, label, address, createdAt)`, `Asset(id, homeId, name, typeLabel, make, model, serial, installDate, warrantyEnd, photoRefs, intervals)`, `ServiceEntry(id, assetId, date, kind, cost, vendor, note, receiptPhotoRef)`, `ReminderSpec(id, assetId, taskLabel, intervalMonths, lastDoneDate, nextDueDate)`, `DueTask` derived from intervals and warranty end.
- Store as one versioned JSON document in the app's private files directory with atomic write (temp + rename) and tolerant read of missing/corrupt files returning an empty ledger; photos stored as files under app-private storage referenced by path. One shape serves the store, the JSON backup and the CSV/PDF exporters.
- **Rationale:** records are small, no query engine is needed, and one serializer makes durability, export and restore testable together. Alternative — Room/SQLite — adds migrations for a dataset that is far below a megabyte; a database is not justified by the job.

### 2. Undo and edit semantics

- A `UndoState` (or saved-state-backed pending deletion/edit snapshot) holds the last mutation's inverse; an undo action is offered in a snackbar/action row after delete or edit. Undo restores the snapshot atomically and is cleared when a new unrelated mutation lands.
- Edits mutate the existing entry in place by id; a correction never creates a duplicate.

### 3. Reminders

- `ReminderScheduler` computes `nextDueDate` from the asset's interval and last-done date (or warranty end), persists it, and enqueues a unique `WorkManager` one-time or periodic work with a tag per reminder; on completion it posts through a dedicated `NotificationChannel` using `NotificationManagerCompat`.
- `POST_NOTIFICATIONS` is requested when the owner first sets a reminder; denial degrades to in-app due/overdue state without crash.
- **Rationale:** WorkManager survives reboot and doze without exact-alarm permission, matching the permission-minimisation floor and the shelf's "local reminder" promise. Alternative — `AlarmManager` exact alarms — restricted permission and unnecessary for day-granularity due dates.

### 4. Photos

- Camera capture writes to an app-private `FileProvider` URI via `ActivityResultContracts.TakePicture`; gallery uses `ActivityResultContracts.PickVisualMedia` (no runtime permission). Receipt and nameplate photos are copied into app-private storage so the record does not break if the external source is removed.
- `CAMERA` is declared in the manifest and requested only when the owner taps camera capture; the rest of the app never requires it.

### 5. Export and import

- `HistoryPdf` renders the home's assets and entries with `PdfDocument` (A4 pages, title/date header, asset sections, entries with receipt-photo references/thumbnails where practical).
- `HistoryCsv` writes one assets table and one entries table, header rows, RFC-4180 quoting.
- Export files are written to the app cache and exposed through `FileProvider`; Share uses `ACTION_SEND` with the content URI, Save uses `ACTION_CREATE_DOCUMENT` (SAF). Import uses `ACTION_OPEN_DOCUMENT` for CSV and `ClipboardManager` for pasted text; the importer reports imported and skipped counts.
- Backup writes the versioned JSON to a SAF `ACTION_CREATE_DOCUMENT` URI; restore reads via `ACTION_OPEN_DOCUMENT` and replaces or merges per the owner's explicit choice.

### 6. Billing and free-tier boundary

- Enable the `billing` capability; one non-consumable product at the price declared in `economics.json` ($6.99). Entitlement is queried on launch and on resume, applied immediately in the same session after purchase, and restorable from Settings.
- Gate only at the three value moments: adding a fifth asset, setting the first recurring reminder, exporting PDF/CSV. The free tier keeps the whole record visible and editable within its limits; no clock, no subscription SKU, no ads.
- Eave's own manifest declares only `CAMERA` and `POST_NOTIFICATIONS`; the `billing` library may contribute its own permissions in the merged manifest (the Dark Factory's measured `datatransport` behaviour), which the privacy policy and data-safety sheet disclose.

### 7. Architecture sketch

```
ui/
  home/        Home overview, asset list, due list
  asset/       Asset detail (Service Spine), add/edit asset, asset photos
  entry/       Log/edit service entry with undo
  reminders/   Reminder list and editor
  export/      Export/share sheet, import flow, backup/restore
  settings/    Settings screen + ViewModel
  unlock/      Unlock sheet + ViewModel
  theme/       Color.kt, Shape.kt, Type.kt, Theme.kt (slot palette)
  components/  Brand.kt (eave-corner mark), ServiceSpine, StatTile, StatusPill, EmptyState
domain/        Model, Ledger, DueDates, Csv, ImportParser, BackupCodec, PdfContent
data/          LedgerStore, SettingsStore, BillingRepository, ReminderScheduler, PhotoStore
```

- Navigation 3 owns the back stack (`NavDisplay` + `rememberNavBackStack`); a width-aware list–detail scene strategy is read for tablets; root `Surface` supplies `contentColor`; edge-to-edge with `safeDrawing` and `imePadding` handling; `adjustResize` and predictive back opted in.

### 8. Visual identity and components

- `store/studio.json` is authored before the UI: mark **eave-corner** (two roof strokes folded over one falling droplet; slot-owned, no stock icon as mark, no baked mask), palette **slate-blue / limewash-cream / copper-verdigris** with **ember** reserved for due/overdue, per-shot headlines/kickers, `featureTagline`, `featurePill`.
- `ui/theme/Color.kt` carries the same palette with explicit light and dark mappings; no dynamic colour, no default purple seed.
- **Service Spine** is the slot's own component: vertical per-asset timeline with nameplate strip (make · model · serial), warranty tag, coloured due-date tabs (also worded), and fold-out service entry cards. Stat tiles, status pills, empty states are slot components; general UI iconography comes from the Dark Factory's licence-cleared icon set with provenance, while the mark and strictly domain nouns stay slot-owned.

### 9. Settings, localisation and privacy

- Settings surface under `ui/settings/`: in-app AppCompat language picker (`AppCompatDelegate.setApplicationLocales`, `locales_config.xml` as picker data, no `android:localeConfig`), light/dark/system theme, and at least one real behaviour preference (candidate: confirm-before-delete, or default reminder interval / due-soon window) read outside settings and persisted in `SettingsStore` via `preferencesDataStore`.
- en-US default and ru-RU in `values-ru/`; all strings in resources; no hardcoded prose.
- Privacy policy row opens the Dark Factory-published HTTPS URL via `ACTION_VIEW`/`CustomTabsIntent`; resource is `translatable="false"`.

## Risks / Trade-offs

- [Photo files grow the backup] → JSON backup references photos by name; restore reports missing photos without failing the ledger; photos are excluded from CSV, referenced in PDF.
- [Reminder drift across reboots] → due dates are derived from stored interval + last done date, not from a single alarm; WorkManager re-enqueues on boot.
- [Merged manifest carries billing transitives] → declare only `CAMERA` and `POST_NOTIFICATIONS` in the app manifest; measure the merged artifact and state it truthfully in privacy/data-safety copy.
- [CSV import ambiguity across dialects] → detect delimiter/header, report imported/skipped counts, never silently drop rows.
- [Paywall bite too early] → gate only at fifth asset, first reminder, export; free record viewing never withheld.
- [Multilingual layout overflow] → strings in resources, layouts wrap and grow, no fixed-width pills/boxes, pseudolocale check on device.

## Migration Plan

Greenfield slot; no migration. The PHP/CSV clipboard import is the only user-data entry path; local backup/restore moves records between phones.

## Open Questions

None blocking scaffold. Exact behaviour preference chosen at build time must be real and observable; v1 widget, telemetry integrations and punch-list walk are deferred behind a future OpenSpec change.
