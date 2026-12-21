package com.kz11ice.wether

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val now = LocalDateTime.now(ZoneId.of("Asia/Tokyo"))
        val timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm"))
        val dateStr = now.format(DateTimeFormatter.ofPattern("MM/dd (E)", Locale.JAPANESE))

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setTextViewText(R.id.tv_time, timeStr)
            views.setTextViewText(R.id.tv_date, dateStr)
            views.setTextViewText(R.id.tv_temp_now, "6°")
            views.setTextViewText(R.id.tv_feels, "体感 1°")
            views.setTextViewText(R.id.tv_place, "Sanda · テスト")
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
