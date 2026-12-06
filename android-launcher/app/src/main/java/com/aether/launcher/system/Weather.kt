package com.aether.launcher.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.aether.launcher.data.Sky
import com.aether.launcher.data.WeatherCodes
import com.aether.launcher.data.WeatherNow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Real weather from Open-Meteo: free, no account, no key. Only used when Weather effects
 * are on. The place is a city you type, or the phone's rough (network) location if you
 * allow it; coordinates are rounded to about a kilometer before they leave the phone.
 * Answers are cached for 30 minutes.
 */
class WeatherRepo(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("weather", Context.MODE_PRIVATE)

    /** A typed city, or empty to use the phone's location. */
    var city: String
        get() = prefs.getString("city", "").orEmpty()
        set(v) {
            prefs.edit { putString("city", v.trim()).remove("geo").remove("fetched") }
        }

    fun cached(): WeatherNow? {
        val sky = Sky.entries.firstOrNull { it.name == prefs.getString("sky", null) } ?: return null
        return WeatherNow(
            sky, prefs.getFloat("temp", 15f), prefs.getBoolean("day", true),
            prefs.getLong("sunrise", 0L), prefs.getLong("sunset", 0L), prefs.getString("place", "").orEmpty(), prefs.getLong("fetched", 0L),
        )
    }

    private fun store(w: WeatherNow) = prefs.edit {
        putString("sky", w.sky.name).putFloat("temp", w.tempC).putBoolean("day", w.isDay)
        putLong("sunrise", w.sunrise).putLong("sunset", w.sunset).putString("place", w.place).putLong("fetched", w.fetchedAt)
    }

    fun hasLocationPermission() = ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun lastLocation(): Pair<Double, Double>? {
        if (!hasLocationPermission()) return null
        val lm = app.getSystemService(LocationManager::class.java) ?: return null
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        return loc.latitude to loc.longitude
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 8000
        c.setRequestProperty("User-Agent", "AetherLauncher")
        return try {
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    /**
     * The weather now, from the cache if it's fresh, else from the network. Returns the
     * cache (or null) when offline or there's no place to ask about.
     */
    suspend fun refresh(force: Boolean = false): WeatherNow? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = cached()
        if (!force && cached != null && now - cached.fetchedAt < 30 * 60_000L) return@withContext cached
        runCatching {
            val (lat, lon, place) = if (city.isNotBlank()) {
                val geo = prefs.getString("geo", null)?.split('|')
                if (geo != null && geo.size == 3) {
                    Triple(geo[0].toDouble(), geo[1].toDouble(), geo[2])
                } else {
                    val json = get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=en&format=json&name=" + URLEncoder.encode(city, "UTF-8"))
                    val found = WeatherCodes.parsePlace(json) ?: return@runCatching cached
                    prefs.edit { putString("geo", "${found.first}|${found.second}|${found.third}") }
                    found
                }
            } else {
                val (la, lo) = lastLocation() ?: return@runCatching cached
                Triple(la, lo, "")
            }
            val url = String.format(
                Locale.ROOT,
                "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code,is_day&daily=sunrise,sunset&timezone=auto&forecast_days=1",
                lat, lon,
            )
            WeatherCodes.parseForecast(get(url), place, now)?.also(::store) ?: cached
        }.getOrElse { cached }
    }
}
