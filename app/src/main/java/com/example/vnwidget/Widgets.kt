package com.example.vnwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.os.Bundle
import android.content.Context
import android.content.Intent

open class BaseWidget : AppWidgetProvider() {
    companion object {
        const val ACTION_REFRESH = "com.example.vnwidget.REFRESH"

        fun refreshAll(c: Context) {
            val classes = listOf<Class<*>>(Widget4x3::class.java, Widget4x2::class.java,
                Widget4x1::class.java, Widget2x1::class.java)
            for (cls in classes) {
                c.sendBroadcast(Intent(c, cls).setAction(ACTION_REFRESH))
            }
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, m: AppWidgetManager, id: Int, newOptions: Bundle) {
        super.onAppWidgetOptionsChanged(context, m, id, newOptions)
        Renderer.updateAll(context)
    }

    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) {
        Renderer.updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                Renderer.updateAll(context)
            AppWidgetManager.ACTION_APPWIDGET_UPDATE, ACTION_REFRESH -> {
                val force = intent.action == ACTION_REFRESH
                val pr = goAsync()
                Thread {
                    try { Weather.fetch(context, force) } catch (_: Exception) {}
                    try { Renderer.updateAll(context) } finally { pr.finish() }
                }.start()
            }
        }
    }
}

class Widget4x3 : BaseWidget()
class Widget4x2 : BaseWidget()
class Widget4x1 : BaseWidget()
class Widget2x1 : BaseWidget()
