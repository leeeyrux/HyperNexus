package com.hypernexus.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Diálogo flotante con superficie translúcida + borde degradado + sombra.
 * Todo el desenfoque real (blur) corre a través de Haze (el motor único
 * de HyperNexus), no mediante blur-behind nativo de la ventana.
 *
 * @param heightFraction fracción de alto de la pantalla (0.92 = casi
 *        pantalla completa, como el perfil de juego); null = el diálogo
 *        se ajusta a su contenido (para diálogos cortos como Buscar).
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    widthFraction: Float = 0.94f,
    heightFraction: Float? = 0.92f,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassOn = LocalGlassEffectEnabled.current
    val shape = RoundedCornerShape(22.dp)

    // Entrada con rebote: el diálogo aparece creciendo suave con
    // resorte (de 0.92 a 1.0) y desvaneciéndose, en vez de aparecer
    // de golpe. Al cerrarse y reabrirse vuelve a animar.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val dialogScale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "dialogScale"
    )
    val dialogAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(200),
        label = "dialogAlpha"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .then(if (heightFraction != null) Modifier.fillMaxHeight(heightFraction) else Modifier)
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.6f),
                    spotColor = Color.Black.copy(alpha = 0.8f)
                )
                .graphicsLayer {
                    scaleX = dialogScale
                    scaleY = dialogScale
                    alpha = dialogAlpha
                }
        ) {
            // Fondo cristal (mismo principio que GlassCard).
            // Superficie solo 50% opaca: el desenfoque real corre a través
            // de Haze en el contenido de detrás, no dentro del diálogo.
            if (glassOn) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(Color(0xFF1C1C1E).copy(alpha = 0.5f))
                )
            } else {
                // Como el bar: superficie oscura translúcida, sin blur.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(shape)
                        .background(Color(0xD9121216))
                )
            }

            // Borde degradado como el del bar (destello cristal en extremos).
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0x52FFFFFF),
                                Color(0x0FFFFFFF),
                                Color(0x52FFFFFF)
                            )
                        ),
                        shape = shape
                    )
            )

            // Cuando el diálogo se ajusta a su contenido (heightFraction
            // null), la columna solo ocupa el ancho: si usara fillMaxSize
            // se estiraría a todo el alto disponible y el diálogo quedaría
            // enorme con espacio vacío (ese era el bug del asistente y del
            // tutorial). Con alto fijo (perfil de juego) sí llena la caja.
            Column(
                modifier = Modifier
                    .then(if (heightFraction != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .padding(20.dp),
                content = content
            )
        }
    }
}
