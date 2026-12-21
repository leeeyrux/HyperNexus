package com.hypernexus.data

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
    val gameProfiles: Map<String, GameProfile> = emptyMap(),
    // ===== Packs inteligentes (Rendimiento, debajo de todo) =====
    val packDeepRest: Boolean = false,
    val packDeepRestLevel: String = "soft",
    val packSilence: Boolean = false,
    val packSilenceDelayMinutes: Int = 5,
    val packExtremeSaver: Boolean = false,
    val packSmartCleanup: Boolean = false,
    val packSilentPrivacy: Boolean = false,
    val packBatteryHunter: Boolean = false,
    val packBatteryHunterSensitivity: String = "normal",
    val multitaskMode: String = "balanced",
    // ===== Zona avanzada (Experimental > Modo avanzado) =====
    val advancedBloatware: Boolean = false,
    val advancedGoogleAds: Boolean = false,
    val advancedGmsDoze: Boolean = false,
    val advancedAnalytics: Boolean = false,
    val advancedLightUi: Boolean = false
)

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
            // Packs inteligentes (solo se guarda lo que difiere del default).
            if (settings.packDeepRest) put("pr", 1)
            if (settings.packDeepRestLevel != "soft") put("prl", settings.packDeepRestLevel)
            if (settings.packSilence) put("si", 1)
            if (settings.packSilenceDelayMinutes != 5) put("sid", settings.packSilenceDelayMinutes)
            if (settings.packExtremeSaver) put("es", 1)
            if (settings.packSmartCleanup) put("sc", 1)
            if (settings.packSilentPrivacy) put("sp", 1)
            if (settings.packBatteryHunter) put("bh", 1)
            if (settings.packBatteryHunterSensitivity != "normal") put("bhs", settings.packBatteryHunterSensitivity)
            if (settings.multitaskMode != "balanced") put("mt", settings.multitaskMode)
            // Zona avanzada.
            if (settings.advancedBloatware) put("ab", 1)
            if (settings.advancedGoogleAds) put("ag", 1)
            if (settings.advancedGmsDoze) put("ad", 1)
            if (settings.advancedAnalytics) put("aa", 1)
            if (settings.advancedLightUi) put("al", 1)
            // Perfiles por juego: mismo código global, ahora también trae los juegos.
            if (gameProfiles.isNotEmpty()) put("gp", GameProfileStore.toJsonArray(gameProfiles))
        }
        val encoded = java.util.Base64.getUrlEncoder().encodeToString(json.toString().toByteArray(Charsets.UTF_8))
        return "$PREFIX$encoded"
    }

    /**
     * Decodifica base64 URL-safe con la misma tolerancia que android.util.Base64
     * (acepta espacios y códigos sin padding). El cambio a java.util.Base64
     * mantiene el formato exacto, así los códigos viejos siguen funcionando,
     * y además el codec ya se puede probar en tests unitarios de JVM.
     */
    private fun decodeBase64Url(payload: String): ByteArray {
        val cleaned = payload.filterNot { it.isWhitespace() }
        val padded = cleaned + "=".repeat((4 - cleaned.length % 4) % 4)
        return java.util.Base64.getUrlDecoder().decode(padded)
    }

    fun decode(rawCode: String): DecodeConfigResult {
        val trimmed = rawCode.trim()
        if (!trimmed.startsWith(PREFIX)) return DecodeConfigResult.InvalidCode
        return try {
            val payload = trimmed.removePrefix(PREFIX)
            val jsonStr = String(decodeBase64Url(payload), Charsets.UTF_8)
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
                    // Packs inteligentes (default false / "soft" / 5 / "normal" / "balanced" para códigos viejos).
                    packDeepRest = json.optInt("pr", 0) == 1,
                    packDeepRestLevel = json.optString("prl", "soft"),
                    packSilence = json.optInt("si", 0) == 1,
                    packSilenceDelayMinutes = json.optInt("sid", 5),
                    packExtremeSaver = json.optInt("es", 0) == 1,
                    packSmartCleanup = json.optInt("sc", 0) == 1,
                    packSilentPrivacy = json.optInt("sp", 0) == 1,
                    packBatteryHunter = json.optInt("bh", 0) == 1,
                    packBatteryHunterSensitivity = json.optString("bhs", "normal"),
                    multitaskMode = json.optString("mt", "balanced"),
                    // Zona avanzada.
                    advancedBloatware = json.optInt("ab", 0) == 1,
                    advancedGoogleAds = json.optInt("ag", 0) == 1,
                    advancedGmsDoze = json.optInt("ad", 0) == 1,
                    advancedAnalytics = json.optInt("aa", 0) == 1,
                    advancedLightUi = json.optInt("al", 0) == 1,
                    // Códigos viejos no traen "gp": queda vacío y no cambia nada.
                    gameProfiles = json.optJSONArray("gp")?.let { GameProfileStore.fromJsonArray(it) } ?: emptyMap()
                )
            )
        } catch (_: Exception) {
            DecodeConfigResult.InvalidCode
        }
    }
}
