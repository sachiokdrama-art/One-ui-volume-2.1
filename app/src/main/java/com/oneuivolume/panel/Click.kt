package com.oneuivolume.panel

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** Suara klik latensi rendah (SoundPool). */
object Click {
    private var pool: SoundPool? = null
    private var id = 0
    @Volatile private var ready = false

    fun init(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, _, status -> ready = status == 0 }
        id = p.load(context.applicationContext, R.raw.click, 1)
        pool = p
    }

    fun play() {
        if (ready) pool?.play(id, 1f, 1f, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
        ready = false
    }
}
