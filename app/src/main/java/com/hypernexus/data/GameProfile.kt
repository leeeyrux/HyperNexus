package com.hypernexus.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Perfil por juego con claves neutras (sin idioma), para que el perfil
 * guardado siga valiendo aunque el usuario cambie de idioma.
 *
 * resolution: "auto" | "720p" | "1080p"
 * hz: 0 = Auto | 60 | 90 | 120 | 144
 * fps: 0 = Auto | 60 | 90 | 120 | 144
 * animations: "auto" | "0x" | "0.5x" | "1x"
 * graphicsEngine: "default" | "angle" | "original"
 * gameDriver: "always" | "original" | "angle" | "remove"
 */
data class GameProfile(
    val resolution: String = "auto",
    val hz: Int = 0,
    val fps: Int = 0,
    val dex2oat: Boolean = false,
    val animations: String = "auto",
    val vpnGaming: Boolean = false,
    val doh: Boolean = false,
    val cleanRam: Boolean = false,
    val graphicsEngine: String = "default",
    val gameDriver: String = "always",
    val renderScale: Int = 100,
    val priorityMode: Boolean = false,
    val compactBeforePlay: Boolean = false,
    val doNotDisturb: Boolean = false,
    val keepScreenOn: Boolean = false,
    val lockRotation: Boolean = false,
    val applyOnLaunch: Boolean = true
) {
    /**
     * Escala efectiva: combina resolución histórica y renderScale explícito.
     * renderScale=100 es el valor por defecto y NO debe tapar 720p (0.8).
     * Si ambos reducen, gana la reducción menor (más baja) para no perder
     * ninguna de las dos intenciones del perfil.
     */
    fun downscaleFactor(): Float {
        val resolutionFactor = if (resolution == "720p") 0.8f else 1.0f
        val explicitFactor = if (renderScale in listOf(50, 60, 70, 80, 90)) {
            renderScale / 100f
        } else {
            1.0f
        }
        return minOf(resolutionFactor, explicitFactor)
    }

    /** FPS objetivo real que se aplica (Auto = 120). */
    fun effectiveFps(): Int = if (fps == 0) 120 else fps

    fun toJson(): JSONObject = JSONObject().apply {
        put("res", resolution)
        put("hz", hz)
        put("fps", fps)
        if (dex2oat) put("dex", 1)
        put("anim", animations)
        if (vpnGaming) put("vpn", 1)
        if (doh) put("doh", 1)
        if (cleanRam) put("ram", 1)
        put("gfx", graphicsEngine)
        put("drv", gameDriver)
        if (renderScale != 100) put("rs", renderScale)
        if (priorityMode) put("pri", 1)
        if (compactBeforePlay) put("cmp", 1)
        if (doNotDisturb) put("dnd", 1)
        if (keepScreenOn) put("scr", 1)
        if (lockRotation) put("rot", 1)
        if (!applyOnLaunch) put("apl", 0)
    }

    companion object {
        fun fromJson(json: JSONObject): GameProfile = GameProfile(
            resolution = json.optString("res", "auto").takeIf { it in listOf("auto", "720p", "1080p") } ?: "auto",
            hz = json.optInt("hz", 0).takeIf { it in listOf(0, 60, 90, 120, 144) } ?: 0,
            fps = json.optInt("fps", 0).takeIf { it in listOf(0, 60, 90, 120, 144) } ?: 0,
            dex2oat = json.optInt("dex", 0) == 1,
            animations = json.optString("anim", "auto").takeIf { it in listOf("auto", "0x", "0.5x", "1x") } ?: "auto",
            vpnGaming = json.optInt("vpn", 0) == 1,
            doh = json.optInt("doh", 0) == 1,
            cleanRam = json.optInt("ram", 0) == 1,
            graphicsEngine = json.optString("gfx", "default").takeIf { it in listOf("default", "angle", "original") } ?: "default",
            gameDriver = json.optString("drv", "always").takeIf { it in listOf("always", "original", "angle", "remove") } ?: "always",
            renderScale = json.optInt("rs", 100).takeIf { it in listOf(50, 60, 70, 80, 90, 100) } ?: 100,
            priorityMode = json.optInt("pri", 0) == 1,
            compactBeforePlay = json.optInt("cmp", 0) == 1,
            doNotDisturb = json.optInt("dnd", 0) == 1,
            keepScreenOn = json.optInt("scr", 0) == 1,
            lockRotation = json.optInt("rot", 0) == 1,
            applyOnLaunch = json.optInt("apl", 1) == 1
        )
    }
}

/** Almacenamiento de perfiles por juego en DataStore (un solo string JSON). */
object GameProfileStore {
    fun serialize(profiles: Map<String, GameProfile>): String {
        val root = JSONObject()
        profiles.forEach { (pkg, profile) -> root.put(pkg, profile.toJson()) }
        return root.toString()
    }

    fun parse(json: String): Map<String, GameProfile> {
        if (json.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            buildMap {
                root.keys().forEach { pkg ->
                    val obj = root.optJSONObject(pkg) ?: return@forEach
                    put(pkg, GameProfile.fromJson(obj))
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    /** Misma forma que el codec: array con "pkg" dentro de cada perfil. */
    fun toJsonArray(profiles: Map<String, GameProfile>): JSONArray {
        val arr = JSONArray()
        profiles.forEach { (pkg, profile) ->
            arr.put(profile.toJson().apply { put("pkg", pkg) })
        }
        return arr
    }

    fun fromJsonArray(array: JSONArray): Map<String, GameProfile> {
        return try {
            buildMap {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val pkg = obj.optString("pkg", "")
                    if (pkg.isNotBlank()) put(pkg, GameProfile.fromJson(obj))
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }
}
