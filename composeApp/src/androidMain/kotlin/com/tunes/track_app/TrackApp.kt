package com.tunes.track_app

import android.app.Application
import com.tunes.track_app.data.TrackAppDatabase
import com.tunes.track_app.receiver.BootReceiver

class TrackApp : Application() {
    val database: TrackAppDatabase by lazy { TrackAppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
        BootReceiver.scheduleLimitChecks(this)
    }
}