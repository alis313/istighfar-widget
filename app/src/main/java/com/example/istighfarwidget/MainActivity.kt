package com.example.istighfarwidget

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var st: Style
    private lateinit var texts: MutableList<TextEntry>
    private var active = 0
    private lateinit var preview: ImageView
    private lateinit var listBox: LinearLayout
    private var fontSpinner: Spinner? = null
    private val handler = Handler(Looper.getMainLooper())
    private val previewRunnable = Runnable { renderPreview() }

    private val fontKeys: List<String> = Fonts.bundled.map { it.key } + listOf(Fonts.SYSTEM, Fonts.CUSTOM)
    private val fontLabels: List<String> =
        Fonts.bundled.map { it.label } + listOf("فونت سیستم", "فونت سفارشی (فایل شما)")

    private val presetColors = intArrayOf(
        0xFBF4DE, 0xFFFFFF, 0xE2BE70, 0xECC772, 0xD4AF37, 0xF5D78E,
        0xC0C0C0, 0x9E9E9E, 0x000000, 0x08100E, 0x0D1F1B, 0x1F3B34,
        0x2E7D6B, 0x4DB6AC, 0x81C784, 0x90CAF9, 0x5C6BC0, 0x7E57C2,
        0xF48FB1, 0xEF5350, 0xFF8A65, 0xFFB74D, 0xA1887F, 0x4E342E
    )

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        st = Prefs.loadStyle(this)
        texts = Prefs.loadTexts(this)
        active = Prefs.loadActive(this, texts.size)
        buildUi()
    }

    override fun onPause() {
        super.onPause()
        applyToWidgets(false)
    }

    private fun applyToWidgets(toast: Boolean) {
        Prefs.saveStyle(this, st)
        Prefs.saveTexts(this, texts, active)
        IstighfarWidget.updateAll(this)
        if (toast) Toast.makeText(this, "ویجت به‌روز شد", Toast.LENGTH_SHORT).show()
    }

    private fun commit() {
        Prefs.saveStyle(this, st)
        schedulePreview()
    }

    private fun schedulePreview() {
        handler.removeCallbacks(previewRunnable)
        handler.postDelayed(previewRunnable, 60)
    }

    private fun renderPreview() {
        try {
            val bmp = CardRenderer.render(this, st, texts.getOrNull(active), 900)
            preview.setImageBitmap(bmp)
        } catch (t: Throwable) {
            Toast.makeText(this, "خطا در ساخت پیش‌نمایش", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------------------------------------------------------- UI building

    private fun buildUi() {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(16), dp(16), dp(32))
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL

        root.addView(title("ویجت ذکر و متن", 22))
        root.addView(note("ویجت را از لیست ویجت‌های صفحه اصلی گوشی اضافه کنید. با لمس ویجت چیزی باز نمی‌شود؛ همه‌ی تنظیمات از همین برنامه انجام می‌شود."))

        // live preview on a dark backdrop
        val backdrop = FrameLayout(this)
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.rgb(11, 21, 17), Color.rgb(34, 59, 51))
        )
        bg.cornerRadius = dp(12).toFloat()
        backdrop.background = bg
        backdrop.setPadding(dp(8), dp(12), dp(8), dp(12))
        preview = ImageView(this)
        preview.adjustViewBounds = true
        preview.scaleType = ImageView.ScaleType.FIT_CENTER
        backdrop.addView(preview, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(backdrop, lp(top = 8))

        // ---- texts
        root.addView(section("متن‌ها"))
        root.addView(note("متنی را که لمس کنید روی ویجت نمایش داده می‌شود. هر سطر را در یک خط جدا بنویسید."))
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        root.addView(listBox)
        root.addView(button("➕ افزودن متن جدید") { showEditDialog(null) }, lp(top = 6))
        rebuildList()

        // ---- font
        root.addView(section("فونت"))
        val fSpin = Spinner(this)
        fSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, fontLabels)
        fSpin.setSelection(fontKeys.indexOf(st.fontKey).coerceAtLeast(0))
        fSpin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (st.fontKey != fontKeys[pos]) {
                    st.fontKey = fontKeys[pos]
                    commit()
                }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        fontSpinner = fSpin
        root.addView(fSpin)
        root.addView(switchRow("فونت ضخیم", st.bold) { st.bold = it; commit() })
        root.addView(button("📁 افزودن فونت از حافظه (ttf / otf)") { pickFontFile() }, lp(top = 4))
        root.addView(seekRow("اندازه‌ی فونت (حداکثر)", 20, 90, st.fontSize) { st.fontSize = it; commit() })
        root.addView(note("اگر متن بلند باشد، اندازه خودکار کوچک می‌شود تا در کادر جا شود."))

        // ---- colors
        root.addView(section("رنگ‌ها"))
        root.addView(colorRow("رنگ متن", { st.textColor }) { st.textColor = it; commit() })
        root.addView(colorRow("رنگ اعراب (حرکات)", { st.diacColor }) { st.diacColor = it; commit() })
        root.addView(switchRow("برجسته کردن سطر آخر", st.highlightLast) { st.highlightLast = it; commit() })
        root.addView(colorRow("رنگ سطر آخر", { st.highlightColor }) { st.highlightColor = it; commit() })

        // ---- card
        root.addView(section("کادر و پس‌زمینه"))
        root.addView(colorRow("رنگ پس‌زمینه", { st.bgColor }) { st.bgColor = it; commit() })
        root.addView(seekRow("شفافیت پس‌زمینه (۰ = کاملاً شفاف)", 0, 100, st.bgAlpha) { st.bgAlpha = it; commit() })
        root.addView(colorRow("رنگ حاشیه", { st.borderColor }) { st.borderColor = it; commit() })
        root.addView(seekRow("ضخامت حاشیه", 0, 14, st.borderWidth) { st.borderWidth = it; commit() })
        root.addView(seekRow("شفافیت حاشیه (۰ = نامرئی)", 0, 100, st.borderAlpha) { st.borderAlpha = it; commit() })
        root.addView(seekRow("گردی گوشه‌ها", 0, 90, st.cornerRadius) { st.cornerRadius = it; commit() })
        root.addView(seekRow("ارتفاع کادر", 200, 800, st.cardHeight) { st.cardHeight = it; commit() })

        // ---- layout
        root.addView(section("چیدمان"))
        val colSpin = Spinner(this)
        colSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("یک ستون", "دو ستون"))
        colSpin.setSelection(if (st.columns == 1) 0 else 1)
        colSpin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                val n = if (pos == 0) 1 else 2
                if (st.columns != n) { st.columns = n; commit() }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        root.addView(colSpin)
        root.addView(switchRow("خط و لوزی‌های وسط (در حالت دو ستون)", st.showDivider) { st.showDivider = it; commit() })

        // ---- quality
        root.addView(section("کیفیت تصویر ویجت"))
        val qLabels = listOf("سبک (۶۰۰)", "متوسط (۷۶۰)", "خوب (۹۰۰)", "بهترین (۱۰۳۶)")
        val qValues = listOf(600, 760, 900, 1036)
        val qSpin = Spinner(this)
        qSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, qLabels)
        qSpin.setSelection(qValues.indexOf(st.quality).let { if (it < 0) 2 else it })
        qSpin.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (st.quality != qValues[pos]) { st.quality = qValues[pos]; commit() }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        root.addView(qSpin)
        root.addView(note("اگر لانچر گوشی با ویجت کند یا ناپایدار بود، کیفیت «سبک» را انتخاب کنید."))

        // ---- actions
        root.addView(button("✅ اعمال روی ویجت") { applyToWidgets(true) }, lp(top = 20))
        root.addView(button("↺ بازگردانی تنظیمات ظاهری به پیش‌فرض") {
            AlertDialog.Builder(this)
                .setMessage("همه‌ی تنظیمات ظاهری به حالت اولیه برمی‌گردد (متن‌ها حفظ می‌شوند). ادامه می‌دهید؟")
                .setPositiveButton("بله") { _, _ ->
                    st = Style()
                    Prefs.saveStyle(this, st)
                    buildUi()
                }
                .setNegativeButton("خیر", null)
                .show()
        }, lp(top = 8))

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        schedulePreview()
    }

    // ---------------------------------------------------------------- small view helpers

    private fun lp(top: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(top)
        return p
    }

    private fun title(t: String, sp: Int): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = sp.toFloat()
        v.setTypeface(v.typeface, Typeface.BOLD)
        v.gravity = Gravity.START
        return v
    }

    private fun section(t: String): TextView {
        val v = title(t, 18)
        v.setTextColor(Color.rgb(150, 110, 20))
        v.setPadding(0, dp(22), 0, dp(4))
        return v
    }

    private fun note(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 13f
        v.setTextColor(Color.rgb(100, 100, 100))
        v.setPadding(0, dp(2), 0, dp(4))
        return v
    }

    private fun button(t: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = t
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        return b
    }

    private fun seekRow(label: String, min: Int, max: Int, value: Int, onChange: (Int) -> Unit): LinearLayout {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(0, dp(4), 0, dp(2))
        val tv = TextView(this)
        tv.text = "$label: $value"
        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = (value - min).coerceIn(0, max - min)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = p + min
                tv.text = "$label: $v"
                if (fromUser) onChange(v)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(tv)
        box.addView(sb)
        return box
    }

    private fun switchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit): Switch {
        val s = Switch(this)
        s.text = label
        s.isChecked = checked
        s.setPadding(0, dp(8), 0, dp(8))
        s.setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
        return s
    }

    private fun swatchDrawable(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(8).toFloat()
        g.setStroke(dp(1), Color.GRAY)
        return g
    }

    private fun colorRow(label: String, get: () -> Int, set: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(6), 0, dp(6))
        val tv = TextView(this)
        tv.text = label
        tv.textSize = 15f
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val sw = View(this)
        sw.background = swatchDrawable(get())
        row.addView(sw, LinearLayout.LayoutParams(dp(64), dp(34)))
        row.setOnClickListener {
            pickColor(label, get()) { c ->
                set(c)
                sw.background = swatchDrawable(c)
            }
        }
        return row
    }

    // ---------------------------------------------------------------- color picker

    private fun pickColor(titleText: String, initial: Int, onPicked: (Int) -> Unit) {
        var chosen = initial or 0xFF000000.toInt()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(16), dp(8), dp(16), dp(0))
        box.layoutDirection = View.LAYOUT_DIRECTION_LTR

        val previewSw = View(this)
        previewSw.background = swatchDrawable(chosen)
        box.addView(previewSw, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)))

        val hex = EditText(this)
        hex.setText(String.format("#%06X", chosen and 0xFFFFFF))
        hex.hint = "#RRGGBB"
        hex.setSingleLine(true)
        box.addView(hex)

        var updating = false
        hex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updating) return
                val t = s.toString().trim().removePrefix("#")
                if (t.length == 6) {
                    try {
                        chosen = Color.parseColor("#$t")
                        previewSw.background = swatchDrawable(chosen)
                    } catch (e: IllegalArgumentException) { /* ignore until valid */ }
                }
            }
        })

        var i = 0
        while (i < presetColors.size) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            for (j in i until minOf(i + 6, presetColors.size)) {
                val col = presetColors[j] or 0xFF000000.toInt()
                val v = View(this)
                v.background = swatchDrawable(col)
                val p = LinearLayout.LayoutParams(0, dp(40), 1f)
                p.setMargins(dp(3), dp(3), dp(3), dp(3))
                v.setOnClickListener {
                    chosen = col
                    previewSw.background = swatchDrawable(col)
                    updating = true
                    hex.setText(String.format("#%06X", col and 0xFFFFFF))
                    updating = false
                }
                r.addView(v, p)
            }
            box.addView(r)
            i += 6
        }

        AlertDialog.Builder(this)
            .setTitle(titleText)
            .setView(box)
            .setPositiveButton("تأیید") { _, _ -> onPicked(chosen) }
            .setNegativeButton("لغو", null)
            .show()
    }

    // ---------------------------------------------------------------- texts list

    private fun rebuildList() {
        listBox.removeAllViews()
        texts.forEachIndexed { i, e ->
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(10), dp(8), dp(10), dp(8))
            val bg = GradientDrawable()
            bg.cornerRadius = dp(10).toFloat()
            bg.setColor(if (i == active) Color.argb(60, 214, 178, 104) else Color.argb(18, 0, 0, 0))
            row.background = bg

            val tv = TextView(this)
            tv.text = (if (i == active) "✓  " else "○  ") + (if (e.title.isBlank()) "بدون عنوان" else e.title)
            tv.textSize = 16f
            row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val edit = TextView(this)
            edit.text = "ویرایش"
            edit.setTextColor(Color.rgb(20, 90, 160))
            edit.setPadding(dp(10), dp(6), dp(10), dp(6))
            edit.setOnClickListener { showEditDialog(i) }
            row.addView(edit)

            if (texts.size > 1) {
                val del = TextView(this)
                del.text = "حذف"
                del.setTextColor(Color.rgb(190, 40, 40))
                del.setPadding(dp(10), dp(6), dp(10), dp(6))
                del.setOnClickListener {
                    AlertDialog.Builder(this)
                        .setMessage("این متن حذف شود؟")
                        .setPositiveButton("حذف") { _, _ ->
                            texts.removeAt(i)
                            active = when {
                                active > i -> active - 1
                                active == i -> 0
                                else -> active
                            }.coerceIn(0, texts.size - 1)
                            Prefs.saveTexts(this, texts, active)
                            rebuildList()
                            schedulePreview()
                        }
                        .setNegativeButton("لغو", null)
                        .show()
                }
                row.addView(del)
            }

            row.setOnClickListener {
                active = i
                Prefs.saveTexts(this, texts, active)
                rebuildList()
                schedulePreview()
            }
            listBox.addView(row, lp(top = 6))
        }
    }

    private fun showEditDialog(index: Int?) {
        val existing = index?.let { texts[it] }
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(16), dp(8), dp(16), dp(0))
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val t = EditText(this)
        t.hint = "عنوان (فقط برای شناسایی در لیست)"
        t.setSingleLine(true)
        t.setText(existing?.title ?: "")
        box.addView(t)

        val b = EditText(this)
        b.hint = "متن — هر سطر در یک خط"
        b.minLines = 6
        b.gravity = Gravity.TOP or Gravity.START
        b.setText(existing?.body ?: "")
        box.addView(b, lp(top = 8))

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "متن جدید" else "ویرایش متن")
            .setView(box)
            .setPositiveButton("ذخیره") { _, _ ->
                val body = b.text.toString().trim()
                if (body.isEmpty()) {
                    Toast.makeText(this, "متن خالی است", Toast.LENGTH_SHORT).show()
                } else {
                    val title = t.text.toString().trim().ifEmpty { body.lines().first().take(24) }
                    if (existing == null) {
                        texts.add(TextEntry(title, body))
                        active = texts.size - 1
                    } else {
                        existing.title = title
                        existing.body = body
                    }
                    Prefs.saveTexts(this, texts, active)
                    rebuildList()
                    schedulePreview()
                }
            }
            .setNegativeButton("لغو", null)
            .show()
    }

    // ---------------------------------------------------------------- custom font

    private fun pickFontFile() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "*/*"
        startActivityForResult(i, REQ_FONT)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_FONT || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            val out = Fonts.customFile(this)
            contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { input.copyTo(it) }
            } ?: throw IllegalStateException("no stream")
            Typeface.createFromFile(out) // throws if the file is not a valid font
            Fonts.clearCache()
            st.fontKey = Fonts.CUSTOM
            fontSpinner?.setSelection(fontKeys.indexOf(Fonts.CUSTOM))
            commit()
            Toast.makeText(this, "فونت اضافه شد", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Fonts.customFile(this).delete()
            Fonts.clearCache()
            Toast.makeText(this, "این فایل فونت معتبر نیست", Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val REQ_FONT = 11
    }
}
