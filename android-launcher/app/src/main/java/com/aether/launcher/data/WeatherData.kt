package com.aether.launcher.data

/** The sky outside, simplified from the forecast's weather codes. */
enum class Sky(val label: String) {
    CLEAR("Clear"),
    CLOUDY("Cloudy"),
    FOG("Fog"),
    DRIZZLE("Drizzle"),
    RAIN("Rain"),
    SNOW("Snow"),
    STORM("Storm"),
    ;

    val wet get() = this == DRIZZLE || this == RAIN || this == STORM
}

/** The weather right now where the phone is. */
data class WeatherNow(
    val sky: Sky,
    val tempC: Float,
    val isDay: Boolean,
    val sunrise: Long = 0L,
    val sunset: Long = 0L,
    val place: String = "",
    val fetchedAt: Long = 0L,
)

/**
 * The weather you picked yourself, as if it were real: a cold one for snow so the frost and
 * beanies come out, a mild one otherwise. Day from 7 am to 7 pm.
 */
fun pickedWeather(sky: Sky, hour: Int): WeatherNow = WeatherNow(
    sky = sky,
    tempC = when (sky) {
        Sky.SNOW -> -2f
        Sky.CLEAR -> 22f
        else -> 14f
    },
    isDay = hour in 7..18,
)

/** The real weather is only asked for when it's the one on screen. */
fun wantsRealWeather(s: LauncherSettings): Boolean = s.weatherFx && s.weatherSource == WeatherSource.REAL

/**
 * The weather to show on the screen and dress the buddies for: the real one, the one you
 * picked, or none. Notification weather draws itself; it isn't a sky the buddies dress for.
 */
fun shownWeather(s: LauncherSettings, real: WeatherNow?, hour: Int): WeatherNow? = when {
    !s.weatherFx -> null
    s.weatherSource == WeatherSource.REAL -> real
    s.weatherSource == WeatherSource.PICK -> pickedWeather(s.pickedSky, hour)
    else -> null
}

/** Turns Open-Meteo's answers into a [WeatherNow]. Plain Kotlin, so it's tested on its own. */
object WeatherCodes {
    /** WMO weather codes, as Open-Meteo reports them. */
    fun sky(code: Int): Sky = when (code) {
        0, 1 -> Sky.CLEAR
        2, 3 -> Sky.CLOUDY
        45, 48 -> Sky.FOG
        in 51..57 -> Sky.DRIZZLE
        in 61..67, in 80..82 -> Sky.RAIN
        in 71..77, 85, 86 -> Sky.SNOW
        in 95..99 -> Sky.STORM
        else -> Sky.CLOUDY
    }

    private fun number(json: String, key: String): Double? =
        Regex("\"$key\"\\s*:\\s*(-?[0-9.]+)").find(json)?.groupValues?.get(1)?.toDoubleOrNull()

    private fun firstString(json: String, key: String): String? =
        Regex("\"$key\"\\s*:\\s*\\[\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)
            ?: Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"").find(json)?.groupValues?.get(1)

    /** Local "2026-12-05T07:42" plus the UTC offset to epoch millis. */
    private fun localTime(s: String?, offsetSeconds: Long): Long {
        if (s == null) return 0L
        return runCatching {
            java.time.LocalDateTime.parse(s).toEpochSecond(java.time.ZoneOffset.ofTotalSeconds(offsetSeconds.toInt())) * 1000L
        }.getOrDefault(0L)
    }

    /**
     * Reads the forecast endpoint's answer. Only the "current" block is used for now, plus
     * today's sunrise and sunset.
     */
    fun parseForecast(json: String, place: String, now: Long): WeatherNow? {
        val current = json.substringAfter("\"current\"", "").substringBefore("}")
        if (current.isEmpty()) return null
        val temp = number(current, "temperature_2m") ?: return null
        val code = number(current, "weather_code")?.toInt() ?: return null
        val day = (number(current, "is_day") ?: 1.0) > 0.5
        val daily = json.substringAfter("\"daily\"", "")
        val offset = number(json, "utc_offset_seconds")?.toLong() ?: 0L
        return WeatherNow(
            sky = sky(code),
            tempC = temp.toFloat(),
            isDay = day,
            sunrise = localTime(firstString(daily, "sunrise"), offset),
            sunset = localTime(firstString(daily, "sunset"), offset),
            place = place,
            fetchedAt = now,
        )
    }

    /** The geocoder's first match: latitude, longitude and a display name. */
    fun parsePlace(json: String): Triple<Double, Double, String>? {
        val first = json.substringAfter("\"results\"", "").substringAfter("{", "").substringBefore("}")
        if (first.isEmpty()) return null
        val lat = number(first, "latitude") ?: return null
        val lon = number(first, "longitude") ?: return null
        val name = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"").find(first)?.groupValues?.get(1) ?: return null
        return Triple(lat, lon, name)
    }
}
