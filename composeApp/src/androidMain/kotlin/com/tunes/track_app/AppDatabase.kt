package com.tunes.track_app

import android.content.Context
import com.tunes.track_app.data.TrackAppDatabase

@Deprecated("Use TrackAppDatabase (data package) instead.")
object AppDatabase {
    fun getInstance(context: Context): TrackAppDatabase {
        return TrackAppDatabase.getInstance(context)
    }
}