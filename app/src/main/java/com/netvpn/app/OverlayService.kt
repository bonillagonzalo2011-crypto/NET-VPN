package com.netvpn.app

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class OverlayService : Service() {

    companion object {
        @Volatile
        var running = false
        private const val CHANNEL = "netvpn"
        private const val NOTIF_ID = 1
    }

    private lateinit var wm: WindowManager
    private var fab: View? = null
    private var cut = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startAsForeground()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        running = true
        showFab()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "NET VPN", NotificationManager.IMPORTANCE_LOW)
        )
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("NET VPN")
            .setContentText("Botón flotante activo")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @SuppressLint("ClickableViewAccessibility")
    private fun showFab() {
        val v = LayoutInflater.from(this).inflate(R.layout.overlay_button, null)
        v.findViewById<ImageView>(R.id.fabImg).setImageDrawable(Ui.circleLogo(this))
        val size = dp(68)
        val lp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = resources.displayMetrics.widthPixels - size - dp(18)
        lp.y = (resources.displayMetrics.heightPixels * 0.45).toInt()

        var sx = 0f
        var sy = 0f
        var ox = 0
        var oy = 0
        var moved = false
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = e.rawX
                    sy = e.rawY
                    ox = lp.x
                    oy = lp.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx
                    val dy = e.rawY - sy
                    if (abs(dx) + abs(dy) > dp(6)) moved = true
                    if (moved) {
                        lp.x = (ox + dx).toInt()
                        lp.y = (oy + dy).toInt()
                        wm.updateViewLayout(v, lp)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) toggleCut()
                    true
                }
                else -> false
            }
        }
        try {
            wm.addView(v, lp)
            fab = v
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun toggleCut() {
        cut = !cut
        val vpn = Intent(this, CutVpnService::class.java)
        if (cut) startService(vpn) else stopService(vpn)
        fab?.let {
            it.setBackgroundResource(if (cut) R.drawable.ring_red else R.drawable.ring_green)
            it.findViewById<TextView>(R.id.fabTint).visibility =
                if (cut) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroy() {
        running = false
        fab?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
            }
        }
        fab = null
        stopService(Intent(this, CutVpnService::class.java))
        super.onDestroy()
    }
}
