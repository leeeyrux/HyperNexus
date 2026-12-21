package com.hypernexus.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild

data class NavNode(val title: String, val icon: ImageVector)

val NavigationSwipeEasing = CubicBezierEasing(0.25f, 0.46f, 0.45f, 0.94f)

// FASE 1: todas las transiciones de la cápsula a 150 ms para que el cambio
// de pestaña se sienta instantáneo.
val CAPSULE_ANIM: FiniteAnimationSpec<Float> = tween(durationMillis = 150, easing = NavigationSwipeEasing)
val CAPSULE_COLOR_ANIM: AnimationSpec<Color> = tween(durationMillis = 150, easing = NavigationSwipeEasing)

/**
 * Principio adaptado de la WebUI de HyperCool:
 * cada destino ocupa una fracción del ancho; el activo se expande y revela
 * su etiqueta, mientras los demás se quedan solo con icono.
 *
 * Cambios Fase 1 (plan de fluidez Shizuku Next):
 * - El peso del pill se maneja con Animatable + snapTo(): al cambiar de
 *   pestaña salta al valor objetivo sin frame intermedio (instantánea),
 *   sin animateFloatAsState.
 * - Icono y etiqueta se intercambian con Crossfade (seleccionado / no
 *   seleccionado) en 150 ms.
 * - beyondViewportPageCount = 0 se mantiene en MainActivity (no se
 *   componen páginas fuera del viewport).
 */
private fun selectedWeightFor(title: String): Float = when {
    title.length <= 6 -> 2.20f
    title.length <= 8 -> 2.50f
    title.length <= 10 -> 2.80f
    else -> 3.10f
}

@Composable
fun MainNavigationCapsule(
    blurEnabled: Boolean = true,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    blurRadiusDp: Float = 30f
) {
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current
    val navNodes = remember(strings) {
        listOf(
            NavNode(strings.tabPanel, Icons.Default.Dashboard),
            NavNode(strings.tabPerformance, Icons.Default.Speed),
            NavNode(strings.tabGraphics, Icons.Default.VideogameAsset),
            NavNode(strings.tabSecurity, Icons.Default.Shield),
            NavNode(strings.tabExperimental, Icons.Default.Science)
        )
    }

    val capsuleShape = RoundedCornerShape(30.dp)
    val itemShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth(0.82f)
            .height(58.dp)
            .shadow(
                elevation = 16.dp,
                shape = capsuleShape,
                ambientColor = Color.Black.copy(alpha = 0.6f),
                spotColor = Color.Black.copy(alpha = 0.8f)
            )
            .hazeChild(state = hazeState) {
                blurRadius = blurRadiusDp.dp
                backgroundColor = Color.Transparent
                noiseFactor = 0f
            }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(capsuleShape)
                .background(Color(0x7A121216))
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(capsuleShape)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0x52FFFFFF),
                            Color(0x0FFFFFFF),
                            Color(0x52FFFFFF)
                        )
                    ),
                    shape = capsuleShape
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(horizontal = 28.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0x66FFFFFF), Color.Transparent)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navNodes.forEachIndexed { index, node ->
                val isSelected = selectedTab == index
                val interactionSource = remember(index) { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                // FASE 1: Animatable para el pill. snapTo() salta al peso
                // objetivo en cuanto cambia la selección (instantánea).
                val weightAnimatable = remember {
                    androidx.compose.animation.Animatable<Float, AnimationVector1D>(
                        if (isSelected) selectedWeightFor(node.title) else 1f
                    )
                }
                LaunchedEffect(isSelected) {
                    weightAnimatable.snapTo(if (isSelected) selectedWeightFor(node.title) else 1f)
                }
                val animatedWeight = weightAnimatable.value

                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        Color.White.copy(alpha = 0.16f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = CAPSULE_COLOR_ANIM,
                    label = "navPill-$index"
                )

                Box(
                    modifier = Modifier
                        .weight(animatedWeight)
                        .height(48.dp)
                        .clip(itemShape)
                        .background(color = pillColor, shape = itemShape)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab
                        ) {
                            onTabSelected(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // FASE 1: Crossfade entre icono seleccionado y no seleccionado.
                        Crossfade(
                            targetState = isSelected,
                            animationSpec = CAPSULE_ANIM,
                            label = "navIcon-$index"
                        ) { selected ->
                            val scale = when {
                                isPressed -> 0.94f
                                selected -> 1f
                                else -> 0.96f
                            }
                            Icon(
                                imageVector = node.icon,
                                contentDescription = node.title,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    },
                                tint = Color.White.copy(alpha = if (selected) 1f else 0.52f)
                            )
                        }

                        // FASE 1: Crossfade de la etiqueta (solo visible en el activo).
                        Crossfade(
                            targetState = isSelected,
                            animationSpec = CAPSULE_ANIM,
                            label = "navLabel-$index"
                        ) {
                            if (it) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = node.title,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
