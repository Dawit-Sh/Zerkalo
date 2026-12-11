package de.mm20.launcher2.ui.theme.zerkalo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.random.Random
import android.app.ActivityManager
import android.os.Build

/**
 * Scanlines, vignette and the CRT flicker in one AGSL pass, drawn over the screen.
 */
private const val CrtShader = """
uniform float2 size;
uniform float period;
uniform float dark;
uniform float lineAlpha;
uniform float vignette;
uniform float flicker;

half4 main(float2 p) {
    float line = step(mod(p.y, period), dark) * lineAlpha;
    float2 uv = (p / size - 0.5) * 2.0;
    float r = length(uv) * 0.70710678;
    float v = clamp((r - 0.55) / 0.45, 0.0, 1.0) * vignette;
    float a = 1.0 - (1.0 - line) * (1.0 - v) * (1.0 - flicker);
    return half4(0.0, 0.0, 0.0, a);
}
"""

/**
 * The glitch: bands of the picture jump sideways and split into two colours.
 * mode 0: ghost copies in two colours behind the content (for text on a clear background),
 * mode 1: a channel split (for a whole opaque screen).
 */
private const val GlitchShader = """
uniform shader content;
uniform float2 size;
uniform float seed;
uniform float amp;
uniform float mode;
layout(color) uniform half4 colA;
layout(color) uniform half4 colB;

float hash(float n) { return fract(sin(n * 12.9898 + seed * 78.233) * 43758.5453); }

half4 main(float2 p) {
    float bandH = max(size.y * 0.11, 6.0);
    float band = floor(p.y / bandH);
    float h = hash(band);
    float on = step(0.5, h);
    float dx = (hash(band + 3.7) - 0.5) * 2.0 * amp * on;
    float2 q = float2(p.x + dx, p.y);
    half4 base = content.eval(q);
    half4 a = content.eval(q + float2(amp * 0.7, 0.0));
    half4 b = content.eval(q - float2(amp * 0.7, 0.0));
    if (mode < 0.5) {
        half4 ghost = colA * a.a * 0.9 * on + colB * b.a * 0.9 * on;
        return base + ghost * (1.0 - base.a);
    }
    return half4(a.r, base.g, b.b, base.a);
}
"""

/**
 * Fills the screen with the theme's background and its faint grid.
 */
fun Modifier.zBackground(p: ZPalette): Modifier = drawWithCache {
    val step = 26.dp.toPx()
    val stripeW = 120.dp.toPx()
    val stripeH = 8.dp.toPx()
    onDrawBehind {
        drawRect(p.bg)
        if (p.grid.alpha > 0f) {
            var x = 0f
            while (x < size.width) {
                drawLine(p.grid, Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(p.grid, Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }
        if (p.cutCorners) {
            // hazard stripes in the top right corner
            val left = size.width - stripeW
            val s = 8.dp.toPx()
            clipRect(left, 0f, size.width, stripeH) {
                var sx = left - stripeH
                while (sx < size.width) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(sx, stripeH)
                        lineTo(sx + s, stripeH)
                        lineTo(sx + s + stripeH, 0f)
                        lineTo(sx + stripeH, 0f)
                        close()
                    }
                    drawPath(path, p.accent.copy(alpha = 0.7f))
                    sx += s * 2
                }
            }
        }
    }
}

/**
 * Scanlines, vignette and flicker over the content, in one shader pass that rides along with
 * frames drawn anyway: it never causes a frame by itself. The flicker is a dip of three
 * steps every 20 to 40 seconds, only while the launcher is in front, so between dips the
 * screen stays idle.
 */
fun Modifier.zCrtOverlay(p: ZPalette, scanlines: Boolean, flicker: Boolean): Modifier = composed {
    if (!scanlines && !flicker) return@composed this
    var flickerAlpha by remember { mutableFloatStateOf(0f) }
    if (flicker) {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                try {
                    while (true) {
                        delay(Random.nextLong(20_000L, 40_000L))
                        for (a in FlickerSteps) {
                            flickerAlpha = a
                            delay(60L)
                        }
                        flickerAlpha = 0f
                    }
                } finally {
                    flickerAlpha = 0f
                }
            }
        }
    }
    val shader = remember { RuntimeShader(CrtShader) }
    val brush = remember(shader) { ShaderBrush(shader) }
    this.drawWithCache {
        if (!scanlines) {
            // Flicker only: nothing to draw between dips.
            return@drawWithCache onDrawWithContent {
                drawContent()
                if (flickerAlpha > 0f) drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = flickerAlpha))
            }
        }
        val period = 3.dp.toPx()
        val dark = 1.dp.toPx()
        onDrawWithContent {
            drawContent()
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("period", period)
            shader.setFloatUniform("dark", dark)
            shader.setFloatUniform("lineAlpha", if (scanlines) p.scanlineAlpha * 0.6f else 0f)
            shader.setFloatUniform("vignette", if (scanlines) p.vignetteAlpha * 0.65f else 0f)
            shader.setFloatUniform("flicker", flickerAlpha)
            drawRect(brush)
        }
    }
}

/**
 * Glitch bursts on this element. [every] is the average time between bursts in ms (each gap
 * is a random 60 to 140% of it); null means only on [trigger] events. Bursts run only while
 * the launcher is in front. Between bursts the element draws normally, with no extra layer.
 */
fun Modifier.zGlitch(
    p: ZPalette,
    enabled: Boolean,
    every: Long? = 4200L,
    mode: Int = 0,
    amplitude: androidx.compose.ui.unit.Dp = 5.dp,
    trigger: SharedFlow<Unit>? = null,
): Modifier = composed {
    if (!enabled) return@composed this
    var seed by remember { mutableFloatStateOf(-1f) }
    val shader = remember { RuntimeShader(GlitchShader) }

    suspend fun burst(steps: Int, stepMs: Long) {
        repeat(steps) {
            seed = Random.nextFloat() * 100f
            delay(stepMs)
        }
        seed = -1f
    }
    if (every != null) {
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(every, lifecycleOwner) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                try {
                    while (true) {
                        delay((every * Random.nextDouble(0.6, 1.4)).toLong())
                        burst(4, 70L)
                    }
                } finally {
                    seed = -1f
                }
            }
        }
    }
    if (trigger != null) {
        LaunchedEffect(trigger) {
            trigger.collect { burst(7, 60L) }
        }
    }
    this.graphicsLayer {
        val s = seed
        if (s < 0f || size.width <= 0f) {
            renderEffect = null
        } else {
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("seed", s)
            shader.setFloatUniform("amp", amplitude.toPx())
            shader.setFloatUniform("mode", mode.toFloat())
            shader.setColorUniform("colA", p.glitchA.toArgb())
            shader.setColorUniform("colB", p.glitchB.toArgb())
            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
                .asComposeRenderEffect()
        }
    }
}

private val FlickerSteps = floatArrayOf(0.03f, 0.07f, 0.02f)

/**
 * False while battery saver is on, or the battery is at 20% or less and not charging, or on a
 * phone too slow for them (see [isSlowPhone]): the screen effects then turn themselves off. Checked whenever the launcher comes to the front
 * and when Android says battery saver, the charger or the low battery state changed; no
 * polling, and nothing registered while the launcher is in the background.
 */
@Composable
fun rememberEffectsAllowed(autoOff: Boolean): Boolean {
    if (!autoOff) return true
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(effectsAllowedNow(context)) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            allowed = effectsAllowedNow(context)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    allowed = effectsAllowedNow(context)
                }
            }
            val filter = IntentFilter().apply {
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            // All sent by the system itself, so the receiver needn't be exported.
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            try {
                awaitCancellation()
            } finally {
                context.unregisterReceiver(receiver)
            }
        }
    }
    return allowed
}

private fun effectsAllowedNow(context: Context): Boolean {
    if (isSlowPhone(context)) return false
    val power = context.getSystemService(PowerManager::class.java)
    if (power?.isPowerSaveMode == true) return false
    val battery = context.getSystemService(BatteryManager::class.java) ?: return true
    if (battery.isCharging) return true
    val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return level !in 0..20
}

@Volatile
private var slowPhone: Boolean? = null

/**
 * A phone Android marks as low on memory, one running a 32-bit only system (such as the
 * Galaxy A13), or one with less than about 4.5 GB of memory (4 GB phones report about 3.6).
 * Worked out once: none of it changes while the launcher runs.
 */
private fun isSlowPhone(context: Context): Boolean {
    slowPhone?.let { return it }
    val activities = context.getSystemService(ActivityManager::class.java)
    val slow = when {
        activities == null -> false
        activities.isLowRamDevice -> true
        Build.SUPPORTED_64_BIT_ABIS.isEmpty() -> true
        else -> {
            val memory = ActivityManager.MemoryInfo()
            activities.getMemoryInfo(memory)
            memory.totalMem in 1 until SlowPhoneMemory
        }
    }
    slowPhone = slow
    return slow
}

private const val SlowPhoneMemory = 4_500L * 1024 * 1024

/**
 * What the screen shows right now, for the effects drawn over all of it.
 */
object ZScreen {
    /**
     * True while a side widget page is on screen. Its app widgets are drawn as Android draws
     * them, so the scanlines, flicker and glitch stay off there.
     */
    var bare by mutableStateOf(false)
}

/**
 * Fires when the phone is unlocked while the launcher is on screen.
 */
object ZUnlockGlitch {
    private val _events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val events: SharedFlow<Unit> = _events.asSharedFlow()

    fun fire() {
        _events.tryEmit(Unit)
    }
}

/**
 * A thin accent rule, used under headings in the Terminal theme.
 */
fun Modifier.zDashedTop(p: ZPalette): Modifier = drawBehind {
    val dash = 4.dp.toPx()
    var x = 0f
    while (x < size.width) {
        drawLine(p.muted, Offset(x, 0f), Offset(minOf(x + dash, size.width), 0f), 1.dp.toPx())
        x += dash * 2
    }
}
