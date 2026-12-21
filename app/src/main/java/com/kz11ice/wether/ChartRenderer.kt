package com.kz11ice.wether

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader

object ChartRenderer {
    fun renderSunBar(progress: Float, width: Int = 640, height: Int = 36): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cy = height / 2f
        val pad = 12f
        val barW = width - pad * 2f
        val dotX = pad + barW * progress.coerceIn(0f, 1f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#557D9BB8")
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCEEFF")
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55F4C16D")
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5C469")
        }

        c.drawLine(pad, cy, width - pad, cy, trackPaint)
        c.drawLine(pad, cy, dotX, cy, activePaint)
        c.drawCircle(dotX, cy, height * 0.44f, glowPaint)
        c.drawCircle(dotX, cy, height * 0.24f, dotPaint)
        return bmp
    }

    fun renderHourlyChart(points: List<HourlyPoint>, width: Int = 520, height: Int = 220): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (points.size < 2) return bmp

        val barAreaH = height * 0.24f
        val lineTop = 18f
        val lineBottom = height - barAreaH - 12f
        val padX = 10f
        val usableW = width - padX * 2f
        val stepX = usableW / (points.size - 1).coerceAtLeast(1)

        val minT = points.minOf { it.tempC }
        val maxT = points.maxOf { it.tempC }
        val spanT = (maxT - minT).coerceAtLeast(2.0)

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#88A9D2FF")
            strokeWidth = (usableW / points.size * 0.36f).coerceIn(4f, 14f)
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(padX, height - 4f, width - padX, height - 4f, Paint().apply {
            color = Color.parseColor("#449AC4F5")
            strokeWidth = 2f
        })

        points.forEachIndexed { idx, p ->
            val ratio = (p.precipProb.coerceIn(0, 100)) / 100f
            val x = padX + idx * stepX
            val barH = (barAreaH * ratio).coerceAtLeast(if (p.precipProb > 0) 6f else 0f)
            if (barH > 0f) {
                c.drawLine(x, height - 6f, x, height - 6f - barH, barPaint)
            }
        }

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, p ->
            val x = padX + idx * stepX
            val norm = ((p.tempC - minT) / spanT).toFloat().coerceIn(0f, 1f)
            val y = lineBottom - norm * (lineBottom - lineTop)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, lineBottom)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(padX + (points.size - 1) * stepX, lineBottom)
        fillPath.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, lineTop, 0f, lineBottom,
                Color.parseColor("#669AC4F5"),
                Color.parseColor("#059AC4F5"),
                Shader.TileMode.CLAMP
            )
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCEEFF")
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        c.drawPath(fillPath, fillPaint)
        c.drawPath(linePath, strokePaint)
        return bmp
    }
}
