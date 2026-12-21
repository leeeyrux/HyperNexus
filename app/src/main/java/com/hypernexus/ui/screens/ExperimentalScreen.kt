package com.hypernexus.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExperimentalScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier,
    onOpenTerminal: () -> Unit = {},
    onOpenModules: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    val allInstalledApps by viewModel.installedApps.collectAsState()
    // Persistencia real (DataStore): antes estos 3 vivían en remember y se
    // perdían al cambiar de pestaña.
    val addedGamePackages = uiState.addedGamePackages
    val hiddenGamePackages = uiState.hiddenGamePackages
    val hibernatedPackages = uiState.hibernatedApps
    val gameProfiles by viewModel.gameProfiles.collectAsState()

    var selectedGameForProfile by remember { mutableStateOf<GameTargetApp?>(null) }
    var showAddGamePicker by remember { mutableStateOf(false) }
    var showHibernatePicker by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }

    val knownGameKeywords = remember {
        listOf("game", "freefire", "callofduty", "pubg", "mobilelegends", "genshin", "roblox", "minecraft", "brawl", "clash", "fifa", "eafc", "newspike", "cod", "asphalt")
    }

    fun refreshGames() {
        viewModel.ensureInstalledApps(context, force = true)
    }

    // Lista de juegos = detectados + los que el usuario añadió a mano.
    // Derivada del estado guardado: ya no se resetea al cambiar de pestaña.
    val gameList = remember(allInstalledApps, addedGamePackages, hiddenGamePackages) {
        val detected = allInstalledApps.filter { app ->
            knownGameKeywords.any { kw ->
                app.packageName.contains(kw, ignoreCase = true) || app.appName.contains(kw, ignoreCase = true)
            }
        }.ifEmpty { allInstalledApps.take(10) }
        val added = addedGamePackages.mapNotNull { pkg ->
            allInstalledApps.firstOrNull { it.packageName == pkg }
        }
        (added + detected).distinctBy { it.packageName }
            .filterNot { hiddenGamePackages.contains(it.packageName) }
    }

    // Apps dormidas resueltas desde las instaladas (se guarda el paquete).
    val hibernatedApps = remember(allInstalledApps, hibernatedPackages) {
        hibernatedPackages.map { pkg ->
            allInstalledApps.firstOrNull { it.packageName == pkg }
                ?: GameTargetApp(pkg, pkg, false)
        }
    }

    LaunchedEffect(Unit) { viewModel.ensureInstalledApps(context) }

    val strings = com.hypernexus.ui.theme.LocalAppStrings.current
    var showSwitchInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "exp_top_spacer") { Spacer(modifier = Modifier.statusBarsPadding().height(64.dp)) }
        item(key = "exp_header", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 0, itemKey = "exp_header") {
                Column {
                    Text(strings.expConfigureGame, style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(strings.expConfigureGameSubtitle.format("2.1.0"), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                }
            }
        }

        item(key = "exp_game_actions", contentType = "premium_node") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        refreshGames()
                        Toast.makeText(context, strings.expGamesRefreshed, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF2C2C2E))
                ) {
                    Icon(
                        Icons.Default.Refresh, 
                        contentDescription = strings.expRefreshGames,
                        tint = Color.White, 
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.expRefreshGames, color = Color.White, fontSize = 11.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showAddGamePicker = true },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF30D158).copy(alpha = 0.7f))
                ) {
                    Text(strings.expAddGame, color = Color(0xFF30D158), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }

        itemsIndexed(gameList, key = { _, game -> "game_${game.packageName}" }, contentType = { _, _ -> "game_row" }) { index, game ->
            // "Optimizado" = tiene perfil ACTIVO (interruptor encendido).
            val isOpt = gameProfiles[game.packageName]?.applyOnLaunch == true
            // Misma animación de entrada que el resto de la app
            // (fade + subida, escalonada por posición).
            SessionCyberGlowEntranceWrapper(index = 2 + index, itemKey = "game_${game.packageName}") {
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { selectedGameForProfile = game },
                            onLongClick = {
                                // Quita el juego de la lista (perfil + marca) y lo
                                // oculta; se puede volver a añadir con el botón
                                // "+ Añadir juego".
                                viewModel.removeGameConfig(game.packageName)
                                Toast.makeText(context, "${game.appName} ${strings.expRemovedFromConfig}", Toast.LENGTH_SHORT).show()
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Point 3: Real app icon instead of initials
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            game.icon?.let { icon ->
                                androidx.compose.foundation.Image(
                                    bitmap = icon,
                                    contentDescription = game.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } ?: Text(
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
                            text = if (isOpt) strings.expOptimized else strings.expNotConfigured,
                            color = if (isOpt) Color(0xFF30D158) else Color(0xFF8E8E93),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.Default.ChevronRight, 
                            contentDescription = strings.expNavigateProfile.format(game.appName),
                            tint = Color(0xFF8E8E93)
                        )
                    }
                }
            }
            }
        }

        // ZRAM GAMER (sin tocar)
        item(key = "exp_zram_card", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 4, itemKey = "exp_zram_card") {
                IOSSwitchTile(
                    title = strings.expZramTitle,
                    subtitle = strings.expZramSubtitle,
                    description = strings.descZramGamer,
                    effect = strings.effectZramGamer,
                    checked = uiState.zramGamer,
                    onCheckedChange = { active ->
                        viewModel.toggleZramGamer(active)
                        Toast.makeText(
                            context,
                            if (active) strings.expZramOn else strings.expZramOff,
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.expZramTitle, strings.descZramGamer + "\n\n" + strings.effectZramGamer) }
                )
            }
        }

        // HIBERNAR APPS (sección propia debajo de ZRAM)
        item(key = "exp_hibernate_card", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 5, itemKey = "exp_hibernate_card") {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.expHibernateTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(strings.expHibernateCount.format(hibernatedApps.size), color = Color(0xFF8E8E93), fontSize = 11.sp)
                        }
                        Text(
                            text = strings.expHibernateSubtitle,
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
                                Text(strings.expHibernateAdd, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        hibernatedApps.forEach { app ->
                                            viewModel.privilegedActions.bridge.executeShellCommand("am set-inactive ${app.packageName} false")
                                        }
                                    }
                                    viewModel.clearHibernatedApps()
                                    Toast.makeText(context, strings.expHibernateAllWoken, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF007AFF))
                            ) {
                                Text(strings.expHibernateWakeAll, color = Color(0xFF007AFF), fontSize = 11.sp, maxLines = 1)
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
                                // Icono de la app a la izquierda del nombre (más gráfico)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF007AFF).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    app.icon?.let { icon ->
                                        androidx.compose.foundation.Image(
                                            bitmap = icon,
                                            contentDescription = app.appName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    } ?: Text(
                                        text = app.appName.take(2).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(strings.expHibernateAsleep, color = Color(0xFF8E8E93), fontSize = 10.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch(Dispatchers.IO) {
                                            viewModel.privilegedActions.bridge.executeShellCommand("am set-inactive ${app.packageName} false")
                                        }
                                        viewModel.removeHibernatedApp(app.packageName)
                                    },
                                    border = BorderStroke(1.dp, Color(0xFF007AFF)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(strings.expHibernateWake, color = Color(0xFF007AFF), fontSize = 11.sp)
                                }
                            }
                        }

                        Text(
                            text = strings.expHibernateWarning,
                            color = Color(0xFFFFD60A),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        item(key = "exp_advanced_zone", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 6, itemKey = "exp_advanced_zone") {
                AdvancedZoneSection(viewModel = viewModel, onOpenTerminal = onOpenTerminal, onOpenModules = onOpenModules)
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }

    selectedGameForProfile?.let { game ->
        GameProfileDialog(
            app = game,
            viewModel = viewModel,
            savedProfile = gameProfiles[game.packageName],
            onSaved = { profile -> viewModel.saveGameProfile(game.packageName, profile) },
            onShare = { showShareDialog = true },
            onDismiss = { selectedGameForProfile = null }
        )
    }

    if (showShareDialog) {
        ShareConfigDialog(settings = uiState, gameProfiles = gameProfiles, onDismiss = { showShareDialog = false })
    }

    if (showAddGamePicker) {
        AppSearchPickerDialog(
            title = strings.expAddGameTitle,
            apps = allInstalledApps,
            onSelect = { app ->
                viewModel.addGamePackage(app.packageName)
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
            title = strings.expHibernatePickerTitle,
            apps = eligible,
            onSelect = { app ->
                scope.launch(Dispatchers.IO) {
                    viewModel.privilegedActions.bridge.executeScript(
                        listOf("am set-inactive ${app.packageName} true", "am force-stop ${app.packageName}")
                    )
                }
                viewModel.addHibernatedApp(app.packageName)
                showHibernatePicker = false
                Toast.makeText(context, strings.expHibernateAppWoken.format(app.appName), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showHibernatePicker = false }
        )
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

    val strings = com.hypernexus.ui.theme.LocalAppStrings.current

    GlassDialog(onDismissRequest = onDismiss) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.expSearchPlaceholder, color = Color(0xFF8E8E93), fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
                items(filtered, key = { it.packageName }, contentType = { "picker_app" }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(app) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Point 3: Show real app icon
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF007AFF).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            app.icon?.let { icon ->
                                androidx.compose.foundation.Image(
                                    bitmap = icon,
                                    contentDescription = app.appName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } ?: Text(
                                text = app.appName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(app.appName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(app.packageName, color = Color(0xFF8E8E93), fontSize = 10.sp)
                        }
                    }
                }
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) { Text(strings.assistantCloseBtn, color = Color(0xFF8E8E93)) }
    }
}
