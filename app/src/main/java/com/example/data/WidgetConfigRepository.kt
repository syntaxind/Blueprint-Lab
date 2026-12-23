package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blueprintDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "blueprint_widget_lab_prefs"
)

/**
 * Dual-store repository:
 * - Persists durably in Jetpack DataStore Preferences (observable Flows for Compose UI).
 * - Mirrors into SharedPreferences so AppWidgetProvider.onUpdate() can render RemoteViews
 *   synchronously with zero ANR/broadcast-timeout risk on HyperOS 3.
 */
class WidgetConfigRepository(private val context: Context) {

    private val syncPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(SYNC_PREFS_NAME, Context.MODE_PRIVATE)

    val updateIntervalMinutes: Flow<Int> = context.blueprintDataStore.data.map { prefs ->
        prefs[KEY_UPDATE_INTERVAL] ?: DEFAULT_INTERVAL_MINUTES
    }

    fun getUpdateIntervalMinutesSync(): Int =
        syncPrefs.getInt(KEY_SYNC_INTERVAL, DEFAULT_INTERVAL_MINUTES)

    suspend fun setUpdateIntervalMinutes(minutes: Int) {
        val clamped = if (minutes >= 60) 60 else 30
        syncPrefs.edit().putInt(KEY_SYNC_INTERVAL, clamped).apply()
        context.blueprintDataStore.edit { prefs ->
            prefs[KEY_UPDATE_INTERVAL] = clamped
        }
    }

    fun getConfigSync(appWidgetId: Int, fallbackSize: WidgetSize = WidgetSize.S4X2): WidgetConfig {
        val keyPrefix = "w_${appWidgetId}_"
        if (appWidgetId > 0 && syncPrefs.contains("${keyPrefix}size")) {
            val size = WidgetSize.fromId(syncPrefs.getString("${keyPrefix}size", fallbackSize.id))
            val type = WidgetType.fromId(syncPrefs.getString("${keyPrefix}type", size.defaultType.id))
            val theme = BlueprintTheme.fromId(syncPrefs.getString("${keyPrefix}theme", BlueprintTheme.DARK_CAD_NAVY.id))
            val frameStyle = FrameStyle.fromId(syncPrefs.getString("${keyPrefix}frame", FrameStyle.MAML_CAD_BRACKET.id))
            return WidgetConfig(
                appWidgetId = appWidgetId,
                size = size,
                type = type,
                theme = theme,
                frameStyle = frameStyle,
                backgroundOpacity = syncPrefs.getFloat("${keyPrefix}bg_alpha", 0f),
                cornerRadiusDp = syncPrefs.getFloat("${keyPrefix}radius", 1f),
                borderThicknessDp = syncPrefs.getFloat("${keyPrefix}border", 1.2f),
                gridOpacity = syncPrefs.getFloat("${keyPrefix}grid", 0f),
                showCornerTicks = syncPrefs.getBoolean("${keyPrefix}ticks", true),
                showHeaderTag = syncPrefs.getBoolean(
                    "${keyPrefix}header_tag",
                    !com.example.widget.BlueprintAssetPack.hasFrameFor(context, size),
                ),
                cityName = syncPrefs.getString("${keyPrefix}city", "San Francisco") ?: "San Francisco",
                latitude = java.lang.Double.longBitsToDouble(
                    syncPrefs.getLong("${keyPrefix}lat", java.lang.Double.doubleToRawLongBits(37.7749))
                ),
                longitude = java.lang.Double.longBitsToDouble(
                    syncPrefs.getLong("${keyPrefix}lon", java.lang.Double.doubleToRawLongBits(-122.4194))
                ),
            )
        }
        return getTemplateSync(fallbackSize).copy(appWidgetId = appWidgetId)
    }

    fun getTemplateSync(size: WidgetSize): WidgetConfig {
        val keyPrefix = "tpl_${size.id}_"
        val type = WidgetType.fromId(syncPrefs.getString("${keyPrefix}type", size.defaultType.id))
        val theme = BlueprintTheme.fromId(syncPrefs.getString("${keyPrefix}theme", BlueprintTheme.DARK_CAD_NAVY.id))
        val frameStyle = FrameStyle.fromId(syncPrefs.getString("${keyPrefix}frame", FrameStyle.MAML_CAD_BRACKET.id))
        return WidgetConfig(
            appWidgetId = WidgetConfig.UNBOUND_WIDGET_ID,
            size = size,
            type = if (type == WidgetType.COMBO && !size.supportsCombo) size.defaultType else type,
            theme = theme,
            frameStyle = frameStyle,
            backgroundOpacity = syncPrefs.getFloat("${keyPrefix}bg_alpha", 0f),
            cornerRadiusDp = syncPrefs.getFloat("${keyPrefix}radius", defaultRadiusFor(size)),
            borderThicknessDp = syncPrefs.getFloat("${keyPrefix}border", 1.2f),
            gridOpacity = syncPrefs.getFloat("${keyPrefix}grid", 0f),
            showCornerTicks = syncPrefs.getBoolean("${keyPrefix}ticks", true),
            showHeaderTag = syncPrefs.getBoolean(
                "${keyPrefix}header_tag",
                !com.example.widget.BlueprintAssetPack.hasFrameFor(context, size),
            ),
            cityName = syncPrefs.getString("${keyPrefix}city", "San Francisco") ?: "San Francisco",
            latitude = java.lang.Double.longBitsToDouble(
                syncPrefs.getLong("${keyPrefix}lat", java.lang.Double.doubleToRawLongBits(37.7749))
            ),
            longitude = java.lang.Double.longBitsToDouble(
                syncPrefs.getLong("${keyPrefix}lon", java.lang.Double.doubleToRawLongBits(-122.4194))
            ),
        )
    }

    suspend fun saveWidgetConfig(config: WidgetConfig) {
        val prefix = "w_${config.appWidgetId}_"
        val tplPrefix = "tpl_${config.size.id}_"

        // Always write fast sync mirror for RemoteViews
        syncPrefs.edit().apply {
            if (config.appWidgetId > 0) {
                writeConfigToPrefs(this, prefix, config)
            }
            writeConfigToPrefs(this, tplPrefix, config)
            apply()
        }

        // Write durable DataStore copy
        context.blueprintDataStore.edit { prefs ->
            if (config.appWidgetId > 0) {
                writeConfigToDataStore(prefs, prefix, config)
            }
            writeConfigToDataStore(prefs, tplPrefix, config)
        }
    }

    suspend fun saveTemplateConfig(config: WidgetConfig) {
        val tplPrefix = "tpl_${config.size.id}_"
        syncPrefs.edit().apply {
            writeConfigToPrefs(this, tplPrefix, config)
            apply()
        }
        context.blueprintDataStore.edit { prefs ->
            writeConfigToDataStore(prefs, tplPrefix, config)
        }
    }

    suspend fun deleteWidgetConfig(appWidgetId: Int) {
        val prefix = "w_${appWidgetId}_"
        syncPrefs.edit().apply {
            listOf("size", "type", "theme", "frame", "bg_alpha", "radius", "border", "grid", "ticks", "header_tag", "city", "lat", "lon")
                .forEach { remove("$prefix$it") }
            apply()
        }
        context.blueprintDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("${prefix}size"))
            prefs.remove(stringPreferencesKey("${prefix}type"))
            prefs.remove(stringPreferencesKey("${prefix}theme"))
            prefs.remove(stringPreferencesKey("${prefix}frame"))
            prefs.remove(floatPreferencesKey("${prefix}bg_alpha"))
            prefs.remove(floatPreferencesKey("${prefix}radius"))
            prefs.remove(floatPreferencesKey("${prefix}border"))
            prefs.remove(floatPreferencesKey("${prefix}grid"))
            prefs.remove(booleanPreferencesKey("${prefix}ticks"))
            prefs.remove(booleanPreferencesKey("${prefix}header_tag"))
            prefs.remove(stringPreferencesKey("${prefix}city"))
            prefs.remove(doublePreferencesKey("${prefix}lat"))
            prefs.remove(doublePreferencesKey("${prefix}lon"))
        }
    }

    private fun writeConfigToPrefs(
        editor: SharedPreferences.Editor,
        prefix: String,
        config: WidgetConfig,
    ) {
        editor.putString("${prefix}size", config.size.id)
        editor.putString("${prefix}type", config.effectiveType().id)
        editor.putString("${prefix}theme", config.theme.id)
        editor.putString("${prefix}frame", config.frameStyle.id)
        editor.putFloat("${prefix}bg_alpha", config.backgroundOpacity)
        editor.putFloat("${prefix}radius", config.cornerRadiusDp)
        editor.putFloat("${prefix}border", config.borderThicknessDp)
        editor.putFloat("${prefix}grid", config.gridOpacity)
        editor.putBoolean("${prefix}ticks", config.showCornerTicks)
        editor.putBoolean("${prefix}header_tag", config.showHeaderTag)
        editor.putString("${prefix}city", config.cityName)
        editor.putLong("${prefix}lat", java.lang.Double.doubleToRawLongBits(config.latitude))
        editor.putLong("${prefix}lon", java.lang.Double.doubleToRawLongBits(config.longitude))
    }

    private fun writeConfigToDataStore(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        prefix: String,
        config: WidgetConfig,
    ) {
        prefs[stringPreferencesKey("${prefix}size")] = config.size.id
        prefs[stringPreferencesKey("${prefix}type")] = config.effectiveType().id
        prefs[stringPreferencesKey("${prefix}theme")] = config.theme.id
        prefs[stringPreferencesKey("${prefix}frame")] = config.frameStyle.id
        prefs[floatPreferencesKey("${prefix}bg_alpha")] = config.backgroundOpacity
        prefs[floatPreferencesKey("${prefix}radius")] = config.cornerRadiusDp
        prefs[floatPreferencesKey("${prefix}border")] = config.borderThicknessDp
        prefs[floatPreferencesKey("${prefix}grid")] = config.gridOpacity
        prefs[booleanPreferencesKey("${prefix}ticks")] = config.showCornerTicks
        prefs[booleanPreferencesKey("${prefix}header_tag")] = config.showHeaderTag
        prefs[stringPreferencesKey("${prefix}city")] = config.cityName
        prefs[doublePreferencesKey("${prefix}lat")] = config.latitude
        prefs[doublePreferencesKey("${prefix}lon")] = config.longitude
    }

    private fun defaultRadiusFor(size: WidgetSize): Float = 1f

    companion object {
        private const val SYNC_PREFS_NAME = "blueprint_widget_sync_cache"
        private const val KEY_SYNC_INTERVAL = "update_interval_minutes"
        private val KEY_UPDATE_INTERVAL = intPreferencesKey("update_interval_minutes")
        const val DEFAULT_INTERVAL_MINUTES = 30
    }
}
