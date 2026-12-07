package com.example.istighfarwidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.widget.RemoteViews

/**
 * Draws the istighfar card into a bitmap (same geometry as the wallpaper design) and shows it
 * in an ImageView. Drawing with StaticLayout + a bundled Typeface keeps the Arabic shaping,
 * diacritics and font identical on every launcher.
 */
class IstighfarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val bmp = renderCard(context)
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_istighfar)
            views.setImageViewBitmap(R.id.card, bmp)
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        // Right column = lines 1-4, left column = lines 5-8 (Arabic reading order: right first).
        private val RIGHT = listOf("أَسْتَغْفِرُ اللَّهَ الَّذِي", "لَا إِلَهَ إِلَّا هُوَ", "الرَّحْمَٰنُ الرَّحِيمُ", "الْحَيُّ الْقَيُّومُ")
        private val LEFT = listOf("بَدِيعُ السَّمَاوَاتِ وَالْأَرْضِ", "مِنْ جَمِيعِ ظُلْمِي وَجُرْمِي", "وَإِسْرَافِي عَلَى نَفْسِي", "وَأَتُوبُ إِلَيْهِ")

        private const val W = 1036
        private const val H = 532

        fun renderCard(context: Context): Bitmap {
            val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val cream = Color.rgb(251, 244, 222)
            val gold = Color.rgb(236, 199, 114)
            val goldLine = Color.argb(150, 214, 178, 104)

            // Card: semi-transparent fill + thin gold border
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(135, 8, 16, 14) }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 2f; color = Color.argb(115, 214, 178, 104)
            }
            val r = RectF(1f, 1f, W - 1f, H - 1f)
            c.drawRoundRect(r, 40f, 40f, fill)
            c.drawRoundRect(r, 40f, 40f, stroke)

            // Gold divider with three diamonds
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldLine; strokeWidth = 2f }
            val cx = 516f
            c.drawLine(cx, 44f, cx, H - 44f, line)
            val dia = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(226, 190, 112) }
            for (y in floatArrayOf(44f, H / 2f, H - 44f)) {
                val p = Path().apply { moveTo(cx, y - 8); lineTo(cx + 8, y); lineTo(cx, y + 8); lineTo(cx - 8, y); close() }
                c.drawPath(p, dia)
            }

            val font = context.resources.getFont(R.font.scheherazade_bold)
            fun column(lines: List<String>, rightEdge: Float, lastGold: Boolean) {
                val rowH = 108f
                lines.forEachIndexed { i, text ->
                    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = font; textSize = 51f
                        color = if (lastGold && i == lines.lastIndex) gold else cream
                        setShadowLayer(6f, 0f, 2f, Color.argb(230, 0, 0, 0))
                    }
                    val width = 470
                    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)            // RTL paragraph -> right-aligned
                        .setTextDirection(TextDirectionHeuristics.RTL)
                        .setIncludePad(false)
                        .build()
                    c.save()
                    c.translate(rightEdge - width, 50f + i * rowH + (rowH - layout.height) / 2f)
                    layout.draw(c)
                    c.restore()
                }
            }
            column(RIGHT, W - 40f, false)
            column(LEFT, 498f, true)
            return bmp
        }
    }
}
