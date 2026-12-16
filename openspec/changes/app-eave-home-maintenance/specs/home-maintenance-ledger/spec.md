# Home maintenance ledger

## Purpose

Give a homeowner a private, offline ledger of every appliance and home system they actually have — any custom asset with its nameplate photo, serial, warranty end, service history, recurring due dates and exportable PDF/CSV record — with no account and no server, unlocked once instead of rented.

## ADDED Requirements

### Requirement: The owner can add any appliance or home system as a custom asset

The app SHALL let the owner add any custom asset — including a fridge water filter, freezer, sump pump, water softener, septic, well, roof, gutters or generator — with a name, type or custom type label, make, model, serial number, install date and warranty end date. The app SHALL NOT restrict assets to a fixed appliance catalog. A nameplate photo SHALL be attachable via the system camera or the system photo picker, and the asset SHALL be saved and shown after a restart.

#### Scenario: A non-HVAC custom asset is added

- **WHEN** the owner adds an asset named "Fridge water filter" with a custom type and a warranty end date
- **THEN** the asset is saved and appears in the home's asset list with its warranty date, with no fixed-catalog rejection

#### Scenario: Nameplate photo through the system camera

- **WHEN** the owner taps "Photograph nameplate" and grants the camera permission
- **THEN** the system camera opens, the captured photo is attached to the asset, and the asset stores a reference to that photo

#### Scenario: Nameplate photo from the photo picker

- **WHEN** the owner taps "Choose photo" and picks an existing image
- **THEN** the system photo picker opens without a storage or gallery permission request, and the chosen photo is attached to the asset

#### Scenario: The asset survives a restart

- **WHEN** the owner adds an asset and closes and reopens the app
- **THEN** the asset, its serial and its warranty date are still present

### Requirement: Existing service records can be imported from CSV or pasted text

The app SHALL let the owner bring existing records in from a CSV file through the system file picker or from pasted clipboard text. The import SHALL create assets and service entries from the recognised columns, SHALL report how many records were imported or skipped, and SHALL NOT silently discard rows it could not parse.

#### Scenario: CSV import creates assets and entries

- **WHEN** the owner imports a CSV file with two assets and three service entries
- **THEN** the app reports two assets and three entries imported and both assets appear with their entries

#### Scenario: Unparseable rows are reported

- **WHEN** the owner imports a file whose row has a missing required column
- **THEN** the app reports the skipped row count and keeps the rows it could parse

#### Scenario: Pasted text import

- **WHEN** the owner pastes tab- or comma-separated records from the clipboard
- **THEN** the app parses the same columns as the CSV import and reports the result

### Requirement: The owner logs a service, repair, filter change or inspection with undo

The app SHALL let the owner log a service entry against an asset in a few taps with date, cost, vendor, note, receipt photo and warranty end. Each entry SHALL be editable and deletable, and deleting or editing an entry SHALL offer undo that restores the previous state. A mistyped entry SHALL be correctable without creating a duplicate.

#### Scenario: A service entry is logged

- **WHEN** the owner logs a filter change on the fridge filter with date, cost, vendor and a note
- **THEN** the entry appears on that asset's timeline with those fields

#### Scenario: A receipt photo is attached

- **WHEN** the owner attaches a photo to a service entry through camera or photo picker
- **THEN** the entry stores the photo reference and shows it on the entry

#### Scenario: A deleted entry is undone

- **WHEN** the owner deletes a service entry and taps undo
- **THEN** the entry is restored with all its fields and appears on the timeline again

#### Scenario: A mistyped entry is corrected

- **WHEN** the owner edits a recorded cost or date and saves the edit
- **THEN** the timeline shows the corrected entry once, with no duplicate

#### Scenario: The timeline shows a per-asset history

- **WHEN** the owner opens an asset with several entries
- **THEN** the asset's Service Spine timeline lists the entries for that asset only, most recent first

### Requirement: Recurring service due dates trigger local reminders

The app SHALL let the owner set a recurring interval per asset or task (for example a fridge filter every six months, a boiler service every year) and a warranty expiry date. When a due date arrives or passes, the app SHALL post a local notification through a notification channel without an account or server, and SHALL show the due or overdue state in the app. The app SHALL work when `POST_NOTIFICATIONS` is denied, showing the state in-app without crashing.

#### Scenario: A six-month filter reminder is scheduled

- **WHEN** the owner sets a six-month interval on the "Fridge water filter" asset
- **THEN** the next due date is stored, a local reminder is scheduled, and the asset shows the due date

#### Scenario: A due date notifies locally

- **WHEN** a reminder's due date is reached and notification permission is granted
- **THEN** a local notification names the asset and the due task, and the app's due list marks it due

#### Scenario: Overdue is shown in-app without notification permission

- **WHEN** notification permission is denied and a due date has passed
- **THEN** the app marks the asset overdue in its own due list and does not crash

#### Scenario: Logging service advances a recurring reminder

- **WHEN** the owner logs a service against an asset with a six-month interval
- **THEN** the next due date advances by the interval from the logged date

### Requirement: A clean home service history is exported as PDF or CSV and shared

The app SHALL export the home's service history as a PDF containing every asset and its entries, and as a CSV of every asset and entry, with receipt photos referenced. The app SHALL let the owner share the export through the Android share sheet or save it to a folder chosen through the system file picker, and SHALL NOT export silently to a location the owner did not choose.

#### Scenario: PDF export contains the home record

- **WHEN** the owner exports the home history as PDF
- **THEN** the PDF lists each asset with its make, model, serial and warranty end, and its service entries with dates and notes

#### Scenario: CSV export contains every asset and entry

- **WHEN** the owner exports the home history as CSV
- **THEN** the CSV contains one row per asset and one row per service entry with their fields

#### Scenario: Share the export through Android share

- **WHEN** the owner taps Share on an exported PDF or CSV
- **THEN** the Android share sheet opens with the file supplied through a content URI, and choosing a target hands it off

#### Scenario: Save the export to a chosen folder

- **WHEN** the owner taps Save and picks a folder in the system file picker
- **THEN** the file is written to exactly that chosen location

### Requirement: Every record stays local, with Android backup and manual JSON backup/restore

The app SHALL keep all homes, assets, entries and reminders on the device and SHALL survive a process kill. Android backup rules SHALL separate cloud backup from device transfer. The app SHALL let the owner write a manual JSON backup through the system file picker and restore it on another phone, replacing or merging as the owner chooses.

#### Scenario: The record survives a process kill

- **WHEN** the owner adds a home, an asset and an entry and the process is killed
- **THEN** reopening the app restores the home, the asset and the entry

#### Scenario: Backup rules are declared

- **WHEN** the app's backup configuration is read
- **THEN** cloud backup and device transfer are declared separately and exclude no record the owner expects or include no secret

#### Scenario: Manual JSON backup and restore round-trip

- **WHEN** the owner saves a JSON backup through the system file picker and restores that file on a fresh install
- **THEN** the homes, assets, entries and reminders match the backup

### Requirement: The free tier is honest

The app SHALL be usable free with one home, up to four assets, one service entry and viewing that history, with no time limit and no trial clock. The owner's record SHALL never be withheld or hidden behind the paywall, and the app SHALL NOT show ads.

#### Scenario: The free tier is fully usable within its limits

- **WHEN** the owner has one home, four assets and one entry without purchasing
- **THEN** all of them are usable and visible with no expiry date shown

#### Scenario: No ads appear

- **WHEN** any free-tier screen is opened
- **THEN** no advertisement is displayed

### Requirement: The unlock is a single one-time purchase

The app SHALL offer exactly one in-app product: a non-consumable unlock at the displayed price, with no subscription or renewal wording. The unlock SHALL be offered when the owner tries to add a fifth asset, set their first recurring reminder, or export the service history; it SHALL apply in the same session after purchase and SHALL be restorable after reinstall.

#### Scenario: Adding a fifth asset offers the unlock

- **WHEN** the owner tries to add a fifth asset without the unlock
- **THEN** the unlock sheet shows the price, and the fifth asset is saved once the unlock completes

#### Scenario: Setting a reminder or exporting offers the unlock

- **WHEN** the owner without the unlock tries to set a recurring reminder or export the history
- **THEN** the unlock sheet shows the price and the action proceeds after purchase

#### Scenario: There is no subscription anywhere

- **WHEN** the shipped strings and billing products are read
- **THEN** no string offers, implies or refers to a subscription or a renewal

#### Scenario: Purchase unlock applies in the same session

- **WHEN** the purchase completes and the app resumes
- **THEN** the unlocked state is active immediately without a restart and the gated action proceeds

#### Scenario: The purchase is restored after reinstall

- **WHEN** the owner reinstalls the app and chooses restore in settings
- **THEN** the previously purchased unlock is active without paying again

### Requirement: The app is offline by construction with no account

The app SHALL open, show homes and assets, log an entry, set a reminder and save with the device in airplane mode and with no account created. The app SHALL NOT contain a login, sign-up, sync or account concept in its user interface. Its own manifest SHALL request only `CAMERA` and `POST_NOTIFICATIONS`, each only for its declared feature and each optional for the rest of the app. The billing purchase path is the only network-capable component.

#### Scenario: The ledger works in airplane mode

- **WHEN** the device has no network and no account exists and the owner adds an asset and logs an entry
- **THEN** both are saved and visible after a restart with no error or retry prompt

#### Scenario: Camera permission is optional

- **WHEN** the owner denies the camera permission and adds an asset without a photo
- **THEN** the asset saves normally and the app offers no repeated permission error

#### Scenario: Only declared permissions are requested

- **WHEN** the app's own `AndroidManifest.xml` is read
- **THEN** its `uses-permission` entries are limited to `CAMERA` and `POST_NOTIFICATIONS`

#### Scenario: No account concept exists

- **WHEN** the shipped screens are inspected
- **THEN** none asks the user to log in, sign up or sync an account

### Requirement: The privacy policy is reachable from inside the app

The app SHALL let the user open the declared public privacy-policy URL from inside the app, and the URL SHALL be a real public HTTPS address rather than a placeholder. The policy SHALL state that the record stays on the device and explain the billing path.

#### Scenario: Open the policy from the app

- **WHEN** the user taps the privacy-policy row
- **THEN** the declared HTTPS policy URL opens in a browser or custom tab

#### Scenario: No placeholder URL ships

- **WHEN** the declared privacy-policy URL is validated
- **THEN** it is an HTTPS URL that is not on a reserved documentation host and does not contain a placeholder

### Requirement: Settings offers language, theme and a real behaviour preference

The app SHALL provide a settings surface reachable from the main screen. It SHALL offer an in-app language picker for en-US and ru-RU using AppCompat, a light/dark/system theme choice that changes the app's theme, and at least one preference that changes app behaviour. Every preference SHALL be persisted and read by app logic; no dead setting SHALL ship.

#### Scenario: Language is changed inside the app

- **WHEN** the user chooses Russian in the in-app language row
- **THEN** the in-app copy changes to Russian without leaving the app and the choice survives a restart

#### Scenario: Theme choice changes the app

- **WHEN** the user selects Light, Dark or System
- **THEN** the app renders in that mode and the choice survives a restart

#### Scenario: A behaviour preference has an effect

- **WHEN** the user changes the behaviour preference offered in settings
- **THEN** the change is observable in the app without a restart and survives one

### Requirement: The app is born multilingual with all copy in resources

The app SHALL declare en-US as default and ru-RU as an additional locale, with a real Russian translation in `values-ru/`. Every user-facing string, including accessibility labels, SHALL be a string resource; no prose literal SHALL be compiled into composables. No pseudolocale SHALL be declared or shipped.

#### Scenario: Russian resources exist and are translated

- **WHEN** the locale resources are read
- **THEN** `values/` is the default and `values-ru/` carries translated strings, not English copies or placeholder sentinels

#### Scenario: No hardcoded prose

- **WHEN** the shipped composables are scanned
- **THEN** no user-facing prose literal is passed to a text or content-description argument

### Requirement: The slot owns its visual identity

The app SHALL declare its identity in `store/studio.json` before the UI is styled: a slot-owned eave-corner mark, the slate-blue, limewash-cream and copper-verdigris palette with ember reserved for due or overdue state, and per-shot store copy. The app theme SHALL use the same palette with explicit light and dark mappings, no dynamic colour and no default seed as the whole look.

#### Scenario: The identity is declared before styling

- **WHEN** `store/studio.json` is read
- **THEN** it names the eave-corner mark, the full palette and the store copy, and the app's theme palette matches it

#### Scenario: Due state is not carried by colour alone

- **WHEN** an asset is due or overdue
- **THEN** its due/overdue state is stated in text or shape as well as the ember colour

### Requirement: The Service Spine carries the asset history

Each asset's detail SHALL render its history as the slot-owned Service Spine timeline, with a nameplate strip (make, model, serial), a warranty tag, due-date tabs and fold-out service entry cards. Every interactive target SHALL be at least 48 dp in both dimensions, and every state SHALL be conveyed by more than colour alone.

#### Scenario: The Service Spine carries the asset history

- **WHEN** the owner opens an asset's detail screen
- **THEN** the history appears as the Service Spine timeline with its nameplate strip, warranty tag, due-date tabs and expandable entry cards

#### Scenario: Targets meet the touch floor

- **WHEN** a screen's interactive controls are measured
- **THEN** each target is at least 48 dp in both dimensions

### Requirement: Explicit refuse list

The following SHALL NOT ship in v1, and adding any requires a new OpenSpec delta and owner approval: subscription or forced trial; ads; account, login, sync or server; cloud backup service of our own; analytics SDK; location, contacts, microphone, Bluetooth or widget; solar/inverter telemetry integration; home-inspection punch-list walk; client-side paid API key or paid-provider SDK.

#### Scenario: Refuse list audit

- **WHEN** the shipped screens, permissions, dependencies and manifest are compared to this requirement
- **THEN** none of the refuse-list items appears as a shipped feature
