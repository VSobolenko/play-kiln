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
Eave keeps every appliance and home system — from the fridge water filter to the roof and gutters — with nameplate photos, serials, warranty dates and service history. Log repairs, keep local reminders and export a PDF or CSV history. Works offline, with no account and no ads. Free: up to 4 assets with photos, 1 service entry, manual backup/restore and CSV import. One-time unlock: unlimited assets and entries, recurring reminders, PDF/CSV export. Tell us in a Play review what you think.
</en-US>
<ru-RU>
Eave хранит технику и системы дома — от фильтра холодильника до крыши и водостоков — с фото шильдиков, серийными номерами, гарантией и историей обслуживания. Записывайте ремонты, ставьте локальные напоминания и выгружайте историю в PDF или CSV. Работает офлайн, без аккаунта и рекламы. Бесплатно: до 4 единиц техники с фото, 1 запись обслуживания, резервная копия и импорт CSV. Разовая покупка: безлимит техники и записей, напоминания, экспорт PDF и CSV. Расскажите в отзыве Play, что думаете.
</ru-RU>
```

Select everything inside the block above and paste it into Play's release-notes box as one piece —
this is Play's own format, not a representation of it, so there is nothing to reassemble. Play caps
each language at 500 characters and truncates silently, so every note in the block is measured when
the pack is validated.
