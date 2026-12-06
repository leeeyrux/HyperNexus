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
import androidx.compose.ui.text.style.TextAlign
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
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current

    val isCodm = app.packageName.contains("callofduty", ignoreCase = true)
    var applyOnLaunch by remember { mutableStateOf(true) }
    
    // Point 5: Add "Auto" as default option for Resolution, Hz, FPS
    var resolution by remember { mutableStateOf(strings.autoOption) }
    var refreshHz by remember { mutableStateOf(strings.autoOption) }
    var targetFps by remember { mutableStateOf(strings.autoOption) }
    var dex2oat by remember { mutableStateOf(isCodm) }
    var animScale by remember { mutableStateOf(strings.scale0x) }
    var vpnGaming by remember { mutableStateOf(isCodm) }
    var dohEnabled by remember { mutableStateOf(false) }
    var cleanRamOnLaunch by remember { mutableStateOf(true) }
    
    // Point 7: Renamed "Motor de gráficos" to "Gráficos"
    var graphicsEngine by remember { mutableStateOf(strings.gfxEngineDefault) }
    var gameDriver by remember { mutableStateOf(strings.gameProfileDriverAlways) }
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
                    Text(strings.gameProfileApplyOnLaunch, color = Color(0xFF8E8E93), fontSize = 11.sp)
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
                Text(strings.gameProfilePerformance, color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                
                // Point 5: Resolution with "Auto" option
                ProfileStepRow(
                    strings.gameProfileResolution, 
                    listOf(strings.autoOption, strings.res720p, strings.res1080p), 
                    resolution
                ) { resolution = it }
                
                // Point 5: Hz with "Auto" option
                ProfileStepRow(
                    strings.gameProfileHz, 
                    listOf(strings.autoOption, "60 Hz", "90 Hz", "120 Hz", "144 Hz"), 
                    if (refreshHz == strings.autoOption) strings.autoOption else "${refreshHz} Hz"
                ) { 
                    refreshHz = if (it == strings.autoOption) strings.autoOption else it.replace(" Hz", "").toIntOrNull()?.toString() ?: strings.autoOption
                }
                
                // Point 5: FPS with "Auto" option
                ProfileStepRow(
                    strings.gameProfileFpsTarget, 
                    listOf(strings.autoOption, strings.fps60, strings.fps90, strings.fps120, strings.fps144), 
                    targetFps
                ) { 
                    targetFps = it 
                }
                
                ProfileToggleRow(strings.gameProfileDex2oat, dex2oat) { dex2oat = it }
                
                // Animations with "Auto" option
                ProfileStepRow(
                    strings.gameProfileAnimations, 
                    listOf(strings.autoOption, strings.scale0x, strings.scale05x, strings.scale1x), 
                    if (animScale == strings.autoOption) strings.autoOption else animScale
                ) { 
                    animScale = it 
                }

                Text(strings.gameProfileNetwork, color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow(strings.gameProfileVpnGaming, vpnGaming) { vpnGaming = it }
                ProfileToggleRow(strings.gameProfileDoh, dohEnabled) { dohEnabled = it }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) { viewModel.privilegedActions.optimizePing() }
                        Toast.makeText(context, strings.expPingOptimized, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFF007AFF))
                ) {
                    Text(strings.gameProfileOptimizePing, color = Color(0xFF007AFF), fontSize = 12.sp)
                }

                Text(strings.gameProfileBeforePlay, color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow(strings.gameProfileCleanRam, cleanRamOnLaunch) { cleanRamOnLaunch = it }

                Text(strings.gameProfileAdvanced, color = Color(0xFF007AFF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                
                // Point 7: Renamed "Motor de gráficos" to "Gráficos"
                ProfileStepRow(
                    strings.gameProfileGraphicsEngine, 
                    listOf(strings.gfxEngineDefault, strings.gfxEngineAngle, strings.gfxEngineOriginal), 
                    graphicsEngine
                ) { graphicsEngine = it }
                
                // Point 6: Fixed text cut off - use shorter labels that fit better
                ProfileStepRow(
                    strings.gameProfileGameDriver, 
                    listOf(
                        strings.gameProfileDriverAlways, 
                        strings.gameProfileDriverOriginal, 
                        strings.gameProfileDriverAngle, 
                        strings.gameProfileDriverRemove
                    ), 
                    gameDriver
                ) { gameDriver = it }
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
                        Toast.makeText(context, strings.gameProfileResetGame, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.7f))
                ) {
                    Text(strings.gameProfileResetGame, color = Color(0xFFFF453A), fontSize = 12.sp)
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
                            Text(strings.gameProfileBanTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Text(
                            strings.gameProfileBanText,
                            color = Color(0xFFB0B0B5),
                            fontSize = 11.sp
                        )
                        Text(
                            strings.gameProfileBanWhy,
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
                    Text(strings.gameProfileShare, color = Color(0xFFFFD60A), fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        // Handle Auto options for resolution, Hz, FPS
                        val downscale = when (resolution) {
                            strings.res720p -> 0.8f
                            strings.res1080p -> 1.0f
                            else -> 1.0f // Auto = 1.0f (native)
                        }
                        val fps = when (targetFps) {
                            strings.fps60 -> 60
                            strings.fps90 -> 90
                            strings.fps120 -> 120
                            strings.fps144 -> 144
                            else -> 120 // Auto = 120
                        }
                        val hz = when (refreshHz) {
                            "60 Hz" -> 60
                            "90 Hz" -> 90
                            "120 Hz" -> 120
                            "144 Hz" -> 144
                            else -> 0 // Auto = 0 (system default)
                        }
                        
                        scope.launch(Dispatchers.IO) {
                            viewModel.privilegedActions.applyGameMode(app.packageName, fps, downscale)
                            if (dex2oat) viewModel.privilegedActions.compileAppSpeed(app.packageName)
                            if (cleanRamOnLaunch) viewModel.privilegedActions.clearSmartCache()
                            if (hz != 0) viewModel.setRefreshRate(context, hz)
                        }
                        onSaved()
                        Toast.makeText(context, strings.gameProfileSaved.format(app.appName), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                ) {
                    Text(strings.gameProfileSave, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.gameProfileClose, color = Color(0xFF8E8E93))
            }
        }
    )

    if (showBanWhyDialog) {
        AlertDialog(
            onDismissRequest = { showBanWhyDialog = false },
            containerColor = Color(0xFF141416),
            title = { Text(strings.gameProfileBanDialogTitle, color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    strings.gameProfileBanDialogText,
                    color = Color(0xFFB0B0B5),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showBanWhyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                ) {
                    Text(strings.gameProfileBanDialogOk)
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
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current
    val glassEffectEnabled = com.hypernexus.ui.components.LocalGlassEffectEnabled.current
    
    GlassCard(glassEnabled = glassEffectEnabled) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = Color(0xFFB0B0B5), fontSize = 11.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { opt ->
                    val isSel = selected == opt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) Color(0xFF30D158) else Color(0xFF2C2C2E))
                            .clickable { onSelect(opt) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(opt, color = Color.White, fontSize = 11.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal, maxLines = 2, textAlign = TextAlign.Center)
                    }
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
    val glassEffectEnabled = com.hypernexus.ui.components.LocalGlassEffectEnabled.current
    
    GlassCard(glassEnabled = glassEffectEnabled) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
}
