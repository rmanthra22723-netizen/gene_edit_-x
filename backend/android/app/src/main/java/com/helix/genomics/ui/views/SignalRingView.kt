package com.helix.genomics.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

/** Workspace signal ring displaying total analyses, variants, and healthy matches. */
class SignalRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var total = 0
    private var variants = 0
    private var healthy = 0

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        color = Color.parseColor("#EDF1F3")
    }

    private val variantPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#7464D8")
    }

    private val healthyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#18A7A4")
    }

    private val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#162333")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#728095")
        textAlign = Paint.Align.CENTER
    }

    private val rect = RectF()

    fun setCounts(totalCount: Int, variantCount: Int, healthyCount: Int) {
        total = totalCount
        variants = variantCount
        healthy = healthyCount
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        val stroke = size * 0.1f
        trackPaint.strokeWidth = stroke
        variantPaint.strokeWidth = stroke
        healthyPaint.strokeWidth = stroke

        val pad = stroke / 2f + 4f
        rect.set(
            (width - size) / 2f + pad,
            (height - size) / 2f + pad,
            (width + size) / 2f - pad,
            (height + size) / 2f - pad
        )
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        val matchedTotal = (variants + healthy).coerceAtLeast(1)
        if (variants > 0 || healthy > 0) {
            val variantSweep = (variants.toFloat() / matchedTotal) * 360f
            val healthySweep = (healthy.toFloat() / matchedTotal) * 360f
            if (variants > 0) {
                canvas.drawArc(rect, -90f, variantSweep, false, variantPaint)
            }
            if (healthy > 0) {
                canvas.drawArc(rect, -90f + variantSweep, healthySweep, false, healthyPaint)
            }
        } else {
            canvas.drawArc(rect, -90f, 90f, false, variantPaint)
            canvas.drawArc(rect, 0f, 90f, false, healthyPaint)
        }

        val cx = width / 2f
        val cy = height / 2f
        countPaint.textSize = size * 0.24f
        labelPaint.textSize = size * 0.088f
        canvas.drawText(total.toString(), cx, cy + countPaint.textSize * 0.12f, countPaint)
        canvas.drawText("analyses", cx, cy + countPaint.textSize * 0.65f, labelPaint)
    }
}
