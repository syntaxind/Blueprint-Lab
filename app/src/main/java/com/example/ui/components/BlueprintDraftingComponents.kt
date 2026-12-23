package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SystemSnapshot
import com.example.data.WeatherSnapshot
import com.example.data.WidgetConfig
import com.example.data.WidgetSize
import com.example.data.WidgetType
import com.example.ui.theme.BpLineCyan
import com.example.ui.theme.BpLineSoft
import com.example.ui.theme.BpNavyBg
import com.example.ui.theme.BpNavySurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.widget.BlueprintAssetPack
import com.example.widget.BlueprintBitmapRenderer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full-bleed technical CAD drafting background with subtle grid lines & major crosshairs.
 */
@Composable
fun BlueprintGridBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BpNavyBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minorStep = 24.dp.toPx()
            val majorStep = minorStep * 4f
            val minorColor = BpLineCyan.copy(alpha = 0.055f)
            val majorColor = BpLineCyan.copy(alpha = 0.11f)

            var x = 0f
            while (x < size.width) {
                drawLine(minorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += minorStep
            }
            var y = 0f
            while (y < size.height) {
                drawLine(minorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += minorStep
            }
            x = majorStep
            while (x < size.width) {
                drawLine(majorColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                x += majorStep
            }
            y = majorStep
            while (y < size.height) {
                drawLine(majorColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
                y += majorStep
            }
        }
        content()
    }
}

/**
 * Hairline wireframe card with subtle corner registration ticks.
 */
@Composable
fun BlueprintWireCard(
    modifier: Modifier = Modifier,
    headerTag: String? = null,
    headerTrail: String? = null,
    showTicks: Boolean = true,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(BpNavySurface.copy(alpha = 0.88f))
            .border(1.dp, BpLineSoft, shape)
    ) {
        if (showTicks) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val m = 8.dp.toPx()
                val a = 3.5.dp.toPx()
                val c = BpLineCyan.copy(alpha = 0.5f)
                listOf(
                    Offset(m, m),
                    Offset(size.width - m, m),
                    Offset(m, size.height - m),
                    Offset(size.width - m, size.height - m),
                ).forEach { pt ->
                    drawLine(c, Offset(pt.x - a, pt.y), Offset(pt.x + a, pt.y), strokeWidth = 1.2f)
                    drawLine(c, Offset(pt.x, pt.y - a), Offset(pt.x, pt.y + a), strokeWidth = 1.2f)
                }
            }
        }
        Column(modifier = Modifier.padding(14.dp)) {
            if (headerTag != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = headerTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = BpLineCyan,
                    )
                    if (headerTrail != null) {
                        Text(
                            text = headerTrail,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
fun BlueprintSegmentedBar(
    percent: Int,
    activeColor: Color,
    trackColor: Color,
    segments: Int = 14,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(8.dp)) {
        val gap = 3.dp.toPx()
        val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        val filled = ((percent.coerceIn(0, 100) / 100f) * segments).toInt()

        for (i in 0 until segments) {
            val left = i * (segWidth + gap)
            val corner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            if (i < filled || (percent > 0 && i == 0)) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = corner,
                )
            } else {
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.16f),
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.55f),
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth, size.height),
                    cornerRadius = corner,
                    style = Stroke(width = 1f),
                )
            }
        }
    }
}

/**
 * Aspect-matched live drafting preview canvas mirroring the exact RemoteViews output.
 */
@Composable
fun BlueprintLivePreview(
    config: WidgetConfig,
    weather: WeatherSnapshot?,
    system: SystemSnapshot?,
    assetVersion: Int = 0,
    modifier: Modifier = Modifier,
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val hourText = remember(nowMillis) {
        SimpleDateFormat("HH", Locale.getDefault()).format(Date(nowMillis))
    }
    val minText = remember(nowMillis) {
        SimpleDateFormat("mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dayText = remember(nowMillis) {
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }
    val fullDayText = remember(nowMillis) {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }
    val shortDateText = remember(nowMillis) {
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }

    val bgColor by animateColorAsState(Color(config.theme.backgroundColor), tween(180), label = "bg")
    val lineColor by animateColorAsState(Color(config.theme.lineColor), tween(180), label = "line")
    val inkColor by animateColorAsState(Color(config.theme.inkColor), tween(180), label = "ink")
    val mutedColor by animateColorAsState(Color(config.theme.mutedColor), tween(180), label = "muted")
    val okColor by animateColorAsState(Color(config.theme.accentOkColor), tween(180), label = "ok")
    val gridColor = Color(config.theme.gridBaseColor)

    val mode = config.effectiveType()
    val batPct = system?.batteryPercent ?: 84
    val batCharging = system?.isCharging ?: false
    val batLabel = if (batCharging) "$batPct%+" else "$batPct%"
    val ramLabel = system?.let { "RAM ${String.format("%.1f", it.usedRamGb)}/${it.totalRamGb.roundToInt()}G" } ?: "RAM 4.2/8G"
    val romLabel = system?.let { "ROM ${it.freeStorageGb.roundToInt()}/${it.totalStorageGb.roundToInt()}G" } ?: "ROM 68/128G"
    val wifiLabel = system?.networkLabel ?: "WIFI"
    val isWifi = system?.isWifiConnected ?: true

    val context = androidx.compose.ui.platform.LocalContext.current
    val hasCustomFrame = remember(config.size, assetVersion) {
        BlueprintAssetPack.hasFrameFor(context, config.size)
    }
    val clockDigitsBitmap = remember(config.size, timeText, assetVersion) {
        if (mode == WidgetType.CLOCK || mode == WidgetType.COMBO) {
            BlueprintAssetPack.renderClockDigitsBitmap(context, config.size, timeText)
        } else {
            null
        }
    }
    val customWeatherBmp = remember(weather?.weatherCode, weather?.isDay, assetVersion) {
        weather?.let { BlueprintAssetPack.loadWeatherBitmap(context, it.weatherCode, it.isDay) }
    }
    val weatherTempBitmap = remember(weather?.tempDisplay, config.theme, mode, assetVersion) {
        val tempStr = weather?.tempDisplay ?: return@remember null
        if (mode == WidgetType.WEATHER || mode == WidgetType.COMBO) {
            BlueprintAssetPack.renderTemperatureDigitsBitmap(context, tempStr, config.theme.inkColor)
        } else {
            null
        }
    }
    val previewFrameBitmap = remember(
        config.size,
        config.type,
        config.theme,
        config.frameStyle,
        config.backgroundOpacity,
        config.cornerRadiusDp,
        config.borderThicknessDp,
        config.gridOpacity,
        config.showCornerTicks,
        assetVersion,
    ) {
        BlueprintBitmapRenderer.renderBackground(context, config)
    }

    val maxPreviewWidth = when (config.size) {
        WidgetSize.S1X1 -> 126.dp
        WidgetSize.S2X2 -> 196.dp
        WidgetSize.S4X1 -> 336.dp
        WidgetSize.S4X2 -> 336.dp
        WidgetSize.S4X3 -> 336.dp
    }

    val (safePadXFrac, safePadYFrac) = BlueprintAssetPack.innerSafePaddingFractions(config.size)
    val useSafeRect = hasCustomFrame || config.frameStyle == com.example.data.FrameStyle.MAML_CAD_BRACKET

    // Outer technical wallpaper-simulation stage so user sees true 0% transparency
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF06163B))
            .border(1.dp, BpLineSoft, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Simulated home screen wallpaper grid behind the transparent widget
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 18.dp.toPx()
            val wpGrid = Color(0xFF1F4B8E).copy(alpha = 0.28f)
            var gx = 0f
            while (gx < size.width) {
                drawLine(wpGrid, Offset(gx, 0f), Offset(gx, size.height), 1f)
                gx += step
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(wpGrid, Offset(0f, gy), Offset(size.width, gy), 1f)
                gy += step
            }
            // Subtle wallpaper horizon glow so 0% opacity feels unmistakable
            drawCircle(
                color = Color(0xFF2B6CB0).copy(alpha = 0.14f),
                radius = size.maxDimension * 0.45f,
                center = Offset(size.width * 0.78f, size.height * 0.2f),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${config.frameStyle.shortCode} // ${config.size.label} • BG ${(config.backgroundOpacity * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = BpLineCyan.copy(alpha = 0.9f),
                )
                Text(
                    text = mode.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = BpLineCyan,
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = maxPreviewWidth)
                    .fillMaxWidth()
                    .aspectRatio(config.size.aspectRatio),
            ) {
                val safePadH = if (useSafeRect) maxWidth * safePadXFrac else 12.dp
                val safePadV = if (useSafeRect) maxHeight * safePadYFrac else 10.dp

                // Exact same transparent-capable MAML CAD Bitmap used on HyperOS 3 home screen
                Image(
                    bitmap = remember(previewFrameBitmap) {
                        previewFrameBitmap.asImageBitmap()
                    },
                    contentDescription = stringResource(R.string.cd_widget_background),
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )

                // Content matching exact size & mode inside consistent inner safe rect
                val wCity = (weather?.cityName ?: config.cityName).uppercase(Locale.getDefault())
                val wTemp = weather?.tempDisplay ?: "--°"
                val wCond = weather?.conditionLabel ?: "SYNCING"
                val wIcon = weather?.iconRes ?: R.drawable.ic_bp_sun
                val wMeta = weather?.let { "HUM ${it.humidityPercent}% • WIND ${it.windSpeedKmh.roundToInt()} km/h" } ?: "OPEN-METEO"
                val showHeader = config.showHeaderTag

                val applyZeroPadFor1x1Png = config.size == WidgetSize.S1X1 && mode == WidgetType.CLOCK && clockDigitsBitmap != null

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (applyZeroPadFor1x1Png) 0.dp else safePadH,
                            vertical = if (applyZeroPadFor1x1Png) 0.dp else safePadV,
                        ),
                ) {
                    when (config.size) {
                        WidgetSize.S1X1 -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                when (mode) {
                                    WidgetType.WEATHER -> {
                                        if (customWeatherBmp != null) {
                                            Image(
                                                bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                contentDescription = stringResource(R.string.cd_weather_icon),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(wIcon),
                                                contentDescription = stringResource(R.string.cd_weather_icon),
                                                tint = lineColor,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        if (weatherTempBitmap != null) {
                                            Image(
                                                bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                contentDescription = wTemp,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxWidth().height(22.dp),
                                            )
                                        } else {
                                            Text(
                                                text = wTemp,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                color = inkColor,
                                            )
                                        }
                                    }
                                    WidgetType.SYSTEM -> {
                                        if (showHeader) {
                                            Text("BAT", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor)
                                        }
                                        Text(batLabel, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = inkColor)
                                        Spacer(Modifier.height(5.dp))
                                        BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 6, modifier = Modifier.fillMaxWidth(0.75f))
                                    }
                                    else -> {
                                        if (clockDigitsBitmap != null) {
                                            Image(
                                                bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                contentDescription = timeText,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Text(hourText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 28.sp, color = inkColor)
                                            Text(minText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 28.sp, color = lineColor)
                                        }
                                    }
                                }
                            }
                        }

                        WidgetSize.S2X2 -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = if (mode == WidgetType.CLOCK) Arrangement.Center else Arrangement.SpaceBetween,
                                horizontalAlignment = if (mode == WidgetType.CLOCK) Alignment.CenterHorizontally else Alignment.Start,
                            ) {
                                when (mode) {
                                    WidgetType.WEATHER -> {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (showHeader) {
                                                Text(
                                                    "WTH // LIVE",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    color = lineColor,
                                                    modifier = Modifier.align(Alignment.TopStart),
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = lineColor,
                                                modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
                                            )
                                            Column(
                                                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (customWeatherBmp != null) {
                                                        Image(
                                                            bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                            contentDescription = stringResource(R.string.cd_weather_icon),
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.size(34.dp),
                                                        )
                                                    } else {
                                                        Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(34.dp))
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    if (weatherTempBitmap != null) {
                                                        Image(
                                                            bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                            contentDescription = wTemp,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.width(68.dp).height(36.dp),
                                                        )
                                                    } else {
                                                        Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = inkColor)
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    wCond,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    color = lineColor,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Text(
                                                    wCity,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    color = mutedColor,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                    WidgetType.SYSTEM -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            if (showHeader) {
                                                Text("SYS // 2×2", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor)
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            Icon(if (isWifi) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, contentDescription = null, tint = if (isWifi) okColor else mutedColor, modifier = Modifier.size(14.dp))
                                        }
                                        Column {
                                            Text(batLabel, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = inkColor)
                                            Spacer(Modifier.height(6.dp))
                                            BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 10, modifier = Modifier.fillMaxWidth())
                                        }
                                        Column {
                                            Text(ramLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor)
                                            Text("WIFI: ${if (isWifi) "ONLINE" else wifiLabel}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (isWifi) okColor else lineColor)
                                        }
                                    }
                                    else -> {
                                        if (showHeader) {
                                            Text(
                                                "CLK // 2×2",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp,
                                                color = lineColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                            )
                                        }
                                        if (clockDigitsBitmap != null) {
                                            Image(
                                                bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                contentDescription = timeText,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                            )
                                        } else {
                                            Text(
                                                timeText,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 34.sp,
                                                color = inkColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "$fullDayText • $dateText",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            color = mutedColor,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        WidgetSize.S4X1 -> {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when (mode) {
                                    WidgetType.WEATHER -> {
                                        if (customWeatherBmp != null) {
                                            Image(
                                                bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                contentDescription = stringResource(R.string.cd_weather_icon),
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        } else {
                                            Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(28.dp))
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        if (weatherTempBitmap != null) {
                                            Image(
                                                bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                contentDescription = wTemp,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.width(56.dp).height(28.dp),
                                            )
                                        } else {
                                            Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = inkColor)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(wCity, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = inkColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("$wCond • OPEN-METEO", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = lineColor, modifier = Modifier.size(18.dp))
                                    }
                                    WidgetType.SYSTEM -> {
                                        Text(batLabel, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = inkColor)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 12, modifier = Modifier.fillMaxWidth())
                                            Spacer(Modifier.height(4.dp))
                                            Text("$ramLabel • $romLabel", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(if (isWifi) Icons.Rounded.Wifi else Icons.Rounded.WifiOff, contentDescription = null, tint = if (isWifi) okColor else mutedColor, modifier = Modifier.size(16.dp))
                                            Text(wifiLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = if (isWifi) okColor else lineColor)
                                        }
                                    }
                                    else -> {
                                        if (clockDigitsBitmap != null) {
                                            Image(
                                                bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                contentDescription = timeText,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.width(104.dp).height(34.dp),
                                            )
                                        } else {
                                            Text(timeText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = inkColor)
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(fullDayText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = lineColor, maxLines = 1)
                                            Text(dateText, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = mutedColor, maxLines = 1)
                                        }
                                        if (showHeader) {
                                            Text("4×1", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor)
                                        }
                                    }
                                }
                            }
                        }

                        WidgetSize.S4X2, WidgetSize.S4X3 -> {
                            val isTall = config.size == WidgetSize.S4X3
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = if (mode == WidgetType.CLOCK) Arrangement.Center else Arrangement.SpaceBetween,
                                horizontalAlignment = if (mode == WidgetType.CLOCK) Alignment.CenterHorizontally else Alignment.Start,
                            ) {
                                when (mode) {
                                    WidgetType.COMBO -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            if (showHeader) {
                                                Text(
                                                    if (isTall) "BLUEPRINT COMMAND // 4×3" else "BP-4×2 // LIVE TELEMETRY",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    color = lineColor,
                                                )
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = lineColor, modifier = Modifier.size(16.dp))
                                        }

                                        if (isTall) {
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                if (clockDigitsBitmap != null) {
                                                    Image(
                                                        bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                        contentDescription = timeText,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.width(176.dp).height(52.dp),
                                                    )
                                                } else {
                                                    Text(timeText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 44.sp, color = inkColor)
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(Modifier.padding(bottom = 6.dp)) {
                                                    Text(dayText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = lineColor)
                                                    Text(shortDateText, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = mutedColor)
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (customWeatherBmp != null) {
                                                    Image(
                                                        bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                        contentDescription = stringResource(R.string.cd_weather_icon),
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.size(30.dp),
                                                    )
                                                } else {
                                                    Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(30.dp))
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                if (weatherTempBitmap != null) {
                                                    Image(
                                                        bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                        contentDescription = wTemp,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.width(68.dp).height(34.dp),
                                                    )
                                                } else {
                                                    Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = inkColor)
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column {
                                                    Text(wCity, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = inkColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(wCond, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor)
                                                    Text(wMeta, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = mutedColor)
                                                }
                                            }
                                            Column {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("BATTERY $batLabel", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = inkColor)
                                                    Text("$wifiLabel • $ramLabel", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (isWifi) okColor else lineColor)
                                                }
                                                Spacer(Modifier.height(5.dp))
                                                BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 16, modifier = Modifier.fillMaxWidth())
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column {
                                                    if (clockDigitsBitmap != null) {
                                                        Image(
                                                            bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                            contentDescription = timeText,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.width(148.dp).height(44.dp),
                                                        )
                                                    } else {
                                                        Text(timeText, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 36.sp, color = inkColor)
                                                    }
                                                    Text("$dayText • $shortDateText", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = mutedColor)
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (customWeatherBmp != null) {
                                                            Image(
                                                                bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                                contentDescription = stringResource(R.string.cd_weather_icon),
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                        } else {
                                                            Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(22.dp))
                                                        }
                                                        Spacer(Modifier.width(6.dp))
                                                        if (weatherTempBitmap != null) {
                                                            Image(
                                                                bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                                contentDescription = wTemp,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.width(56.dp).height(28.dp),
                                                            )
                                                        } else {
                                                            Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = inkColor)
                                                        }
                                                    }
                                                    Text(wCity, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(wCond, fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = mutedColor)
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("BAT $batLabel", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = inkColor)
                                                Spacer(Modifier.width(8.dp))
                                                BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 12, modifier = Modifier.weight(1f))
                                                Spacer(Modifier.width(8.dp))
                                                Text("$wifiLabel • ${ramLabel.take(8)}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (isWifi) okColor else lineColor)
                                            }
                                        }
                                    }
                                    WidgetType.CLOCK -> {
                                        if (showHeader) {
                                            Text(
                                                "CHRONO // ${config.size.label}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = lineColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                            )
                                        }
                                        if (clockDigitsBitmap != null) {
                                            Image(
                                                bitmap = remember(clockDigitsBitmap) { clockDigitsBitmap.asImageBitmap() },
                                                contentDescription = timeText,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxWidth().height(if (isTall) 68.dp else 56.dp),
                                            )
                                        } else {
                                            Text(
                                                timeText,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = if (isTall) 54.sp else 46.sp,
                                                color = inkColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "$fullDayText • $dateText",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = mutedColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    WidgetType.WEATHER -> {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            if (showHeader) {
                                                Text(
                                                    if (isTall) "METEO // 4×3 LIVE" else "METEO // OPEN-METEO",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.sp,
                                                    color = lineColor,
                                                    modifier = Modifier.align(Alignment.TopStart),
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = lineColor,
                                                modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
                                            )
                                            if (isTall) {
                                                Column(
                                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (customWeatherBmp != null) {
                                                            Image(
                                                                bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                                contentDescription = stringResource(R.string.cd_weather_icon),
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.size(48.dp),
                                                            )
                                                        } else {
                                                            Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(48.dp))
                                                        }
                                                        Spacer(Modifier.width(12.dp))
                                                        if (weatherTempBitmap != null) {
                                                            Image(
                                                                bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                                contentDescription = wTemp,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.width(104.dp).height(52.dp),
                                                            )
                                                        } else {
                                                            Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, color = inkColor)
                                                        }
                                                    }
                                                    Spacer(Modifier.height(8.dp))
                                                    Text(wCond, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = lineColor, textAlign = TextAlign.Center)
                                                    Text(wCity, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = mutedColor, textAlign = TextAlign.Center)
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(wMeta, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor, textAlign = TextAlign.Center)
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (customWeatherBmp != null) {
                                                        Image(
                                                            bitmap = remember(customWeatherBmp) { customWeatherBmp.asImageBitmap() },
                                                            contentDescription = stringResource(R.string.cd_weather_icon),
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.size(40.dp),
                                                        )
                                                    } else {
                                                        Icon(painterResource(wIcon), contentDescription = null, tint = lineColor, modifier = Modifier.size(40.dp))
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    if (weatherTempBitmap != null) {
                                                        Image(
                                                            bitmap = remember(weatherTempBitmap) { weatherTempBitmap.asImageBitmap() },
                                                            contentDescription = wTemp,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.width(88.dp).height(44.dp),
                                                        )
                                                    } else {
                                                        Text(wTemp, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 38.sp, color = inkColor)
                                                    }
                                                    Spacer(Modifier.width(14.dp))
                                                    Column {
                                                        Text(wCity, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = inkColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(wCond, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = lineColor)
                                                        Text(wMeta, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    WidgetType.SYSTEM -> {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            if (showHeader) {
                                                Text("SYSTEM TELEMETRY // ${config.size.label}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = lineColor)
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            Text("WIFI: ${if (isWifi) "ONLINE" else wifiLabel}", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = if (isWifi) okColor else lineColor)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(batLabel, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = inkColor)
                                            Spacer(Modifier.width(14.dp))
                                            Column(Modifier.weight(1f)) {
                                                BlueprintSegmentedBar(batPct, if (batCharging) okColor else inkColor, lineColor, segments = 14, modifier = Modifier.fillMaxWidth())
                                                Spacer(Modifier.height(6.dp))
                                                Text("$ramLabel  •  $romLabel", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = mutedColor)
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
