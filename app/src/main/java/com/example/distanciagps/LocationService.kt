package com.example.distanciagps

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder

class LocationService : Service(), LocationListener {

    companion object {
        var totalDistanceMeters: Float = 0f
        var isRunning: Boolean = false
        var onUpdate: ((Float) -> Unit)? = null
        private const val CHANNEL_ID = "gps_distance_channel"
    }

    private lateinit var locationManager: LocationManager
    private var lastLocation: Location? = null

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        createNotificationChannel()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        totalDistanceMeters = 0f
        lastLocation = null
        isRunning = true

        val notification = buildNotification("0 m")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(1, notification)
        }

        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            2000L,
            2f,
            this
        )
        onUpdate?.invoke(totalDistanceMeters)
        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {
        if (location.hasAccuracy() && location.accuracy > 25f) return

        val prev = lastLocation
        if (prev != null) {
            val delta = prev.distanceTo(location)
            if (delta >= 2f) {
                totalDistanceMeters += delta
                updateNotification(formatDistance(totalDistanceMeters))
                onUpdate?.invoke(totalDistanceMeters)
            }
        }
        lastLocation = location
    }

    override fun onDestroy() {
        isRunning = false
        locationManager.removeUpdates(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Contagem de distância",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("GPS ativo")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1, buildNotification(text))
    }

    private fun formatDistance(meters: Float): String {
        return if (meters >= 1000f) {
            String.format("%.2f km", meters / 1000f)
        } else {
            String.format("%.0f m", meters)
        }
    }
}
