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
