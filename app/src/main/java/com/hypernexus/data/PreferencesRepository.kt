package com.hypernexus.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import timber.log.Timber

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hypernexus_settings")

data class NexusSettings(
    val refreshRate: Int = 0,
    val vsyncDisabled: Boolean = false,
    val dirtyRegionsDisabled: Boolean = false,
    val showDirtyRegions: Boolean = false,
    val forceGpuRendering: Boolean = false,
    val msaa4x: Boolean = false,
    val hwuiCacheOptimized: Boolean = false,
    val dex2oatEnabled: Boolean = false,
    val highPerformance: Boolean = false,
    val fastTouch: Boolean = false,
    val silentLogging: Boolean = false,
    val displayDpi: Int? = null,
    val transitionScale: Float? = null,
    val animatorScale: Float? = null,
    val windowScale: Float? = null,
    val graphicsRenderer: String? = null,
    val compositionType: String? = null,
    val disableHwOverlays: Boolean = false,
    val perfGovernor: Boolean = false,
    val highPriorityDex2oat: Boolean = false,
    val fpsOverlayActive: Boolean = false,
    val favoriteCommands: Set<String> = emptySet(),
    val fluidGraphics: Boolean = false,
    val sfHardwareAccel: Boolean = false,
    val gpuPacingControl: Boolean = false,
    val thermalController: Boolean = false,
    val touchscreenOptimized: Boolean = false,
    val boosterSkiaGl: Boolean = false,
    val boosterVulkan: Boolean = false,
    val activeModules: Set<String> = emptySet(),
    val installedModulePaths: Set<String> = emptySet(),
    val vpnActive: Boolean = false,
    val vpnTargetPackage: String = "",
    val thresholdRamPurger: Boolean = false,
    val dohAntiThrottling: Boolean = false,
    val inputLagBypass: Boolean = false,
    val zramGamer: Boolean = false,
    val privateDnsEnabled: Boolean = false,
    val glassEffectEnabled: Boolean = false,
    val gameFpsTarget: Int = 120,
    val gameDownscale: Boolean = false,
    val gameTargetPackage: String = "",
    val fixedPerformanceMode: Boolean = false,
    val hwuiEglOptimized: Boolean = false,
    val appLanguage: String = "",
    val shizukuOnboardingDone: Boolean = false,
    // Persistencia de "Configura tu juego" y "Hibernar apps" (antes solo
    // vivían en remember y se perdían al cambiar de pestaña).
    val gameProfilesJson: String = "",
    val hibernatedApps: Set<String> = emptySet(),
    val addedGamePackages: Set<String> = emptySet(),
    val optimizedPackages: Set<String> = emptySet(),
    val hiddenGamePackages: Set<String> = emptySet(),
    // 2.1: packs seguros, zona avanzada y respaldo de valores originales.
    val packDeepRest: Boolean = false,
    val packDeepRestLevel: String = "soft",
    val packSilence: Boolean = false,
    val packExtremeSaver: Boolean = false,
    val packSmartCleanup: Boolean = false,
    val packSilentPrivacy: Boolean = false,
    val packBatteryHunter: Boolean = false,
    val multitaskMode: String = "balanced",
    val advancedBloatware: Boolean = false,
    val advancedGoogleAds: Boolean = false,
    val advancedGmsDoze: Boolean = false,
    val advancedAnalytics: Boolean = false,
    val advancedLightUi: Boolean = false,
    val packBackupsJson: String = "{}",
    val packHistoryJson: String = "{}",
    val packSilenceDelayMinutes: Int = 5,
    val packSilenceApplied: Boolean = false,
    val packBatteryHunterSensitivity: String = "normal",
    val gameSessionJson: String = "{}"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val REFRESH_RATE = intPreferencesKey("refresh_rate")
        val VSYNC_DISABLED = booleanPreferencesKey("vsync_disabled")
        val DIRTY_REGIONS = booleanPreferencesKey("dirty_regions")
        val SHOW_DIRTY_REGIONS = booleanPreferencesKey("show_dirty_regions")
        val FORCE_GPU = booleanPreferencesKey("force_gpu")
        val MSAA_4X = booleanPreferencesKey("msaa_4x")
        val HWUI_CACHE = booleanPreferencesKey("hwui_cache")
        val DEX2OAT = booleanPreferencesKey("dex2oat")
        val HIGH_PERFORMANCE = booleanPreferencesKey("high_performance")
        val FAST_TOUCH = booleanPreferencesKey("fast_touch")
        val SILENT_LOGGING = booleanPreferencesKey("silent_logging")
        val DISPLAY_DPI = intPreferencesKey("display_dpi")
        val TRANSITION_SCALE = floatPreferencesKey("transition_scale")
        val ANIMATOR_SCALE = floatPreferencesKey("animator_scale")
        val WINDOW_SCALE = floatPreferencesKey("window_scale")
        val DISABLE_HW_OVERLAYS = booleanPreferencesKey("disable_hw_overlays")
        val PERF_GOVERNOR = booleanPreferencesKey("perf_governor")
        val HIGH_PRIO_DEX2OAT = booleanPreferencesKey("high_prio_dex2oat")
        val GRAPHICS_RENDERER = stringPreferencesKey("graphics_renderer")
        val FPS_OVERLAY_ACTIVE = booleanPreferencesKey("fps_overlay_active")
        val FAVORITE_COMMANDS = stringSetPreferencesKey("favorite_commands")
        val FLUID_GRAPHICS = booleanPreferencesKey("fluid_graphics")
        val SF_HARDWARE_ACCEL = booleanPreferencesKey("sf_hardware_accel")
        val GPU_PACING = booleanPreferencesKey("gpu_pacing")
        val COMPOSITION_TYPE = stringPreferencesKey("composition_type")
        val THERMAL_CONTROLLER = booleanPreferencesKey("thermal_controller")
        val TOUCHSCREEN_OPT = booleanPreferencesKey("touchscreen_opt")
        val BOOSTER_SKIAGL = booleanPreferencesKey("booster_skiagl")
        val BOOSTER_VULKAN = booleanPreferencesKey("booster_vulkan")
        val ACTIVE_MODULES = stringSetPreferencesKey("active_modules")
        val INSTALLED_MODULES = stringSetPreferencesKey("installed_modules")
        val VPN_ACTIVE = booleanPreferencesKey("vpn_active")
        val VPN_TARGET_PACKAGE = stringPreferencesKey("vpn_target_package")
        val THRESHOLD_RAM = booleanPreferencesKey("threshold_ram_purger")
        val DOH_THROTTLING = booleanPreferencesKey("doh_anti_throttling")
        val INPUT_LAG_BYPASS = booleanPreferencesKey("input_lag_bypass")
        val ZRAM_GAMER = booleanPreferencesKey("zram_gamer")
        val PRIVATE_DNS = booleanPreferencesKey("private_dns_enabled")
        val GLASS_EFFECT = booleanPreferencesKey("glass_effect_enabled")
        val FIXED_PERFORMANCE = booleanPreferencesKey("fixed_performance_mode")
        val HWUI_EGL_OPT = booleanPreferencesKey("hwui_egl_optimized")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHIZUKU_ONBOARDING = booleanPreferencesKey("shizuku_onboarding_done")
        val GAME_FPS_TARGET = intPreferencesKey("game_fps_target")
        val GAME_DOWNSCALE = booleanPreferencesKey("game_downscale")
        val GAME_TARGET_PACKAGE = stringPreferencesKey("game_target_package")
        val GAME_PROFILES_JSON = stringPreferencesKey("game_profiles_json")
        val HIBERNATED_APPS = stringSetPreferencesKey("hibernated_apps")
        val ADDED_GAME_PACKAGES = stringSetPreferencesKey("added_game_packages")
        val OPTIMIZED_PACKAGES = stringSetPreferencesKey("optimized_packages")
        val HIDDEN_GAME_PACKAGES = stringSetPreferencesKey("hidden_game_packages")
        val PACK_DEEP_REST = booleanPreferencesKey("pack_deep_rest")
        val PACK_DEEP_REST_LEVEL = stringPreferencesKey("pack_deep_rest_level")
        val PACK_SILENCE = booleanPreferencesKey("pack_silence")
        val PACK_EXTREME_SAVER = booleanPreferencesKey("pack_extreme_saver")
        val PACK_SMART_CLEANUP = booleanPreferencesKey("pack_smart_cleanup")
        val PACK_SILENT_PRIVACY = booleanPreferencesKey("pack_silent_privacy")
        val PACK_BATTERY_HUNTER = booleanPreferencesKey("pack_battery_hunter")
        val MULTITASK_MODE = stringPreferencesKey("multitask_mode")
        val ADV_BLOATWARE = booleanPreferencesKey("advanced_bloatware")
        val ADV_GOOGLE_ADS = booleanPreferencesKey("advanced_google_ads")
        val ADV_GMS_DOZE = booleanPreferencesKey("advanced_gms_doze")
        val ADV_ANALYTICS = booleanPreferencesKey("advanced_analytics")
        val ADV_LIGHT_UI = booleanPreferencesKey("advanced_light_ui")
        val PACK_BACKUPS_JSON = stringPreferencesKey("pack_backups_json")
        val PACK_HISTORY_JSON = stringPreferencesKey("pack_history_json")
        val PACK_SILENCE_DELAY = intPreferencesKey("pack_silence_delay_minutes")
        val PACK_SILENCE_APPLIED = booleanPreferencesKey("pack_silence_applied")
        val PACK_HUNTER_SENSITIVITY = stringPreferencesKey("pack_battery_hunter_sensitivity")
        val GAME_SESSION_JSON = stringPreferencesKey("game_session_json")
    }

    val settingsFlow: Flow<NexusSettings> = context.dataStore.data
        .catch { exception ->
            // Crashfix: DataStore corrupto o tipo inesperado no tumba arranque.
            Timber.e(exception, "DataStore falló; usando preferencias vacías")
            emit(emptyPreferences())
        }
        .map { prefs ->
            NexusSettings(
                refreshRate = prefs[Keys.REFRESH_RATE] ?: 0,
                vsyncDisabled = prefs[Keys.VSYNC_DISABLED] ?: false,
                dirtyRegionsDisabled = prefs[Keys.DIRTY_REGIONS] ?: false,
                showDirtyRegions = prefs[Keys.SHOW_DIRTY_REGIONS] ?: false,
                forceGpuRendering = prefs[Keys.FORCE_GPU] ?: false,
                msaa4x = prefs[Keys.MSAA_4X] ?: false,
                hwuiCacheOptimized = prefs[Keys.HWUI_CACHE] ?: false,
                dex2oatEnabled = prefs[Keys.DEX2OAT] ?: false,
                highPerformance = prefs[Keys.HIGH_PERFORMANCE] ?: false,
                fastTouch = prefs[Keys.FAST_TOUCH] ?: false,
                silentLogging = prefs[Keys.SILENT_LOGGING] ?: false,
                displayDpi = prefs[Keys.DISPLAY_DPI],
                transitionScale = prefs[Keys.TRANSITION_SCALE],
                animatorScale = prefs[Keys.ANIMATOR_SCALE],
                windowScale = prefs[Keys.WINDOW_SCALE],
                graphicsRenderer = prefs[Keys.GRAPHICS_RENDERER],
                compositionType = prefs[Keys.COMPOSITION_TYPE],
                disableHwOverlays = prefs[Keys.DISABLE_HW_OVERLAYS] ?: false,
                perfGovernor = prefs[Keys.PERF_GOVERNOR] ?: false,
                highPriorityDex2oat = prefs[Keys.HIGH_PRIO_DEX2OAT] ?: false,
                fpsOverlayActive = prefs[Keys.FPS_OVERLAY_ACTIVE] ?: false,
                favoriteCommands = prefs[Keys.FAVORITE_COMMANDS] ?: emptySet(),
                fluidGraphics = prefs[Keys.FLUID_GRAPHICS] ?: false,
                sfHardwareAccel = prefs[Keys.SF_HARDWARE_ACCEL] ?: false,
                gpuPacingControl = prefs[Keys.GPU_PACING] ?: false,
                thermalController = prefs[Keys.THERMAL_CONTROLLER] ?: false,
                touchscreenOptimized = prefs[Keys.TOUCHSCREEN_OPT] ?: false,
                boosterSkiaGl = prefs[Keys.BOOSTER_SKIAGL] ?: false,
                boosterVulkan = prefs[Keys.BOOSTER_VULKAN] ?: false,
                activeModules = prefs[Keys.ACTIVE_MODULES] ?: emptySet(),
                installedModulePaths = prefs[Keys.INSTALLED_MODULES] ?: emptySet(),
                vpnActive = prefs[Keys.VPN_ACTIVE] ?: false,
                vpnTargetPackage = prefs[Keys.VPN_TARGET_PACKAGE] ?: "",
                thresholdRamPurger = prefs[Keys.THRESHOLD_RAM] ?: false,
                dohAntiThrottling = prefs[Keys.DOH_THROTTLING] ?: false,
                inputLagBypass = prefs[Keys.INPUT_LAG_BYPASS] ?: false,
                zramGamer = prefs[Keys.ZRAM_GAMER] ?: false,
                privateDnsEnabled = prefs[Keys.PRIVATE_DNS] ?: false,
                glassEffectEnabled = prefs[Keys.GLASS_EFFECT] ?: false,
                gameFpsTarget = prefs[Keys.GAME_FPS_TARGET] ?: 120,
                gameDownscale = prefs[Keys.GAME_DOWNSCALE] ?: false,
                gameTargetPackage = prefs[Keys.GAME_TARGET_PACKAGE] ?: "",
                fixedPerformanceMode = prefs[Keys.FIXED_PERFORMANCE] ?: false,
                hwuiEglOptimized = prefs[Keys.HWUI_EGL_OPT] ?: false,
                appLanguage = prefs[Keys.APP_LANGUAGE] ?: "",
                shizukuOnboardingDone = prefs[Keys.SHIZUKU_ONBOARDING] ?: false,
                gameProfilesJson = prefs[Keys.GAME_PROFILES_JSON] ?: "",
                hibernatedApps = prefs[Keys.HIBERNATED_APPS] ?: emptySet(),
                addedGamePackages = prefs[Keys.ADDED_GAME_PACKAGES] ?: emptySet(),
                optimizedPackages = prefs[Keys.OPTIMIZED_PACKAGES] ?: emptySet(),
                hiddenGamePackages = prefs[Keys.HIDDEN_GAME_PACKAGES] ?: emptySet(),
                packDeepRest = prefs[Keys.PACK_DEEP_REST] ?: false,
                packDeepRestLevel = prefs[Keys.PACK_DEEP_REST_LEVEL] ?: "soft",
                packSilence = prefs[Keys.PACK_SILENCE] ?: false,
                packExtremeSaver = prefs[Keys.PACK_EXTREME_SAVER] ?: false,
                packSmartCleanup = prefs[Keys.PACK_SMART_CLEANUP] ?: false,
                packSilentPrivacy = prefs[Keys.PACK_SILENT_PRIVACY] ?: false,
                packBatteryHunter = prefs[Keys.PACK_BATTERY_HUNTER] ?: false,
                multitaskMode = prefs[Keys.MULTITASK_MODE] ?: "balanced",
                advancedBloatware = prefs[Keys.ADV_BLOATWARE] ?: false,
                advancedGoogleAds = prefs[Keys.ADV_GOOGLE_ADS] ?: false,
                advancedGmsDoze = prefs[Keys.ADV_GMS_DOZE] ?: false,
                advancedAnalytics = prefs[Keys.ADV_ANALYTICS] ?: false,
                advancedLightUi = prefs[Keys.ADV_LIGHT_UI] ?: false,
                packBackupsJson = prefs[Keys.PACK_BACKUPS_JSON] ?: "{}",
                packHistoryJson = prefs[Keys.PACK_HISTORY_JSON] ?: "{}",
                packSilenceDelayMinutes = prefs[Keys.PACK_SILENCE_DELAY] ?: 5,
                packSilenceApplied = prefs[Keys.PACK_SILENCE_APPLIED] ?: false,
                packBatteryHunterSensitivity = prefs[Keys.PACK_HUNTER_SENSITIVITY] ?: "normal",
                gameSessionJson = prefs[Keys.GAME_SESSION_JSON] ?: "{}"
            )
        }
        .catch { exception ->
            Timber.e(exception, "Mapeo de preferencias falló; usando valores por defecto")
            emit(NexusSettings())
        }

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun updateRefreshRate(rate: Int) = set(Keys.REFRESH_RATE, rate)
    suspend fun updateDpi(dpi: Int) = set(Keys.DISPLAY_DPI, dpi)
    suspend fun updateTransitionScale(scale: Float) = set(Keys.TRANSITION_SCALE, scale)
    suspend fun updateAnimatorScale(scale: Float) = set(Keys.ANIMATOR_SCALE, scale)
    suspend fun updateWindowScale(scale: Float) = set(Keys.WINDOW_SCALE, scale)
    suspend fun updateDisableHwOverlays(v: Boolean) = set(Keys.DISABLE_HW_OVERLAYS, v)
    suspend fun updatePerfGovernor(v: Boolean) = set(Keys.PERF_GOVERNOR, v)
    suspend fun updateHighPriorityDex2oat(v: Boolean) = set(Keys.HIGH_PRIO_DEX2OAT, v)
    suspend fun updateVsync(v: Boolean) = set(Keys.VSYNC_DISABLED, v)
    suspend fun updateDirtyRegions(v: Boolean) = set(Keys.DIRTY_REGIONS, v)
    suspend fun updateShowDirty(v: Boolean) = set(Keys.SHOW_DIRTY_REGIONS, v)
    suspend fun updateForceGpu(v: Boolean) = set(Keys.FORCE_GPU, v)
    suspend fun updateMsaa4x(v: Boolean) = set(Keys.MSAA_4X, v)
    suspend fun updateHwuiCache(v: Boolean) = set(Keys.HWUI_CACHE, v)
    suspend fun updateDex2oat(v: Boolean) = set(Keys.DEX2OAT, v)
    suspend fun updateHighPerformance(v: Boolean) = set(Keys.HIGH_PERFORMANCE, v)
    suspend fun updateFastTouch(v: Boolean) = set(Keys.FAST_TOUCH, v)
    suspend fun updateSilentLogging(v: Boolean) = set(Keys.SILENT_LOGGING, v)
    suspend fun updateRenderer(renderer: String) = set(Keys.GRAPHICS_RENDERER, renderer)
    suspend fun updateFpsOverlay(active: Boolean) = set(Keys.FPS_OVERLAY_ACTIVE, active)
    suspend fun updateFluidGraphics(v: Boolean) = set(Keys.FLUID_GRAPHICS, v)
    suspend fun updateSfHardwareAccel(v: Boolean) = set(Keys.SF_HARDWARE_ACCEL, v)
    suspend fun updateGpuPacing(v: Boolean) = set(Keys.GPU_PACING, v)
    suspend fun updateCompositionType(v: String) = set(Keys.COMPOSITION_TYPE, v)
    suspend fun updateThermalController(v: Boolean) = set(Keys.THERMAL_CONTROLLER, v)
    suspend fun updateTouchscreenOptimized(v: Boolean) = set(Keys.TOUCHSCREEN_OPT, v)
    suspend fun updateBoosterSkiaGl(v: Boolean) = set(Keys.BOOSTER_SKIAGL, v)
    suspend fun updateBoosterVulkan(v: Boolean) = set(Keys.BOOSTER_VULKAN, v)

    suspend fun updateVpnState(active: Boolean, targetPackage: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VPN_ACTIVE] = active
            prefs[Keys.VPN_TARGET_PACKAGE] = targetPackage
        }
    }

    suspend fun updateThresholdRamPurger(enable: Boolean) = set(Keys.THRESHOLD_RAM, enable)
    suspend fun updateDohAntiThrottling(enable: Boolean) = set(Keys.DOH_THROTTLING, enable)
    suspend fun updateInputLagBypass(enable: Boolean) = set(Keys.INPUT_LAG_BYPASS, enable)
    suspend fun updateZramGamer(enable: Boolean) = set(Keys.ZRAM_GAMER, enable)
    suspend fun updatePrivateDns(enable: Boolean) = set(Keys.PRIVATE_DNS, enable)
    suspend fun updateGlassEffect(enable: Boolean) = set(Keys.GLASS_EFFECT, enable)
    suspend fun updateGameFpsTarget(fps: Int) = set(Keys.GAME_FPS_TARGET, fps)
    suspend fun updateGameDownscale(enable: Boolean) = set(Keys.GAME_DOWNSCALE, enable)
    suspend fun updateGameTargetPackage(pkg: String) = set(Keys.GAME_TARGET_PACKAGE, pkg)
    suspend fun updateFixedPerformanceMode(enable: Boolean) = set(Keys.FIXED_PERFORMANCE, enable)
    suspend fun updateHwuiEglOptimized(enable: Boolean) = set(Keys.HWUI_EGL_OPT, enable)
    suspend fun updateAppLanguage(lang: String) = set(Keys.APP_LANGUAGE, lang)
    suspend fun updateShizukuOnboardingDone(done: Boolean) = set(Keys.SHIZUKU_ONBOARDING, done)

    // ---------- Perfiles por juego / Hibernar (persistencia real) ----------
    suspend fun updateGameProfilesJson(json: String) = set(Keys.GAME_PROFILES_JSON, json)

    /** Guarda/actualiza el perfil de un juego (lectura+escritura atómica). */
    suspend fun saveGameProfile(packageName: String, profile: GameProfile) {
        context.dataStore.edit { prefs ->
            val current = GameProfileStore.parse(prefs[Keys.GAME_PROFILES_JSON] ?: "")
            prefs[Keys.GAME_PROFILES_JSON] = GameProfileStore.serialize(current + (packageName to profile))
            // La marca "Optimizado" sigue al interruptor: si el perfil está
            // desactivado (applyOnLaunch = false) el juego NO queda optimizado.
            val opt = prefs[Keys.OPTIMIZED_PACKAGES] ?: emptySet()
            prefs[Keys.OPTIMIZED_PACKAGES] = if (profile.applyOnLaunch) opt + packageName else opt - packageName
        }
    }

    /** Borra el perfil y la marca de optimizado de un juego. */
    suspend fun removeGameProfile(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = GameProfileStore.parse(prefs[Keys.GAME_PROFILES_JSON] ?: "")
            prefs[Keys.GAME_PROFILES_JSON] = GameProfileStore.serialize(current - packageName)
            val opt = prefs[Keys.OPTIMIZED_PACKAGES] ?: emptySet()
            prefs[Keys.OPTIMIZED_PACKAGES] = opt - packageName
        }
    }

    /** Borra TODA la configuración por juego (perfiles + marcas + añadidos
     *  + ocultos). Lo usa "Restablecer Todo" para que no quede ningún
     *  ajuste aplicado en "Configura tu juego". */
    suspend fun clearAllGameProfiles() {
        context.dataStore.edit { prefs ->
            prefs[Keys.GAME_PROFILES_JSON] = ""
            prefs[Keys.OPTIMIZED_PACKAGES] = emptySet()
            prefs[Keys.ADDED_GAME_PACKAGES] = emptySet()
            prefs[Keys.HIDDEN_GAME_PACKAGES] = emptySet()
        }
    }

    /** Oculta un juego de la lista (para traerlo de vuelta: "+ Añadir juego"). */
    suspend fun hideGamePackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.HIDDEN_GAME_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_GAME_PACKAGES] = cur + packageName
        }
    }

    suspend fun unhideGamePackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.HIDDEN_GAME_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_GAME_PACKAGES] = cur - packageName
        }
    }

    suspend fun addAddedGamePackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.ADDED_GAME_PACKAGES] ?: emptySet()
            prefs[Keys.ADDED_GAME_PACKAGES] = cur + packageName
            // Volver a añadir un juego oculto lo trae de vuelta a la lista.
            val hidden = prefs[Keys.HIDDEN_GAME_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_GAME_PACKAGES] = hidden - packageName
        }
    }

    suspend fun removeAddedGamePackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.ADDED_GAME_PACKAGES] ?: emptySet()
            prefs[Keys.ADDED_GAME_PACKAGES] = cur - packageName
        }
    }

    suspend fun addHibernatedApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.HIBERNATED_APPS] ?: emptySet()
            prefs[Keys.HIBERNATED_APPS] = cur + packageName
        }
    }

    suspend fun removeHibernatedApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.HIBERNATED_APPS] ?: emptySet()
            prefs[Keys.HIBERNATED_APPS] = cur - packageName
        }
    }

    suspend fun clearHibernatedApps() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIBERNATED_APPS] = emptySet()
        }
    }

    suspend fun toggleFavoriteCommand(cmd: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.FAVORITE_COMMANDS] ?: emptySet()
            prefs[Keys.FAVORITE_COMMANDS] = if (cur.contains(cmd)) cur - cmd else cur + cmd
        }
    }

    suspend fun toggleModuleActive(id: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.ACTIVE_MODULES] ?: emptySet()
            prefs[Keys.ACTIVE_MODULES] = if (cur.contains(id)) cur - id else cur + id
        }
    }

    suspend fun addInstalledModule(path: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.INSTALLED_MODULES] ?: emptySet()
            prefs[Keys.INSTALLED_MODULES] = cur + path
        }
    }

    suspend fun removeInstalledModule(path: String) {
        context.dataStore.edit { prefs ->
            val cur = prefs[Keys.INSTALLED_MODULES] ?: emptySet()
            val active = prefs[Keys.ACTIVE_MODULES] ?: emptySet()
            prefs[Keys.INSTALLED_MODULES] = cur - path
            prefs[Keys.ACTIVE_MODULES] = active - path
        }
    }
    // ---------- 2.1 packs / avanzados ----------
    suspend fun updatePackDeepRestLevel(level: String) = set(Keys.PACK_DEEP_REST_LEVEL, level)
    suspend fun updateMultitaskMode(mode: String) = set(Keys.MULTITASK_MODE, mode)
    suspend fun updatePackSilenceDelay(minutes: Int) = set(Keys.PACK_SILENCE_DELAY, minutes)
    suspend fun updatePackSilenceApplied(applied: Boolean) = set(Keys.PACK_SILENCE_APPLIED, applied)
    suspend fun updatePackBatteryHunterSensitivity(value: String) = set(Keys.PACK_HUNTER_SENSITIVITY, value)
    suspend fun updateGameSessionJson(json: String) = set(Keys.GAME_SESSION_JSON, json)
    suspend fun updatePackBackupsAndHistory(backupJson: String, historyJson: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PACK_BACKUPS_JSON] = backupJson
            prefs[Keys.PACK_HISTORY_JSON] = historyJson
        }
    }

    /** Guarda estado + respaldo + historial de un pack en una sola edición. */
    suspend fun updatePackRecord(id: String, active: Boolean?, backupJson: String, historyJson: String) {
        context.dataStore.edit { prefs ->
            when (id) {
                "deep_rest" -> active?.let { prefs[Keys.PACK_DEEP_REST] = it }
                "silence" -> active?.let { prefs[Keys.PACK_SILENCE] = it }
                "extreme_saver" -> active?.let { prefs[Keys.PACK_EXTREME_SAVER] = it }
                "smart_cleanup" -> active?.let { prefs[Keys.PACK_SMART_CLEANUP] = it }
                "silent_privacy" -> active?.let { prefs[Keys.PACK_SILENT_PRIVACY] = it }
                "battery_hunter" -> active?.let { prefs[Keys.PACK_BATTERY_HUNTER] = it }
                "adv_bloatware" -> active?.let { prefs[Keys.ADV_BLOATWARE] = it }
                "adv_google_ads" -> active?.let { prefs[Keys.ADV_GOOGLE_ADS] = it }
                "adv_gms_doze" -> active?.let { prefs[Keys.ADV_GMS_DOZE] = it }
                "adv_analytics" -> active?.let { prefs[Keys.ADV_ANALYTICS] = it }
                "adv_light_ui" -> active?.let { prefs[Keys.ADV_LIGHT_UI] = it }
            }
            prefs[Keys.PACK_BACKUPS_JSON] = backupJson
            prefs[Keys.PACK_HISTORY_JSON] = historyJson
        }
    }

}
