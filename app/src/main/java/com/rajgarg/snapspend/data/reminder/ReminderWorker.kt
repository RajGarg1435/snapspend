package com.rajgarg.snapspend.data.reminder

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rajgarg.snapspend.data.repository.ExpenseRepository
import com.rajgarg.snapspend.data.settings.SettingsRepository
import com.rajgarg.snapspend.ui.components.currentYearMonth
import com.rajgarg.snapspend.ui.components.endMillisUtc
import com.rajgarg.snapspend.ui.components.formatMoney
import com.rajgarg.snapspend.ui.components.startMillisUtc
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val expenseRepository: ExpenseRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: ReminderScheduler
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val isTest = inputData.getBoolean(KEY_IS_TEST, false)
        val settings = settingsRepository.settings.first()

        // The user may have switched the reminder off after this work was scheduled.
        if (!isTest && !settings.reminderEnabled) return Result.success()

        val month = currentYearMonth()
        val totalMinor = expenseRepository
            .observeExpensesBetween(month.startMillisUtc(), month.endMillisUtc())
            .first()
            .sumOf { it.expense.amountMinor }

        showReminderNotification(
            context = applicationContext,
            monthTotalText = if (totalMinor > 0) formatMoney(totalMinor, "INR") else null
        )

        // Chain the next month's reminder (last step, see note in ReminderScheduler).
        if (!isTest) scheduler.schedule(settings.reminderDay)
        return Result.success()
    }
}