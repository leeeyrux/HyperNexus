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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.hypernexus.ui.theme.LocalAppStrings

@Composable
fun SmartAssistantDialog(
    viewModel: HyperNexusViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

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

    val simpleExplanation = when (recommendedRenderer) {
        "vulkan" -> "En simple: usa el motor moderno de tu teléfono para que los juegos pesados den más FPS."
        "vulkan_lite" -> "En simple: reduce el consumo gráfico para que la batería dure más sin perder fluidez."
        else -> "En simple: hace que las animaciones, menús y juegos vayan más fluidos sin forzar tu equipo."
    }

    val previewItems = buildList {
        add("• Dibujo en GPU (más fluidez visual)")
        add(
            when (recommendedRenderer) {
                "vulkan" -> "• Motor Vulkan (Alto Desempeño)"
                "vulkan_lite" -> "• Motor Vulkan Lite (Ahorro Batería)"
                else -> "• Motor OpenGL estable (SkiaGL)"
            }
        )
        if (enableHwuiEgl) add("• Optimización de cuadros y sin VSync")
        if (enableZram) add("• ZRAM para Juegos (más memoria libre)")
        if (enableRamPurger) add("• Limpieza automática si RAM < 15%")
        if (disableGlass) add("• Desactivar efecto cristal para ganar FPS")
        if (enableLowPowerDoze) add("• Ahorro profundo en reposo (Doze)")
    }

    // Blur suave (60) porque el diálogo es grande: menos refracción para
    // no castigar la GPU al renderizar toda la superficie.
    // heightFraction null: el diálogo ocupa solo lo que necesita (wrap
    // content) y queda centrado, sin el espacio vacío de antes.
    GlassDialog(onDismissRequest = onDismiss, heightFraction = null, blurBehindRadius = 20.dp) {
        Icon(
            Icons.Default.AutoAwesome,
            null,
            tint = Color(0xFF00E5FF),
            modifier = Modifier.size(32.dp).align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            strings.assistantTitle,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(modifier = Modifier.height(16.dp))
        // Sin weight(1f): la columna se ajusta a su contenido en vez de
        // estirarse a todo el alto del diálogo (eso dejaba el espacio
        // vacío). Sigue siendo desplazable si hace falta.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Detectado: ${totalRamGb}GB RAM • Android ${Build.VERSION.RELEASE} • Vulkan: ${if (supportsVulkan) "Sí" else "No"}",
                color = Color(0xFF00E5FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(strings.assistantGoalQ, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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

            Text(strings.assistantProblemQ, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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

            Text(
                text = simpleExplanation,
                color = Color(0xFF00E5FF),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Text("Se va a activar:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            previewItems.forEach { item ->
                Text(item, color = Color(0xFF30D158), fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.applySmartAssistantProfile(
                    renderer = recommendedRenderer,
                    enableHwuiEgl = enableHwuiEgl,
                    enableZram = enableZram,
                    enableRamPurger = enableRamPurger,
                    disableGlass = disableGlass,
                    enableLowPowerDoze = enableLowPowerDoze
                )
                Toast.makeText(context, strings.assistantAppliedMsg, Toast.LENGTH_LONG).show()
                onDismiss()
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
        ) {
            Text(strings.assistantApplyBtn, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        ) {
            Text(strings.assistantCloseBtn, color = Color.White)
        }
    }
}

