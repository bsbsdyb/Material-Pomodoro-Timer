package com.material.pomodorotimer.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.material.pomodorotimer.R

/**
 * Plays built-in reminder tones (from res/raw) or a user-selected audio URI through the alarm stream.
 * All calls are safe to make from the main thread; failures return false so callers can fall back.
 */
class SoundPlayer(private val context: Context) {

    private var player: MediaPlayer? = null

    @Synchronized
    fun play(kind: String, uriString: String?): Boolean {
        releaseCurrent()
        var mp: MediaPlayer? = null
        return try {
            mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            if (kind == "custom" && !uriString.isNullOrBlank()) {
                mp.setDataSource(context, Uri.parse(uriString))
            } else {
                val resId = when (kind) {
                    "wood" -> R.raw.sound_wood
                    "chime" -> R.raw.sound_chime
                    else -> R.raw.sound_crisp
                }
                context.resources.openRawResourceFd(resId).use { afd ->
                    mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
            }
            mp.setOnCompletionListener { finished ->
                runCatching { finished.release() }
                if (player === finished) player = null
            }
            mp.setOnErrorListener { failed, _, _ ->
                runCatching { failed.release() }
                if (player === failed) player = null
                true
            }
            mp.prepare()
            mp.start()
            player = mp
            true
        } catch (_: Throwable) {
            runCatching { mp?.release() }
            player = null
            false
        }
    }

    @Synchronized
    fun stop() {
        releaseCurrent()
    }

    private fun releaseCurrent() {
        val p = player
        player = null
        if (p != null) {
            runCatching { if (p.isPlaying) p.stop() }
            runCatching { p.release() }
        }
    }
}
