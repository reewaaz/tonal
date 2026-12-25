package com.reewaaz.tonal

import android.app.Application
import com.reewaaz.tonal.widget.PeriodicScheduler

class TonalApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // WorkManager periodic jobs keep battery, calendar and weather widgets fresh.
        PeriodicScheduler.ensureScheduled(this)
    }
}
