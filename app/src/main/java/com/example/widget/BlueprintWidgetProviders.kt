package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.data.WidgetConfigRepository
import com.example.data.WidgetSize
import com.example.work.WidgetUpdateWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseBlueprintWidgetProvider(
    private val widgetSize: WidgetSize,
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        BlueprintWidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds, widgetSize)
        ClockTickScheduler.scheduleNextMinuteIfNeeded(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == BlueprintWidgetUpdater.ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val id = intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                BlueprintWidgetUpdater.updateWidgets(context, manager, intArrayOf(id), widgetSize)
            } else {
                BlueprintWidgetUpdater.updateAllWidgets(context)
            }
            WidgetUpdateWorker.enqueueImmediate(context)
            ClockTickScheduler.scheduleNextMinuteIfNeeded(context)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = WidgetConfigRepository(context)
                appWidgetIds.forEach { repo.deleteWidgetConfig(it) }
                ClockTickScheduler.cancelIfNoClockWidgets(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val interval = WidgetConfigRepository(context).getUpdateIntervalMinutesSync()
        WidgetUpdateWorker.schedulePeriodic(context, interval)
        ClockTickScheduler.refreshClockAndReschedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!BlueprintWidgetUpdater.hasAnyActiveWidgets(context)) {
            ClockTickScheduler.cancel(context)
        } else {
            ClockTickScheduler.cancelIfNoClockWidgets(context)
        }
    }
}

class BlueprintWidget1x1Provider : BaseBlueprintWidgetProvider(WidgetSize.S1X1)
class BlueprintWidget2x2Provider : BaseBlueprintWidgetProvider(WidgetSize.S2X2)
class BlueprintWidget4x1Provider : BaseBlueprintWidgetProvider(WidgetSize.S4X1)
class BlueprintWidget4x2Provider : BaseBlueprintWidgetProvider(WidgetSize.S4X2)
class BlueprintWidget4x3Provider : BaseBlueprintWidgetProvider(WidgetSize.S4X3)
