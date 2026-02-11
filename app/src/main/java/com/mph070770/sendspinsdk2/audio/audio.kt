package com.mph070770.sendspinsdk2.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

class audio {
}

class AudioPlaybackEngine {
    private var audioTrack: AudioTrack? = null
    private var muted = false
    private var volumePercent = 100

    fun configure(sampleRate: Int = 44_100, channels: Int = 2, bitDepth: Int = 16) {
        val channelConfig = if (channels == 1) AudioFormat.CHANNEL_OUT_MONO else AudioFormat.CHANNEL_OUT_STEREO
        val encoding = if (bitDepth == 16) AudioFormat.ENCODING_PCM_16BIT else AudioFormat.ENCODING_PCM_8BIT
        val minBuffer = AudioTrack.getMinBufferSize(sampleRate, channelConfig, encoding)

        audioTrack?.release()
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(encoding)
                    .setChannelMask(channelConfig)
                    .build()
            )
            .setBufferSizeInBytes(minBuffer * 4)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack?.play()
        applyVolume()
    }

    fun playPcmChunk(data: ByteArray) {
        val track = audioTrack ?: return
        track.write(data, 0, data.size, AudioTrack.WRITE_NON_BLOCKING)
    }

    fun setVolume(volume: Int, muted: Boolean) {
        this.volumePercent = volume.coerceIn(0, 100)
        this.muted = muted
        applyVolume()
    }

    private fun applyVolume() {
        val track = audioTrack ?: return
        val gain = if (muted) 0f else (volumePercent / 100f)
        track.setVolume(gain)
    }

    fun clear() {
        audioTrack?.pause()
        audioTrack?.flush()
        audioTrack?.play()
    }

    fun stop() {
        audioTrack?.stop()
        audioTrack?.release()
        audioTrack = null
    }
}