package com.hypernexus.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests del código para compartir/buscar configuración (HN2:).
 * Son funciones puras (JSON + base64), así que corren en la JVM sin
 * necesidad de un teléfono ni de Robolectric.
 */
class ConfigShareCodecTest {

    private fun sampleSettings() = NexusSettings(
        refreshRate = 120,
        windowScale = 0.5f,
        transitionScale = 0f,
        animatorScale = 1f,
        disableHwOverlays = true,
        hwuiEglOptimized = true,
        fixedPerformanceMode = false,
        compositionType = "gpu",
        graphicsRenderer = "vulkan",
        sfHardwareAccel = true,
        fluidGraphics = true,
        zramGamer = true,
        thresholdRamPurger = true,
        privateDnsEnabled = true,
        dohAntiThrottling = true,
        // Packs inteligentes y zona avanzada (deben viajar en el código).
        packDeepRest = true,
        packDeepRestLevel = "strong",
        packSilence = true,
        packSilenceDelayMinutes = 15,
        packExtremeSaver = true,
        packSmartCleanup = true,
        packSilentPrivacy = true,
        packBatteryHunter = true,
        packBatteryHunterSensitivity = "high",
        multitaskMode = "ram",
        advancedBloatware = true,
        advancedGoogleAds = true,
        advancedGmsDoze = true,
        advancedAnalytics = true,
        advancedLightUi = true
    )

    private fun codeFor(json: JSONObject): String =
        "HN2:" + java.util.Base64.getUrlEncoder()
            .encodeToString(json.toString().toByteArray(Charsets.UTF_8))

    @Test
    fun encodeDecodeRoundTrip_keepsAllSettings() {
        val code = ConfigShareCodec.encode(sampleSettings())
        val result = ConfigShareCodec.decode(code)
        assertTrue(result is DecodeConfigResult.Success)
        val config = (result as DecodeConfigResult.Success).config
        assertEquals(120, config.refreshRate)
        assertEquals(0.5f, config.windowScale ?: -1f, 0.001f)
        assertEquals(0f, config.transitionScale ?: -1f, 0.001f)
        assertEquals(1f, config.animatorScale ?: -1f, 0.001f)
        assertTrue(config.disableHwOverlays)
        assertTrue(config.hwuiEglOptimized)
        assertEquals("gpu", config.compositionType)
        assertEquals("vulkan", config.graphicsRenderer)
        assertTrue(config.sfHardwareAccel)
        assertTrue(config.fluidGraphics)
        assertTrue(config.zramGamer)
        assertTrue(config.thresholdRamPurger)
        assertTrue(config.privateDnsEnabled)
        assertTrue(config.dohAntiThrottling)
        // Packs inteligentes y zona avanzada viajan en el código.
        assertTrue(config.packDeepRest)
        assertEquals("strong", config.packDeepRestLevel)
        assertTrue(config.packSilence)
        assertEquals(15, config.packSilenceDelayMinutes)
        assertTrue(config.packExtremeSaver)
        assertTrue(config.packSmartCleanup)
        assertTrue(config.packSilentPrivacy)
        assertTrue(config.packBatteryHunter)
        assertEquals("high", config.packBatteryHunterSensitivity)
        assertEquals("ram", config.multitaskMode)
        assertTrue(config.advancedBloatware)
        assertTrue(config.advancedGoogleAds)
        assertTrue(config.advancedGmsDoze)
        assertTrue(config.advancedAnalytics)
        assertTrue(config.advancedLightUi)
        assertTrue(config.gameProfiles.isEmpty())
    }

    @Test
    fun encodeDecodeRoundTrip_keepsGameProfiles() {
        val profile = GameProfile(
            resolution = "720p", hz = 120, fps = 90,
            dex2oat = true, cleanRam = true
        )
        val code = ConfigShareCodec.encode(
            NexusSettings(),
            mapOf("com.activision.callofduty.shooter" to profile)
        )
        val result = ConfigShareCodec.decode(code)
        assertTrue(result is DecodeConfigResult.Success)
        val profiles = (result as DecodeConfigResult.Success).config.gameProfiles
        assertEquals(1, profiles.size)
        val decoded = profiles["com.activision.callofduty.shooter"]!!
        assertEquals("720p", decoded.resolution)
        assertEquals(120, decoded.hz)
        assertEquals(90, decoded.fps)
        assertTrue(decoded.dex2oat)
        assertTrue(decoded.cleanRam)
    }

    @Test
    fun oldCodeWithoutGameProfiles_decodesWithEmptyProfiles() {
        val json = JSONObject().apply {
            put("v", 2)
            put("hz", 90)
        }
        val result = ConfigShareCodec.decode(codeFor(json))
        assertTrue(result is DecodeConfigResult.Success)
        val config = (result as DecodeConfigResult.Success).config
        assertEquals(90, config.refreshRate)
        assertTrue(config.gameProfiles.isEmpty())
    }

    @Test
    fun invalidCodes_returnInvalidCode() {
        assertTrue(ConfigShareCodec.decode("") is DecodeConfigResult.InvalidCode)
        assertTrue(ConfigShareCodec.decode("hola") is DecodeConfigResult.InvalidCode)
        assertTrue(ConfigShareCodec.decode("HN2:!!!") is DecodeConfigResult.InvalidCode)
        assertTrue(ConfigShareCodec.decode("HN2:") is DecodeConfigResult.InvalidCode)
        // Base64 válido pero contenido que no es JSON.
        val badJson = "HN2:" + java.util.Base64.getUrlEncoder()
            .encodeToString("esto no es json".toByteArray(Charsets.UTF_8))
        assertTrue(ConfigShareCodec.decode(badJson) is DecodeConfigResult.InvalidCode)
        // Versión 0 (sin versión).
        val v0 = JSONObject().apply { put("v", 0) }
        assertTrue(ConfigShareCodec.decode(codeFor(v0)) is DecodeConfigResult.InvalidCode)
    }

    @Test
    fun newerVersion_returnsNewerVersionRequired() {
        val json = JSONObject().apply { put("v", 99) }
        val result = ConfigShareCodec.decode(codeFor(json))
        assertTrue(result is DecodeConfigResult.NewerVersionRequired)
    }

    @Test
    fun codeWithoutPrefix_returnsInvalidCode() {
        val json = JSONObject().apply {
            put("v", 2)
            put("hz", 60)
        }
        val code = java.util.Base64.getUrlEncoder()
            .encodeToString(json.toString().toByteArray(Charsets.UTF_8))
        assertTrue(ConfigShareCodec.decode(code) is DecodeConfigResult.InvalidCode)
    }
}
