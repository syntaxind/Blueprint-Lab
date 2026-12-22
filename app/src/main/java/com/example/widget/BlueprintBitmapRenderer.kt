package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.data.WidgetConfig
import com.example.data.WidgetType

/**
 * Generates lightweight, binder-safe Blueprint CAD background bitmaps and segmented
 * battery gauges for RemoteViews. Ensures corner radius, border thickness, grid opacity,
 * and corner '+' ticks look identical on the home screen and inside the Compose editor.
 */
object BlueprintBitmapRenderer {

    fun renderBackground(config: WidgetConfig): Bitmap {
        val scale = 2.0f // 2px per dp: crisp on HiDPI yet small for RemoteViews Binder IPC
        val widthPx = (config.size.minWidthDp * scale).toInt().coerceIn(112, 620)
        val heightPx = (config.size.minHeightDp * scale).toInt().coerceIn(112, 460)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val theme = config.theme
        val strokePx = (config.borderThicknessDp * scale).coerceIn(1f, 8f)
        val inset = strokePx / 2f + 1.5f
        val radiusPx = (config.cornerRadiusDp * scale).coerceIn(4f, minOf(widthPx, heightPx) / 2.2f)
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)

        // Clipped surface fill + technical drafting grid
        val clipPath = android.graphics.Path().apply {
            addRoundRect(rect, radiusPx, radiusPx, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.backgroundColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgPaint)

        // Technical drafting grid lines
        if (config.gridOpacity > 0.005f) {
            val gridAlpha = (config.gridOpacity * 255f).toInt().coerceIn(0, 140)
            val gridColor = Color.argb(
                gridAlpha,
                Color.red(theme.gridBaseColor),
                Color.green(theme.gridBaseColor),
                Color.blue(theme.gridBaseColor),
            )
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gridColor
                strokeWidth = 1f
                style = Paint.Style.STROKE
            }
            val step = 20f * (scale / 2f)
            var x = step
            while (x < widthPx) {
                canvas.drawLine(x, 0f, x, heightPx.toFloat(), gridPaint)
                x += step
            }
            var y = step
            while (y < heightPx) {
                canvas.drawLine(0f, y, widthPx.toFloat(), y, gridPaint)
                y += step
            }

            // Slightly stronger major crosshair rule every 4th step
            val majorAlpha = (gridAlpha * 1.45f).toInt().coerceIn(0, 180)
            gridPaint.color = Color.argb(
                majorAlpha,
                Color.red(theme.gridBaseColor),
                Color.green(theme.gridBaseColor),
                Color.blue(theme.gridBaseColor),
            )
            gridPaint.strokeWidth = 1.25f
            val majorStep = step * 4f
            x = majorStep
            while (x < widthPx) {
                canvas.drawLine(x, 0f, x, heightPx.toFloat(), gridPaint)
                x += majorStep
            }
            y = majorStep
            while (y < heightPx) {
                canvas.drawLine(0f, y, widthPx.toFloat(), y, gridPaint)
                y += majorStep
            }
        }

        // Subtle inner section divider for Combo widgets
        if (config.effectiveType() == WidgetType.COMBO) {
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    95,
                    Color.red(theme.lineColor),
                    Color.green(theme.lineColor),
                    Color.blue(theme.lineColor),
                )
                strokeWidth = 1.2f
            }
            val bottomRuleY = heightPx * 0.78f
            canvas.drawLine(18f, bottomRuleY, widthPx - 18f, bottomRuleY, dividerPaint)
            if (config.size.cellsY == 3) {
                val midRuleY = heightPx * 0.44f
                canvas.drawLine(18f, midRuleY, widthPx - 18f, midRuleY, dividerPaint)
            }
        }

        // Subtle corner '+' registration ticks
        if (config.showCornerTicks) {
            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    215,
                    Color.red(theme.lineColor),
                    Color.green(theme.lineColor),
                    Color.blue(theme.lineColor),
                )
                strokeWidth = 2f
                strokeCap = Paint.Cap.ROUND
            }
            val margin = maxOf(14f, radiusPx * 0.52f)
            val arm = 6f
            val corners = listOf(
                margin to margin,
                widthPx - margin to margin,
                margin to heightPx - margin,
                widthPx - margin to heightPx - margin,
            )
            corners.forEach { (cx, cy) ->
                canvas.drawLine(cx - arm, cy, cx + arm, cy, tickPaint)
                canvas.drawLine(cx, cy - arm, cx, cy + arm, tickPaint)
            }
        }

        canvas.restore()

        // Crisp outer wireframe border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.lineColor
            strokeWidth = strokePx
            style = Paint.Style.STROKE
        }
        canvas.drawRoundRect(rect, radiusPx, radiusPx, borderPaint)

        return bitmap
    }

    fun renderSegmentedBar(
        percent: Int,
        activeColor: Int,
        trackColor: Int,
        segments: Int = 12,
    ): Bitmap {
        val widthPx = 260
        val heightPx = 18
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val gap = 4f
        val segWidth = (widthPx - gap * (segments - 1)) / segments
        val filledCount = ((percent.coerceIn(0, 100) / 100f) * segments).toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = trackColor
        }

        for (i in 0 until segments) {
            val left = i * (segWidth + gap)
            val rect = RectF(left, 2f, left + segWidth, heightPx - 2f)
            if (i < filledCount || (percent > 0 && i == 0)) {
                paint.color = activeColor
                canvas.drawRoundRect(rect, 2f, 2f, paint)
            } else {
                paint.color = Color.argb(
                    45,
                    Color.red(trackColor),
                    Color.green(trackColor),
                    Color.blue(trackColor),
                )
                canvas.drawRoundRect(rect, 2f, 2f, paint)
                canvas.drawRoundRect(rect, 2f, 2f, strokePaint)
            }
        }
        return bitmap
    }
}
