package com.oneuivolume.panel

class PanelTheme(
    val card: Int,
    val cardStroke: Int,
    val track: Int,
    val fillTop: Int,
    val fillBottom: Int,
    val iconOnTrack: Int,
    val iconOnFill: Int,
    val dots: Int,
    val accent: Int,
    val glass: Boolean
)

object Themes {
    val names = listOf("Dark", "White", "Liquid Glass", "Custom")

    /** Urutan warna yang bisa diedit di tema Custom. */
    val colorLabels = listOf(
        "Latar kartu", "Garis tepi kartu", "Track bar (belakang)", "Isi bar (atas)",
        "Isi bar (bawah)", "Ikon di track", "Ikon di dalam isi bar", "Tombol titik tiga",
        "Warna aksen (DND aktif)"
    )

    private val dark = PanelTheme(
        card = 0xF01C1C1E.toInt(), cardStroke = 0x22FFFFFF.toInt(),
        track = 0xFF3A3A3F.toInt(), fillTop = 0xFFF1F1F6.toInt(), fillBottom = 0xFFF1F1F6.toInt(),
        iconOnTrack = 0xFFD6D6DB.toInt(), iconOnFill = 0xFF1B1B1D.toInt(),
        dots = 0xFFE0E0E5.toInt(), accent = 0xFF3E91FF.toInt(), glass = false
    )

    private val white = PanelTheme(
        card = 0xF8F4F4F8.toInt(), cardStroke = 0x1F000000.toInt(),
        track = 0xFFDCDCE2.toInt(), fillTop = 0xFF2A2A2E.toInt(), fillBottom = 0xFF2A2A2E.toInt(),
        iconOnTrack = 0xFF5C5C63.toInt(), iconOnFill = 0xFFFFFFFF.toInt(),
        dots = 0xFF3A3A3F.toInt(), accent = 0xFF2F7DF0.toInt(), glass = false
    )

    private val glass = PanelTheme(
        card = 0x70161A26.toInt(), cardStroke = 0x00000000,
        track = 0x38FFFFFF.toInt(), fillTop = 0xF2FFFFFF.toInt(), fillBottom = 0xB8FFFFFF.toInt(),
        iconOnTrack = 0xEBFFFFFF.toInt(), iconOnFill = 0xFF1B1D24.toInt(),
        dots = 0xF0FFFFFF.toInt(), accent = 0xFF5AA9FF.toInt(), glass = true
    )

    fun builtIn(index: Int): PanelTheme = when (index) { 1 -> white; 2 -> glass; else -> dark }

    fun colors(t: PanelTheme) = intArrayOf(
        t.card, t.cardStroke, t.track, t.fillTop, t.fillBottom, t.iconOnTrack, t.iconOnFill, t.dots, t.accent
    )

    fun fromColors(c: IntArray, glass: Boolean) =
        PanelTheme(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], glass)

    fun resolve(p: Prefs): PanelTheme =
        if (p.theme == 3) fromColors(IntArray(9) { p.customColor(it) }, p.customGlass)
        else builtIn(p.theme)
}
