package com.rajgarg.snapspend

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.rajgarg.snapspend.data.reminder.createReminderChannel
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SnapSpendApp : Application(), Configuration.Provider {

    // Lets WorkManager create @HiltWorker workers with injected dependencies.
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createReminderChannel(this)
    }
}