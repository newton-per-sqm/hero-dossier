package de.heldenakte.htbah

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** Short, locally synthesized samples. A missing audio device must never block a throw. */
internal class DiceSounds {
    private var pool: SoundPool? = null
    private var felt = 0
    private var rail = 0
    private var clack = 0
    private val loaded = mutableSetOf<Int>()

    fun open(context: Context) {
        try {
            val audio = SoundPool.Builder().setMaxStreams(3)
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .build()
            pool = audio
            audio.setOnLoadCompleteListener { source, id, status ->
                if (source === pool && status == 0) loaded.add(id)
            }
            felt = audio.load(context, R.raw.dice_felt, 1)
            rail = audio.load(context, R.raw.dice_rail, 1)
            clack = audio.load(context, R.raw.dice_clack, 1)
        } catch (_: RuntimeException) {
            close()
        }
    }

    fun play(hit: DiceImpact) {
        val audio = pool ?: return
        val sample = when (hit.contact) {
            Contact.FELT, Contact.ROLL -> felt
            Contact.RAIL -> rail
            Contact.DICE -> clack
        }
        if (sample !in loaded) return
        val pan = hit.x / DiceMotion.WIDTH - .5f
        val gain = .035f + .16f * hit.strength
        val rate = (if (hit.contact == Contact.ROLL) .74f else .91f) + .17f * hit.strength + .07f * pan
        audio.play(sample, gain * (1f - .5f * pan), gain * (1f + .5f * pan), 1, 0, rate)
    }

    fun close() {
        pool?.release()
        pool = null
        loaded.clear()
    }
}
