package com.example.ffcolorbot

class Detector {
    private val ROI = 480

    private val rMin = 180; private val rMax = 255
    private val gMin = 110; private val gMax = 190
    private val bMin = 70;  private val bMax = 160

    data class Target(val x: Float, val y: Float, val size: Int)

    fun detect(buf: ByteArray, stride: Int, screenW: Int, screenH: Int): Target? {
        val cx = screenW / 2
        val cy = screenH / 2
        val x0 = (cx - ROI / 2).coerceAtLeast(0)
        val y0 = (cy - ROI / 2).coerceAtLeast(0)
        val x1 = (cx + ROI / 2).coerceAtMost(screenW - 1)
        val y1 = (cy + ROI / 2).coerceAtMost(screenH - 1)

        var sumX = 0L; var sumY = 0L; var count = 0
        var y = y0
        while (y < y1) {
            var x = x0
            while (x < x1) {
                val i = y * stride + x * 4
                if (i + 3 < buf.size) {
                    val r = buf[i].toInt() and 0xFF
                    val g = buf[i + 1].toInt() and 0xFF
                    val b = buf[i + 2].toInt() and 0xFF
                    if (r in rMin..rMax && g in gMin..gMax && b in bMin..bMax) {
                        sumX += x; sumY += y; count++
                    }
                }
                x += 2
            }
            y += 2
        }
        if (count < 40) return null
        return Target(sumX.toFloat() / count, sumY.toFloat() / count, count)
    }
}
