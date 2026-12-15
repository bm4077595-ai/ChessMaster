package com.chessmaster.ui.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/** Small original synthesized ambient loop. Generated in memory; no network or audio asset required. */
internal class AmbientMusicPlayer {
    private var track: AudioTrack? = null
    private var enabled = false

    @Synchronized
    fun setEnabled(value: Boolean) {
        enabled = value
        if (value) {
            val player = track ?: createTrack().also { track = it }
            if (player.playState != AudioTrack.PLAYSTATE_PLAYING) player.play()
        } else {
            track?.pause()
            track?.flush()
        }
    }

    @Synchronized
    fun release() {
        enabled = false
        track?.runCatching { stop() }
        track?.release()
        track = null
    }

    private fun createTrack(): AudioTrack {
        val sampleRate = 22_050
        val seconds = 8
        val count = sampleRate * seconds
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val swell = 0.72 + 0.28 * sin(2.0 * PI * 0.25 * t)
            val chord =
                0.42 * sin(2.0 * PI * 110.0 * t) +
                0.28 * sin(2.0 * PI * 164.81 * t) +
                0.20 * sin(2.0 * PI * 220.0 * t) +
                0.10 * sin(2.0 * PI * 329.63 * t)
            samples[i] = (chord * swell * 1500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val minBuffer = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, count * 2))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        player.write(samples, 0, samples.size)
        player.setLoopPoints(0, samples.size, -1)
        player.setVolume(0.18f)
        return player
    }
}
