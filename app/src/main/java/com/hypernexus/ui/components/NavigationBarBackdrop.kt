package com.hypernexus.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round

/**
 * NavigationBarBackdrop adaptado de Shizuku Next (rushiranpise/Shizuku-Next).
 *
 * Blur nativo de hardware (no software como Modifier.blur() ni Haze):
 * - API 32+: RenderEffect.createBlurEffect (blur real de GPU).
 * - API 33+: RuntimeShader para refracción de bordes (efecto vidrio esmerilado).
 * - API < 32: fallback a color sólido gris grafito (0xFF353638).
 *
 * Se reusa rememberGraphicsLayer del pager para muestrar solo lo necesario
 * y evitar redibujar toda la página en un offscreen buffer cada frame.
 */
@Composable
internal fun rememberNavigationBarBackdrop(): NavigationBarBackdrop? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !LocalView.current.isHardwareAccelerated) {
        return null
    }

    val pager = rememberGraphicsLayer()
    val sample = rememberGraphicsLayer()
    return remember(pager, sample) { NavigationBarBackdrop(pager, sample) }
}

class NavigationBarBackdrop(
    val pager: GraphicsLayer,
    private val sample: GraphicsLayer
) {
    private var pagerOrigin by mutableStateOf<Offset?>(null)
    private var barOrigin by mutableStateOf<Offset?>(null)

    private val refraction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { GlassRefraction() }.getOrNull()
    } else {
        null
    }

    /**
     * Se aplica al contenido del pager (lo que está detrás del bar).
     * Captura el display list del pager para reusarlo en el blur.
     */
    fun source(): Modifier = Modifier
        .onGloballyPositioned { pagerOrigin = it.positionInRoot() }
        .drawWithContent {
            if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                pager.record { this@drawWithContent.drawContent() }
                drawLayer(pager)
            } else {
                drawContent()
            }
        }

    /**
     * Graba el contenido del pager en un GraphicsLayer adicional (para un segundo bar,
     * por ejemplo el topbar), permitiendo blur independiente por zona.
     */
    fun recordInto(layer: GraphicsLayer): Modifier = Modifier
        .onGloballyPositioned { pagerOrigin = it.positionInRoot() }
        .drawWithContent {
            if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            } else {
                drawContent()
            }
        }

    /**
     * Se aplica al bar (bartop o cápsula de navegación).
     * Dibuja el muestra desenfocada del pager detrás del bar.
     */
    fun sample(background: Color): Modifier = Modifier
        .onGloballyPositioned { barOrigin = it.positionInRoot() }
        .drawWithCache {
            val origin = pagerOrigin
            val target = barOrigin
            val radius = 8.dp.toPx()
            val margin = 16.dp.roundToPx()
            val marginPx = margin.toFloat()
            if (origin != null && target != null) {
                val offset = (origin - target).round()
                sample.clip = true
                val bufferSize = IntSize(size.width.toInt() + 2 * margin, size.height.toInt() + 2 * margin)
                sample.renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    refraction?.effect(bufferSize, size.height / 2f, radius)
                } else {
                    null
                } ?: AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP).asComposeRenderEffect()
                sample.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = bufferSize
                ) {
                    drawRect(background)
                    translate(offset.x + marginPx, offset.y + marginPx) {
                        drawLayer(pager)
                    }
                }
            }
            onDrawBehind {
                if (origin != null && target != null &&
                    drawContext.canvas.nativeCanvas.isHardwareAccelerated
                ) {
                    translate(-marginPx, -marginPx) { drawLayer(sample) }
                }
            }
        }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class GlassRefraction {
    private val shader = RuntimeShader(
        """
        uniform shader backdrop;
        uniform float2 extent;
        uniform float radius;
        uniform float edgeWidth;
        uniform float displacement;

        half4 main(float2 position) {
            float2 point = position - extent * 0.5;
            float axis = max(0.0, (extent.x - extent.y) * 0.5);
            float2 radial = point - float2(clamp(point.x, -axis, axis), 0.0);
            float distance = length(radial);
            float rim = 1.0 - smoothstep(0.0, edgeWidth, radius - distance);
            float2 shift = radial / max(distance, 1.0) * rim * displacement;
            return backdrop.eval(position - shift);
        }
        """.trimIndent()
    )

    fun effect(buffer: IntSize, radius: Float, blur: Float): androidx.compose.ui.graphics.RenderEffect? = runCatching {
        val frosted = AndroidRenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP)
        val curved = AndroidRenderEffect.createRuntimeShaderEffect(shader, "backdrop")
        AndroidRenderEffect.createChainEffect(curved, frosted).asComposeRenderEffect()
    }.getOrNull()
}
