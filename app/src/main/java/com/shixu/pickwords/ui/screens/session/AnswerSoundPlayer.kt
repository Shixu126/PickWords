package com.shixu.pickwords.ui.screens.session

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import com.shixu.pickwords.R

/**
 * Short answer cues belong on the media stream. SoundPool is preloaded and
 * avoids the start-up latency of MediaPlayer; MediaPlayer is only a fallback
 * when the platform refuses to create or decode the SoundPool samples.
 */
class AnswerSoundPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private var soundPool: SoundPool? = null
    private var correctSoundId = 0
    private var wrongSoundId = 0
    private val loadedSamples = mutableSetOf<Int>()
    private var pendingCorrect: Boolean? = null
    private var fallbackCreating = false
    private var mediaCorrect: MediaPlayer? = null
    private var mediaWrong: MediaPlayer? = null

    init {
        val pool = runCatching {
            SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(audioAttributes)
                .build()
        }.getOrNull()
        if (pool == null) {
            useMediaFallback()
        } else {
            soundPool = pool
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedSamples += sampleId
                    if (loadedSamples.size >= 2) {
                        pendingCorrect?.let { playPooled(it) }
                        pendingCorrect = null
                    }
                } else {
                    useMediaFallback()
                }
            }
            correctSoundId = pool.load(appContext, R.raw.answer_correct, 1)
            wrongSoundId = pool.load(appContext, R.raw.answer_wrong, 1)
            if (correctSoundId == 0 || wrongSoundId == 0) {
                useMediaFallback()
            }
        }
    }

    fun play(correct: Boolean) {
        if (mediaCorrect != null || mediaWrong != null) {
            playFallback(correct)
            return
        }
        if (soundPool != null && loadedSamples.size >= 2) {
            playPooled(correct)
        } else if (soundPool != null) {
            pendingCorrect = correct
        } else {
            useMediaFallback()
            playFallback(correct)
        }
    }

    private fun playPooled(correct: Boolean) {
        val pool = soundPool ?: return
        val id = if (correct) correctSoundId else wrongSoundId
        if (id == 0) {
            useMediaFallback()
            playFallback(correct)
            return
        }
        val stream = runCatching { pool.play(id, 1f, 1f, 2, 0, 1f) }.getOrDefault(0)
        if (stream == 0) {
            useMediaFallback()
            playFallback(correct)
        }
    }

    private fun useMediaFallback() {
        if (fallbackCreating || mediaCorrect != null || mediaWrong != null) return
        fallbackCreating = true
        runCatching { soundPool?.release() }
        soundPool = null
        loadedSamples.clear()
        mediaCorrect = createMediaPlayer(R.raw.answer_correct)
        mediaWrong = createMediaPlayer(R.raw.answer_wrong)
        fallbackCreating = false
        pendingCorrect?.let { playFallback(it) }
        pendingCorrect = null
    }

    private fun createMediaPlayer(resourceId: Int): MediaPlayer? =
        runCatching {
            MediaPlayer.create(
                appContext,
                resourceId,
                audioAttributes,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
        }.getOrNull()?.apply { setVolume(1f, 1f) }

    private fun playFallback(correct: Boolean) {
        val target = if (correct) mediaCorrect else mediaWrong
        val other = if (correct) mediaWrong else mediaCorrect
        if (target == null) return
        runCatching {
            if (other?.isPlaying == true) other.pause()
            if (target.isPlaying) target.pause()
            target.seekTo(0)
            target.start()
        }
    }

    fun release() {
        pendingCorrect = null
        runCatching { soundPool?.release() }
        soundPool = null
        runCatching { mediaCorrect?.release() }
        runCatching { mediaWrong?.release() }
        mediaCorrect = null
        mediaWrong = null
    }
}