package com.example.dsp

import kotlin.math.PI
import kotlin.math.sqrt

object ECGDSP {

    /**
     * Applies a 0.5Hz to 45Hz Bandpass Filter using cascaded high-pass and low-pass RC filters.
     */
    fun applyBandpassFilter(signal: List<Float>, fs: Float = 250f): List<Float> {
        if (signal.isEmpty()) return emptyList()
        val n = signal.size
        val hpFiltered = FloatArray(n)
        val output = FloatArray(n)

        // 1. High-Pass Filter (0.5 Hz Cutoff)
        val dt = 1.0f / fs
        val hpFc = 0.5f
        val hpRC = 1.0f / (2.0f * PI.toFloat() * hpFc)
        val hpAlpha = hpRC / (hpRC + dt)

        hpFiltered[0] = signal[0]
        for (i in 1 until n) {
            hpFiltered[i] = hpAlpha * (hpFiltered[i - 1] + signal[i] - signal[i - 1])
        }

        // 2. Low-Pass Filter (45 Hz Cutoff)
        val lpFc = 45.0f
        val lpRC = 1.0f / (2.0f * PI.toFloat() * lpFc)
        val lpAlpha = dt / (lpRC + dt)

        output[0] = hpFiltered[0]
        for (i in 1 until n) {
            output[i] = output[i - 1] + lpAlpha * (hpFiltered[i] - output[i - 1])
        }

        return output.toList()
    }

    /**
     * Pan-Tompkins Peak Detection Pipeline
     */
    fun detectRPeaks(signal: List<Float>, fs: Float = 250f): List<Int> {
        val n = signal.size
        val fsInt = fs.toInt()
        if (n < fsInt) return emptyList()

        // 1. Derivative Filter: emphasizes high-slope characteristics of QRS complex
        val derivative = FloatArray(n)
        for (i in 3 until n - 2) {
            derivative[i] = (2f * signal[i + 1] + signal[i] - signal[i - 2] - 2f * signal[i - 3]) / 8f
        }

        // 2. Squaring Function: non-linear amplification of derivative signal
        val squared = FloatArray(n)
        for (i in 0 until n) {
            squared[i] = derivative[i] * derivative[i]
        }

        // 3. Moving Window Integration (approx 150ms window -> 0.150 * 250 = 37 samples)
        val windowSize = Math.round(0.150f * fs)
        val integrated = FloatArray(n)
        var currentSum = 0f
        for (i in 0 until n) {
            currentSum += squared[i]
            if (i >= windowSize) {
                currentSum -= squared[i - windowSize]
                integrated[i] = currentSum / windowSize
            } else {
                integrated[i] = currentSum / (i + 1)
            }
        }

        // 4. Thresholding and peak extraction
        val rPeaks = mutableListOf<Int>()
        var sumIntegrated = 0f
        for (i in 0 until n) {
            sumIntegrated += integrated[i]
        }
        val meanIntegrated = sumIntegrated / n
        val threshold = meanIntegrated * 1.8f // Empirical adaptive scale threshold

        val minInterval = Math.round(0.25f * fs) // 250ms refractory period (240 bpm max)
        var lastPeakIndex = -minInterval

        for (i in 1 until n - 1) {
            if (integrated[i] > threshold && integrated[i] > integrated[i - 1] && integrated[i] > integrated[i + 1]) {
                if (i - lastPeakIndex > minInterval) {
                    // Local search in original signal to find true R-peak
                    val searchStart = Math.max(0, i - Math.round(0.08f * fs))
                    val searchEnd = Math.min(n - 1, i + Math.round(0.08f * fs))
                    var maxVal = -Float.MAX_VALUE
                    var exactPeak = i
                    for (j in searchStart..searchEnd) {
                        if (signal[j] > maxVal) {
                            maxVal = signal[j]
                            exactPeak = j
                        }
                    }
                    rPeaks.add(exactPeak)
                    lastPeakIndex = exactPeak
                }
            }
        }

        return rPeaks
    }

    /**
     * Calculates Heart Rate Variability (HRV) using RMSSD method.
     * RMSSD = sqrt( mean( (RR_i+1 - RR_i)^2 ) )
     */
    fun calculateRMSSD(peaks: List<Int>, fs: Float = 250f): Double {
        if (peaks.size < 3) return 0.0

        val rrIntervalsMs = mutableListOf<Double>()
        for (i in 1 until peaks.size) {
            val intervalSamples = peaks[i] - peaks[i - 1]
            rrIntervalsMs.add((intervalSamples / fs.toDouble()) * 1000.0)
        }

        if (rrIntervalsMs.size < 2) return 0.0

        var sumSquaredDifferences = 0.0
        for (i in 1 until rrIntervalsMs.size) {
            val diff = rrIntervalsMs[i] - rrIntervalsMs[i - 1]
            sumSquaredDifferences += diff * diff
        }

        val denominator = rrIntervalsMs.size - 1
        if (denominator <= 0) return 0.0

        val meanSqDiff = sumSquaredDifferences / denominator
        return sqrt(meanSqDiff)
    }
}
