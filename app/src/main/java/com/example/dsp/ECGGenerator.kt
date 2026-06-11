package com.example.dsp

import kotlin.math.PI
import kotlin.math.sin

object ECGGenerator {

    /**
     * Generates a block of high-fidelity synthetic 1-lead ECG samples (scaled as raw 12-bit values around 2048).
     * @param count Number of samples to generate in this slice
     * @param startIndex The continuous overall starting index parameter for phase continuity
     * @param fs Sample rate in Hz (defaults to 250)
     */
    fun generateBlock(count: Int, startIndex: Long, fs: Float = 250f): List<Float> {
        val samples = mutableListOf<Float>()
        val heartRateBpm = 75.0f
        val heartRateHz = heartRateBpm / 60.0f // 1.25 Hz

        for (i in 0 until count) {
            val totalIndex = startIndex + i
            val t = totalIndex / fs

            // Phase within a single cardiac cycle [0..1]
            val cycleLengthSamples = Math.round(fs / heartRateHz)
            val cyclePosition = (totalIndex % cycleLengthSamples).toFloat() / cycleLengthSamples

            var signalValue = 2048.0f // Base reference value for 12-bit ADC offset

            // 1. P-Wave (moderate, rounded positive lobe)
            if (cyclePosition > 0.1f && cyclePosition < 0.18f) {
                val pPosition = (cyclePosition - 0.1f) / 0.08f
                signalValue += 50.0f * sin(pPosition * PI.toFloat())
            }

            // 2. QRS Complex (sharp ventricular depolarization)
            if (cyclePosition >= 0.22f && cyclePosition < 0.24f) {
                // Q dip
                val qPosition = (cyclePosition - 0.22f) / 0.02f
                signalValue -= 60.0f * sin(qPosition * PI.toFloat())
            } else if (cyclePosition >= 0.24f && cyclePosition < 0.27f) {
                // R peak
                val rPosition = (cyclePosition - 0.24f) / 0.03f
                signalValue += 600.0f * sin(rPosition * PI.toFloat())
            } else if (cyclePosition >= 0.27f && cyclePosition < 0.30f) {
                // S dip
                val sPosition = (cyclePosition - 0.27f) / 0.03f
                signalValue -= 120.0f * sin(sPosition * PI.toFloat())
            }

            // 3. T-Wave (slower, broader positive lobe)
            if (cyclePosition > 0.37f && cyclePosition < 0.54f) {
                val tPosition = (cyclePosition - 0.37f) / 0.17f
                signalValue += 90.0f * sin(tPosition * PI.toFloat())
            }

            // Add Baseline Wander (very slow 0.15Hz harmonic oscillation representation)
            signalValue += 130.0f * sin(2.0f * PI.toFloat() * 0.15f * t)

            // Add High Frequency white noise component representing muscle artifacts
            signalValue += (Math.random().toFloat() - 0.5f) * 14.0f

            samples.add(signalValue)
        }

        return samples
    }
}
