package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.WeatherRepository
import com.example.data.WidgetConfigRepository
import com.example.data.WidgetSize
import com.example.widget.BlueprintWidgetUpdater
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val configRepo = WidgetConfigRepository(applicationContext)
        val weatherRepo = WeatherRepository(applicationContext)

        // Pick primary city from first active widget or 4x2 template
        val activeWidgets = BlueprintWidgetUpdater.getActiveWidgets(applicationContext)
        val primaryConfig = activeWidgets.firstOrNull()?.let { (id, size) ->
            configRepo.getConfigSync(id, size)
        } ?: configRepo.getTemplateSync(WidgetSize.S4X2)

        weatherRepo.fetchAndCacheWeather(
            cityName = primaryConfig.cityName,
            latitude = primaryConfig.latitude,
            longitude = primaryConfig.longitude,
        )

        BlueprintWidgetUpdater.updateAllWidgets(applicationContext)
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "blueprint_widget_periodic_sync"
        private const val IMMEDIATE_WORK_NAME = "blueprint_widget_immediate_sync"

        fun schedulePeriodic(context: Context, intervalMinutes: Int = 30) {
            val safeMinutes = intervalMinutes.coerceIn(15, 120).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                safeMinutes,
                TimeUnit.MINUTES,
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun enqueueImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetUpdateWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
