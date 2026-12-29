package com.offlinevoice.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioPlayer {
    suspend fun play(audio: SpeechAudio, onProgress: (Float) -> Unit = {}) = withContext(Dispatchers.IO) {
        val minBytes = AudioTrack.getMinBufferSize(
            audio.sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_FLOAT
        ).coerceAtLeast(4096)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(audio.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .build()
            )
            .setBufferSizeInBytes(minBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        try {
            track.play()
            val chunk = 4096
            var offset = 0
            while (offset < audio.samples.size) {
                val count = minOf(chunk, audio.samples.size - offset)
                val written = track.write(audio.samples, offset, count, AudioTrack.WRITE_BLOCKING)
                if (written < 0) error("AudioTrack write error: $written")
                offset += written
                onProgress(offset.toFloat() / audio.samples.size.coerceAtLeast(1))
            }
            track.stop()
        } finally {
            track.release()
        }
    }
}
