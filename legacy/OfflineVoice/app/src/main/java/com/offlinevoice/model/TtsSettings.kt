package com.offlinevoice.model

data class TtsSettings(
    val speed: Float = 1f,
    val pitch: Float = 1f,
    val liveliness: Float = 0.667f,
    val noiseScaleW: Float = 0.8f,
    val whisper: Boolean = false
)
