package com.hypernexus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * COMPONENTE: INTERRUPTOR ANIMADO ESTILO iOS (SWITCH)
 * Renderiza un conmutador con amortiguación elástica bouncie en su física lateral.
 */
@Composable
fun IOSSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    width: Dp = 52.dp,
    height: Dp = 32.dp
) {
    val thumbSize = height - 4.dp
    val thumbTravelDistance = width - thumbSize - 4.dp
    
    val thumbPosition by animateDpAsState(
        targetValue = if (checked) thumbTravelDistance else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "thumbPosition"
    )
    
    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0xFF3A3A3C).copy(alpha = 0.5f)
            checked -> Color(0xFF30D158)
            else -> Color(0xFF3A3A3C)
        },
        animationSpec = tween(durationMillis = 200),
        label = "backgroundColor"
    )
    
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = if (checked) Color.Transparent else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(height / 2)
            )
            .clickable(
                enabled = enabled,
                onClick = { onCheckedChange(!checked) },
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbPosition)
                .size(thumbSize)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.2f),
                    spotColor = Color.Black.copy(alpha = 0.3f)
                )
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * COMPONENTE: CELDA INTEGRADA (SWITCH TILE)
 * Embebe el interruptor dentro de una GlassCard estructurando títulos, descripción simple
 * abajo, e icono de información (i) a la izquierda del switch para desplegar detalle técnico.
 *
 * @param subtitle descripción simple, sin tecnicismos, se muestra siempre debajo del título
 * @param effect qué comando/efecto ejecuta realmente al activar (se muestra al tocar la fila o el icono (i))
 * @param onInfoTap se invoca al tocar la fila o el icono (i) para mostrar descripción y efecto
 */
@Composable
fun IOSSwitchTile(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    description: String? = null,
    effect: String? = null,
    onInfoTap: (() -> Unit)? = null,
    enabled: Boolean = true,
    warningText: String? = null
) {
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onInfoTap?.invoke() },
                    onLongClick = null
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) Color.White else Color(0xFF8E8E93)
                )
                
                subtitle?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF8E8E93)
                    )
                }
                
                warningText?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "⚠️",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF9500)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Icono (i) informativo: tocar aquí despliega qué hace y qué comando ejecuta
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2C2C2E))
                    .clickable {
                        onInfoTap?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Más información",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(16.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            IOSSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled
            )
        }
    }
}

/**
 * DIÁLOGO TIPO TERMINAL: muestra la descripción técnica y el comando que se ejecuta.
 * Fondo negro, texto monospace para que se aprecie bien el script.
 */
@Composable
fun SwitchInfoDialog(
    onDismissRequest: () -> Unit,
    title: String,
    description: String,
    effect: String?,
    strings: com.hypernexus.ui.theme.AppStrings
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = Color(0xFF141416),
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.width(280.dp)) {
                Text(description, color = Color(0xFFB0B0B5), fontSize = 12.sp, lineHeight = 18.sp)
                effect?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "En qué se ejecuta:",
                        color = Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .background(Color.Black)
                            .border(
                                width = 1.dp,
                                color = Color(0xFF00E5FF).copy(alpha = 0.35f),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                            )
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.TopStart
                    ) {
                        Text(
                            text = "> " + it.replace("\n", "\n> "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF00FF66),
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(strings.cancelBtn, color = Color(0xFF007AFF))
            }
        }
    )
}
