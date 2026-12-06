package com.hypernexus.data

import android.util.Base64
import org.json.JSONObject

sealed class DecodeConfigResult {
    data class Success(val config: SharedConfigData) : DecodeConfigResult()
    data object InvalidCode : DecodeConfigResult()
    data object NewerVersionRequired : DecodeConfigResult()
}

data class SharedConfigData(
    val version: Int,
    val refreshRate: Int,
    val windowScale: Float?,
    val transitionScale: Float?,
    val animatorScale: Float?,
    val disableHwOverlays: Boolean,
    val hwuiEglOptimized: Boolean,
    val fixedPerformanceMode: Boolean,
    val compositionType: String,
    val graphicsRenderer: String,
    val sfHardwareAccel: Boolean,
    val fluidGraphics: Boolean,
    val zramGamer: Boolean,
    val thresholdRamPurger: Boolean,
    val privateDnsEnabled: Boolean,
    val dohAntiThrottling: Boolean,
    /** Perfiles por juego (puede venir vacío en códigos viejos). */
    val gameProfiles: Map<String, GameProfile> = emptyMap()
) {
    fun toReadableList(): List<String> = buildList {
        if (refreshRate > 0) add("Hz de Pantalla: ${refreshRate}Hz")
        windowScale?.let { add("Animación Ventanas: ${if (it == 0f) "0x" else "${it}x"}") }
        transitionScale?.let { add("Animación Transición: ${if (it == 0f) "0x" else "${it}x"}") }
        animatorScale?.let { add("Animación General: ${if (it == 0f) "0x" else "${it}x"}") }
        if (disableHwOverlays) add("GPU Directa (sin capas)")
        if (hwuiEglOptimized) add("Optimización Extrema HWUI / EGL")
        if (fixedPerformanceMode) add("Rendimiento Fijo (Android 11+)")
        if (compositionType.isNotBlank() && compositionType != "default") add("Dibujo de Pantalla: ${compositionType.uppercase()}")
        if (graphicsRenderer.isNotBlank() && graphicsRenderer != "default") add("Renderizado: $graphicsRenderer")
        if (sfHardwareAccel) add("Aceleración Hardware (SF)")
        if (fluidGraphics) add("Gráficos Fluidos (VSync)")
        if (zramGamer) add("ZRAM para Juegos")
        if (thresholdRamPurger) add("Limpieza Auto (RAM < 15%)")
        if (privateDnsEnabled) add("DNS Privado Rápido (1.1.1.1)")
        if (dohAntiThrottling) add("Anti-Lentitud Red (DoH)")
        gameProfiles.forEach { (pkg, profile) ->
            val shortName = pkg.substringAfterLast(".")
            val res = if (profile.resolution == "auto") "Auto" else profile.resolution
            val hz = if (profile.hz == 0) "Auto" else "${profile.hz}Hz"
            val fps = if (profile.fps == 0) "Auto" else "${profile.fps} FPS"
            add("Juego $shortName: $res, $hz, $fps")
        }
        if (isEmpty()) add("Configuración base (sin tweaks activos)")
    }
}

object ConfigShareCodec {
    private const val CURRENT_FORMAT_VERSION = 2
    private const val PREFIX = "HN2:"

    fun encode(settings: NexusSettings, gameProfiles: Map<String, GameProfile> = emptyMap()): String {
        val json = JSONObject().apply {
            put("v", CURRENT_FORMAT_VERSION)
            put("hz", settings.refreshRate)
            settings.windowScale?.let { put("ws", it.toDouble()) }
            settings.transitionScale?.let { put("ts", it.toDouble()) }
            settings.animatorScale?.let { put("as", it.toDouble()) }
            if (settings.disableHwOverlays) put("hw", 1)
            if (settings.hwuiEglOptimized) put("eg", 1)
            if (settings.fixedPerformanceMode) put("fp", 1)
            settings.compositionType?.takeIf { it.isNotBlank() }?.let { put("ct", it) }
            settings.graphicsRenderer?.takeIf { it.isNotBlank() }?.let { put("gr", it) }
            if (settings.sfHardwareAccel) put("sf", 1)
            if (settings.fluidGraphics) put("fg", 1)
            if (settings.zramGamer) put("zr", 1)
            if (settings.thresholdRamPurger) put("rm", 1)
            if (settings.privateDnsEnabled) put("dn", 1)
            if (settings.dohAntiThrottling) put("dh", 1)
            // Perfiles por juego: mismo código global, ahora también trae los juegos.
            if (gameProfiles.isNotEmpty()) put("gp", GameProfileStore.toJsonArray(gameProfiles))
        }
        val encoded = Base64.encodeToString(json.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
        return "$PREFIX$encoded"
    }

    fun decode(rawCode: String): DecodeConfigResult {
        val trimmed = rawCode.trim()
        if (!trimmed.startsWith(PREFIX)) return DecodeConfigResult.InvalidCode
        return try {
            val payload = trimmed.removePrefix(PREFIX)
            val jsonStr = String(Base64.decode(payload, Base64.NO_WRAP or Base64.URL_SAFE), Charsets.UTF_8)
            val json = JSONObject(jsonStr)
            val version = json.optInt("v", 0)
            if (version <= 0) return DecodeConfigResult.InvalidCode
            if (version > CURRENT_FORMAT_VERSION) return DecodeConfigResult.NewerVersionRequired

            DecodeConfigResult.Success(
                SharedConfigData(
                    version = version,
                    refreshRate = json.optInt("hz", 0),
                    windowScale = if (json.has("ws")) json.optDouble("ws", 1.0).toFloat() else null,
                    transitionScale = if (json.has("ts")) json.optDouble("ts", 1.0).toFloat() else null,
                    animatorScale = if (json.has("as")) json.optDouble("as", 1.0).toFloat() else null,
                    disableHwOverlays = json.optInt("hw", 0) == 1,
                    hwuiEglOptimized = json.optInt("eg", 0) == 1,
                    fixedPerformanceMode = json.optInt("fp", 0) == 1,
                    compositionType = json.optString("ct", "default"),
                    graphicsRenderer = json.optString("gr", "default"),
                    sfHardwareAccel = json.optInt("sf", 0) == 1,
                    fluidGraphics = json.optInt("fg", 0) == 1,
                    zramGamer = json.optInt("zr", 0) == 1,
                    thresholdRamPurger = json.optInt("rm", 0) == 1,
                    privateDnsEnabled = json.optInt("dn", 0) == 1,
                    dohAntiThrottling = json.optInt("dh", 0) == 1,
                    // Códigos viejos no traen "gp": queda vacío y no cambia nada.
                    gameProfiles = json.optJSONArray("gp")?.let { GameProfileStore.fromJsonArray(it) } ?: emptyMap()
                )
            )
        } catch (_: Exception) {
            DecodeConfigResult.InvalidCode
        }
    }
}
