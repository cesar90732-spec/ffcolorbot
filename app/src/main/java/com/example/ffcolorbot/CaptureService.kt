package com.example.ffcolorbot

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class CaptureService : Service() {
    companion object {
        const val EXTRA_RC = "rc"; const val EXTRA_RD = "rd"; const val CH = "ffcb"
        @Volatile var running = false
    }

    private lateinit var projection: MediaProjection
    private lateinit var vd: VirtualDisplay
    private lateinit var reader: ImageReader
    private lateinit var overlay: OverlayView
    private val detector = Detector()
    private val aim = AimController()
    private var worker: Thread? = null
    private var sw = 0; private var sh = 0

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        val rc = i?.getIntExtra(EXTRA_RC, 0) ?: 0
        @Suppress("DEPRECATION") val rd = i?.getParcelableExtra<Intent>(EXTRA_RD) ?: run { stopSelf(); return START_NOT_STICKY }
        startForeground(1, notif())

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(dm)
        sw = dm.widthPixels; sh = dm.heightPixels

        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mpm.getMediaProjection(rc, rd)

        reader = ImageReader.newInstance(sw, sh, PixelFormat.RGBA_8888, 2)
        vd = projection.createVirtualDisplay("ffcb", sw, sh, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, null)

        overlay = OverlayView(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        wm.addView(overlay, lp)

        running = true
        worker = Thread { loop() }.also { it.start() }
        return START_STICKY
    }

    private fun loop() {
        val ready = ShizukuInjector.init()
        while (running) {
            val img = reader.acquireLatestImage() ?: continue
            try {
                val p = img.planes[0]
                val buf = p.buffer
                val bytes = ByteArray(buf.remaining()); buf.get(bytes)

                val t = detector.detect(bytes, p.rowStride, sw, sh)
                overlay.setTarget(t)

                if (t != null && ready) {
                    val step = aim.step(t, sw, sh)
                    if (step != null) {
                        val cx = sw / 2f; val cy = sh / 2f
                        ShizukuInjector.swipe(cx, cy, cx + step.first, cy + step.second, 40)
                    }
                }
            } finally { img.close() }
            Thread.sleep(8)
        }
    }

    private fun notif(): Notification {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(CH, "ffcb", NotificationManager.IMPORTANCE_LOW))
        return NotificationCompat.Builder(this, CH)
            .setContentTitle("ffcolorbot").setContentText("capturando")
            .setSmallIcon(android.R.drawable.ic_menu_camera).build()
    }

    override fun onDestroy() {
        running = false
        worker?.join(500)
        try { vd.release() } catch (_: Throwable) {}
        try { reader.close() } catch (_: Throwable) {}
        try { projection.stop() } catch (_: Throwable) {}
        super.onDestroy()
    }
}
