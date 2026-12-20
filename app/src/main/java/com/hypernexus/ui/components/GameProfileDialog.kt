package com.hypernexus.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.data.GameProfile
import com.hypernexus.domain.GameTargetApp
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.theme.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Perfil por juego. El estado usa claves neutras (sin idioma) y se guarda
 * en DataStore al pulsar Guardar; al abrir, se carga el perfil guardado
 * (si lo hay) en vez de los valores por defecto.
 */
@Composable
fun GameProfileDialog(
    app: GameTargetApp,
    viewModel: HyperNexusViewModel,
    savedProfile: GameProfile? = null,
    onSaved: (GameProfile) -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Estado con claves neutras; remember con clave = paquete para que al
    // cambiar de juego el formulario se reinicie con SU perfil guardado.
    var resolution by remember(app.packageName) { mutableStateOf(savedProfile?.resolution ?: "auto") }
    var hz by remember(app.packageName) { mutableStateOf(if ((savedProfile?.hz ?: 0) == 0) "auto" else "${savedProfile?.hz}") }
    var fps by remember(app.packageName) { mutableStateOf(if ((savedProfile?.fps ?: 0) == 0) "auto" else "${savedProfile?.fps}") }
    var dex2oat by remember(app.packageName) { mutableStateOf(savedProfile?.dex2oat ?: false) }
    var animScale by remember(app.packageName) { mutableStateOf(savedProfile?.animations ?: "auto") }
    var vpnGaming by remember(app.packageName) { mutableStateOf(savedProfile?.vpnGaming ?: false) }
    var dohEnabled by remember(app.packageName) { mutableStateOf(savedProfile?.doh ?: false) }
    var cleanRam by remember(app.packageName) { mutableStateOf(savedProfile?.cleanRam ?: true) }
    var graphicsEngine by remember(app.packageName) { mutableStateOf(savedProfile?.graphicsEngine ?: "default") }
    var gameDriver by remember(app.packageName) { mutableStateOf(savedProfile?.gameDriver ?: "always") }
    var renderScale by remember(app.packageName) { mutableStateOf((savedProfile?.renderScale ?: 100).toString()) }
    var priorityMode by remember(app.packageName) { mutableStateOf(savedProfile?.priorityMode ?: false) }
    var compactBeforePlay by remember(app.packageName) { mutableStateOf(savedProfile?.compactBeforePlay ?: false) }
    var doNotDisturb by remember(app.packageName) { mutableStateOf(savedProfile?.doNotDisturb ?: false) }
    var keepScreenOn by remember(app.packageName) { mutableStateOf(savedProfile?.keepScreenOn ?: false) }
    var lockRotation by remember(app.packageName) { mutableStateOf(savedProfile?.lockRotation ?: false) }
    var applyOnLaunch by remember(app.packageName) { mutableStateOf(savedProfile?.applyOnLaunch ?: true) }
    var showBanInfo by remember { mutableStateOf(false) }

    // Diálogo grande (casi pantalla completa): el AlertDialog era estrecho
    // y cortaba los botones de abajo; así cabe todo cómodo.
    // Blur suave (60) porque el diálogo es grande: menos refracción para
    // no castigar la GPU al renderizar toda la superficie.
    GlassDialog(onDismissRequest = onDismiss, blurBehindRadius = 20.dp) {
        // Cabecera con el logo real del juego (más cálida, estilo de la app)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF007AFF).copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                app.icon?.let { icon ->
                    androidx.compose.foundation.Image(
                        bitmap = icon,
                        contentDescription = app.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    )
                } ?: Text(
                    text = app.appName.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(app.appName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                Text(strings.gameProfileApplyOnLaunch, color = Color(0xFF8E8E93), fontSize = 11.sp, maxLines = 1)
            }
            IOSSwitch(
                checked = applyOnLaunch,
                onCheckedChange = { applyOnLaunch = it }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Rendimiento
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.gameProfilePerformance, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileStepRow(
                    label = strings.gameProfileResolution,
                    options = listOf("auto" to strings.autoOption, "720p" to strings.res720p, "1080p" to strings.res1080p),
                    selectedKey = resolution,
                    onSelected = { resolution = it }
                )
                ProfileStepRow(
                    label = strings.gameProfileHz,
                    options = listOf("auto" to strings.autoOption, "60" to "60 Hz", "90" to "90 Hz", "120" to "120 Hz", "144" to "144 Hz"),
                    selectedKey = hz,
                    onSelected = { hz = it }
                )
                ProfileStepRow(
                    label = strings.gameProfileFpsTarget,
                    options = listOf("auto" to strings.autoOption, "60" to strings.fps60, "90" to strings.fps90, "120" to strings.fps120, "144" to strings.fps144),
                    selectedKey = fps,
                    onSelected = { fps = it }
                )
                ProfileStepRow(
                    label = strings.gameRenderScale,
                    options = listOf(
                        "100" to "100%", "90" to "90%", "80" to "80%",
                        "70" to "70%", "60" to "60%", "50" to "50%"
                    ),
                    selectedKey = renderScale,
                    onSelected = { renderScale = it }
                )
                ProfileToggleRow(
                    label = strings.gameProfileDex2oat,
                    checked = dex2oat,
                    onCheckedChange = { dex2oat = it }
                )
                ProfileStepRow(
                    label = strings.gameProfileAnimations,
                    options = listOf("auto" to strings.autoOption, "0x" to strings.scale0x, "0.5x" to strings.scale05x, "1x" to strings.scale1x),
                    selectedKey = animScale,
                    onSelected = { animScale = it }
                )
            }

            // Red
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.gameProfileNetwork, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow(
                    label = strings.gameProfileVpnGaming,
                    checked = vpnGaming,
                    onCheckedChange = { vpnGaming = it }
                )
                ProfileToggleRow(
                    label = strings.gameProfileDoh,
                    checked = dohEnabled,
                    onCheckedChange = { dohEnabled = it }
                )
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
            }

            // Antes de jugar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.gameProfileBeforePlay, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileToggleRow(
                    label = strings.gameProfileCleanRam,
                    checked = cleanRam,
                    onCheckedChange = { cleanRam = it }
                )
                ProfileToggleRow(
                    label = strings.gamePriority,
                    checked = priorityMode,
                    onCheckedChange = { priorityMode = it }
                )
                ProfileToggleRow(
                    label = strings.gameCompactBefore,
                    checked = compactBeforePlay,
                    onCheckedChange = { compactBeforePlay = it }
                )
                ProfileToggleRow(
                    label = strings.gameDnd,
                    checked = doNotDisturb,
                    onCheckedChange = { doNotDisturb = it }
                )
                ProfileToggleRow(
                    label = strings.gameKeepScreen,
                    checked = keepScreenOn,
                    onCheckedChange = { keepScreenOn = it }
                )
                ProfileToggleRow(
                    label = strings.gameLockRotation,
                    checked = lockRotation,
                    onCheckedChange = { lockRotation = it }
                )
                OutlinedButton(
                    onClick = {
                        viewModel.clearGameCache(app.packageName)
                        Toast.makeText(context, strings.gameCacheCleared, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, Color(0xFF007AFF))
                ) {
                    Text(strings.gameClearCache, color = Color(0xFF007AFF), fontSize = 12.sp)
                }
            }

            // Avanzado
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.gameProfileAdvanced, color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ProfileStepRow(
                    label = strings.gameProfileGraphicsEngine,
                    options = listOf("default" to strings.gfxEngineDefault, "angle" to strings.gfxEngineAngle, "original" to strings.gfxEngineOriginal),
                    selectedKey = graphicsEngine,
                    onSelected = { graphicsEngine = it }
                )
                // El controlador tiene textos largos: en vertical a ancho
                // completo para que no se recorten ("El de" / "Quitar lo").
                ProfileStepRow(
                    label = strings.gameProfileGameDriver,
                    options = listOf(
                        "always" to strings.gameProfileDriverAlways,
                        "original" to strings.gameProfileDriverOriginal,
                        "angle" to strings.gameProfileDriverAngle,
                        "remove" to strings.gameProfileDriverRemove
                    ),
                    selectedKey = gameDriver,
                    onSelected = { gameDriver = it },
                    vertical = true
                )
            }

            // ¿Es baneable?
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0F2B1A))
                    .clickable { showBanInfo = !showBanInfo }
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, null, tint = Color(0xFF30D158), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.gameProfileBanTitle, color = Color(0xFF30D158), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(if (showBanInfo) "−" else "+", color = Color(0xFF30D158), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Text(strings.gameProfileBanText, color = Color(0xFFB0B0B5), fontSize = 11.sp)
                Text(
                    strings.gameProfileBanWhy,
                    color = Color(0xFF007AFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (showBanInfo) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(strings.gameProfileBanDialogText, color = Color(0xFFB0B0B5), fontSize = 11.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { viewModel.restoreGameSession() },
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0xFF007AFF))
        ) {
            Text(strings.gameSessionRestore, color = Color(0xFF007AFF), fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        fun buildProfile() = GameProfile(
            resolution = resolution,
            hz = if (hz == "auto") 0 else hz.toIntOrNull() ?: 0,
            fps = if (fps == "auto") 0 else fps.toIntOrNull() ?: 0,
            dex2oat = dex2oat,
            animations = animScale,
            vpnGaming = vpnGaming,
            doh = dohEnabled,
            cleanRam = cleanRam,
            graphicsEngine = graphicsEngine,
            gameDriver = gameDriver,
            renderScale = renderScale.toIntOrNull() ?: 100,
            priorityMode = priorityMode,
            compactBeforePlay = compactBeforePlay,
            doNotDisturb = doNotDisturb,
            keepScreenOn = keepScreenOn,
            lockRotation = lockRotation,
            applyOnLaunch = applyOnLaunch
        )
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val profile = buildProfile()
                onSaved(profile)
                viewModel.applyGameProfile(context, app.packageName, profile)
                val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (launch != null) {
                    launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(launch)
                        onDismiss()
                    } catch (_: Throwable) {
                        Toast.makeText(context, strings.gameOpenFailed.format(app.appName), Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(context, strings.gameOpenFailed.format(app.appName), Toast.LENGTH_LONG).show()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
        ) {
            Text(strings.gameSaveAndOpen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = onShare,
                border = BorderStroke(1.dp, Color(0xFFFFD60A))
            ) {
                Text(strings.gameProfileShare, color = Color(0xFFFFD60A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                modifier = Modifier.weight(1f),
                onClick = {
                    val profile = buildProfile()
                    viewModel.applyGameProfile(context, app.packageName, profile)
                    Toast.makeText(context, strings.gameProfileSaved.format(app.appName), Toast.LENGTH_SHORT).show()
                    onSaved(profile)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
            ) {
                Text(strings.gameProfileSave, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.gameProfileClose, color = Color(0xFF8E8E93))
        }
    }
}

@Composable
private fun ProfileStepRow(
    label: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelected: (String) -> Unit,
    vertical: Boolean = false
) {
    GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (vertical) {
                // Opciones a ancho completo, una por fila (textos largos).
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (key, display) ->
                        val selected = key == selectedKey
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF007AFF) else Color(0xFF2C2C2E))
                                .clickable { onSelected(key) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(display, color = Color.White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (key, display) ->
                        val selected = key == selectedKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF007AFF) else Color(0xFF2C2C2E))
                                .clickable { onSelected(key) }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(display, color = Color.White, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 2)
                        }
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
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
            IOSSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
