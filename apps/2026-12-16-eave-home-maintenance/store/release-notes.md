# Release notes — Eave: Home Maintenance

The release screen asks for two things no other pack document carries.

## Release name

An internal Play Console label. It is never shown to a user; it exists so the console's release
list can tell one build from another. Play prefills it from the bundle's `versionName`, so it must
agree with what was uploaded, and this line is checked against `dist/release-manifest.json`.

**Use:** `0.1.0 (1)`

## What's new

Unlike the release name, this **is** shown on the store page. Play puts every language in a **single
text box** and separates them with a tag whose name is the language, the tags on their own lines:

```text
<en-US>
Eave keeps every appliance and home system — from the fridge water filter to the roof and gutters — with its nameplate photo, serial, warranty end and service timeline on your phone. Log repairs and filter changes, set local due-date reminders, and export a clean PDF or CSV history to share or save. Works offline, with no account and no ads; a one-time $6.99 unlock adds unlimited assets, photos, reminders and export. Have a wish or hit a snag? Tell us in a Play review — we read them.
</en-US>
<ru-RU>
Eave хранит всю технику и системы дома — от фильтра холодильника до крыши и водостоков — с фото шильдика, серийным номером, гарантией и историей обслуживания в телефоне. Записывайте ремонты и замену фильтров, ставьте локальные напоминания, выгружайте историю в PDF или CSV и делитесь ею. Работает офлайн, без аккаунта и рекламы; разовая покупка за $6.99 открывает безлимит техники, фото, напоминания и экспорт. Есть пожелание или нашли ошибку? Напишите в отзыве Play — мы читаем.
</ru-RU>
```

Select everything inside the block above and paste it into Play's release-notes box as one piece —
this is Play's own format, not a representation of it, so there is nothing to reassemble. Play caps
each language at 500 characters and truncates silently, so every note in the block is measured when
the pack is validated.
