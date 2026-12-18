package com.example.eltiempo

import com.example.eltiempo.sensors.ShakeDetector
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    private val g = 9.80665f
    private val detector = ShakeDetector(thresholdG = 2.7f, minIntervalMs = 1000)

    @Test
    fun movilEnReposo_noEsSacudida() {
        assertFalse(detector.isShake(0f, 0f, g, timestampMs = 0)) // 1 g
    }

    @Test
    fun movimientoSuave_noEsSacudida() {
        assertFalse(detector.isShake(1.5f * g, 0f, g, timestampMs = 0)) // ~1,8 g
    }

    @Test
    fun movimientoFuerte_esSacudida() {
        assertTrue(detector.isShake(2.5f * g, 1.5f * g, g, timestampMs = 0)) // ~3,1 g
    }

    @Test
    fun variasLecturasFuertesSeguidas_cuentanComoUnaSola() {
        assertTrue(detector.isShake(3f * g, 0f, 0f, timestampMs = 5_000))
        assertFalse(detector.isShake(3f * g, 0f, 0f, timestampMs = 5_300))
        assertFalse(detector.isShake(3f * g, 0f, 0f, timestampMs = 5_999))
        assertTrue(detector.isShake(3f * g, 0f, 0f, timestampMs = 6_000))
    }
}
