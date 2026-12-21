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
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gexetr.eavehomemaintenance.MainActivity
import com.gexetr.eavehomemaintenance.R
import com.gexetr.eavehomemaintenance.domain.DueDates
import com.gexetr.eavehomemaintenance.domain.Ledger
import com.gexetr.eavehomemaintenance.domain.ReminderSchedulerService
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Schedules local, inexact due-date reminders through WorkManager.
 *
 * One unique one-time work item per reminder (`eave_reminder_<id>`), tagged `eave_reminders`.
 * The work fires at 09:00 local time on the due date (or immediately when the date is already
 * today/overdue) and carries everything [ReminderWorker] needs to post the notification, so the
 * worker never has to read the ledger or reach a network. No exact-alarm permission is used.
 */
class ReminderScheduler(private val context: Context) : ReminderSchedulerService {

    private val appContext: Context = context.applicationContext ?: context

    override fun ensureChannel() {
        ensureChannel(appContext)
    }

    /** Schedules one reminder, replacing any previously queued work under the same reminder id. */
    override fun schedule(
        reminderId: String,
        assetId: String,
        assetName: String,
        taskLabel: String,
        dueDate: LocalDate,
    ) {
        ensureChannel(appContext)
        val inputData = Data.Builder()
            .putString(KEY_REMINDER_ID, reminderId)
            .putString(KEY_ASSET_NAME, assetName)
            .putString(KEY_TASK_LABEL, taskLabel)
            .putLong(KEY_DUE_EPOCH_DAY, dueDate.toEpochDay())
            .build()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(initialDelayUntil(dueDate))
            .setInputData(inputData)
            .addTag(TAG)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            uniqueWorkName(reminderId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    /** Cancels the queued reminder for [reminderId]. */
    override fun cancel(reminderId: String) {
        WorkManager.getInstance(appContext).cancelUniqueWork(uniqueWorkName(reminderId))
    }

    /**
     * Rebuilds the whole reminder queue from [ledger]: every interval with a future-or-today next
     * due date and every asset with a future-or-today warranty end is scheduled, and stale work
     * from earlier ledgers is cancelled first.
     */
    override fun sync(ledger: Ledger, today: LocalDate) {
        ensureChannel(appContext)
        WorkManager.getInstance(appContext).cancelAllWorkByTag(TAG)
        for (asset in ledger.assets) {
            for (interval in asset.intervals) {
                val dueDate = DueDates.nextIntervalDue(interval) ?: continue
                if (!dueDate.isBefore(today)) {
                    schedule(
                        reminderId = interval.id,
                        assetId = asset.id,
                        assetName = asset.name,
                        taskLabel = interval.taskLabel,
                        dueDate = dueDate,
                    )
                }
            }
            val warrantyDue = DueDates.parseDate(asset.warrantyEnd) ?: continue
            if (!warrantyDue.isBefore(today)) {
                schedule(
                    reminderId = "${asset.id}:warranty",
                    assetId = asset.id,
                    assetName = asset.name,
                    taskLabel = appContext.getString(R.string.reminder_warranty_label),
                    dueDate = warrantyDue,
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "eave_due_reminders"
        const val TAG = "eave_reminders"

        private const val WORK_NAME_PREFIX = "eave_reminder_"
        private const val REMINDER_HOUR = 9

        /** Creates the single reminder channel idempotently (API 26+). */
        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appContext = context.applicationContext ?: context
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    appContext.getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                NotificationManagerCompat.from(appContext).createNotificationChannel(channel)
            }
        }

        private fun uniqueWorkName(reminderId: String): String = "$WORK_NAME_PREFIX$reminderId"
    }

    private fun initialDelayUntil(dueDate: LocalDate): Duration {
        val zone = ZoneId.systemDefault()
        val target = dueDate.atTime(LocalTime.of(REMINDER_HOUR, 0)).atZone(zone).toInstant()
        val now = Instant.now()
        val delay = Duration.between(now, target)
        return if (delay.isNegative || delay.isZero) Duration.ZERO else delay
    }
}

/**
 * Posts one due-date notification for the reminder encoded in [inputData].
 *
 * Every path returns `Result.success()`: a denied notification permission or a revoked grant is an
 * expected state (the in-app due list still shows the reminder), not a failure worth retrying.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val assetName = inputData.getString(KEY_ASSET_NAME) ?: return Result.success()
        val taskLabel = inputData.getString(KEY_TASK_LABEL).orEmpty()
        val dueEpochDay = inputData.getLong(KEY_DUE_EPOCH_DAY, NO_DUE_DATE)
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.success()
        if (dueEpochDay == NO_DUE_DATE) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }
        val manager = NotificationManagerCompat.from(applicationContext)
        if (!manager.areNotificationsEnabled()) return Result.success()

        ReminderScheduler.ensureChannel(applicationContext)

        val dueDate = LocalDate.ofEpochDay(dueEpochDay)
        val locale: Locale = applicationContext.resources.configuration.locales[0]
        val dateText = dueDate.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale),
        )
        val body = if (taskLabel.isBlank()) dateText else "$taskLabel · $dateText"

        val notificationId = reminderId.hashCode()
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(assetName)
            .setContentText(body)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching { manager.notify(notificationId, notification) }
        return Result.success()
    }

    private companion object {
        const val NO_DUE_DATE = Long.MIN_VALUE
    }
}

private const val KEY_REMINDER_ID = "reminderId"
private const val KEY_ASSET_NAME = "assetName"
private const val KEY_TASK_LABEL = "taskLabel"
private const val KEY_DUE_EPOCH_DAY = "dueDateEpochDay"
