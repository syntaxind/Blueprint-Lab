package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.BlueprintTheme
import com.example.data.FrameStyle
import com.example.data.WidgetSize
import com.example.data.WidgetType
import com.example.ui.BlueprintUiState
import com.example.ui.components.BlueprintLivePreview
import com.example.ui.components.BlueprintWireCard
import com.example.ui.theme.BpInkIce
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpMutedBlue
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavyDeep
import com.example.ui.theme.BpNavySurfaceHigh
import com.example.ui.theme.BpStatusOk
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    state: BlueprintUiState,
    onSelectSize: (WidgetSize) -> Unit,
    onSelectType: (WidgetType) -> Unit,
    onSelectTheme: (BlueprintTheme) -> Unit,
    onSelectFrameStyle: (FrameStyle) -> Unit,
    onBackgroundOpacityChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onBorderThicknessChange: (Float) -> Unit,
    onGridOpacityChange: (Float) -> Unit,
    onShowCornerTicksChange: (Boolean) -> Unit,
    onShowHeaderTagChange: (Boolean) -> Unit,
    onOpenCityDialog: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSaveConfig: () -> Unit,
    onPinWidget: () -> Unit,
    onImportAssets: (List<Uri>) -> Unit,
    onImportSingleAsset: (String, Uri) -> Unit,
    onDeleteSingleAsset: (String) -> Unit,
    onClearAllAssets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfg = state.config

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PreviewSection(state, onRefreshWeather)
                    ActionButtonsRow(
                        isConfigureMode = state.isConfigureMode,
                        selectedSize = cfg.size,
                        onSaveConfig = onSaveConfig,
                        onPinWidget = onPinWidget,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ControlsColumn(
                        state = state,
                        onSelectSize = onSelectSize,
                        onSelectType = onSelectType,
                        onSelectTheme = onSelectTheme,
                        onSelectFrameStyle = onSelectFrameStyle,
                        onBackgroundOpacityChange = onBackgroundOpacityChange,
                        onCornerRadiusChange = onCornerRadiusChange,
                        onBorderThicknessChange = onBorderThicknessChange,
                        onGridOpacityChange = onGridOpacityChange,
                        onShowCornerTicksChange = onShowCornerTicksChange,
                        onShowHeaderTagChange = onShowHeaderTagChange,
                        onOpenCityDialog = onOpenCityDialog,
                        onImportAssets = onImportAssets,
                        onImportSingleAsset = onImportSingleAsset,
                        onDeleteSingleAsset = onDeleteSingleAsset,
                        onClearAllAssets = onClearAllAssets,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PreviewSection(state, onRefreshWeather)
                ControlsColumn(
                    state = state,
                    onSelectSize = onSelectSize,
                    onSelectType = onSelectType,
                    onSelectTheme = onSelectTheme,
                    onSelectFrameStyle = onSelectFrameStyle,
                    onBackgroundOpacityChange = onBackgroundOpacityChange,
                    onCornerRadiusChange = onCornerRadiusChange,
                    onBorderThicknessChange = onBorderThicknessChange,
                    onGridOpacityChange = onGridOpacityChange,
                    onShowCornerTicksChange = onShowCornerTicksChange,
                    onShowHeaderTagChange = onShowHeaderTagChange,
                    onOpenCityDialog = onOpenCityDialog,
                    onImportAssets = onImportAssets,
                    onImportSingleAsset = onImportSingleAsset,
                    onDeleteSingleAsset = onDeleteSingleAsset,
                    onClearAllAssets = onClearAllAssets,
                )
                ActionButtonsRow(
                    isConfigureMode = state.isConfigureMode,
                    selectedSize = cfg.size,
                    onSaveConfig = onSaveConfig,
                    onPinWidget = onPinWidget,
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PreviewSection(
    state: BlueprintUiState,
    onRefreshWeather: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = if (state.isConfigureMode && state.config.appWidgetId > 0) {
                        "CONFIGURING WIDGET #${state.config.appWidgetId}"
                    } else {
                        "LIVE DRAFTING CANVAS"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = BpLineCyan,
                )
                val sourceTag = if (state.weather?.isFallback == true) "CACHED METEO" else "OPEN-METEO LIVE"
                Text(
                    text = "${state.config.cityName.uppercase()} • $sourceTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.weather?.isFallback == true) BpMutedBlue else BpStatusOk,
                )
            }
            OutlinedButton(
                onClick = onRefreshWeather,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("editor_sync_weather_button"),
                border = androidx.compose.foundation.BorderStroke(1.dp, BpLineSoft),
                shape = RoundedCornerShape(8.dp),
            ) {
                if (state.isWeatherSyncing) {
                    CircularProgressIndicator(
                        color = BpLineCyan,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text("SYNC", style = MaterialTheme.typography.labelMedium, color = BpInkIce)
            }
        }

        BlueprintLivePreview(
            config = state.config,
            weather = state.weather,
            system = state.system,
            assetVersion = state.assetVersion,
        )
    }
}

@Composable
private fun ControlsColumn(
    state: BlueprintUiState,
    onSelectSize: (WidgetSize) -> Unit,
    onSelectType: (WidgetType) -> Unit,
    onSelectTheme: (BlueprintTheme) -> Unit,
    onSelectFrameStyle: (FrameStyle) -> Unit,
    onBackgroundOpacityChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onBorderThicknessChange: (Float) -> Unit,
    onGridOpacityChange: (Float) -> Unit,
    onShowCornerTicksChange: (Boolean) -> Unit,
    onShowHeaderTagChange: (Boolean) -> Unit,
    onOpenCityDialog: () -> Unit,
    onImportAssets: (List<Uri>) -> Unit,
    onImportSingleAsset: (String, Uri) -> Unit,
    onDeleteSingleAsset: (String) -> Unit,
    onClearAllAssets: () -> Unit,
) {
    val cfg = state.config

    BlueprintWireCard(
        headerTag = "01 // DIMENSIONS & MODULE",
        headerTrail = "CELL ${cfg.size.cellsX}×${cfg.size.cellsY}",
    ) {
        Text("Widget Size", style = MaterialTheme.typography.bodyMedium, color = BpInkIce)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WidgetSize.entries.forEach { size ->
                val selected = cfg.size == size
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) BpLineCyan else BpNavyBg)
                        .border(1.dp, if (selected) BpLineCyan else BpLineSoft, RoundedCornerShape(8.dp))
                        .clickable { onSelectSize(size) }
                        .testTag("size_chip_${size.id}")
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = size.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) BpNavyDeep else BpInkIce,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Content Type", style = MaterialTheme.typography.bodyMedium, color = BpInkIce)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WidgetType.entries.forEach { type ->
                val enabled = type != WidgetType.COMBO || cfg.size.supportsCombo
                val selected = cfg.effectiveType() == type
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                selected -> BpNavySurfaceHigh
                                enabled -> BpNavyBg
                                else -> BpNavyBg.copy(alpha = 0.4f)
                            }
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = when {
                                selected -> BpLineCyan
                                enabled -> BpLineSoft
                                else -> BpLineSoft.copy(alpha = 0.25f)
                            },
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable(enabled = enabled) { onSelectType(type) }
                        .testTag("type_chip_${type.id}")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (type == WidgetType.COMBO && !enabled) "Combo (4×2+)" else type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            selected -> BpLineCyan
                            enabled -> BpInkIce
                            else -> BpMutedBlue.copy(alpha = 0.45f)
                        },
                    )
                }
            }
        }
    }

    BlueprintWireCard(
        headerTag = "02 // COLOR THEME",
        headerTrail = cfg.theme.hexTag,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BlueprintTheme.entries.forEach { theme ->
                val selected = cfg.theme == theme
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) BpNavySurfaceHigh else BpNavyBg)
                        .border(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) BpLineCyan else BpLineSoft,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectTheme(theme) }
                        .testTag("theme_swatch_${theme.id}")
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(theme.backgroundColor))
                            .border(1.5.dp, Color(theme.lineColor), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color(theme.lineColor),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = theme.displayName.substringBeforeLast(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) BpInkIce else BpMutedBlue,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    BlueprintWireCard(
        headerTag = "03 // FRAME STYLE (MAML CAD)",
        headerTrail = cfg.frameStyle.shortCode,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FrameStyle.entries.forEach { style ->
                val selected = cfg.frameStyle == style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) BpNavySurfaceHigh else BpNavyBg)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) BpLineCyan else BpLineSoft,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectFrameStyle(style) }
                        .testTag("frame_style_${style.id}")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(style.label, style = MaterialTheme.typography.titleMedium, color = BpInkIce)
                        Text(style.description, style = MaterialTheme.typography.labelSmall)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    BlueprintWireCard(
        headerTag = "04 // TRANSPARENCY & GEOMETRY",
        headerTrail = "BG ${(cfg.backgroundOpacity * 100f).roundToInt()}%",
    ) {
        GeometrySlider(
            label = "Background Opacity (0% = Wallpaper)",
            valueLabel = "${(cfg.backgroundOpacity * 100f).roundToInt()}%",
            value = cfg.backgroundOpacity,
            valueRange = 0f..1f,
            onValueChange = onBackgroundOpacityChange,
            testTag = "slider_bg_opacity",
        )
        Spacer(Modifier.height(6.dp))
        val radiusRange = when (cfg.frameStyle) {
            FrameStyle.MAML_CAD_BRACKET -> 0f..2f
            FrameStyle.MINIMAL_WIREFRAME -> 0f..4f
            FrameStyle.ROUNDED_BOX -> 4f..24f
        }
        val radiusTitle = when (cfg.frameStyle) {
            FrameStyle.MAML_CAD_BRACKET -> "Inner Frame Corner (Sharp 0–2dp)"
            FrameStyle.MINIMAL_WIREFRAME -> "Corner Radius (Sharp 0–4dp)"
            FrameStyle.ROUNDED_BOX -> "Corner Radius"
        }
        GeometrySlider(
            label = radiusTitle,
            valueLabel = "${cfg.cornerRadiusDp.roundToInt()} dp",
            value = cfg.cornerRadiusDp.coerceIn(radiusRange),
            valueRange = radiusRange,
            onValueChange = onCornerRadiusChange,
            testTag = "slider_corner_radius",
        )
        Spacer(Modifier.height(6.dp))
        GeometrySlider(
            label = "Border / Bracket Thickness",
            valueLabel = "${String.format("%.1f", cfg.borderThicknessDp)} dp",
            value = cfg.borderThicknessDp,
            valueRange = 0.6f..3.0f,
            onValueChange = onBorderThicknessChange,
            testTag = "slider_border_thickness",
        )
        Spacer(Modifier.height(6.dp))
        GeometrySlider(
            label = "Widget Grid Overlay (0% = No Double Grid)",
            valueLabel = "${(cfg.gridOpacity * 100f).roundToInt()}%",
            value = cfg.gridOpacity,
            valueRange = 0f..0.45f,
            onValueChange = onGridOpacityChange,
            testTag = "slider_grid_opacity",
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Corner '+' Registration Ticks", style = MaterialTheme.typography.bodyMedium, color = BpInkIce)
                Text("Offset CAD crosshair markers", style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = cfg.showCornerTicks,
                onCheckedChange = onShowCornerTicksChange,
                modifier = Modifier.testTag("switch_corner_ticks"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = BpNavyDeep,
                    checkedTrackColor = BpLineCyan,
                    uncheckedThumbColor = BpMutedBlue,
                    uncheckedTrackColor = BpNavyBg,
                    uncheckedBorderColor = BpLineSoft,
                ),
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Show Header Tag (CHRONO)", style = MaterialTheme.typography.bodyMedium, color = BpInkIce)
                Text("Auto-OFF when a custom frame_*.png is active", style = MaterialTheme.typography.labelSmall)
            }
            Switch(
                checked = cfg.showHeaderTag,
                onCheckedChange = onShowHeaderTagChange,
                modifier = Modifier.testTag("switch_header_tag"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = BpNavyDeep,
                    checkedTrackColor = BpLineCyan,
                    uncheckedThumbColor = BpMutedBlue,
                    uncheckedTrackColor = BpNavyBg,
                    uncheckedBorderColor = BpLineSoft,
                ),
            )
        }
    }

    com.example.ui.components.AssetPackImportCard(
        status = state.assetPackStatus,
        onImportMultiple = onImportAssets,
        onImportSingle = onImportSingleAsset,
        onDeleteSingle = onDeleteSingleAsset,
        onClearAll = onClearAllAssets,
    )

    BlueprintWireCard(
        headerTag = "06 // WEATHER LOCATION",
        headerTrail = "OPEN-METEO",
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(BpNavyBg)
                .border(1.dp, BpLineSoft, RoundedCornerShape(8.dp))
                .clickable { onOpenCityDialog() }
                .testTag("change_city_button")
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(20.dp))
                Column {
                    Text(cfg.cityName, style = MaterialTheme.typography.titleMedium, color = BpInkIce)
                    Text(
                        "${String.format("%.2f", cfg.latitude)}°, ${String.format("%.2f", cfg.longitude)}°",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            Text("CHANGE", style = MaterialTheme.typography.labelMedium, color = BpLineCyan)
        }
    }
}

@Composable
private fun GeometrySlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = BpInkIce)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = BpLineCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = BpInkIce,
                activeTrackColor = BpLineCyan,
                inactiveTrackColor = BpNavyBg,
            ),
        )
    }
}

@Composable
private fun ActionButtonsRow(
    isConfigureMode: Boolean,
    selectedSize: WidgetSize,
    onSaveConfig: () -> Unit,
    onPinWidget: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onSaveConfig,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("save_apply_button"),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, BpLineCyan),
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, tint = BpLineCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (isConfigureMode) "APPLY" else "SAVE PRESET",
                style = MaterialTheme.typography.labelLarge,
                color = BpInkIce,
            )
        }

        Button(
            onClick = onPinWidget,
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("pin_to_home_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BpLineCyan,
                contentColor = BpNavyDeep,
            ),
        ) {
            Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "PIN ${selectedSize.label}",
                style = MaterialTheme.typography.labelLarge,
                color = BpNavyDeep,
            )
        }
    }
}
