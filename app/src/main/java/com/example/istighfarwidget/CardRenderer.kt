package com.example.istighfarwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object CardRenderer {
    const val DESIGN_W = 1036f

    fun withAlpha(color: Int, percent: Int): Int =
        Color.argb(percent.coerceIn(0, 100) * 255 / 100, Color.red(color), Color.green(color), Color.blue(color))

    /** Arabic harakat / Quranic marks. */
    fun isMark(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == '\u0670' ||
            c in '\u06D6'..'\u06DC' || c in '\u06DF'..'\u06E4' ||
            c == '\u06E7' || c == '\u06E8' || c in '\u06EA'..'\u06ED'

    fun render(ctx: Context, st: Style, entry: TextEntry?, widthPx: Int): Bitmap {
        val dh = st.cardHeight.toFloat()
        val scale = widthPx / DESIGN_W
        val bmp = Bitmap.createBitmap(widthPx, max(1, Math.round(dh * scale)), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)

        // ---- card background + border ----
        val bw = st.borderWidth.toFloat()
        val rect = RectF(bw / 2f, bw / 2f, DESIGN_W - bw / 2f, dh - bw / 2f)
        val radius = min(st.cornerRadius.toFloat(), min(rect.width(), rect.height()) / 2f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(st.bgColor, st.bgAlpha) }
        c.drawRoundRect(rect, radius, radius, fill)
        if (bw > 0f && st.borderAlpha > 0) {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = bw
                color = withAlpha(st.borderColor, st.borderAlpha)
            }
            c.drawRoundRect(rect, radius, radius, stroke)
        }

        // ---- text ----
        val lines = entry?.body?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        if (lines.isEmpty()) return bmp

        val two = st.columns == 2 && lines.size >= 2
        val padX = 44f
        val padY = 34f + bw
        val gap = 44f
        val colW = if (two) (DESIGN_W - 2 * padX - gap) / 2f else DESIGN_W - 2 * padX
        val rightCount = if (two) (lines.size + 1) / 2 else lines.size
        val rows = max(1, rightCount)
        val rowH = (dh - 2 * padY) / rows

        val base = TextPaint(Paint.ANTI_ALIAS_FLAG)
        base.typeface = Fonts.typeface(ctx, st.fontKey, st.bold)
        var size = min(st.fontSize.toFloat(), rowH / 1.35f)
        repeat(3) {
            base.textSize = size
            val maxW = lines.maxOf { base.measureText(it) }
            if (maxW > colW) size = size * colW / maxW * 0.98f
        }
        size = max(size, 8f)
        base.textSize = size

        fun drawLine(i: Int, text: String, rowIdx: Int, rightEdge: Float) {
            val hl = st.highlightLast && lines.size >= 2 && i == lines.size - 1
            val textCol = if (hl) st.highlightColor else st.textColor
            val markCol = if (hl) st.highlightColor else st.diacColor
            val sp = SpannableString(text)
            if (markCol != textCol) {
                for (idx in text.indices) {
                    if (isMark(text[idx])) {
                        sp.setSpan(ForegroundColorSpan(markCol), idx, idx + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
            }
            val p = TextPaint(base)
            p.color = textCol
            p.setShadowLayer(4f, 0f, 2f, Color.argb(200, 0, 0, 0))
            val w = ceil(colW).toInt()
            val layout = StaticLayout.Builder.obtain(sp, 0, sp.length, p, w)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)       // RTL paragraph -> right aligned
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()
            c.save()
            c.translate(rightEdge - w, padY + rowIdx * rowH + (rowH - layout.height) / 2f)
            layout.draw(c)
            c.restore()
        }

        val rightEdge = DESIGN_W - padX
        val leftEdge = padX + colW
        lines.forEachIndexed { i, t ->
            if (!two || i < rightCount) drawLine(i, t, i, rightEdge)
            else drawLine(i, t, i - rightCount, leftEdge)
        }

        // ---- center divider with diamonds ----
        if (two && st.showDivider) {
            val col = withAlpha(st.borderColor, max(st.borderAlpha, 60))
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; strokeWidth = 2f }
            val x = DESIGN_W / 2f
            val top = 40f + bw
            val bottom = dh - 40f - bw
            c.drawLine(x, top, x, bottom, lp)
            val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(st.borderColor, 100) }
            for (y in floatArrayOf(top, (top + bottom) / 2f, bottom)) {
                val path = Path().apply {
                    moveTo(x, y - 8f); lineTo(x + 8f, y); lineTo(x, y + 8f); lineTo(x - 8f, y); close()
                }
                c.drawPath(path, dp)
            }
        }
        return bmp
    }
}
