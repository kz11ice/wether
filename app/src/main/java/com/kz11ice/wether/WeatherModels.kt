package com.kz11ice.wether

data class HourlyPoint(
    val hourLabel: String,
    val tempC: Double,
    val precipProb: Int,
    val weatherCode: Int
)

data class WeatherCache(
    val updatedEpochMs: Long,
    val tempNowC: Double,
    val feelsLikeC: Double,
    val weatherCode: Int,
    val sunsetLabel: String,
    val sunProgress: Float,
    val hourly12: List<HourlyPoint>
)

fun weatherLabel(code: Int): String = when (code) {
    0 -> "快晴"
    1, 2 -> "晴れ時々曇り"
    3 -> "曇り"
    45, 48 -> "霧"
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> "雨"
    71, 73, 75, 77, 85, 86 -> "雪"
    95, 96, 99 -> "雷雨"
    else -> "不明"
}

fun weatherSymbol(code: Int): String = when (code) {
    0 -> "☀"
    1, 2 -> "⛅"
    3, 45, 48 -> "☁"
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧"
    71, 73, 75, 77, 85, 86 -> "❄"
    95, 96, 99 -> "⛈"
    else -> "☁"
}
