package com.example.ffcolorbot

import android.content.Context
import android.graphics.*
import android.view.View

class OverlayView(c: Context) : View(c) {
    private val box = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = Color.GREEN }
    private val cross = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.WHITE }
    @Volatile private var target: Detector.Target? = null
    fun setTarget(t: Detector.Target?) { target = t; postInvalidateOnAnimation() }
    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f
        c.drawLine(cx - 30f, cy, cx + 30f, cy, cross)
        c.drawLine(cx, cy - 30f, cx, cy + 30f, cross)
        target?.let {
            val s = 40f
            c.drawRect(it.x - s, it.y - s, it.x + s, it.y + s, box)
            c.drawLine(cx, cy, it.x, it.y, box)
        }
    }
}
