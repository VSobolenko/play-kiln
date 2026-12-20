---
name: android-room-schema-and-migration
description: Add, change or migrate a Room database in a shipped app. Use when an entity changes, the schema version bumps, a migration must be written and tested, or a Room startup failure is being debugged.
---

# Room schemas and migrations

A shipped app's database holds the user's only copy of their data. A version bump without a
migration is silent, total data loss, and Room will do it cheerfully if you ask.

## Schema export, committed

- `@Database(exportSchema = true)` - never leave the default and assume it exports.
- Point KSP at a committed directory inside the module:
  ```kotlin
  ksp {
      arg("room.schemaLocation", "$projectDir/schemas")
      arg("room.generateKotlin", "true")
  }
  ```
- `app/schemas/<applicationId>.<DatabaseClass>/<version>.json` is a **build input**, not a cache.
  Commit it. A migration test opens the previous version from this file; a hand-copied fixture
  drifts from the generated schema and the test then proves nothing.
- Expose it to `androidTest` so `MigrationTestHelper` can read it:
  ```kotlin
  sourceSets {
      getByName("androidTest").assets.directories.add("$projectDir/schemas")
  }
  ```

## The builder

- No `fallbackToDestructiveMigration()` in a shipped app. It converts "I forgot a migration" into
  "the user's data is gone and the app reported success". If the development-only variant needs it,
  keep it out of release, and say why in a comment.
- One `create()` in the database file, migrations in one named array beside the version number, so
  the two cannot drift apart quietly (BarStock's `BarstockDatabase` is the reference shape).
- Bump `version` and add the `Migration` in the same change. They are one edit.

## Writing a migration

- Prefer **additive** migrations: new table, new nullable column, new index. A renamed or dropped
  column is a data-loss decision - say what happens to the old values.
- SQL must be exact. `ALTER TABLE x ADD COLUMN y TEXT NOT NULL DEFAULT ''` is legal;
  `NOT NULL` with no default on a populated table fails at runtime, on a user's phone.
- Create the same indexes Room would generate, or the new schema's `identityHash` will not match
  and Room throws at open time with a confusing message.
- Backfill inside the migration when a column becomes meaningful: `UPDATE` rows in the same
  `migrate()` call, not lazily on next read (a lazy backfill is a bug that surfaces months later).

## Testing: `MigrationTestHelper` (androidTest)

```kotlin
@get:Rule
val helper = MigrationTestHelper(
    InstrumentationRegistry.getInstrumentation(),
    BarstockDatabase::class.java,
)
```

- For each hop (or each released version to the newest), open the **old** version from the exported
  schema, insert representative rows, run the migration, open the new version, and assert the rows
  survived - values, not just row counts.
- The test must fail when the migration is deleted: remove it from the array once and watch the
  test fail. A migration test that passes both ways proves nothing
  (`.cursor/rules/verification-discipline.mdc`).
- Keep one test per hop rather than one giant chain, so a failure names the version that broke.

## DAO and usage rules

- Multi-row writes that must be atomic go in one `@Transaction` DAO method or
  `database.withTransaction { }`. BarStock's reconciliation writes six tables in one block because a
  partial commit is a ledger that disagrees with the shelf.
- No database access on the main thread. Room throws, or worse, ANRs first.
- A screen observes `Flow`, a one-shot question is `suspend`. A `Flow` for a one-shot read keeps an
  observer and cursor alive for nothing.
- Every list query has a deterministic `ORDER BY` ending in a unique column.
- No DAO decides a business rule: `WHERE` narrows what is returned, never what is allowed.

## Done criterion (it must be able to fail)

- `MigrationTestHelper` runs v1 -> vN with rows inserted at every released version, and every row's
  values survive.
- Delete the migration from the array: the test fails. Restore it: the test passes.
- `fallbackToDestructiveMigration` appears nowhere in the app's shipped source.

Run the migration test on the attached device with Gradle's instrumented task
(`./gradlew :app:connectedDebugAndroidTest`). `node scripts/run-slot-tests.mjs --slot <slug>` runs
the JVM unit tests only (`testDebugUnitTest`), so a green unit run is not evidence about a
migration test.
