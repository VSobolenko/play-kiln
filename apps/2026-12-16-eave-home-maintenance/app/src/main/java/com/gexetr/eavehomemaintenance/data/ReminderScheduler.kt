package com.gexetr.eavehomemaintenance.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.gexetr.eavehomemaintenance.MainActivity
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ReminderPlan
import com.gexetr.eavehomemaintenance.domain.ReminderNotificationPolicy
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import com.gexetr.eavehomemaintenance.domain.WARRANTY_LABEL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Platform implementation of [ReminderSchedulerService] using WorkManager (one unique work item
 * per task, tagged so a sync can replace the whole queue) and a single notification channel.
 *
 * Entitlement is enforced here — the single scheduling boundary — and again in [ReminderWorker]
 * before posting: when locked, all pending work and posted notifications are cancelled. The
 * ledger remains fully usable; only reminder scheduling/notifications are paid.
 */
class ReminderScheduler(
    context: Context,
    private val isUnlocked: () -> Boolean = { localEntitlementUnlocked(context) },
    private val clock: () -> Instant = { Instant.now() },
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
) : ReminderSchedulerService {

    private val appContext: Context = context.applicationContext
    private val notificationState = ReminderNotificationState(appContext)

    override fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = appContext.getString(R.string.reminder_channel_description)
        }
        manager.createNotificationChannel(channel)
    }

    override fun schedule(
        reminderId: String,
        assetId: String,
        assetName: String,
        taskLabel: String,
        dueDate: LocalDate,
        intervalId: String?,
    ) {
        ensureChannel()
        if (!isUnlocked()) {
            cancel(reminderId)
            return
        }
        val now = clock()
        val currentZone = zone()
        val dueAt = ReminderPlan.dueInstant(dueDate, currentZone)
        val delay = ReminderPlan.delayMillis(now, dueAt)
        val request = buildWorkRequest(
            reminderId = reminderId,
            assetId = assetId,
            intervalId = intervalId,
            assetName = assetName,
            taskLabel = taskLabel,
            isWarranty = reminderId.endsWith(":warranty"),
            dueDate = dueDate,
            delayMillis = delay,
        )
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            uniqueWorkName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancel(reminderId: String) {
        WorkManager.getInstance(appContext).cancelUniqueWork(uniqueWorkName(reminderId))
        NotificationManagerCompat.from(appContext).cancel(notificationId(reminderId))
        notificationState.remove(reminderId)
    }

    override fun sync(ledger: Ledger, today: LocalDate) {
        ensureChannel()
        val unlocked = isUnlocked()
        val now = clock()
        val currentZone = zone()
        val plan = ReminderPlan.build(ledger, now, currentZone, isUnlocked = unlocked)
        val workManager = WorkManager.getInstance(appContext)
        val notifier = NotificationManagerCompat.from(appContext)

        // Remove stale queued work for tasks that disappeared or were completed/disabled.
        workManager.cancelAllWorkByTag(WORK_TAG)
        val notifiedBefore = notificationState.snapshot()
        val toCancel = ReminderNotificationPolicy.notificationsToCancel(
            plan.dueByReminderId,
            notifiedBefore,
        )
        for (reminderId in toCancel) {
            notifier.cancel(notificationId(reminderId))
            notificationState.remove(reminderId)
        }
        if (!unlocked) return

        val alreadyNotified = notificationState.snapshot()
        for (item in plan.schedules) {
            val dueEpochDay = item.dueDate.toEpochDay()
            if (!ReminderNotificationPolicy.shouldPost(
                    item.reminderId,
                    item.dueDate,
                    alreadyNotified[item.reminderId],
                )
            ) {
                // Same due date already notified: keep it suppressed until the due date changes.
                continue
            }
            val request = buildWorkRequest(
                reminderId = item.reminderId,
                assetId = item.assetId,
                intervalId = item.intervalId,
                assetName = item.assetName,
                taskLabel = item.taskLabel,
                isWarranty = item.isWarranty,
                dueDate = item.dueDate,
                delayMillis = item.delayMillis,
            )
            workManager.enqueueUniqueWork(
                uniqueWorkName(item.reminderId),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    private fun buildWorkRequest(
        reminderId: String,
        assetId: String,
        intervalId: String?,
        assetName: String,
        taskLabel: String,
        isWarranty: Boolean,
        dueDate: LocalDate,
        delayMillis: Long,
    ) = OneTimeWorkRequestBuilder<ReminderWorker>()
        .addTag(WORK_TAG)
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
        .setInputData(
            Data.Builder()
                .putString(KEY_REMINDER_ID, reminderId)
                .putString(KEY_ASSET_ID, assetId)
                .putString(KEY_INTERVAL_ID, intervalId)
                .putString(KEY_ASSET_NAME, assetName)
                .putString(KEY_TASK_LABEL, taskLabel)
                .putBoolean(KEY_IS_WARRANTY, isWarranty)
                .putLong(KEY_DUE_EPOCH_DAY, dueDate.toEpochDay())
                .build(),
        )
        .build()

    companion object {
        const val CHANNEL_ID: String = "eave_due_reminders"
        const val WORK_TAG: String = "eave_due_reminders"
        const val KEY_REMINDER_ID: String = "reminder_id"
        const val KEY_ASSET_ID: String = "asset_id"
        const val KEY_INTERVAL_ID: String = "interval_id"
        const val KEY_ASSET_NAME: String = "asset_name"
        const val KEY_TASK_LABEL: String = "task_label"
        const val KEY_IS_WARRANTY: String = "is_warranty"
        const val KEY_DUE_EPOCH_DAY: String = "due_epoch_day"

        /** Intent extras attached to the notification tap deep link; read by the UI host. */
        const val EXTRA_ASSET_ID: String = "com.gexetr.eavehomemaintenance.extra.ASSET_ID"
        const val EXTRA_REMINDER_ID: String = "com.gexetr.eavehomemaintenance.extra.REMINDER_ID"
        const val EXTRA_INTERVAL_ID: String = "com.gexetr.eavehomemaintenance.extra.INTERVAL_ID"

        fun uniqueWorkName(reminderId: String): String = "reminder_$reminderId"

        fun notificationId(reminderId: String): Int = reminderId.hashCode()
    }
}

/**
 * Posts the due notification for one scheduled task. Re-checks the entitlement and the
 * last-notified due date so a resync or a delayed retry never duplicates a notification, and
 * carries the asset/interval ids so the tap opens the asset.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val reminderId = inputData.getString(ReminderScheduler.KEY_REMINDER_ID) ?: return Result.success()
        val dueEpochDay = inputData.getLong(ReminderScheduler.KEY_DUE_EPOCH_DAY, Long.MIN_VALUE)
        if (dueEpochDay == Long.MIN_VALUE) return Result.success()
        if (!localEntitlementUnlocked(applicationContext)) return Result.success()

        val dueDate = runCatching { LocalDate.ofEpochDay(dueEpochDay) }.getOrNull() ?: return Result.success()
        val state = ReminderNotificationState(applicationContext)
        if (!ReminderNotificationPolicy.shouldPost(reminderId, dueDate, state.lastNotifiedEpochDay(reminderId))) {
            return Result.success()
        }

        val assetId = inputData.getString(ReminderScheduler.KEY_ASSET_ID) ?: return Result.success()
        val intervalId = inputData.getString(ReminderScheduler.KEY_INTERVAL_ID)
        val assetName = inputData.getString(ReminderScheduler.KEY_ASSET_NAME) ?: return Result.success()
        val isWarranty = inputData.getBoolean(ReminderScheduler.KEY_IS_WARRANTY, false)
        val rawLabel = inputData.getString(ReminderScheduler.KEY_TASK_LABEL) ?: WARRANTY_LABEL
        val context = applicationContext
        val scheduler = ReminderScheduler(context)
        scheduler.ensureChannel()

        val locale = Locale.getDefault()
        val dateText = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(dueDate)
        val contentText = if (isWarranty || rawLabel == WARRANTY_LABEL) {
            context.getString(R.string.due_status_warranty, dateText)
        } else {
            "$rawLabel · $dateText"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderScheduler.EXTRA_ASSET_ID, assetId)
            putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
            if (intervalId != null) {
                putExtra(ReminderScheduler.EXTRA_INTERVAL_ID, intervalId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ReminderScheduler.notificationId(reminderId),
            tapIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val builder = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(assetName)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (!hasNotificationPermission(context)) return Result.success()
        NotificationManagerCompat.from(context).notify(ReminderScheduler.notificationId(reminderId), builder.build())
        state.markNotified(reminderId, dueEpochDay)
        return Result.success()
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}

/** Tracks the last notified due date per reminder id so resyncs never duplicate notifications. */
internal class ReminderNotificationState(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun snapshot(): Map<String, Long> =
        prefs.all.mapNotNull { (key, value) ->
            val day = value as? Long ?: return@mapNotNull null
            key to day
        }.toMap()

    fun lastNotifiedEpochDay(reminderId: String): Long? =
        if (prefs.contains(reminderId)) prefs.getLong(reminderId, Long.MIN_VALUE) else null

    fun markNotified(reminderId: String, dueEpochDay: Long) {
        prefs.edit().putLong(reminderId, dueEpochDay).apply()
    }

    fun remove(reminderId: String) {
        prefs.edit().remove(reminderId).apply()
    }

    companion object {
        const val PREFS_NAME: String = "reminder_notifications"
    }
}
