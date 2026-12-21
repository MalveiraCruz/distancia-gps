package com.example.distanciagps

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var distanceText: TextView
    private lateinit var actionButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.WHITE)
            setPadding(48, 48, 48, 48)
        }

        distanceText = TextView(this).apply {
            textSize = 56f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            text = formatDistance(LocationService.totalDistanceMeters)
        }

        actionButton = Button(this).apply {
            textSize = 22f
            text = if (LocationService.isRunning) "PARAR" else "PLAY"
            setOnClickListener {
                if (LocationService.isRunning) {
                    stopTracking()
                } else {
                    startTrackingWithPermissions()
                }
            }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 80 }

        layout.addView(distanceText)
        layout.addView(actionButton, params)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        distanceText.text = formatDistance(LocationService.totalDistanceMeters)
        actionButton.text = if (LocationService.isRunning) "PARAR" else "PLAY"
        LocationService.onUpdate = { meters ->
            runOnUiThread {
                distanceText.text = formatDistance(meters)
            }
        }
    }

    override fun onPause() {
        LocationService.onUpdate = null
        super.onPause()
    }

    private fun startTrackingWithPermissions() {
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val missing = perms.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isEmpty()) {
            startTracking()
        } else {
            requestPermissions(missing.toTypedArray(), 100)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 100 &&
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            startTracking()
        }
    }

    private fun startTracking() {
        val intent = Intent(this, LocationService::class.java)
        startForegroundService(intent)
        actionButton.text = "PARAR"
    }

    private fun stopTracking() {
        val intent = Intent(this, LocationService::class.java)
        stopService(intent)
        actionButton.text = "PLAY"
    }

    private fun formatDistance(meters: Float): String {
        return if (meters >= 1000f) {
            String.format("%.2f km", meters / 1000f)
        } else {
            String.format("%.0f m", meters)
        }
    }
}
