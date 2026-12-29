package com.offlinevoice.model

enum class Emotion(val title: String, val speed: Float, val noise: Float, val noiseW: Float, val pitch: Float, val whisper: Boolean = false) {
    NEUTRAL("Нейтральный", 1.00f, 0.667f, 0.80f, 1.00f),
    HAPPY("Радостный / Бодрый", 0.92f, 0.78f, 0.86f, 1.08f),
    CALM("Грустный / Спокойный", 1.12f, 0.55f, 0.72f, 0.94f),
    DRAMATIC("Строгий / Драматичный", 1.04f, 0.72f, 0.90f, 0.97f),
    WHISPER("Шёпот", 1.08f, 0.60f, 0.80f, 1.00f, true)
}
