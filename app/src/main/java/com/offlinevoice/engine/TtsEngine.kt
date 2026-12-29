package com.offlinevoice.engine

import android.content.Context
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import com.offlinevoice.model.TtsSettings
import com.offlinevoice.model.Voice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SpeechAudio(val samples: FloatArray, val sampleRate: Int)

class TtsEngine(private val context: Context) {
    suspend fun synthesize(text: String, voice: Voice, settings: TtsSettings): SpeechAudio =
        withContext(Dispatchers.IO) {
            require(text.isNotBlank()) { "Введите текст для озвучивания" }
            val dir = ModelAssets.install(context, voice.assetFolder)
            val vits = OfflineTtsVitsModelConfig.builder()
                .setModel("${dir.absolutePath}/model.onnx")
                .setTokens("${dir.absolutePath}/tokens.txt")
                .setDataDir("${dir.absolutePath}/espeak-ng-data")
                .setNoiseScale(settings.liveliness.coerceIn(0.1f, 1.5f))
                .setNoiseScaleW(settings.noiseScaleW.coerceIn(0.1f, 1.5f))
                .build()
            val model = OfflineTtsModelConfig.builder()
                .setVits(vits)
                .setNumThreads(2)
                .setDebug(false)
                .setProvider("cpu")
                .build()
            val config = OfflineTtsConfig.builder()
                .setModel(model)
                .setMaxNumSentences(1)
                .build()
            val tts = OfflineTts(config)
            try {
                val audio = tts.generate(text, 0, settings.speed.coerceIn(0.5f, 2f))
                val sampleRate = audio.getSampleRate()
                val pitched = AudioProcessor.changePitch(audio.getSamples(), settings.pitch)
                val processed = if (settings.whisper) AudioProcessor.whisper(pitched, sampleRate) else pitched
                SpeechAudio(processed, sampleRate)
            } finally {
                tts.release()
            }
        }
}
