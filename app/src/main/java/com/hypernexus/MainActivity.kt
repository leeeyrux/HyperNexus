package com.hypernexus

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.ViewCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.data.PreferencesRepository
import com.hypernexus.services.HyperNexusVpnService
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.GlassDialog
import com.hypernexus.ui.components.MainNavigationCapsule
import com.hypernexus.ui.components.NavigationBarBackdrop
import com.hypernexus.ui.components.rememberNavigationBarBackdrop
import com.hypernexus.ui.performance.PerformanceMonitor
import com.hypernexus.ui.screens.*
import com.hypernexus.ui.theme.HyperNexusTheme
import timber.log.Timber
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var shizukuBridge: ShizukuBridge
    private lateinit var privilegedActions: PrivilegedActions
    private lateinit var viewModel: HyperNexusViewModel

    private var pendingVpnTargetPackage: String? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val target = pendingVpnTargetPackage ?: ""
            executeVpnStart(target)
        } else {
            Toast.makeText(this, (try { getString(R.string.vpn_permission_toast) } catch (_: Throwable) { null })?.takeIf { it.isNotBlank() } ?: "Permiso VPN necesario", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try { CrashLog.install(applicationContext) } catch (_: Throwable) {}
        val previousCrash = try {
            CrashLog.consumeLastCrashSummary(applicationContext)
        } catch (_: Throwable) { null }

        // Lock a 60Hz para asegurar fluidez sin tirones
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val params = window.attributes
                params.preferredRefreshRate = 60f
                window.attributes = params
            } catch (_: Exception) {}
        }

        // Edge-to-edge: el contenido va detrás de la status bar (notch/hora/batería)
        // para que el topbar y el blur Haze se integren con la barra de notificaciones.
        WindowCompat.setDecorFitsSystemWindows(window, false)

        shizukuBridge = ShizukuBridge(this)
        privilegedActions = PrivilegedActions(shizukuBridge)
        val repository = PreferencesRepository(applicationContext)
        viewModel = HyperNexusViewModel(privilegedActions, repository)
        // Watchers/WorkManager nunca deben impedir entrar a la app.
        try {
            viewModel.bindAppContext(applicationContext)
        } catch (e: Throwable) {
            Timber.e(e, "bindAppContext falló; la app sigue sin watchers")
        }

        setContent {
            HyperNexusTheme {
                // v2.2: efecto cristal eliminado por completo (0 coste GPU).
                // El único blur es el Haze real del bar de pestañas, que vive
                // en MainNavigationCapsule y no se toca desde aquí.
                androidx.compose.runtime.CompositionLocalProvider(
                    com.hypernexus.ui.components.LocalGlassEffectEnabled provides false
                ) {
                    HyperNexusApp(
                        shizukuBridge = shizukuBridge,
                        viewModel = viewModel,
                        previousCrash = previousCrash,
                        onRequestVpnStart = { pkg -> requestVpnActivation(pkg) },
                        onRequestVpnStop = { executeVpnStop() }
                    )
                }
            }
        }
    }

    private fun requestVpnActivation(targetPackage: String) {
        pendingVpnTargetPackage = targetPackage
        try {
            val prepareIntent = VpnService.prepare(this)
            if (prepareIntent != null) {
                vpnPermissionLauncher.launch(prepareIntent)
            } else {
                executeVpnStart(targetPackage)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error al preparar VpnService")
            executeVpnStart(targetPackage)
        }
    }

    private fun executeVpnStart(targetPackage: String) {
        try {
            viewModel.toggleVpnTunnel(this, targetPackage, true)
            Toast.makeText(this, (try { getString(R.string.vpn_connected_toast) } catch (_: Throwable) { null })?.takeIf { it.isNotBlank() } ?: "VPN conectado", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Timber.e(e, "Error al iniciar servicio VPN")
        }
    }

    private fun executeVpnStop() {
        try {
            viewModel.toggleVpnTunnel(this, "", false)
            Toast.makeText(this, (try { getString(R.string.vpn_disconnected_toast) } catch (_: Throwable) { null })?.takeIf { it.isNotBlank() } ?: "VPN desconectado", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Timber.e(e, "Error al detener servicio VPN")
        }
    }

    override fun onResume() {
        super.onResume()
        try { if (::shizukuBridge.isInitialized) shizukuBridge.bindService() }
        catch (e: Throwable) { Timber.e(e, "Shizuku bindService falló") }
    }

    override fun onPause() {
        super.onPause()
        try { if (::shizukuBridge.isInitialized) shizukuBridge.unbindService() }
        catch (e: Throwable) { Timber.e(e, "Shizuku unbindService falló") }
    }

    override fun onDestroy() {
        try { if (::shizukuBridge.isInitialized) shizukuBridge.cleanup() }
        catch (e: Throwable) { Timber.e(e, "Shizuku cleanup falló") }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HyperNexusApp(
    shizukuBridge: ShizukuBridge,
    viewModel: HyperNexusViewModel,
    previousCrash: String? = null,
    onRequestVpnStart: (String) -> Unit,
    onRequestVpnStop: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    val pagerScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage
    // Blur nativo del bar (RenderEffect + RuntimeShader, API 32+).
    // Fallback: gris grafito sólido en API < 32.
    val barBackdrop = rememberNavigationBarBackdrop()
    // Topbar: blur independiente, solo su zona (no comparte con el bar de navegación).
    val topBarBackdrop = rememberNavigationBarBackdrop()
    val isConnected by shizukuBridge.isConnected.collectAsState()
    val hasPermission by shizukuBridge.hasPermission.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = com.hypernexus.ui.theme.getStringsForLanguage(context, uiState.appLanguage)

    CompositionLocalProvider(com.hypernexus.ui.theme.LocalAppStrings provides strings) {
    Scaffold(
        containerColor = Color.Black
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Contenido completo pasando libremente detrás del encabezado y la cápsula flotante
            var showSmartAssistant by remember { mutableStateOf(false) }
            var advancedDestination by remember { mutableStateOf<String?>(null) }
            var showLangMenu by remember { mutableStateOf(false) }
            var updateUrl by remember { mutableStateOf<String?>(null) }
            var updateVersionName by remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try {
                        val conn = java.net.URL("https://raw.githubusercontent.com/leeeyrux/HyperNexus/main/version.json").openConnection() as java.net.HttpURLConnection
                        conn.connectTimeout = 3000
                        conn.readTimeout = 3000
                        if (conn.responseCode == 200) {
                            val jsonText = conn.inputStream.bufferedReader().readText()
                            val json = org.json.JSONObject(jsonText)
                            val remoteCode = json.optInt("versionCode", 0)
                            val remoteName = json.optString("versionName", "")
                            val dlUrl = json.optString("downloadUrl", "")
                            if (remoteCode > 9 && dlUrl.isNotBlank()) {
                                updateVersionName = remoteName
                                updateUrl = dlUrl
                            }
                        }
                        conn.disconnect()
                    } catch (_: Throwable) {}
                }
            }

            var crashSummary by remember { mutableStateOf(previousCrash) }
            if (crashSummary != null) {
                AlertDialog(
                    onDismissRequest = { crashSummary = null },
                    containerColor = Color(0xFF141416),
                    title = { Text(strings.crashPreviousTitle, color = Color.White, fontWeight = FontWeight.Bold) },
                    text = { Text(strings.crashPreviousText.format(crashSummary), color = Color(0xFFB0B0B5)) },
                    confirmButton = {
                        TextButton(onClick = { crashSummary = null }) {
                            Text(strings.crashPreviousClose, color = Color(0xFF007AFF))
                        }
                    }
                )
            }

            if (!uiState.shizukuOnboardingDone && !isConnected) {
                val onbContext = androidx.compose.ui.platform.LocalContext.current
                GlassDialog(
                    onDismissRequest = { viewModel.completeShizukuOnboarding() },
                    heightFraction = null
                ) {
                    Text(strings.onboardingTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.completeShizukuOnboarding() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                    ) {
                        Text(strings.onboardingYes, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.completeShizukuOnboarding()
                            val tutorialUrl = "https://youtu.be/dyJ4_vdfJ-w?si=-dnJkSe4ofAX0SMx"
                            onbContext.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(tutorialUrl)))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF007AFF))
                    ) {
                        Text(strings.onboardingNo, color = Color(0xFF007AFF), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    }
                }
            }

            if (showSmartAssistant) {
                com.hypernexus.ui.components.SmartAssistantDialog(
                    viewModel = viewModel,
                    onDismiss = { showSmartAssistant = false }
                )
            }

            if (updateUrl != null) {
                val updContext = androidx.compose.ui.platform.LocalContext.current
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { updateUrl = null },
                    containerColor = Color(0xFF141416),
                    title = { Text(strings.dlgUpdateAvailable.format(updateVersionName), color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                    text = { Text(strings.dlgUpdateText, color = Color(0xFFB0B0B5)) },
                    confirmButton = {
                        Button(
                            onClick = {
                                updContext.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(updateUrl)))
                                updateUrl = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                        ) {
                            Text(strings.dlgUpdateBtn, color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { updateUrl = null }) {
                            Text(strings.dlgUpdateLater, color = Color(0xFF8E8E93))
                        }
                    }
                )
            }

            // Contenido de las pantallas: es la fuente del blur del bar.
            // v25: precarga de vecino restaurada (5 tabs). El crash de
            // arranque era AppStrings (289 params), ya corregido en v23;
            // PacksSection vive al fondo de un LazyColumn y no se compone
            // hasta hacer scroll, así que precargar Rendimiento es seguro.
            Box(modifier = Modifier.fillMaxSize().then(barBackdrop?.source() ?: Modifier).then(topBarBackdrop?.let { backdrop -> backdrop.recordInto(backdrop.pager) } ?: Modifier)) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 0,
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        0 -> rememberSaveableStateHolder {
                            PanelScreen(
                                viewModel = viewModel,
                                isActive = pagerState.currentPage == 0
                            )
                        }
                        1 -> rememberSaveableStateHolder {
                            RendimientoScreen(viewModel = viewModel)
                        }
                        2 -> rememberSaveableStateHolder {
                            GraficosScreen(viewModel = viewModel)
                        }
                        3 -> rememberSaveableStateHolder {
                            SeguridadScreen(
                                viewModel = viewModel,
                                onRequestVpnStart = onRequestVpnStart,
                                onRequestVpnStop = onRequestVpnStop
                            )
                        }
                        4 -> rememberSaveableStateHolder {
                            ExperimentalScreen(
                                viewModel = viewModel,
                                onOpenTerminal = { advancedDestination = "terminal" },
                                onOpenModules = { advancedDestination = "modules" }
                            )
                        }
                    }
                }
            }
            // Encabezado fijo estilo HyperCool con blur nativo independiente (RenderEffect).
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(topBarBackdrop?.sample(Color(0x9E0E0E12)) ?: Modifier)
                    .background(Color(0x9E0E0E12))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Izquierda: insignia circular + título + estado inline (tocar conecta Shizuku)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (!isConnected) {
                                    if (rikka.shizuku.Shizuku.pingBinder()) {
                                        shizukuBridge.requestPermission()
                                    } else {
                                        val pm = context.packageManager
                                        val launchIntent = pm.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                        if (launchIntent != null) {
                                            context.startActivity(launchIntent)
                                        } else {
                                            try {
                                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=moe.shizuku.privileged.api")))
                                            } catch (_: Exception) {
                                                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")))
                                            }
                                        }
                                    }
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HyperNexus",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• ${if (isConnected) strings.headerStatusActive else strings.headerStatusInactive}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isConnected) Color(0xFF30D158) else Color(0xFFFF9500),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Derecha: botones circulares estilo HyperCool (tutorial Shizuku + idioma)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isConnected) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xB31C1C1E))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                    .clickable {
                                        val tutorialUrl = "https://youtu.be/dyJ4_vdfJ-w?si=-dnJkSe4ofAX0SMx"
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(tutorialUrl)))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HelpOutline,
                                    contentDescription = strings.howToActivateShizuku,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xB31C1C1E))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                    .clickable { showLangMenu = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = strings.langButton,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showLangMenu,
                                onDismissRequest = { showLangMenu = false },
                                modifier = Modifier.background(Color(0xFF1C1C1E))
                            ) {
                                val langs = listOf(
                                    "Sistema" to "",
                                    "Español" to "es",
                                    "English" to "en",
                                    "Português" to "pt",
                                    "Français" to "fr"
                                )
                                langs.forEach { (langName, code) ->
                                    DropdownMenuItem(
                                        text = { Text(langName, color = Color.White) },
                                        onClick = {
                                            showLangMenu = false
                                            viewModel.setAppLanguage(code)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x26FFFFFF))
                )
            }

            // v24: Terminal/Módulos como pantalla completa desde Zona
            // avanzada, con volver. El pager queda debajo (estado intacto).
            BackHandler(enabled = advancedDestination != null) { advancedDestination = null }
            if (advancedDestination != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .statusBarsPadding()
                        .padding(bottom = 84.dp)
                ) {
                    TextButton(
                        onClick = { advancedDestination = null },
                        modifier = Modifier
                            .padding(start = 8.dp, top = 4.dp)
                            .background(Color(0xFF1C1C1E), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    ) {
                        Text("‹ " + strings.advancedBack, color = Color(0xFF007AFF), fontWeight = FontWeight.SemiBold)
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (advancedDestination) {
                            "terminal" -> TerminalScreen(viewModel = viewModel)
                            "modules" -> ModulosScreen(viewModel = viewModel)
                        }
                    }
                }
            }

            // Botón flotante del Asistente Inteligente en todas las pestañas
            FloatingActionButton(
                onClick = { showSmartAssistant = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 82.dp)
                    .size(52.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                containerColor = Color(0xFF1C1C1E),
                contentColor = Color(0xFF00E5FF)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = strings.assistantTitle,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Cápsula flotante estilo HyperCool, 5 destinos (v24).
            MainNavigationCapsule(
                blurEnabled = true,
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    val startNs = System.nanoTime()
                    pagerScope.launch {
                        pagerState.animateScrollToPage(tab)
                        val endNs = System.nanoTime()
                        PerformanceMonitor.recordTabSwitchTime((endNs - startNs) / 1_000_000)
                    }
                },
                barBackdrop = barBackdrop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 18.dp, end = 18.dp, bottom = 10.dp)
            )
        }
    }
    }
}
