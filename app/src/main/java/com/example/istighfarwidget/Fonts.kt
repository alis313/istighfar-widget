package com.example.istighfarwidget

import android.content.Context
import android.graphics.Typeface
import java.io.File

data class FontDef(val key: String, val label: String)

object Fonts {
    const val SYSTEM = "system"
    const val CUSTOM = "custom"

    val bundled = listOf(
        FontDef("scheherazade", "Scheherazade New (نسخ)"),
        FontDef("naskh", "Noto Naskh Arabic (نسخ)"),
        FontDef("lateef", "Lateef"),
        FontDef("ruqaa", "Aref Ruqaa (رقعه)"),
        FontDef("kufi", "Noto Kufi Arabic (کوفی)"),
        FontDef("vazir", "Vazirmatn (وزیر)"),
        FontDef("markazi", "Markazi Text"),
        FontDef("harmattan", "Harmattan"),
        FontDef("mirza", "Mirza")
    )

    private val cache = HashMap<String, Typeface>()

    fun customFile(ctx: Context) = File(ctx.filesDir, "custom_font.ttf")

    fun clearCache() = synchronized(cache) { cache.clear() }

    fun typeface(ctx: Context, key: String, bold: Boolean): Typeface = synchronized(cache) {
        val k = "$key/$bold"
        cache[k] ?: load(ctx, key, bold).also { cache[k] = it }
    }

    private fun style(bold: Boolean) = if (bold) Typeface.BOLD else Typeface.NORMAL

    private fun load(ctx: Context, key: String, bold: Boolean): Typeface {
        return try {
            when (key) {
                SYSTEM -> Typeface.create(Typeface.DEFAULT, style(bold))
                CUSTOM -> {
                    val f = customFile(ctx)
                    if (f.exists()) Typeface.create(Typeface.createFromFile(f), style(bold))
                    else Typeface.create(Typeface.DEFAULT, style(bold))
                }
                else -> {
                    val def = bundled.firstOrNull { it.key == key } ?: bundled[0]
                    val weight = if (bold) "bold" else "regular"
                    Typeface.createFromAsset(ctx.assets, "fonts/${def.key}-$weight.ttf")
                }
            }
        } catch (e: Exception) {
            Typeface.DEFAULT
        }
    }
}
