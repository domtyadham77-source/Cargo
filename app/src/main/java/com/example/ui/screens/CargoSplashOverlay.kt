package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeId
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

internal object SplashMath {
    const val DURATION_SECONDS = 4.5f
    const val REDUCE_MOTION_HOLD_MS = 900L

    fun cl(v: Float): Float = v.coerceIn(0f, 1f)
    fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k
    fun easeOutQuart(k: Float): Float = 1f - (1f - cl(k)).pow(4)
    fun easeInOutCubic(k: Float): Float {
        val clamped = cl(k)
        return if (clamped < 0.5f) {
            4f * clamped.pow(3)
        } else {
            1f - (-2f * clamped + 2f).pow(3) / 2f
        }
    }

    /**
     * Fits the final centered logo strictly within both safe width and safe height
     * (covering 320dp phones, notches, Dynamic Island / punch-hole cutouts, landscape, and tablets).
     */
    fun fitFinalLogoWidth(
        screenW: Float,
        screenH: Float,
        logoRatio: Float,
        safeLeft: Float,
        safeTop: Float,
        safeRight: Float,
        safeBottom: Float
    ): Float {
        val safeUsableW = (screenW - 2f * max(safeLeft, safeRight) - 24f).coerceAtLeast(80f)
        val safeUsableH = (screenH - 2f * max(safeTop, safeBottom) - 24f).coerceAtLeast(64f)
        val safeRatio = logoRatio.coerceAtLeast(0.25f)
        return minOf(
            safeUsableW * 0.50f,
            safeUsableH * 0.40f,
            (safeUsableH * 0.72f) / safeRatio,
            230f
        ).coerceAtLeast(48f)
    }
}

private val SplashBg = Color(0xFF050608)
private val SplashOrange = Color(0xFFFF6428)
private val SplashTickLit = Color(0xFFFF8A55)
private val SplashTickIdle = Color(0xFF232732)
private val SplashRingPit = Color(0xFF07080A)
private val SplashLedDim = Color(0xFF41261D)
private val SplashShockwaveOrange = Color(0xFFFF783C)
private val SplashFlareTint = Color(255, 235, 220)

private class SplashAssets(
    val logo: Bitmap,
    val labelSemiBoldPaint: Paint,
    val labelBoldPaint: Paint
) {
    fun release() {
        if (!logo.isRecycled) logo.recycle()
    }
}

private fun createSplashAssets(context: Context): SplashAssets? {
    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.splash_cargo_logo)
        ?: return null
    val mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val semiBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = mediumTypeface
        textSize = 11f
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 27f
    }
    return SplashAssets(
        logo = logo,
        labelSemiBoldPaint = semiBoldPaint,
        labelBoldPaint = boldPaint
    )
}

internal fun isReduceMotionEnabled(context: Context): Boolean {
    val animatorScale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return animatorScale <= 0f
}

/**
 * Native Compose Canvas splash dispatcher supporting Standard, Ramadan, Eid al-Fitr, and Eid al-Adha.
 * - Uses the active launch theme's dark background with zero white flash
 * - Plays once (4.5s standard/Eid, 5.0s Ramadan), then fades out into the app when ready
 * - Supports Reduce Motion (centered logo only), portrait/landscape, and safe-area cutouts
 * - Stops the animation loop on completion and recycles bitmaps on dispose
 */
@Composable
fun CargoSplashOverlay(
    theme: AppThemeId = AppThemeId.STANDARD,
    onAnimationComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val strings = LocalAppStrings.current
    val onCompleteState by rememberUpdatedState(onAnimationComplete)

    val durationSeconds = theme.splashDurationSeconds
    val bgColor = theme.splashBgColor

    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }
    val assets = remember(context) { createSplashAssets(context) }
    val bitmapPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val greetingPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    DisposableEffect(assets) {
        onDispose {
            assets?.release()
        }
    }

    var elapsedSeconds by remember(reduceMotion, theme) {
        mutableFloatStateOf(if (reduceMotion) durationSeconds else 0f)
    }

    LaunchedEffect(reduceMotion, theme) {
        if (reduceMotion) {
            delay(SplashMath.REDUCE_MOTION_HOLD_MS)
            onCompleteState()
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val t = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
            if (t >= durationSeconds) {
                elapsedSeconds = durationSeconds
                onCompleteState()
                break
            } else {
                elapsedSeconds = t
            }
        }
    }

    val safeInsets = WindowInsets.safeDrawing
    val safeLeftDp = safeInsets.getLeft(density, layoutDirection) / density.density
    val safeTopDp = safeInsets.getTop(density) / density.density
    val safeRightDp = safeInsets.getRight(density, layoutDirection) / density.density
    val safeBottomDp = safeInsets.getBottom(density) / density.density

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .semantics { contentDescription = strings.appName }
            .testTag("cargo_animated_splash")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = density.density.coerceAtLeast(1f)
            val widthDp = size.width / d
            val heightDp = size.height / d

            scale(scaleX = d, scaleY = d, pivot = Offset.Zero) {
                if (reduceMotion) {
                    if (theme == AppThemeId.STANDARD) {
                        drawReduceMotionLogo(
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            assets = assets,
                            bitmapPaint = bitmapPaint
                        )
                    } else {
                        drawSeasonalReduceMotion(
                            theme = theme,
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            logo = assets?.logo,
                            bitmapPaint = bitmapPaint
                        )
                    }
                } else {
                    when (theme) {
                        AppThemeId.STANDARD -> drawEngineStartFrame(
                            t = elapsedSeconds,
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            assets = assets,
                            bitmapPaint = bitmapPaint
                        )
                        AppThemeId.RAMADAN -> drawRamadanFrame(
                            t = elapsedSeconds,
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            logo = assets?.logo,
                            bitmapPaint = bitmapPaint,
                            greetingPaint = greetingPaint
                        )
                        AppThemeId.EID_FITR -> drawEidFitrFrame(
                            t = elapsedSeconds,
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            logo = assets?.logo,
                            bitmapPaint = bitmapPaint,
                            greetingPaint = greetingPaint
                        )
                        AppThemeId.EID_ADHA -> drawEidAdhaFrame(
                            t = elapsedSeconds,
                            w = widthDp,
                            h = heightDp,
                            safeLeft = safeLeftDp,
                            safeTop = safeTopDp,
                            safeRight = safeRightDp,
                            safeBottom = safeBottomDp,
                            logo = assets?.logo,
                            bitmapPaint = bitmapPaint,
                            greetingPaint = greetingPaint
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawReduceMotionLogo(
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    assets: SplashAssets?,
    bitmapPaint: Paint
) {
    drawRect(color = SplashBg, topLeft = Offset.Zero, size = Size(w, h))
    val safeMinX = safeLeft + 12f
    val safeMaxX = (w - safeRight - 12f).coerceAtLeast(safeMinX + 48f)
    val safeMinY = safeTop + 12f
    val safeMaxY = (h - safeBottom - 12f).coerceAtLeast(safeMinY + 48f)
    val cx = (safeMinX + safeMaxX) / 2f
    val cy = (safeMinY + safeMaxY) / 2f
    val k = minOf((safeMaxX - safeMinX) / 360f, (safeMaxY - safeMinY) / 560f, 1.4f).coerceAtLeast(0.45f)

    drawRadialGlow(
        cx = cx,
        cy = cy,
        rad = 230f * k,
        color = SplashOrange.copy(alpha = 0.18f)
    )
    val logo = assets?.logo ?: return
    val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
    val logoW = SplashMath.fitFinalLogoWidth(w, h, ratio, safeLeft, safeTop, safeRight, safeBottom)
    val logoH = logoW * ratio
    drawIntoCanvas { canvas ->
        val dst = RectF(
            cx - logoW / 2f,
            cy - logoH / 2f,
            cx + logoW / 2f,
            cy + logoH / 2f
        )
        bitmapPaint.alpha = 255
        canvas.nativeCanvas.drawBitmap(logo, null, dst, bitmapPaint)
    }
}

private fun DrawScope.drawEngineStartFrame(
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    assets: SplashAssets?,
    bitmapPaint: Paint
) {
    drawRect(color = SplashBg, topLeft = Offset.Zero, size = Size(w, h))

    val safeMinX = safeLeft + 12f
    val safeMaxX = (w - safeRight - 12f).coerceAtLeast(safeMinX + 48f)
    val safeMinY = safeTop + 12f
    val safeMaxY = (h - safeBottom - 12f).coerceAtLeast(safeMinY + 48f)
    val safeW = safeMaxX - safeMinX
    val safeH = safeMaxY - safeMinY
    val cx = (safeMinX + safeMaxX) / 2f
    val cy = (safeMinY + safeMaxY) / 2f

    // Responsive scale matching start-engine-loader.html (capped cleanly inside compact/landscape safe areas)
    val k = minOf(safeW / 340f, safeH / 480f, 1.4f)
        .coerceAtMost(minOf(safeW, safeH) / 280f)
        .coerceAtLeast(0.45f)

    val press = sin(SplashMath.cl((t - 0.9f) / 0.4f) * PI).toFloat()
    val load = SplashMath.easeInOutCubic(SplashMath.cl((t - 1.15f) / 1.5f))
    val rev = SplashMath.cl((t - 2.65f) / 0.5f)
    val gone = SplashMath.cl((t - 3.1f) / 0.3f)
    val quake = sin(rev * PI).toFloat() * 4f

    // Ambient warm radial glow behind the dial
    drawRadialGlow(
        cx = cx,
        cy = cy,
        rad = 260f * k,
        color = SplashOrange.copy(alpha = (0.05f + load * 0.16f * (1f - gone)).coerceIn(0f, 1f))
    )

    // Phase 1: Metallic Engine Start Button & Gauge Ring
    if (gone < 1f) {
        val dialAlpha = (SplashMath.cl(t / 0.5f) * (1f - gone)).coerceIn(0f, 1f)
        if (dialAlpha > 0.002f) {
            val z = k * SplashMath.mix(0.92f, 1f, SplashMath.easeOutQuart(SplashMath.cl(t / 0.7f))) *
                (1f + gone * 0.35f)
            val shakeX = sin(t * 95f) * quake
            val shakeY = cos(t * 80f) * quake * 0.6f

            translate(left = cx + shakeX, top = cy + shakeY) {
                scale(scaleX = z, scaleY = z, pivot = Offset.Zero) {
                    // 60 dial tick marks light up progressively
                    for (i in 0 until 60) {
                        val lit = (i / 60f) < load
                        val tickColor = (if (lit) SplashTickLit else SplashTickIdle).copy(alpha = dialAlpha)
                        val tickH = if (i % 5 == 0) 11f else 6f
                        rotate(degrees = (i / 60f) * 360f, pivot = Offset.Zero) {
                            drawRect(
                                color = tickColor,
                                topLeft = Offset(-1f, -128f),
                                size = Size(2f, tickH)
                            )
                        }
                    }

                    // Brushed metallic outer bezel disc(108)
                    drawCircle(
                        brush = Brush.linearGradient(
                            0f to Color(0xFFEEF0F4).copy(alpha = dialAlpha),
                            0.25f to Color(0xFF3A3E48).copy(alpha = dialAlpha),
                            0.5f to Color(0xFF9DA2AE).copy(alpha = dialAlpha),
                            0.75f to Color(0xFF1B1D23).copy(alpha = dialAlpha),
                            1f to Color(0xFF7B808C).copy(alpha = dialAlpha),
                            start = Offset(-80f, -90f),
                            end = Offset(80f, 90f)
                        ),
                        radius = 108f,
                        center = Offset.Zero
                    )

                    // Inner recessed pit disc(100)
                    drawCircle(
                        color = SplashRingPit.copy(alpha = dialAlpha),
                        radius = 100f,
                        center = Offset.Zero
                    )

                    // Glowing progress arc r = 94
                    if (load > 0.001f) {
                        val sweep = load * 360f
                        val arcTopLeft = Offset(-94f, -94f)
                        val arcSize = Size(188f, 188f)
                        drawArc(
                            color = SplashOrange.copy(alpha = 0.14f * dialAlpha),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 20f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = SplashOrange.copy(alpha = 0.30f * dialAlpha),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 10f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = SplashOrange.copy(alpha = dialAlpha),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }

                    // Depressing inner metallic button s = 1 - press * 0.06
                    val s = 1f - press * 0.06f
                    scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                        drawCircle(
                            brush = Brush.linearGradient(
                                0f to Color(0xFF4A4F5B).copy(alpha = dialAlpha),
                                0.5f to Color(0xFF14161B).copy(alpha = dialAlpha),
                                1f to Color(0xFF08090C).copy(alpha = dialAlpha),
                                start = Offset(-60f, -70f),
                                end = Offset(60f, 70f)
                            ),
                            radius = 86f,
                            center = Offset.Zero
                        )

                        // Concentric machined spin grooves
                        for (r in 18 until 84 step 4) {
                            val grooveColor = if (r % 8 != 0) {
                                Color.White.copy(alpha = 0.035f * dialAlpha)
                            } else {
                                Color.Black.copy(alpha = 0.25f * dialAlpha)
                            }
                            drawCircle(
                                color = grooveColor,
                                radius = r.toFloat(),
                                center = Offset.Zero,
                                style = Stroke(width = 1f)
                            )
                        }

                        // Specular rim arc (1.1*PI .. 1.75*PI => 198 deg, sweep 117 deg)
                        drawArc(
                            color = Color.White.copy(alpha = 0.35f * dialAlpha),
                            startAngle = 198f,
                            sweepAngle = 117f,
                            useCenter = false,
                            topLeft = Offset(-85f, -85f),
                            size = Size(170f, 170f),
                            style = Stroke(width = 1.5f)
                        )

                        // Always-LTR metallic button typography ("E N G I N E / START / S T O P")
                        val labelColorInt = (if (load > 0f) 0x00FFFFFF else 0x00B8BCC6) or
                            (((dialAlpha * 255f).toInt().coerceIn(0, 255)) shl 24)
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            assets?.labelSemiBoldPaint?.let { p ->
                                p.color = labelColorInt
                                nc.drawText("E N G I N E", 0f, -20f, p)
                                nc.drawText("S T O P", 0f, 34f, p)
                            }
                            assets?.labelBoldPaint?.let { p ->
                                p.color = labelColorInt
                                nc.drawText("START", 0f, 11f, p)
                            }
                        }

                        // Top LED indicator bar (-15, -48, 30, 4)
                        val ledLit = t > 0.9f
                        if (ledLit) {
                            drawRadialGlow(
                                cx = 0f,
                                cy = -46f,
                                rad = 18f,
                                color = SplashOrange.copy(alpha = 0.45f * dialAlpha)
                            )
                        }
                        drawRect(
                            color = (if (ledLit) SplashOrange else SplashLedDim).copy(alpha = dialAlpha),
                            topLeft = Offset(-15f, -48f),
                            size = Size(30f, 4f)
                        )

                        // Fingertip tap ripple
                        val tap = SplashMath.cl((t - 0.9f) / 0.7f)
                        if (tap > 0f && tap < 1f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.4f * (1f - tap) * dialAlpha),
                                radius = 20f + tap * 70f,
                                center = Offset.Zero,
                                style = Stroke(width = 2f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Phase 2: Ignition Burst & Centered Cargo Logo Reveal
    val b = SplashMath.cl((t - 3.1f) / 1.1f)
    if (b > 0f) {
        val e = SplashMath.easeOutQuart(b)
        val fl = sin(SplashMath.cl((t - 3.1f) / 0.6f) * PI).toFloat()

        if (b < 1f) {
            val ringRadius = 100f * k + e * hypot(w, h) * 0.6f
            drawCircle(
                color = SplashShockwaveOrange.copy(alpha = 1f - b),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1f + 10f * (1f - b))
            )
        }

        if (fl > 0.002f) {
            drawRadialGlow(
                cx = cx,
                cy = cy,
                rad = w * 0.8f,
                color = SplashFlareTint.copy(alpha = fl.coerceIn(0f, 1f)),
                scaleY = 0.035f
            )
        }

        drawRadialGlow(
            cx = cx,
            cy = cy,
            rad = 230f * k,
            color = SplashOrange.copy(alpha = (0.18f * e).coerceIn(0f, 1f))
        )

        val logo = assets?.logo ?: return
        val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
        val logoW = SplashMath.fitFinalLogoWidth(
            screenW = w,
            screenH = h,
            logoRatio = ratio,
            safeLeft = safeLeft,
            safeTop = safeTop,
            safeRight = safeRight,
            safeBottom = safeBottom
        ) * SplashMath.mix(0.82f, 1f, e)
        val logoH = logoW * ratio
        val logoAlpha = (SplashMath.cl(b * 2.2f) * 255f).toInt().coerceIn(0, 255)
        if (logoAlpha > 0) {
            drawIntoCanvas { canvas ->
                val dst = RectF(
                    cx - logoW / 2f,
                    cy - logoH / 2f,
                    cx + logoW / 2f,
                    cy + logoH / 2f
                )
                bitmapPaint.alpha = logoAlpha
                canvas.nativeCanvas.drawBitmap(logo, null, dst, bitmapPaint)
            }
        }
    }
}

private fun DrawScope.drawRadialGlow(
    cx: Float,
    cy: Float,
    rad: Float,
    color: Color,
    scaleY: Float = 1f
) {
    if (rad <= 0.5f || color.alpha <= 0.002f) return
    translate(left = cx, top = cy) {
        scale(scaleX = 1f, scaleY = scaleY, pivot = Offset.Zero) {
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
}
