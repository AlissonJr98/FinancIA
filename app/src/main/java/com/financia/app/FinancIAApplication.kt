package com.financia.app

import android.app.Application
import com.financia.app.core.notifications.BillReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class FinancIAApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BillReminderWorker.schedulePeriodicReminders(this)
    }
}
