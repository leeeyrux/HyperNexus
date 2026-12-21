package com.hypernexus.ui.screens

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.SessionCyberGlowEntranceWrapper
import com.hypernexus.ui.components.GlassCard
import com.hypernexus.ui.components.IOSSwitchTile
import com.hypernexus.ui.components.SmartPacksSection
import com.hypernexus.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

@Composable
fun RendimientoScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsState()
    // Perfiles por juego (para que el código compartido los incluya).
    val gameProfiles by viewModel.gameProfiles.collectAsState()
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current

    // ============================================================
    // UNIVERSAL SYNC LIFECYCLE ENGINE - Real-time external state sync
    // ============================================================
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncSystemState()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val dpiOptions = remember { listOf(320, 340, 360, 380, 400, 420, 440, 460, 480, 500) }
    val scaleOptions = remember { listOf(0.0f, 0.5f, 1.0f, 1.5f, 2.0f) }
    val refreshRates: List<Pair<Int, String>> = remember { listOf(0 to strings.autoOption, 60 to strings.hz60, 90 to strings.hz90, 120 to strings.hz120, 144 to strings.hz144) }

    fun resolutionLabel(id: Int, w: Int, h: Int): String {
        val value: String? = try { context.getString(id, w, h) } catch (_: Throwable) { null }
        return value?.takeIf { it.isNotBlank() } ?: "${w}x$h"
    }

    val safeAspectResolutions = remember {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val (w, h) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            Pair(bounds.width(), bounds.height())
        } else {
            val point = Point()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealSize(point)
            Pair(point.x, point.y)
        }
        val realW = minOf(w, h)
        val realH = maxOf(w, h)
        val ratio = if (realW > 0) realH.toFloat() / realW.toFloat() else 20f / 9f

        buildList {
            add(resolutionLabel(R.string.resolution_native, realW, realH) to (0 to 0))
            if (realW > 1080) {
                val h1080 = (1080 * ratio).toInt()
                add(resolutionLabel(R.string.resolution_1080p, 1080, h1080) to (1080 to h1080))
            }
            if (realW >= 720) {
                val h720 = (720 * ratio).toInt()
                add(resolutionLabel(R.string.resolution_720p, 720, h720) to (720 to h720))
            }
            val h540 = (540 * ratio).toInt()
            add(resolutionLabel(R.string.resolution_540p, 540, h540) to (540 to h540))
            val h480 = (480 * ratio).toInt()
            add(resolutionLabel(R.string.resolution_480p, 480, h480) to (480 to h480))
        }
    }

    var selectedResolutionTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showAntiCuriosoDialog by remember { mutableStateOf(false) }

    // Use persistent state from DataStore instead of volatile memory
    val inputLagBypassActive = uiState.inputLagBypass
    val glassEffectEnabled = uiState.glassEffectEnabled
    var showShareConfigDialog by remember { mutableStateOf(false) }
    var showSearchConfigDialog by remember { mutableStateOf(false) }
    var showSwitchInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (showShareConfigDialog) {
        com.hypernexus.ui.components.ShareConfigDialog(
            settings = uiState,
            gameProfiles = gameProfiles,
            onDismiss = { showShareConfigDialog = false }
        )
    }
    if (showSearchConfigDialog) {
        com.hypernexus.ui.components.SearchConfigDialog(
            onApply = { config ->
                viewModel.applySharedConfig(context, config)
                Toast.makeText(context, strings.assistantAppliedMsg, Toast.LENGTH_LONG).show()
            },
            onDismiss = { showSearchConfigDialog = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "rend_top_spacer") { Spacer(modifier = Modifier.statusBarsPadding().height(64.dp)) }
        item(key = "rend_header", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 0, itemKey = "rend_header") {
                Column {
                    Text(strings.perfTitle, style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(strings.perfSubtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                }
            }
        }

        item(key = "rend_quick_profile", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 0, itemKey = "rend_quick_profile") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            viewModel.applyUniversalOptimalProfile()
                            Toast.makeText(context, strings.toastUniversalApplied, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
                    ) {
                        Icon(
                            Icons.Default.Bolt, 
                            contentDescription = strings.universalConfigBtn
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.universalConfigBtn, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showShareConfigDialog = true },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.85f))
                        ) {
                            Text(strings.shareConfigBtn, color = Color(0xFFFFD60A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showSearchConfigDialog = true },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFD60A).copy(alpha = 0.85f))
                        ) {
                            Text(strings.searchConfigBtn, color = Color(0xFFFFD60A), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.resetAllToFactoryDefaults()
                            Toast.makeText(context, strings.toastAllReset, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF453A).copy(alpha = 0.6f))
                    ) {
                        Text(strings.resetAllBtn, color = Color(0xFFFF453A), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item(key = "rend_hz", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 1, itemKey = "rend_hz") {
                GlassCard(glassEnabled = glassEffectEnabled, blurRadius = 12.dp) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Speed, 
                                contentDescription = strings.screenHz,
                                tint = Color(0xFF007AFF), 
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.screenHz, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            refreshRates.forEach { (rate, label) ->
                                val displayLabel = if (rate == 0) strings.autoOption else label
                                val isSelected = uiState.refreshRate == rate
                                Button(
                                    onClick = {
                                        viewModel.setRefreshRate(context, rate)
                                        Toast.makeText(context, strings.toastFreqSet.format(displayLabel), Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) Color(0xFF007AFF) else Color(0xFF2C2C2E)
                                    )
                                ) {
                                    Text(displayLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "rend_dpi", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 2, itemKey = "rend_dpi") {
                GlassCard(glassEnabled = glassEffectEnabled, blurRadius = 12.dp) {
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.dpiTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(uiState.displayDpi?.let { "${it} ${strings.dpiUnit}" } ?: "-- ${strings.dpiUnit}", color = Color(0xFF007AFF), fontWeight = FontWeight.Bold)
                        }
                        Text(strings.dpiChooseSafe, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8E8E93))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dpiOptions.forEach { dpi ->
                                val isSelected = uiState.displayDpi == dpi
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) Color(0xFF007AFF) else Color(0xFF2C2C2E))
                                        .clickable {
                                            viewModel.setDisplayDpi(dpi) { actual, ok ->
                                                val msg = if (ok && actual != null) {
                                                    strings.toastDpiSet.format(actual)
                                                } else {
                                                    strings.toastDpiFailed
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("$dpi", color = Color.White, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "rend_transition", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 3, itemKey = "rend_transition") {
                StepOptionCard(
                    title = strings.transitionAnim,
                    selectedValue = uiState.transitionScale,
                    options = scaleOptions,
                    onSelected = {
                        viewModel.setTransitionScale(it)
                        Toast.makeText(context, strings.toastTransitionSet.format(formatScale(it)), Toast.LENGTH_SHORT).show()
                    },
                    glassEnabled = glassEffectEnabled
                )
            }
        }

        item(key = "rend_animator", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 4, itemKey = "rend_animator") {
                StepOptionCard(
                    title = strings.animatorAnim,
                    selectedValue = uiState.animatorScale,
                    options = scaleOptions,
                    onSelected = {
                        viewModel.setAnimatorScale(it)
                        Toast.makeText(context, strings.toastAnimatorSet.format(formatScale(it)), Toast.LENGTH_SHORT).show()
                    },
                    glassEnabled = glassEffectEnabled
                )
            }
        }

        item(key = "rend_window", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 5, itemKey = "rend_window") {
                StepOptionCard(
                    title = strings.windowAnim,
                    selectedValue = uiState.windowScale,
                    options = scaleOptions,
                    onSelected = {
                        viewModel.setWindowScale(it)
                        Toast.makeText(context, strings.toastWindowSet.format(formatScale(it)), Toast.LENGTH_SHORT).show()
                    },
                    glassEnabled = glassEffectEnabled
                )
            }
        }

        // TWEAK: FILTRO DE BAJA LATENCIA TÁCTIL (INPUT LAG BYPASS)
        item(key = "rend_input_lag", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 6, itemKey = "rend_input_lag") {
                IOSSwitchTile(
                    title = strings.inputLagBypassTitle,
                    subtitle = strings.inputLagBypassSubtitle,
                    description = strings.descInputLag,
                    effect = strings.effectInputLag,
                    checked = inputLagBypassActive,
                    onCheckedChange = {
                        viewModel.toggleInputLagBypass(it)
                        Toast.makeText(context, if (it) strings.toastInputLagOn else strings.toastInputLagOff, Toast.LENGTH_SHORT).show()
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.inputLagBypassTitle, strings.descInputLag + "\n\n" + strings.effectInputLag) }
                )
            }
        }

        item(key = "rend_resolution", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 7, itemKey = "rend_resolution") {
                GlassCard(glassEnabled = glassEffectEnabled, blurRadius = 12.dp) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AspectRatio, 
                                contentDescription = strings.resolutionTitle,
                                tint = Color(0xFF007AFF), 
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.resolutionTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.resolutionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF8E8E93)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        safeAspectResolutions.forEach { (label, target) ->
                            Button(
                                onClick = {
                                    selectedResolutionTarget = target
                                    showAntiCuriosoDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (target.first == 0) Color(0xFF2C2C2E) else Color(0xFF007AFF).copy(alpha = 0.15f)
                                )
                            ) {
                                Text(label, color = if (target.first == 0) Color(0xFFFF9500) else Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        item(key = "rend_hw_overlays", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 8, itemKey = "rend_hw_overlays") {
                IOSSwitchTile(
                    title = strings.hwOverlaysTitle,
                    subtitle = strings.hwOverlaysSubtitle,
                    description = strings.descHwOverlays,
                    effect = strings.effectHwOverlays,
                    checked = uiState.disableHwOverlays,
                    onCheckedChange = { viewModel.toggleDisableHwOverlays(it) },
                    onInfoTap = { showSwitchInfo = Pair(strings.hwOverlaysTitle, strings.descHwOverlays + "\n\n" + strings.effectHwOverlays) }
                )
            }
        }

        item(key = "rend_msaa", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 9, itemKey = "rend_msaa") {
                IOSSwitchTile(
                    title = strings.msaaTitle,
                    subtitle = strings.msaaSubtitle,
                    description = strings.descMsaa,
                    effect = strings.effectMsaa,
                    checked = uiState.msaa4x,
                    onCheckedChange = { viewModel.toggleForced4xMsaa(it) },
                    onInfoTap = { showSwitchInfo = Pair(strings.msaaTitle, strings.descMsaa + "\n\n" + strings.effectMsaa) }
                )
            }
        }

        item(key = "rend_governor", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 10, itemKey = "rend_governor") {
                IOSSwitchTile(
                    title = strings.governorTitle,
                    subtitle = strings.governorSubtitle,
                    description = strings.descGovernor,
                    effect = strings.effectGovernor,
                    checked = uiState.perfGovernor,
                    onCheckedChange = { viewModel.togglePerfGovernor(it) },
                    onInfoTap = { showSwitchInfo = Pair(strings.governorTitle, strings.descGovernor + "\n\n" + strings.effectGovernor) }
                )
            }
        }

        item(key = "rend_fixed_perf", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 12, itemKey = "rend_fixed_perf") {
                IOSSwitchTile(
                    title = strings.fixedPerfTitle,
                    subtitle = strings.fixedPerfSubtitle,
                    description = strings.descFixedPerf,
                    effect = strings.effectFixedPerf,
                    checked = uiState.fixedPerformanceMode,
                    onCheckedChange = { viewModel.toggleFixedPerformanceMode(it) },
                    onInfoTap = { showSwitchInfo = Pair(strings.fixedPerfTitle, strings.descFixedPerf + "\n\n" + strings.effectFixedPerf) }
                )
            }
        }

        item(key = "rend_hwui_egl", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 13, itemKey = "rend_hwui_egl") {
                IOSSwitchTile(
                    title = strings.hwuiEglTitle,
                    subtitle = strings.hwuiEglSubtitle,
                    description = strings.descHwuiEgl,
                    effect = strings.effectHwuiEgl,
                    checked = uiState.hwuiEglOptimized,
                    onCheckedChange = { viewModel.toggleHwuiEglOptimized(it) },
                    onInfoTap = { showSwitchInfo = Pair(strings.hwuiEglTitle, strings.descHwuiEgl + "\n\n" + strings.effectHwuiEgl) }
                )
            }
        }

        // v24: packs inteligentes hasta abajo, como pidió Urieel.
        item(key = "rend_smart_packs", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 14, itemKey = "rend_smart_packs") {
                SmartPacksSection(viewModel = viewModel)
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }

    if (showAntiCuriosoDialog && selectedResolutionTarget != null) {
        AlertDialog(
            onDismissRequest = {
                showAntiCuriosoDialog = false
                selectedResolutionTarget = null
            },
            containerColor = Color(0xFF1A0A0D),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.border(2.dp, Color(0xFFFF003C), RoundedCornerShape(20.dp)),
            icon = {
                Icon(
                    Icons.Default.Warning, 
                    contentDescription = strings.dlgWarningTitle,
                    tint = Color(0xFFFF003C), 
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = strings.dlgWarningTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFFFF003C),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.dlgWarningText,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val (w, h) = selectedResolutionTarget!!
                        val metrics = context.resources.displayMetrics
                        val curW = minOf(metrics.widthPixels, metrics.heightPixels)
                        val curDpi = metrics.densityDpi
                        viewModel.applyScreenResolution(w, h, curW, curDpi)
                        val toastMsg = if (w == 0) strings.dlgResolutionReset else strings.dlgResolutionApplied.format(w, h)
                        Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
                        showAntiCuriosoDialog = false
                        selectedResolutionTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF003C))
                ) {
                    Text(strings.dlgWarningConfirm, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showAntiCuriosoDialog = false
                        selectedResolutionTarget = null
                    },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Text(strings.dlgWarningCancel, color = Color.White)
                }
            }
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

@Composable
private fun StepOptionCard(
    title: String,
    selectedValue: Float?,
    options: List<Float>,
    onSelected: (Float) -> Unit,
    glassEnabled: Boolean = true
) {
    GlassCard(glassEnabled = glassEnabled, blurRadius = 12.dp) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(selectedValue?.let { formatScale(it) } ?: "--", color = Color(0xFF007AFF), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { opt ->
                    val isSelected = selectedValue == opt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) Color(0xFF007AFF) else Color(0xFF2C2C2E))
                            .clickable { onSelected(opt) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(formatScale(opt), color = Color.White, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private fun formatScale(scale: Float): String = if (scale == 0f) "0x" else "${scale}x"


