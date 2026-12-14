package com.dsgame.tempmonitor

import android.app.*
import android.content.*
import android.os.*
import android.content.Intent
import android.content.IntentFilter
import android.app.ActivityManager
import kotlin.concurrent.thread

class MonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private val prefs by lazy { getSharedPreferences("monitor", MODE_PRIVATE) }
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            val voltage = battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
            val level = battery?.let {
                val l=it.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
                val s=it.getIntExtra(BatteryManager.EXTRA_SCALE,-1)
                if(l>=0 && s>0) l*100/s else -1
            } ?: -1
            val mem = ActivityManager.MemoryInfo()
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mem)
            val totalMb = mem.totalMem / 1048576L
            val availMb = mem.availMem / 1048576L
            val usedPercent = if(totalMb>0) ((totalMb-availMb)*100/totalMb).toInt() else -1
            val thermal = if (Build.VERSION.SDK_INT >= 29) {
                val pm=getSystemService(POWER_SERVICE) as PowerManager
                pm.currentThermalStatus
            } else -1
            prefs.edit()
                .putInt("battery_temp",temp).putInt("voltage",voltage).putInt("battery",level)
                .putInt("ram",usedPercent).putLong("ram_total",totalMb).putInt("thermal",thermal)
                .putLong("updated",System.currentTimeMillis()).apply()
            val tempText = if(temp>=0) String.format("%.1f°C",temp/10f) else "N/A"
            val note = "Baterai $tempText • RAM $usedPercent%"
            val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(1, notification(note))
            handler.postDelayed(this,2000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("monitor","DS GAME Monitor",NotificationManager.IMPORTANCE_LOW))
    }
    private fun notification(text:String): Notification {
        return Notification.Builder(this,"monitor")
            .setContentTitle("DS GAME TEMP MONITOR").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_info_details).setOngoing(true).build()
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1,notification("Pemantauan berjalan"))
        if(!running){running=true;handler.post(tick)}
        return START_STICKY
    }
    override fun onDestroy(){running=false;handler.removeCallbacks(tick);super.onDestroy()}
    override fun onBind(intent: Intent?): IBinder? = null
}
