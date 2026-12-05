package com.financia.app.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Worker periódico em segundo plano que verifica os vencimentos de contas fixas,
 * parcelas de empréstimos e faturas de cartão mesmo quando o FinancIA está fechado.
 */
class BillReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            BillReminderNotifier.checkAndNotifyFromCachedSnapshots(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "financia_daily_bill_reminders"

        fun schedulePeriodicReminders(context: Context) {
            val request = PeriodicWorkRequestBuilder<BillReminderWorker>(
                12,
                TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
