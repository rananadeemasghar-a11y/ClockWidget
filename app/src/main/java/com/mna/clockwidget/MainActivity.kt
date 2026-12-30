package com.mna.clockwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class MainActivity : AppCompatActivity() {

    private val presetNames = listOf(
        "1 - Hero Compact",
        "2 - Simple Time & Date",
        "3 - 1-Day Weather",
        "4 - Travel Dual Clock",
        "5 - Minimal Analog + Weather",
        "6 - Executive Strip"
    )

    private val bgNames = listOf(
        "1 - Auto Sky",
        "2 - Deep Night",
        "3 - Crisp Day",
        "4 - Aurora Slate",
        "5 - Sunset Amber",
        "6 - Glass Obsidian"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = WidgetPrefs(this)
        val spinnerPreset = findViewById<Spinner>(R.id.spinner_preset)
        val spinnerBg = findViewById<Spinner>(R.id.spinner_bg)
        val etCity = findViewById<EditText>(R.id.et_city)
        val etUrl = findViewById<EditText>(R.id.et_weather_url)
        val btnSave = findViewById<Button>(R.id.btn_save)
        val btnSync = findViewById<Button>(R.id.btn_sync_now)
        val tvStatus = findViewById<TextView>(R.id.tv_status)

        spinnerPreset.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, presetNames)
        spinnerBg.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, bgNames)

        spinnerPreset.setSelection((prefs.presetId - 1).coerceIn(0, 5))
        spinnerBg.setSelection((prefs.bgThemeId - 1).coerceIn(0, 5))

        val cached = prefs.getWeather()
        etCity.setText(cached.city)
        etUrl.setText(prefs.weatherUrl)
        tvStatus.text = "Cached: ${cached.city} ${cached.tempC}° (${cached.condition})"

        btnSave.setOnClickListener {
            val selectedPreset = spinnerPreset.selectedItemPosition + 1
            val selectedBg = spinnerBg.selectedItemPosition + 1
            val city = etCity.text.toString().trim().ifEmpty { "Lahore" }
            val url = etUrl.text.toString().trim()

            prefs.presetId = selectedPreset
            prefs.bgThemeId = selectedBg
            prefs.weatherUrl = url
            prefs.saveWeather(city, prefs.getWeather().tempC, prefs.getWeather().condition)

            refreshAllWidgets()
            tvStatus.text = "Saved offline settings (Preset $selectedPreset, BG $selectedBg)"
        }

        btnSync.setOnClickListener {
            prefs.weatherUrl = etUrl.text.toString().trim()
            val req = OneTimeWorkRequestBuilder<WeatherSyncWorker>().build()
            WorkManager.getInstance(this).enqueueUniqueWork(
                "manual_weather_sync",
                ExistingWorkPolicy.REPLACE,
                req
            )
            tvStatus.text = "Weather sync queued (uses net only now)..."
        }
    }

    private fun refreshAllWidgets() {
        val mgr = AppWidgetManager.getInstance(this)
        val ids = mgr.getAppWidgetIds(ComponentName(this, ClockWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            val intent = Intent(this, ClockWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            sendBroadcast(intent)
        }
    }
}
