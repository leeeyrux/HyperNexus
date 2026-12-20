package com.hypernexus.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import java.util.Collections

/**
 * Gate de sesión para la cascada CyberGlow.
 *
 * El componente original vive fuera de este overlay y no se duplica su FQCN.
 * La primera vez se delega en él; en visitas posteriores de la misma sesión
 * el contenido se muestra directo, sin repetir la animación de entrada.
 */
private object SessionEntranceGate {
    private val seen: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    fun wasSeen(key: String): Boolean = seen.contains(key)
    fun markSeen(key: String) {
        seen.add(key)
    }
}

@Composable
fun SessionCyberGlowEntranceWrapper(
    index: Int,
    itemKey: String,
    content: @Composable () -> Unit
) {
    val alreadySeen = remember(itemKey) { SessionEntranceGate.wasSeen(itemKey) }
    if (alreadySeen) {
        Box { content() }
    } else {
        LaunchedEffect(itemKey) { SessionEntranceGate.markSeen(itemKey) }
        CyberGlowEntranceWrapper(index = index, itemKey = itemKey) { content() }
    }
}
