package com.hypernexus.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests de los perfiles por juego y su almacenamiento JSON.
 * Funciones puras (org.json), corren en la JVM sin teléfono.
 */
class GameProfileTest {

    @Test
    fun jsonRoundTrip_keepsAllFields() {
        val profile = GameProfile(
            resolution = "720p", hz = 120, fps = 90, dex2oat = true,
            animations = "0.5x", vpnGaming = true, doh = true, cleanRam = true,
            graphicsEngine = "angle", gameDriver = "remove", applyOnLaunch = false
        )
        val restored = GameProfile.fromJson(profile.toJson())
        assertEquals(profile, restored)
    }

    @Test
    fun fromJson_emptyObject_returnsDefaults() {
        val profile = GameProfile.fromJson(JSONObject())
        assertEquals("auto", profile.resolution)
        assertEquals(0, profile.hz)
        assertEquals(0, profile.fps)
        assertFalse(profile.dex2oat)
        assertEquals("auto", profile.animations)
        assertFalse(profile.vpnGaming)
        assertFalse(profile.doh)
        assertFalse(profile.cleanRam)
        assertEquals("default", profile.graphicsEngine)
        assertEquals("always", profile.gameDriver)
        assertTrue(profile.applyOnLaunch)
    }

    @Test
    fun fromJson_invalidValues_fallBackToDefaults() {
        val json = JSONObject().apply {
            put("res", "4k")
            put("hz", 999)
            put("fps", 33)
            put("anim", "3x")
            put("gfx", "nvidia")
            put("drv", "otro")
        }
        val profile = GameProfile.fromJson(json)
        assertEquals("auto", profile.resolution)
        assertEquals(0, profile.hz)
        assertEquals(0, profile.fps)
        assertEquals("auto", profile.animations)
        assertEquals("default", profile.graphicsEngine)
        assertEquals("always", profile.gameDriver)
    }

    @Test
    fun effectiveFps_autoIs120() {
        assertEquals(120, GameProfile(fps = 0).effectiveFps())
        assertEquals(90, GameProfile(fps = 90).effectiveFps())
        assertEquals(144, GameProfile(fps = 144).effectiveFps())
    }

    @Test
    fun downscaleFactor_720pIs08() {
        assertEquals(0.8f, GameProfile(resolution = "720p").downscaleFactor(), 0.001f)
        assertEquals(1.0f, GameProfile(resolution = "1080p").downscaleFactor(), 0.001f)
        assertEquals(1.0f, GameProfile(resolution = "auto").downscaleFactor(), 0.001f)
    }

    @Test
    fun storeSerializeParse_roundTrip() {
        val profiles = mapOf(
            "com.activision.callofduty.shooter" to GameProfile(resolution = "720p", hz = 120, fps = 90),
            "com.dts.freefireth" to GameProfile(resolution = "1080p", hz = 60, dex2oat = true)
        )
        val restored = GameProfileStore.parse(GameProfileStore.serialize(profiles))
        assertEquals(profiles, restored)
    }

    @Test
    fun storeParse_emptyOrInvalid_returnsEmptyMap() {
        assertTrue(GameProfileStore.parse("").isEmpty())
        assertTrue(GameProfileStore.parse("   ").isEmpty())
        assertTrue(GameProfileStore.parse("esto no es json").isEmpty())
        assertTrue(GameProfileStore.parse("{}").isEmpty())
    }
}
