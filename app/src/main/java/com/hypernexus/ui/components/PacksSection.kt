package com.hypernexus.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.ui.HyperNexusViewModel
import com.hypernexus.ui.theme.LocalAppStrings
import org.json.JSONObject

@Composable
fun SmartPacksSection(viewModel: HyperNexusViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val state by viewModel.packState.collectAsState()
    PackMessageToasts(viewModel)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(
                strings.packsTitle,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(strings.packsSubtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
        }

        IOSSwitchTile(
            title = strings.packDeepRestTitle,
            subtitle = strings.packDeepRestSubtitle,
            checked = state.packDeepRest,
            onCheckedChange = { viewModel.togglePack("deep_rest", it) }
        )
        PackChoiceRow(
            options = listOf(
                "soft" to strings.packLevelSoft,
                "strong" to strings.packLevelStrong
            ),
            selected = state.packDeepRestLevel,
            onSelected = { viewModel.setPackDeepRestLevel(it) }
        )
        IOSSwitchTile(
            title = strings.packSilenceTitle,
            subtitle = strings.packSilenceSubtitle,
            checked = state.packSilence,
            onCheckedChange = { viewModel.togglePack("silence", it) }
        )
        Text(strings.packSilenceDelayTitle, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        PackChoiceRow(
            options = listOf(
                "0" to strings.packDelayImmediate,
                "5" to strings.packDelay5,
                "15" to strings.packDelay15,
                "30" to strings.packDelay30
            ),
            selected = state.packSilenceDelayMinutes.toString(),
            onSelected = { viewModel.setPackSilenceDelay(it.toIntOrNull() ?: 5) }
        )
        Text(strings.packSilenceWatcherNote, color = Color(0xFF8E8E93), fontSize = 11.sp)
        IOSSwitchTile(
            title = strings.packExtremeSaverTitle,
            subtitle = strings.packExtremeSaverSubtitle,
            checked = state.packExtremeSaver,
            onCheckedChange = { viewModel.togglePack("extreme_saver", it) }
        )
        IOSSwitchTile(
            title = strings.packCleanTitle,
            subtitle = strings.packCleanSubtitle,
            checked = state.packSmartCleanup,
            onCheckedChange = { viewModel.togglePack("smart_cleanup", it) }
        )
        IOSSwitchTile(
            title = strings.packPrivacyTitle,
            subtitle = strings.packPrivacySubtitle,
            checked = state.packSilentPrivacy,
            onCheckedChange = { viewModel.togglePack("silent_privacy", it) }
        )
        IOSSwitchTile(
            title = strings.packBatteryHunterTitle,
            subtitle = strings.packBatteryHunterSubtitle,
            checked = state.packBatteryHunter,
            onCheckedChange = { viewModel.togglePack("battery_hunter", it) }
        )

        Text(strings.packCleanScheduledNote, color = Color(0xFF8E8E93), fontSize = 11.sp)
        Text(strings.packBatteryHunterSensitivity, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        PackChoiceRow(
            options = listOf(
                "low" to strings.packSensitivityLow,
                "normal" to strings.packSensitivityNormal,
                "high" to strings.packSensitivityHigh
            ),
            selected = state.packBatteryHunterSensitivity,
            onSelected = { viewModel.setBatteryHunterSensitivity(it) }
        )
        TextButton(onClick = { viewModel.undoBatteryHunter() }) {
            Text(strings.packBatteryHunterUndo, color = Color(0xFF007AFF), fontSize = 12.sp)
        }
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    strings.packCompactTitle,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(strings.packCompactSubtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
                Button(
                    onClick = {
                        viewModel.compactBackgroundNow { result ->
                            val message = if (result.success) {
                                strings.packResultApplied.format(result.applied, result.total)
                            } else {
                                strings.packResultFailed
                            }
                            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                ) {
                    Text(strings.packCompactAction, fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    strings.packMultitaskTitle,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Text(strings.packMultitaskSubtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
                PackChoiceRow(
                    options = listOf(
                        "ram" to strings.packMultitaskRam,
                        "balanced" to strings.packMultitaskBalanced,
                        "apps" to strings.packMultitaskApps
                    ),
                    selected = state.multitaskMode,
                    onSelected = { viewModel.setMultitaskMode(it) }
                )
            }
        }

        PackHistoryText(state.packHistoryJson)
    }
}

@Composable
fun AdvancedZoneSection(
    viewModel: HyperNexusViewModel,
    onOpenTerminal: () -> Unit = {},
    onOpenModules: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val state by viewModel.packState.collectAsState()
    var expanded by remember { mutableStateOf(false) }
    var pendingId by remember { mutableStateOf<String?>(null) }
    var pendingTitle by remember { mutableStateOf("") }
    var showSwitchInfo by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun requestToggle(id: String, title: String, enable: Boolean) {
        if (enable) {
            pendingId = id
            pendingTitle = title
        } else {
            viewModel.togglePack(id, false)
        }
    }

    GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        strings.advancedZoneTitle,
                        color = Color(0xFFFFD60A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(strings.advancedZoneSubtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
                }
                Text(
                    if (expanded) strings.advancedHide else strings.advancedShow,
                    color = Color(0xFF007AFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (expanded) {
                Text(strings.advancedZoneWarning, color = Color(0xFFFFD60A), fontSize = 12.sp)
                // v24: Terminal y Módulos viven aquí (salieron del bar).
                AdvancedNavRow(strings.tabTerminal, strings.advancedTerminalSubtitle, Icons.Default.Terminal, onOpenTerminal)
                AdvancedNavRow(strings.tabModules, strings.advancedModulesSubtitle, Icons.Default.Extension, onOpenModules)
                IOSSwitchTile(
                    title = strings.advancedBloatTitle,
                    subtitle = strings.advancedBloatSubtitle,
                    description = strings.descAdvBloatware,
                    effect = strings.effectAdvBloatware,
                    checked = state.advancedBloatware,
                    onCheckedChange = {
                        requestToggle("adv_bloatware", strings.advancedBloatTitle, it)
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.advancedBloatTitle, strings.descAdvBloatware + "\n\n" + strings.effectAdvBloatware) }
                )
                IOSSwitchTile(
                    title = strings.advancedGoogleAdsTitle,
                    subtitle = strings.advancedGoogleAdsSubtitle,
                    description = strings.descAdvGoogleAds,
                    effect = strings.effectAdvGoogleAds,
                    checked = state.advancedGoogleAds,
                    onCheckedChange = {
                        requestToggle("adv_google_ads", strings.advancedGoogleAdsTitle, it)
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.advancedGoogleAdsTitle, strings.descAdvGoogleAds + "\n\n" + strings.effectAdvGoogleAds) }
                )
                IOSSwitchTile(
                    title = strings.advancedGmsDozeTitle,
                    subtitle = strings.advancedGmsDozeSubtitle,
                    description = strings.descAdvGmsDoze,
                    effect = strings.effectAdvGmsDoze,
                    checked = state.advancedGmsDoze,
                    onCheckedChange = {
                        requestToggle("adv_gms_doze", strings.advancedGmsDozeTitle, it)
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.advancedGmsDozeTitle, strings.descAdvGmsDoze + "\n\n" + strings.effectAdvGmsDoze) }
                )
                IOSSwitchTile(
                    title = strings.advancedAnalyticsTitle,
                    subtitle = strings.advancedAnalyticsSubtitle,
                    description = strings.descAdvAnalytics,
                    effect = strings.effectAdvAnalytics,
                    checked = state.advancedAnalytics,
                    onCheckedChange = {
                        requestToggle("adv_analytics", strings.advancedAnalyticsTitle, it)
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.advancedAnalyticsTitle, strings.descAdvAnalytics + "\n\n" + strings.effectAdvAnalytics) }
                )
                IOSSwitchTile(
                    title = strings.advancedLightUiTitle,
                    subtitle = strings.advancedLightUiSubtitle,
                    description = strings.descAdvLightUi,
                    effect = strings.effectAdvLightUi,
                    checked = state.advancedLightUi,
                    onCheckedChange = {
                        requestToggle("adv_light_ui", strings.advancedLightUiTitle, it)
                    },
                    onInfoTap = { showSwitchInfo = Pair(strings.advancedLightUiTitle, strings.descAdvLightUi + "\n\n" + strings.effectAdvLightUi) }
                )
                PackHistoryText(state.packHistoryJson)
            }
        }
    }

    val id = pendingId
    if (id != null) {
        AlertDialog(
            onDismissRequest = { pendingId = null },
            containerColor = Color(0xFF141416),
            title = { Text(strings.advancedConfirmTitle, color = Color.White) },
            text = {
                Text(
                    strings.advancedConfirmText.format(pendingTitle),
                    color = Color(0xFFB0B0B5)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.togglePack(id, true)
                        pendingId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD60A))
                ) {
                    Text(strings.advancedConfirmYes, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingId = null }) {
                    Text(strings.cancelBtn, color = Color(0xFF8E8E93))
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
private fun PackChoiceRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelected: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (key, label) ->
            val isSelected = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color(0xFF007AFF) else Color(0xFF2C2C2E))
                    .clickable { onSelected(key) }
                    .padding(horizontal = 4.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun PackHistoryText(historyJson: String) {
    val strings = LocalAppStrings.current
    val latest = remember(historyJson) {
        try {
            val root = JSONObject(historyJson.ifBlank { "{}" })
            var best: JSONObject? = null
            var bestAt = 0L
            root.keys().forEach { key ->
                val item = root.optJSONObject(key)
                val at = item?.optLong("at", 0L) ?: 0L
                if (item != null && at >= bestAt) {
                    best = item
                    bestAt = at
                }
            }
            best
        } catch (_: Exception) {
            null
        }
    } ?: return

    val applied = latest.optInt("applied", 0)
    val total = latest.optInt("total", 0)
    val enabling = latest.optBoolean("enabling", true)
    val detail = latest.optString("detail", "")
    val base = if (total <= 0 || applied <= 0) {
        strings.packResultFailed
    } else if (enabling) {
        strings.packResultApplied.format(applied, total)
    } else {
        strings.packResultReverted.format(applied, total)
    }
    Column {
        Spacer(modifier = Modifier.height(2.dp))
        Text(strings.packHistoryTitle, color = Color(0xFF8E8E93), fontSize = 11.sp)
        Text(
            if (detail.isBlank()) base else "$base · $detail",
            color = Color(0xFFB0B0B5),
            fontSize = 12.sp
        )
    }
}

/** Escucha avisos de packs y los muestra como Toast en el hilo principal
 *  (LaunchedEffect corre en Main). Nunca Toast desde IO. */
@Composable
private fun PackMessageToasts(viewModel: HyperNexusViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.packMessages.collect { key ->
            val message = when {
                key == "saved_need_shizuku" -> strings.packSavedNeedShizuku
                key == "multitask_applied" -> strings.packMultitaskApplied
                key.startsWith("applied:") -> {
                    val p = key.split(":")
                    strings.packResultApplied.format(p.getOrNull(1)?.toIntOrNull() ?: 0, p.getOrNull(2)?.toIntOrNull() ?: 0)
                }
                key.startsWith("reverted:") -> {
                    val p = key.split(":")
                    strings.packResultReverted.format(p.getOrNull(1)?.toIntOrNull() ?: 0, p.getOrNull(2)?.toIntOrNull() ?: 0)
                }
                else -> null
            }
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun AdvancedNavRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2C2C2E))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF3A3A3C)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = Color(0xFF8E8E93), fontSize = 12.sp)
            }
        }
        Text("›", color = Color(0xFF8E8E93), fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}
