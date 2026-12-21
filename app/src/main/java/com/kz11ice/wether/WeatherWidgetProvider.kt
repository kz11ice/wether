package com.kz11ice.wether

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object WeatherStore {
    private const val PREFS = "wether_cache"
    private const val KEY_JSON = "cache_json"

    fun save(context: Context, data: WeatherCache) {
        val arr = JSONArray()
        data.hourly12.forEach { p ->
            arr.put(JSONObject().apply {
                put("h", p.hourLabel)
                put("t", p.tempC)
                put("p", p.precipProb)
                put("c", p.weatherCode)
            })
        }
        val obj = JSONObject().apply {
            put("updated", data.updatedEpochMs)
            put("temp", data.tempNowC)
            put("feels", data.feelsLikeC)
            put("code", data.weatherCode)
            put("sunset", data.sunsetLabel)
            put("sunProg", data.sunProgress.toDouble())
            put("hourly", arr)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, obj.toString())
            .apply()
    }

    fun load(context: Context): WeatherCache? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("hourly") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        HourlyPoint(
                            hourLabel = item.optString("h", "--時"),
                            tempC = item.optDouble("t", 0.0),
                            precipProb = item.optInt("p", 0),
                            weatherCode = item.optInt("c", 3)
                        )
                    )
                }
            }
            WeatherCache(
                updatedEpochMs = obj.optLong("updated", 0L),
                tempNowC = obj.optDouble("temp", 0.0),
                feelsLikeC = obj.optDouble("feels", 0.0),
                weatherCode = obj.optInt("code", 3),
                sunsetLabel = obj.optString("sunset", "日没 --:--"),
                sunProgress = obj.optDouble("sunProg", 0.5).toFloat(),
                hourly12 = list
            )
        }.getOrNull()
    }
}

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
        runCatching {
            WeatherSyncWorker.enqueuePeriodic(context)
            WeatherSyncWorker.enqueueNow(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            runCatching { WeatherSyncWorker.enqueueNow(context) }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.kz11ice.wether.ACTION_REFRESH"

        fun updateWidgets(context: Context, mgr: AppWidgetManager, widgetIds: IntArray) {
            val now = LocalDateTime.now(ZoneId.of("Asia/Tokyo"))
            val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
            val dateStr = now.format(DateTimeFormatter.ofPattern("MM/dd (E)", Locale.JAPANESE))
            val cache = runCatching { WeatherStore.load(context) }.getOrNull()

            val refreshIntent = Intent(context, WeatherWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val pendingRefresh = PendingIntent.getBroadcast(
                context,
                0,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in widgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_weather)
                runCatching {
                    views.setTextViewText(R.id.tv_time, timeStr)
                    views.setTextViewText(R.id.tv_date, dateStr)
                    views.setOnClickPendingIntent(R.id.widget_root, pendingRefresh)

                    if (cache != null) {
                        views.setTextViewText(R.id.tv_sunset, cache.sunsetLabel)
                        views.setTextViewText(R.id.tv_icon_now, weatherSymbol(cache.weatherCode))
                        views.setTextViewText(R.id.tv_temp_now, "${cache.tempNowC.roundToInt()}°")
                        views.setTextViewText(R.id.tv_feels, "体感 ${cache.feelsLikeC.roundToInt()}°")
                        views.setTextViewText(R.id.tv_place, "Sanda · ${weatherLabel(cache.weatherCode)}")

                        val sunBmp = ChartRenderer.renderSunBar(cache.sunProgress, width = 360, height = 24)
                        views.setImageViewBitmap(R.id.iv_sun_bar, sunBmp)

                        if (cache.hourly12.size >= 2) {
                            val chartBmp = ChartRenderer.renderHourlyChart(cache.hourly12, width = 320, height = 140)
                            views.setImageViewBitmap(R.id.iv_temp_chart, chartBmp)
                        }

                        if (cache.hourly12.size >= 3) {
                            views.setTextViewText(R.id.tv_axis_mid, cache.hourly12[cache.hourly12.size / 2].hourLabel)
                            views.setTextViewText(R.id.tv_axis_end, cache.hourly12.last().hourLabel)
                        }

                        val timeIds = listOf(R.id.h1_time, R.id.h2_time, R.id.h3_time, R.id.h4_time, R.id.h5_time)
                        val iconIds = listOf(R.id.h1_icon, R.id.h2_icon, R.id.h3_icon, R.id.h4_icon, R.id.h5_icon)
                        val tempIds = listOf(R.id.h1_temp, R.id.h2_temp, R.id.h3_temp, R.id.h4_temp, R.id.h5_temp)

                        for (i in 0 until 5) {
                            val pt = cache.hourly12.getOrNull(i + 1) ?: cache.hourly12.getOrNull(i)
                            if (pt != null) {
                                views.setTextViewText(timeIds[i], pt.hourLabel)
                                views.setTextViewText(iconIds[i], weatherSymbol(pt.weatherCode))
                                views.setTextViewText(tempIds[i], "${pt.tempC.roundToInt()}°")
                            }
                        }
                    } else {
                        views.setImageViewBitmap(
                            R.id.iv_sun_bar,
                            ChartRenderer.renderSunBar(0.5f, width = 360, height = 24)
                        )
                    }
                }

                runCatching { mgr.updateAppWidget(id, views) }
            }
        }
    }
}
