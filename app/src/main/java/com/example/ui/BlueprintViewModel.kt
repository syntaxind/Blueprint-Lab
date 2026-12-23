package com.example.ui

import android.app.Application
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlueprintTheme
import com.example.data.CityResult
import com.example.data.FrameStyle
import com.example.data.SystemSnapshot
import com.example.data.SystemTelemetryReader
import com.example.data.WeatherRepository
import com.example.data.WeatherSnapshot
import com.example.data.WidgetConfig
import com.example.data.WidgetConfigRepository
import com.example.data.WidgetSize
import com.example.data.WidgetType
import com.example.widget.AssetPackStatus
import com.example.widget.BlueprintAssetPack
import com.example.widget.BlueprintWidgetUpdater
import com.example.work.WidgetUpdateWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LabTab(val label: String, val code: String) {
    EDITOR("Editor", "01"),
    WIDGETS("Widgets", "02"),
    HYPEROS("HyperOS 3", "03"),
}

data class ActiveWidgetEntry(
    val appWidgetId: Int,
    val config: WidgetConfig,
)

data class BlueprintUiState(
    val activeTab: LabTab = LabTab.EDITOR,
    val config: WidgetConfig = WidgetConfig(),
    val isConfigureMode: Boolean = false,
    val weather: WeatherSnapshot? = null,
    val isWeatherSyncing: Boolean = false,
    val system: SystemSnapshot? = null,
    val activeWidgets: List<ActiveWidgetEntry> = emptyList(),
    val updateIntervalMinutes: Int = 30,
    val showCityDialog: Boolean = false,
    val citySearchQuery: String = "",
    val cityResults: List<CityResult> = emptyList(),
    val isSearchingCity: Boolean = false,
    val showPinFallbackDialog: Boolean = false,
    val statusMessage: String? = null,
    val assetPackStatus: AssetPackStatus = AssetPackStatus(0, 0, 0),
    val assetVersion: Int = 0,
)

class BlueprintViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val configRepo = WidgetConfigRepository(appContext)
    private val weatherRepo = WeatherRepository(appContext)

    private val _uiState = MutableStateFlow(BlueprintUiState())
    val uiState: StateFlow<BlueprintUiState> = _uiState.asStateFlow()

    init {
        val initialTemplate = configRepo.getTemplateSync(WidgetSize.S4X2)
        val cachedWeather = weatherRepo.getCachedWeather(initialTemplate.cityName)
        val system = SystemTelemetryReader.read(appContext)

        _uiState.update {
            it.copy(
                config = initialTemplate,
                weather = cachedWeather,
                system = system,
                updateIntervalMinutes = configRepo.getUpdateIntervalMinutesSync(),
                assetPackStatus = BlueprintAssetPack.inspect(appContext),
            )
        }

        viewModelScope.launch {
            configRepo.updateIntervalMinutes.collect { interval ->
                _uiState.update { it.copy(updateIntervalMinutes = interval) }
            }
        }

        refreshActiveWidgets()
        refreshWeather()
    }

    fun selectTab(tab: LabTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == LabTab.WIDGETS || tab == LabTab.HYPEROS) {
            refreshActiveWidgets()
            refreshSystemTelemetry()
        }
    }

    fun loadForConfigure(appWidgetId: Int, fallbackSizeId: String? = null) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val fallbackSize = if (fallbackSizeId != null) {
            WidgetSize.fromId(fallbackSizeId)
        } else {
            BlueprintWidgetUpdater.getActiveWidgets(appContext)
                .firstOrNull { it.first == appWidgetId }?.second ?: WidgetSize.S4X2
        }
        val cfg = configRepo.getConfigSync(appWidgetId, fallbackSize)
        _uiState.update {
            it.copy(
                activeTab = LabTab.EDITOR,
                config = cfg,
                isConfigureMode = true,
            )
        }
        refreshWeather(cfg.cityName, cfg.latitude, cfg.longitude)
    }

    fun editExistingWidget(entry: ActiveWidgetEntry) {
        _uiState.update {
            it.copy(
                activeTab = LabTab.EDITOR,
                config = entry.config,
                isConfigureMode = true,
            )
        }
    }

    fun selectSize(size: WidgetSize) {
        val current = _uiState.value.config
        val adjustedType = if (current.type == WidgetType.COMBO && !size.supportsCombo) {
            size.defaultType
        } else {
            current.type
        }
        val next = if (_uiState.value.isConfigureMode && current.appWidgetId > 0) {
            current.copy(size = size, type = adjustedType)
        } else {
            val tpl = configRepo.getTemplateSync(size)
            tpl.copy(
                theme = current.theme,
                frameStyle = current.frameStyle,
                backgroundOpacity = current.backgroundOpacity,
                cornerRadiusDp = current.cornerRadiusDp,
                borderThicknessDp = current.borderThicknessDp,
                gridOpacity = current.gridOpacity,
                showCornerTicks = current.showCornerTicks,
                showHeaderTag = if (BlueprintAssetPack.hasFrameFor(appContext, size)) false else tpl.showHeaderTag,
                cityName = current.cityName,
                latitude = current.latitude,
                longitude = current.longitude,
                type = if (size.supportsCombo) current.type else adjustedType,
            )
        }
        _uiState.update { it.copy(config = next) }
    }

    fun selectFrameStyle(style: FrameStyle) {
        _uiState.update { state ->
            val radius = when (style) {
                FrameStyle.MAML_CAD_BRACKET -> state.config.cornerRadiusDp.coerceIn(0f, 2f)
                FrameStyle.MINIMAL_WIREFRAME -> 2f
                FrameStyle.ROUNDED_BOX -> if (state.config.cornerRadiusDp < 6f) 14f else state.config.cornerRadiusDp
            }
            state.copy(config = state.config.copy(frameStyle = style, cornerRadiusDp = radius))
        }
    }

    fun setBackgroundOpacity(opacity: Float) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(backgroundOpacity = opacity.coerceIn(0f, 1f)))
        }
    }

    fun selectType(type: WidgetType) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(type = type))
        }
    }

    fun selectTheme(theme: BlueprintTheme) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(theme = theme))
        }
    }

    fun setCornerRadius(radiusDp: Float) {
        _uiState.update { state ->
            val clamped = when (state.config.frameStyle) {
                FrameStyle.MAML_CAD_BRACKET -> radiusDp.coerceIn(0f, 2f)
                FrameStyle.MINIMAL_WIREFRAME -> radiusDp.coerceIn(0f, 4f)
                FrameStyle.ROUNDED_BOX -> radiusDp.coerceIn(4f, 24f)
            }
            state.copy(config = state.config.copy(cornerRadiusDp = clamped))
        }
    }

    fun setBorderThickness(dp: Float) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(borderThicknessDp = dp.coerceIn(0.6f, 3.0f)))
        }
    }

    fun setGridOpacity(opacity: Float) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(gridOpacity = opacity.coerceIn(0f, 0.45f)))
        }
    }

    fun setShowCornerTicks(show: Boolean) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(showCornerTicks = show))
        }
    }

    fun setShowHeaderTag(show: Boolean) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(showHeaderTag = show))
        }
    }

    fun openCityDialog() {
        _uiState.update { it.copy(showCityDialog = true, citySearchQuery = "", cityResults = emptyList()) }
    }

    fun dismissCityDialog() {
        _uiState.update { it.copy(showCityDialog = false) }
    }

    fun onCityQueryChange(query: String) {
        _uiState.update { it.copy(citySearchQuery = query) }
        if (query.trim().length >= 2) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSearchingCity = true) }
                val results = weatherRepo.searchCities(query)
                _uiState.update { it.copy(cityResults = results, isSearchingCity = false) }
            }
        } else {
            _uiState.update { it.copy(cityResults = emptyList(), isSearchingCity = false) }
        }
    }

    fun selectCity(city: CityResult) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    cityName = city.name,
                    latitude = city.latitude,
                    longitude = city.longitude,
                ),
                showCityDialog = false,
            )
        }
        refreshWeather(city.name, city.latitude, city.longitude)
    }

    fun refreshSystemTelemetry() {
        _uiState.update { it.copy(system = SystemTelemetryReader.read(appContext)) }
    }

    fun refreshWeather(
        cityName: String = _uiState.value.config.cityName,
        latitude: Double = _uiState.value.config.latitude,
        longitude: Double = _uiState.value.config.longitude,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isWeatherSyncing = true) }
            val snapshot = weatherRepo.fetchAndCacheWeather(cityName, latitude, longitude)
            _uiState.update {
                it.copy(
                    weather = snapshot,
                    isWeatherSyncing = false,
                    system = SystemTelemetryReader.read(appContext),
                )
            }
            BlueprintWidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun refreshActiveWidgets() {
        val entries = BlueprintWidgetUpdater.getActiveWidgets(appContext).map { (id, size) ->
            ActiveWidgetEntry(id, configRepo.getConfigSync(id, size))
        }
        _uiState.update { it.copy(activeWidgets = entries) }
    }

    fun saveCurrentConfig(onComplete: ((Int?) -> Unit)? = null) {
        val cfg = _uiState.value.config
        viewModelScope.launch {
            if (cfg.appWidgetId > 0) {
                configRepo.saveWidgetConfig(cfg)
            } else {
                configRepo.saveTemplateConfig(cfg)
            }
            weatherRepo.fetchAndCacheWeather(cfg.cityName, cfg.latitude, cfg.longitude)
            BlueprintWidgetUpdater.updateAllWidgets(appContext)
            refreshActiveWidgets()
            _uiState.update {
                it.copy(
                    statusMessage = if (cfg.appWidgetId > 0) {
                        "Updated widget #${cfg.appWidgetId} (${cfg.size.label})"
                    } else {
                        "Saved ${cfg.size.label} ${cfg.effectiveType().label} preset"
                    }
                )
            }
            onComplete?.invoke(if (cfg.appWidgetId > 0) cfg.appWidgetId else null)
        }
    }

    fun setUpdateInterval(minutes: Int) {
        viewModelScope.launch {
            configRepo.setUpdateIntervalMinutes(minutes)
            WidgetUpdateWorker.schedulePeriodic(appContext, minutes)
            _uiState.update { it.copy(statusMessage = "Auto-sync set to every $minutes min") }
        }
    }

    fun triggerImmediateWorkerSync() {
        WidgetUpdateWorker.enqueueImmediate(appContext)
        refreshWeather()
        _uiState.update { it.copy(statusMessage = "Triggered WorkManager sync") }
    }

    fun requestPinWidget(size: WidgetSize = _uiState.value.config.size) {
        viewModelScope.launch {
            val currentCfg = _uiState.value.config.copy(size = size)
            configRepo.saveTemplateConfig(currentCfg)

            val manager = AppWidgetManager.getInstance(appContext)
            val provider = ComponentName(appContext, BlueprintWidgetUpdater.providerClassFor(size))

            val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                manager.isRequestPinAppWidgetSupported

            if (supported) {
                val callbackIntent = Intent(appContext, BlueprintWidgetUpdater.providerClassFor(size)).apply {
                    action = BlueprintWidgetUpdater.ACTION_REFRESH_WIDGET
                }
                val successCallback = PendingIntent.getBroadcast(
                    appContext,
                    size.ordinal + 500,
                    callbackIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val requested = try {
                    manager.requestPinAppWidget(provider, null, successCallback)
                } catch (_: Exception) {
                    false
                }
                if (requested) {
                    _uiState.update {
                        it.copy(statusMessage = "Sent ${size.label} pin request to launcher")
                    }
                } else {
                    _uiState.update { it.copy(showPinFallbackDialog = true) }
                }
            } else {
                _uiState.update { it.copy(showPinFallbackDialog = true) }
            }
        }
    }

    fun dismissPinFallbackDialog() {
        _uiState.update { it.copy(showPinFallbackDialog = false) }
    }

    fun showPinGuide() {
        _uiState.update { it.copy(showPinFallbackDialog = true) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun importAssetUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val beforeFrames = BlueprintAssetPack.inspect(appContext).framePngCount
            val (imported, unmatched) = BlueprintAssetPack.importMultiple(appContext, uris)
            val status = BlueprintAssetPack.inspect(appContext)
            val currentCfg = _uiState.value.config
            val hasFrameNow = BlueprintAssetPack.hasFrameFor(appContext, currentCfg.size)
            val updatedCfg = if (hasFrameNow && (status.framePngCount > beforeFrames || currentCfg.showHeaderTag)) {
                currentCfg.copy(showHeaderTag = false).also { cfg ->
                    if (cfg.appWidgetId > 0) configRepo.saveWidgetConfig(cfg) else configRepo.saveTemplateConfig(cfg)
                }
            } else {
                currentCfg
            }
            BlueprintWidgetUpdater.updateAllWidgets(appContext)
            val msg = when {
                imported > 0 && unmatched.isEmpty() -> "Imported $imported PNG asset(s) to widgets!"
                imported > 0 -> "Imported $imported PNG(s). Skipped: ${unmatched.take(3).joinToString(", ")}"
                else -> "No matching names. Tap individual slots below to assign any image."
            }
            _uiState.update {
                it.copy(
                    config = updatedCfg,
                    assetPackStatus = status,
                    assetVersion = it.assetVersion + 1,
                    statusMessage = msg,
                )
            }
        }
    }

    fun importSingleAsset(slotKey: String, uri: Uri) {
        viewModelScope.launch {
            val ok = BlueprintAssetPack.importSingle(appContext, slotKey, uri)
            val status = BlueprintAssetPack.inspect(appContext)
            val currentCfg = _uiState.value.config
            val updatedCfg = if (ok && slotKey.startsWith("frame_") && BlueprintAssetPack.hasFrameFor(appContext, currentCfg.size)) {
                currentCfg.copy(showHeaderTag = false).also { cfg ->
                    if (cfg.appWidgetId > 0) configRepo.saveWidgetConfig(cfg) else configRepo.saveTemplateConfig(cfg)
                }
            } else {
                currentCfg
            }
            if (ok) BlueprintWidgetUpdater.updateAllWidgets(appContext)
            _uiState.update {
                it.copy(
                    config = updatedCfg,
                    assetPackStatus = status,
                    assetVersion = it.assetVersion + 1,
                    statusMessage = if (ok) "Assigned image to $slotKey" else "Failed to decode image",
                )
            }
        }
    }

    fun deleteSingleAsset(slotKey: String) {
        viewModelScope.launch {
            BlueprintAssetPack.deleteImported(appContext, slotKey)
            val status = BlueprintAssetPack.inspect(appContext)
            BlueprintWidgetUpdater.updateAllWidgets(appContext)
            _uiState.update {
                it.copy(
                    assetPackStatus = status,
                    assetVersion = it.assetVersion + 1,
                    statusMessage = "Removed custom $slotKey (vector fallback active)",
                )
            }
        }
    }

    fun clearAllImportedAssets() {
        viewModelScope.launch {
            BlueprintAssetPack.clearAllImported(appContext)
            val status = BlueprintAssetPack.inspect(appContext)
            BlueprintWidgetUpdater.updateAllWidgets(appContext)
            _uiState.update {
                it.copy(
                    assetPackStatus = status,
                    assetVersion = it.assetVersion + 1,
                    statusMessage = "Cleared all imported PNGs (vector defaults active)",
                )
            }
        }
    }
}
