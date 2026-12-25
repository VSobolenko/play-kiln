package com.gexetr.eavehomemaintenance.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Rebuilds the local reminder queue after system time/date/timezone changes (and after the device
 * boots or the app is updated, if those actions are ever added to the manifest filter). Only
 * non-exported broadcast actions are listed in [HANDLED_ACTIONS]; the receiver is declared
 * `exported="false"` so only protected system broadcasts can reach it.
 */
class ReminderRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED_ACTIONS) return
        val pendingResult = goAsync()
        try {
            val appContext = context.applicationContext
            val ledger = LedgerStore(appContext).load()
            ReminderScheduler(appContext).sync(ledger)
        } catch (e: Exception) {
            Log.w(TAG, "Reminder reschedule after $action failed: ${e.javaClass.simpleName}")
        } finally {
            pendingResult.finish()
        }
    }

    companion object {
        private const val TAG = "ReminderReschedule"
        val HANDLED_ACTIONS: Set<String> = setOf(
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
        )
    }
}
