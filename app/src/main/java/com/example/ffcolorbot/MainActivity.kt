package com.example.ffcolorbot

import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {
    private val REQ_CAP = 1001; private val REQ_OV = 1002; private val REQ_SZ = 1003

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bOv = Button(this).apply { text = "1. Overlay" }
        val bSz = Button(this).apply { text = "2. Shizuku" }
        val bGo = Button(this).apply { text = "3. Iniciar" }
        val bStop = Button(this).apply { text = "Parar" }
        listOf(bOv, bSz, bGo, bStop).forEach { root.addView(it) }
        setContentView(root)

        bOv.setOnClickListener {
            startActivityForResult(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")), REQ_OV)
        }
        bSz.setOnClickListener {
            if (!Shizuku.pingBinder()) { toast("Shizuku não está rodando"); return@setOnClickListener }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) toast("ok")
            else Shizuku.requestPermission(REQ_SZ)
        }
        bGo.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) { toast("habilite overlay"); return@setOnClickListener }
            if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                toast("autorize Shizuku"); return@setOnClickListener
            }
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CAP)
        }
        bStop.setOnClickListener { stopService(Intent(this, CaptureService::class.java)) }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onActivityResult(rq: Int, rc: Int, d: Intent?) {
        super.onActivityResult(rq, rc, d)
        if (rq == REQ_CAP && rc == RESULT_OK && d != null) {
            val i = Intent(this, CaptureService::class.java)
            i.putExtra(CaptureService.EXTRA_RC, rc)
            i.putExtra(CaptureService.EXTRA_RD, d)
            startForegroundService(i)
        }
    }
}
