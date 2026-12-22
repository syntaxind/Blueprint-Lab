package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches live weather from Open-Meteo (no API key required) and caches the latest reading
 * locally so widgets always render cleanly even offline on HyperOS 3.
 */
class WeatherRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(WEATHER_PREFS, Context.MODE_PRIVATE)

    fun getCachedWeather(cityName: String): WeatherSnapshot {
        val cachedCity = prefs.getString(KEY_CITY, null)
        if (cachedCity != null) {
            return WeatherSnapshot(
                cityName = cachedCity,
                temperatureC = java.lang.Double.longBitsToDouble(
                    prefs.getLong(KEY_TEMP, java.lang.Double.doubleToRawLongBits(21.0))
                ),
                humidityPercent = prefs.getInt(KEY_HUMIDITY, 58),
                windSpeedKmh = java.lang.Double.longBitsToDouble(
                    prefs.getLong(KEY_WIND, java.lang.Double.doubleToRawLongBits(12.0))
                ),
                weatherCode = prefs.getInt(KEY_CODE, 2),
                isDay = prefs.getBoolean(KEY_IS_DAY, true),
                updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
                isFallback = prefs.getBoolean(KEY_IS_FALLBACK, false),
            )
        }
        return WeatherSnapshot(
            cityName = cityName,
            temperatureC = 21.0,
            humidityPercent = 58,
            windSpeedKmh = 12.0,
            weatherCode = 2,
            isDay = true,
            updatedAtMillis = 0L,
            isFallback = true,
        )
    }

    suspend fun fetchAndCacheWeather(
        cityName: String,
        latitude: Double,
        longitude: Double,
    ): WeatherSnapshot = withContext(Dispatchers.IO) {
        try {
            val response = OpenMeteoClient.forecastApi.getCurrentWeather(
                latitude = latitude,
                longitude = longitude,
            )
            val current = response.current ?: throw IllegalStateException("Empty forecast payload")
            val snapshot = WeatherSnapshot(
                cityName = cityName,
                temperatureC = current.temperature2m,
                humidityPercent = current.relativeHumidity2m,
                windSpeedKmh = current.windSpeed10m,
                weatherCode = current.weatherCode,
                isDay = current.isDay == 1,
                updatedAtMillis = System.currentTimeMillis(),
                isFallback = false,
            )
            persistSnapshot(snapshot)
            snapshot
        } catch (_: Exception) {
            getCachedWeather(cityName).copy(cityName = cityName, isFallback = true)
        }
    }

    suspend fun searchCities(query: String): List<CityResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        try {
            val resp = OpenMeteoClient.geocodingApi.searchCity(trimmed)
            resp.results.orEmpty().map { dto ->
                CityResult(
                    name = dto.name,
                    region = dto.admin1.orEmpty(),
                    country = dto.country.orEmpty(),
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSnapshot(snapshot: WeatherSnapshot) {
        prefs.edit()
            .putString(KEY_CITY, snapshot.cityName)
            .putLong(KEY_TEMP, java.lang.Double.doubleToRawLongBits(snapshot.temperatureC))
            .putInt(KEY_HUMIDITY, snapshot.humidityPercent)
            .putLong(KEY_WIND, java.lang.Double.doubleToRawLongBits(snapshot.windSpeedKmh))
            .putInt(KEY_CODE, snapshot.weatherCode)
            .putBoolean(KEY_IS_DAY, snapshot.isDay)
            .putLong(KEY_UPDATED_AT, snapshot.updatedAtMillis)
            .putBoolean(KEY_IS_FALLBACK, snapshot.isFallback)
            .apply()
    }

    companion object {
        private const val WEATHER_PREFS = "blueprint_weather_cache"
        private const val KEY_CITY = "city"
        private const val KEY_TEMP = "temp"
        private const val KEY_HUMIDITY = "humidity"
        private const val KEY_WIND = "wind"
        private const val KEY_CODE = "code"
        private const val KEY_IS_DAY = "is_day"
        private const val KEY_UPDATED_AT = "updated_at"
        private const val KEY_IS_FALLBACK = "is_fallback"
    }
}
