package com.hypernexus.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hypernexus.data.ConfigShareCodec
import com.hypernexus.data.DecodeConfigResult
import com.hypernexus.data.GameProfile
import com.hypernexus.data.NexusSettings
import com.hypernexus.data.SharedConfigData
import com.hypernexus.ui.theme.AppStrings
import com.hypernexus.ui.theme.LocalAppStrings

@Composable
fun ShareConfigDialog(
    settings: NexusSettings,
    gameProfiles: Map<String, GameProfile> = emptyMap(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings = LocalAppStrings.current
    // El código global ahora también trae los perfiles por juego.
    val code = remember(settings, gameProfiles) { ConfigShareCodec.encode(settings, gameProfiles) }

    GlassDialog(onDismissRequest = onDismiss) {
        Text(strings.shareConfigTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(strings.shareConfigDesc, color = Color(0xFFB0B0B5), fontSize = 13.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(Color(0xFF0F0F12), RoundedCornerShape(10.dp))
                .padding(12.dp)
        ) {
            Text(
                text = code,
                color = Color(0xFF30D158),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(code))
                    Toast.makeText(context, strings.shareCopiedToast, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, Color(0xFF007AFF))
            ) {
                Text(strings.copyBtn, color = Color(0xFF007AFF))
            }
            Button(
                onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Mi configuración HyperNexus v2.1:\n$code")
                    }
                    context.startActivity(Intent.createChooser(sendIntent, strings.shareBtn))
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
            ) {
                Text(strings.shareBtn, fontWeight = FontWeight.Bold)
            }
        }
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.cancelBtn, color = Color(0xFF8E8E93))
        }
    }
}

@Composable
fun SearchConfigDialog(
    onApply: (SharedConfigData) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var inputCode by remember { mutableStateOf("") }

    val decodedResult = remember(inputCode) {
        if (inputCode.isBlank()) null else ConfigShareCodec.decode(inputCode)
    }

    GlassDialog(onDismissRequest = onDismiss, heightFraction = null) {
        Text(strings.searchConfigTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = inputCode,
            onValueChange = { inputCode = it },
            placeholder = { Text(strings.searchConfigHint, color = Color(0xFF636366), fontSize = 12.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF007AFF),
                unfocusedBorderColor = Color(0xFF2C2C2E)
            ),
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (decodedResult) {
                is DecodeConfigResult.Success -> {
                    Text(strings.previewWillActivate, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    decodedResult.config.toReadableList(strings).forEach { line ->
                        Text("• $line", color = Color(0xFF30D158), fontSize = 11.sp)
                    }
                }
                DecodeConfigResult.InvalidCode -> {
                    Text(strings.invalidCodeError, color = Color(0xFFFF453A), fontSize = 12.sp)
                }
                DecodeConfigResult.NewerVersionRequired -> {
                    Text(strings.newerVersionError, color = Color(0xFFFF9500), fontSize = 12.sp)
                }
                null -> {}
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                val res = decodedResult as? DecodeConfigResult.Success
                if (res != null) {
                    onApply(res.config)
                    onDismiss()
                }
            },
            enabled = decodedResult is DecodeConfigResult.Success,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158))
        ) {
            Text(strings.applyConfigBtn, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        ) {
            Text(strings.cancelBtn, color = Color.White)
        }
    }
}

/**
 * Vista previa de "Esto va a activar" en el idioma de la app. Antes vivía
 * en la capa de datos con los textos en español fijo; ahora se construye
 * aquí, donde sí hay acceso a los strings traducidos.
 */
private fun SharedConfigData.toReadableList(strings: AppStrings): List<String> = buildList {
    if (refreshRate > 0) add(strings.previewHz.format(refreshRate))
    windowScale?.let { add(strings.previewWinAnim.format(if (it == 0f) "0x" else "${it}x")) }
    transitionScale?.let { add(strings.previewTransAnim.format(if (it == 0f) "0x" else "${it}x")) }
    animatorScale?.let { add(strings.previewAnimAnim.format(if (it == 0f) "0x" else "${it}x")) }
    if (disableHwOverlays) add(strings.previewNoOverlays)
    if (hwuiEglOptimized) add(strings.previewHwuiEgl)
    if (fixedPerformanceMode) add(strings.previewFixedPerf)
    if (compositionType.isNotBlank() && compositionType != "default") add(strings.previewComposition.format(compositionType.uppercase()))
    if (graphicsRenderer.isNotBlank() && graphicsRenderer != "default") add(strings.previewRenderer.format(graphicsRenderer))
    if (sfHardwareAccel) add(strings.previewSfAccel)
    if (fluidGraphics) add(strings.previewFluid)
    if (zramGamer) add(strings.previewZram)
    if (thresholdRamPurger) add(strings.previewRamPurger)
    if (privateDnsEnabled) add(strings.previewDns)
    if (dohAntiThrottling) add(strings.previewDoh)
    // Packs inteligentes.
    if (packDeepRest) add(strings.packDeepRestTitle + " (" + packDeepRestLevel + ")")
    if (packSilence) add(strings.packSilenceTitle + " (" + packSilenceDelayMinutes + " min)")
    if (packExtremeSaver) add(strings.packExtremeSaverTitle)
    if (packSmartCleanup) add(strings.packCleanTitle)
    if (packSilentPrivacy) add(strings.packPrivacyTitle)
    if (packBatteryHunter) add(strings.packBatteryHunterTitle + " (" + packBatteryHunterSensitivity + ")")
    if (multitaskMode != "balanced") add("Multitarea: " + multitaskMode)
    // Zona avanzada.
    if (advancedBloatware) add(strings.advancedBloatTitle)
    if (advancedGoogleAds) add(strings.advancedGoogleAdsTitle)
    if (advancedGmsDoze) add(strings.advancedGmsDozeTitle)
    if (advancedAnalytics) add(strings.advancedAnalyticsTitle)
    if (advancedLightUi) add(strings.advancedLightUiTitle)
    gameProfiles.forEach { (pkg, profile) ->
        val shortName = pkg.substringAfterLast(".")
        val res = if (profile.resolution == "auto") strings.autoOption else profile.resolution
        val hz = if (profile.hz == 0) strings.autoOption else "${profile.hz}Hz"
        val fps = if (profile.fps == 0) strings.autoOption else "${profile.fps} FPS"
        add(strings.previewGame.format(shortName, res, hz, fps))
    }
    if (isEmpty()) add(strings.previewEmpty)
}
