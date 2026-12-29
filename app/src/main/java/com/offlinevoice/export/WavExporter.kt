package com.offlinevoice.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.offlinevoice.engine.SpeechAudio
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

object WavExporter {
    fun save(context: Context, audio: SpeechAudio): String {
        val name = "OfflineVoice_${System.currentTimeMillis()}.wav"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/OfflineVoice")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Не удалось создать WAV-файл")
        try {
            resolver.openOutputStream(uri)?.use { out -> writeWav(out, audio) }
                ?: error("Не удалось открыть WAV-файл")
            if (Build.VERSION.SDK_INT >= 29) {
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            } else {
                MediaScannerConnection.scanFile(context, arrayOf(uri.path ?: ""), arrayOf("audio/wav"), null)
            }
            return uri.toString()
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    private fun writeWav(out: OutputStream, audio: SpeechAudio) {
        val dataBytes = audio.samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataBytes)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(audio.sampleRate)
        header.putInt(audio.sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataBytes)
        out.write(header.array())
        val buffer = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
        audio.samples.forEach { sample ->
            if (buffer.remaining() < 2) {
                out.write(buffer.array(), 0, buffer.position())
                buffer.clear()
            }
            val pcm = (sample.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
            buffer.putShort(pcm)
        }
        if (buffer.position() > 0) out.write(buffer.array(), 0, buffer.position())
    }
}
