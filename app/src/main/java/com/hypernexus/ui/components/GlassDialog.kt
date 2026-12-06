package com.hypernexus.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Diálogo flotante con efecto cristal, el mismo principio que el bar de
 * apartados (MainNavigationCapsule): superficie oscura translúcida + borde
 * degradado + sombra. Además, en Android 12+ (API 31) desenfoca de verdad
 * el contenido de la app que queda detrás del diálogo (blur-behind nativo,
 * como el liquid glass de la referencia): el fondo se ve borroso y el
 * contenido del diálogo queda nítido. Todo lo controla la opción
 * "efecto cristal en tarjetas" (LocalGlassEffectEnabled, de DataStore):
 * activada, hay blur real; apagada, queda solo la superficie translúcida,
 * sin coste de GPU.
 *
 * Cómo se logra que el blur SE VEA (AOSP): el blur se dibuja DEBAJO de la
 * superficie de la ventana, así que la ventana tiene que ser translúcida.
 * Por eso la superficie es solo 50% opaca y el oscurecido (scrim) baja a
 * 0.25: si la superficie fuera casi opaca (0.7) o el oscurecido fuerte
 * (0.6), el blur quedaba tapado y el diálogo se veía igual que antes.
 *
 * @param heightFraction fracción de alto de la pantalla (0.92 = casi
 *        pantalla completa, como el perfil de juego); null = el diálogo
 *        se ajusta a su contenido (para diálogos cortos como Buscar).
 * @param blurBehindRadius radio del desenfoque detrás del diálogo.
 *        33.dp (~100 px) es un blur bien visible (diálogos chicos); los
 *        grandes (perfil de juego, asistente) usan 20.dp (~60 px) para
 *        no castigar la GPU. AOSP recomienda no pasar de 50.dp (~150 px).
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    widthFraction: Float = 0.94f,
    heightFraction: Float? = 0.92f,
    glassEnabled: Boolean? = null,
    blurBehindRadius: Dp = 33.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassOn = glassEnabled ?: LocalGlassEffectEnabled.current
    val shape = RoundedCornerShape(22.dp)
    val blurSupported = glassOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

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
        // Blur-behind real (API 31+): DialogProperties NO tiene
        // blurBehindRadius ni scrimAlpha (ese fue mi error en v11:
        // esos parámetros no existen). El blur se configura en la
        // ventana del diálogo (FLAG_BLUR_BEHIND + blurBehindRadius)
        // y el oscurecido con dimAmount. Sin esto el blur nunca se
        // activaba y el diálogo se veía igual que antes.
        val density = LocalDensity.current
        val view = LocalView.current
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                val attrs = window.attributes
                if (blurSupported) {
                    attrs.dimAmount = 0.25f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        attrs.blurBehindRadius = with(density) { blurBehindRadius.toPx().toInt() }
                        window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    }
                }
                window.attributes = attrs
            }
        }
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
            if (glassOn) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Superficie solo 50% opaca: el blur de detrás tiene
                    // que verse a través. El .blur(20.dp) de antes no
                    // hacía nada (desenfocaba un color sólido) y costaba
                    // GPU, así que se quitó.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(shape)
                            .background(Color(0xFF1C1C1E).copy(alpha = 0.5f))
                    )
                } else {
                    // Android < 12: gradiente simulado.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(shape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1C1C1E).copy(alpha = 0.9f),
                                        Color(0xFF1C1C1E).copy(alpha = 0.95f)
                                    )
                                )
                            )
                    )
                }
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
