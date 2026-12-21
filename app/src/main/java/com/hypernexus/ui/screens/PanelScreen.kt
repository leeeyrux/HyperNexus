package com.hypernexus.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.R
import com.hypernexus.data.*
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.components.SessionCyberGlowEntranceWrapper
import com.hypernexus.ui.components.DeviceSpecsCard
import com.hypernexus.ui.components.GlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

data class PanelTelemetryState(
    val liveMetrics: LiveHardwareMetrics,
    val batteryData: BatteryTelemetry,
    val networkData: NetworkTelemetry
)

@Composable
fun PanelScreen(
    viewModel: HyperNexusViewModel,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    val context = LocalContext.current
    val strings = com.hypernexus.ui.theme.LocalAppStrings.current
    val hardwareMonitor = remember { HardwareMonitor(context) }
    val specs = remember { runCatching { hardwareMonitor.getStaticSpecs() }.getOrElse { DeviceStaticSpecs("", "", "", "") } }
    val glassEffectEnabled by remember(viewModel) {
        viewModel.uiState.map { it.glassEffectEnabled }.distinctUntilChanged()
    }.collectAsState(initial = false)

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            isResumed = event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                event == androidx.lifecycle.Lifecycle.Event.ON_START
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE ||
                event == androidx.lifecycle.Lifecycle.Event.ON_STOP
            ) isResumed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Telemetría cada 1 s solo con Panel visible y app en primer plano.
    // distinctUntilChanged evita recomponer si la lectura no cambió.
    val telemetryFlow = remember(isActive, isResumed) {
        flow {
            if (!isActive || !isResumed) return@flow
            while (true) {
                try {
                    val m = hardwareMonitor.getLiveMetrics()
                    val b = hardwareMonitor.getBatteryTelemetry()
                    val n = hardwareMonitor.getNetworkTelemetry()
                    emit(PanelTelemetryState(m, b, n))
                } catch (_: Throwable) {}
                delay(1000)
            }
        }.flowOn(Dispatchers.Default).conflate().distinctUntilChanged()
    }

    val telemetrySnapshot by telemetryFlow.collectAsState(initial = null)

    // Colores oficiales Electric Blue
    val electricBlue = Color(0xFF007AFF)
    val accentGreen = Color(0xFF00E676)

    // Supresor de recomposición de cadenas
    val ramUsedMb by remember { derivedStateOf { telemetrySnapshot?.liveMetrics?.usedRamMb ?: 0L } }
    val ramTotalMb by remember { derivedStateOf { telemetrySnapshot?.liveMetrics?.totalRamMb ?: 4096L } }
    val ramPercent by remember { derivedStateOf { telemetrySnapshot?.liveMetrics?.ramUsagePercent ?: 0 } }

    fun openBrowserUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, strings.panelNoBrowser, Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "panel_top_spacer") { Spacer(modifier = Modifier.statusBarsPadding().height(64.dp)) }
        // ORDEN 1: HEADER CON ENLACES SOCIALES
        item(key = "panel_header", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 0, itemKey = "panel_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val logoPainter = runCatching { painterResource(id = R.mipmap.ic_launcher) }
                            .getOrElse { runCatching { painterResource(id = R.drawable.ic_launcher) }.getOrNull() }

                        if (logoPainter != null) {
                            Image(
                                painter = logoPainter,
                                contentDescription = "HyperNexus Logo",
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(electricBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("HN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("HyperNexus", style = MaterialTheme.typography.headlineLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(strings.panelHubTitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF8E8E93))
                        }
                    }
                }
            }
        }

        item(key = "panel_social", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 1, itemKey = "panel_social") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Text(strings.panelChannelsTitle, style = MaterialTheme.typography.labelMedium, color = Color(0xFF8E8E93))
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SocialBadge(label = "Instagram", icon = Icons.Default.CameraAlt, color = Color(0xFFE1306C), modifier = Modifier.weight(1f)) {
                                openBrowserUrl("https://www.instagram.com/leeeyru.btw?mdxt=dG9ib3Fpb21lcHZl")
                            }
                            SocialBadge(label = "TikTok", icon = Icons.Default.MusicNote, color = Color.White, modifier = Modifier.weight(1f)) {
                                openBrowserUrl("https://www.tiktok.com/@leeeyrux?_r=1&_t=ZS-9B55y4Oskpo")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SocialBadge(label = "YouTube", icon = Icons.Default.PlayArrow, color = Color(0xFFFF003C), modifier = Modifier.weight(1f)) {
                                openBrowserUrl("https://youtube.com/@leeeyrux?si=IWXQrNuLM5Xasv2D")
                            }
                            SocialBadge(label = "Telegram", icon = Icons.Default.Send, color = Color(0xFF007AFF), modifier = Modifier.weight(1f)) {
                                openBrowserUrl("https://t.me/Leeeyrux_Nexus")
                            }
                        }
                    }
                }
            }
        }

        item(key = "panel_specs", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 2, itemKey = "panel_specs") {
                DeviceSpecsCard(specs = specs)
            }
        }

        // ORDEN 2: TELEMETRÍA DE CONECTIVIDAD EN VIVO (ICONO Y TOKEN ELECTRIC BLUE)
        item(key = "panel_network", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 3, itemKey = "panel_network") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wifi, null, tint = electricBlue, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.panelLiveTelemetry, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        val netData = telemetrySnapshot?.networkData
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(strings.panelPingLatency, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8E93))
                                val pingVal = netData?.pingMs ?: -1
                                Text(
                                    text = if (pingVal > 0) "$pingVal ms" else "-- ms",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (pingVal in 1..70) accentGreen else Color(0xFFFF9500),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(strings.panelSignalPower, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8E93))
                                Text(netData?.signalStrengthDbm ?: "- dBm", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(strings.panelLinkType, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8E93))
                                Text(netData?.connectionType ?: "Verificando...", style = MaterialTheme.typography.titleMedium, color = electricBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ORDEN 3: TELEMETRÍA ENERGÉTICA DE BATERÍA (MV, MA, SALUD Y TECNOLOGÍA)
        item(key = "panel_battery", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 4, itemKey = "panel_battery") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BatteryChargingFull, null, tint = accentGreen, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.panelBatteryTelemetry, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        telemetrySnapshot?.batteryData?.let { b ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TelemetryField(label = "Nivel / Estado", value = "${b.levelPercent}% | ${b.status}")
                                TelemetryField(label = "Salud de Celdas", value = b.health)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TelemetryField(label = "Tensión Exacta", value = "${b.voltageMv} mV")
                                TelemetryField(label = "Amperaje Instantáneo", value = "${b.currentAmperageMa} mA")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TelemetryField(label = "Tecnología Química", value = b.technology)
                                TelemetryField(label = "Capacidad Máx.", value = "4,500 - 5,000 mAh")
                            }
                        } ?: Text(strings.panelLoadingSensors, color = Color(0xFF8E8E93), fontSize = 12.sp)
                    }
                }
            }
        }

        // ORDEN 4: MEMORIA RAM (TARJETA SÓLIDA NATIVA CON BARRA VERDE)
        item(key = "panel_ram", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 5, itemKey = "panel_ram") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, null, tint = electricBlue, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.panelRamTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$ramUsedMb MB / $ramTotalMb MB",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF8E8E93)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = (ramPercent / 100f).coerceIn(0f, 1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (ramPercent > 85) Color(0xFFFF003C) else accentGreen,
                                trackColor = Color(0xFF2C2C2E)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$ramPercent% en uso", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8E93))
                        }
                    }
                }
            }
        }

        // ORDEN 5: FRECUENCIAS DEL CPU (8 NÚCLEOS CORE #0 A CORE #7 EN EL FONDO ABSOLUTO)
        item(key = "panel_cpu", contentType = "premium_node") {
            SessionCyberGlowEntranceWrapper(index = 6, itemKey = "panel_cpu") {
                GlassCard(glassEnabled = glassEffectEnabled) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, null, tint = accentGreen, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                val count = telemetrySnapshot?.liveMetrics?.cores?.size?.takeIf { it > 0 } ?: 8
                                Text(
                                    text = "Frecuencias del CPU - $count núcleos activos",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Lectura en tiempo real por clúster (0-7)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        val cores = telemetrySnapshot?.liveMetrics?.cores.takeIf { !it.isNullOrEmpty() }
                            ?: (0..7).map { CoreFrequency(it, 0, 0) }

                        cores.chunked(2).forEach { rowCores ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowCores.forEach { core ->
                                    val loadRatio = if (core.maxMhz > 0 && core.currentMhz > 0) {
                                        (core.currentMhz.toFloat() / core.maxMhz.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                    val barColor = when {
                                        loadRatio > 0.80f -> Color(0xFFFF3B30).copy(alpha = 0.45f)
                                        loadRatio > 0.50f -> Color(0xFFFF9500).copy(alpha = 0.40f)
                                        loadRatio > 0f -> Color(0xFF30D158).copy(alpha = 0.35f)
                                        else -> Color.Transparent
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF2C2C2E))
                                    ) {
                                        if (loadRatio > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .fillMaxWidth(loadRatio)
                                                    .background(barColor)
                                            )
                                        }
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Core #${core.coreIndex}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFB0B0B5)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            val mhzText = if (core.currentMhz > 0) "${core.currentMhz} MHz" else "En espera"
                                            Text(
                                                text = mhzText,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (core.currentMhz > 0) Color.White else Color(0xFF636366),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (rowCores.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }
}

@Composable
private fun SocialBadge(label: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2C2C2E))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TelemetryField(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF8E8E93))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}
