package com.example

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.data.WidgetConfigRepository
import com.example.widget.ClockTickReceiver
import com.example.widget.ClockTickScheduler
import com.example.work.WidgetUpdateWorker

class BlueprintLabApp : Application() {

    private val screenStateReceiver = ClockTickReceiver()

    override fun onCreate() {
        super.onCreate()
        val interval = WidgetConfigRepository(this).getUpdateIntervalMinutesSync()
        WidgetUpdateWorker.schedulePeriodic(this, interval)

        // ACTION_SCREEN_ON/OFF cannot be received via manifest on Android 8+
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            screenFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        ClockTickScheduler.scheduleNextMinuteIfNeeded(this)
    }
}
