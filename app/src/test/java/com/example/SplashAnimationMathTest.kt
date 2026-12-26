package com.example

import com.example.ui.screens.SeasonalSplashMath
import com.example.ui.screens.SplashMath
import com.example.ui.theme.AppThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashAnimationMathTest {

    @Test
    fun duration_isFourAndHalfSeconds() {
        assertEquals(4.5f, SplashMath.DURATION_SECONDS, 0.001f)
    }

    @Test
    fun easing_curvesAreBoundedAndMonotonic() {
        var prevOut = 0f
        var prevIo = 0f
        for (i in 0..100) {
            val k = i / 100f
            val vOut = SplashMath.easeOutQuart(k)
            val vIo = SplashMath.easeInOutCubic(k)
            assertTrue("easeOutQuart monotonic at $k", vOut >= prevOut - 1e-6f)
            assertTrue("easeInOutCubic monotonic at $k", vIo >= prevIo - 1e-6f)
            assertTrue(vOut in 0f..1f)
            assertTrue(vIo in 0f..1f)
            prevOut = vOut
            prevIo = vIo
        }
        assertEquals(0f, SplashMath.easeInOutCubic(0f), 1e-5f)
        assertEquals(0.5f, SplashMath.easeInOutCubic(0.5f), 1e-5f)
        assertEquals(1f, SplashMath.easeInOutCubic(1f), 1e-5f)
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
        assertEquals(230f, wTablet, 0.01f)
    }

    @Test
    fun appTheme_fromWireParsesValidValuesAndFallsBackToStandard() {
        assertEquals(AppThemeId.STANDARD, AppThemeId.fromWire("standard"))
        assertEquals(AppThemeId.RAMADAN, AppThemeId.fromWire("ramadan"))
        assertEquals(AppThemeId.EID_FITR, AppThemeId.fromWire("eid_fitr"))
        assertEquals(AppThemeId.EID_ADHA, AppThemeId.fromWire("eid_adha"))

        // Whitespace / case tolerance
        assertEquals(AppThemeId.RAMADAN, AppThemeId.fromWire("  RAMADAN "))
        assertEquals(AppThemeId.EID_FITR, AppThemeId.fromWire("Eid_Fitr"))

        // Missing or invalid always defaults to STANDARD
        assertEquals(AppThemeId.STANDARD, AppThemeId.fromWire(null))
        assertEquals(AppThemeId.STANDARD, AppThemeId.fromWire(""))
        assertEquals(AppThemeId.STANDARD, AppThemeId.fromWire("unknown_theme"))
        assertEquals(AppThemeId.STANDARD, AppThemeId.fromWire("christmas"))
    }

    @Test
    fun seasonalThemes_haveExpectedDurationsAndMathBounds() {
        assertEquals(4.5f, AppThemeId.STANDARD.splashDurationSeconds, 0.001f)
        assertEquals(5.0f, AppThemeId.RAMADAN.splashDurationSeconds, 0.001f)
        assertEquals(4.5f, AppThemeId.EID_FITR.splashDurationSeconds, 0.001f)
        assertEquals(4.5f, AppThemeId.EID_ADHA.splashDurationSeconds, 0.001f)

        assertEquals(0f, SeasonalSplashMath.outCubic(0f), 1e-5f)
        assertEquals(1f, SeasonalSplashMath.outCubic(1f), 1e-5f)
        assertEquals(0f, SeasonalSplashMath.ioCubic(0f), 1e-5f)
        assertEquals(0.5f, SeasonalSplashMath.ioCubic(0.5f), 1e-5f)
        assertEquals(1f, SeasonalSplashMath.ioCubic(1f), 1e-5f)
        assertEquals(1f, SeasonalSplashMath.backOut(1f), 1e-5f)
        for (i in 0..50) {
            val v = SeasonalSplashMath.rnd(i)
            assertTrue("rnd($i) in [0, 1): $v", v >= 0f && v < 1f)
        }
    }
}

