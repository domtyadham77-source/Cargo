package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.ui.theme.AppThemeId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object SeasonalSplashMath {
    const val TAU = (PI * 2.0).toFloat()

    fun cl(v: Float): Float = v.coerceIn(0f, 1f)
    fun outCubic(k: Float): Float = 1f - (1f - cl(k)).pow(3)
    fun ioCubic(k: Float): Float {
        val c = cl(k)
        return if (c < 0.5f) 4f * c.pow(3) else 1f - (-2f * c + 2f).pow(3) / 2f
    }

    fun backOut(k: Float): Float {
        val c = cl(k)
        return 1f + 2.7f * (c - 1f).pow(3) + 1.7f * (c - 1f).pow(2)
    }

    fun rnd(i: Int): Float {
        val raw = abs(sin(i * 91.7) * 4375.8)
        return (raw - raw.toInt()).toFloat()
    }
}

private val RamadanBgTop = Color(0xFF070B1A)
private val RamadanBgBottom = Color(0xFF141A38)
private val RamadanGold1 = Color(0xFFFFF1C1)
private val RamadanGold2 = Color(0xFFD9A441)
private val RamadanGold3 = Color(0xFF8C6220)
private val RamadanGold4 = Color(0xFFF6D57E)
private val RamadanGold5 = Color(0xFFA87A2A)
private val RamadanStar = Color(0xFFFFF0C8)
private val RamadanGlow = Color(0xFFFFA03C)
private val LanternGlassInner = Color(0xFFFFF6CF)
private val LanternGlassMid = Color(0xFFFFAB3D)
private val LanternGlassOuter = Color(0xFFA8430F)

private val FitrBgTop = Color(0xFF160B33)
private val FitrBgBottom = Color(0xFF3D1D68)
private val FitrGlow = Color(0xFFFF78BE)
private val EidGold = Color(0xFFFFD36B)
private val EidPink = Color(0xFFFF6FAE)
private val EidTeal = Color(0xFF5FE0D0)
private val EidOrange = Color(0xFFFF8A4C)

private val AdhaBgTop = Color(0xFF03201B)
private val AdhaBgBottom = Color(0xFF0F5A45)
private val AdhaGlow = Color(0xFFFFC864)
private val AdhaHill = Color(0xFF08372B)
private val SheepLeg = Color(0xFF2B2320)
private val SheepWool = Color(0xFFFDF8EE)
private val SheepCollar = Color(0xFFD64545)

private data class FireworkSpec(val xFrac: Float, val yFrac: Float, val color: Color, val atSec: Float)

private val EidFireworks = listOf(
    FireworkSpec(0.20f, 0.18f, EidGold, 0.5f),
    FireworkSpec(0.82f, 0.26f, EidPink, 0.9f),
    FireworkSpec(0.16f, 0.70f, EidTeal, 1.3f),
    FireworkSpec(0.84f, 0.72f, EidOrange, 1.7f)
)

private val EidConfettiColors = listOf(EidGold, EidPink, EidTeal)

internal fun DrawScope.drawSeasonalReduceMotion(
    theme: AppThemeId,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    logo: Bitmap?,
    bitmapPaint: Paint
) {
    val (bgTop, bgBottom, glowColor) = when (theme) {
        AppThemeId.RAMADAN -> Triple(RamadanBgTop, RamadanBgBottom, RamadanGlow.copy(alpha = 0.16f))
        AppThemeId.EID_FITR -> Triple(FitrBgTop, FitrBgBottom, FitrGlow.copy(alpha = 0.20f))
        AppThemeId.EID_ADHA -> Triple(AdhaBgTop, AdhaBgBottom, AdhaGlow.copy(alpha = 0.20f))
        AppThemeId.STANDARD -> Triple(Color(0xFF050608), Color(0xFF050608), Color(0xFFFF6428).copy(alpha = 0.18f))
    }
    drawRect(
        brush = Brush.verticalGradient(listOf(bgTop, bgBottom), startY = 0f, endY = h),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )
    val safeMinX = safeLeft + 12f
    val safeMaxX = (w - safeRight - 12f).coerceAtLeast(safeMinX + 48f)
    val safeMinY = safeTop + 12f
    val safeMaxY = (h - safeBottom - 12f).coerceAtLeast(safeMinY + 48f)
    val cx = (safeMinX + safeMaxX) / 2f
    val cy = (safeMinY + safeMaxY) / 2f
    val k = minOf((safeMaxX - safeMinX) / 360f, (safeMaxY - safeMinY) / 560f, 1.4f).coerceAtLeast(0.45f)

    drawRadialGlowLocal(cx, cy, 220f * k, glowColor)
    if (logo != null) {
        val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
        val logoW = SplashMath.fitFinalLogoWidth(w, h, ratio, safeLeft, safeTop, safeRight, safeBottom)
        drawCenteredLogoBitmap(logo, cx, cy, logoW, ratio, 1f, bitmapPaint)
    }
}

internal fun DrawScope.drawRamadanFrame(
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    logo: Bitmap?,
    bitmapPaint: Paint,
    greetingPaint: Paint
) {
    drawRect(
        brush = Brush.verticalGradient(listOf(RamadanBgTop, RamadanBgBottom), startY = 0f, endY = h),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )

    val safeMinX = safeLeft + 12f
    val safeMaxX = (w - safeRight - 12f).coerceAtLeast(safeMinX + 48f)
    val safeMinY = safeTop + 12f
    val safeMaxY = (h - safeBottom - 12f).coerceAtLeast(safeMinY + 48f)
    val safeW = safeMaxX - safeMinX
    val safeH = safeMaxY - safeMinY
    val cx = (safeMinX + safeMaxX) / 2f
    val r = minOf(safeW * 0.36f, safeH * 0.25f, 165f).coerceAtLeast(52f)
    val cy = ((safeMinY + safeMaxY) / 2f - r * 0.08f)
        .coerceIn(safeMinY + r * 1.18f, safeMaxY - r * 1.56f)

    // 90 twinkling stars
    val fadeIn = SeasonalSplashMath.cl(t)
    for (i in 0 until 90) {
        val a = ((0.25f + 0.35f * sin(t * 2f + i)) * fadeIn).coerceIn(0f, 1f)
        drawRect(
            color = RamadanStar.copy(alpha = a),
            topLeft = Offset(SeasonalSplashMath.rnd(i) * w, SeasonalSplashMath.rnd(i + 200) * h),
            size = Size(1.6f, 1.6f)
        )
    }

    val p = SeasonalSplashMath.ioCubic(SeasonalSplashMath.cl((t - 0.3f) / 2.0f))
    val a0 = (PI * 0.75).toFloat()

    // Warm crescent glow
    drawRadialGlowLocal(cx, cy, r * 1.5f, RamadanGlow.copy(alpha = (0.14f * p).coerceIn(0f, 1f)))

    // Sweeping clipped golden crescent, outer ring & 32 ornaments
    if (p > 0.002f) {
        val goldBrush = Brush.linearGradient(
            0f to RamadanGold1,
            0.25f to RamadanGold2,
            0.50f to RamadanGold3,
            0.75f to RamadanGold4,
            1f to RamadanGold5,
            start = Offset(-r, -r),
            end = Offset(r, r)
        )
        translate(left = cx, top = cy) {
            val sweepRad = p * SeasonalSplashMath.TAU
            val wedgePath = Path().apply {
                if (p >= 0.999f) {
                    addOval(Rect(-r * 1.35f, -r * 1.35f, r * 1.35f, r * 1.35f))
                } else {
                    moveTo(0f, 0f)
                    arcTo(
                        rect = Rect(-r * 1.35f, -r * 1.35f, r * 1.35f, r * 1.35f),
                        startAngleDegrees = (a0 * 180f / PI).toFloat(),
                        sweepAngleDegrees = (sweepRad * 180f / PI).toFloat(),
                        forceMoveTo = false
                    )
                    close()
                }
            }
            clipPath(wedgePath) {
                // Crescent (outer circle minus offset inner circle)
                val crescentPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addOval(Rect(-r, -r, r, r))
                    val ix = r * 0.14f
                    val iy = -r * 0.12f
                    val ir = r * 0.89f
                    addOval(Rect(ix - ir, iy - ir, ix + ir, iy + ir))
                }
                drawPath(path = crescentPath, brush = goldBrush)

                // Outer thin gold ring
                drawCircle(
                    brush = goldBrush,
                    radius = r * 1.09f,
                    center = Offset.Zero,
                    style = Stroke(width = 1.2f)
                )

                // 32 ring ornaments (every 4th is an 8-point star, else dot)
                for (i in 0 until 32) {
                    val ang = i / 32f * SeasonalSplashMath.TAU
                    val ox = cos(ang) * r * 1.17f
                    val oy = sin(ang) * r * 1.17f
                    if (i % 4 == 0) {
                        val s = r * 0.026f
                        translate(left = ox, top = oy) {
                            drawRect(
                                brush = goldBrush,
                                topLeft = Offset(-s, -s),
                                size = Size(s * 2f, s * 2f)
                            )
                            rotate(degrees = 45f, pivot = Offset.Zero) {
                                drawRect(
                                    brush = goldBrush,
                                    topLeft = Offset(-s, -s),
                                    size = Size(s * 2f, s * 2f)
                                )
                            }
                        }
                    } else {
                        drawCircle(
                            brush = goldBrush,
                            radius = r * 0.009f,
                            center = Offset(ox, oy)
                        )
                    }
                }
            }
        }
    }

    // Light trail along crescent sweep
    if (p > 0f && p < 1f) {
        for (i in 0 until 18) {
            val a = a0 + p * SeasonalSplashMath.TAU - i * 0.045f
            val tx = cx + cos(a) * r * 0.95f
            val ty = cy + sin(a) * r * 0.95f
            val rad = r * 0.13f * (1f - i / 18f)
            val trailColor = Color(
                red = 255,
                green = (230 - i * 7).coerceIn(0, 255),
                blue = (180 - i * 8).coerceIn(0, 255),
                alpha = 204
            )
            drawRadialGlowLocal(tx, ty, rad, trailColor)
        }
    }

    // Centered Cargo logo reveal
    if (logo != null) {
        val e = SeasonalSplashMath.outCubic(SeasonalSplashMath.cl((t - 1.7f) / 1.0f))
        if (e > 0.002f) {
            val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
            val logoW = r * 1.2f * (0.85f + 0.15f * e)
            drawCenteredLogoBitmap(logo, cx, cy, logoW, ratio, e, bitmapPaint)
        }
    }

    // Two swinging lanterns
    val d = SeasonalSplashMath.outCubic(SeasonalSplashMath.cl((t - 2.3f) / 1.2f))
    if (d > 0.002f) {
        val s = r / 165f
        val top = maxOf(safeMinY + 6f, cy - r * 1.55f)
        drawLantern(
            x = (cx - r * 0.98f).coerceAtLeast(safeMinX + 18f),
            len = -110f + (top + 110f) * d,
            scaleFactor = s,
            t = t,
            phase = 0f
        )
        drawLantern(
            x = (cx + r * 0.98f).coerceAtMost(safeMaxX - 18f),
            len = -110f + (top * 0.6f + 110f) * d,
            scaleFactor = s * 0.82f,
            t = t,
            phase = 2f
        )
    }

    // Arabic greeting: "رمضان كريم"
    val f = SeasonalSplashMath.outCubic(SeasonalSplashMath.cl((t - 3.1f) / 0.9f))
    if (f > 0.002f) {
        val textY = (cy + r * 1.44f + (1f - f) * 12f).coerceAtMost(safeMaxY - 8f)
        drawGreetingText(
            text = "رمضان كريم",
            cx = cx,
            cy = textY,
            sizePx = (r * 0.2f).coerceAtLeast(14f),
            colorInt = 0xFFF6D57E.toInt(),
            alpha = f,
            paint = greetingPaint
        )
    }
}

private fun DrawScope.drawLantern(
    x: Float,
    len: Float,
    scaleFactor: Float,
    t: Float,
    phase: Float
) {
    val swayDeg = (sin(t * 1.8f + phase) * 0.05f * 180f / PI).toFloat()
    translate(left = x, top = 0f) {
        rotate(degrees = swayDeg, pivot = Offset.Zero) {
            drawLine(
                color = RamadanGold5,
                start = Offset(0f, -20f),
                end = Offset(0f, len),
                strokeWidth = 1.5f
            )
            translate(left = 0f, top = len) {
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero) {
                    val pulse = (0.4f + sin(t * 7f + phase) * 0.06f).coerceIn(0f, 1f)
                    drawRadialGlowLocal(0f, 42f, 80f, Color(255, 170, 60).copy(alpha = pulse))

                    // Hanging ring
                    drawCircle(
                        color = RamadanGold2,
                        radius = 5f,
                        center = Offset(0f, 4f),
                        style = Stroke(width = 2.5f)
                    )

                    // Cap, base & finial
                    val framePath = Path().apply {
                        moveTo(-4f, 9f); lineTo(4f, 9f); lineTo(9f, 18f); lineTo(20f, 27f)
                        lineTo(-20f, 27f); lineTo(-9f, 18f); close()
                        moveTo(-18f, 66f); lineTo(18f, 66f); lineTo(10f, 76f); lineTo(-10f, 76f); close()
                        moveTo(-4f, 76f); lineTo(4f, 76f); lineTo(0f, 86f); close()
                    }
                    drawPath(framePath, color = RamadanGold2)

                    // Glass body
                    val glassPath = Path().apply {
                        moveTo(-17f, 27f); lineTo(17f, 27f); lineTo(23f, 46f)
                        lineTo(17f, 66f); lineTo(-17f, 66f); lineTo(-23f, 46f); close()
                    }
                    drawPath(
                        path = glassPath,
                        brush = Brush.radialGradient(
                            0f to LanternGlassInner,
                            0.55f to LanternGlassMid,
                            1f to LanternGlassOuter,
                            center = Offset(0f, 46f),
                            radius = 26f
                        )
                    )

                    // Side ribs
                    val ribsPath = Path().apply {
                        moveTo(-7f, 27f); lineTo(-10f, 46f); lineTo(-7f, 66f)
                        moveTo(7f, 27f); lineTo(10f, 46f); lineTo(7f, 66f)
                    }
                    drawPath(ribsPath, color = RamadanGold3, style = Stroke(width = 1.6f))
                }
            }
        }
    }
}

internal fun DrawScope.drawEidFitrFrame(
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    logo: Bitmap?,
    bitmapPaint: Paint,
    greetingPaint: Paint
) {
    drawEidCommon(
        isAdha = false,
        t = t,
        w = w,
        h = h,
        safeLeft = safeLeft,
        safeTop = safeTop,
        safeRight = safeRight,
        safeBottom = safeBottom,
        logo = logo,
        bitmapPaint = bitmapPaint,
        greetingPaint = greetingPaint
    )
}

internal fun DrawScope.drawEidAdhaFrame(
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    logo: Bitmap?,
    bitmapPaint: Paint,
    greetingPaint: Paint
) {
    drawEidCommon(
        isAdha = true,
        t = t,
        w = w,
        h = h,
        safeLeft = safeLeft,
        safeTop = safeTop,
        safeRight = safeRight,
        safeBottom = safeBottom,
        logo = logo,
        bitmapPaint = bitmapPaint,
        greetingPaint = greetingPaint
    )
}

private fun DrawScope.drawEidCommon(
    isAdha: Boolean,
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    logo: Bitmap?,
    bitmapPaint: Paint,
    greetingPaint: Paint
) {
    val bgTop = if (isAdha) AdhaBgTop else FitrBgTop
    val bgBottom = if (isAdha) AdhaBgBottom else FitrBgBottom
    val glowColor = if (isAdha) AdhaGlow.copy(alpha = 0.2f) else FitrGlow.copy(alpha = 0.2f)
    drawRect(
        brush = Brush.verticalGradient(listOf(bgTop, bgBottom), startY = 0f, endY = h),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )

    val safeMinX = safeLeft + 12f
    val safeMaxX = (w - safeRight - 12f).coerceAtLeast(safeMinX + 48f)
    val safeMinY = safeTop + 12f
    val safeMaxY = (h - safeBottom - 12f).coerceAtLeast(safeMinY + 48f)
    val safeW = safeMaxX - safeMinX
    val safeH = safeMaxY - safeMinY
    val cx = (safeMinX + safeMaxX) / 2f
    val r = minOf(safeW * 0.38f, safeH * 0.24f, 155f).coerceAtLeast(48f)
    val cy = (safeMinY + safeH * 0.44f).coerceIn(safeMinY + r * 1.15f, safeMaxY - r * 1.75f)

    // Center ambient glow
    drawRadialGlowLocal(cx, cy, r * 1.7f, glowColor)

    // 70 twinkling stars
    for (i in 0 until 70) {
        val alpha = (0.3f + 0.3f * sin(t * 3f + i)).coerceIn(0f, 1f)
        drawCircle(
            color = RamadanStar.copy(alpha = alpha),
            radius = 1.1f,
            center = Offset(SeasonalSplashMath.rnd(i) * w, SeasonalSplashMath.rnd(i + 99) * h * 0.8f)
        )
    }

    // Crescent
    if (isAdha) {
        drawCrescent(
            cx = (safeMaxX - safeW * 0.14f).coerceAtLeast(cx + r * 0.7f),
            cy = (safeMinY + safeH * 0.12f).coerceAtLeast(safeMinY + r * 0.28f),
            rad = r * 0.22f,
            color = EidGold
        )
    } else {
        drawCrescent(
            cx = cx,
            cy = (cy - r * 1.22f).coerceAtLeast(safeMinY + r * 0.30f),
            rad = r * 0.30f,
            color = EidGold
        )
    }

    if (isAdha) {
        val gy = (cy + r * 1.45f).coerceAtMost(safeMaxY - r * 0.36f)
        // Curved hill ground
        val hillPath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, gy + 20f)
            quadraticTo(cx, gy - 25f, w, gy + 20f)
            lineTo(w, h)
            close()
        }
        drawPath(hillPath, color = AdhaHill)

        // Hopping sheep
        val p = SeasonalSplashMath.cl((t - 0.3f) / 2.1f)
        val s = r / 125f
        val hop = if (p < 1f) abs(sin(p * PI.toFloat() * 5f)) * 28f * s else 0f
        val sx = -90f + (cx + 90f) * p
        val sy = gy - 4f - hop
        drawSheep(sx, sy, s, if (p < 1f) t * 14f else 0f)
    } else {
        // Fireworks bursts
        EidFireworks.forEach { fw ->
            drawFirework(fw.xFrac * w, fw.yFrac * h, fw.color, t - fw.atSec, r)
        }
        // 46 falling confetti rectangles
        if (t >= 1.2f) {
            for (i in 0 until 46) {
                val confX = SeasonalSplashMath.rnd(i + 31) * w
                val phase = (SeasonalSplashMath.rnd(i + 7) + t * 0.09f * (1f + (i % 3) * 0.4f)) % 1f
                val confY = phase * h
                val deg = ((i + t * 2f) * 180f / PI).toFloat()
                translate(left = confX, top = confY) {
                    rotate(degrees = deg, pivot = Offset.Zero) {
                        drawRect(
                            color = EidConfettiColors[i % 3],
                            topLeft = Offset(-4f, -2f),
                            size = Size(8f, 4f)
                        )
                    }
                }
            }
        }
    }

    // Logo reveal with backOut bounce
    if (logo != null) {
        val e = SeasonalSplashMath.cl((t - 1.2f) / 0.8f)
        if (e > 0.002f) {
            val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
            val logoW = r * 1.48f * (0.6f + 0.4f * SeasonalSplashMath.backOut(e))
            drawCenteredLogoBitmap(logo, cx, cy, logoW, ratio, SeasonalSplashMath.cl(e * 2f), bitmapPaint)
        }
    }

    // Greeting text
    val f = SeasonalSplashMath.outCubic(SeasonalSplashMath.cl((t - 2.6f) / 0.8f))
    if (f > 0.002f) {
        val rawY = cy + r * (if (isAdha) 1.74f else 1.55f) + (1f - f) * 14f
        val textY = rawY.coerceAtMost(safeMaxY - 8f)
        val greeting = if (isAdha) "عيد أضحى مبارك" else "عيد فطر مبارك"
        drawGreetingText(
            text = greeting,
            cx = cx,
            cy = textY,
            sizePx = (r * 0.21f).coerceAtLeast(14f),
            colorInt = 0xFFFFD36B.toInt(),
            alpha = f,
            paint = greetingPaint
        )
    }
}

private fun DrawScope.drawCrescent(cx: Float, cy: Float, rad: Float, color: Color) {
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(cx - rad, cy - rad, cx + rad, cy + rad))
        val ix = cx + rad * 0.34f
        val iy = cy - rad * 0.20f
        val ir = rad * 0.82f
        addOval(Rect(ix - ir, iy - ir, ix + ir, iy + ir))
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawFirework(x: Float, y: Float, color: Color, age: Float, r: Float) {
    if (age < -0.5f || age > 1.9f) return
    if (age < 0f) {
        val p = SeasonalSplashMath.cl((age + 0.5f) / 0.5f)
        drawCircle(
            color = color,
            radius = 2.6f,
            center = Offset(x, y + (1f - p) * 120f)
        )
        return
    }
    val e = SeasonalSplashMath.outCubic(SeasonalSplashMath.cl(age / 1.1f))
    val al = (1f - SeasonalSplashMath.cl((age - 0.7f) / 1.2f) * 0.8f).coerceIn(0f, 1f)
    for (i in 0 until 28) {
        val a = i / 28f * SeasonalSplashMath.TAU
        val d = r * 0.58f * e * (if (i % 2 == 0) 1f else 0.65f)
        val inner = d * 0.72f
        val x1 = x + cos(a) * inner
        val y1 = y + sin(a) * inner
        val x2 = x + cos(a) * d
        val y2 = y + sin(a) * d
        drawLine(
            color = color.copy(alpha = al),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = al),
            radius = 2.4f,
            center = Offset(x2, y2)
        )
    }
}

private fun DrawScope.drawSheep(x: Float, y: Float, s: Float, legPhase: Float) {
    translate(left = x, top = y) {
        scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
            // 4 legs
            val legXs = listOf(-24f, -12f, 12f, 24f)
            legXs.forEachIndexed { idx, lx ->
                val swing = sin(legPhase + idx * 1.5f) * (if (legPhase > 0f) 7f else 0f)
                drawLine(
                    color = SheepLeg,
                    start = Offset(lx, -22f),
                    end = Offset(lx + swing, 0f),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
            }

            // Fluffy wool body (8 overlapping cream circles)
            val woolOffsets = listOf(
                Triple(-26f, -40f, 20f),
                Triple(-10f, -54f, 22f),
                Triple(12f, -52f, 21f),
                Triple(28f, -38f, 19f),
                Triple(14f, -26f, 20f),
                Triple(-8f, -26f, 22f),
                Triple(-26f, -26f, 16f),
                Triple(0f, -40f, 24f)
            )
            woolOffsets.forEach { (cx, cy, rad) ->
                drawCircle(color = SheepWool, radius = rad, center = Offset(cx, cy))
            }

            // Red collar
            drawLine(
                color = SheepCollar,
                start = Offset(25f, -46f),
                end = Offset(43f, -41f),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )

            // Dark head
            drawCircle(color = SheepLeg, radius = 17f, center = Offset(40f, -58f))

            // Tilted ear ellipse
            translate(left = 24f, top = -62f) {
                rotate(degrees = (-0.5f * 180f / PI).toFloat(), pivot = Offset.Zero) {
                    drawOval(
                        color = SheepLeg,
                        topLeft = Offset(-11f, -5f),
                        size = Size(22f, 10f)
                    )
                }
            }

            // 3 wool tufts on head
            drawCircle(color = SheepWool, radius = 7f, center = Offset(34f, -73f))
            drawCircle(color = SheepWool, radius = 7f, center = Offset(42f, -73f))
            drawCircle(color = SheepWool, radius = 7f, center = Offset(50f, -73f))

            // Eyes (white + pupil)
            drawCircle(color = Color.White, radius = 3.5f, center = Offset(38f, -60f))
            drawCircle(color = Color.White, radius = 3.5f, center = Offset(49f, -60f))
            drawCircle(color = SheepLeg, radius = 1.8f, center = Offset(39f, -60f))
            drawCircle(color = SheepLeg, radius = 1.8f, center = Offset(50f, -60f))
        }
    }
}

private fun DrawScope.drawCenteredLogoBitmap(
    logo: Bitmap,
    cx: Float,
    cy: Float,
    logoW: Float,
    ratio: Float,
    alpha: Float,
    bitmapPaint: Paint
) {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    if (a <= 0) return
    val logoH = logoW * ratio
    drawIntoCanvas { canvas ->
        val dst = RectF(
            cx - logoW / 2f,
            cy - logoH / 2f,
            cx + logoW / 2f,
            cy + logoH / 2f
        )
        bitmapPaint.alpha = a
        canvas.nativeCanvas.drawBitmap(logo, null, dst, bitmapPaint)
    }
}

private fun DrawScope.drawGreetingText(
    text: String,
    cx: Float,
    cy: Float,
    sizePx: Float,
    colorInt: Int,
    alpha: Float,
    paint: Paint
) {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    if (a <= 0) return
    drawIntoCanvas { canvas ->
        paint.textSize = sizePx
        paint.color = (colorInt and 0x00FFFFFF) or (a shl 24)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        canvas.nativeCanvas.drawText(text, cx, cy, paint)
    }
}

private fun DrawScope.drawRadialGlowLocal(
    cx: Float,
    cy: Float,
    rad: Float,
    color: Color
) {
    if (rad <= 0.5f || color.alpha <= 0.002f) return
    translate(left = cx, top = cy) {
        drawRect(
            brush = Brush.radialGradient(
                0f to color,
                1f to Color.Transparent,
                center = Offset.Zero,
                radius = rad
            ),
            topLeft = Offset(-rad, -rad),
            size = Size(rad * 2f, rad * 2f)
        )
    }
}
