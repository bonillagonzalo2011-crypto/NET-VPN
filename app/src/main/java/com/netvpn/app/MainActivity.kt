package com.netvpn.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var btnOverlay: Button
    private lateinit var btnVpn: Button
    private lateinit var btnBattery: Button
    private lateinit var btnNotif: Button
    private lateinit var btnMain: Button
    private lateinit var tvStatus: TextView

    private val vpnLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh() }

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (!ok) openNotifSettings()
            refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<ImageView>(R.id.ivLogo).setImageDrawable(Ui.circleLogo(this))
        btnOverlay = findViewById(R.id.btnOverlay)
        btnVpn = findViewById(R.id.btnVpn)
        btnBattery = findViewById(R.id.btnBattery)
        btnNotif = findViewById(R.id.btnNotif)
        btnMain = findViewById(R.id.btnMain)
        tvStatus = findViewById(R.id.tvStatus)

        btnOverlay.setOnClickListener {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
        btnVpn.setOnClickListener {
            val i = VpnService.prepare(this)
            if (i != null) vpnLauncher.launch(i) else refresh()
        }
        btnBattery.setOnClickListener { askBattery() }
        btnNotif.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openNotifSettings()
            }
        }
        btnMain.setOnClickListener {
            if (OverlayService.running) {
                stopService(Intent(this, OverlayService::class.java))
                OverlayService.running = false
            } else {
                ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
                OverlayService.running = true
            }
            refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    @SuppressLint("BatteryLife")
    private fun askBattery() {
        startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:$packageName")
            )
        )
    }

    private fun openNotifSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }

    private fun setPill(b: Button, ok: Boolean) {
        if (ok) {
            b.text = "Permitido"
            b.setBackgroundResource(R.drawable.bg_pill_ok)
            b.setTextColor(Color.parseColor("#2ECC71"))
            b.isEnabled = false
        } else {
            b.text = "Permitir"
            b.setBackgroundResource(R.drawable.bg_pill_red)
            b.setTextColor(Color.WHITE)
            b.isEnabled = true
        }
    }

    private fun refresh() {
        val overlay = Settings.canDrawOverlays(this)
        val vpn = VpnService.prepare(this) == null
        val battery = (getSystemService(POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(packageName)
        val notif = NotificationManagerCompat.from(this).areNotificationsEnabled()

        setPill(btnOverlay, overlay)
        setPill(btnVpn, vpn)
        setPill(btnBattery, battery)
        setPill(btnNotif, notif)

        val all = overlay && vpn && battery && notif
        val running = OverlayService.running

        btnMain.isEnabled = all || running
        if (running) {
            btnMain.text = "Desactivar"
            btnMain.setBackgroundResource(R.drawable.bg_pill_white)
            btnMain.setTextColor(Color.parseColor("#101216"))
            tvStatus.text = "Activo: toca el botón redondo para cortar la VPN"
        } else if (all) {
            btnMain.text = "Activar"
            btnMain.setBackgroundResource(R.drawable.bg_pill_red)
            btnMain.setTextColor(Color.WHITE)
            tvStatus.text = "Listo para activar"
        } else {
            btnMain.text = "Activar"
            btnMain.setBackgroundResource(R.drawable.bg_pill_gray)
            btnMain.setTextColor(Color.parseColor("#7B808B"))
            tvStatus.text = ""
        }
    }
}
