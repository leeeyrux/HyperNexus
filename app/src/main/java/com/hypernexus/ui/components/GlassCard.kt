package com.hypernexus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * COMPONENTE BASE: CONTENEDOR SÓLIDO SIN CRISTAL (v2.2).
 *
 * El efecto cristal (blur/gradiente) se eliminó por completo para que la
 * app vaya super fluida sin tirones, sobre todo en gama baja. Ahora solo
 * dibuja una tarjeta oscura semitransparente con borde fino, 0 coste de
 * GPU. El único desenfoque de la app es el Haze real del bar de pestañas
 * (MainActivity), que no se toca desde aquí.
 *
 * @param cornerRadius radio de la esquina.
 * @param backgroundColor color de fondo (por defecto oscuro semitransparente).
 * @param borderColor color del borde fino (por defecto blanco muy tenue).
 * @param content contenido de la tarjeta.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    backgroundColor: Color = Color(0xFF1C1C1E).copy(alpha = 0.9f),
    borderColor: Color = Color.White.copy(alpha = 0.08f),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            content = content
        )
    }
}

/**
 * Estado global del efecto cristal. Por defecto APAGADO en v2.2 para no
 * castigar la GPU. Se mantiene por compatibilidad con MainActivity y
 * GlassDialog que aún lo referencian.
 */
val LocalGlassEffectEnabled = compositionLocalOf<Boolean> { false }
