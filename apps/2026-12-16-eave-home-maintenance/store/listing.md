# Google Play listing — Eave: Home Maintenance

## Schema

`listing.json` schema version 1 requires identity fields (`appName`, `slug`,
`applicationId`, `idea`), publishing fields (`defaultLocale`, `category`, `tags`,
`contactEmail`, `privacyPolicyUrl`), locale copy, safety declarations, permissions,
ads/content-rating declarations, and `graphicsSource`. Each locale contains `title`,
`shortDescription`, `fullDescription`, six `screenshotCaptions`, and at least three
`featureBullets`.

## en-US

### Title (22/30)

Eave: Home Maintenance

### Short description (65/80)

Offline home maintenance log: assets, photos, reminders, PDF/CSV.

### Full description (1920/4000)

Eave is an offline service-record ledger for the house you actually live in. It keeps every appliance and home system — including custom types such as a fridge water filter, freezer, sump pump, water softener, septic system, well, roof, gutters or generator — together with its make, model, serial number, install date and warranty end.

What you can do
• Add any asset by hand and record its nameplate with a photo from the camera or your gallery.
• Log each service, repair, filter change or inspection with the date, cost, vendor, note and an optional receipt photo.
• Read a per-asset service timeline that shows the whole history of the equipment in one place.
• Set recurring intervals — a fridge water filter every six months, a boiler service every year — and get local reminders when a task or a warranty date is coming due.
• Export a clean PDF service-history report or a CSV of every asset and entry, then share it through Android or save it to a folder you choose.
• Import existing records from CSV or pasted text, and save or restore a full JSON backup through the system file picker.
• Undo a deletion or an edit when a finger slips.

Private and offline
• Your ledger and the photos you attach stay in the app's private storage on this phone. The app has no account, no sign-in, no server, no analytics and no ads.
• Nameplate and receipt photos are taken with the camera or picked from your gallery and remain on the device. Reminders are scheduled locally with no remote push.
• There is nothing to subscribe to and nothing to log in to.

Pricing
• Free: one asset with its service timeline.
• One-time $6.99 purchase (product eave_unlock): unlimited assets, nameplate and receipt photos, recurring and warranty due-date reminders, and PDF and CSV export. The purchase is permanent and does not renew.

Have a wish or hit something that got in your way? Tell us in a Play review — we read those notes.

### Screenshot captions

1. Every asset in one ledger
2. Add any system or appliance
3. Photograph the nameplate
4. Log service on a timeline
5. Local due-date reminders
6. Export a PDF or CSV history

### Feature bullets

- Custom assets: fridge water filter, sump pump, septic, roof, gutters and more
- Nameplate and receipt photos taken with the camera or picked from the gallery
- Service timeline with date, cost, vendor, note and receipt
- Local due-date and warranty reminders with no account or server
- PDF and CSV export through Android share or the system file picker

## ru-RU

### Title (17/30)

Eave: Журнал дома

### Short description (69/80)

Офлайн-журнал обслуживания дома: техника, фото, напоминания, PDF/CSV.

### Full description (1945/4000)

Eave — офлайн-журнал обслуживания дома, в котором вы действительно живёте. Приложение хранит каждую единицу техники и домашнюю систему — включая свои типы вроде фильтра холодильника, морозильника, дренажного насоса, умягчителя воды, септика, скважины, крыши, водостоков или генератора — вместе с маркой, моделью, серийным номером, датой установки и окончанием гарантии.

Что можно делать
• Добавлять любую технику вручную и фотографировать её шильдик камерой или выбирать фото из галереи.
• Записывать каждое обслуживание, ремонт, замену фильтра или осмотр: дата, стоимость, мастер, заметка и фото чека.
• Смотреть историю обслуживания по каждой единице техники в одном месте.
• Задавать периодичность — фильтр холодильника раз в шесть месяцев, обслуживание котла раз в год — и получать локальные напоминания о задаче или окончании гарантии.
• Выгружать аккуратный отчёт об обслуживании в PDF или таблицу CSV со всей техникой и записями, отправлять его через Android или сохранять в выбранную папку.
• Импортировать прежние записи из CSV или вставленного текста, а также сохранять и восстанавливать полную резервную копию JSON через системный выбор файла.
• Отменять удаление или правку, если палец промахнулся.

Приватность и офлайн
• Журнал и прикреплённые фото хранятся только в приватном хранилище приложения на этом телефоне. В приложении нет аккаунта, входа, сервера, аналитики и рекламы.
• Фото шильдиков и чеков делаются камерой или выбираются из галереи и остаются на устройстве. Напоминания планируются локально, без удалённых рассылок.
• Подписок нет, входить никуда не нужно.

Цена
• Бесплатно: одна единица техники и её история обслуживания.
• Разовая покупка за $6.99 (товар eave_unlock): безлимит техники, фото шильдиков и чеков, повторяющиеся напоминания и напоминания об окончании гарантии, экспорт в PDF и CSV. Покупка постоянная и не продлевается.

Есть пожелание или что-то мешает? Напишите об этом в отзыве Play — мы читаем.

### Screenshot captions

1. Вся техника в одном журнале
2. Добавьте любую систему
3. Сфотографируйте шильдик
4. История обслуживания
5. Локальные напоминания
6. Экспорт истории в PDF и CSV

### Feature bullets

- Свои типы техники: фильтр холодильника, дренажный насос, септик, крыша, водостоки и другое
- Фото шильдиков и чеков камерой или из галереи
- История обслуживания с датой, стоимостью, мастером и заметкой
- Локальные напоминания о сроках и гарантии без аккаунта и сервера
- Экспорт в PDF и CSV через Android или системный выбор файла

## Store metadata

- **Category:** `HOUSE_AND_HOME` (Play Console: House & Home)
- **Tags:** `home maintenance`, `homeowner`, `appliance log`, `service record`, `offline`, `reminders`
- **Default locale:** `en-US`; additional locale: `ru-RU`
- **Contact email:** `v.sobolenko.vs@gmail.com`
- **Privacy policy URL:** `https://example.com/privacy` — placeholder in phase 1; the orchestrator publishes `store/privacy.md` and records the real public HTTPS URL with `node scripts/publish-privacy.mjs --slot eave-home-maintenance` before release.

## Pricing

- **Free tier:** one asset with its service timeline; no photos, no due-date reminders and no export.
- **One-time in-app product `eave_unlock`:** **$6.99** — permanent unlock for unlimited assets, nameplate and receipt photos, recurring and warranty due-date reminders, and PDF and CSV export.
- No subscription, no ads, no account. Local prices and taxes are handled by Google Play.
