package com.rajgarg.snapspend.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

internal const val KEY_IS_TEST = "is_test"
private const val REMINDER_HOUR = 9
private const val WORK_NAME = "monthly_reminder_work"
private const val TEST_WORK_NAME = "monthly_reminder_test"

/** Next "<day> of the month at 9:00 AM" strictly after [now]. Pure function, easy to unit test. */
internal fun nextReminderTime(day: Int, now: ZonedDateTime): ZonedDateTime {
    val safeDay = day.coerceIn(1, 28) // 1..28 exists in every month
    val thisMonth = now
        .withDayOfMonth(safeDay)
        .withHour(REMINDER_HOUR)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)
    return if (thisMonth.isAfter(now)) thisMonth else thisMonth.plusMonths(1)
}

@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val workManager get() = WorkManager.getInstance(context)

    /** Schedules one reminder for the next occurrence of [day]. Replaces any existing one. */
    fun schedule(day: Int) {
        val now = ZonedDateTime.now()
        val delayMillis = Duration.between(now, nextReminderTime(day, now)).toMillis()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        // REPLACE also cancels a running copy; the worker calls this as its very last step.
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    /** Runs the real worker right now, without touching the monthly schedule. */
    fun sendTestNow() {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(workDataOf(KEY_IS_TEST to true))
            .build()
        workManager.enqueueUniqueWork(TEST_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }
}