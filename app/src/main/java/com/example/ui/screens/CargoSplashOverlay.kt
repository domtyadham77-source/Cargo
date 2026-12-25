package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object SplashMath {
    const val DURATION_SECONDS = 6.0f
    const val REDUCE_MOTION_HOLD_MS = 900L

    fun cl(v: Float): Float = v.coerceIn(0f, 1f)
    fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k
    fun easeOutQuart(k: Float): Float = 1f - (1f - k).pow(4)
    fun easeInOutQuart(k: Float): Float =
        if (k < 0.5f) 8f * k.pow(4) else 1f - (-2f * k + 2f).pow(4) / 2f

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
        val safeUsableW = (screenW - 2f * max(safeLeft, safeRight) - 24f).coerceAtLeast(96f)
        val safeUsableH = (screenH - 2f * max(safeTop, safeBottom) - 24f).coerceAtLeast(72f)
        val safeRatio = logoRatio.coerceAtLeast(0.25f)
        return minOf(safeUsableW * 0.46f, (safeUsableH * 0.56f) / safeRatio, 220f)
            .coerceAtLeast(48f)
    }
}

private val SplashBg = Color(0xFF08090C)
private val SplashOrange = Color(0xFFFF6428)
private val SplashOrangeBright = Color(0xFFFFB089)
private val SplashSkyGlow = Color(70, 78, 105, 89)
private val SplashRoadTop = Color(0xFF14151B)
private val SplashRoadBottom = Color(0xFF050506)

private class SplashFlagBuffers(
    val logo: Bitmap,
    val cloth: Bitmap,
    val bare: Bitmap
) {
    fun release() {
        if (!cloth.isRecycled) cloth.recycle()
        if (!bare.isRecycled) bare.recycle()
        if (!logo.isRecycled) logo.recycle()
    }
}

private fun createSplashFlagBuffers(context: Context): SplashFlagBuffers? {
    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.splash_cargo_logo)
        ?: return null
    val cloth = Bitmap.createBitmap(840, 540, Bitmap.Config.ARGB_8888)
    val bare = Bitmap.createBitmap(840, 540, Bitmap.Config.ARGB_8888)

    val q = AndroidCanvas(cloth)
    q.scale(2f, 2f)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 420f, 270f,
            0xFF20222B.toInt(),
            0xFF0C0D11.toInt(),
            Shader.TileMode.CLAMP
        )
    }
    q.drawRect(0f, 0f, 420f, 270f, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF6428.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    q.drawRect(6f, 6f, 414f, 264f, borderPaint)

    val bareCanvas = AndroidCanvas(bare)
    bareCanvas.drawBitmap(cloth, 0f, 0f, null)

    val s = min(330f / logo.width.coerceAtLeast(1), 220f / logo.height.coerceAtLeast(1))
    val w = logo.width * s
    val h = logo.height * s
    val dst = RectF(210f - w / 2f, 135f - h / 2f, 210f + w / 2f, 135f + h / 2f)
    val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    q.drawBitmap(logo, null, dst, logoPaint)

    return SplashFlagBuffers(logo = logo, cloth = cloth, bare = bare)
}

private class CarVectorAssets {
    val body = Path().apply {
        moveTo(-150f, -22f)
        cubicTo(-153f, -40f, -150f, -53f, -138f, -58f)
        lineTo(-112f, -64f)
        cubicTo(-82f, -84f, -52f, -96f, -12f, -96f)
        cubicTo(20f, -96f, 40f, -86f, 72f, -64f)
        cubicTo(108f, -60f, 138f, -53f, 150f, -40f)
        cubicTo(156f, -32f, 155f, -22f, 148f, -17f)
        lineTo(128f, -15f)
        cubicTo(126f, -58f, 66f, -58f, 64f, -15f)
        lineTo(-58f, -15f)
        cubicTo(-60f, -58f, -120f, -58f, -122f, -15f)
        lineTo(-142f, -16f)
        close()
    }
    val glass = Path().apply {
        moveTo(-88f, -66f)
        cubicTo(-64f, -83f, -42f, -90f, -12f, -90f)
        cubicTo(14f, -90f, 32f, -82f, 56f, -64f)
        close()
    }
    val bPillar = Path().apply {
        moveTo(-8f, -91f)
        lineTo(-16f, -65f)
    }
    val trimLines = Path().apply {
        moveTo(-134f, -46f)
        cubicTo(-60f, -52f, 50f, -50f, 140f, -38f)
        moveTo(50f, -63f)
        cubicTo(58f, -50f, 58f, -30f, 50f, -18f)
        moveTo(-30f, -64f)
        cubicTo(-34f, -45f, -34f, -30f, -30f, -18f)
    }
    val headlight = Path().apply {
        moveTo(126f, -49f)
        lineTo(148f, -40f)
        lineTo(146f, -36f)
        lineTo(128f, -43f)
        close()
    }
    val taillight = Path().apply {
        moveTo(-148f, -48f)
        lineTo(-126f, -52f)
        lineTo(-128f, -47f)
        lineTo(-149f, -43f)
        close()
    }
}

internal fun isReduceMotionEnabled(context: Context): Boolean {
    val animatorScale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return animatorScale <= 0f
}

/**
 * Native Compose Canvas splash matching premium-loader_ea08043c.html:
 * - Dark #08090C background with zero white flash
 * - ~6s animated fastback car + lit horizon + rippling silk flag + centered Cargo logo reveal
 * - Supports Reduce Motion, landscape/tablet/small-phone fitting, and safe-area cutouts
 * - Stops the frame loop once complete and releases bitmaps on close
 */
@Composable
fun CargoSplashOverlay(
    onAnimationComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val strings = LocalAppStrings.current
    val onCompleteState by rememberUpdatedState(onAnimationComplete)

    val reduceMotion = remember(context) { isReduceMotionEnabled(context) }
    val flagBuffers = remember(context) { createSplashFlagBuffers(context) }
    val carAssets = remember { CarVectorAssets() }
    val bitmapPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }

    DisposableEffect(flagBuffers) {
        onDispose {
            flagBuffers?.release()
        }
    }

    var elapsedSeconds by remember(reduceMotion) {
        mutableFloatStateOf(if (reduceMotion) SplashMath.DURATION_SECONDS else 0f)
    }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(SplashMath.REDUCE_MOTION_HOLD_MS)
            onCompleteState()
            return@LaunchedEffect
        }
        val startNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val t = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
            if (t >= SplashMath.DURATION_SECONDS) {
                elapsedSeconds = SplashMath.DURATION_SECONDS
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
            .background(SplashBg)
            .semantics { contentDescription = strings.appName }
            .testTag("cargo_animated_splash")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val d = density.density.coerceAtLeast(1f)
            val widthDp = size.width / d
            val heightDp = size.height / d

            scale(scaleX = d, scaleY = d, pivot = Offset.Zero) {
                if (reduceMotion) {
                    drawReduceMotionLogo(
                        w = widthDp,
                        h = heightDp,
                        safeLeft = safeLeftDp,
                        safeTop = safeTopDp,
                        safeRight = safeRightDp,
                        safeBottom = safeBottomDp,
                        buffers = flagBuffers,
                        paint = bitmapPaint
                    )
                } else {
                    drawAnimatedSplashFrame(
                        t = elapsedSeconds,
                        w = widthDp,
                        h = heightDp,
                        safeLeft = safeLeftDp,
                        safeTop = safeTopDp,
                        safeRight = safeRightDp,
                        safeBottom = safeBottomDp,
                        buffers = flagBuffers,
                        carAssets = carAssets,
                        paint = bitmapPaint
                    )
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
    buffers: SplashFlagBuffers?,
    paint: Paint
) {
    drawRect(color = SplashBg, topLeft = Offset.Zero, size = Size(w, h))
    drawRadialGlow(
        cx = w / 2f,
        cy = h / 2f,
        rad = min(w, h) * 0.45f,
        color = SplashOrange.copy(alpha = 0.14f)
    )
    val logo = buffers?.logo ?: return
    val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
    val logoW = SplashMath.fitFinalLogoWidth(w, h, ratio, safeLeft, safeTop, safeRight, safeBottom)
    val logoH = logoW * ratio
    drawIntoCanvas { canvas ->
        val dst = RectF(
            w / 2f - logoW / 2f,
            h / 2f - logoH / 2f,
            w / 2f + logoW / 2f,
            h / 2f + logoH / 2f
        )
        canvas.nativeCanvas.drawBitmap(logo, null, dst, paint)
    }
}

private fun DrawScope.drawAnimatedSplashFrame(
    t: Float,
    w: Float,
    h: Float,
    safeLeft: Float,
    safeTop: Float,
    safeRight: Float,
    safeBottom: Float,
    buffers: SplashFlagBuffers?,
    carAssets: CarVectorAssets,
    paint: Paint
) {
    val k = minOf(w / 470f, h / 640f, 1.7f).coerceAtLeast(0.42f)
    val gy = h * 0.62f

    // Dark background + upper sky glow
    drawRect(color = SplashBg, topLeft = Offset.Zero, size = Size(w, h))
    drawRadialGlow(
        cx = w * 0.6f,
        cy = gy - 70f * k,
        rad = max(w, h) * 0.6f,
        color = SplashSkyGlow,
        scaleY = 0.7f
    )

    // Road ground gradient
    drawRect(
        brush = Brush.verticalGradient(
            0f to SplashRoadTop,
            1f to SplashRoadBottom,
            startY = gy,
            endY = h
        ),
        topLeft = Offset(0f, gy),
        size = Size(w, (h - gy).coerceAtLeast(0f))
    )

    // Glowing lit horizon line
    val rd = SplashMath.easeInOutQuart(SplashMath.cl(t / 1.3f)) * w
    if (rd > 0.5f) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.5f to SplashOrange.copy(alpha = 0.34f),
                1f to Color.Transparent,
                startY = gy - 10f,
                endY = gy + 11.5f
            ),
            topLeft = Offset(0f, gy - 10f),
            size = Size(rd, 21.5f)
        )
        drawRect(
            brush = Brush.linearGradient(
                0f to SplashOrange.copy(alpha = 0f),
                0.5f to SplashOrange,
                1f to SplashOrangeBright,
                start = Offset(0f, gy),
                end = Offset(w, gy)
            ),
            topLeft = Offset(0f, gy),
            size = Size(rd, 1.5f)
        )
    }

    if (t < 1.4f) {
        drawRadialGlow(
            cx = rd,
            cy = gy,
            rad = 26f,
            color = Color(255, 190, 150, 242)
        )
    }

    // Road dashes
    var dashX = 0f
    while (dashX < rd) {
        drawRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(dashX, gy + 38f * k),
            size = Size(34f, 2f)
        )
        dashX += 70f
    }

    // Car kinematics
    val p = SplashMath.cl((t - 0.7f) / 2.3f)
    val cx = SplashMath.mix(-190f * k, w / 2f + 62f * k, SplashMath.easeOutQuart(p))
    val speed = (1f - p) * (1f - p)
    val dipT = SplashMath.cl((t - 2.6f) / 0.8f)
    val dipRad = (sin(dipT * PI * 2.0) * (1.0 - dipT) * 0.025).toFloat()
    val spinRad = cx / k / 29f

    // Orange aerodynamic speed streaks
    if (p > 0f && speed > 0.02f) {
        for (i in 0 until 5) {
            val sy = gy - (20f + i * 17f) * k
            val len = (120f + ((i * 37) % 90)) * k * speed * 2f
            val endX = cx - 140f * k
            val startX = endX - len
            drawRect(
                brush = Brush.linearGradient(
                    0f to Color(255, 120, 60, 0),
                    1f to Color(255, 140, 80, (speed * 255).toInt().coerceIn(0, 255)),
                    start = Offset(startX, sy),
                    end = Offset(endX, sy)
                ),
                topLeft = Offset(startX, sy),
                size = Size(len, 1.5f)
            )
        }
    }

    // Ground shadow & headlight wash
    drawRadialGlow(
        cx = cx,
        cy = gy + 2f,
        rad = 170f * k,
        color = Color(0, 0, 0, 242),
        scaleY = 0.09f
    )
    drawRadialGlow(
        cx = cx + 250f * k,
        cy = gy,
        rad = 150f * k,
        color = Color(230, 235, 255, (0.22f * SplashMath.cl(p * 3f) * 255).toInt().coerceIn(0, 255)),
        scaleY = 0.12f
    )

    // Inverted road reflection of car
    translate(left = cx, top = gy) {
        scale(scaleX = k, scaleY = -k * 0.55f, pivot = Offset.Zero) {
            drawFastbackCar(carAssets = carAssets, wheelSpinRad = spinRad, alpha = 0.16f)
        }
    }

    val g = SplashMath.easeInOutQuart(SplashMath.cl((t - 3.6f) / 1.3f))

    // Flagpole behind car, fading as flag expands
    val poleAlpha = 1f - SplashMath.cl(g * 3f)
    if (poleAlpha > 0.01f) {
        drawLine(
            brush = Brush.linearGradient(
                0f to Color.White.copy(alpha = poleAlpha),
                1f to Color(0xFF666666).copy(alpha = poleAlpha),
                start = Offset(cx - 124f * k, 0f),
                end = Offset(cx - 118f * k, 0f)
            ),
            start = Offset(cx - 116f * k, gy - 55f * k),
            end = Offset(cx - 122f * k, gy - 188f * k),
            strokeWidth = 3f * k
        )
    }

    // Upright fastback car with braking suspension pitch
    translate(left = cx, top = gy) {
        scale(scaleX = k, scaleY = k, pivot = Offset.Zero) {
            rotate(degrees = (dipRad * 180.0 / PI).toFloat(), pivot = Offset.Zero) {
                drawFastbackCar(carAssets = carAssets, wheelSpinRad = spinRad, alpha = 1f)
            }
        }
    }

    // Silk rippling flag sliced into 90 vertical strips with directional shading
    if (buffers != null) {
        val bigScale = maxOf(w / 420f, h / 270f) * 1.15f
        val flagBitmap = if (g > 0f) buffers.bare else buffers.cloth
        val fx = SplashMath.mix(cx - 280f * k, w / 2f - 210f * bigScale, g)
        val fy = SplashMath.mix(gy - 188f * k, h / 2f - 135f * bigScale, g)
        val fw = SplashMath.mix(158f * k, 420f * bigScale, g)
        val fh = SplashMath.mix(102f * k, 270f * bigScale, g)
        val amp = SplashMath.mix(9f * k, 0f, g) + sin(g * PI.toFloat()) * 38f
        drawSilkFlag(
            bitmap = flagBitmap,
            fx = fx,
            fy = fy,
            fw = fw,
            fh = fh,
            amp = amp,
            t = t,
            paint = paint
        )
    }

    // Final blackout + centered warm orange radial aura
    val e = SplashMath.cl((t - 4.6f) / 0.9f)
    val e2 = SplashMath.easeOutQuart(SplashMath.cl((t - 4.8f) / 1.1f))
    if (e > 0f) {
        drawRect(
            color = Color.Black.copy(alpha = SplashMath.easeInOutQuart(e)),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )
        if (e2 > 0f) {
            drawRadialGlow(
                cx = w / 2f,
                cy = h / 2f,
                rad = min(w, h) * 0.45f,
                color = SplashOrange.copy(alpha = 0.14f * e2)
            )
        }
    }

    // Detached centered Cargo logo gliding smoothly from flag center to exact screen center
    if (g > 0f && buffers != null) {
        val logo = buffers.logo
        val ratio = logo.height.toFloat() / logo.width.coerceAtLeast(1)
        val w0 = minOf(330f, 220f / ratio) * 158f * k / 420f
        val finalW = SplashMath.fitFinalLogoWidth(
            screenW = w,
            screenH = h,
            logoRatio = ratio,
            safeLeft = safeLeft,
            safeTop = safeTop,
            safeRight = safeRight,
            safeBottom = safeBottom
        )
        val logoW = SplashMath.mix(w0, finalW, g)
        val logoH = logoW * ratio
        val lx = SplashMath.mix(cx - 201f * k, w / 2f, g)
        val ly = SplashMath.mix(gy - 137f * k, h / 2f, g)
        drawIntoCanvas { canvas ->
            val dst = RectF(lx - logoW / 2f, ly - logoH / 2f, lx + logoW / 2f, ly + logoH / 2f)
            canvas.nativeCanvas.drawBitmap(logo, null, dst, paint)
        }
    }
}

private fun DrawScope.drawSilkFlag(
    bitmap: Bitmap,
    fx: Float,
    fy: Float,
    fw: Float,
    fh: Float,
    amp: Float,
    t: Float,
    paint: Paint
) {
    val n = 90
    val sw = 420f / n
    val srcRect = Rect()
    val dstRect = RectF()
    val sliceW = fw / n

    for (i in 0 until n) {
        val u = i.toFloat() / n
        val ph = u * 8f + t * 7f
        val d = sin(ph) * amp * (1f - u * 0.9f)
        val dx = fx + fw * u

        srcRect.set((i * sw * 2f).toInt(), 0, ((i + 1) * sw * 2f).toInt().coerceAtLeast((i * sw * 2f).toInt() + 1), 540)
        dstRect.set(dx, fy + d, dx + sliceW + 1f, fy + d + fh)
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)
        }

        val li = cos(ph) * min(1f, amp / 8f) * (1f - u * 0.6f)
        val shadeColor = if (li > 0f) {
            Color.White.copy(alpha = (li * 0.16f).coerceIn(0f, 1f))
        } else {
            Color.Black.copy(alpha = (-li * 0.45f).coerceIn(0f, 1f))
        }
        drawRect(
            color = shadeColor,
            topLeft = Offset(dx, fy + d),
            size = Size(sliceW, fh)
        )
    }
}

private fun DrawScope.drawFastbackCar(
    carAssets: CarVectorAssets,
    wheelSpinRad: Float,
    alpha: Float
) {
    drawPath(
        path = carAssets.body,
        brush = Brush.verticalGradient(
            0f to Color(0xFF6B7080).copy(alpha = alpha),
            0.2f to Color(0xFF23252E).copy(alpha = alpha),
            0.45f to Color(0xFF0E0F14).copy(alpha = alpha),
            0.56f to Color(0xFF3A3E4B).copy(alpha = alpha),
            0.64f to Color(0xFF15161C).copy(alpha = alpha),
            1f to Color(0xFF050507).copy(alpha = alpha),
            startY = -96f,
            endY = -14f
        )
    )

    clipPath(carAssets.body) {
        drawRect(
            brush = Brush.linearGradient(
                0f to SplashOrange.copy(alpha = 0.5f * alpha),
                0.3f to SplashOrange.copy(alpha = 0f),
                1f to Color.White.copy(alpha = 0.12f * alpha),
                start = Offset(-150f, 0f),
                end = Offset(150f, 0f)
            ),
            topLeft = Offset(-160f, -100f),
            size = Size(320f, 90f)
        )
    }

    drawPath(
        path = carAssets.body,
        brush = Brush.linearGradient(
            0f to SplashOrange.copy(alpha = alpha),
            0.45f to Color.White.copy(alpha = alpha),
            1f to Color(0xFF666666).copy(alpha = alpha),
            start = Offset(-150f, 0f),
            end = Offset(150f, 0f)
        ),
        style = Stroke(width = 1.4f)
    )

    drawPath(
        path = carAssets.glass,
        brush = Brush.linearGradient(
            0f to Color(0xFF0B0D12).copy(alpha = alpha),
            0.5f to Color(0xFF49566B).copy(alpha = alpha),
            0.55f to Color(0xFF1B212C).copy(alpha = alpha),
            1f to Color(0xFF07080B).copy(alpha = alpha),
            start = Offset(-60f, -92f),
            end = Offset(30f, -62f)
        )
    )

    drawPath(
        path = carAssets.bPillar,
        color = Color(0xFF08090B).copy(alpha = alpha),
        style = Stroke(width = 4f)
    )

    drawPath(
        path = carAssets.trimLines,
        color = Color.White.copy(alpha = 0.22f * alpha),
        style = Stroke(width = 1f)
    )

    // Headlight + soft halo
    drawRadialGlow(
        cx = 138f,
        cy = -42f,
        rad = 18f,
        color = Color.White.copy(alpha = 0.45f * alpha)
    )
    drawPath(
        path = carAssets.headlight,
        color = Color.White.copy(alpha = alpha)
    )

    // Taillight + soft red halo
    drawRadialGlow(
        cx = -138f,
        cy = -48f,
        rad = 18f,
        color = Color(0xFFFF2A10).copy(alpha = 0.55f * alpha)
    )
    drawPath(
        path = carAssets.taillight,
        color = Color(0xFFFF3818).copy(alpha = alpha)
    )

    drawCarWheel(cx = -90f, spinRad = wheelSpinRad, alpha = alpha)
    drawCarWheel(cx = 96f, spinRad = wheelSpinRad, alpha = alpha)
}

private fun DrawScope.drawCarWheel(cx: Float, spinRad: Float, alpha: Float) {
    translate(left = cx, top = -27f) {
        drawCircle(color = Color(0xFF050506).copy(alpha = alpha), radius = 29f, center = Offset.Zero)
        drawCircle(
            brush = Brush.linearGradient(
                0f to Color(0xFFF4F4F6).copy(alpha = alpha),
                0.5f to Color(0xFF565A63).copy(alpha = alpha),
                1f to Color(0xFFB9BCC4).copy(alpha = alpha),
                start = Offset(-20f, -20f),
                end = Offset(20f, 20f)
            ),
            radius = 22f,
            center = Offset.Zero
        )
        drawCircle(color = Color(0xFF0C0D10).copy(alpha = alpha), radius = 19f, center = Offset.Zero)

        // Brake caliper arc: -0.9 rad to +0.5 rad (sweep = 1.4 rad)
        drawArc(
            color = SplashOrange.copy(alpha = alpha),
            startAngle = (-0.9 * 180.0 / PI).toFloat(),
            sweepAngle = (1.4 * 180.0 / PI).toFloat(),
            useCenter = false,
            topLeft = Offset(-14f, -14f),
            size = Size(28f, 28f),
            style = Stroke(width = 4f, cap = StrokeCap.Butt)
        )

        val spokeBrush = Brush.linearGradient(
            0f to Color.White.copy(alpha = alpha),
            1f to Color(0xFF777C86).copy(alpha = alpha),
            start = Offset(-19f, -19f),
            end = Offset(19f, 19f)
        )
        rotate(degrees = (spinRad * 180.0 / PI).toFloat(), pivot = Offset.Zero) {
            for (i in 0 until 10) {
                rotate(degrees = ((i + 1) * 36f), pivot = Offset.Zero) {
                    drawLine(
                        brush = spokeBrush,
                        start = Offset(2f, 0f),
                        end = Offset(19f, if (i % 2 != 0) 2f else -2f),
                        strokeWidth = 2.2f
                    )
                }
            }
        }

        drawCircle(color = Color(0xFFD8DADE).copy(alpha = alpha), radius = 5f, center = Offset.Zero)
        drawCircle(color = SplashOrange.copy(alpha = alpha), radius = 2f, center = Offset.Zero)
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
