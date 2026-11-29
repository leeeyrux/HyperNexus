package com.hypernexus.ui.components

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GraphicsRendererSelector(
    selectedRenderer: String,
    onRendererSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val supportsVulkan = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
    }

    val renderers = listOf(
        "vulkan" to "Vulkan (Alto Desempeño)",
        "vulkan_lite" to "Vulkan Lite (Bajo Consumo)",
        "opengl" to "OpenGL SkiaGL",
        "opengl_lite" to "OpenGL Lite (Estabilidad)",
        "default" to "Por Defecto (Sistema)"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Motor de Renderizado Gráfico",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        renderers.forEach { (key, label) ->
            val isVulkan = key.startsWith("vulkan")
            val isCompatible = !isVulkan || supportsVulkan
            val isSelected = selectedRenderer.equals(key, ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .alpha(if (isCompatible) 1f else 0.45f)
                    .background(if (isSelected) Color(0xFF007AFF).copy(alpha = 0.15f) else Color(0xFF1C1C1E))
                    .clickable(enabled = isCompatible) { onRendererSelected(key) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { if (isCompatible) onRendererSelected(key) },
                    enabled = isCompatible,
                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF007AFF))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) Color.White else Color(0xFF8E8E93),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                    if (!isCompatible) {
                        Text(
                            text = "No compatible con este dispositivo",
                            fontSize = 11.sp,
                            color = Color(0xFFFF453A)
                        )
                    }
                }
            }
        }
    }
}
