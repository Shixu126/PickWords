package com.shixu.pickwords.ui.screens.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import com.shixu.pickwords.R

/**
 * Answer cues are intentionally played on the media stream. The previous
 * sonification stream can be muted by some devices even when media volume is
 * available. Two preloaded MediaPlayers keep latency low; SoundPool is kept as
 * a fallback if the platform refuses to create a MediaPlayer.
 */
class AnswerSoundPlayer(context: Context) {
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val correctPlayer: MediaPlayer? = createPlayer(context, R.raw.answer_correct)
    private val wrongPlayer: MediaPlayer? = createPlayer(context, R.raw.answer_wrong)

    private var fallbackPool: SoundPool? = null
    private var fallbackCorrectId = 0
    private var fallbackWrongId = 0
    private var fallbackLoaded = 0
    private var pendingCorrect: Boolean? = null

    init {
        correctPlayer?.setVolume(0.82f, 0.82f)
        wrongPlayer?.setVolume(0.72f, 0.72f)
        if (correctPlayer == null || wrongPlayer == null) {
            createFallback(context)
        }
    }

    private fun createPlayer(context: Context, resourceId: Int): MediaPlayer? =
        runCatching {
            MediaPlayer.create(
                context.applicationContext,
                resourceId,
                audioAttributes,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
        }.getOrNull()

    private fun createFallback(context: Context) {
        val pool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(audioAttributes)
            .build()
        pool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) {
                fallbackLoaded++
                if (fallbackLoaded >= 2) {
                    pendingCorrect?.let { playFallback(it) }
                    pendingCorrect = null
                }
            }
        }
        fallbackCorrectId = pool.load(context.applicationContext, R.raw.answer_correct, 1)
        fallbackWrongId = pool.load(context.applicationContext, R.raw.answer_wrong, 1)
        fallbackPool = pool
    }

    fun play(correct: Boolean) {
        val target = if (correct) correctPlayer else wrongPlayer
        val other = if (correct) wrongPlayer else correctPlayer
        if (target != null) {
            runCatching {
                if (other?.isPlaying == true) other.pause()
                if (target.isPlaying) target.pause()
                target.seekTo(0)
                target.start()
            }
            return
        }
        if (fallbackLoaded >= 2) {
            playFallback(correct)
        } else {
            pendingCorrect = correct
        }
    }

    private fun playFallback(correct: Boolean) {
        val pool = fallbackPool ?: return
        val id = if (correct) fallbackCorrectId else fallbackWrongId
        val volume = if (correct) 0.82f else 0.72f
        runCatching { pool.play(id, volume, volume, 1, 0, 1f) }
    }

    fun release() {
        pendingCorrect = null
        runCatching { correctPlayer?.release() }
        runCatching { wrongPlayer?.release() }
        runCatching { fallbackPool?.release() }
        fallbackPool = null
    }
}
