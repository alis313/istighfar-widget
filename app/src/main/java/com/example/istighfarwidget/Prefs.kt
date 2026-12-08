package com.example.istighfarwidget

import android.content.Context
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class TextEntry(var title: String, var body: String)

/** All look-and-feel settings of the card. Sizes are in "design pixels" (card is 1036 px wide). */
class Style {
    var fontKey: String = "scheherazade"
    var bold: Boolean = true
    var fontSize: Int = 51
    var textColor: Int = Color.rgb(251, 244, 222)
    var diacColor: Int = Color.rgb(251, 244, 222)
    var highlightLast: Boolean = true
    var highlightColor: Int = Color.rgb(236, 199, 114)
    var bgColor: Int = Color.rgb(8, 16, 14)
    var bgAlpha: Int = 53          // percent opaque
    var borderColor: Int = Color.rgb(214, 178, 104)
    var borderAlpha: Int = 45      // percent opaque
    var borderWidth: Int = 2
    var cornerRadius: Int = 40
    var columns: Int = 2
    var cardHeight: Int = 532
    var showDivider: Boolean = true
    var quality: Int = 900         // bitmap width in px sent to the launcher
}

object Prefs {
    private const val FILE = "istighfar_widget"

    val DEFAULT_BODY = listOf(
        "أَسْتَغْفِرُ اللَّهَ الَّذِي",
        "لَا إِلَهَ إِلَّا هُوَ",
        "الرَّحْمَٰنُ الرَّحِيمُ",
        "الْحَيُّ الْقَيُّومُ",
        "بَدِيعُ السَّمَاوَاتِ وَالْأَرْضِ",
        "مِنْ جَمِيعِ ظُلْمِي وَجُرْمِي",
        "وَإِسْرَافِي عَلَى نَفْسِي",
        "وَأَتُوبُ إِلَيْهِ"
    ).joinToString("\n")

    private fun sp(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun loadStyle(c: Context): Style {
        val s = sp(c)
        val d = Style()
        return Style().apply {
            fontKey = s.getString("fontKey", d.fontKey) ?: d.fontKey
            bold = s.getBoolean("bold", d.bold)
            fontSize = s.getInt("fontSize", d.fontSize)
            textColor = s.getInt("textColor", d.textColor)
            diacColor = s.getInt("diacColor", d.diacColor)
            highlightLast = s.getBoolean("highlightLast", d.highlightLast)
            highlightColor = s.getInt("highlightColor", d.highlightColor)
            bgColor = s.getInt("bgColor", d.bgColor)
            bgAlpha = s.getInt("bgAlpha", d.bgAlpha)
            borderColor = s.getInt("borderColor", d.borderColor)
            borderAlpha = s.getInt("borderAlpha", d.borderAlpha)
            borderWidth = s.getInt("borderWidth", d.borderWidth)
            cornerRadius = s.getInt("cornerRadius", d.cornerRadius)
            columns = s.getInt("columns", d.columns)
            cardHeight = s.getInt("cardHeight", d.cardHeight)
            showDivider = s.getBoolean("showDivider", d.showDivider)
            quality = s.getInt("quality", d.quality)
        }
    }

    fun saveStyle(c: Context, st: Style) {
        sp(c).edit()
            .putString("fontKey", st.fontKey)
            .putBoolean("bold", st.bold)
            .putInt("fontSize", st.fontSize)
            .putInt("textColor", st.textColor)
            .putInt("diacColor", st.diacColor)
            .putBoolean("highlightLast", st.highlightLast)
            .putInt("highlightColor", st.highlightColor)
            .putInt("bgColor", st.bgColor)
            .putInt("bgAlpha", st.bgAlpha)
            .putInt("borderColor", st.borderColor)
            .putInt("borderAlpha", st.borderAlpha)
            .putInt("borderWidth", st.borderWidth)
            .putInt("cornerRadius", st.cornerRadius)
            .putInt("columns", st.columns)
            .putInt("cardHeight", st.cardHeight)
            .putBoolean("showDivider", st.showDivider)
            .putInt("quality", st.quality)
            .apply()
    }

    fun loadTexts(c: Context): MutableList<TextEntry> {
        val raw = sp(c).getString("texts", null)
        val out = mutableListOf<TextEntry>()
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(TextEntry(o.optString("t"), o.optString("b")))
                }
            } catch (e: Exception) {
                out.clear()
            }
        }
        if (out.isEmpty()) out.add(TextEntry("استغفار", DEFAULT_BODY))
        return out
    }

    fun loadActive(c: Context, size: Int): Int = sp(c).getInt("active", 0).coerceIn(0, (size - 1).coerceAtLeast(0))

    fun saveTexts(c: Context, list: List<TextEntry>, active: Int) {
        val arr = JSONArray()
        for (e in list) arr.put(JSONObject().put("t", e.title).put("b", e.body))
        sp(c).edit().putString("texts", arr.toString()).putInt("active", active).apply()
    }

    fun activeEntry(c: Context): TextEntry? {
        val l = loadTexts(c)
        return l.getOrNull(loadActive(c, l.size))
    }
}
