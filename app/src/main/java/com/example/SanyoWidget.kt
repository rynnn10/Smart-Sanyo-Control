package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Widget layar utama: level air dan tombol pompa. Datanya dari status MQTT yang diterima SanyoService. */
class SanyoWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = render(context)

    companion object {
        const val PREF = "widget"

        fun update(context: Context, level: Int, pump: Boolean) {
            val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val berubah = level != p.getInt("level", -2) || pump != p.getBoolean("pump", false)
            p.edit().putInt("level", level).putBoolean("pump", pump).putLong("at", System.currentTimeMillis()).apply()
            if (berubah) render(context) // status datang tiap 3 detik; gambar ulang hanya bila berubah
        }

        private fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SanyoWidget::class.java))
            if (ids.isEmpty()) return
            val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val level = p.getInt("level", -1)
            val pump = p.getBoolean("pump", false)
            val views = RemoteViews(context.packageName, R.layout.widget_sanyo)
            views.setTextViewText(R.id.widget_level, if (level < 0) "--%" else "$level%")
            views.setTextViewText(R.id.widget_button, if (pump) "Matikan Pompa" else "Nyalakan Pompa")
            var flags = PendingIntent.FLAG_UPDATE_CURRENT
            if (android.os.Build.VERSION.SDK_INT >= 23) flags = flags or PendingIntent.FLAG_IMMUTABLE
            val toggle = Intent(context, SanyoService::class.java).apply { action = SanyoService.ACTION_TOGGLE_PUMP }
            views.setOnClickPendingIntent(R.id.widget_button,
                if (android.os.Build.VERSION.SDK_INT >= 26) PendingIntent.getForegroundService(context, 1, toggle, flags)
                else PendingIntent.getService(context, 1, toggle, flags))
            views.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(context, 2, Intent(context, MainActivity::class.java), flags))
            manager.updateAppWidget(ids, views)
        }
    }
}
