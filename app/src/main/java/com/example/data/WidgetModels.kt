package com.example.data

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

enum class WidgetSize(
    val id: String,
    val label: String,
    val cellsX: Int,
    val cellsY: Int,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val aspectRatio: Float,
    val supportsCombo: Boolean,
    val defaultType: WidgetType,
    @StringRes val infoLabelRes: Int,
) {
    S1X1(
        id = "1x1",
        label = "1×1",
        cellsX = 1,
        cellsY = 1,
        minWidthDp = 56,
        minHeightDp = 56,
        aspectRatio = 1f,
        supportsCombo = false,
        defaultType = WidgetType.CLOCK,
        infoLabelRes = R.string.widget_1x1_label,
    ),
    S2X2(
        id = "2x2",
        label = "2×2",
        cellsX = 2,
        cellsY = 2,
        minWidthDp = 128,
        minHeightDp = 128,
        aspectRatio = 1f,
        supportsCombo = false,
        defaultType = WidgetType.WEATHER,
        infoLabelRes = R.string.widget_2x2_label,
    ),
    S4X1(
        id = "4x1",
        label = "4×1",
        cellsX = 4,
        cellsY = 1,
        minWidthDp = 272,
        minHeightDp = 56,
        aspectRatio = 4.2f,
        supportsCombo = false,
        defaultType = WidgetType.CLOCK,
        infoLabelRes = R.string.widget_4x1_label,
    ),
    S4X2(
        id = "4x2",
        label = "4×2",
        cellsX = 4,
        cellsY = 2,
        minWidthDp = 272,
        minHeightDp = 128,
        aspectRatio = 2.1f,
        supportsCombo = true,
        defaultType = WidgetType.COMBO,
        infoLabelRes = R.string.widget_4x2_label,
    ),
    S4X3(
        id = "4x3",
        label = "4×3",
        cellsX = 4,
        cellsY = 3,
        minWidthDp = 272,
        minHeightDp = 200,
        aspectRatio = 1.38f,
        supportsCombo = true,
        defaultType = WidgetType.COMBO,
        infoLabelRes = R.string.widget_4x3_label,
    );

    companion object {
        fun fromId(id: String?): WidgetSize = entries.firstOrNull { it.id == id } ?: S4X2
    }
}

enum class WidgetType(
    val id: String,
    val label: String,
    val shortCode: String,
) {
    CLOCK("clock", "Clock", "CLK"),
    WEATHER("weather", "Weather", "WTH"),
    SYSTEM("system", "System", "SYS"),
    COMBO("combo", "Quick Combo", "CMB");

    companion object {
        fun fromId(id: String?): WidgetType = entries.firstOrNull { it.id == id } ?: COMBO
    }
}

enum class BlueprintTheme(
    val id: String,
    val displayName: String,
    val hexTag: String,
    @ColorInt val backgroundColor: Int,
    @ColorInt val surfaceColor: Int,
    @ColorInt val lineColor: Int,
    @ColorInt val inkColor: Int,
    @ColorInt val mutedColor: Int,
    @ColorInt val accentOkColor: Int,
    @ColorInt val gridBaseColor: Int,
) {
    DARK_CAD_NAVY(
        id = "navy",
        displayName = "Dark CAD Navy",
        hexTag = "#081C48",
        backgroundColor = 0xFF081C48.toInt(),
        surfaceColor = 0xFF0D2760.toInt(),
        lineColor = 0xFF7CC4FA.toInt(),
        inkColor = 0xFFE8F5FF.toInt(),
        mutedColor = 0xFF9EC5E8.toInt(),
        accentOkColor = 0xFF5CF2C2.toInt(),
        gridBaseColor = 0xFF7CC4FA.toInt(),
    ),
    STEEL_BLUE(
        id = "steel",
        displayName = "Steel Blue",
        hexTag = "#1C56A8",
        backgroundColor = 0xFF1C56A8.toInt(),
        surfaceColor = 0xFF2465C0.toInt(),
        lineColor = 0xFFA8D8FF.toInt(),
        inkColor = 0xFFF4FAFF.toInt(),
        mutedColor = 0xFFC7E2FB.toInt(),
        accentOkColor = 0xFF7CFAD5.toInt(),
        gridBaseColor = 0xFFE8F5FF.toInt(),
    ),
    ICE_PAPER_LIGHT(
        id = "paper",
        displayName = "Ice Paper Light",
        hexTag = "#EEF5FD",
        backgroundColor = 0xFFEEF5FD.toInt(),
        surfaceColor = 0xFFE0ECFA.toInt(),
        lineColor = 0xFF1C56A8.toInt(),
        inkColor = 0xFF081C48.toInt(),
        mutedColor = 0xFF3F6496.toInt(),
        accentOkColor = 0xFF0D8A6B.toInt(),
        gridBaseColor = 0xFF1C56A8.toInt(),
    );

    companion object {
        fun fromId(id: String?): BlueprintTheme = entries.firstOrNull { it.id == id } ?: DARK_CAD_NAVY
    }
}

enum class FrameStyle(
    val id: String,
    val label: String,
    val shortCode: String,
    val description: String,
) {
    MAML_CAD_BRACKET(
        id = "maml_cad",
        label = "CAD Bracket (MAML)",
        shortCode = "MAML",
        description = "L-brackets, arrowheads, ruler ticks & + markers",
    ),
    MINIMAL_WIREFRAME(
        id = "minimal_wire",
        label = "Minimal Wireframe",
        shortCode = "WIRE",
        description = "Sharp hairline frame with corner + markers",
    ),
    ROUNDED_BOX(
        id = "rounded_box",
        label = "Rounded Box",
        shortCode = "BOX",
        description = "Classic rounded wireframe card",
    );

    companion object {
        fun fromId(id: String?): FrameStyle = entries.firstOrNull { it.id == id } ?: MAML_CAD_BRACKET
    }
}

data class WidgetConfig(
    val appWidgetId: Int = UNBOUND_WIDGET_ID,
    val size: WidgetSize = WidgetSize.S4X2,
    val type: WidgetType = WidgetType.COMBO,
    val theme: BlueprintTheme = BlueprintTheme.DARK_CAD_NAVY,
    val frameStyle: FrameStyle = FrameStyle.MAML_CAD_BRACKET,
    val backgroundOpacity: Float = 0f,
    val cornerRadiusDp: Float = 1f,
    val borderThicknessDp: Float = 1.2f,
    val gridOpacity: Float = 0f,
    val showCornerTicks: Boolean = true,
    val showHeaderTag: Boolean = true,
    val cityName: String = "San Francisco",
    val latitude: Double = 37.7749,
    val longitude: Double = -122.4194,
) {
    fun effectiveType(): WidgetType {
        return if (type == WidgetType.COMBO && !size.supportsCombo) {
            WidgetType.CLOCK
        } else {
            type
        }
    }

    companion object {
        const val UNBOUND_WIDGET_ID = -1
    }
}

data class WeatherSnapshot(
    val cityName: String,
    val temperatureC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val updatedAtMillis: Long,
    val isFallback: Boolean = false,
) {
    val conditionLabel: String
        get() = WeatherCodeMapper.labelFor(weatherCode)

    val tempDisplay: String
        get() = "${temperatureC.toInt()}°"

    @get:DrawableRes
    val iconRes: Int
        get() = WeatherCodeMapper.iconFor(weatherCode, isDay)
}

data class SystemSnapshot(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val usedRamGb: Float,
    val totalRamGb: Float,
    val freeStorageGb: Float,
    val totalStorageGb: Float,
    val isWifiConnected: Boolean,
    val networkLabel: String,
)

data class CityResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
) {
    val displaySubtitle: String
        get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}
