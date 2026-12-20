package com.hypernexus.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable

/**
 * Crashfix v21: entrada directa y segura.
 *
 * Se retira temporalmente la delegación a CyberGlowEntranceWrapper y el
 * estado de sesión dentro de LazyColumn. El contenido se muestra igual,
 * sin animación de cascada, para eliminar un sospechoso de arranque sin
 * logcat. Se puede restaurar cuando el crash esté identificado.
 */
@Composable
fun SessionCyberGlowEntranceWrapper(
    index: Int,
    itemKey: String,
    content: @Composable () -> Unit
) {
    Box { content() }
}
