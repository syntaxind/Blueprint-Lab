package com.example.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.DrawableRes
import com.example.data.WidgetSize
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AssetSlot(
    val key: String,
    val label: String,
    val group: String,
    val isImported: Boolean,
    val isBundled: Boolean,
) {
    val isPresent: Boolean get() = isImported || isBundled
}

data class AssetPackStatus(
    val digitPngCount: Int,
    val weatherPngCount: Int,
    val framePngCount: Int,
    val importedCount: Int = 0,
    val slots: List<AssetSlot> = emptyList(),
) {
    val totalFound: Int get() = digitPngCount + weatherPngCount + framePngCount
    val hasCompleteClockDigits: Boolean get() = digitPngCount == 11
    val expectedTotal: Int get() = 22
}

/**
 * Dual-source MAML/MTZ PNG asset loader & in-app phone importer.
 *
 * Lookup priority:
 * 1. User-imported PNG in app-private storage (`filesDir/maml_assets/<key>.png`) — zero rebuild needed!
 * 2. Bundled resource in `app/src/main/res/drawable-nodpi/<key>.png`
 * 3. Safe fallback to Blueprint Lab's crisp vector wireframe drawables and live `TextClock`.
 */
object BlueprintAssetPack {

    private const val DIR_NAME = "maml_assets"

    val digitKeys: List<String> = (0..9).map { "digit_$it" } + "digit_colon"
    val weatherKeys: List<String> = listOf("wth_sun", "wth_moon", "wth_cloud", "wth_rain", "wth_snow", "wth_storm")
    val frameKeys: List<String> = listOf("frame_1x1", "frame_2x2", "frame_4x1", "frame_4x2", "frame_4x3")
    private val allKeys: List<String> = digitKeys + weatherKeys + frameKeys

    private fun assetsDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun importedFileFor(context: Context, key: String): File =
        File(assetsDir(context), "$key.png")

    @SuppressLint("DiscouragedApi")
    private fun findDrawableId(context: Context, name: String): Int {
        return context.resources.getIdentifier(name, "drawable", context.packageName)
    }

    private fun hasImported(context: Context, key: String): Boolean {
        val f = importedFileFor(context, key)
        return f.exists() && f.length() > 0L
    }

    private fun hasBundled(context: Context, key: String): Boolean =
        when (key) {
            "frame_4x1" -> findDrawableId(context, "frame_4x1") != 0 || findDrawableId(context, "frame_1x4") != 0
            "frame_4x2" -> findDrawableId(context, "frame_4x2") != 0 || findDrawableId(context, "frame_2x4") != 0
            "frame_4x3" -> findDrawableId(context, "frame_4x3") != 0 || findDrawableId(context, "frame_3x4") != 0
            else -> findDrawableId(context, key) != 0
        }

    fun inspect(context: Context): AssetPackStatus {
        val slots = buildList {
            digitKeys.forEach { key ->
                val short = if (key == "digit_colon") ":" else key.removePrefix("digit_")
                add(AssetSlot(key, short, "DIGITS", hasImported(context, key), hasBundled(context, key)))
            }
            weatherKeys.forEach { key ->
                val short = key.removePrefix("wth_").uppercase(Locale.US)
                add(AssetSlot(key, short, "WEATHER", hasImported(context, key), hasBundled(context, key)))
            }
            frameKeys.forEach { key ->
                val short = key.removePrefix("frame_").replace("x", "×")
                add(AssetSlot(key, short, "FRAMES", hasImported(context, key), hasBundled(context, key)))
            }
        }
        return AssetPackStatus(
            digitPngCount = slots.count { it.group == "DIGITS" && it.isPresent },
            weatherPngCount = slots.count { it.group == "WEATHER" && it.isPresent },
            framePngCount = slots.count { it.group == "FRAMES" && it.isPresent },
            importedCount = slots.count { it.isImported },
            slots = slots,
        )
    }

    /**
     * Batch-imports multiple picked URIs by auto-matching filenames (case-insensitive)
     * including aliases like `frame_2x4.png` -> `frame_4x2`, `time_0.png` -> `digit_0`, etc.
     * Returns Pair(importedCount, unmatchedFileNames).
     */
    fun importMultiple(context: Context, uris: List<Uri>): Pair<Int, List<String>> {
        var count = 0
        val unmatched = mutableListOf<String>()
        for (uri in uris) {
            val displayName = resolveDisplayName(context, uri)
            val matchedKey = matchKeyFromFilename(displayName)
            if (matchedKey != null && copyUriToKey(context, uri, matchedKey)) {
                count++
            } else {
                unmatched.add(displayName.ifBlank { "unknown.png" })
            }
        }
        return count to unmatched
    }

    /**
     * Imports any single picked image directly into the specified slot key (no renaming needed!).
     */
    fun importSingle(context: Context, slotKey: String, uri: Uri): Boolean {
        if (slotKey !in allKeys) return false
        return copyUriToKey(context, uri, slotKey)
    }

    fun deleteImported(context: Context, slotKey: String) {
        val f = importedFileFor(context, slotKey)
        if (f.exists()) f.delete()
    }

    fun clearAllImported(context: Context) {
        assetsDir(context).listFiles()?.forEach { it.delete() }
    }

    private fun copyUriToKey(context: Context, uri: Uri, key: String): Boolean {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return false
            // Clamp extreme dimensions so RemoteViews Binder IPC stays fast and crash-free
            val maxSide = if (key.startsWith("frame_")) 960 else 320
            val scaled = scaleDownIfNeeded(decoded, maxSide)
            val outFile = importedFileFor(context, key)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxSide: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxSide) return src
        val ratio = maxSide.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                }.orEmpty().ifBlank { uri.lastPathSegment.orEmpty() }
        } catch (_: Exception) {
            uri.lastPathSegment.orEmpty()
        }
    }

    private fun matchKeyFromFilename(rawName: String): String? {
        val base = rawName.substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.US).trim()
        if (base in allKeys) return base
        return when (base) {
            "frame_1x4" -> "frame_4x1"
            "frame_2x4", "bg_2x4", "bg_4x2", "clock_bg" -> "frame_4x2"
            "frame_3x4", "bg_3x4", "bg_4x3" -> "frame_4x3"
            "bg_2x2" -> "frame_2x2"
            "bg_1x1" -> "frame_1x1"
            "colon", "dot", "dots", "time_dot", "time_colon", "digit_dot" -> "digit_colon"
            "sun", "clear", "weather_sun" -> "wth_sun"
            "moon", "night", "weather_moon" -> "wth_moon"
            "cloud", "cloudy", "overcast", "weather_cloud" -> "wth_cloud"
            "rain", "drizzle", "weather_rain" -> "wth_rain"
            "snow", "weather_snow" -> "wth_snow"
            "storm", "thunder", "weather_storm" -> "wth_storm"
            else -> {
                // Support `time_0.png` .. `time_9.png` or single digit `0.png` .. `9.png`
                val numMatch = Regex("^(?:time_|num_|d_|clock_)?([0-9])$").matchEntire(base)
                numMatch?.groupValues?.getOrNull(1)?.let { "digit_$it" }
            }
        }
    }

    private fun decodeKey(context: Context, key: String): Bitmap? {
        val file = importedFileFor(context, key)
        if (file.exists() && file.length() > 0L) {
            return try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (_: Exception) {
                null
            }
        }
        val resId = findDrawableId(context, key)
        if (resId != 0) {
            return try {
                BitmapFactory.decodeResource(context.resources, resId)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun frameCandidatesFor(size: WidgetSize): List<String> = when (size) {
        WidgetSize.S1X1 -> listOf("frame_1x1")
        WidgetSize.S2X2 -> listOf("frame_2x2")
        WidgetSize.S4X1 -> listOf("frame_4x1", "frame_1x4")
        WidgetSize.S4X2 -> listOf("frame_4x2", "frame_2x4")
        WidgetSize.S4X3 -> listOf("frame_4x3", "frame_3x4")
    }

    /**
     * Fast check (no bitmap decode) whether an imported or bundled custom `frame_*.png` exists.
     */
    fun hasFrameFor(context: Context, size: WidgetSize): Boolean =
        frameCandidatesFor(size).any { hasImported(context, it) || findDrawableId(context, it) != 0 }

    /**
     * Consistent inner safe fractions for keeping digits, date, and weather centered away from frame borders:
     * - 1×1: 16% padding on all 4 sides
     * - 2×2 / 4×1 / 4×2 / 4×3: 12% left/right, 16% top/bottom padding
     */
    fun innerSafePaddingFractions(size: WidgetSize): Pair<Float, Float> =
        if (size == WidgetSize.S1X1) 0.16f to 0.16f else 0.12f to 0.16f

    fun innerSafeRect(widthPx: Int, heightPx: Int, size: WidgetSize): android.graphics.RectF {
        val (padXFrac, padYFrac) = innerSafePaddingFractions(size)
        val padX = widthPx * padXFrac
        val padY = heightPx * padYFrac
        return android.graphics.RectF(padX, padY, widthPx - padX, heightPx - padY)
    }

    fun loadFrameBitmap(context: Context, size: WidgetSize): Bitmap? {
        for (name in frameCandidatesFor(size)) {
            decodeKey(context, name)?.let { return it }
        }
        return null
    }

    /**
     * Loads a custom/imported weather icon as Bitmap if present (phone import > bundled nodpi).
     */
    fun loadWeatherBitmap(context: Context, weatherCode: Int, isDay: Boolean): Bitmap? {
        val key = weatherKeyFor(weatherCode, isDay)
        return decodeKey(context, key)
    }

    private fun weatherKeyFor(weatherCode: Int, isDay: Boolean): String = when (weatherCode) {
        0, 1 -> if (isDay) "wth_sun" else "wth_moon"
        2, 3, 45, 48 -> "wth_cloud"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "wth_rain"
        71, 73, 75, 77, 85, 86 -> "wth_snow"
        95, 96, 99 -> "wth_storm"
        else -> if (isDay) "wth_sun" else "wth_moon"
    }

    /**
     * Unified imported-PNG digit renderer used by ALL sizes (`1×1`, `2×2`, `4×1`, `4×2`, `4×3`):
     * - For `1×1`: renders stacked `HH` (top row) and `MM` (bottom row) scaled cleanly inside
     *   the 16% padded inner safe rect so digits never touch frame corners.
     * - For `2×2` / `4×1` / `4×2` / `4×3`: renders horizontal `HH:mm` centered horizontally.
     * Returns null if any required digit PNG is missing so caller cleanly falls back to live `TextClock`.
     */
    fun renderClockDigitsBitmap(
        context: Context,
        size: WidgetSize = WidgetSize.S4X2,
        timeText: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
        targetHeightPx: Int = 96,
    ): Bitmap? {
        return if (size == WidgetSize.S1X1) {
            renderStackedClockDigitsBitmap(context, timeText)
        } else {
            renderHorizontalClockDigitsBitmap(context, timeText, targetHeightPx)
        }
    }

    private fun renderStackedClockDigitsBitmap(
        context: Context,
        timeText: String,
        canvasSizePx: Int = 224,
    ): Bitmap? {
        val clean = timeText.replace(":", "")
        if (clean.length < 4) return null
        val hourBitmaps = clean.substring(0, 2).map { ch ->
            if (ch !in '0'..'9') return null
            decodeKey(context, "digit_$ch") ?: return null
        }
        val minBitmaps = clean.substring(2, 4).map { ch ->
            if (ch !in '0'..'9') return null
            decodeKey(context, "digit_$ch") ?: return null
        }

        val out = Bitmap.createBitmap(canvasSizePx, canvasSizePx, Bitmap.Config.ARGB_8888)
        out.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Exact 16% padding on all 4 sides so digits stay safely inside the 1x1 frame corners
        val safe = innerSafeRect(canvasSizePx, canvasSizePx, WidgetSize.S1X1)
        val rowGap = safe.height() * 0.08f
        val maxRowH = (safe.height() - rowGap) / 2f
        val colGapRatio = 0.10f

        fun drawDigitRow(bitmaps: List<Bitmap>, rowCenterY: Float) {
            // Compute total aspect width if height == maxRowH, then scale uniformly to fit safe.width()
            val naturalWidthsAtMaxH = bitmaps.map { bmp ->
                val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                maxRowH * aspect
            }
            val naturalGap = maxRowH * colGapRatio
            val naturalRowW = naturalWidthsAtMaxH.sum() + naturalGap * (bitmaps.size - 1)
            val fitScale = minOf(1f, safe.width() / naturalRowW.coerceAtLeast(1f))

            val drawH = maxRowH * fitScale
            val drawGap = naturalGap * fitScale
            val drawWidths = naturalWidthsAtMaxH.map { it * fitScale }
            val totalRowW = drawWidths.sum() + drawGap * (bitmaps.size - 1)

            var x = canvasSizePx / 2f - totalRowW / 2f
            val top = rowCenterY - drawH / 2f
            bitmaps.forEachIndexed { idx, bmp ->
                val w = drawWidths[idx]
                val dst = android.graphics.RectF(x, top, x + w, top + drawH)
                canvas.drawBitmap(bmp, null, dst, paint)
                x += w + drawGap
            }
        }

        val topRowCenterY = safe.top + maxRowH / 2f
        val bottomRowCenterY = safe.bottom - maxRowH / 2f
        drawDigitRow(hourBitmaps, topRowCenterY)
        drawDigitRow(minBitmaps, bottomRowCenterY)
        return out
    }

    private fun renderHorizontalClockDigitsBitmap(
        context: Context,
        timeText: String,
        targetHeightPx: Int,
    ): Bitmap? {
        val digitBitmaps = mutableListOf<Bitmap>()
        for (ch in timeText) {
            val resName = if (ch == ':') "digit_colon" else if (ch in '0'..'9') "digit_$ch" else continue
            val bmp = decodeKey(context, resName) ?: return null
            digitBitmaps.add(bmp)
        }
        if (digitBitmaps.isEmpty()) return null

        val gap = (targetHeightPx * 0.06f).toInt().coerceAtLeast(2)
        val scaledWidths = digitBitmaps.map { bmp ->
            val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            (targetHeightPx * ratio).toInt().coerceAtLeast(10)
        }
        val totalWidth = scaledWidths.sum() + gap * (digitBitmaps.size - 1)
        val out = Bitmap.createBitmap(totalWidth.coerceAtLeast(1), targetHeightPx, Bitmap.Config.ARGB_8888)
        out.eraseColor(Color.TRANSPARENT)

        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        var x = 0
        digitBitmaps.forEachIndexed { idx, bmp ->
            val w = scaledWidths[idx]
            val dst = Rect(x, 0, x + w, targetHeightPx)
            canvas.drawBitmap(bmp, null, dst, paint)
            x += w + gap
        }
        return out
    }

    /**
     * Renders a mathematically centered date line (e.g. `RABU • 23 DES 2026`) using
     * `Paint.Align.CENTER` at exact `canvas.width / 2f` so it never drifts off-center.
     */
    fun renderCenteredDateBitmap(
        dateText: String,
        textColor: Int,
        widthPx: Int = 520,
        heightPx: Int = 44,
        textSizePx: Float = 24f,
    ): Bitmap {
        val out = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        out.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
            this.textSize = textSizePx
            isSubpixelText = true
            letterSpacing = 0.08f
        }

        // Auto-shrink slightly if a localized day name is unusually long
        val maxTextW = widthPx * 0.94f
        val measured = paint.measureText(dateText)
        if (measured > maxTextW && measured > 0f) {
            paint.textSize = textSizePx * (maxTextW / measured)
        }

        val fm = paint.fontMetrics
        val centerY = heightPx / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(dateText, widthPx / 2f, centerY, paint)
        return out
    }

    /**
     * Renders weather temperature (e.g. `29°` or `-4°`) using the exact same imported hollow
     * digit PNGs (`digit_0.png`..`digit_9.png`) plus a matching hollow wireframe degree ring
     * (and hollow minus bar for negative values). Returns null if any digit PNG is missing.
     */
    fun renderTemperatureDigitsBitmap(
        context: Context,
        tempText: String,
        strokeColor: Int,
        targetHeightPx: Int = 88,
    ): Bitmap? {
        data class Glyph(
            val kind: Char,
            val bmp: Bitmap? = null,
            val widthPx: Int = 0,
        )

        val wireStroke = (targetHeightPx * 0.036f).coerceAtLeast(1.6f)
        val degreeRadius = (targetHeightPx * 0.068f).coerceAtLeast(3f)

        val glyphs = mutableListOf<Glyph>()
        var hasDigit = false
        for (ch in tempText) {
            when {
                ch in '0'..'9' -> {
                    val bmp = decodeKey(context, "digit_$ch") ?: return null
                    val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                    val w = (targetHeightPx * ratio).toInt().coerceAtLeast(12)
                    glyphs.add(Glyph('d', bmp, w))
                    hasDigit = true
                }
                ch == '-' -> {
                    val w = (targetHeightPx * 0.30f).toInt().coerceAtLeast(10)
                    glyphs.add(Glyph('-', null, w))
                }
                ch == '°' -> {
                    val w = (degreeRadius * 2f + wireStroke * 2f + 1f).toInt().coerceAtLeast(8)
                    glyphs.add(Glyph('°', null, w))
                }
            }
        }
        if (!hasDigit || glyphs.isEmpty()) return null

        val digitGap = (targetHeightPx * 0.06f).toInt().coerceAtLeast(2)
        val degreeGap = (targetHeightPx * 0.015f).toInt().coerceAtLeast(1)
        val gaps = glyphs.indices.map { idx ->
            when {
                idx >= glyphs.lastIndex -> 0
                glyphs[idx + 1].kind == '°' -> degreeGap
                else -> digitGap
            }
        }
        val totalWidth = glyphs.sumOf { it.widthPx } + gaps.sum()
        val out = Bitmap.createBitmap(totalWidth.coerceAtLeast(1), targetHeightPx, Bitmap.Config.ARGB_8888)
        out.eraseColor(Color.TRANSPARENT)

        val canvas = Canvas(out)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, Color.red(strokeColor), Color.green(strokeColor), Color.blue(strokeColor))
            style = Paint.Style.STROKE
            strokeWidth = wireStroke
        }

        var x = 0
        glyphs.forEachIndexed { idx, glyph ->
            when (glyph.kind) {
                'd' -> {
                    val bmp = glyph.bmp!!
                    canvas.drawBitmap(bmp, null, Rect(x, 0, x + glyph.widthPx, targetHeightPx), bmpPaint)
                }
                '-' -> {
                    val barH = (targetHeightPx * 0.10f).coerceAtLeast(3.5f)
                    val top = targetHeightPx / 2f - barH / 2f
                    val rect = android.graphics.RectF(
                        x + wireStroke,
                        top,
                        x + glyph.widthPx - wireStroke,
                        top + barH,
                    )
                    canvas.drawRoundRect(rect, barH / 2f, barH / 2f, wirePaint)
                }
                '°' -> {
                    val cx = x + degreeRadius + wireStroke
                    val cy = degreeRadius + wireStroke + (targetHeightPx * 0.055f)
                    canvas.drawCircle(cx, cy, degreeRadius, wirePaint)
                }
            }
            x += glyph.widthPx + gaps[idx]
        }
        return out
    }

    @DrawableRes
    fun fallbackWeatherIcon(@DrawableRes fallbackRes: Int): Int = fallbackRes
}
