package com.example.voleybol

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.math.sqrt

// Sanal joystick. onMove(x, y): x sağ(+)/sol(-), y yukarı(+)/aşağı(-), -1..1 aralığında
class JoystickView(
    context: Context,
    private val onMove: (Float, Float) -> Unit
) : View(context) {

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xAAFFFFFF.toInt() }
    private var kx = 0f
    private var ky = 0f

    override fun onDraw(canvas: Canvas) {
        val r = min(width, height) / 2f
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawCircle(cx, cy, r, basePaint)
        canvas.drawCircle(cx + kx * r * 0.6f, cy + ky * r * 0.6f, r * 0.35f, knobPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val radius = min(width, height) / 2f * 0.6f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                var dx = (event.x - width / 2f) / radius
                var dy = (event.y - height / 2f) / radius
                val len = sqrt(dx * dx + dy * dy)
                if (len > 1f) {
                    dx /= len
                    dy /= len
                }
                kx = dx
                ky = dy
                onMove(dx, -dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                kx = 0f
                ky = 0f
                onMove(0f, 0f)
            }
        }
        invalidate()
        return true
    }
}
