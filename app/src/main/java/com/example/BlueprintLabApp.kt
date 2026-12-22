package com.example

import android.app.Application
import com.example.data.WidgetConfigRepository
import com.example.work.WidgetUpdateWorker

class BlueprintLabApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val interval = WidgetConfigRepository(this).getUpdateIntervalMinutesSync()
        WidgetUpdateWorker.schedulePeriodic(this, interval)
    }
}
