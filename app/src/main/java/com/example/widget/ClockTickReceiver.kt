package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import java.util.Calendar

/**
 * Schedules exact minute-boundary ticks (`second = 0, millisecond = 150`) for Blueprint PNG
 * clock widgets without waking the device unnecessarily or triggering weather API calls.
 */
object ClockTickScheduler {

    const val ACTION_CLOCK_MINUTE_TICK = "com.example.action.CLOCK_MINUTE_TICK"
    private const val REQUEST_CODE_MINUTE_TICK = 4401

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun isScreenInteractive(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return powerManager.isInteractive
    }

    fun nextMinuteTriggerMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MINUTE, 1)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 150)
        }
        return cal.timeInMillis
    }

    /**
     * Schedules the next minute tick ONLY if at least one Clock/Combo widget is placed
     * and the screen is currently on (saving battery while the screen is off).
     */
    fun scheduleNextMinuteIfNeeded(context: Context) {
        val appContext = context.applicationContext
        if (!BlueprintWidgetUpdater.hasActiveClockWidgets(appContext)) {
            cancel(appContext)
            return
        }
        if (!isScreenInteractive(appContext)) {
            cancel(appContext)
            return
        }

        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildTickPendingIntent(appContext)
        val triggerAt = nextMinuteTriggerMillis()

        val canExact = canScheduleExactAlarms(appContext)
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pendingIntent)
        }
    }

    /**
     * Immediately redraws cached Clock/Combo bitmaps (no network) and schedules the next minute.
     */
    fun refreshClockAndReschedule(context: Context) {
        val appContext = context.applicationContext
        if (!BlueprintWidgetUpdater.hasActiveClockWidgets(appContext)) {
            cancel(appContext)
            return
        }
        BlueprintWidgetUpdater.updateClockWidgetsOnly(appContext)
        scheduleNextMinuteIfNeeded(appContext)
    }

    fun cancelIfNoClockWidgets(context: Context) {
        if (!BlueprintWidgetUpdater.hasActiveClockWidgets(context.applicationContext)) {
            cancel(context)
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildTickPendingIntent(appContext))
    }

    private fun buildTickPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockTickReceiver::class.java).apply {
            action = ACTION_CLOCK_MINUTE_TICK
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MINUTE_TICK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/**
 * Lightweight receiver that updates ONLY cached Clock/Combo RemoteViews bitmaps (<20ms, zero
 * network calls) on each minute boundary, time/timezone/date changes, boot, unlock, and screen-on.
 */
class ClockTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ClockTickScheduler.ACTION_CLOCK_MINUTE_TICK -> {
                if (!ClockTickScheduler.isScreenInteractive(context)) {
                    // Screen is off: skip rendering and wait for SCREEN_ON / USER_PRESENT
                    ClockTickScheduler.cancel(context)
                    return
                }
                ClockTickScheduler.refreshClockAndReschedule(context)
            }
            Intent.ACTION_SCREEN_OFF -> {
                ClockTickScheduler.cancel(context)
            }
            Intent.ACTION_SCREEN_ON,
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                ClockTickScheduler.refreshClockAndReschedule(context)
            }
        }
    }
}
