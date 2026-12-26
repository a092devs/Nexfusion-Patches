// Ported from vortexnode/GboardSamsung, jasonwu1994/Gboard-patches, and Akshayykadam/PixelBoard (GPL-3.0).
// https://github.com/vortexnode/GboardSamsung
// https://github.com/jasonwu1994/Gboard-patches
// https://github.com/Akshayykadam/PixelBoard
// Modified by a092devs for NexFusion Patches, December 2026.

package io.github.a092devs.nexfusion.nexfusion.gboard

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import java.util.concurrent.Executors

/**
 * Lightweight custom keypress sound synthesizer for Gboard (zero external files required).
 * Supports selectable sound profiles and volume from Custom Key Press Sounds Studio.
 */
object GboardSounds {
    private const val TAG = "NexFusion"
    private val exec = Executors.newSingleThreadExecutor()
    @Volatile private var lastPlayedMs = 0L

    fun playClick(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < 24L) return
        lastPlayedMs = now
        val pack = GboardStudios.getInt(context, GboardStudios.KEY_SOUND_PACK, 0)
        val volume = GboardStudios.getInt(context, GboardStudios.KEY_SOUND_VOLUME, 45).coerceIn(10, 100)
        playTone(pack, volume)
    }

    fun preview(context: Context, packIdx: Int) {
        val volume = GboardStudios.getInt(context, GboardStudios.KEY_SOUND_VOLUME, 45).coerceIn(10, 100)
        playTone(packIdx, volume)
    }

    private fun playTone(pack: Int, volume: Int) {
        exec.execute {
            runCatching {
                val (tone, durationMs) = when (pack) {
                    1 -> ToneGenerator.TONE_PROP_ACK to 16          // Soft Pop
                    2 -> ToneGenerator.TONE_SUP_PIP to 22           // Typewriter
                    3 -> ToneGenerator.TONE_PROP_BEEP2 to 20        // Bubble
                    4 -> ToneGenerator.TONE_DTMF_1 to 10            // Muted Tick
                    else -> ToneGenerator.TONE_PROP_BEEP to 18      // Mechanical Click
                }
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
                tg.startTone(tone, durationMs)
                Thread.sleep((durationMs + 25).toLong())
                tg.release()
            }.onFailure {
                Log.d(TAG, "GboardSounds: click skipped: ${it.message}")
            }
        }
    }
}
