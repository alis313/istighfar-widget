package com.example.istighfarwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Shows the card rendered from the app settings. Tapping the widget does nothing
 * (it never opens the app); settings are changed from the app icon.
 */
class IstighfarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        push(context, manager, ids)
    }

    companion object {
        const val ACTION_NOOP = "com.example.istighfarwidget.NOOP"

        fun updateAll(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, IstighfarWidget::class.java))
            if (ids.isNotEmpty()) push(ctx, m, ids)
        }

        private fun push(ctx: Context, m: AppWidgetManager, ids: IntArray) {
            val st = Prefs.loadStyle(ctx)
            val entry = Prefs.activeEntry(ctx)
            val bmp = try {
                CardRenderer.render(ctx, st, entry, st.quality)
            } catch (t: Throwable) {
                CardRenderer.render(ctx, st, entry, 600)
            }
            val noop = PendingIntent.getBroadcast(
                ctx, 0,
                Intent(ctx, IstighfarWidget::class.java).setAction(ACTION_NOOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            for (id in ids) {
                val rv = RemoteViews(ctx.packageName, R.layout.widget_istighfar)
                rv.setImageViewBitmap(R.id.card, bmp)
                rv.setOnClickPendingIntent(R.id.card, noop)
                m.updateAppWidget(id, rv)
            }
        }
    }
}
