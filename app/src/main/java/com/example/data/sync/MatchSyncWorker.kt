package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.notifications.NotificationHelper
import com.example.data.local.GoalBinDatabase
import com.example.data.remote.FootballApiManager
import com.example.data.repository.GoalBinRepository
import java.util.concurrent.TimeUnit

class MatchSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = GoalBinDatabase.getInstance(applicationContext)
        val repo = GoalBinRepository(db.goalBinDao(), FootballApiManager())
        return repo.syncAllData().fold(
            onSuccess = { count ->
                if (count > 0) {
                    NotificationHelper.postNotification(
                        applicationContext,
                        NotificationHelper.CHANNEL_SLIPS,
                        1001,
                        "GoalBin AI Updated",
                        "$count fixtures synchronized and daily AI slip thresholds evaluated."
                    )
                }
                Result.success()
            },
            onFailure = {
                Result.retry()
            }
        )
    }

    companion object {
        private const val WORK_NAME = "goalbin_periodic_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<MatchSyncWorker>(2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
