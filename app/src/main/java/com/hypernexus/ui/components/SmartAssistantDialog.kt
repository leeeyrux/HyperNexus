package com.hypernexus.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.ui.HyperNexusViewModel

@Composable
fun SmartAssistantDialog(
    viewModel: HyperNexusViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val (totalRamGb, supportsVulkan, androidSdk) = remember {
        val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val ramGb = (memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)).toInt().coerceAtLeast(1)
        val vulkan = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        Triple(ramGb, vulkan, Build.VERSION.SDK_INT)
    }

    var selectedGoal by remember { mutableStateOf("Fluidez Día a Día") }
    var selectedProblem by remember { mutableStateOf("Optimización general") }

    val goals = listOf("Eficiencia / Batería", "Fluidez Día a Día", "Máximo Rendimiento (Juegos)")
    val problems = listOf("Bajos FPS / Tirones", "Se traba al abrir apps", "Se calienta rápido", "Optimización general")

    val isLowRam = totalRamGb <= 4
    val recommendedRenderer = when {
        selectedGoal == "Máximo Rendimiento (Juegos)" && supportsVulkan && androidSdk >= 34 -> "vulkan"
        selectedGoal == "Eficiencia / Batería" && supportsVulkan -> "vulkan_lite"
        else -> "opengl"
    }
    val enableHwuiEgl = selectedGoal == "Máximo Rendimiento (Juegos)" || selectedProblem == "Bajos FPS / Tirones"
    val enableZram = isLowRam || selectedGoal == "Máximo Rendimiento (Juegos)" || selectedProblem == "Se traba al abrir apps"
    val enableRamPurger = isLowRam || selectedProblem == "Se traba al abrir apps" || selectedGoal == "Eficiencia / Batería"
    val disableGlass = isLowRam || selectedProblem == "Bajos FPS / Tirones"
    val enableLowPowerDoze = selectedGoal == "Eficiencia / Batería" || selectedProblem == "Se calienta rápido"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141416),
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(32.dp))
        },
        title = {
            Text("Asistente Inteligente", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Detectado: ${totalRamGb}GB RAM • Android ${Build.VERSION.RELEASE} • Vulkan: ${if (supportsVulkan) "Sí" else "No"}",
                    color = Color(0xFF00E5FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text("1. ¿Qué buscas hoy?", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                goals.forEach { goal ->
                    val selected = selectedGoal == goal
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF007AFF).copy(alpha = 0.25f) else Color(0xFF2C2C2E))
                            .clickable { selectedGoal = goal }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(goal, color = if (selected) Color.White else Color(0xFFB0B0B5), fontSize = 12.sp)
                    }
                }

                Text("2. ¿Cuál es tu problema principal?", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                problems.forEach { prob ->
                    val selected = selectedProblem == prob
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF30D158).copy(alpha = 0.25f) else Color(0xFF2C2C2E))
                            .clickable { selectedProblem = prob }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(prob, color = if (selected) Color.White else Color(0xFFB0B0B5), fontSize = 12.sp)
                    }
                }

                val rendererLabel = when (recommendedRenderer) {
                    "vulkan" -> "Vulkan (Alto Desempeño)"
                    "vulkan_lite" -> "Vulkan Lite (Bajo Consumo)"
                    else -> "OpenGL (SkiaGL)"
                }
                Text(
                    text = "Recomendación: Dibujo GPU + $rendererLabel" +
                        (if (enableZram) " + ZRAM" else "") +
                        (if (enableHwuiEgl) " + HWUI/EGL" else "") +
                        (if (disableGlass) " + Sin Cristal" else ""),
                    color = Color(0xFF30D158),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.applySmartAssistantProfile(
                        renderer = recommendedRenderer,
                        enableHwuiEgl = enableHwuiEgl,
                        enableZram = enableZram,
                        enableRamPurger = enableRamPurger,
                        disableGlass = disableGlass,
                        enableLowPowerDoze = enableLowPowerDoze
                    )
                    Toast.makeText(context, "Perfil recomendado aplicado", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
            ) {
                Text("Aplicar Recomendación", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Text("Cerrar", color = Color.White)
            }
        }
    )
}
