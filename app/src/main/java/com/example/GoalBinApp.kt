package com.example

import android.app.Application
import com.example.core.notifications.NotificationHelper
import com.example.data.sync.MatchSyncWorker

class GoalBinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Note: Firebase App Check MUST be initialized in MainActivity.onCreate() with launch intent.
        NotificationHelper.createChannels(this)
        MatchSyncWorker.schedule(this)
    }
}
