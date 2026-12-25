package com.reewaaz.tonal.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class CityResult(
    val name: String,
    val admin1: String = "",
    val country: String = "",
    val countryCode: String = "",
    val latitude: Double,
    val longitude: Double,
) {
    val subtitle: String
        get() = listOf(admin1, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
}

enum class SkyIcon { CLEAR, PARTLY, CLOUDY, FOG, DRIZZLE, RAIN, SNOW, STORM }

val WeatherPresets: List<CityResult> = listOf(
    CityResult("Kathmandu", "Bagmati", "Nepal", "NP", 27.7172, 85.3240),
    CityResult("Pokhara", "Gandaki", "Nepal", "NP", 28.2096, 83.9856),
    CityResult("New Delhi", "Delhi", "India", "IN", 28.6139, 77.2090),
    CityResult("London", "England", "United Kingdom", "GB", 51.5074, -0.1278),
    CityResult("New York", "New York", "United States", "US", 40.7128, -74.0060),
    CityResult("Tokyo", "Tokyo", "Japan", "JP", 35.6762, 139.6503),
    CityResult("Sydney", "New South Wales", "Australia", "AU", -33.8688, 151.2093),
    CityResult("Dubai", "Dubai", "United Arab Emirates", "AE", 25.2048, 55.2708),
    CityResult("Singapore", "", "Singapore", "SG", 1.3521, 103.8198),
    CityResult("Paris", "Île-de-France", "France", "FR", 48.8566, 2.3522),
)

/** Open-Meteo needs no API key: geocoding for the city picker, forecast for the widget. */
object WeatherRepository {
    private const val GEOCODE = "https://geocoding-api.open-meteo.com/v1/search"
    private const val FORECAST = "https://api.open-meteo.com/v1/forecast"

    suspend fun searchCities(query: String): List<CityResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val url = "$GEOCODE?name=${URLEncoder.encode(trimmed, "UTF-8")}&count=6&language=en&format=json"
        val body = httpGet(url)
        val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                add(
                    CityResult(
                        name = item.optString("name"),
                        admin1 = item.optString("admin1"),
                        country = item.optString("country"),
                        countryCode = item.optString("country_code").uppercase(),
                        latitude = item.optDouble("latitude"),
                        longitude = item.optDouble("longitude"),
                    )
                )
            }
        }
    }

    suspend fun fetchWeather(latitude: Double, longitude: Double, cityLabel: String): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val url = "$FORECAST?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1&wind_speed_unit=kmh"
            val root = JSONObject(httpGet(url))
            val current = root.optJSONObject("current")
                ?: throw IOException("The weather service returned an unexpected response.")
            val daily = root.optJSONObject("daily")
            WeatherSnapshot(
                tempC = current.optDouble("temperature_2m"),
                feelsLikeC = current.optDouble("apparent_temperature"),
                highC = daily?.optJSONArray("temperature_2m_max")?.optDouble(0) ?: Double.NaN,
                lowC = daily?.optJSONArray("temperature_2m_min")?.optDouble(0) ?: Double.NaN,
                code = current.optInt("weather_code"),
                isDay = current.optInt("is_day", 1) == 1,
                windKmh = current.optDouble("wind_speed_10m"),
                humidity = current.optInt("relative_humidity_2m"),
                fetchedAt = System.currentTimeMillis(),
                cityLabel = cityLabel,
            )
        }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Tonal/1.0 (Android)")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("Weather service responded with HTTP $code.")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Foggy"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61 -> "Light rain"
    63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71 -> "Light snow"
    73 -> "Snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80 -> "Rain showers"
    81 -> "Rain showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm"
    else -> "Current conditions"
}

fun skyIcon(code: Int, isDay: Boolean): SkyIcon = when (code) {
    0, 1 -> if (isDay) SkyIcon.CLEAR else SkyIcon.CLEAR
    2 -> SkyIcon.PARTLY
    3 -> SkyIcon.CLOUDY
    45, 48 -> SkyIcon.FOG
    51, 53, 55, 56, 57 -> SkyIcon.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> SkyIcon.RAIN
    71, 73, 75, 77, 85, 86 -> SkyIcon.SNOW
    95, 96, 99 -> SkyIcon.STORM
    else -> SkyIcon.CLOUDY
}

fun convertTemp(celsius: Double, units: TempUnits): Int {
    if (celsius.isNaN()) return 0
    val value = if (units == TempUnits.FAHRENHEIT) celsius * 9.0 / 5.0 + 32.0 else celsius
    return value.roundToInt()
}

fun convertWind(kmh: Double, units: TempUnits): Int {
    if (kmh.isNaN()) return 0
    val value = if (units == TempUnits.FAHRENHEIT) kmh * 0.621371 else kmh
    return value.roundToInt()
}

fun simulatedWeather(): WeatherSnapshot = WeatherSnapshot(
    tempC = 22.0,
    feelsLikeC = 23.0,
    highC = 25.0,
    lowC = 13.0,
    code = 2,
    isDay = true,
    windKmh = 9.0,
    humidity = 58,
    fetchedAt = System.currentTimeMillis(),
    cityLabel = "Kathmandu",
)
