# Privacy policy — Eave: Home Maintenance

**Applies to:** the Eave: Home Maintenance Android app (`com.gexetr.eavehomemaintenance`), published on Google Play.
**Last updated:** 2026-12-16.

## The short version

Eave keeps your home maintenance records on your phone. It creates no account, runs no analytics or
advertising, and does not transmit the records or photos you add. The only time the app contacts the
network is when you buy or restore the one-time unlock, and that purchase is processed by Google Play.

## What the app stores, and where

The app stores what you enter: homes, custom assets (name, type, make, model, serial number, install
date, warranty end, recurring intervals), service entries (date, kind, cost, vendor, note), the
nameplate and receipt photos you attach, and the preferences you choose in Settings (theme, language,
haptic feedback). All of it is written to the app's private storage on your device. Photos you take
with the camera or pick from your gallery are copied into the app's private photo directory and stay
on the device; the app does not upload them. Uninstalling the app removes these local records and
photos from the device.

If you have Android's own backup switched on, the operating system may copy the app's data to your
personal Google account so you can restore it on a new device. That copy is controlled by Android
and by your device settings; the developer never receives it. You can turn it off in Android's
settings at any time.

## Permissions

- **Camera (`android.permission.CAMERA`)** — requested at runtime only when you choose to photograph
  a nameplate or a receipt. The photo is captured into the app's private storage. If you deny the
  permission, the rest of the app and the gallery picker still work.
- **Notifications (`android.permission.POST_NOTIFICATIONS`, Android 13+)** — used only for the local
  due-date and warranty reminders you set. Reminders are scheduled on the device with WorkManager and
  a local notification channel; no remote push service and no server are involved. Denial disables
  reminders and nothing else.
- Gallery attachments use the Android system Photo Picker, which asks for no storage or gallery
  permission. Exports, imports and JSON backups use Android's Storage Access Framework
  (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`), and sharing uses `ACTION_SEND` with
  `FileProvider`; these open only the files or destinations you choose.
- The bundled Google Play Billing library adds network access (`INTERNET` and
  `ACCESS_NETWORK_STATE`) so Google Play can complete and restore the one-time purchase. The app
  itself opens no network connection and sends nothing to the developer.

## What the app does not do

- It creates no account and has no login.
- It contains no analytics, no crash reporting, no advertising SDK and no tracking.
- It does not use generative AI, OCR or any external service on your records or photos.
- It does not sell, share or transmit your ledger, photos or service history. An export leaves the
  device only when you tap Share or Save and choose a destination yourself.

## The one-time purchase

The unlock `eave_unlock` is sold through Google Play Billing. When you buy or restore it, Google Play
— not this app — processes the payment. Your payment instrument is handled entirely by Google Play
and never reaches the app. The app receives only the result: which product you bought and whether you
are entitled to it. Google's handling of your payment and account data is governed by
[Google's Privacy Policy](https://policies.google.com/privacy) and the
[Google Play Terms of Service](https://play.google.com/about/play-terms/).

Play Billing reports the purchase record — the product identifier you bought and its entitlement
state — and the app keeps that entitlement on the device so the unlock survives a reinstall. That
record belongs to your Google account, not to the developer.

## Children

Eave is a home-record tool and is not directed at children. It is not in a child-directed programme.

## Your choices and deletion

- Every home, asset, service entry, photo and setting the app stores is yours to edit or delete inside
  the app. Deletions and edits can be undone while you remain in the app.
- Uninstalling the app deletes everything it stored on the device. You can also clear the app's
  storage in Android's settings.
- Because the developer holds nothing about you on any server, there is nothing to request from the
  developer. If you have a question, write to the address below.

## Changes

If this policy changes, the updated text is published at the same address with a new "last updated"
date, and the version shown inside the app is updated with it.

## Contact

Questions about this policy can be sent to **v.sobolenko.vs@gmail.com**.
