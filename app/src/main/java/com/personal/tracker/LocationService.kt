package com.personal.tracker

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class LocationService : Service(), LocationListener {

    private val handler = Handler(Looper.getMainLooper())
    private var locationManager: LocationManager? = null

    private val autoSendRunnable = object : Runnable {
        override fun run() {
            if (Prefs.autoSend(this@LocationService)) {
                Thread { Sender.sendPending(this@LocationService) }.start()
            }
            handler.postDelayed(this, 600000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(1, buildNotification())
        handler.postDelayed(autoSendRunnable, 600000)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startLocationUpdates()
        return START_STICKY
    }

    private fun startLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = lm
        val interval = Prefs.intervalSec(this) * 1000L
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, interval, 10f, this, Looper.getMainLooper())
        } catch (e: Exception) {
        }
        try {
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, interval, 10f, this, Looper.getMainLooper())
        } catch (e: Exception) {
        }
    }

    override fun onLocationChanged(location: Location) {
        val text = "${location.latitude},${location.longitude},${location.accuracy}"
        DataRepository(this).insertGps(location.latitude, location.longitude, location.accuracy)
        if (Prefs.autoSend(this)) {
            Thread { Sender.sendPending(this) }.start()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoSendRunnable)
        locationManager?.removeUpdates(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            "loc", getString(R.string.loc_channel_name), NotificationManager.IMPORTANCE_LOW
        ).apply { description = getString(R.string.loc_channel_desc) }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, "loc")
            .setContentTitle(getString(R.string.loc_notification_title))
            .setContentText(getString(R.string.loc_notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, LocationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun isRunning(context: Context): Boolean {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            return am.getRunningServices(100).any { it.service.className == LocationService::class.java.name }
        }
    }
}