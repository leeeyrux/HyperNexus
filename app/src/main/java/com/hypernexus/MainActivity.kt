package com.hypernexus

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.data.PreferencesRepository
import com.hypernexus.services.HyperNexusVpnService
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.GlassDialog
import com.hypernexus.ui.components.MainNavigationCapsule
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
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
                val nexusState by viewModel.uiState.collectAsState()
                androidx.compose.runtime.CompositionLocalProvider(
                    com.hypernexus.ui.components.LocalGlassEffectEnabled provides nexusState.glassEffectEnabled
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
    // Estado Haze (liquid glass real): captura el contenido de las pantallas
    // para que el bar lo desenfoque. Se comparte con MainNavigationCapsule.
    val hazeState = remember { HazeState() }
    val isConnected by shizukuBridge.isConnected.collectAsState()
    val hasPermission by shizukuBridge.hasPermission.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val strings = com.hypernexus.ui.theme.getStringsForLanguage(context, uiState.appLanguage)

    CompositionLocalProvider(com.hypernexus.ui.theme.LocalAppStrings provides strings) {
    Scaffold(
        containerColor = Color.Black,
        topBar = {
            val topContext = androidx.compose.ui.platform.LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                // Izquierda: Idioma funcional
                var showLangMenu by remember { mutableStateOf(false) }
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    TextButton(onClick = { showLangMenu = true }) {
                        Text(strings.langButton, color = Color(0xFF007AFF), fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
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

                // Centro exacto: HyperNexus + Shizuku
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clickable {
                            if (!isConnected) {
                                if (rikka.shizuku.Shizuku.pingBinder()) {
                                    shizukuBridge.requestPermission()
                                } else {
                                    val pm = topContext.packageManager
                                    val launchIntent = pm.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                    if (launchIntent != null) {
                                        topContext.startActivity(launchIntent)
                                    } else {
                                        try {
                                            topContext.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=moe.shizuku.privileged.api")))
                                        } catch (_: Exception) {
                                            topContext.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")))
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    Text("HyperNexus", style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
                    Text(
                        text = if (isConnected) strings.shizukuConnected else strings.shizukuDisconnected,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isConnected) Color(0xFF30D158) else Color(0xFFFF9500),
                        maxLines = 1
                    )
                }

                // Derecha: ¿Cómo activar Shizuku?
                if (!isConnected) {
                    TextButton(
                        onClick = {
                            val tutorialUrl = "https://youtu.be/dyJ4_vdfJ-w?si=-dnJkSe4ofAX0SMx"
                            topContext.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(tutorialUrl)))
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Text(strings.howToActivateShizuku, color = Color(0xFF007AFF), fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = scaffoldPadding.calculateTopPadding())
                .background(Color.Black)
        ) {
            // Contenido completo pasando libremente detrás de la cápsula flotante
            var showSmartAssistant by remember { mutableStateOf(false) }
            var advancedDestination by remember { mutableStateOf<String?>(null) }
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
            // Blur inteligente: 30dp en reposo, 12dp mientras el pager se
            // mueve (menos trabajo de GPU), transición suave sin parpadeo.
            val barBlurRadius by animateFloatAsState(
                targetValue = if (pagerState.isScrollInProgress) 12f else 30f,
                animationSpec = tween(durationMillis = 180),
                label = "barBlur"
            )
            Box(modifier = Modifier.fillMaxSize().haze(state = hazeState)) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        0 -> PanelScreen(
                            viewModel = viewModel,
                            isActive = pagerState.currentPage == 0
                        )
                        1 -> RendimientoScreen(viewModel = viewModel)
                        2 -> GraficosScreen(viewModel = viewModel)
                        3 -> SeguridadScreen(
                            viewModel = viewModel,
                            onRequestVpnStart = onRequestVpnStart,
                            onRequestVpnStop = onRequestVpnStop
                        )
                        4 -> ExperimentalScreen(
                            viewModel = viewModel,
                            onOpenTerminal = { advancedDestination = "terminal" },
                            onOpenModules = { advancedDestination = "modules" }
                        )
                    }
                }
            }
            // v24: Terminal/Módulos como pantalla completa desde Zona
            // avanzada, con volver. El pager queda debajo (estado intacto).
            BackHandler(enabled = advancedDestination != null) { advancedDestination = null }
            if (advancedDestination != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(bottom = 84.dp)
                ) {
                    when (advancedDestination) {
                        "terminal" -> TerminalScreen(viewModel = viewModel)
                        "modules" -> ModulosScreen(viewModel = viewModel)
                    }
                    TextButton(
                        onClick = { advancedDestination = null },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 4.dp)
                            .background(Color(0xFF1C1C1E), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    ) {
                        Text("‹ " + strings.advancedBack, color = Color(0xFF007AFF), fontWeight = FontWeight.SemiBold)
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
                    imageVector = androidx.compose.material.icons.Icons.Default.AutoAwesome,
                    contentDescription = strings.assistantTitle,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Cápsula flotante estilo HyperCool, 5 destinos (v24).
            MainNavigationCapsule(
                blurEnabled = true,
                selectedTab = selectedTab,
                onTabSelected = { tab -> pagerScope.launch { pagerState.animateScrollToPage(tab) } },
                hazeState = hazeState,
                blurRadiusDp = barBlurRadius,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 18.dp, end = 18.dp, bottom = 10.dp)
            )
        }
    }
    }
}
