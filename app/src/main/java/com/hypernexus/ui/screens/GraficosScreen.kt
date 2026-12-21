package com.hypernexus.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hypernexus.services.RedMagicOverlayService
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.SessionCyberGlowEntranceWrapper
import com.hypernexus.ui.components.GlassCard
import com.hypernexus.ui.components.IOSSwitchTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GraficosScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val glassEffectEnabled = uiState.glassEffectEnabled
    var showSwitchInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    // ============================================================
    // UNIVERSAL SYNC LIFECYCLE ENGINE - Real-time external state sync
    // ============================================================
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncGraphicsState()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val renderers = listOf(
        "vulkan_booster" to "Vulkan Booster (Juegos Pesados)",
        "vulkan" to "Vulkan (Rendimiento)",
        "vulkan_lite" to "Vulkan Lite (Ahorro Batería)",
        "opengl" to "OpenGL (SkiaGL)",
        "opengl_lite" to "OpenGL Lite (Estable)",
        "default" to "Por Defecto (Sistema)"
    )

    val compositions = listOf("CPU", "GPU", "Dynamic", "Default")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "graf_top_spacer") { Spacer(modifier = Modifier.statusBarsPadding().height(64.dp)) }
        item(key = "graf_header", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 0, itemKey = "graf_header") {
                Column {
                    Text(strings.gfxScreenTitle, style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(strings.gfxScreenSubtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                }
            }
        }

        item(key = "graf_hud_switch", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 1, itemKey = "graf_hud_switch") {
                IOSSwitchTile(
                    title = "HUD en Juego (FPS, Ping, Temp...)",
                    subtitle = "Flotante. Tap: solo FPS / barra completa [Hora, FPS, Ping, Temp, Batería]",
                    description = strings.descGfxHud,
                    effect = strings.effectGfxHud,
                    checked = uiState.fpsOverlayActive,
                    onCheckedChange = { enabled ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                            context.startActivity(intent)
                        } else {
                            viewModel.setFpsOverlay(enabled)
                            val intent = Intent(context, RedMagicOverlayService::class.java)
                            if (enabled) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                                else context.startService(intent)
                            } else {
                                context.stopService(intent)
                            }
                        }
                    },
                    onInfoTap = { showSwitchInfo = Pair("HUD en Juego", strings.descGfxHud + "\n\n" + strings.effectGfxHud) }
                )
            }
        }

        item(key = "graf_renderer_card", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 2, itemKey = "graf_renderer_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.gfxRendererTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(uiState.graphicsRenderer ?: "Ninguno", color = Color(0xFF007AFF), fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        renderers.forEach { (key, label) ->
                            val isSelected = uiState.graphicsRenderer == key
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) Color(0xFF007AFF).copy(alpha = 0.15f) else Color(0xFF1C1C1E))
                                    .clickable {
                                        viewModel.setGraphicsRenderer(key)
                                        Toast.makeText(context, strings.gfxEngineToast.format(key), Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { viewModel.setGraphicsRenderer(key) },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF007AFF))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) Color.White else Color(0xFF8E8E93),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "graf_composition_card", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 3, itemKey = "graf_composition_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.gfxCompositionTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(uiState.compositionType ?: "Ninguna", color = Color(0xFF007AFF), fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            compositions.forEach { comp ->
                                val isSelected = uiState.compositionType.equals(comp, ignoreCase = true)
                                Button(
                                    onClick = {
                                        viewModel.setCompositionType(comp)
                                        Toast.makeText(context, strings.gfxModeToast.format(comp), Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color(0xFF007AFF) else Color(0xFF2C2C2E)
                                    )
                                ) {
                                    Text(comp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "graf_fluid_graphics", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 4, itemKey = "graf_fluid_graphics") {
                IOSSwitchTile(
                    title = "Gráficos Fluidos",
                    subtitle = "Mejor sincronización, menos tirones",
                    description = strings.descGfxFluid,
                    effect = strings.effectGfxFluid,
                    checked = uiState.fluidGraphics,
                    onCheckedChange = { viewModel.toggleFluidGraphics(it) },
                    onInfoTap = { showSwitchInfo = Pair("Gráficos Fluidos", strings.descGfxFluid + "\n\n" + strings.effectGfxFluid) }
                )
            }
        }

        item(key = "graf_sf_accel", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 5, itemKey = "graf_sf_accel") {
                IOSSwitchTile(
                    title = "Aceleración Hardware (SF)",
                    subtitle = "La GPU compone la pantalla, más rápido",
                    description = strings.descGfxSfAccel,
                    effect = strings.effectGfxSfAccel,
                    checked = uiState.sfHardwareAccel,
                    onCheckedChange = { viewModel.toggleSfHardwareAccel(it) },
                    onInfoTap = { showSwitchInfo = Pair("Aceleración Hardware (SF)", strings.descGfxSfAccel + "\n\n" + strings.effectGfxSfAccel) }
                )
            }
        }

        item(key = "graf_pacing", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 6, itemKey = "graf_pacing") {
                IOSSwitchTile(
                    title = "Cadencia de Frames (GPU)",
                    subtitle = "Sincroniza frames para suavidad",
                    description = strings.descGfxPacing,
                    effect = strings.effectGfxPacing,
                    checked = uiState.gpuPacingControl,
                    onCheckedChange = { viewModel.toggleGpuPacing(it) },
                    onInfoTap = { showSwitchInfo = Pair("Cadencia de Frames (GPU)", strings.descGfxPacing + "\n\n" + strings.effectGfxPacing) }
                )
            }
        }

        item(key = "graf_thermal", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 7, itemKey = "graf_thermal") {
                IOSSwitchTile(
                    title = "Límite Térmico (Juegos)",
                    subtitle = "Evita que el móvil baje rendimiento por calor",
                    description = strings.descGfxThermal,
                    effect = strings.effectGfxThermal,
                    checked = uiState.thermalController,
                    onCheckedChange = { viewModel.toggleThermalController(it) },
                    onInfoTap = { showSwitchInfo = Pair("Límite Térmico (Juegos)", strings.descGfxThermal + "\n\n" + strings.effectGfxThermal) }
                )
            }
        }

        item(key = "graf_touch", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 8, itemKey = "graf_touch") {
                IOSSwitchTile(
                    title = "Táctil Optimizado",
                    subtitle = "Más respuesta al deslizar y tocar",
                    description = strings.descGfxTouch,
                    effect = strings.effectGfxTouch,
                    checked = uiState.touchscreenOptimized,
                    onCheckedChange = { viewModel.toggleTouchscreenOptimized(it) },
                    onInfoTap = { showSwitchInfo = Pair("Táctil Optimizado", strings.descGfxTouch + "\n\n" + strings.effectGfxTouch) }
                )
            }
        }

        item(key = "graf_booster_skia", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 9, itemKey = "graf_booster_skia") {
                IOSSwitchTile(
                    title = "Refuerzo OpenGL (SkiaGL)",
                    subtitle = "Acelera gráficos 2D/3D del sistema",
                    description = strings.descGfxBoosterSkia,
                    effect = strings.effectGfxBoosterSkia,
                    checked = uiState.boosterSkiaGl,
                    onCheckedChange = { viewModel.toggleBoosterSkiaGl(it) },
                    onInfoTap = { showSwitchInfo = Pair("Refuerzo OpenGL (SkiaGL)", strings.descGfxBoosterSkia + "\n\n" + strings.effectGfxBoosterSkia) }
                )
            }
        }

        item(key = "graf_booster_vk", contentType = "premium_card_node") {
            SessionCyberGlowEntranceWrapper(index = 10, itemKey = "graf_booster_vk") {
                IOSSwitchTile(
                    title = "Refuerzo Vulkan",
                    subtitle = "Más caché para Vulkan",
                    description = strings.descGfxBoosterVk,
                    effect = strings.effectGfxBoosterVk,
                    checked = uiState.boosterVulkan,
                    onCheckedChange = { viewModel.toggleBoosterVulkan(it) },
                    onInfoTap = { showSwitchInfo = Pair("Refuerzo Vulkan", strings.descGfxBoosterVk + "\n\n" + strings.effectGfxBoosterVk) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }

    if (showSwitchInfo != null) {
        val (infoTitle, infoText) = showSwitchInfo!!
        AlertDialog(
            onDismissRequest = { showSwitchInfo = null },
            containerColor = Color(0xFF141416),
            title = { Text(infoTitle, color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.width(260.dp)) {
                    Text(infoText, color = Color(0xFFB0B0B5), fontSize = 12.sp, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(strings.headerSearch, color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwitchInfo = null }) {
                    Text(strings.cancelBtn, color = Color(0xFF007AFF))
                }
            }
        )
    }
}
