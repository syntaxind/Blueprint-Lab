package com.example.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.annotation.DrawableRes
import com.example.R
import com.example.data.WidgetSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AssetPackStatus(
    val digitPngCount: Int,
    val weatherPngCount: Int,
    val framePngCount: Int,
) {
    val totalFound: Int get() = digitPngCount + weatherPngCount + framePngCount
    val hasCompleteClockDigits: Boolean get() = digitPngCount == 11
    val expectedTotal: Int get() = 22
}

/**
 * Import hook for user-supplied MAML/MTZ PNG assets placed into `app/src/main/res/drawable-nodpi/`.
 *
 * Naming convention:
 * - Clock digits: `digit_0.png` .. `digit_9.png`, `digit_colon.png`
 * - Weather icons: `wth_sun.png`, `wth_moon.png`, `wth_cloud.png`, `wth_rain.png`, `wth_snow.png`, `wth_storm.png`
 * - Optional full frame PNGs: `frame_1x1.png`, `frame_2x2.png`, `frame_4x1.png`, `frame_4x2.png` (or `frame_2x4.png`), `frame_4x3.png` (or `frame_3x4.png`)
 *
 * Safely falls back to native vector drawables and CAD Canvas rendering whenever PNGs are missing.
 */
object BlueprintAssetPack {

    private val weatherKeys = listOf("wth_sun", "wth_moon", "wth_cloud", "wth_rain", "wth_snow", "wth_storm")
    private val digitKeys = (0..9).map { "digit_$it" } + "digit_colon"

    @SuppressLint("DiscouragedApi")
    private fun findDrawableId(context: Context, name: String): Int {
        return context.resources.getIdentifier(name, "drawable", context.packageName)
    }

    fun inspect(context: Context): AssetPackStatus {
        val digits = digitKeys.count { findDrawableId(context, it) != 0 }
        val weather = weatherKeys.count { findDrawableId(context, it) != 0 }
        val frames = listOf(
            findDrawableId(context, "frame_1x1") != 0,
            findDrawableId(context, "frame_2x2") != 0,
            findDrawableId(context, "frame_4x1") != 0,
            findDrawableId(context, "frame_4x2") != 0 || findDrawableId(context, "frame_2x4") != 0,
            findDrawableId(context, "frame_4x3") != 0 || findDrawableId(context, "frame_3x4") != 0,
        ).count { it }
        return AssetPackStatus(digits, weather, frames)
    }

    /**
     * Resolves a custom PNG frame from `res/drawable-nodpi/` if supplied for this widget size.
     */
    fun loadFrameBitmap(context: Context, size: WidgetSize): Bitmap? {
        val candidates = when (size) {
            WidgetSize.S1X1 -> listOf("frame_1x1")
            WidgetSize.S2X2 -> listOf("frame_2x2")
            WidgetSize.S4X1 -> listOf("frame_4x1", "frame_1x4")
            WidgetSize.S4X2 -> listOf("frame_4x2", "frame_2x4")
            WidgetSize.S4X3 -> listOf("frame_4x3", "frame_3x4")
        }
        for (name in candidates) {
            val resId = findDrawableId(context, name)
            if (resId != 0) {
                return try {
                    BitmapFactory.decodeResource(context.resources, resId)
                } catch (_: Exception) {
                    null
                }
            }
        }
        return null
    }

    /**
     * Returns custom weather PNG resource ID from `res/drawable-nodpi/` when present,
     * otherwise falls back to crisp vector wireframe drawable.
     */
    @DrawableRes
    fun resolveWeatherIcon(context: Context, weatherCode: Int, isDay: Boolean, @DrawableRes fallbackRes: Int): Pair<Int, Boolean> {
        val key = when (weatherCode) {
            0, 1 -> if (isDay) "wth_sun" else "wth_moon"
            2, 3, 45, 48 -> "wth_cloud"
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "wth_rain"
            71, 73, 75, 77, 85, 86 -> "wth_snow"
            95, 96, 99 -> "wth_storm"
            else -> if (isDay) "wth_sun" else "wth_moon"
        }
        val customId = findDrawableId(context, key)
        return if (customId != 0) {
            customId to true
        } else {
            fallbackRes to false
        }
    }

    /**
     * Composites a crisp transparent `HH:mm` bitmap from `digit_0`..`digit_9` + `digit_colon` PNGs.
     * Returns null if any required digit PNG is missing so caller cleanly falls back to live `TextClock`.
     */
    fun renderClockDigitsBitmap(
        context: Context,
        timeText: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
        targetHeightPx: Int = 96,
    ): Bitmap? {
        val digitBitmaps = mutableListOf<Bitmap>()
        for (ch in timeText) {
            val resName = if (ch == ':') "digit_colon" else if (ch in '0'..'9') "digit_$ch" else continue
            val resId = findDrawableId(context, resName)
            if (resId == 0) return null
            val bmp = try {
                BitmapFactory.decodeResource(context.resources, resId)
            } catch (_: Exception) {
                null
            } ?: return null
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
     * Quick check if complete 11-asset digit set exists.
     */
    fun hasCompleteClockDigits(context: Context): Boolean =
        digitKeys.all { findDrawableId(context, it) != 0 }
}
