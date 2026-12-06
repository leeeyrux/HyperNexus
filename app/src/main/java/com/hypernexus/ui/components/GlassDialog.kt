package com.hypernexus.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Diálogo flotante con efecto cristal, el mismo principio que el bar de
 * apartados (MainNavigationCapsule): superficie oscura translúcida + borde
 * degradado + sombra. El blur real (API 31+) lo controla la opción
 * "efecto cristal en tarjetas" (LocalGlassEffectEnabled, de DataStore):
 * activada, el fondo lleva blur como GlassCard; apagada, queda la
 * superficie translúcida como la del bar, sin coste de GPU.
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
    glassEnabled: Boolean? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassOn = glassEnabled ?: LocalGlassEffectEnabled.current
    val shape = RoundedCornerShape(22.dp)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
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
        ) {
            // Fondo cristal (mismo principio que GlassCard).
            if (glassOn) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(shape)
                            .blur(20.dp)
                            .background(Color(0xFF1C1C1E).copy(alpha = 0.7f))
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                content = content
            )
        }
    }
}
