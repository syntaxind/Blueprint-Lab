package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import com.example.data.FrameStyle
import com.example.data.WidgetConfig
import com.example.data.WidgetSize
import com.example.data.WidgetType

/**
 * Renders transparent-ready, architectural CAD blueprint frames onto Bitmap Canvas for RemoteViews.
 * Supports:
 * - Full alpha transparency (Background Opacity 0%–100%, default 0% transparent)
 * - MAML CAD Bracket frame (sharp inner box, bold L-brackets, outer dimension arrows,
 *   bottom ruler tick marks, and offset '+' registration crosshairs inside HyperOS safe margins)
 * - Minimal Wireframe and Rounded Box styles
 * - Custom PNG frame override hook from `res/drawable-nodpi/`
 */
object BlueprintBitmapRenderer {

    fun renderBackground(context: Context, config: WidgetConfig): Bitmap {
        val scale = 2.0f // Crisp 2px/dp while staying well under Binder IPC limits
        val widthPx = (config.size.minWidthDp * scale).toInt().coerceIn(112, 620)
        val heightPx = (config.size.minHeightDp * scale).toInt().coerceIn(112, 460)

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bitmap)

        val customFrame = BlueprintAssetPack.loadFrameBitmap(context, config.size)
        val theme = config.theme
        val bgAlpha = (config.backgroundOpacity.coerceIn(0f, 1f) * 255f).toInt()

        val outerSafe = when (config.frameStyle) {
            FrameStyle.MAML_CAD_BRACKET -> if (config.size == WidgetSize.S1X1) 6f else 12f
            FrameStyle.MINIMAL_WIREFRAME -> 6f
            FrameStyle.ROUNDED_BOX -> (config.borderThicknessDp * scale) / 2f + 2f
        }
        val frameGap = if (customFrame == null && config.frameStyle == FrameStyle.MAML_CAD_BRACKET && config.size != WidgetSize.S1X1) 12f else 0f
        val innerRect = RectF(
            outerSafe + frameGap,
            outerSafe + frameGap,
            widthPx - outerSafe - frameGap,
            heightPx - outerSafe - frameGap,
        )
        val bgRect = innerRect
        val radiusPx = when {
            customFrame != null -> 0f
            config.frameStyle == FrameStyle.MAML_CAD_BRACKET -> config.cornerRadiusDp.coerceIn(0f, 2f) * scale
            config.frameStyle == FrameStyle.MINIMAL_WIREFRAME -> 2f * scale
            else -> (config.cornerRadiusDp * scale).coerceIn(4f, minOf(widthPx, heightPx) / 2.2f)
        }

        // Optional translucent background fill + optional grid inside the frame
        val clipPath = Path().apply {
            addRoundRect(bgRect, radiusPx, radiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        if (bgAlpha > 0) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    bgAlpha,
                    Color.red(theme.backgroundColor),
                    Color.green(theme.backgroundColor),
                    Color.blue(theme.backgroundColor),
                )
                style = Paint.Style.FILL
            }
            canvas.drawRect(bgRect, fillPaint)
        }

        if (customFrame == null && config.gridOpacity > 0.005f) {
            drawDraftingGrid(canvas, bgRect, theme.gridBaseColor, config.gridOpacity, scale)
        }
        canvas.restore()

        // If user imported or bundled a custom frame PNG, render it cleanly with zero extra ticks/crosshairs
        if (customFrame != null) {
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val dst = Rect(outerSafe.toInt(), outerSafe.toInt(), (widthPx - outerSafe).toInt(), (heightPx - outerSafe).toInt())
            canvas.drawBitmap(customFrame, null, dst, framePaint)
            return bitmap
        }

        when (config.frameStyle) {
            FrameStyle.MAML_CAD_BRACKET -> drawMamlCadFrame(canvas, widthPx.toFloat(), heightPx.toFloat(), outerSafe, innerRect, radiusPx, config, scale)
            FrameStyle.MINIMAL_WIREFRAME -> drawMinimalWireframe(canvas, innerRect, radiusPx, config, scale)
            FrameStyle.ROUNDED_BOX -> drawRoundedBoxFrame(canvas, innerRect, radiusPx, config, scale)
        }

        return bitmap
    }

    private fun drawDraftingGrid(
        canvas: Canvas,
        bounds: RectF,
        baseColor: Int,
        opacity: Float,
        scale: Float,
    ) {
        val alpha = (opacity * 255f).toInt().coerceIn(0, 160)
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val step = 18f * (scale / 2f)
        var x = bounds.left + step
        while (x < bounds.right) {
            canvas.drawLine(x, bounds.top, x, bounds.bottom, gridPaint)
            x += step
        }
        var y = bounds.top + step
        while (y < bounds.bottom) {
            canvas.drawLine(bounds.left, y, bounds.right, y, gridPaint)
            y += step
        }
    }

    /**
     * Authentic architectural CAD / MAML framing:
     * - Thin inner rectangular frame (sharp 0–2dp corners)
     * - Bold L-shaped corner brackets on all 4 corners
     * - Outer thin dimension lines with small triangular arrowheads on top, left, right, bottom
     * - Subtle horizontal ruler tick marks along the bottom divider
     * - Tiny '+' registration markers slightly offset from key intersections
     */
    private fun drawMamlCadFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        outerSafe: Float,
        inner: RectF,
        radiusPx: Float,
        config: WidgetConfig,
        scale: Float,
    ) {
        val theme = config.theme
        val lineColor = theme.lineColor
        val inkColor = theme.inkColor
        val baseStroke = (config.borderThicknessDp * scale).coerceIn(1.2f, 5f)
        val compact = config.size == WidgetSize.S1X1

        // 1. Thin sharp inner wireframe rectangle
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(lineColor, 185)
            strokeWidth = (baseStroke * 0.65f).coerceAtLeast(1.1f)
            style = Paint.Style.STROKE
        }
        canvas.drawRoundRect(inner, radiusPx, radiusPx, innerPaint)

        // 2. Outer thin dimension lines + corner extension witness lines + arrowheads (skip on 1x1 tiny tile)
        if (!compact) {
            val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(lineColor, 145)
                strokeWidth = 1.1f
                style = Paint.Style.STROKE
            }
            val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(inkColor, 200)
                style = Paint.Style.FILL
            }
            val dimTopY = outerSafe + 2f
            val dimBottomY = height - outerSafe - 2f
            val dimLeftX = outerSafe + 2f
            val dimRightX = width - outerSafe - 2f
            val arrowLen = 7.5f
            val arrowHalfW = 3.2f

            // Top dimension line + arrowheads
            drawHorizontalDimLine(canvas, inner.left, inner.right, dimTopY, arrowLen, arrowHalfW, dimPaint, arrowPaint)
            // Bottom dimension line + arrowheads
            drawHorizontalDimLine(canvas, inner.left, inner.right, dimBottomY, arrowLen, arrowHalfW, dimPaint, arrowPaint)
            // Left dimension line + arrowheads
            drawVerticalDimLine(canvas, dimLeftX, inner.top, inner.bottom, arrowLen, arrowHalfW, dimPaint, arrowPaint)
            // Right dimension line + arrowheads
            drawVerticalDimLine(canvas, dimRightX, inner.top, inner.bottom, arrowLen, arrowHalfW, dimPaint, arrowPaint)

            // Short corner witness ticks bridging inner box to outer dimension lines
            val wLen = 5f
            // Top-left / top-right vertical ticks
            canvas.drawLine(inner.left, dimTopY - 2f, inner.left, dimTopY + wLen, dimPaint)
            canvas.drawLine(inner.right, dimTopY - 2f, inner.right, dimTopY + wLen, dimPaint)
            // Bottom-left / bottom-right vertical ticks
            canvas.drawLine(inner.left, dimBottomY - wLen, inner.left, dimBottomY + 2f, dimPaint)
            canvas.drawLine(inner.right, dimBottomY - wLen, inner.right, dimBottomY + 2f, dimPaint)
            // Left / right horizontal ticks
            canvas.drawLine(dimLeftX - 2f, inner.top, dimLeftX + wLen, inner.top, dimPaint)
            canvas.drawLine(dimLeftX - 2f, inner.bottom, dimLeftX + wLen, inner.bottom, dimPaint)
            canvas.drawLine(dimRightX - wLen, inner.top, dimRightX + 2f, inner.top, dimPaint)
            canvas.drawLine(dimRightX - wLen, inner.bottom, dimRightX + 2f, inner.bottom, dimPaint)
        }

        // 3. Bold white (inkColor) L-shaped corner brackets on all 4 corners
        val bracketArm = when (config.size) {
            WidgetSize.S1X1 -> 16f
            WidgetSize.S2X2 -> 24f
            WidgetSize.S4X1 -> 20f
            WidgetSize.S4X2, WidgetSize.S4X3 -> 28f
        }.coerceAtMost(minOf(inner.width(), inner.height()) * 0.28f)

        val bracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            strokeWidth = (baseStroke * 1.9f).coerceIn(3.2f, 7.5f)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.SQUARE
            strokeJoin = Paint.Join.MITER
        }

        val l = inner.left
        val t = inner.top
        val r = inner.right
        val b = inner.bottom

        // Top-left L
        canvas.drawLine(l, t + bracketArm, l, t, bracketPaint)
        canvas.drawLine(l, t, l + bracketArm, t, bracketPaint)
        // Top-right L
        canvas.drawLine(r - bracketArm, t, r, t, bracketPaint)
        canvas.drawLine(r, t, r, t + bracketArm, bracketPaint)
        // Bottom-left L
        canvas.drawLine(l, b - bracketArm, l, b, bracketPaint)
        canvas.drawLine(l, b, l + bracketArm, b, bracketPaint)
        // Bottom-right L
        canvas.drawLine(r - bracketArm, b, r, b, bracketPaint)
        canvas.drawLine(r, b - bracketArm, r, b, bracketPaint)

        // 4. Subtle horizontal ruler tick marks along the bottom divider
        val rulerY = if (config.effectiveType() == WidgetType.COMBO && config.size.supportsCombo) {
            inner.top + inner.height() * 0.78f
        } else {
            inner.bottom - if (compact) 8f else 12f
        }
        val rulerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(lineColor, 130)
            strokeWidth = 1.1f
        }
        if (config.effectiveType() == WidgetType.COMBO && config.size.supportsCombo) {
            canvas.drawLine(inner.left + 10f, rulerY, inner.right - 10f, rulerY, rulerPaint)
            if (config.size == WidgetSize.S4X3) {
                val midY = inner.top + inner.height() * 0.44f
                canvas.drawLine(inner.left + 10f, midY, inner.right - 10f, midY, rulerPaint)
                if (config.showCornerTicks) {
                    drawPlus(canvas, inner.left + 10f, midY, 4.5f, withAlpha(inkColor, 200))
                    drawPlus(canvas, inner.right - 10f, midY, 4.5f, withAlpha(inkColor, 200))
                }
            }
        }
        if (!compact) {
            var tx = inner.left + 14f
            var idx = 0
            while (tx <= inner.right - 14f) {
                val tickH = if (idx % 5 == 0) 7f else 3.5f
                rulerPaint.color = withAlpha(if (idx % 5 == 0) inkColor else lineColor, if (idx % 5 == 0) 150 else 95)
                canvas.drawLine(tx, rulerY, tx, rulerY + tickH, rulerPaint)
                tx += 10f
                idx++
            }
        }

        // 5. Tiny '+' registration markers tucked strictly inside corner margins (never over header text or digit safe rect)
        if (config.showCornerTicks && !compact) {
            val plusColor = withAlpha(inkColor, 200)
            val offset = 11f
            val arm = 4f
            drawPlus(canvas, l + offset, t + offset, arm, plusColor)
            drawPlus(canvas, r - offset, t + offset, arm, plusColor)
            drawPlus(canvas, l + offset, b - offset, arm, plusColor)
            drawPlus(canvas, r - offset, b - offset, arm, plusColor)
            if (config.effectiveType() == WidgetType.COMBO && config.size.supportsCombo) {
                drawPlus(canvas, inner.left + 10f, rulerY, arm, plusColor)
                drawPlus(canvas, inner.right - 10f, rulerY, arm, plusColor)
            }
        }
    }

    private fun drawMinimalWireframe(
        canvas: Canvas,
        inner: RectF,
        radiusPx: Float,
        config: WidgetConfig,
        scale: Float,
    ) {
        val theme = config.theme
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.lineColor, 215)
            strokeWidth = (config.borderThicknessDp * scale).coerceIn(1f, 5f)
            style = Paint.Style.STROKE
        }
        canvas.drawRoundRect(inner, radiusPx, radiusPx, borderPaint)

        if (config.effectiveType() == WidgetType.COMBO && config.size.supportsCombo) {
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.lineColor, 100)
                strokeWidth = 1.1f
            }
            val bottomRuleY = inner.top + inner.height() * 0.78f
            canvas.drawLine(inner.left + 12f, bottomRuleY, inner.right - 12f, bottomRuleY, divPaint)
            if (config.size == WidgetSize.S4X3) {
                val midY = inner.top + inner.height() * 0.44f
                canvas.drawLine(inner.left + 12f, midY, inner.right - 12f, midY, divPaint)
            }
        }

        if (config.showCornerTicks && config.size != WidgetSize.S1X1) {
            val pc = withAlpha(theme.inkColor, 200)
            val m = 11f
            drawPlus(canvas, inner.left + m, inner.top + m, 4f, pc)
            drawPlus(canvas, inner.right - m, inner.top + m, 4f, pc)
            drawPlus(canvas, inner.left + m, inner.bottom - m, 4f, pc)
            drawPlus(canvas, inner.right - m, inner.bottom - m, 4f, pc)
        }
    }

    private fun drawRoundedBoxFrame(
        canvas: Canvas,
        inner: RectF,
        radiusPx: Float,
        config: WidgetConfig,
        scale: Float,
    ) {
        val theme = config.theme
        val strokePx = (config.borderThicknessDp * scale).coerceIn(1f, 8f)
        if (config.effectiveType() == WidgetType.COMBO && config.size.supportsCombo) {
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.lineColor, 100)
                strokeWidth = 1.2f
            }
            val bottomRuleY = inner.top + inner.height() * 0.78f
            canvas.drawLine(inner.left + 14f, bottomRuleY, inner.right - 14f, bottomRuleY, dividerPaint)
            if (config.size == WidgetSize.S4X3) {
                val midY = inner.top + inner.height() * 0.44f
                canvas.drawLine(inner.left + 14f, midY, inner.right - 14f, midY, dividerPaint)
            }
        }
        if (config.showCornerTicks && config.size != WidgetSize.S1X1) {
            val pc = withAlpha(theme.lineColor, 200)
            val m = maxOf(11f, radiusPx * 0.5f)
            drawPlus(canvas, inner.left + m, inner.top + m, 4.5f, pc)
            drawPlus(canvas, inner.right - m, inner.top + m, 4.5f, pc)
            drawPlus(canvas, inner.left + m, inner.bottom - m, 4.5f, pc)
            drawPlus(canvas, inner.right - m, inner.bottom - m, 4.5f, pc)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.lineColor
            strokeWidth = strokePx
            style = Paint.Style.STROKE
        }
        canvas.drawRoundRect(inner, radiusPx, radiusPx, borderPaint)
    }

    private fun drawHorizontalDimLine(
        canvas: Canvas,
        x1: Float,
        x2: Float,
        y: Float,
        arrowLen: Float,
        arrowHalfW: Float,
        linePaint: Paint,
        arrowPaint: Paint,
    ) {
        if (x2 - x1 < arrowLen * 3f) return
        canvas.drawLine(x1 + arrowLen * 0.6f, y, x2 - arrowLen * 0.6f, y, linePaint)
        val leftTri = Path().apply {
            moveTo(x1, y)
            lineTo(x1 + arrowLen, y - arrowHalfW)
            lineTo(x1 + arrowLen, y + arrowHalfW)
            close()
        }
        val rightTri = Path().apply {
            moveTo(x2, y)
            lineTo(x2 - arrowLen, y - arrowHalfW)
            lineTo(x2 - arrowLen, y + arrowHalfW)
            close()
        }
        canvas.drawPath(leftTri, arrowPaint)
        canvas.drawPath(rightTri, arrowPaint)
    }

    private fun drawVerticalDimLine(
        canvas: Canvas,
        x: Float,
        y1: Float,
        y2: Float,
        arrowLen: Float,
        arrowHalfW: Float,
        linePaint: Paint,
        arrowPaint: Paint,
    ) {
        if (y2 - y1 < arrowLen * 3f) return
        canvas.drawLine(x, y1 + arrowLen * 0.6f, x, y2 - arrowLen * 0.6f, linePaint)
        val topTri = Path().apply {
            moveTo(x, y1)
            lineTo(x - arrowHalfW, y1 + arrowLen)
            lineTo(x + arrowHalfW, y1 + arrowLen)
            close()
        }
        val bottomTri = Path().apply {
            moveTo(x, y2)
            lineTo(x - arrowHalfW, y2 - arrowLen)
            lineTo(x + arrowHalfW, y2 - arrowLen)
            close()
        }
        canvas.drawPath(topTri, arrowPaint)
        canvas.drawPath(bottomTri, arrowPaint)
    }

    private fun drawPlus(canvas: Canvas, cx: Float, cy: Float, arm: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx - arm, cy, cx + arm, cy, paint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, paint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun renderSegmentedBar(
        percent: Int,
        activeColor: Int,
        trackColor: Int,
        segments: Int = 12,
    ): Bitmap {
        val widthPx = 260
        val heightPx = 18
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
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
                canvas.drawRoundRect(rect, 1f, 1f, paint)
            } else {
                paint.color = withAlpha(trackColor, 38)
                canvas.drawRoundRect(rect, 1f, 1f, paint)
                canvas.drawRoundRect(rect, 1f, 1f, strokePaint)
            }
        }
        return bitmap
    }
}
