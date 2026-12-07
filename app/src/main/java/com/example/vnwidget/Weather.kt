package com.example.vnwidget

import android.content.Context
import android.content.SharedPreferences
import java.net.HttpURLConnection
import java.net.URL

object Weather {
    const val PREFS = "vnwidget"

    fun fetch(c: Context, force: Boolean) {
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        // Tự cập nhật vị trí theo GPS (nếu bật và đã cấp quyền)
        if (p.getBoolean("auto_gps", false)) {
            try {
                val loc = Gps.lastKnown(c)
                if (loc != null) Gps.applyLocation(c, loc, false)
            } catch (e: Exception) {
            }
        }
        if (!force && now - p.getLong("last", 0) < 10 * 60 * 1000) return
        val lat = p.getString("lat", "21.2383")
        val lon = p.getString("lon", "106.1427")
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,relative_humidity_2m,apparent_temperature,wind_speed_10m" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max,sunrise,sunset" +
            "&timezone=auto&forecast_days=7"
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 10000
        try {
            val body = conn.inputStream.bufferedReader().readText()
            p.edit().putString("wjson", body).putLong("last", now).apply()
        } finally {
            conn.disconnect()
        }
        try {
            fetchAir(p, lat, lon)
        } catch (e: Exception) {
        }
    }

    /** Chất lượng không khí (chỉ số AQI theo chuẩn Mỹ) từ Open-Meteo, miễn phí, không cần khóa API. */
    private fun fetchAir(p: SharedPreferences, lat: String?, lon: String?) {
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon" +
            "&current=us_aqi,pm2_5,pm10&timezone=auto"
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        try {
            val body = conn.inputStream.bufferedReader().readText()
            p.edit().putString("ajson", body).apply()
        } finally {
            conn.disconnect()
        }
    }

    fun icon(code: Int) = when (code) {
        0 -> "☀️"; 1, 2 -> "⛅"; 3 -> "☁️"; 45, 48 -> "🌫️"
        in 51..57 -> "🌦️"; in 61..67 -> "🌧️"; in 71..77 -> "❄️"
        in 80..82 -> "🌦️"; 85, 86 -> "❄️"; in 95..99 -> "⛈️"; else -> "🌡️"
    }

    fun desc(code: Int) = when (code) {
        0 -> "Trời quang"; 1 -> "Ít mây"; 2 -> "Có mây rải rác"; 3 -> "Nhiều mây"
        45, 48 -> "Sương mù"; in 51..57 -> "Mưa phùn"; in 61..65 -> "Mưa"; 66, 67 -> "Mưa lạnh"
        in 71..77 -> "Tuyết"; in 80..82 -> "Mưa rào"; 85, 86 -> "Tuyết rơi"; in 95..99 -> "Dông"
        else -> "Không rõ"
    }
}
