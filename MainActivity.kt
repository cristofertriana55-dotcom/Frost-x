
package com.frostx.cooling

import android.app.Activity
import android.content.*
import android.os.*
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var temperature: TextView
    private lateinit var battery: TextView
    private lateinit var status: TextView

    private var batteryTemp = -1f
    private var batteryLevel = -1
    private var charging = false
    private var thermalStatus = -1

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(
            context: Context?, intent: Intent?
        ) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return

            batteryTemp =
                intent.getIntExtra(
                    BatteryManager.EXTRA_TEMPERATURE, -1
                ) / 10f

            batteryLevel =
                intent.getIntExtra(
                    BatteryManager.EXTRA_LEVEL, -1
                )

            charging =
                intent.getIntExtra(
                    BatteryManager.EXTRA_PLUGGED, 0
                ) != 0

            updateDashboard()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(5, 12, 22)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(25, 35, 25, 25)
            setBackgroundColor(Color.rgb(5, 12, 22))
        }

        temperature = TextView(this).apply {
            textSize = 42f
            gravity = Gravity.CENTER
            setTextColor(Color.CYAN)
        }

        battery = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.WHITE)
        }

        status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
        }

        layout.addView(temperature)
        layout.addView(battery)
        layout.addView(status)

        addButton(layout, "AHORRO DE BATERÍA") {
            openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        }

        addButton(layout, "AJUSTES DE PANTALLA") {
            openSettings(Settings.ACTION_DISPLAY_SETTINGS)
        }

        addButton(layout, "ACTUALIZAR") {
            updateDashboard()
        }

        setContentView(layout)

        registerReceiver(
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        if (Build.VERSION.SDK_INT >= 29) {
            val pm = getSystemService(POWER_SERVICE)
                    as PowerManager

            thermalStatus = pm.currentThermalStatus

            pm.addThermalStatusListener(mainExecutor) {
                thermalStatus = it
                runOnUiThread { updateDashboard() }
            }
        }

        updateDashboard()
    }

    private fun addButton(
        layout: LinearLayout,
        title: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = title
            setOnClickListener { action() }
        }
        layout.addView(button)
    }

    private fun updateDashboard() {
        temperature.text =
            if (batteryTemp < 0) "N/D"
            else String.format(
                Locale.getDefault(),
                "%.1f °C",
                batteryTemp
            )

        battery.text = "Batería: $batteryLevel%"

        status.text = when {
            thermalStatus >= 4 -> "Estado: CRÍTICO"
            thermalStatus == 3 -> "Estado: SEVERO"
            thermalStatus == 2 -> "Estado: MODERADO"
            thermalStatus == 1 -> "Estado: LEVE"
            thermalStatus == 0 -> "Estado: NORMAL"
            else -> "Estado: SIN DATOS"
        } + if (charging) "\nConectado al cargador" else ""
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        super.onDestroy()
    }
}
