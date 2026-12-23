package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.SystemTelemetryReader
import com.example.data.WeatherRepository
import com.example.data.WidgetConfig
import com.example.data.WidgetConfigRepository
import com.example.data.WidgetSize
import com.example.data.WidgetType
import kotlin.math.roundToInt

/**
 * Central builder & updater for all 5 HyperOS 3-safe Blueprint widget sizes.
 */
object BlueprintWidgetUpdater {

    const val ACTION_REFRESH_WIDGET = "com.example.action.REFRESH_WIDGET"

    fun providerClassFor(size: WidgetSize): Class<*> = when (size) {
        WidgetSize.S1X1 -> BlueprintWidget1x1Provider::class.java
        WidgetSize.S2X2 -> BlueprintWidget2x2Provider::class.java
        WidgetSize.S4X1 -> BlueprintWidget4x1Provider::class.java
        WidgetSize.S4X2 -> BlueprintWidget4x2Provider::class.java
        WidgetSize.S4X3 -> BlueprintWidget4x3Provider::class.java
    }

    fun layoutResFor(size: WidgetSize): Int = when (size) {
        WidgetSize.S1X1 -> R.layout.widget_blueprint_1x1
        WidgetSize.S2X2 -> R.layout.widget_blueprint_2x2
        WidgetSize.S4X1 -> R.layout.widget_blueprint_4x1
        WidgetSize.S4X2 -> R.layout.widget_blueprint_4x2
        WidgetSize.S4X3 -> R.layout.widget_blueprint_4x3
    }

    fun getActiveWidgets(context: Context): List<Pair<Int, WidgetSize>> {
        val manager = AppWidgetManager.getInstance(context)
        val result = mutableListOf<Pair<Int, WidgetSize>>()
        WidgetSize.entries.forEach { size ->
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClassFor(size)))
            ids.forEach { id -> result.add(id to size) }
        }
        return result
    }

    fun hasAnyActiveWidgets(context: Context): Boolean = getActiveWidgets(context).isNotEmpty()

    fun hasActiveClockWidgets(context: Context): Boolean {
        val active = getActiveWidgets(context)
        if (active.isEmpty()) return false
        val configRepo = WidgetConfigRepository(context)
        return active.any { (id, size) ->
            val mode = configRepo.getConfigSync(id, size).effectiveType()
            mode == WidgetType.CLOCK || mode == WidgetType.COMBO
        }
    }

    /**
     * Fast cached-only redraw for Clock and Combo widgets (used on minute ticks, screen-on,
     * unlock, and time/timezone/date changes). Zero network or WorkManager calls.
     */
    fun updateClockWidgetsOnly(context: Context) {
        val active = getActiveWidgets(context)
        if (active.isEmpty()) return
        val manager = AppWidgetManager.getInstance(context)
        val configRepo = WidgetConfigRepository(context)
        val weatherRepo = WeatherRepository(context)
        val sys = SystemTelemetryReader.read(context)

        active.forEach { (appWidgetId, size) ->
            val config = configRepo.getConfigSync(appWidgetId, size)
            val mode = config.effectiveType()
            if (mode == WidgetType.CLOCK || mode == WidgetType.COMBO) {
                val weather = weatherRepo.getCachedWeather(config.cityName)
                val views = buildRemoteViews(
                    context = context,
                    appWidgetId = appWidgetId,
                    config = config,
                    weatherCity = weather.cityName,
                    weatherTemp = weather.tempDisplay,
                    weatherCondition = weather.conditionLabel,
                    weatherHumidity = weather.humidityPercent,
                    weatherWindKmh = weather.windSpeedKmh,
                    weatherCode = weather.weatherCode,
                    weatherIsDay = weather.isDay,
                    weatherIconRes = weather.iconRes,
                    batteryPercent = sys.batteryPercent,
                    isCharging = sys.isCharging,
                    usedRamGb = sys.usedRamGb,
                    totalRamGb = sys.totalRamGb,
                    freeStorageGb = sys.freeStorageGb,
                    totalStorageGb = sys.totalStorageGb,
                    isWifiConnected = sys.isWifiConnected,
                    networkLabel = sys.networkLabel,
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    fun updateAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        WidgetSize.entries.forEach { size ->
            val ids = manager.getAppWidgetIds(ComponentName(context, providerClassFor(size)))
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids, size)
            }
        }
        ClockTickScheduler.scheduleNextMinuteIfNeeded(context)
    }

    fun updateWidgets(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
        size: WidgetSize,
    ) {
        val configRepo = WidgetConfigRepository(context)
        val weatherRepo = WeatherRepository(context)
        val sys = SystemTelemetryReader.read(context)

        appWidgetIds.forEach { appWidgetId ->
            val config = configRepo.getConfigSync(appWidgetId, size)
            val weather = weatherRepo.getCachedWeather(config.cityName)
            val views = buildRemoteViews(
                context = context,
                appWidgetId = appWidgetId,
                config = config,
                weatherCity = weather.cityName,
                weatherTemp = weather.tempDisplay,
                weatherCondition = weather.conditionLabel,
                weatherHumidity = weather.humidityPercent,
                weatherWindKmh = weather.windSpeedKmh,
                weatherCode = weather.weatherCode,
                weatherIsDay = weather.isDay,
                weatherIconRes = weather.iconRes,
                batteryPercent = sys.batteryPercent,
                isCharging = sys.isCharging,
                usedRamGb = sys.usedRamGb,
                totalRamGb = sys.totalRamGb,
                freeStorageGb = sys.freeStorageGb,
                totalStorageGb = sys.totalStorageGb,
                isWifiConnected = sys.isWifiConnected,
                networkLabel = sys.networkLabel,
            )
            manager.updateAppWidget(appWidgetId, views)
        }
    }

    fun buildRemoteViews(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        weatherCity: String,
        weatherTemp: String,
        weatherCondition: String,
        weatherHumidity: Int,
        weatherWindKmh: Double,
        weatherCode: Int,
        weatherIsDay: Boolean,
        weatherIconRes: Int,
        batteryPercent: Int,
        isCharging: Boolean,
        usedRamGb: Float,
        totalRamGb: Float,
        freeStorageGb: Float,
        totalStorageGb: Float,
        isWifiConnected: Boolean,
        networkLabel: String,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layoutResFor(config.size))
        val theme = config.theme
        val mode = config.effectiveType()

        // 1. Render transparent-capable MAML CAD / wireframe / custom PNG background
        val bgBitmap = BlueprintBitmapRenderer.renderBackground(context, config)
        views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

        // 2. Wire click-to-configure PendingIntent on root
        val openEditorIntent = Intent(context, MainActivity::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra("extra_widget_size", config.size.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openEditorPending = PendingIntent.getActivity(
            context,
            appWidgetId.coerceAtLeast(1) * 10 + 1,
            openEditorIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openEditorPending)

        // 3. Wire refresh broadcast PendingIntent
        val refreshIntent = Intent(context, providerClassFor(config.size)).apply {
            action = ACTION_REFRESH_WIDGET
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val refreshPending = PendingIntent.getBroadcast(
            context,
            appWidgetId.coerceAtLeast(1) * 10 + 2,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // 4. Toggle visible mode group & apply consistent inner safe margins based on real launcher widget bounds
        val hasCustomFrame = BlueprintAssetPack.hasFrameFor(context, config.size)
        val showHeader = config.showHeaderTag
        val density = context.resources.displayMetrics.density
        val (padXFrac, padYFrac) = BlueprintAssetPack.innerSafePaddingFractions(config.size)
        val widgetOpts = try {
            if (appWidgetId > 0) AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId) else null
        } catch (_: Exception) {
            null
        }
        val optWidthDp = widgetOpts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val optHeightDp = widgetOpts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val effWidthDp = maxOf(config.size.minWidthDp, optWidthDp)
        val effHeightDp = maxOf(config.size.minHeightDp, optHeightDp)
        val minPadDp = if (config.size == WidgetSize.S1X1) 8f else 22f
        val safePadX = (maxOf(effWidthDp * padXFrac, if (config.size == WidgetSize.S1X1) 8f else minPadDp) * density).roundToInt()
        val safePadY = (maxOf(effHeightDp * padYFrac, if (config.size == WidgetSize.S1X1) 8f else minPadDp) * density).roundToInt()

        // Optional MAML PNG clock digits override (`digit_0.png`..`digit_9.png`, `digit_colon.png`) for ALL sizes including 1x1
        val clockDigitsBitmap = if (mode == WidgetType.CLOCK || mode == WidgetType.COMBO) {
            BlueprintAssetPack.renderClockDigitsBitmap(context, config.size)
        } else {
            null
        }

        views.setViewVisibility(R.id.group_clock, if (mode == WidgetType.CLOCK) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.group_weather, if (mode == WidgetType.WEATHER) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.group_system, if (mode == WidgetType.SYSTEM) View.VISIBLE else View.GONE)
        if (config.size.supportsCombo) {
            views.setViewVisibility(R.id.group_combo, if (mode == WidgetType.COMBO) View.VISIBLE else View.GONE)
        }

        // Apply inner safe rect padding cleanly so content never touches frame borders or L-brackets
        if (hasCustomFrame || config.frameStyle == com.example.data.FrameStyle.MAML_CAD_BRACKET) {
            if (config.size == WidgetSize.S1X1 && clockDigitsBitmap != null) {
                // Stacked 1x1 digit bitmap already encodes exact 16% safe padding on all 4 sides
                views.setViewPadding(R.id.group_clock, 0, 0, 0, 0)
            } else {
                views.setViewPadding(R.id.group_clock, safePadX, safePadY, safePadX, safePadY)
            }
            views.setViewPadding(R.id.group_weather, safePadX, safePadY, safePadX, safePadY)
            views.setViewPadding(R.id.group_system, safePadX, safePadY, safePadX, safePadY)
            if (config.size.supportsCombo) {
                views.setViewPadding(R.id.group_combo, safePadX, safePadY, safePadX, safePadY)
            }
        }

        // 5. Segmented battery bar bitmap
        val barBitmap = BlueprintBitmapRenderer.renderSegmentedBar(
            percent = batteryPercent,
            activeColor = if (isCharging) theme.accentOkColor else theme.inkColor,
            trackColor = theme.lineColor,
            segments = if (config.size == WidgetSize.S1X1) 6 else 14,
        )

        val batLabel = if (isCharging) "${batteryPercent}%+" else "${batteryPercent}%"
        val ramLabel = "RAM ${String.format("%.1f", usedRamGb)}/${totalRamGb.roundToInt()}G"
        val storageLabel = "ROM ${freeStorageGb.roundToInt()}/${totalStorageGb.roundToInt()}G FREE"
        val wifiText = if (isWifiConnected) "WIFI: ON" else "NET: $networkLabel"

        // Mathematically centered uppercase date string (e.g. `RABU • 23 DES 2026`)
        val formattedDateUpper = java.text.SimpleDateFormat("EEEE • dd MMM yyyy", java.util.Locale.getDefault())
            .format(java.util.Date())
            .uppercase(java.util.Locale.getDefault())

        // 6. Populate Clock views
        val headerVis = if (showHeader) View.VISIBLE else View.GONE
        when (config.size) {
            WidgetSize.S1X1 -> {
                views.setTextColor(R.id.clock_hour, theme.inkColor)
                views.setTextColor(R.id.clock_min, theme.lineColor)
                if (clockDigitsBitmap != null) {
                    views.setImageViewBitmap(R.id.clock_png_image, clockDigitsBitmap)
                    views.setViewVisibility(R.id.clock_png_image, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_hour, View.GONE)
                    views.setViewVisibility(R.id.clock_min, View.GONE)
                } else {
                    views.setViewVisibility(R.id.clock_png_image, View.GONE)
                    views.setViewVisibility(R.id.clock_hour, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_min, View.VISIBLE)
                }
            }
            WidgetSize.S2X2 -> {
                views.setTextColor(R.id.clock_header, theme.lineColor)
                views.setViewVisibility(R.id.clock_header, headerVis)
                views.setTextColor(R.id.clock_time, theme.inkColor)
                views.setTextColor(R.id.clock_day, theme.lineColor)
                views.setTextColor(R.id.clock_date, theme.mutedColor)
                if (clockDigitsBitmap != null) {
                    views.setImageViewBitmap(R.id.clock_png_image, clockDigitsBitmap)
                    views.setViewVisibility(R.id.clock_png_image, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_time, View.GONE)
                } else {
                    views.setViewVisibility(R.id.clock_png_image, View.GONE)
                    views.setViewVisibility(R.id.clock_time, View.VISIBLE)
                }
                val dateBmp = BlueprintAssetPack.renderCenteredDateBitmap(
                    dateText = formattedDateUpper,
                    textColor = theme.mutedColor,
                    widthPx = 420,
                    heightPx = 36,
                    textSizePx = 22f,
                )
                views.setImageViewBitmap(R.id.clock_date_image, dateBmp)
                views.setViewVisibility(R.id.clock_date_image, View.VISIBLE)
                views.setViewVisibility(R.id.clock_day, View.GONE)
                views.setViewVisibility(R.id.clock_date, View.GONE)
            }
            WidgetSize.S4X1 -> {
                views.setTextColor(R.id.clock_time, theme.inkColor)
                views.setTextColor(R.id.clock_day, theme.lineColor)
                views.setTextColor(R.id.clock_date, theme.mutedColor)
                views.setTextColor(R.id.clock_header, theme.lineColor)
                views.setViewVisibility(R.id.clock_header, headerVis)
                if (clockDigitsBitmap != null) {
                    views.setImageViewBitmap(R.id.clock_png_image, clockDigitsBitmap)
                    views.setViewVisibility(R.id.clock_png_image, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_time, View.GONE)
                } else {
                    views.setViewVisibility(R.id.clock_png_image, View.GONE)
                    views.setViewVisibility(R.id.clock_time, View.VISIBLE)
                }
            }
            WidgetSize.S4X2 -> {
                views.setTextColor(R.id.clock_header, theme.lineColor)
                views.setViewVisibility(R.id.clock_header, headerVis)
                views.setTextColor(R.id.clock_time, theme.inkColor)
                views.setTextColor(R.id.clock_date, theme.mutedColor)
                if (clockDigitsBitmap != null) {
                    views.setImageViewBitmap(R.id.clock_png_image, clockDigitsBitmap)
                    views.setViewVisibility(R.id.clock_png_image, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_time, View.GONE)
                } else {
                    views.setViewVisibility(R.id.clock_png_image, View.GONE)
                    views.setViewVisibility(R.id.clock_time, View.VISIBLE)
                }
                val dateBmp = BlueprintAssetPack.renderCenteredDateBitmap(
                    dateText = formattedDateUpper,
                    textColor = theme.mutedColor,
                    widthPx = 560,
                    heightPx = 40,
                    textSizePx = 22f,
                )
                views.setImageViewBitmap(R.id.clock_date_image, dateBmp)
                views.setViewVisibility(R.id.clock_date_image, View.VISIBLE)
                views.setViewVisibility(R.id.clock_date, View.GONE)
            }
            WidgetSize.S4X3 -> {
                views.setTextColor(R.id.clock_header, theme.lineColor)
                views.setViewVisibility(R.id.clock_header, headerVis)
                views.setTextColor(R.id.clock_time, theme.inkColor)
                views.setTextColor(R.id.clock_day, theme.lineColor)
                views.setTextColor(R.id.clock_date, theme.mutedColor)
                if (clockDigitsBitmap != null) {
                    views.setImageViewBitmap(R.id.clock_png_image, clockDigitsBitmap)
                    views.setViewVisibility(R.id.clock_png_image, View.VISIBLE)
                    views.setViewVisibility(R.id.clock_time, View.GONE)
                } else {
                    views.setViewVisibility(R.id.clock_png_image, View.GONE)
                    views.setViewVisibility(R.id.clock_time, View.VISIBLE)
                }
                val dateBmp = BlueprintAssetPack.renderCenteredDateBitmap(
                    dateText = formattedDateUpper,
                    textColor = theme.mutedColor,
                    widthPx = 560,
                    heightPx = 44,
                    textSizePx = 24f,
                )
                views.setImageViewBitmap(R.id.clock_date_image, dateBmp)
                views.setViewVisibility(R.id.clock_date_image, View.VISIBLE)
                views.setViewVisibility(R.id.clock_day, View.GONE)
                views.setViewVisibility(R.id.clock_date, View.GONE)
            }
        }

        // 7. Populate Weather views (phone-imported PNG > bundled nodpi > vector fallback)
        val customWeatherBmp = BlueprintAssetPack.loadWeatherBitmap(context, weatherCode, weatherIsDay)
        val weatherTempBitmap = if (mode == WidgetType.WEATHER || mode == WidgetType.COMBO) {
            BlueprintAssetPack.renderTemperatureDigitsBitmap(context, weatherTemp, theme.inkColor)
        } else {
            null
        }
        if (customWeatherBmp != null) {
            views.setImageViewBitmap(R.id.weather_icon, customWeatherBmp)
            views.setInt(R.id.weather_icon, "setColorFilter", 0)
        } else {
            views.setImageViewResource(R.id.weather_icon, weatherIconRes)
            views.setInt(R.id.weather_icon, "setColorFilter", theme.lineColor)
        }
        views.setTextViewText(R.id.weather_temp, weatherTemp)
        views.setTextColor(R.id.weather_temp, theme.inkColor)
        if (weatherTempBitmap != null) {
            views.setImageViewBitmap(R.id.weather_temp_png, weatherTempBitmap)
            views.setViewVisibility(R.id.weather_temp_png, View.VISIBLE)
            views.setViewVisibility(R.id.weather_temp, View.GONE)
        } else {
            views.setViewVisibility(R.id.weather_temp_png, View.GONE)
            views.setViewVisibility(R.id.weather_temp, View.VISIBLE)
        }

        views.setOnClickPendingIntent(R.id.weather_icon, refreshPending)
        views.setOnClickPendingIntent(R.id.weather_temp_png, refreshPending)
        views.setOnClickPendingIntent(R.id.weather_temp, refreshPending)

        if (config.size != WidgetSize.S1X1) {
            views.setTextViewText(R.id.weather_city, weatherCity.uppercase())
            views.setTextColor(R.id.weather_city, if (config.size == WidgetSize.S4X1 || config.size == WidgetSize.S4X2) theme.inkColor else theme.mutedColor)
            views.setTextViewText(R.id.weather_cond, weatherCondition)
            views.setTextColor(R.id.weather_cond, theme.lineColor)
            views.setViewVisibility(R.id.btn_refresh, View.GONE)
        }
        if (config.size == WidgetSize.S2X2 || config.size == WidgetSize.S4X2 || config.size == WidgetSize.S4X3) {
            views.setTextColor(R.id.weather_tag, theme.lineColor)
            views.setViewVisibility(R.id.weather_tag, headerVis)
        }
        if (config.size == WidgetSize.S4X2 || config.size == WidgetSize.S4X3) {
            views.setTextViewText(R.id.weather_meta, "HUM ${weatherHumidity}% • WIND ${weatherWindKmh.roundToInt()} km/h")
            views.setTextColor(R.id.weather_meta, theme.mutedColor)
        }

        // 8. Populate System views
        views.setTextViewText(R.id.system_battery, batLabel)
        views.setTextColor(R.id.system_battery, theme.inkColor)
        views.setImageViewBitmap(R.id.system_bar_image, barBitmap)
        if (config.size == WidgetSize.S1X1 || config.size == WidgetSize.S2X2 || config.size == WidgetSize.S4X2 || config.size == WidgetSize.S4X3) {
            views.setTextColor(R.id.system_tag, theme.lineColor)
            views.setViewVisibility(R.id.system_tag, headerVis)
        }
        if (config.size != WidgetSize.S1X1) {
            views.setTextViewText(R.id.system_ram, if (config.size == WidgetSize.S4X1) "$ramLabel • $storageLabel" else ramLabel)
            views.setTextColor(R.id.system_ram, theme.mutedColor)
            views.setTextViewText(R.id.system_wifi_text, if (config.size == WidgetSize.S4X1) networkLabel else wifiText)
            views.setTextColor(R.id.system_wifi_text, if (isWifiConnected) theme.accentOkColor else theme.lineColor)
        }
        if (config.size == WidgetSize.S2X2 || config.size == WidgetSize.S4X1) {
            views.setInt(R.id.system_wifi_icon, "setColorFilter", if (isWifiConnected) theme.accentOkColor else theme.mutedColor)
        }
        if (config.size == WidgetSize.S4X2 || config.size == WidgetSize.S4X3) {
            views.setTextViewText(R.id.system_storage, storageLabel)
            views.setTextColor(R.id.system_storage, theme.mutedColor)
        }

        // 9. Populate Combo views (4x2 and 4x3)
        if (config.size.supportsCombo) {
            views.setTextColor(R.id.combo_header, theme.lineColor)
            views.setViewVisibility(R.id.combo_header, headerVis)
            views.setViewVisibility(R.id.combo_btn_refresh, View.GONE)
            views.setOnClickPendingIntent(R.id.combo_weather_icon, refreshPending)
            views.setOnClickPendingIntent(R.id.combo_weather_temp_png, refreshPending)
            views.setOnClickPendingIntent(R.id.combo_weather_temp, refreshPending)
            views.setTextColor(R.id.combo_clock_time, theme.inkColor)
            if (clockDigitsBitmap != null) {
                views.setImageViewBitmap(R.id.combo_clock_png_image, clockDigitsBitmap)
                views.setViewVisibility(R.id.combo_clock_png_image, View.VISIBLE)
                views.setViewVisibility(R.id.combo_clock_time, View.GONE)
            } else {
                views.setViewVisibility(R.id.combo_clock_png_image, View.GONE)
                views.setViewVisibility(R.id.combo_clock_time, View.VISIBLE)
            }
            views.setTextColor(R.id.combo_clock_date, theme.mutedColor)
            if (customWeatherBmp != null) {
                views.setImageViewBitmap(R.id.combo_weather_icon, customWeatherBmp)
                views.setInt(R.id.combo_weather_icon, "setColorFilter", 0)
            } else {
                views.setImageViewResource(R.id.combo_weather_icon, weatherIconRes)
                views.setInt(R.id.combo_weather_icon, "setColorFilter", theme.lineColor)
            }
            views.setTextViewText(R.id.combo_weather_temp, weatherTemp)
            views.setTextColor(R.id.combo_weather_temp, theme.inkColor)
            if (weatherTempBitmap != null) {
                views.setImageViewBitmap(R.id.combo_weather_temp_png, weatherTempBitmap)
                views.setViewVisibility(R.id.combo_weather_temp_png, View.VISIBLE)
                views.setViewVisibility(R.id.combo_weather_temp, View.GONE)
            } else {
                views.setViewVisibility(R.id.combo_weather_temp_png, View.GONE)
                views.setViewVisibility(R.id.combo_weather_temp, View.VISIBLE)
            }
            views.setTextViewText(R.id.combo_weather_city, weatherCity.uppercase())
            views.setTextColor(R.id.combo_weather_city, theme.inkColor)
            views.setTextViewText(R.id.combo_weather_cond, weatherCondition)
            views.setTextColor(R.id.combo_weather_cond, theme.lineColor)
            views.setTextViewText(R.id.combo_sys_battery, "BAT $batLabel")
            views.setTextColor(R.id.combo_sys_battery, theme.inkColor)
            views.setImageViewBitmap(R.id.combo_bar_image, barBitmap)
            val comboTag = if (config.size == WidgetSize.S4X3) {
                "$networkLabel • $ramLabel • ROM ${freeStorageGb.roundToInt()}G"
            } else {
                "$networkLabel • RAM ${String.format("%.1f", usedRamGb)}G"
            }
            views.setTextViewText(R.id.combo_sys_tag, comboTag)
            views.setTextColor(R.id.combo_sys_tag, theme.lineColor)
            if (config.size == WidgetSize.S4X3) {
                views.setTextViewText(R.id.combo_weather_meta, "HUM ${weatherHumidity}% • WIND ${weatherWindKmh.roundToInt()} km/h")
                views.setTextColor(R.id.combo_weather_meta, theme.mutedColor)
            }
        }

        return views
    }
}
