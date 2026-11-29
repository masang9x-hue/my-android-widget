package com.example.vnwidget

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import java.util.Locale

/** Lấy vị trí bằng LocationManager của Android (không cần Google Play Services, chạy trên mọi hãng). */
object Gps {
    fun hasForeground(c: Context): Boolean =
        c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasBackground(c: Context): Boolean =
        Build.VERSION.SDK_INT < 29 ||
            c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun lastKnown(c: Context): Location? {
        if (!hasForeground(c)) return null
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var best: Location? = null
        try {
            for (p in lm.getProviders(true)) {
                val l = lm.getLastKnownLocation(p)
                val b = best
                if (l != null && (b == null || l.time > b.time)) best = l
            }
        } catch (e: Exception) {
        }
        return best
    }

    /** Lấy vị trí hiện tại (khi ứng dụng đang mở). Kết quả trả về trên luồng chính. */
    fun current(c: Context, onResult: (Location?) -> Unit) {
        if (!hasForeground(c)) {
            onResult(null)
            return
        }
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(lastKnown(c))
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, c.mainExecutor) { loc -> onResult(loc ?: lastKnown(c)) }
            } else {
                lm.requestSingleUpdate(provider, object : LocationListener {
                    override fun onLocationChanged(location: Location) { onResult(location) }
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            onResult(lastKnown(c))
        }
    }

    fun fmt(v: Double): String = String.format(Locale.US, "%.4f", v)

    /** Đổi toạ độ thành tên địa điểm (cần mạng; nếu thất bại trả về "Vị trí GPS"). */
    fun placeName(c: Context, lat: Double, lon: Double): String {
        try {
            if (Geocoder.isPresent()) {
                @Suppress("DEPRECATION")
                val list = Geocoder(c, Locale("vi", "VN")).getFromLocation(lat, lon, 1)
                if (list != null && list.isNotEmpty()) {
                    val a = list[0]
                    val n = a.subLocality ?: a.locality ?: a.subAdminArea ?: a.adminArea
                    if (!n.isNullOrEmpty()) return n
                }
            }
        } catch (e: Exception) {
        }
        return "Vị trí GPS"
    }

    /** Lưu toạ độ mới vào cài đặt; chỉ đổi tên địa điểm khi di chuyển xa hơn 3 km (hoặc forceName). */
    fun applyLocation(c: Context, loc: Location, forceName: Boolean) {
        val p = c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)
        val oldLat = p.getString("lat", null)?.toDoubleOrNull()
        val oldLon = p.getString("lon", null)?.toDoubleOrNull()
        var moved = true
        if (oldLat != null && oldLon != null) {
            val r = FloatArray(1)
            Location.distanceBetween(oldLat, oldLon, loc.latitude, loc.longitude, r)
            moved = r[0] > 3000f
        }
        val name = if (forceName || moved) placeName(c, loc.latitude, loc.longitude) else null
        val ed = p.edit()
        ed.putString("lat", fmt(loc.latitude))
        ed.putString("lon", fmt(loc.longitude))
        if (name != null) ed.putString("name", name)
        if (moved) ed.putLong("last", 0L)
        ed.apply()
    }
}
