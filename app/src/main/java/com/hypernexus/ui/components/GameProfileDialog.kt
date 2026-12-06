package com.hypernexus.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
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
import com.hypernexus.domain.GameTargetApp
import com.hypernexus.ui.HyperNexusViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun GameProfileDialog(
    app: GameTargetApp,
    viewModel: HyperNexusViewModel,
    onSaved: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isCodm = app.packageName.contains("callofduty", ignoreCase = true)
    var applyOnLaunch by remember { mutableStateOf(true) }
    var resolution by remember { mutableStateOf(if (isCodm) "720p" else "1080p") }
    var refreshHz by remember { mutableStateOf(if (isCodm) 120 else 60) }
    var targetFps by remember { mutableStateOf(120) }
    var dex2oat by remember { mutableStateOf(isCodm) }
    var animScale by remember { mutableStateOf(0f) }
    var vpnGaming by remember { mutableStateOf(isCodm) }
    var dohEnabled by remember { mutableStateOf(false) }
    var cleanRamOnLaunch by remember { mutableStateOf(true) }
    var graphicsEngine by remember { mutableStateOf("El de siempre") }
    var gameDriver by remember { mutableStateOf("El de siempre (recomendado)") }
    var showBanWhyDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141416),
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(app.appName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                    Text("Aplicar al abrir el juego", color = Color(0xFF8E8E93), fontSize = 11.sp)
                }
                Switch(
                    checked = applyOnLaunch,
                    onCheckedChange = { applyOnLaunch = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF30D158))
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("RENDIMIENTO", color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileStepRow("Resolución", listOf("720p", "1080p"), resolution) { resolution = it }
                ProfileStepRow("Hz de pantalla", listOf("60 Hz", "120 Hz"), "${refreshHz} Hz") {
                    refreshHz = if (it.startsWith("120")) 120 else 60
                }
                ProfileStepRow("FPS objetivo", listOf("60", "90", "120", "144"), targetFps.toString()) {
                    targetFps = it.toIntOrNull() ?: 120
                }
                ProfileToggleRow("Compilación optimizada (DEX2OAT)", dex2oat) { dex2oat = it }
                ProfileStepRow("Animaciones", listOf("0x", "0.5x"), if (animScale == 0f) "0x" else "0.5x") {
                    animScale = if (it == "0x") 0f else 0.5f
                }

                Text("RED", color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow("VPN Gaming", vpnGaming) { vpnGaming = it }
                ProfileToggleRow("DoH anti-lentitud", dohEnabled) { dohEnabled = it }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) { viewModel.privilegedActions.optimizePing() }
                        Toast.makeText(context, "Ping optimizado", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFF007AFF))
                ) {
                    Text("Optimizar Ping", color = Color(0xFF007AFF), fontSize = 12.sp)
                }

                Text("ANTES DE JUGAR", color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow("Limpiar RAM al abrir", cleanRamOnLaunch) { cleanRamOnLaunch = it }

                Text("AVANZADO", color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileStepRow("Motor de gráficos", listOf("El de siempre", "ANGLE", "El original"), graphicsEngine) { graphicsEngine = it }
                ProfileStepRow("Controlador del juego", listOf("El de siempre (recomendado)", "El original del teléfono", "ANGLE", "Quitar lo personalizado"), gameDriver) { gameDriver = it }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            viewModel.privilegedActions.bridge.executeScript(
                                listOf(
                                    "cmd game mode standard ${app.packageName}",
                                    "cmd game downscale 1.0 ${app.packageName}"
                                )
                            )
                        }
                        Toast.makeText(context, "Juego devuelto a como estaba", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.7f))
                ) {
                    Text("Volver a como estaba", color = Color(0xFFFF453A), fontSize = 12.sp)
                }

                // Tarjeta ¿Es baneable?
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1C1C1E))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Shield, null, tint = Color(0xFF30D158), modifier = Modifier.size(18.dp))
                            Text("¿Es baneable?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Text(
                            "No. HyperNexus no toca tu juego, solo cambia ajustes de tu teléfono.",
                            color = Color(0xFFB0B0B5),
                            fontSize = 11.sp
                        )
                        Text(
                            "Ver por qué",
                            color = Color(0xFF007AFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { showBanWhyDialog = true }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onShare,
                    border = BorderStroke(1.dp, Color(0xFFFFD60A))
                ) {
                    Text("Compartir", color = Color(0xFFFFD60A), fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        val downscale = if (resolution == "720p") 0.8f else 1.0f
                        scope.launch(Dispatchers.IO) {
                            viewModel.privilegedActions.applyGameMode(app.packageName, targetFps, downscale)
                            if (dex2oat) viewModel.privilegedActions.compileAppSpeed(app.packageName)
                            if (cleanRamOnLaunch) viewModel.privilegedActions.clearSmartCache()
                        }
                        onSaved()
                        Toast.makeText(context, "Perfil guardado para ${app.appName}", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                ) {
                    Text("Guardar perfil", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = Color(0xFF8E8E93))
            }
        }
    )

    if (showBanWhyDialog) {
        AlertDialog(
            onDismissRequest = { showBanWhyDialog = false },
            containerColor = Color(0xFF141416),
            title = { Text("¿Por qué no es baneable?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Los baneos son por trampas dentro del juego, como aimbots o archivos modificados. HyperNexus no entra al juego, no lee sus archivos y no te da ventaja dentro de la partida. Solo deja tu teléfono listo: resolución, Hz, RAM, internet.",
                    color = Color(0xFFB0B0B5),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showBanWhyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                ) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
private fun ProfileStepRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Color(0xFFB0B0B5), fontSize = 11.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { opt ->
                val isSel = selected == opt
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) Color(0xFF30D158) else Color(0xFF2C2C2E))
                        .clickable { onSelect(opt) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(opt, color = Color.White, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ProfileToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFB0B0B5), fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF30D158))
        )
    }
}
