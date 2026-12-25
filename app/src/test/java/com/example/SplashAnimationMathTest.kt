package com.example

import com.example.ui.screens.SplashMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashAnimationMathTest {

    @Test
    fun duration_isSixSeconds() {
        assertEquals(6.0f, SplashMath.DURATION_SECONDS, 0.001f)
    }

    @Test
    fun easing_curvesAreBoundedAndMonotonic() {
        var prevOut = 0f
        var prevIo = 0f
        for (i in 0..100) {
            val k = i / 100f
            val vOut = SplashMath.easeOutQuart(k)
            val vIo = SplashMath.easeInOutQuart(k)
            assertTrue("easeOutQuart monotonic at $k", vOut >= prevOut - 1e-6f)
            assertTrue("easeInOutQuart monotonic at $k", vIo >= prevIo - 1e-6f)
            assertTrue(vOut in 0f..1f)
            assertTrue(vIo in 0f..1f)
            prevOut = vOut
            prevIo = vIo
        }
        assertEquals(0f, SplashMath.easeInOutQuart(0f), 1e-5f)
        assertEquals(0.5f, SplashMath.easeInOutQuart(0.5f), 1e-5f)
        assertEquals(1f, SplashMath.easeInOutQuart(1f), 1e-5f)
    }

    @Test
    fun finalLogo_fitsInsideSafeBoundsAcrossFormFactors() {
        val ratio = 472f / 511f

        // 320dp small phone portrait
        val wSmall = SplashMath.fitFinalLogoWidth(320f, 568f, ratio, 0f, 24f, 0f, 24f)
        assertTrue(wSmall <= 320f - 24f)
        assertTrue(wSmall * ratio <= 568f - 48f)

        // Short landscape phone with side punch-hole + home indicator
        val wLand = SplashMath.fitFinalLogoWidth(640f, 320f, ratio, 36f, 0f, 0f, 24f)
        val hLand = wLand * ratio
        assertTrue("Landscape width fits with symmetric centering margin", wLand <= 640f - 72f - 24f)
        assertTrue("Landscape height fits above home indicator", hLand <= 320f - 48f - 24f)

        // Tablet portrait/landscape
        val wTablet = SplashMath.fitFinalLogoWidth(1024f, 768f, ratio, 0f, 24f, 0f, 24f)
        assertEquals(220f, wTablet, 0.01f)
    }
}
