package com.helix.genomics.ui.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

/** Animated circular Helix splash mark matching the web app loader. */
class HelixMarkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var angle = 0f
    private var animator: ValueAnimator? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#3DBDE8DF")
    }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#BDE8DF")
    }

    private val coreRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = Color.parseColor("#59BDE8DF")
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E57A6D")
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#BDE8DF")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.SERIF
    }

    private val arcRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startSpin()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    private fun startSpin() {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 1600L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                angle = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val outerR = minOf(width, height) / 2f - 10f
        val innerR = outerR * 0.54f

        canvas.drawCircle(cx, cy, outerR, trackPaint)
        arcRect.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
        canvas.drawArc(arcRect, angle - 90f, 105f, false, arcPaint)

        val rad = Math.toRadians((angle - 35f).toDouble())
        val dotX = cx + outerR * cos(rad).toFloat()
        val dotY = cy + outerR * sin(rad).toFloat()
        canvas.drawCircle(dotX, dotY, outerR * 0.085f, dotPaint)

        canvas.drawCircle(cx, cy, innerR, coreRingPaint)
        textPaint.textSize = innerR * 0.92f
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("H", cx, textY, textPaint)
    }
}
