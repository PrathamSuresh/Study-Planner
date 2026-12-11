package com.example.batch_18_cie

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

// Custom View: draws a pie-chart wheel, one slice per topic.
// Spinning = rotating this whole view (view.animate().rotation(...)) in WheelFragment.
class WheelView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var items: List<String> = listOf()
    private val rect = RectF()
    private val density = resources.displayMetrics.density

    private val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3 * density
        color = Color.WHITE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 14 * density
        typeface = Typeface.DEFAULT_BOLD
    }
    private val sliceColors = intArrayOf(
        Color.parseColor("#2563EB"),
        Color.parseColor("#1E3A8A"),
        Color.parseColor("#3B82F6"),
        Color.parseColor("#1D4ED8")
    )

    fun setItems(list: List<String>) {
        items = list
        invalidate()      // redraw
    }

    // Always square: height = width
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, w)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (items.isEmpty()) return

        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 4 * density
        rect.set(cx - r, cy - r, cx + r, cy + r)
        val sweep = 360f / items.size

        for (i in items.indices) {
            // Pick a colour; avoid the last slice matching the first one
            var c = i % sliceColors.size
            if (i == items.size - 1 && c == 0 && items.size > 1) c = 1
            slicePaint.color = sliceColors[c]

            // Slice 0 starts at the top (-90 degrees) and they go clockwise
            val start = -90f + i * sweep
            canvas.drawArc(rect, start, sweep, true, slicePaint)
            canvas.drawArc(rect, start, sweep, true, borderPaint)

            // Label: rotate the canvas to the middle of the slice and write outward from the centre
            canvas.save()
            canvas.rotate(start + sweep / 2f, cx, cy)
            val label = if (items[i].length > 14) items[i].substring(0, 13) + "…" else items[i]
            canvas.drawText(label, cx + r * 0.22f, cy + textPaint.textSize / 3f, textPaint)
            canvas.restore()
        }

        // Outer ring and centre hub
        canvas.drawCircle(cx, cy, r, borderPaint)
        slicePaint.color = Color.WHITE
        canvas.drawCircle(cx, cy, r * 0.12f, slicePaint)
    }

    // Which slice is under the pointer (top) for the current rotation
    fun indexAtPointer(): Int {
        if (items.isEmpty()) return -1
        val sweep = 360f / items.size
        val offset = (360f - (rotation % 360f)) % 360f
        return (offset / sweep).toInt().coerceIn(0, items.size - 1)
    }
}
