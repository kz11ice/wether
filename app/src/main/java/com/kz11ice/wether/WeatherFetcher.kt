package com.kz11ice.wether

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

object WeatherFetcher {
    // 兵庫県三田市付近（固定座標・GPS権限なし）
    private const val LAT = 34.888
    private const val LON = 135.217

    fun fetch(): WeatherCache? {
        val urlStr =
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$LAT&longitude=$LON" +
                "&current=temperature_2m,apparent_temperature,weather_code" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=sunset" +
                "&timezone=Asia%2FTokyo&forecast_days=2"

        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
        }

        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            parse(body)
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(jsonText: String): WeatherCache? {
        val root = JSONObject(jsonText)
        val current = root.optJSONObject("current") ?: return null
        val hourly = root.optJSONObject("hourly") ?: return null
        val daily = root.optJSONObject("daily") ?: return null

        val tempNow = current.optDouble("temperature_2m", Double.NaN)
        if (tempNow.isNaN()) return null
        val feels = current.optDouble("apparent_temperature", tempNow)
        val codeNow = current.optInt("weather_code", 3)

        val times = hourly.optJSONArray("time") ?: return null
        val temps = hourly.optJSONArray("temperature_2m") ?: return null
        val probs = hourly.optJSONArray("precipitation_probability")
        val codes = hourly.optJSONArray("weather_code")

        val zone = ZoneId.of("Asia/Tokyo")
        val now = LocalDateTime.now(zone)
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME

        var startIdx = 0
        for (i in 0 until times.length()) {
            val tStr = times.optString(i)
            val dt = runCatching { LocalDateTime.parse(tStr, fmt) }.getOrNull() ?: continue
            if (!dt.isBefore(now.withMinute(0).withSecond(0).withNano(0))) {
                startIdx = i
                break
            }
        }

        val points = mutableListOf<HourlyPoint>()
        val endIdx = minOf(times.length(), startIdx + 12)
        for (i in startIdx until endIdx) {
            val tStr = times.optString(i)
            val hourLabel = tStr.substringAfter("T").take(2) + "時"
            val tVal = temps.optDouble(i, tempNow)
            val pVal = probs?.optInt(i, 0) ?: 0
            val cVal = codes?.optInt(i, codeNow) ?: codeNow
            points.add(HourlyPoint(hourLabel, tVal, pVal, cVal))
        }

        val sunsets = daily.optJSONArray("sunset")
        val sunsetRaw = sunsets?.optString(0) ?: ""
        val sunsetTime = sunsetRaw.substringAfter("T").take(5).ifEmpty { "--:--" }

        // 日の出を6:00仮定で簡易日照進行度（0f..1f）を算出
        val minutesNow = now.hour * 60 + now.minute
        val sunriseMin = 6 * 60 + 50
        val sunsetParts = sunsetTime.split(":")
        val sunsetMin = if (sunsetParts.size == 2) {
            (sunsetParts[0].toIntOrNull() ?: 16) * 60 + (sunsetParts[1].toIntOrNull() ?: 50)
        } else {
            16 * 60 + 50
        }
        val progress = ((minutesNow - sunriseMin).toFloat() / (sunsetMin - sunriseMin).coerceAtLeast(1))
            .coerceIn(0f, 1f)

        return WeatherCache(
            updatedEpochMs = System.currentTimeMillis(),
            tempNowC = tempNow,
            feelsLikeC = feels,
            weatherCode = codeNow,
            sunsetLabel = "日没 $sunsetTime",
            sunProgress = progress,
            hourly12 = points.map { it.copy(tempC = it.tempC.roundToInt().toDouble()) }
        )
    }
}
