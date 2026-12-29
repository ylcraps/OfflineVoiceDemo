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
            val vits = OfflineTtsVitsModelConfig(
                model = "${dir.absolutePath}/model.onnx",
                tokens = "${dir.absolutePath}/tokens.txt",
                dataDir = "${dir.absolutePath}/espeak-ng-data",
                noiseScale = settings.liveliness.coerceIn(0.1f, 1.5f),
                noiseScaleW = settings.noiseScaleW.coerceIn(0.1f, 1.5f)
            )
            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = vits,
                    numThreads = 2,
                    debug = false,
                    provider = "cpu"
                ),
                maxNumSentences = 1
            )
            val tts = OfflineTts(config = config)
            try {
                val audio = tts.generate(
                    text = text,
                    sid = 0,
                    speed = settings.speed.coerceIn(0.5f, 2f)
                )
                val pitched = AudioProcessor.changePitch(audio.samples, settings.pitch)
                val processed = if (settings.whisper) AudioProcessor.whisper(pitched, audio.sampleRate) else pitched
                SpeechAudio(processed, audio.sampleRate)
            } finally {
                tts.release()
            }
        }
}
