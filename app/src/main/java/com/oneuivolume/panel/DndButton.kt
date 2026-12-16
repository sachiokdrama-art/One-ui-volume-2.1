package com.oneuivolume.panel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * Tombol Jangan Ganggu (DND) <-> Normal.
 * Saat diaktifkan: ikon lonceng naik keluar, ikon DND naik masuk dari bawah.
 * Saat dimatikan: kebalikannya (turun). Latar berubah halus ke warna aksen.
 */
class DndButton(context: Context, private val theme: PanelTheme) : View(context) {

    private var p = 0f                       // 0 = normal, 1 = DND
    private val holder = FloatValueHolder(0f)
    private val spring = SpringAnimation(holder)
        .setSpring(SpringForce().setStiffness(480f).setDampingRatio(0.72f))
        .also { it.addUpdateListener { _, v, _ -> p = v / 1000f; invalidate() } }

    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val onIconColor =
        if (ColorUtils.calculateLuminance(theme.accent) > 0.6) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()

    private fun tinted(res: Int, color: Int): Drawable =
        ContextCompat.getDrawable(context, res)!!.mutate().also { it.setTint(color) }

    private val iconOff = tinted(R.drawable.ic_ring, theme.iconOnTrack)
    private val iconOn = tinted(R.drawable.ic_dnd, onIconColor)
    private var travel = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val s = (minOf(w, h) * 0.52f).toInt()
        val l = (w - s) / 2
        val t = (h - s) / 2
        iconOff.setBounds(l, t, l + s, t + s)
        iconOn.setBounds(l, t, l + s, t + s)
        travel = h * 0.5f
    }

    fun setActive(active: Boolean, animate: Boolean) {
        val t = if (active) 1000f else 0f
        if (animate) spring.animateToFinalPosition(t)
        else { spring.cancel(); holder.value = t; p = t / 1000f; invalidate() }
    }

    private fun drawIcon(c: Canvas, d: Drawable, dy: Float, a: Float) {
        if (a <= 0.01f) return
        val s = c.save()
        c.translate(0f, dy)
        d.alpha = (a * 255).toInt()
        d.draw(c)
        c.restoreToCount(s)
    }

    override fun onDraw(canvas: Canvas) {
        val pp = p.coerceIn(0f, 1f)
        bg.color = ColorUtils.blendARGB(theme.track, theme.accent, pp)
        canvas.drawCircle(width / 2f, height / 2f, minOf(width, height) / 2f, bg)
        drawIcon(canvas, iconOff, -p * travel, (1f - pp * 1.5f).coerceIn(0f, 1f))
        drawIcon(canvas, iconOn, (1f - p) * travel, (pp * 1.5f - 0.5f).coerceIn(0f, 1f))
    }

    override fun onDetachedFromWindow() {
        spring.cancel()
        super.onDetachedFromWindow()
    }
}
