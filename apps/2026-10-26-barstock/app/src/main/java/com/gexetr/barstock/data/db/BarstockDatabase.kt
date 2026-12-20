package com.gexetr.barstock.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration

/**
 * The one local source of truth (annex A §A.13, brief §8.4).
 *
 * Thirteen entities, one converter class, `version = 1`, and the schema exported to
 * `app/schemas/` so a migration test can open the previous version instead of a hand-copied
 * fixture. Everything the app knows lives here: jobs, the material catalogue, the shelf, plans,
 * cut tickets and the movement ledger. There is no account, no server and no sync — a restore of a
 * backup is the only way data enters from outside, and that path validates before it replaces.
 *
 * ## Why the builder is this small
 *
 * [create] deliberately offers no `fallbackToDestructiveMigration()`. That call is the one line
 * that turns a missing migration into silent, total data loss — a shop's whole ledger replaced by
 * an empty database, with the app reporting success. A version bump with no migration must fail
 * loudly at open time; a slot that cannot describe the migration is a slot that has not decided
 * what happens to the data it promised to keep.
 *
 * It is also the only place a database is constructed: whoever builds a second one by hand — in a
 * test, in a benchmark, in a preview — forks the schema and the converter set away from this file.
 */
@Database(
    entities = [
        JobEntity::class,
        PartEntity::class,
        MaterialSpecEntity::class,
        StockOptionEntity::class,
        InventoryBatchEntity::class,
        StockPieceEntity::class,
        PlanRevisionEntity::class,
        PlanBarEntity::class,
        CutExecutionEntity::class,
        CutStepExecutionEntity::class,
        ExecutionBarOutcomeEntity::class,
        StockMovementEntity::class,
        StockReservationEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(StatusConverters::class)
abstract class BarstockDatabase : RoomDatabase() {

    abstract fun jobDao(): JobDao

    abstract fun partDao(): PartDao

    abstract fun materialSpecDao(): MaterialSpecDao

    abstract fun stockOptionDao(): StockOptionDao

    abstract fun inventoryBatchDao(): InventoryBatchDao

    abstract fun stockPieceDao(): StockPieceDao

    abstract fun planRevisionDao(): PlanRevisionDao

    abstract fun planBarDao(): PlanBarDao

    abstract fun cutExecutionDao(): CutExecutionDao

    abstract fun cutStepExecutionDao(): CutStepExecutionDao

    abstract fun executionBarOutcomeDao(): ExecutionBarOutcomeDao

    abstract fun stockMovementDao(): StockMovementDao

    abstract fun stockReservationDao(): StockReservationDao

    companion object {

        /**
         * v1 is the first version, so there is nothing to migrate *from*. The array exists rather
         * than being omitted so that adding v2 is a change to a named list in this file, next to
         * the version number it has to agree with — the two cannot drift apart quietly.
         */
        private val MIGRATIONS: Array<Migration> = emptyArray()

        /** The shipped database file name; `debug` builds use the same one, as the app id differs. */
        const val DATABASE_NAME: String = "barstock.db"

        fun create(context: Context, name: String = DATABASE_NAME): BarstockDatabase =
            Room.databaseBuilder(context.applicationContext, BarstockDatabase::class.java, name)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}
