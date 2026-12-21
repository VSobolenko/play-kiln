package com.gexetr.eavehomemaintenance.di

import android.app.Activity
import android.content.Context
import com.gexetr.eavehomemaintenance.data.BillingRepository
import com.gexetr.eavehomemaintenance.data.DataStoreSettingsStore
import com.gexetr.eavehomemaintenance.data.LedgerStore
import com.gexetr.eavehomemaintenance.data.PdfExporter
import com.gexetr.eavehomemaintenance.data.PhotoStore
import com.gexetr.eavehomemaintenance.data.ReminderScheduler
import com.gexetr.eavehomemaintenance.data.ReviewPromptStore
import com.gexetr.eavehomemaintenance.domain.BillingService
import com.gexetr.eavehomemaintenance.domain.LedgerRepository
import com.gexetr.eavehomemaintenance.domain.PdfExportService
import com.gexetr.eavehomemaintenance.domain.PhotoRepository
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.ReviewPrompter
import com.gexetr.eavehomemaintenance.domain.SettingsStore

/**
 * The composition root: the one place the app's concrete data implementations are constructed and
 * exposed as domain contracts.
 *
 * UI code receives this container and reads only the domain interfaces, so the dependency direction
 * stays `ui -> domain <- data`. The implementations are lazily created once per process and kept
 * alive for the container's lifetime, which also avoids creating a second DataStore delegate or a
 * second billing client per screen.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext ?: context

    /** Ledger persistence as the domain contract. */
    val ledger: LedgerRepository by lazy { LedgerStore(appContext) }

    /** App-private photo storage as the domain contract. */
    val photos: PhotoRepository by lazy { PhotoStore(appContext) }

    /** Persisted user preferences as the domain contract. */
    val settings: SettingsStore by lazy { DataStoreSettingsStore(appContext) }

    /** Local due-date reminder scheduling as the domain contract. */
    val reminders: ReminderSchedulerService by lazy { ReminderScheduler(appContext) }

    /** Service-history PDF writer as the domain contract. */
    val pdfExport: PdfExportService by lazy { PdfExporter(appContext) }

    /** Review-prompt throttle state as the domain contract. */
    val reviewPrompter: ReviewPrompter by lazy { ReviewPromptStore(appContext) }

    /**
     * Creates the single billing service for the shell.
     *
     * The activity provider is supplied by the caller because Play Billing needs a live Activity to
     * launch its purchase sheet; the implementation itself remains in the data layer.
     */
    fun newBilling(activityProvider: () -> Activity?): BillingService =
        BillingRepository(appContext, activityProvider)
}
