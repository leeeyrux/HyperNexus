package com.hypernexus.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hypernexus.domain.AppFilterManager
import com.hypernexus.domain.GameTargetApp
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.CyberGlowEntranceWrapper
import com.hypernexus.ui.components.GlassCard
import com.hypernexus.ui.components.IOSSwitch
import com.hypernexus.ui.components.IOSSwitchTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExperimentalScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val appFilterManager = remember {
        AppFilterManager(context, viewModel.privilegedActions.bridge)
    }

    var rawAppList by remember { mutableStateOf<List<GameTargetApp>>(emptyList()) }
    val memoizedAppList by remember { derivedStateOf { rawAppList } }

    var selectedApp by remember { mutableStateOf<GameTargetApp?>(null) }
    var isCompiling by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    // Preferencias persistentes (sobreviven a cambiar de pantalla o cerrar la app)
    val uiState by viewModel.uiState.collectAsState()
    val zramGamerActive = uiState.zramGamer
    val glassEffectEnabled = uiState.glassEffectEnabled
    val gameFps = uiState.gameFpsTarget
    val downscale80 = uiState.gameDownscale

    // ============================================================
    // UNIVERSAL SYNC LIFECYCLE ENGINE - Real-time external state sync
    // ============================================================
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncExperimentalState()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        rawAppList = appFilterManager.getInstalledUserApplications()
    }

    // Selección del juego: espera a que DataStore emita el paquete guardado
    LaunchedEffect(rawAppList, uiState.gameTargetPackage) {
        if (rawAppList.isNotEmpty() && selectedApp == null) {
            val savedPkg = uiState.gameTargetPackage
            selectedApp = rawAppList.firstOrNull { it.packageName == savedPkg }
                ?: rawAppList.firstOrNull { it.isGame }
                ?: rawAppList.first()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "exp_header", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 0, itemKey = "exp_header") {
                Column {
                    Text("Juegos & ZRAM", style = MaterialTheme.typography.headlineLarge, color = Color(0xFFFF9500), fontWeight = FontWeight.Bold)
                    Text("Compilación optimizada y ZRAM v2.0.0", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                }
            }
        }

        item(key = "exp_app_picker", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 1, itemKey = "exp_app_picker") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Text("Selecciona una App o Juego (${memoizedAppList.size} detectados)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2C2C2E))
                                .clickable { expanded = !expanded }
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    selectedApp?.icon?.let { bmp ->
                                        Spacer(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .drawWithCache {
                                                    val dst = IntSize(size.width.toInt(), size.height.toInt())
                                                    onDrawBehind {
                                                        drawImage(image = bmp, dstSize = dst)
                                                    }
                                                }
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = selectedApp?.appName ?: "Cargando aplicaciones...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(Icons.Default.ArrowDropDown, null, tint = Color.White)
                            }
                        }

                        if (expanded && memoizedAppList.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(
                                    items = memoizedAppList,
                                    key = { it.packageName },
                                    contentType = { "premium_node" }
                                ) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selectedApp?.packageName == app.packageName) Color(0xFF007AFF).copy(alpha = 0.2f) else Color.Transparent)
                                            .clickable {
                                                selectedApp = app
                                                viewModel.selectGameTarget(app.packageName)
                                                expanded = false
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (app.icon != null) {
                                            val bmp = app.icon
                                            Spacer(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .drawWithCache {
                                                        val dst = IntSize(size.width.toInt(), size.height.toInt())
                                                        onDrawBehind {
                                                            drawImage(image = bmp, dstSize = dst)
                                                        }
                                                    }
                                            )
                                        } else {
                                            Text(if (app.isGame) "🎮" else "📱", fontSize = 18.sp)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (app.isGame) Color(0xFF30D158) else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // COMPILACIÓN OPTIMIZADA (PGO) - 8 HILOS
        item(key = "exp_dex2oat_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 2, itemKey = "exp_dex2oat_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, null, tint = Color(0xFF30D158), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Compilación Optimizada (PGO)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Usa 8 hilos y crea versión optimizada del juego para que no vaya a tirones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF8E8E93)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                selectedApp?.let { app ->
                                    scope.launch(Dispatchers.IO) {
                                        isCompiling = true
                                        val cmd = "setprop dalvik.vm.dex2oat-threads 8; setprop dalvik.vm.dex2oat-cpu-set 0,1,2,3,4,5,6,7; cmd package compile -m speed-profile -f ${app.packageName}"
                                        viewModel.privilegedActions.bridge.executeShellCommand(cmd)
                                        withContext(Dispatchers.Main) {
                                            isCompiling = false
                                            Toast.makeText(context, "Optimizado: ${app.appName}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)),
                            enabled = !isCompiling && selectedApp != null
                        ) {
                            if (isCompiling) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Optimizando...")
                            } else {
                                Text("Optimizar " + (selectedApp?.appName ?: "Juego"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // GAME MANAGER API TUNER
        item(key = "exp_game_api_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 3, itemKey = "exp_game_api_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Gamepad, null, tint = Color(0xFFFF9500), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Ajustes de Juego (Game API)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("FPS objetivo y resolución para el juego elegido.", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("FPS Objetivo:", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        val fpsOptions = listOf(60, 90, 120, 144)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            fpsOptions.forEach { fps ->
                                Button(
                                    onClick = { viewModel.setGameFpsTarget(fps) },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (gameFps == fps) Color(0xFFFF9500) else Color(0xFF2C2C2E)
                                    )
                                ) {
                                    Text("$fps", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Opción persistente: bajar resolución al 80% para menos lag
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reducir resolución al 80%", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                Text(
                                    "Se ve un poco menos nítido, pero corre más fluido.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                            IOSSwitch(
                                checked = downscale80,
                                onCheckedChange = { viewModel.setGameDownscale(it) }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                selectedApp?.let { app ->
                                    scope.launch {
                                        val downscale = if (downscale80) 0.8f else 1.0f
                                        viewModel.privilegedActions.applyGameMode(app.packageName, gameFps, downscale)
                                        Toast.makeText(context, "Ajustes aplicados a ${app.appName}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9500)),
                            enabled = selectedApp != null
                        ) {
                            Text("Aplicar a " + (selectedApp?.appName ?: "App"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ZRAM GAMER
        item(key = "exp_zram_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 4, itemKey = "exp_zram_card") {
                IOSSwitchTile(
                    title = "ZRAM para Juegos",
                    subtitle = "Mantiene texturas en RAM, pasa apps en segundo plano a swap. Menos tirones.",
                    checked = zramGamerActive,
                    onCheckedChange = { active ->
                        viewModel.toggleZramGamer(active)
                        Toast.makeText(
                            context,
                            if (active) "ZRAM Activada (texturas en RAM)" else "ZRAM Restablecida",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }

        // HIBERNAR APPS (AHORRO PROFUNDO)
        item(key = "exp_hibernate_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 5, itemKey = "exp_hibernate_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Hibernar App (Ahorro Profundo)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Duerme la app elegida arriba para que no gaste batería ni RAM en segundo plano.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF8E8E93)
                        )
                        Button(
                            onClick = {
                                val pkg = selectedApp?.packageName ?: ""
                                if (pkg.isNotBlank()) {
                                    scope.launch(Dispatchers.IO) {
                                        viewModel.privilegedActions.bridge.executeScript(
                                            listOf(
                                                "am set-inactive $pkg true",
                                                "am force-stop $pkg"
                                            )
                                        )
                                    }
                                    Toast.makeText(context, "${selectedApp?.appName ?: pkg} hibernada", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Selecciona una app arriba primero", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                        ) {
                            Text("Hibernar ${selectedApp?.appName ?: "App"}", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }
}