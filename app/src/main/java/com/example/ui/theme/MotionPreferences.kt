package com.example.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/**
 * Runtime motion profile that keeps animations silky in normal mode while automatically
 * shifting to ultra-light, instant/snappy motion when Battery Saver Mode or Reduce Motion is active.
 */
@Immutable
data class MotionConfig(
    val reduceMotion: Boolean = false,
    val powerSaveMode: Boolean = false
) {
    /** True when either system Reduce Motion / Remove Animations or Battery Saver is turned on. */
    val isSimplified: Boolean get() = reduceMotion || powerSaveMode

    /** Smooth damped spring for bottom sheet & interactive drags; ultra-fast linear settle when simplified. */
    fun sheetSpring(): AnimationSpec<Float> = if (isSimplified) {
        tween(durationMillis = 65, easing = FastOutSlowInEasing)
    } else {
        spring(dampingRatio = 0.88f, stiffness = 420f)
    }

    /** Snappy spring for small UI indicators (nav bar icons, selection pills). */
    fun microSpring(): FiniteAnimationSpec<Float> = if (isSimplified) {
        tween(durationMillis = 0)
    } else {
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
    }

    /** Smooth spring for IntOffset slides (overlays, sheets, toasts, offer cards). */
    fun offsetSpring(stiffness: Float = 400f, dampingRatio: Float = 0.84f): FiniteAnimationSpec<IntOffset> =
        if (isSimplified) tween(durationMillis = 0)
        else spring(dampingRatio = dampingRatio, stiffness = stiffness)

    /** Smooth damped spring for floating cards & content size transitions. */
    fun cardSpring(): FiniteAnimationSpec<Float> = if (isSimplified) {
        tween(durationMillis = 0)
    } else {
        spring(dampingRatio = 0.82f, stiffness = 430f)
    }

    /** Short crisp duration helper for fade/slide tweens. */
    fun duration(normalMs: Int): Int = if (isSimplified) 0 else normalMs

    /** Smooth spring-driven cross-fade + vertical physics nudge for tab switches; instant swap when simplified. */
    fun tabTransform(): ContentTransform = if (isSimplified) {
        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    } else {
        (fadeIn(spring(dampingRatio = 0.86f, stiffness = 460f)) +
            slideInVertically(offsetSpring(stiffness = 440f, dampingRatio = 0.84f)) { height -> (height * 0.035f).toInt() }) togetherWith
            fadeOut(spring(dampingRatio = 0.92f, stiffness = 560f))
    }

    /** Physics spring enter transition for top-layer secondary tab overlays. */
    fun overlayEnter() = if (isSimplified) {
        fadeIn(tween(0))
    } else {
        fadeIn(spring(dampingRatio = 0.86f, stiffness = 440f)) +
            slideInVertically(offsetSpring(stiffness = 410f, dampingRatio = 0.82f)) { height -> (height * 0.04f).toInt() }
    }

    /** Physics spring exit transition for top-layer secondary tab overlays. */
    fun overlayExit() = if (isSimplified) {
        fadeOut(tween(0))
    } else {
        fadeOut(spring(dampingRatio = 0.92f, stiffness = 560f)) +
            slideOutVertically(offsetSpring(stiffness = 500f, dampingRatio = 0.90f)) { height -> (height * 0.03f).toInt() }
    }

    /** Spring enter transition for floating notification toasts. */
    fun toastEnter() = if (isSimplified) {
        fadeIn(tween(0))
    } else {
        slideInVertically(offsetSpring(stiffness = 420f, dampingRatio = 0.74f)) { -it } +
            fadeIn(spring(dampingRatio = 0.86f, stiffness = 480f))
    }

    /** Spring exit transition for floating notification toasts. */
    fun toastExit() = if (isSimplified) {
        fadeOut(tween(0))
    } else {
        slideOutVertically(offsetSpring(stiffness = 520f, dampingRatio = 0.90f)) { -it } +
            fadeOut(spring(dampingRatio = 0.92f, stiffness = 580f))
    }

    /** Drops heavy blurred elevation shadows under Battery Saver to lower GPU overdraw. */
    fun elevation(normalDp: Dp): Dp = if (powerSaveMode) {
        if (normalDp >= 12.dp) 2.dp else 0.dp
    } else {
        normalDp
    }
}

val LocalMotionConfig = staticCompositionLocalOf { MotionConfig() }

fun readMotionConfig(context: Context): MotionConfig {
    val appContext = context.applicationContext
    val animatorScale = runCatching {
        Settings.Global.getFloat(appContext.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    val powerSave = runCatching {
        appContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
    }.getOrDefault(false)
    return MotionConfig(
        reduceMotion = animatorScale <= 0f,
        powerSaveMode = powerSave
    )
}

/**
 * Live-reactive observer for Android Battery Saver Mode and Reduce Motion settings.
 */
@Composable
fun rememberMotionConfig(): MotionConfig {
    val context = LocalContext.current.applicationContext
    var config by remember(context) { mutableStateOf(readMotionConfig(context)) }

    DisposableEffect(context) {
        val update = {
            val next = readMotionConfig(context)
            if (next != config) config = next
        }

        val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    update()
                }
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching {
            ContextCompat.registerReceiver(context, powerReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }

        val scaleUri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                update()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(scaleUri, false, observer)
        }

        onDispose {
            runCatching { context.unregisterReceiver(powerReceiver) }
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    return config
}

/**
 * Smooth GPU-accelerated press scale animation wired to a Material [InteractionSource].
 * Automatically becomes a no-op when Battery Saver Mode or Reduce Motion is active.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier {
    val motionConfig = LocalMotionConfig.current
    if (motionConfig.isSimplified) return this
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 620f
        ),
        label = "buttonPressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Drop-in non-consuming press bounce modifier for IconButton, TextButton, and clickable Surface widgets.
 * Observes down/up at the Initial pass without swallowing clicks, ripples, or parent drags.
 */
@Composable
fun Modifier.pressBounce(
    enabled: Boolean = true,
    pressedScale: Float = 0.94f,
    haptic: CargoHapticType = CargoHapticType.TAP
): Modifier {
    val motionConfig = LocalMotionConfig.current
    val view = LocalView.current
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!motionConfig.isSimplified && enabled && isPressed) pressedScale else 1f,
        animationSpec = if (motionConfig.isSimplified) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = 0.60f,
                stiffness = 620f
            )
        },
        label = "pressBounceScale"
    )
    return this
        .pointerInput(enabled, haptic, view) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (enabled) {
                    isPressed = true
                }
                val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                if (enabled && up != null && haptic != CargoHapticType.NONE) {
                    CargoHaptics.perform(view, haptic)
                }
                isPressed = false
            }
        }
        .graphicsLayer {
            if (!motionConfig.isSimplified && enabled) {
                scaleX = scale
                scaleY = scale
            }
        }
}
