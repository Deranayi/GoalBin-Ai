package com.example

import android.app.Application
import com.example.core.ai.ensureFirebaseInitialized
import com.example.core.notifications.NotificationHelper
import com.example.data.sync.MatchSyncWorker

class GoalBinApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ensureFirebaseInitialized(this)
        // Note: Firebase App Check provider is installed in MainActivity.onCreate() with launch intent.
        NotificationHelper.createChannels(this)
        MatchSyncWorker.schedule(this)
    }
}
