package com.hypernexus.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * v25: CyberGlow de entrada UNA vez por sesión y por tarjeta.
 *
 * El crash de arranque ya se identificó y corrigió (AppStrings con 289
 * parámetros, v23), así que se restaura la animación que v21 retiró por
 * precaución. Reglas de seguridad:
 * - El contenido SIEMPRE se compone (nunca se oculta esperando animación):
 *   solo cambian alpha/offset/borde vía graphicsLayer.
 * - Cada itemKey anima la primera vez que aparece en la sesión; al volver
 *   a la pestaña entra directo, sin cascada repetida.
 * - Cubre Panel, Rendimiento, Gráficos, Seguridad, Experimental y
 *   Terminal/Módulos (Zona avanzada), que usan este wrapper.
 */
private object SessionEntranceGate {
    private val seen = mutableSetOf<String>()
    @Synchronized fun claim(key: String): Boolean = seen.add(key)
}

@Composable
fun SessionCyberGlowEntranceWrapper(
    index: Int,
    itemKey: String,
    content: @Composable () -> Unit
) {
    val firstTime = remember(itemKey) { SessionEntranceGate.claim(itemKey) }
    val progress = remember(itemKey) { Animatable(if (firstTime) 0f else 1f) }
    if (firstTime) {
        LaunchedEffect(itemKey) {
            delay((index.coerceIn(0, 8) * 20).toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 220,
                    easing = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)
                )
            )
        }
    }
    val p = progress.value
    Box(
        modifier = Modifier
            .graphicsLayer {
                alpha = 0.25f + 0.75f * p
                translationY = (1f - p) * 18f
            }
            .border(
                width = 1.dp,
                color = Color(0xFF00E5FF).copy(alpha = (1f - p) * 0.35f),
                shape = RoundedCornerShape(20.dp)
            )
    ) { content() }
}
