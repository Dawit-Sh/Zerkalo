package de.mm20.launcher2.ui.theme.zerkalo

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Scanlines, vignette and flicker over the content. Draws nothing extra when all are off.
 * The flicker is a short dip every few seconds, so the screen is idle in between (no
 * frames are drawn while nothing changes).
 */
fun Modifier.zCrtOverlay(p: ZPalette, scanlines: Boolean, flicker: Boolean): Modifier = composed {
    if (!scanlines && !flicker) return@composed this
    var flickerAlpha by remember { mutableFloatStateOf(0f) }
    if (flicker) {
        LaunchedEffect(Unit) {
            val anim = Animatable(0f)
            while (true) {
                delay(3400L - 220L)
                anim.snapTo(0f)
                anim.animateTo(0f, keyframes {
                    durationMillis = 220
                    0.03f at 40 using LinearEasing
                    0.07f at 110 using LinearEasing
                    0.02f at 170 using LinearEasing
                }) { flickerAlpha = value }
                flickerAlpha = 0f
            }
        }
    }
    val shader = remember { RuntimeShader(CrtShader) }
    val brush = remember(shader) { ShaderBrush(shader) }
    this.drawWithCache {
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
 * Glitch bursts on this element. [every] is the time between bursts in ms; null means only
 * on [trigger] events. Between bursts the element draws normally, with no extra layer.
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
        LaunchedEffect(every) {
            while (true) {
                delay(every - 280L)
                burst(4, 70L)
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
