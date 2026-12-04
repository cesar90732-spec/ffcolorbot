package com.example.ffcolorbot

import android.os.IBinder
import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper
import java.lang.reflect.Method

object ShizukuInjector {
    private var inputManager: Any? = null
    private var injectMethod: Method? = null
    private var lastCallNs = 0L
    private const val MIN_INTERVAL_NS = 8_000_000L

    fun init(): Boolean = try {
        val binder: IBinder = SystemServiceHelper.getSystemService("input")
        val stubClass = Class.forName("android.hardware.input.IInputManager\$Stub")
        val asInterface = stubClass.getMethod("asInterface", IBinder::class.java)
        inputManager = asInterface.invoke(null, ShizukuBinderWrapper(binder))
        injectMethod = inputManager!!.javaClass.getMethod(
            "injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType
        )
        true
    } catch (_: Throwable) {
        inputManager = null; injectMethod = null; false
    }

    private fun inject(ev: InputEvent, mode: Int = 0): Boolean {
        val m = injectMethod ?: return false
        val im = inputManager ?: return false
        return try { m.invoke(im, ev, mode) as Boolean } catch (_: Throwable) { false }
    }

    private fun motion(downTime: Long, evTime: Long, action: Int, x: Float, y: Float): Boolean {
        val e = MotionEvent.obtain(downTime, evTime, action, x, y, 0)
        e.source = InputDevice.SOURCE_TOUCHSCREEN
        val ok = inject(e); e.recycle(); return ok
    }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean {
        val now = System.nanoTime()
        if (now - lastCallNs < MIN_INTERVAL_NS) return false
        lastCallNs = now

        val down = SystemClock.uptimeMillis()
        if (!motion(down, down, MotionEvent.ACTION_DOWN, x1, y1)) return false
        val steps = 6
        for (i in 1..steps) {
            SystemClock.sleep(durationMs / steps)
            val t = i.toFloat() / steps
            motion(down, SystemClock.uptimeMillis(),
                MotionEvent.ACTION_MOVE, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)
        }
        motion(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x2, y2)
        return true
    }
}
