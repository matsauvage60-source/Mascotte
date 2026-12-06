package com.mascotte.overlay

import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.ImageDecoder
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import java.io.File
import kotlin.math.abs
import kotlin.math.min

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var view: ImageView? = null
    private val phrases = listOf("Coucou !", "Hihi 😊", "Tu me chatouilles !", "On fait quoi ?", "Je suis là !")

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        startFg()
        show()
        return START_STICKY
    }

    private fun startFg() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("m", "Mascotte", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0,
            Intent(this, OverlayService::class.java).setAction("STOP"), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "m")
            .setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Mascotte active")
            .addAction(Notification.Action.Builder(null, "Arrêter", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun show() {
        hide()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val file = File(filesDir, "perso")
        if (!file.exists()) { stopSelf(); return }
        val d = resources.displayMetrics.density
        val pct = getSharedPreferences("p", MODE_PRIVATE).getInt("size", 40)
        val maxPx = ((80 + pct * 4) * d).toInt()

        val drawable = ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) { dec, info, _ ->
            val s = min(1f, maxPx.toFloat() / info.size.height)
            dec.setTargetSize((info.size.width * s).toInt().coerceAtLeast(1), (info.size.height * s).toInt().coerceAtLeast(1))
        }
        if (drawable is AnimatedImageDrawable) { drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; drawable.start() }

        val iv = ImageView(this).apply { setImageDrawable(drawable) }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 50; y = 600 }

        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        iv.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    if (moved) { lp.x = ox + dx.toInt(); lp.y = oy + dy.toInt(); wm.updateViewLayout(v, lp) }
                }
                MotionEvent.ACTION_UP -> if (!moved) {
                    ObjectAnimator.ofFloat(v, "translationY", 0f, -40f, 0f).setDuration(300).start()
                    Toast.makeText(this, phrases.random(), Toast.LENGTH_SHORT).show()
                }
            }
            true
        }
        wm.addView(iv, lp)
        view = iv
    }

    private fun hide() { view?.let { try { wm.removeView(it) } catch (_: Exception) {} }; view = null }

    override fun onDestroy() { hide(); super.onDestroy() }
}
