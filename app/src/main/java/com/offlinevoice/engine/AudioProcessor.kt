package com.offlinevoice.engine

import kotlin.math.PI
import kotlin.math.sin

object AudioProcessor {
    // Resampling changes pitch and duration together; this is intentionally a simple offline effect.
    fun changePitch(input: FloatArray, factor: Float): FloatArray {
        val ratio = factor.coerceIn(0.75f, 1.25f)
        if (ratio == 1f || input.isEmpty()) return input
        val outSize = (input.size / ratio).toInt().coerceAtLeast(1)
        return FloatArray(outSize) { i ->
            val position = i * ratio
            val left = position.toInt().coerceIn(0, input.lastIndex)
            val right = (left + 1).coerceAtMost(input.lastIndex)
            val fraction = position - left
            input[left] * (1f - fraction) + input[right] * fraction
        }
    }

    // High-pass filter plus a small amount of shaped noise. This is an effect, not real vocal whisper synthesis.
    fun whisper(input: FloatArray, sampleRate: Int): FloatArray {
        if (input.isEmpty()) return input
        val cutoff = 900f
        val rc = 1f / (2f * PI.toFloat() * cutoff)
        val dt = 1f / sampleRate.coerceAtLeast(1)
        val alpha = rc / (rc + dt)
        var previousInput = 0f
        var previousOutput = 0f
        return FloatArray(input.size) { i ->
            val x = input[i]
            val high = alpha * (previousOutput + x - previousInput)
            previousInput = x
            previousOutput = high
            val deterministicNoise = sin(i * 12.9898f) * 0.003f
            (high * 0.55f + deterministicNoise).coerceIn(-1f, 1f)
        }
    }
}
