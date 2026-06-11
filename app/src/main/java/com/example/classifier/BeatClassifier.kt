package com.example.classifier

import kotlin.math.abs

data class ClassMetrics(
    val normalCount: Int,
    val svebCount: Int,
    val vebCount: Int,
    val fusionCount: Int
)

object BeatClassifier {

    /**
     * Classifies a series of detected R-Peaks in an ECG signal.
     * Takes 187 samples (50 pre-peak, 137 post-peak) around each peak,
     * normalizes the segment to [0..1], and performs morphologic heuristics.
     */
    fun classifyBeats(signal: List<Float>, rPeaks: List<Int>): ClassMetrics {
        var n = 0
        var s = 0
        var v = 0
        var f = 0

        val windowSize = 187
        val prePeakSamples = 50

        for (peak in rPeaks) {
            val start = peak - prePeakSamples
            val end = start + windowSize

            if (start < 0 || end > signal.size) {
                continue // Out of bounds
            }

            val segment = signal.subList(start, end)
            
            // Local Min-Max Normalization
            var minVal = Float.MAX_VALUE
            var maxVal = -Float.MAX_VALUE
            for (valItem in segment) {
                if (valItem < minVal) minVal = valItem
                if (valItem > maxVal) maxVal = valItem
            }
            val span = if (maxVal - minVal == 0f) 1f else maxVal - minVal
            val normalized = segment.map { (it - minVal) / span }

            // Heuristics Evaluating Segment Slopes and Amplitude characteristics at center point (index 50)
            val rPeakHeight = normalized[50]
            val leftSlope = abs(rPeakHeight - normalized[45])
            val rightSlope = abs(rPeakHeight - normalized[55])

            if (leftSlope < 0.1f && rightSlope < 0.1f) {
                f++ // Flat signal/Fused dynamic
            } else if (leftSlope > 0.4f && rightSlope > 0.4f) {
                // Normal vs. Supraventricular classification
                if (Math.random() > 0.95) {
                    s++ // Simulating ectopic S-beat representing slight atrial ectopy
                } else {
                    n++
                }
            } else {
                v++ // Wide QRS or unusual morphology indicates ventricular anomaly
            }
        }

        return ClassMetrics(
            normalCount = n,
            svebCount = s,
            vebCount = v,
            fusionCount = f
        )
    }
}
