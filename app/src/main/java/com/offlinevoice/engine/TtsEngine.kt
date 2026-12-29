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
            val modelFile = java.io.File(dir, "model.onnx")
            val tokensFile = java.io.File(dir, "tokens.txt")
            val phonemeData = java.io.File(dir, "espeak-ng-data")
            check(modelFile.isFile && modelFile.length() > 0L) { "Файл нейросети не найден: ${modelFile.name}" }
            check(tokensFile.isFile && tokensFile.length() > 0L) { "Файл tokens.txt не найден" }
            check(phonemeData.isDirectory) { "Данные eSpeak-NG не найдены" }

            val vits = OfflineTtsVitsModelConfig(
                model = modelFile.absolutePath,
                tokens = tokensFile.absolutePath,
                dataDir = phonemeData.absolutePath,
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
                check(tts.sampleRate() > 0) { "Sherpa-ONNX не смог инициализировать аудиомодель" }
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
