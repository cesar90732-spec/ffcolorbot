package com.example.ffcolorbot

import kotlin.math.hypot

class AimController {
    var smoothing = 0.35f
    var maxStep = 18f
    var maxFov = 220f
    var cooldownMs = 90L
    private var lastTime = 0L

    fun step(t: Detector.Target, w: Int, h: Int): Pair<Float, Float>? {
        val now = System.currentTimeMillis()
        if (now - lastTime < cooldownMs) return null
        var dx = t.x - w / 2f
        var dy = t.y - h / 2f
        val d = hypot(dx, dy)
        if (d > maxFov || d < 8f) return null
        dx *= smoothing; dy *= smoothing
        val s = hypot(dx, dy)
        if (s > maxStep) { dx *= maxStep / s; dy *= maxStep / s }
        lastTime = now
        return Pair(dx, dy)
    }
}
