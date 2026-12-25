# Graphics inventory — Eave: Home Maintenance

Screenshot source status: **planned for phase 2 — real device captures composed by
`scripts/store-studio.py` after the owner's recorded release approval.** No rendered store assets
exist yet in phase 1; this document describes the inventory the pack contract requires and the
identity they will be rendered from. Nothing here claims an asset is already on disk.

## Required asset inventory (phase 2)

Both declared locales (`en-US` and `ru-RU`) receive the full composed set, plus the shared root
copies Play requires.

| Asset | Dimensions | Format / purpose |
|---|---:|---|
| `assets/icon-512.png` | 512×512 | RGBA Play store icon; full-bleed and opaque, no drawn rounded mask or shadow |
| `assets/feature-graphic-1024x500.png` | 1024×500 | RGB feature graphic, no alpha |
| `assets/<locale>/icon-512.png` | 512×512 | RGBA per-locale store icon |
| `assets/<locale>/feature-graphic-1024x500.png` | 1024×500 | RGB per-locale feature graphic |
| `assets/<locale>/phone-01..06.png` | 1080×1920 | RGB 9:16 phone screenshots (six, matching the six `screenshotCaptions`) |
| `assets/<locale>/tablet-7-01..04.png` | 1080×1920 | RGB 9:16 7-inch tablet screenshots |
| `assets/<locale>/tablet-10-01..04.png` | 1440×2560 | RGB 9:16 10-inch tablet screenshots |

`store/provenance.json` will be written by `scripts/media-capture.mjs` in phase 2 and will record the
SHA-256 of every composed asset against the signed release build it was captured from. Until that
record exists, no image is attested to a build.

## Visual identity

`store/studio.json` is the single source of truth for the identity. It declares the slot-owned
**`mark-eave`** — a gabled eave roof in verdigris over a limewash paper home/ledger plate carrying a
dark slate service tick — and the full 11-role palette: cold slate fields (`ink #10171F`,
`ink_soft #1E272F`, `ink_lift #333C46`), limewash paper (`paper #F2EFE4`), verdigris accent
(`amber #3BB3A0`, `amber_deep #14574E`, `amber_pale #CDE7DF`), copper oxide (`accent_deep #7A452A`),
muted grey (`#767D85`) and bezel tones. Ember is reserved in the app scheme for work that is due or
overdue and is not a studio role. The per-shot headlines, kickers, feature tagline (`Offline
home-equipment ledger with photos, service history, due reminders and PDF or CSV handoff — one-time
unlock.`) and pill (`OFFLINE  ·  ONE-TIME UNLOCK`) are also declared there; the slot-owned component
idea is a **Service Spine** — a vertical per-asset timeline with a nameplate strip (make · model ·
serial), warranty tag, coloured due-date tabs and a fold-out service entry card.

`store/listing.json.graphicsSource` carries the same mark and palette anchors (`mark-eave`, brand
`#10171F`, accent `#3BB3A0`) for the pack's metadata. UI iconography is vendored from a
licence-cleared set recorded in `icons/provenance.json`; the launcher mark and store composition are
slot-owned and rendered from `studio.json`, never borrowed from an icon library.

## How these are produced

`scripts/store-studio.py` renders the icon, adaptive-icon vectors, feature graphic and all
screenshots from `store/studio.json` and real captures taken by `scripts/media-capture.mjs` from
`store/journey.json`. The screen inside every mock-up is a real capture from the signed release build
(provenance chain: HEAD → `dist/release-manifest.json` → recorded release APK sha256 → APK on disk →
installed `base.apk`); the studio adds the branded field, device bezel and headline, and never
invents UI or redraws a captured screen. Re-run in phase 2 after changing the palette or after a new
capture: `python scripts/store-studio.py --slot eave-home-maintenance`.

## Large-screen assets are framed phone captures

The tablet assets are planned as framed **phone** captures rather than captures on a tablet device:
no tablet AVD exists on this machine and the emulator is not used. Play treats large-screen assets
as a claim about the large-screen experience, so the distinction is stated here rather than passed
off as tablet evidence. The tablet canvases are 9:16, the portrait ratio the Play Console states in
the 7-inch and 10-inch screenshot fields, and four screenshots are supplied for both tablet formats.
This satisfies the large-format eligibility asset count; eligibility also depends on the app's actual
large-screen quality and Play requirements at submission time.

## Screenshot plan

Six phone shots per locale correspond to the six `screenshotCaptions` in `store/listing.json`:
home ledger overview, adding a custom asset, photographing a nameplate, the per-asset service
timeline, local due-date reminders, and PDF/CSV export. `store/journey.json` is not present in
phase 1; the capture worker will author it in phase 2 to define the real device interactions that
produce those screens. No store images or `store/provenance.json` exist yet.
