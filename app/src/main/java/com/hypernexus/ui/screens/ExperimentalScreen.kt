package com.hypernexus.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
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
import com.hypernexus.domain.AppFilterManager
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExperimentalScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val appFilterManager = remember { AppFilterManager(context, viewModel.privilegedActions.bridge) }

    var allInstalledApps by remember { mutableStateOf<List<GameTargetApp>>(emptyList()) }
    var gameList by remember { mutableStateOf<List<GameTargetApp>>(emptyList()) }
    var optimizedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hibernatedApps by remember { mutableStateOf<List<GameTargetApp>>(emptyList()) }

    var selectedGameForProfile by remember { mutableStateOf<GameTargetApp?>(null) }
    var showAddGamePicker by remember { mutableStateOf(false) }
    var showHibernatePicker by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val knownGameKeywords = remember {
        listOf("game", "freefire", "callofduty", "pubg", "mobilelegends", "genshin", "roblox", "minecraft", "brawl", "clash", "fifa", "eafc", "newspike", "cod", "asphalt")
    }

    fun refreshGames() {
        scope.launch {
            val apps = withContext(Dispatchers.IO) { appFilterManager.getInstalledUserApplications() }
            allInstalledApps = apps
            gameList = apps.filter { app ->
                knownGameKeywords.any { kw ->
                    app.packageName.contains(kw, ignoreCase = true) || app.appName.contains(kw, ignoreCase = true)
                }
            }.ifEmpty { apps.take(10) }
        }
    }

    LaunchedEffect(Unit) { refreshGames() }

    val glassEffectEnabled = uiState.glassEffectEnabled

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "exp_header", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 0, itemKey = "exp_header") {
                Column {
                    Text("Configura tu juego", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Toca un juego para ver sus opciones v2.0.0", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                }
            }
        }

        item(key = "exp_game_actions", contentType = "premium_node") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        refreshGames()
                        Toast.makeText(context, "Lista de juegos actualizada", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF2C2C2E))
                ) {
                    Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Actualizar juegos", color = Color.White, fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showAddGamePicker = true },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF30D158).copy(alpha = 0.7f))
                ) {
                    Text("+ Añadir juego", color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        items(gameList, key = { "game_${it.packageName}" }) { game ->
            val isOpt = optimizedPackages.contains(game.packageName)
            GlassCard(glassEnabled = glassEffectEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedGameForProfile = game },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = game.appName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        Column {
                            Text(game.appName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                            Text(game.packageName, color = Color(0xFF8E8E93), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isOpt) "Optimizado" else "Sin configurar",
                            color = if (isOpt) Color(0xFF30D158) else Color(0xFF8E8E93),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF8E8E93))
                    }
                }
            }
        }

        // ZRAM GAMER (sin tocar)
        item(key = "exp_zram_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 4, itemKey = "exp_zram_card") {
                IOSSwitchTile(
                    title = "ZRAM para Juegos",
                    subtitle = "Mantiene texturas en RAM, pasa apps en segundo plano a swap. Menos tirones.",
                    checked = uiState.zramGamer,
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

        // HIBERNAR APPS (sección propia debajo de ZRAM)
        item(key = "exp_hibernate_card", contentType = "premium_node") {
            CyberGlowEntranceWrapper(index = 5, itemKey = "exp_hibernate_card") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hibernar apps", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${hibernatedApps.size} dormidas", color = Color(0xFF8E8E93), fontSize = 11.sp)
                        }
                        Text(
                            text = "Duerme las apps que no usas para que no gasten batería ni RAM. Siguen instaladas, y al abrirlas despiertan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB0B0B5)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showHibernatePicker = true },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                            ) {
                                Text("+ Hibernar una app", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        hibernatedApps.forEach { app ->
                                            viewModel.privilegedActions.bridge.executeShellCommand("am set-inactive ${app.packageName} false")
                                        }
                                    }
                                    hibernatedApps = emptyList()
                                    Toast.makeText(context, "Todas las apps despertadas", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF007AFF))
                            ) {
                                Text("Despertar todo", color = Color(0xFF007AFF), fontSize = 11.sp, maxLines = 1)
                            }
                        }

                        hibernatedApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1C1C1E))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("Dormida", color = Color(0xFF8E8E93), fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            viewModel.privilegedActions.bridge.executeShellCommand("am set-inactive ${app.packageName} false")
                                        }
                                        hibernatedApps = hibernatedApps.filterNot { it.packageName == app.packageName }
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF007AFF)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Despertar", color = Color(0xFF007AFF), fontSize = 11.sp)
                                }
                            }
                        }

                        Text(
                            text = "Ojo: si duermes WhatsApp, no te llegan los mensajes hasta que la abras.",
                            color = Color(0xFFFFD60A),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }

    selectedGameForProfile?.let { game ->
        GameProfileDialog(
            app = game,
            viewModel = viewModel,
            onSaved = { optimizedPackages = optimizedPackages + game.packageName },
            onShare = { showShareDialog = true },
            onDismiss = { selectedGameForProfile = null }
        )
    }

    if (showShareDialog) {
        ShareConfigDialog(settings = uiState, onDismiss = { showShareDialog = false })
    }

    if (showAddGamePicker) {
        AppSearchPickerDialog(
            title = "Añadir juego o app",
            apps = allInstalledApps,
            onSelect = { app ->
                if (gameList.none { it.packageName == app.packageName }) {
                    gameList = listOf(app) + gameList
                }
                showAddGamePicker = false
            },
            onDismiss = { showAddGamePicker = false }
        )
    }

    if (showHibernatePicker) {
        val eligible = remember(allInstalledApps, hibernatedApps) {
            allInstalledApps.filter { app ->
                app.packageName != context.packageName &&
                    !app.packageName.startsWith("com.android.") &&
                    hibernatedApps.none { it.packageName == app.packageName }
            }
        }
        AppSearchPickerDialog(
            title = "Hibernar una app",
            apps = eligible,
            onSelect = { app ->
                scope.launch(Dispatchers.IO) {
                    viewModel.privilegedActions.bridge.executeScript(
                        listOf("am set-inactive ${app.packageName} true", "am force-stop ${app.packageName}")
                    )
                }
                hibernatedApps = hibernatedApps + app
                showHibernatePicker = false
                Toast.makeText(context, "${app.appName} dormida", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showHibernatePicker = false }
        )
    }
}

@Composable
private fun AppSearchPickerDialog(
    title: String,
    apps: List<GameTargetApp>,
    onSelect: (GameTargetApp) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        if (query.isBlank()) apps else apps.filter {
            it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141416),
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar app...", color = Color(0xFF8E8E93), fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(app) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(app.appName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, color = Color(0xFF8E8E93), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar", color = Color(0xFF8E8E93)) }
        }
    )
}
