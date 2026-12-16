package com.oneuivolume.panel

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val ACCENT = 0xFF3E91FF.toInt()
    private val GRAY = 0xFF9A9AA0.toInt()
    private lateinit var prefs: Prefs
    private lateinit var statusTv: TextView
    private lateinit var statusBtn: Button
    private lateinit var themeRow: View
    private lateinit var glassRow: View
    private val swatches = arrayOfNulls<View>(9)
    private val hexViews = arrayOfNulls<TextView>(9)
    private var bulkUpdate = false

    private fun preview() { VolumeAccessibilityService.instance?.previewPanel() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(40))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK); fitsSystemWindows = true; addView(root)
        })

        root.addView(text("Volume", 34f, Color.WHITE, true).apply { setPadding(dp(8), dp(40), 0, dp(2)) })
        root.addView(text("Panel volume gaya One UI 9 • Dark / White / Liquid Glass / Custom", 14f, GRAY).apply { setPadding(dp(8), 0, 0, dp(8)) })

        // --- status ---
        statusTv = text("", 16f, Color.WHITE, true)
        statusBtn = button("Buka Pengaturan Aksesibilitas") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(card(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            addView(statusTv)
            addView(text("Aktifkan \"One UI Volume\" di Aksesibilitas > Aplikasi terinstal.", 12.5f, GRAY).apply { setPadding(0, dp(4), 0, dp(12)) })
            addView(statusBtn)
        }))

        // --- pemicu ---
        root.addView(label("PEMICU"))
        root.addView(card(
            switchRow("Geser dari tepi layar", "Geser ke dalam dari tepi untuk memunculkan panel", prefs.edgeEnabled) { prefs.edgeEnabled = it },
            choiceRow("Sisi tepi", listOf("Kiri", "Kanan"), { prefs.edgeSide }) { prefs.edgeSide = it },
            sliderRow("Lebar area pemicu", 8, 48, prefs.edgeWidthDp, " dp") { prefs.edgeWidthDp = it },
            sliderRow("Tinggi area pemicu", 10, 100, prefs.edgeHeightPct, " %") { prefs.edgeHeightPct = it },
            sliderRow("Posisi vertikal", 0, 100, prefs.edgePosPct, " %") { prefs.edgePosPct = it },
            sliderRow("Jarak geser", 8, 80, prefs.edgeDistanceDp, " dp") { prefs.edgeDistanceDp = it },
            switchRow("Tampilkan area pemicu", "Garis biru transparan, buat bantu atur posisi", prefs.edgeVisible) { prefs.edgeVisible = it },
            switchRow("Ganti tombol volume fisik", "Tombol volume membuka panel ini, bukan panel bawaan", prefs.interceptKeys) { prefs.interceptKeys = it }
        ))

        // --- panel ---
        themeRow = choiceRow("Tema", Themes.names, { prefs.theme }) { prefs.theme = it; preview() }
        root.addView(label("PANEL"))
        root.addView(card(
            themeRow,
            sliderRow("Ukuran panel", 80, 130, prefs.panelScalePct, " %", onStop = { preview() }) { prefs.panelScalePct = it },
            choiceRow("Sisi panel", listOf("Kiri", "Kanan"), { prefs.panelSide }) { prefs.panelSide = it },
            choiceRow("Bar utama", listOf("Otomatis (Media / Panggilan)") + Streams.all.map { it.label }, { prefs.primary }) { prefs.primary = it },
            sliderRow("Durasi tampil", 1, 8, prefs.timeoutSec, " dtk") { prefs.timeoutSec = it },
            switchRow("Getar halus", "Umpan balik saat level volume berubah", prefs.haptic) { prefs.haptic = it },
            switchRow("Suara klik", "Bunyi klik saat tombol Jangan Ganggu / titik tiga ditekan", prefs.clickSound) { prefs.clickSound = it },
            switchRow("Notifikasi penjaga", "Notifikasi tetap tampil selama aksesibilitas aktif supaya app tidak dimatikan sistem. Hilang otomatis kalau aksesibilitas dimatikan.", prefs.keepAlive) { prefs.keepAlive = it },
            switchRow("Refresh rate tertinggi", "Minta layar 90/120 Hz saat panel tampil supaya animasi lebih mulus (kalau HP mendukung)", prefs.highRefresh) { prefs.highRefresh = it }
        ))

        // --- tema custom ---
        glassRow = switchRow("Efek kaca di kartu", "Kilap transparan ala Liquid Glass", prefs.customGlass) {
            prefs.customGlass = it
            if (!bulkUpdate) { useCustomTheme(); preview() }
        }
        val custom = ArrayList<View>()
        custom.add(glassRow)
        custom.add(buttonsRow("Mulai dari tema:", listOf("Dark", "White", "Glass")) { copyFromTheme(it) })
        for (i in 0 until 9) custom.add(colorRow(i))
        root.addView(label("TEMA CUSTOM  (ketuk warna untuk edit: HEX atau slider)"))
        root.addView(card(*custom.toTypedArray()))

        // --- aksi ---
        root.addView(label("LAINNYA"))
        root.addView(card(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                addView(button("Coba panel sekarang") {
                    val s = VolumeAccessibilityService.instance
                    if (s == null) Toast.makeText(this@MainActivity, "Aktifkan layanan aksesibilitas dulu", Toast.LENGTH_SHORT).show()
                    else s.previewPanel()
                })
                addView(View(this@MainActivity), LinearLayout.LayoutParams(1, dp(8)))
                addView(button("Tes: turunkan volume media 1 langkah") {
                    val am = getSystemService(AUDIO_SERVICE) as AudioManager
                    val before = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val target = if (before > 0) before - 1 else 1
                    val after = VolumeOps.set(am, AudioManager.STREAM_MUSIC, target)
                    Toast.makeText(this@MainActivity, "Media: $before -> $after (target $target, maks $max)", Toast.LENGTH_LONG).show()
                })
                addView(text("Akses Jangan Ganggu dibutuhkan untuk tombol DND di panel dan supaya bar Dering/Notifikasi bisa diset ke 0.", 12.5f, GRAY).apply { setPadding(0, dp(12), 0, dp(8)) })
                addView(button("Beri akses Jangan Ganggu") {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                })
                addView(text("Biar makin awet, set baterai app ini ke \"Tidak dibatasi\" / matikan optimasi baterai.", 12.5f, GRAY).apply { setPadding(0, dp(16), 0, dp(8)) })
                addView(button("Atur optimasi baterai") {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                })
            }
        ))
    }

    override fun onResume() {
        super.onResume()
        val on = isServiceEnabled()
        statusTv.text = if (on) "Layanan aktif" else "Layanan belum aktif"
        statusTv.setTextColor(if (on) 0xFF4CD964.toInt() else 0xFFFF6B6B.toInt())
        statusBtn.visibility = if (on) View.GONE else View.VISIBLE
    }

    private fun isServiceEnabled(): Boolean {
        val list = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(this, VolumeAccessibilityService::class.java)
        return list.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    // ---------------- tema custom ----------------
    private fun useCustomTheme() {
        if (prefs.theme != 3) {
            prefs.theme = 3
            (themeRow.tag as? TextView)?.text = Themes.names[3]
        }
    }

    private fun copyFromTheme(which: Int) {
        val t = Themes.builtIn(which)
        bulkUpdate = true
        Themes.colors(t).forEachIndexed { i, c -> prefs.setCustomColor(i, c) }
        prefs.customGlass = t.glass
        (glassRow.tag as? Switch)?.isChecked = t.glass
        bulkUpdate = false
        refreshColorRows()
        useCustomTheme()
        preview()
    }

    private fun refreshColorRows() {
        for (i in 0 until 9) {
            val c = prefs.customColor(i)
            swatches[i]?.background = swatchBg(c)
            hexViews[i]?.text = hexOf(c)
        }
    }

    private fun swatchBg(c: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(c); setStroke(dp(1), 0x66FFFFFF)
    }

    private fun hexOf(c: Int): String = String.format("#%08X", c)

    private fun parseHex(s: String): Int? {
        val t = s.trim().removePrefix("#")
        if (t.length != 6 && t.length != 8) return null
        return try {
            val v = t.toLong(16).toInt()
            if (t.length == 6) (0xFF000000.toInt() or v) else v
        } catch (e: NumberFormatException) { null }
    }

    private fun colorRow(index: Int): View {
        val r = row()
        r.addView(text(Themes.colorLabels[index], 16f, Color.WHITE), LinearLayout.LayoutParams(0, -2, 1f))
        val hex = text(hexOf(prefs.customColor(index)), 12.5f, GRAY).apply { setPadding(0, 0, dp(10), 0) }
        val sw = View(this).apply { background = swatchBg(prefs.customColor(index)) }
        hexViews[index] = hex; swatches[index] = sw
        r.addView(hex)
        r.addView(sw, LinearLayout.LayoutParams(dp(28), dp(28)))
        r.setOnClickListener {
            pickColor(Themes.colorLabels[index], prefs.customColor(index)) { c ->
                prefs.setCustomColor(index, c)
                refreshColorRows()
                useCustomTheme()
                preview()
            }
        }
        return r
    }

    /** Dialog pilih warna: kolom HEX (#RRGGBB / #AARRGGBB) + slider A, R, G, B. */
    private fun pickColor(title: String, initial: Int, onPicked: (Int) -> Unit) {
        var color = initial
        var updating = false
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val swatch = View(this)
        fun paintSwatch() {
            swatch.background = GradientDrawable().apply {
                cornerRadius = dpf(12); setColor(color); setStroke(dp(1), 0x66FFFFFF)
            }
        }
        paintSwatch()
        box.addView(swatch, LinearLayout.LayoutParams(-1, dp(44)).apply { bottomMargin = dp(8) })

        val hexEt = EditText(this).apply {
            setText(hexOf(initial))
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            hint = "#RRGGBB atau #AARRGGBB"
            setHintTextColor(GRAY)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            filters = arrayOf(InputFilter.LengthFilter(9))
        }
        box.addView(hexEt)

        val shifts = intArrayOf(24, 16, 8, 0)
        val labels = listOf("A (transparansi)", "R (merah)", "G (hijau)", "B (biru)")
        val seeks = ArrayList<SeekBar>()
        for (k in 0 until 4) {
            box.addView(text(labels[k], 12f, GRAY).apply { setPadding(0, dp(10), 0, 0) })
            val sb = SeekBar(this)
            sb.max = 255
            sb.progress = (color ushr shifts[k]) and 255
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    color = (color and (0xFF shl shifts[k]).inv()) or (p shl shifts[k])
                    updating = true
                    hexEt.setText(hexOf(color))
                    updating = false
                    paintSwatch()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            seeks.add(sb)
            box.addView(sb)
        }
        hexEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updating) return
                val v = parseHex(s?.toString() ?: "") ?: return
                color = v
                for (k in 0 until 4) seeks[k].progress = (color ushr shifts[k]) and 255
                paintSwatch()
            }
        })

        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle(title)
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Pakai") { _, _ -> onPicked(color) }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ---------------- helper UI ----------------
    private fun rounded(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dpf(r) }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun label(s: String) = text(s, 12f, GRAY, true).apply { setPadding(dp(12), dp(22), 0, dp(0)) }

    private fun button(s: String, onClick: () -> Unit) = Button(this).apply {
        text = s; isAllCaps = false; setTextColor(Color.WHITE); textSize = 15f
        background = rounded(ACCENT, 22)
        stateListAnimator = null
        setOnClickListener { onClick() }
    }

    private fun card(vararg rows: View): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(0xFF1C1C1E.toInt(), 26)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        rows.forEachIndexed { i, r ->
            if (i > 0) c.addView(View(this).apply {
                setBackgroundColor(0xFF2C2C2E.toInt())
                layoutParams = LinearLayout.LayoutParams(-1, 1).apply { marginStart = dp(16); marginEnd = dp(16) }
            })
            c.addView(r)
        }
        return c
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun buttonsRow(title: String, labels: List<String>, onClick: (Int) -> Unit): View {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        c.addView(text(title, 16f, Color.WHITE))
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEachIndexed { i, l ->
            line.addView(button(l) { onClick(i) }, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = if (i < labels.size - 1) dp(8) else 0
            })
        }
        c.addView(line, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        return c
    }

    private fun switchRow(title: String, sub: String?, value: Boolean, onChange: (Boolean) -> Unit): View {
        val r = row()
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(text(title, 16f, Color.WHITE))
        if (sub != null) col.addView(text(sub, 12.5f, GRAY))
        r.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        val sw = Switch(this).apply { isChecked = value; setOnCheckedChangeListener { _, c -> onChange(c) } }
        r.addView(sw)
        r.tag = sw
        r.setOnClickListener { sw.toggle() }
        return r
    }

    private fun sliderRow(title: String, lo: Int, hi: Int, value: Int, unit: String, onStop: (() -> Unit)? = null, onChange: (Int) -> Unit): View {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val valueTv = text("$value$unit", 14f, ACCENT)
        head.addView(text(title, 16f, Color.WHITE), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(valueTv)
        val sb = SeekBar(this)
        sb.max = hi - lo
        sb.progress = value - lo
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = p + lo
                valueTv.text = "$v$unit"
                if (fromUser) onChange(v)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { onStop?.invoke() }
        })
        c.addView(head); c.addView(sb)
        return c
    }

    private fun choiceRow(title: String, options: List<String>, get: () -> Int, set: (Int) -> Unit): View {
        val r = row()
        val valueTv = text(options[get().coerceIn(0, options.size - 1)], 14f, ACCENT)
        r.addView(text(title, 16f, Color.WHITE), LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(valueTv)
        r.tag = valueTv
        r.setOnClickListener {
            AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(title)
                .setSingleChoiceItems(options.toTypedArray(), get()) { d, w ->
                    set(w); valueTv.text = options[w]; d.dismiss()
                }.show()
        }
        return r
    }
}
