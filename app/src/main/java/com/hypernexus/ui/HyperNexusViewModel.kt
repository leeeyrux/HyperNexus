package com.hypernexus.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.PowerManager
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hypernexus.PrivilegedActions
import com.hypernexus.data.GameProfile
import com.hypernexus.data.GameProfileStore
import com.hypernexus.data.NexusSettings
import com.hypernexus.data.PreferencesRepository
import com.hypernexus.domain.AppFilterManager
import com.hypernexus.domain.GameTargetApp
import org.json.JSONObject
import com.hypernexus.services.HyperNexusVpnService
import com.hypernexus.services.RefreshRateKeeperService
import com.hypernexus.workers.PackWorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import timber.log.Timber

class HyperNexusViewModel(
    val privilegedActions: PrivilegedActions,
    private val repository: PreferencesRepository
) : ViewModel() {

    private var thresholdJob: Job? = null

    val uiState: StateFlow<NexusSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NexusSettings()
        )

    /** Perfiles por juego persistidos (antes solo vivían en la pantalla). */
    val gameProfiles: StateFlow<Map<String, GameProfile>> = repository.settingsFlow
        .map { GameProfileStore.parse(it.gameProfilesJson) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    init {
        viewModelScope.launch {
            try {
                repository.settingsFlow.collectLatest { settings ->
                    try {
                        if (settings.thresholdRamPurger && thresholdJob == null) {
                            startMemoryThresholdMonitoring()
                        } else if (!settings.thresholdRamPurger && thresholdJob != null) {
                            thresholdJob?.cancel()
                            thresholdJob = null
                        }
                    } catch (e: Throwable) {
                        Timber.e(e, "Monitor RAM falló; se ignora en arranque")
                    }
                }
            } catch (e: Throwable) {
                Timber.e(e, "settingsFlow falló en init")
            }
        }
    }


    // ---------- 2.1: caché compartida de apps + packs ----------
    private val packEngine = PackEngine { command ->
        val (code, output) = privilegedActions.bridge.executeShellCommand(command)
        (code == 0) to output
    }

    private var appContext: Context? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var silenceDelayJob: Job? = null
    private var gameWatcherJob: Job? = null

    /** Conecta watchers de proceso y trabajos periódicos. Idempotente y defensivo. */
    fun bindAppContext(context: Context) {
        if (appContext != null) return
        val ctx = try { context.applicationContext } catch (_: Throwable) { context }
        appContext = ctx
        try {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context, intent: Intent) {
                    try {
                        when (intent.action) {
                            Intent.ACTION_SCREEN_OFF -> scheduleSilenceApply()
                            Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                                silenceDelayJob?.cancel()
                                silenceDelayJob = null
                                viewModelScope.launch(Dispatchers.IO) {
                                    try { revertSilenceIfApplied() }
                                    catch (e: Throwable) { Timber.e(e, "Revertir Silencio falló") }
                                }
                            }
                        }
                    } catch (e: Throwable) {
                        Timber.e(e, "Receiver de pantalla falló")
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                ctx.registerReceiver(receiver, filter)
            }
            screenReceiver = receiver
        } catch (e: Throwable) {
            // Un receiver fallido no debe tumbar la entrada a la app.
            Timber.e(e, "No se pudo registrar receiver de pantalla")
            screenReceiver = null
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val settings = repository.settingsFlow.first()
                if (settings.packSilence) {
                    try { PackWorkScheduler.scheduleSilenceVerify(ctx) }
                    catch (e: Throwable) { Timber.e(e, "WorkManager Silencio falló") }
                }
                if (settings.packSmartCleanup) {
                    try { PackWorkScheduler.scheduleCleanup(ctx) }
                    catch (e: Throwable) { Timber.e(e, "WorkManager Limpieza falló") }
                }
                if (settings.gameSessionJson.isNotBlank() && settings.gameSessionJson != "{}") {
                    try { startGameWatcher() }
                    catch (e: Throwable) { Timber.e(e, "Watcher de juego falló") }
                }
                val power = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                if (power != null && settings.packSilence && !power.isInteractive) scheduleSilenceApply()
                if (power != null && settings.packSilence && power.isInteractive) revertSilenceIfApplied()
            } catch (e: Throwable) {
                Timber.e(e, "bindAppContext en segundo plano falló")
            }
        }
    }

    private fun hasSilenceException(): Boolean {
        val ctx = appContext ?: return false
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        if (audio.mode != AudioManager.MODE_NORMAL || audio.isMusicActive) return true
        val foreground = foregroundPackage()
        return foreground in setOf("com.google.android.apps.maps", "com.waze")
    }

    private fun scheduleSilenceApply() {
        silenceDelayJob?.cancel()
        silenceDelayJob = viewModelScope.launch(Dispatchers.IO) {
            val settings = uiState.value
            if (!settings.packSilence) return@launch
            delay(settings.packSilenceDelayMinutes.coerceIn(0, 30) * 60_000L)
            val ctx = appContext ?: return@launch
            val power = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return@launch
            if (!power.isInteractive && !hasSilenceException()) applySilenceNow()
        }
    }

    private suspend fun applySilenceNow() {
        val settings = uiState.value
        if (!settings.packSilence || settings.packSilenceApplied) return
        val result = packEngine.apply("silence", settings.packDeepRestLevel, settings.packBackupsJson)
        repository.updatePackRecord(
            "silence", true, result.backupJson,
            updatedHistory(settings.packHistoryJson, "silence", result, true)
        )
        repository.updatePackSilenceApplied(result.success)
    }

    private suspend fun revertSilenceIfApplied() {
        val settings = uiState.value
        if (!settings.packSilenceApplied) return
        val result = packEngine.revert("silence", settings.packDeepRestLevel, settings.packBackupsJson)
        repository.updatePackRecord(
            "silence", settings.packSilence, result.backupJson,
            updatedHistory(settings.packHistoryJson, "silence", result, false)
        )
        repository.updatePackSilenceApplied(false)
    }

    fun setPackSilenceDelay(minutes: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePackSilenceDelay(minutes.coerceIn(0, 30))
        }
    }

    fun setBatteryHunterSensitivity(value: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePackBatteryHunterSensitivity(value)
        }
    }

    fun undoBatteryHunter() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = uiState.value
            val result = packEngine.revertBatteryHunter(settings.packBackupsJson)
            repository.updatePackRecord(
                "battery_hunter", settings.packBatteryHunter, result.backupJson,
                updatedHistory(settings.packHistoryJson, "battery_hunter", result, false)
            )
        }
    }

    private val _installedApps = MutableStateFlow<List<GameTargetApp>>(emptyList())
    val installedApps: StateFlow<List<GameTargetApp>> = _installedApps.asStateFlow()
    private var installedAppsLoading = false

    /** Carga las apps una sola vez; Experimental y Seguridad comparten caché. */
    fun ensureInstalledApps(context: Context, force: Boolean = false) {
        if (installedAppsLoading) return
        if (!force && _installedApps.value.isNotEmpty()) return
        installedAppsLoading = true
        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apps = AppFilterManager(appContext, privilegedActions.bridge)
                    .getInstalledUserApplications()
                if (apps.isNotEmpty() || force) _installedApps.value = apps
            } catch (_: Throwable) {
                // La UI conserva la caché anterior si la lectura falla.
            } finally {
                installedAppsLoading = false
            }
        }
    }

    /** Avisos de packs para la UI (claves neutras; la UI localiza y
     *  muestra el Toast en el hilo principal). */
    private val _packMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val packMessages: SharedFlow<String> = _packMessages.asSharedFlow()

    private fun emitPackMessage(key: String) { _packMessages.tryEmit(key) }

    /** Estado de packs aislado para no recomponer pantallas completas. */
    val packState: StateFlow<NexusSettings> = repository.settingsFlow
        .distinctUntilChanged { old, new ->
            old.packDeepRest == new.packDeepRest &&
                old.packDeepRestLevel == new.packDeepRestLevel &&
                old.packSilence == new.packSilence &&
                old.packExtremeSaver == new.packExtremeSaver &&
                old.packSmartCleanup == new.packSmartCleanup &&
                old.packSilentPrivacy == new.packSilentPrivacy &&
                old.packBatteryHunter == new.packBatteryHunter &&
                old.multitaskMode == new.multitaskMode &&
                old.advancedBloatware == new.advancedBloatware &&
                old.advancedGoogleAds == new.advancedGoogleAds &&
                old.advancedGmsDoze == new.advancedGmsDoze &&
                old.advancedAnalytics == new.advancedAnalytics &&
                old.advancedLightUi == new.advancedLightUi &&
                old.packHistoryJson == new.packHistoryJson &&
                old.packSilenceDelayMinutes == new.packSilenceDelayMinutes &&
                old.packBatteryHunterSensitivity == new.packBatteryHunterSensitivity
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NexusSettings())

    fun setPackDeepRestLevel(level: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePackDeepRestLevel(level)
            if (uiState.value.packDeepRest) {
                // Reaplicar con el nuevo nivel conservando el respaldo original.
                applyPackInternal("deep_rest", level)
            }
        }
    }

    fun togglePack(id: String, enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
          try {
            val ctx = appContext
            // v24: la intención del usuario se guarda AL INSTANTE. Antes,
            // sin Shizuku el motor devolvía fallo y el switch rebotaba a
            // apagado: parecía muerto. Ahora queda encendido/apagado y se
            // avisa que falta Shizuku para aplicarlo en el sistema.
            if (id != "silence" && id != "smart_cleanup") {
                val s0 = uiState.value
                repository.updatePackRecord(id, enable, s0.packBackupsJson, s0.packHistoryJson)
            }
            when {
                id == "silence" && enable -> {
                    val settings = uiState.value
                    repository.updatePackRecord(
                        "silence", true, settings.packBackupsJson, settings.packHistoryJson
                    )
                    ctx?.let { PackWorkScheduler.scheduleSilenceVerify(it) }
                    val power = ctx?.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (power?.isInteractive == false) scheduleSilenceApply()
                }
                id == "silence" && !enable -> {
                    silenceDelayJob?.cancel()
                    silenceDelayJob = null
                    ctx?.let { PackWorkScheduler.cancelSilenceVerify(it) }
                    revertSilenceIfApplied()
                    val settings = uiState.value
                    repository.updatePackRecord(
                        "silence", false, settings.packBackupsJson, settings.packHistoryJson
                    )
                }
                id == "smart_cleanup" && enable -> {
                    val settings = uiState.value
                    repository.updatePackRecord(
                        "smart_cleanup", true, settings.packBackupsJson, settings.packHistoryJson
                    )
                    ctx?.let { PackWorkScheduler.scheduleCleanup(it, runNow = true) }
                    // Primera pasada inmediata con las guardas del motor; las
                    // siguientes quedan programadas con WorkManager.
                    applyPackInternal(id, uiState.value.packDeepRestLevel)
                }
                id == "smart_cleanup" && !enable -> {
                    ctx?.let { PackWorkScheduler.cancelCleanup(it) }
                    revertPackInternal(id, uiState.value.packDeepRestLevel)
                }
                enable -> applyPackInternal(id, uiState.value.packDeepRestLevel)
                else -> revertPackInternal(id, uiState.value.packDeepRestLevel)
            }
          } catch (e: Throwable) {
            Timber.e(e, "togglePack $id falló")
            emitPackMessage("saved_need_shizuku")
          }
        }
    }

    private suspend fun applyPackInternal(id: String, level: String) {
        val settings = uiState.value
        val result = if (id == "battery_hunter") {
            packEngine.batteryHunterRestrict(
                settings.packBackupsJson,
                settings.packBatteryHunterSensitivity
            )
        } else {
            packEngine.apply(id, level, settings.packBackupsJson)
        }
        val history = updatedHistory(settings.packHistoryJson, id, result, true)
        repository.updatePackRecord(
            id = id,
            active = true,
            backupJson = result.backupJson,
            historyJson = history
        )
        if (result.success) emitPackMessage("applied:${result.applied}:${result.total}")
        else emitPackMessage("saved_need_shizuku")
    }

    private suspend fun revertPackInternal(id: String, level: String) {
        val settings = uiState.value
        val result = packEngine.revert(id, level, settings.packBackupsJson)
        val history = updatedHistory(settings.packHistoryJson, id, result, false)
        repository.updatePackRecord(
            id = id,
            active = false,
            backupJson = result.backupJson,
            historyJson = history
        )
        if (result.total == 0 || result.applied == result.total) {
            emitPackMessage("reverted:${result.applied}:${result.total}")
        } else emitPackMessage("saved_need_shizuku")
    }

    private fun updatedHistory(
        currentJson: String,
        id: String,
        result: PackResult,
        enabling: Boolean
    ): String {
        val root = try {
            if (currentJson.isBlank()) JSONObject() else JSONObject(currentJson)
        } catch (_: Exception) {
            JSONObject()
        }
        root.put(
            id,
            JSONObject()
                .put("applied", result.applied)
                .put("total", result.total)
                .put("enabling", enabling)
                .put("detail", result.detail)
                .put("at", System.currentTimeMillis())
        )
        return root.toString()
    }


    private suspend fun resetPacksInternal() {
        appContext?.let {
            PackWorkScheduler.cancelCleanup(it)
            PackWorkScheduler.cancelSilenceVerify(it)
        }
        silenceDelayJob?.cancel()
        restoreGameSessionInternal()
        val settings = uiState.value
        var backups = settings.packBackupsJson
        var history = settings.packHistoryJson
        val activeIds = listOf(
            "deep_rest" to settings.packDeepRest,
            "silence" to settings.packSilence,
            "extreme_saver" to settings.packExtremeSaver,
            "smart_cleanup" to settings.packSmartCleanup,
            "silent_privacy" to settings.packSilentPrivacy,
            "battery_hunter" to settings.packBatteryHunter,
            "adv_bloatware" to settings.advancedBloatware,
            "adv_google_ads" to settings.advancedGoogleAds,
            "adv_gms_doze" to settings.advancedGmsDoze,
            "adv_analytics" to settings.advancedAnalytics,
            "adv_light_ui" to settings.advancedLightUi
        ).filter { it.second }.map { it.first }
        activeIds.forEach { id ->
            val result = packEngine.revert(id, settings.packDeepRestLevel, backups)
            backups = result.backupJson
            history = updatedHistory(history, id, result, false)
            repository.updatePackRecord(
                id = id,
                active = !(result.total == 0 || result.applied == result.total),
                backupJson = backups,
                historyJson = history
            )
        }
        if (settings.multitaskMode != "balanced") setMultitaskMode("balanced")
    }

    fun compactBackgroundNow(onDone: (PackResult) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = try {
                val packages = _installedApps.value.map { it.packageName }
                packEngine.compactBackground(packages)
            } catch (e: Throwable) {
                Timber.e(e, "Compactar fondo falló")
                PackResult(0, 0, uiState.value.packBackupsJson)
            }
            try {
                val settings = uiState.value
                repository.updatePackRecord(
                    id = "compact",
                    active = null,
                    backupJson = settings.packBackupsJson,
                    historyJson = updatedHistory(settings.packHistoryJson, "compact", result, true)
                )
            } catch (_: Throwable) {}
            // v24: el callback toca UI (Toast). Debe correr en Main; en IO
            // crasheaba con "Can't toast on a thread that has not called
            // Looper.prepare()".
            withContext(Dispatchers.Main) { onDone(result) }
        }
    }

    fun setMultitaskMode(mode: String) {
        viewModelScope.launch(Dispatchers.IO) {
          try {
            // v24: guardar la elección primero; antes, sin Shizuku el
            // comando fallaba y el selector volvía solo a Equilibrado.
            repository.updateMultitaskMode(mode)
            val settings = uiState.value
            val backups = try {
                JSONObject(settings.packBackupsJson.ifBlank { "{}" })
            } catch (_: Exception) {
                JSONObject()
            }
            val key = "multitask.activity_manager_constants"
            if (!backups.has(key)) {
                val original = privilegedActions.bridge
                    .executeShellCommand("settings get global activity_manager_constants")
                    .second.trim().lineSequence().firstOrNull()?.trim().orEmpty()
                backups.put(key, if (original == "null") "" else original)
            }
            val command = when (mode) {
                "ram" -> "settings put global activity_manager_constants 'max_cached_processes=16,max_phantom_processes=32'"
                "apps" -> "settings put global activity_manager_constants 'max_cached_processes=96,max_phantom_processes=64'"
                else -> {
                    val original = backups.optString(key, "")
                    if (original.isBlank()) {
                        "settings delete global activity_manager_constants"
                    } else {
                        "settings put global activity_manager_constants '" +
                            original.replace("'", "'\\''") + "'"
                    }
                }
            }
            val (code, _) = privilegedActions.bridge.executeShellCommand(command)
            repository.updatePackRecord(
                id = "multitask",
                active = null,
                backupJson = backups.toString(),
                historyJson = settings.packHistoryJson
            )
            if (code == 0) emitPackMessage("multitask_applied")
            else emitPackMessage("saved_need_shizuku")
          } catch (e: Throwable) {
            Timber.e(e, "setMultitaskMode falló")
            emitPackMessage("saved_need_shizuku")
          }
        }
    }

    private fun readSetting(namespace: String, key: String): String {
        val (_, out) = privilegedActions.bridge.executeShellCommand("settings get $namespace $key")
        val value = out.trim().lineSequence().firstOrNull()?.trim().orEmpty()
        return if (value == "null") "" else value
    }

    private fun writeSetting(namespace: String, key: String, value: String) {
        val command = if (value.isBlank()) {
            "settings delete $namespace $key"
        } else {
            "settings put $namespace $key '" + value.replace("'", "'\\''") + "'"
        }
        privilegedActions.bridge.executeShellCommand(command)
    }

    private fun foregroundPackage(): String? {
        val (_, out) = privilegedActions.bridge.executeShellCommand(
            "dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'"
        )
        return Regex("([a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z][a-zA-Z0-9_]*)+)/")
            .find(out)?.groupValues?.getOrNull(1)
    }

    private fun startGameWatcher() {
        if (gameWatcherJob?.isActive == true) return
        gameWatcherJob = viewModelScope.launch(Dispatchers.IO) {
            var outsidePolls = 0
            while (isActive) {
                delay(3000)
                val sessionJson = uiState.value.gameSessionJson
                if (sessionJson.isBlank() || sessionJson == "{}") break
                val pkg = try {
                    JSONObject(sessionJson).optString("pkg", "")
                } catch (_: Exception) { "" }
                if (pkg.isBlank()) break
                val foreground = foregroundPackage()
                if (foreground != null && foreground != pkg && foreground != "com.hypernexus") {
                    outsidePolls++
                    if (outsidePolls >= 2) {
                        restoreGameSessionInternal()
                        break
                    }
                } else {
                    outsidePolls = 0
                }
            }
        }
    }

    fun restoreGameSession() {
        viewModelScope.launch(Dispatchers.IO) { restoreGameSessionInternal() }
    }

    private suspend fun restoreGameSessionInternal() {
        val sessionJson = uiState.value.gameSessionJson
        if (sessionJson.isBlank() || sessionJson == "{}") return
        val session = try { JSONObject(sessionJson) } catch (_: Exception) { JSONObject() }
        if (session.has("zen_mode")) writeSetting("global", "zen_mode", session.optString("zen_mode", ""))
        if (session.has("screen_off_timeout")) {
            writeSetting("system", "screen_off_timeout", session.optString("screen_off_timeout", ""))
        }
        if (session.has("accelerometer_rotation")) {
            writeSetting("system", "accelerometer_rotation", session.optString("accelerometer_rotation", ""))
        }
        if (session.has("user_rotation")) {
            writeSetting("system", "user_rotation", session.optString("user_rotation", ""))
        }
        repository.updateGameSessionJson("{}")
        gameWatcherJob?.cancel()
        gameWatcherJob = null
    }

    /** Aplica un perfil de juego completo vía Shizuku. */
    fun applyGameProfile(context: Context, packageName: String, profile: GameProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            val bridge = privilegedActions.bridge
            val downscale = profile.downscaleFactor()
            val fps = profile.effectiveFps()
            // Android 14+ acepta --user 0; en versiones anteriores se prueba
            // la sintaxis clásica. Solo se cuenta éxito si una responde bien.
            val userPart = if (Build.VERSION.SDK_INT >= 34) "--user 0 " else ""
            val custom = bridge.executeShellCommand(
                "cmd game set --mode custom --downscale $downscale --fps $fps $userPart$packageName"
            )
            if (custom.first != 0) {
                bridge.executeShellCommand(
                    "cmd game set --mode custom --downscale $downscale --fps $fps $packageName"
                )
            }
            if (profile.priorityMode) {
                bridge.executeShellCommand("cmd activity set-standby-bucket $packageName active")
                bridge.executeShellCommand("cmd deviceidle whitelist +$packageName")
                bridge.executeShellCommand("appops set $packageName RUN_IN_BACKGROUND allow")
            }
            if (profile.compactBeforePlay || profile.cleanRam) {
                val packages = _installedApps.value
                    .map { it.packageName }
                    .filter { it != packageName }
                if (packages.isNotEmpty()) packEngine.compactBackground(packages)
                else privilegedActions.clearSmartCache()
            }
            restoreGameSessionInternal()
            if (profile.doNotDisturb || profile.keepScreenOn || profile.lockRotation) {
                val session = JSONObject().put("pkg", packageName)
                if (profile.doNotDisturb) session.put("zen_mode", readSetting("global", "zen_mode"))
                if (profile.keepScreenOn) {
                    session.put("screen_off_timeout", readSetting("system", "screen_off_timeout"))
                }
                if (profile.lockRotation) {
                    session.put("accelerometer_rotation", readSetting("system", "accelerometer_rotation"))
                    session.put("user_rotation", readSetting("system", "user_rotation"))
                }
                repository.updateGameSessionJson(session.toString())
            }
            if (profile.doNotDisturb) {
                bridge.executeShellCommand("settings put global zen_mode 1")
            }
            if (profile.keepScreenOn) {
                bridge.executeShellCommand("settings put system screen_off_timeout 2147483647")
            }
            if (profile.lockRotation) {
                bridge.executeShellCommand("settings put system accelerometer_rotation 0")
                bridge.executeShellCommand("settings put system user_rotation 1")
            }
            if (profile.doNotDisturb || profile.keepScreenOn || profile.lockRotation) {
                startGameWatcher()
            }
            if (profile.dex2oat) privilegedActions.compileAppSpeed(packageName)
            if (profile.hz != 0) setRefreshRate(context, profile.hz)
        }
    }

    fun clearGameCache(packageName: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val first = privilegedActions.bridge
                .executeShellCommand("pm clear --cache-only $packageName")
            val ok = if (first.first == 0) true else privilegedActions.bridge
                .executeShellCommand("cmd package clear --cache-only $packageName").first == 0
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    fun toggleThresholdRamPurger(enable: Boolean) {
        viewModelScope.launch {
            repository.updateThresholdRamPurger(enable)
        }
    }

    fun toggleDohAntiThrottling(enable: Boolean) {
        viewModelScope.launch {
            repository.updateDohAntiThrottling(enable)
        }
    }

    fun toggleInputLagBypass(enable: Boolean) {
        viewModelScope.launch {
            repository.updateInputLagBypass(enable)
            privilegedActions.setInputLagBypass(enable)
        }
    }

    fun toggleZramGamer(enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateZramGamer(enable)
            val swappiness = if (enable) "130" else "60"
            val pressure = if (enable) "50" else "100"
            privilegedActions.bridge.executeShellCommand(
                "echo $swappiness > /proc/sys/vm/swappiness 2>/dev/null; " +
                "echo $pressure > /proc/sys/vm/vfs_cache_pressure 2>/dev/null; " +
                "setprop persist.sys.zram_tuning ${if (enable) 1 else 0}"
            )
        }
    }

    fun togglePrivateDns(enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePrivateDns(enable)
            val mode = if (enable) "hostname" else "opportunistic"
            val specifier = if (enable) "one.one.one.one" else ""
            val commands = if (enable) {
                listOf(
                    "settings put global private_dns_mode $mode",
                    "settings put global private_dns_specifier $specifier"
                )
            } else {
                listOf("settings put global private_dns_mode opportunistic")
            }
            privilegedActions.bridge.executeScript(commands)
        }
    }

    fun toggleGlassEffect(enable: Boolean) {
        viewModelScope.launch {
            repository.updateGlassEffect(enable)
        }
    }

    fun setGameFpsTarget(fps: Int) {
        viewModelScope.launch {
            repository.updateGameFpsTarget(fps)
        }
    }

    fun setGameDownscale(enable: Boolean) {
        viewModelScope.launch {
            repository.updateGameDownscale(enable)
        }
    }

    fun selectGameTarget(packageName: String) {
        viewModelScope.launch {
            repository.updateGameTargetPackage(packageName)
        }
    }

    // ---------- Perfiles por juego / Hibernar (persistencia real) ----------
    fun saveGameProfile(packageName: String, profile: GameProfile) {
        viewModelScope.launch {
            repository.saveGameProfile(packageName, profile)
        }
    }

    /** Quita un juego de "Configura tu juego" (perfil + marca Optimizado +
     *  añadido) y lo oculta de la lista. Para traerlo de vuelta, basta
     *  añadirlo de nuevo con "+ Añadir juego". */
    fun removeGameConfig(packageName: String) {
        viewModelScope.launch {
            repository.removeGameProfile(packageName)
            repository.removeAddedGamePackage(packageName)
            repository.hideGamePackage(packageName)
        }
    }

    fun addGamePackage(packageName: String) {
        viewModelScope.launch {
            repository.addAddedGamePackage(packageName)
        }
    }

    fun addHibernatedApp(packageName: String) {
        viewModelScope.launch {
            repository.addHibernatedApp(packageName)
        }
    }

    fun removeHibernatedApp(packageName: String) {
        viewModelScope.launch {
            repository.removeHibernatedApp(packageName)
        }
    }

    fun clearHibernatedApps() {
        viewModelScope.launch {
            repository.clearHibernatedApps()
        }
    }

    fun selectVpnTarget(packageName: String) {
        viewModelScope.launch {
            repository.updateVpnState(uiState.value.vpnActive, packageName)
        }
    }

    fun toggleFixedPerformanceMode(enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateFixedPerformanceMode(enable)
            privilegedActions.setFixedPerformanceMode(enable)
        }
    }

    fun toggleHwuiEglOptimized(enable: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateHwuiEglOptimized(enable)
            privilegedActions.setExtremeHwuiEglOptimization(enable)
        }
    }

    fun setAppLanguage(langCode: String) {
        viewModelScope.launch {
            repository.updateAppLanguage(langCode)
        }
    }

    fun completeShizukuOnboarding() {
        viewModelScope.launch {
            repository.updateShizukuOnboardingDone(true)
        }
    }

    fun applySharedConfig(context: Context, config: com.hypernexus.data.SharedConfigData) {
        viewModelScope.launch(Dispatchers.IO) {
            if (config.refreshRate > 0) setRefreshRate(context, config.refreshRate)
            config.windowScale?.let {
                repository.updateWindowScale(it)
                privilegedActions.setWindowScale(it)
            }
            config.transitionScale?.let {
                repository.updateTransitionScale(it)
                privilegedActions.setTransitionScale(it)
            }
            config.animatorScale?.let {
                repository.updateAnimatorScale(it)
                privilegedActions.setAnimatorScale(it)
            }
            repository.updateDisableHwOverlays(config.disableHwOverlays)
            privilegedActions.setDisableHwOverlays(config.disableHwOverlays)
            repository.updateHwuiEglOptimized(config.hwuiEglOptimized)
            privilegedActions.setExtremeHwuiEglOptimization(config.hwuiEglOptimized)
            repository.updateFixedPerformanceMode(config.fixedPerformanceMode)
            privilegedActions.setFixedPerformanceMode(config.fixedPerformanceMode)
            repository.updateCompositionType(config.compositionType)
            privilegedActions.setCompositionType(config.compositionType)
            repository.updateRenderer(config.graphicsRenderer)
            privilegedActions.configureGpuRenderer(config.graphicsRenderer)
            repository.updateSfHardwareAccel(config.sfHardwareAccel)
            privilegedActions.setSfHardwareAcceleration(config.sfHardwareAccel)
            repository.updateFluidGraphics(config.fluidGraphics)
            privilegedActions.setFluidGraphics(config.fluidGraphics)
            toggleZramGamer(config.zramGamer)
            repository.updateThresholdRamPurger(config.thresholdRamPurger)
            togglePrivateDns(config.privateDnsEnabled)
            repository.updateDohAntiThrottling(config.dohAntiThrottling)

            // ===== Packs inteligentes: todos los switches llevan código =====
            togglePack("deep_rest", config.packDeepRest)
            repository.updatePackDeepRestLevel(config.packDeepRestLevel)
            togglePack("silence", config.packSilence)
            setPackSilenceDelay(config.packSilenceDelayMinutes)
            togglePack("extreme_saver", config.packExtremeSaver)
            togglePack("smart_cleanup", config.packSmartCleanup)
            togglePack("silent_privacy", config.packSilentPrivacy)
            togglePack("battery_hunter", config.packBatteryHunter)
            setBatteryHunterSensitivity(config.packBatteryHunterSensitivity)
            repository.updateMultitaskMode(config.multitaskMode)

            // ===== Zona avanzada: todos los switches llevan código =====
            togglePack("adv_bloatware", config.advancedBloatware)
            togglePack("adv_google_ads", config.advancedGoogleAds)
            togglePack("adv_gms_doze", config.advancedGmsDoze)
            togglePack("adv_analytics", config.advancedAnalytics)
            togglePack("adv_light_ui", config.advancedLightUi)

            // Perfiles por juego del código (si los trae): se guardan y el
            // juego queda marcado como Optimizado. Los códigos viejos (sin
            // "gp") simplemente no traen nada y no cambian nada.
            config.gameProfiles.forEach { (pkg, profile) ->
                repository.saveGameProfile(pkg, profile)
            }
        }
    }

    fun applyUniversalOptimalProfile() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateWindowScale(0f)
            privilegedActions.setWindowScale(0f)
            repository.updateTransitionScale(0f)
            privilegedActions.setTransitionScale(0f)
            repository.updateAnimatorScale(0.5f)
            privilegedActions.setAnimatorScale(0.5f)

            repository.updateDisableHwOverlays(true)
            privilegedActions.setDisableHwOverlays(true)
            repository.updateCompositionType("gpu")
            privilegedActions.setCompositionType("gpu")
            repository.updateFluidGraphics(false)
            privilegedActions.setFluidGraphics(false)
            repository.updateSfHardwareAccel(true)
            privilegedActions.setSfHardwareAcceleration(true)
            repository.updateBoosterSkiaGl(true)
            privilegedActions.setBoosterRenderSkiaGl(true)

            repository.updateThresholdRamPurger(true)
            toggleZramGamer(true)
            repository.updateHwuiEglOptimized(true)
            privilegedActions.setExtremeHwuiEglOptimization(true)
        }
    }

    fun resetAllToFactoryDefaults() {
        viewModelScope.launch(Dispatchers.IO) {
            // 1. Escalas de animación a 1.0x
            repository.updateWindowScale(1.0f)
            privilegedActions.setWindowScale(1.0f)
            repository.updateTransitionScale(1.0f)
            privilegedActions.setTransitionScale(1.0f)
            repository.updateAnimatorScale(1.0f)
            privilegedActions.setAnimatorScale(1.0f)

            // 2. Resolución y DPI nativos
            privilegedActions.bridge.executeScript(listOf("wm size reset", "wm density reset"))
            repository.updateDpi(0)

            // 3. Hardware, Overlays, CPU y Renderizado por defecto
            repository.updateDisableHwOverlays(false)
            privilegedActions.setDisableHwOverlays(false)
            repository.updateMsaa4x(false)
            privilegedActions.setForced4xMsaa(false)
            repository.updatePerfGovernor(false)
            privilegedActions.setPerformanceGovernor(false)
            repository.updateFixedPerformanceMode(false)
            privilegedActions.setFixedPerformanceMode(false)
            repository.updateHwuiEglOptimized(false)
            privilegedActions.setExtremeHwuiEglOptimization(false)

            // 4. Gráficos y Composición
            repository.updateCompositionType("default")
            privilegedActions.setCompositionType("default")
            repository.updateRenderer("default")
            privilegedActions.configureGpuRenderer("default")
            repository.updateFluidGraphics(false)
            privilegedActions.setFluidGraphics(false)
            repository.updateSfHardwareAccel(false)
            privilegedActions.setSfHardwareAcceleration(false)
            repository.updateBoosterSkiaGl(false)
            privilegedActions.setBoosterRenderSkiaGl(false)
            repository.updateBoosterVulkan(false)
            privilegedActions.setBoosterRenderVulkan(false)

            // 5. Memoria, Red y Tacto
            repository.updateThresholdRamPurger(false)
            toggleZramGamer(false)
            repository.updateInputLagBypass(false)
            privilegedActions.setInputLagBypass(false)
            repository.updateFastTouch(false)
            repository.updateHighPerformance(false)
            togglePrivateDns(false)

            // 6. Perfiles por juego: quita también los ajustes aplicados
            // en "Configura tu juego" (perfiles, marcas y añadidos).
            repository.clearAllGameProfiles()

            // 7. Packs 2.1 y zona avanzada: revertir con sus respaldos.
            resetPacksInternal()
        }
    }

    fun applySmartAssistantProfile(
        renderer: String,
        enableHwuiEgl: Boolean,
        enableZram: Boolean,
        enableRamPurger: Boolean,
        disableGlass: Boolean,
        enableLowPowerDoze: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // Siempre usar GPU para dibujar en perfiles asistidos
            repository.updateCompositionType("gpu")
            privilegedActions.setCompositionType("gpu")
            repository.updateSfHardwareAccel(true)
            privilegedActions.setSfHardwareAcceleration(true)
            repository.updateDisableHwOverlays(true)
            privilegedActions.setDisableHwOverlays(true)

            // Renderizado recomendado (vulkan, vulkan_lite, opengl)
            repository.updateRenderer(renderer)
            privilegedActions.configureGpuRenderer(renderer)
            if (renderer == "opengl") {
                repository.updateBoosterSkiaGl(true)
                privilegedActions.setBoosterRenderSkiaGl(true)
            }

            // Ajustes según diagnóstico
            repository.updateHwuiEglOptimized(enableHwuiEgl)
            privilegedActions.setExtremeHwuiEglOptimization(enableHwuiEgl)
            toggleZramGamer(enableZram)
            repository.updateThresholdRamPurger(enableRamPurger)
            if (disableGlass) {
                repository.updateGlassEffect(false)
            }
            if (enableLowPowerDoze) {
                repository.updateFixedPerformanceMode(false)
                privilegedActions.setFixedPerformanceMode(false)
                privilegedActions.bridge.executeShellCommand("dumpsys deviceidle force-idle")
            }
        }
    }

    private fun startMemoryThresholdMonitoring() {
        thresholdJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(8000)
                try {
                    val usagePercent = readMemoryUsagePercent()
                    if (usagePercent >= 85) {
                        privilegedActions.clearSmartCache()
                        Timber.i("Limpieza silenciosa por umbral de memoria ejecutada (%d%%)", usagePercent)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun readMemoryUsagePercent(): Int {
        return try {
            val file = File("/proc/meminfo")
            if (file.exists()) {
                val lines = file.readLines()
                val totalKb = lines.firstOrNull { it.startsWith("MemTotal:") }
                    ?.filter { it.isDigit() }?.toLongOrNull() ?: 1L
                val availKb = lines.firstOrNull { it.startsWith("MemAvailable:") }
                    ?.filter { it.isDigit() }?.toLongOrNull() ?: 0L
                val used = (totalKb - availKb).coerceAtLeast(0)
                ((used.toDouble() / totalKb.toDouble()) * 100).toInt()
            } else 50
        } catch (_: Exception) {
            50
        }
    }

    fun toggleVpnTunnel(context: Context, targetPackage: String, enable: Boolean) {
        viewModelScope.launch {
            repository.updateVpnState(enable, targetPackage)
            val useDoh = uiState.value.dohAntiThrottling
            val intent = Intent(context, HyperNexusVpnService::class.java).apply {
                action = if (enable) HyperNexusVpnService.ACTION_START else HyperNexusVpnService.ACTION_STOP
                if (enable) {
                    putExtra(HyperNexusVpnService.EXTRA_TARGET_PACKAGE, targetPackage)
                    putExtra(HyperNexusVpnService.EXTRA_USE_DOH, useDoh)
                }
            }
            if (enable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    fun setRefreshRate(context: Context, rate: Int) {
        viewModelScope.launch {
            repository.updateRefreshRate(rate)
            privilegedActions.forceRefreshRate(rate)
            val intent = Intent(context, RefreshRateKeeperService::class.java).apply {
                putExtra("TARGET_HZ", rate)
            }
            if (rate > 0) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            } else {
                context.stopService(intent)
            }
        }
    }

    fun optimizePing(onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val res = privilegedActions.optimizePing()
            onSuccess(res.second)
        }
    }

    /**
     * v25 DPI exacto. El bug histórico (elegir 320 y que quedara ~190-200)
     * venía de aplicar un valor proporcional/recortado en vez del elegido.
     * Ahora se manda `wm density <dpi>` tal cual (valor absoluto, sin
     * ratios), se lee de vuelta con `wm density` y se guarda/muestra el
     * valor REAL que quedó. onResult(actual, ok) corre en Main.
     */
    fun setDisplayDpi(dpi: Int, onResult: (actual: Int?, ok: Boolean) -> Unit = { _, _ -> }) {
        viewModelScope.launch(Dispatchers.IO) {
            var actual: Int? = null
            var ok = false
            try {
                val safe = dpi.coerceIn(120, 640)
                privilegedActions.bridge.executeShellCommand("wm density $safe")
                val read = privilegedActions.bridge.executeShellCommand("wm density").second
                actual = Regex("Override density:\\s*(\\d+)").find(read)?.groupValues?.get(1)?.toIntOrNull()
                    ?: Regex("Physical density:\\s*(\\d+)").find(read)?.groupValues?.get(1)?.toIntOrNull()
                    ?: Regex("(\\d+)").find(read)?.groupValues?.get(1)?.toIntOrNull()
                ok = actual == safe
                repository.updateDpi(actual ?: safe)
            } catch (e: Throwable) {
                Timber.e(e, "setDisplayDpi falló")
            }
            withContext(Dispatchers.Main) { onResult(actual, ok) }
        }
    }

    fun setTransitionScale(scale: Float) {
        viewModelScope.launch {
            repository.updateTransitionScale(scale)
            privilegedActions.setTransitionScale(scale)
        }
    }

    fun setAnimatorScale(scale: Float) {
        viewModelScope.launch {
            repository.updateAnimatorScale(scale)
            privilegedActions.setAnimatorScale(scale)
        }
    }

    fun setWindowScale(scale: Float) {
        viewModelScope.launch {
            repository.updateWindowScale(scale)
            privilegedActions.setWindowScale(scale)
        }
    }

    fun applyScreenResolution(width: Int, height: Int, currentWidth: Int = 0, currentDpi: Int = 0) {
        viewModelScope.launch(Dispatchers.IO) {
            if (width <= 0 || height <= 0) {
                privilegedActions.bridge.executeScript(listOf("wm size reset", "wm density reset"))
            } else {
                val cmds = mutableListOf("wm size ${width}x${height}")
                if (currentWidth > 0 && currentDpi > 0) {
                    val proportionalDpi = ((currentDpi.toFloat() * (width.toFloat() / currentWidth.toFloat())).toInt()).coerceIn(120, 640)
                    cmds.add("wm density $proportionalDpi")
                }
                privilegedActions.bridge.executeScript(cmds)
            }
        }
    }

    fun toggleDisableHwOverlays(enable: Boolean) {
        viewModelScope.launch {
            repository.updateDisableHwOverlays(enable)
            privilegedActions.setDisableHwOverlays(enable)
        }
    }

    fun toggleForced4xMsaa(enable: Boolean) {
        viewModelScope.launch {
            repository.updateMsaa4x(enable)
            privilegedActions.setForced4xMsaa(enable)
        }
    }

    fun togglePerfGovernor(enable: Boolean) {
        viewModelScope.launch {
            repository.updatePerfGovernor(enable)
            privilegedActions.setPerformanceGovernor(enable)
        }
    }

    fun toggleHighPriorityDex2oat(enable: Boolean) {
        viewModelScope.launch {
            repository.updateHighPriorityDex2oat(enable)
            privilegedActions.setHighPriorityDex2oat(enable)
        }
    }

    fun toggleFluidGraphics(enable: Boolean) {
        viewModelScope.launch {
            repository.updateFluidGraphics(enable)
            privilegedActions.setFluidGraphics(enable)
        }
    }

    fun toggleSfHardwareAccel(enable: Boolean) {
        viewModelScope.launch {
            repository.updateSfHardwareAccel(enable)
            privilegedActions.setSfHardwareAcceleration(enable)
        }
    }

    fun toggleGpuPacing(enable: Boolean) {
        viewModelScope.launch {
            repository.updateGpuPacing(enable)
            privilegedActions.setGpuPacingControl(enable)
        }
    }

    fun setCompositionType(type: String) {
        viewModelScope.launch {
            repository.updateCompositionType(type)
            privilegedActions.setCompositionType(type)
        }
    }

    fun toggleThermalController(enable: Boolean) {
        viewModelScope.launch {
            repository.updateThermalController(enable)
            privilegedActions.setThermalController(enable)
        }
    }

    fun toggleTouchscreenOptimized(enable: Boolean) {
        viewModelScope.launch {
            repository.updateTouchscreenOptimized(enable)
            privilegedActions.setTouchscreenOptimized(enable)
        }
    }

    fun toggleBoosterSkiaGl(enable: Boolean) {
        viewModelScope.launch {
            repository.updateBoosterSkiaGl(enable)
            privilegedActions.setBoosterRenderSkiaGl(enable)
        }
    }

    fun toggleBoosterVulkan(enable: Boolean) {
        viewModelScope.launch {
            repository.updateBoosterVulkan(enable)
            privilegedActions.setBoosterRenderVulkan(enable)
        }
    }

    fun toggleModule(id: String, scriptPayload: String) {
        viewModelScope.launch {
            val isNowActive = !uiState.value.activeModules.contains(id)
            repository.toggleModuleActive(id)
            if (isNowActive) {
                privilegedActions.executeScriptRaw(scriptPayload)
            }
        }
    }

    fun installCustomModule(path: String) {
        viewModelScope.launch {
            repository.addInstalledModule(path)
        }
    }

    fun removeCustomModule(path: String) {
        viewModelScope.launch {
            repository.removeInstalledModule(path)
        }
    }

    fun toggleVsync(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateVsync(enabled)
            if (enabled) privilegedActions.disableVsync()
        }
    }

    fun toggleDirtyRegions(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDirtyRegions(enabled)
            if (enabled) privilegedActions.disableDirtyRegions()
        }
    }

    fun toggleShowDirty(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateShowDirty(enabled)
            privilegedActions.showDirtyRegions(enabled)
        }
    }

    fun toggleForceGpu(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateForceGpu(enabled)
            privilegedActions.forceGpuRendering(enabled)
        }
    }

    fun toggleHwuiCache(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateHwuiCache(enabled)
            if (enabled) privilegedActions.optimizeHwuiCache()
        }
    }

    fun toggleDex2oat(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDex2oat(enabled)
            if (enabled) privilegedActions.enableDex2OatSpeed()
        }
    }

    fun toggleHighPerformance(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateHighPerformance(enabled)
            if (enabled) privilegedActions.enableHighPerformance()
        }
    }

    fun toggleFastTouch(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateFastTouch(enabled)
            if (enabled) privilegedActions.enableFastTouch()
        }
    }

    fun toggleSilentLogging(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSilentLogging(enabled)
            if (enabled) privilegedActions.disableLogging()
        }
    }

    fun setGraphicsRenderer(type: String) {
        viewModelScope.launch {
            repository.updateRenderer(type)
            privilegedActions.configureGpuRenderer(type)
        }
    }

    fun setFpsOverlay(active: Boolean) {
        viewModelScope.launch {
            repository.updateFpsOverlay(active)
        }
    }

    fun toggleFavoriteCommand(cmd: String) {
        viewModelScope.launch {
            repository.toggleFavoriteCommand(cmd)
        }
    }

    // ============================================================
    // SYNC METHODS - Called from screens on ON_RESUME
    // ============================================================
    fun syncSystemState() {
        viewModelScope.launch(Dispatchers.IO) {
            val bridge = privilegedActions.bridge
            try {
                // NOTA: los toggles que administra la propia app (Input Lag, ZRAM,
                // DoH, DNS privado) NO se sincronizan desde el sistema, porque eso
                // pisaba la preferencia guardada y el switch volvía a OFF.
                // Aquí solo se reflejan ajustes que pueden cambiar desde fuera.

                // Disable HW Overlays (solo si el prop devuelve algo definitivo)
                val hwOverlay = bridge.executeShellCommand("getprop debug.sf.disable_hw_overlays")
                if (hwOverlay.first == 0) {
                    val raw = hwOverlay.second.trim()
                    if (raw.isNotEmpty()) {
                        val current = raw == "1"
                        if (current != uiState.value.disableHwOverlays) {
                            repository.updateDisableHwOverlays(current)
                        }
                    }
                }

                // Force 4x MSAA
                val msaa = bridge.executeShellCommand("getprop debug.egl.force_msaa")
                if (msaa.first == 0) {
                    val raw = msaa.second.trim()
                    if (raw.isNotEmpty()) {
                        val current = raw == "4"
                        if (current != uiState.value.msaa4x) {
                            repository.updateMsaa4x(current)
                        }
                    }
                }

                // Performance Governor
                val gov = bridge.executeShellCommand("cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor")
                if (gov.first == 0) {
                    val raw = gov.second.trim().lowercase()
                    if (raw.isNotEmpty()) {
                        val current = raw == "performance"
                        if (current != uiState.value.perfGovernor) {
                            repository.updatePerfGovernor(current)
                        }
                    }
                }

                // Escalas de animación (solo si se pudo parsear un float real)
                val trans = bridge.executeShellCommand("settings get global transition_animation_scale")
                if (trans.first == 0) {
                    val parsed = trans.second.trim().toFloatOrNull()
                    if (parsed != null && kotlin.math.abs(parsed - (uiState.value.transitionScale ?: parsed)) > 0.01f) {
                        repository.updateTransitionScale(parsed)
                    }
                }

                val anim = bridge.executeShellCommand("settings get global animator_duration_scale")
                if (anim.first == 0) {
                    val parsed = anim.second.trim().toFloatOrNull()
                    if (parsed != null && kotlin.math.abs(parsed - (uiState.value.animatorScale ?: parsed)) > 0.01f) {
                        repository.updateAnimatorScale(parsed)
                    }
                }

                val win = bridge.executeShellCommand("settings get global window_animation_scale")
                if (win.first == 0) {
                    val parsed = win.second.trim().toFloatOrNull()
                    if (parsed != null && kotlin.math.abs(parsed - (uiState.value.windowScale ?: parsed)) > 0.01f) {
                        repository.updateWindowScale(parsed)
                    }
                }

                // DPI (parsea correctamente la salida de 'wm density')
                val dpi = bridge.executeShellCommand("wm density")
                if (dpi.first == 0) {
                    val output = dpi.second.trim()
                    // Busca el primer número en la salida (Physical density: 320, Override density: 320, o solo 320)
                    val parsed = output.split("\\s+".toRegex())
                        .map { it.replace(")", "").replace("(", "") }
                        .filter { it.all { it.isDigit() } }
                        .firstOrNull()?.toIntOrNull()
                    if (parsed != null && parsed != uiState.value.displayDpi) {
                        repository.updateDpi(parsed)
                    }
                }

            } catch (_: Exception) {
                // Sync best-effort
            }
        }
    }

    fun syncGraphicsState() {
        viewModelScope.launch(Dispatchers.IO) {
            val bridge = privilegedActions.bridge
            try {
                // Igual que en Rendimiento: nunca se escribe false por un fallo
                // de lectura. Solo se aplica un valor cuando es concluyente.

                val fluid = bridge.executeShellCommand("getprop debug.sf.latch_unsignaled")
                if (fluid.first == 0) {
                    val raw = fluid.second.trim()
                    if (raw.isNotEmpty()) {
                        val current = raw == "1"
                        if (current != uiState.value.fluidGraphics) repository.updateFluidGraphics(current)
                    }
                }

                val sf = bridge.executeShellCommand("getprop debug.sf.hw")
                if (sf.first == 0) {
                    val raw = sf.second.trim()
                    if (raw.isNotEmpty()) {
                        val current = raw == "1"
                        if (current != uiState.value.sfHardwareAccel) repository.updateSfHardwareAccel(current)
                    }
                }

                val pacing = bridge.executeShellCommand("getprop debug.sf.early_phase_offset_ns")
                if (pacing.first == 0) {
                    val parsed = pacing.second.trim().toLongOrNull()
                    if (parsed != null) {
                        val current = parsed != 0L
                        if (current != uiState.value.gpuPacingControl) repository.updateGpuPacing(current)
                    }
                }

                val thermal = bridge.executeShellCommand("getprop debug.thermal.bypass")
                if (thermal.first == 0) {
                    val raw = thermal.second.trim()
                    if (raw.isNotEmpty()) {
                        val current = raw == "1"
                        if (current != uiState.value.thermalController) repository.updateThermalController(current)
                    }
                }

                val touch = bridge.executeShellCommand("getprop persist.sys.Touchscreen.tap_response_time")
                if (touch.first == 0) {
                    val parsed = touch.second.trim().toFloatOrNull()
                    if (parsed != null) {
                        val current = parsed < 0.01f
                        if (current != uiState.value.touchscreenOptimized) repository.updateTouchscreenOptimized(current)
                    }
                }

                val renderer = bridge.executeShellCommand("getprop debug.hwui.renderer")
                if (renderer.first == 0) {
                    val raw = renderer.second.trim()
                    if (raw.isNotEmpty()) {
                        val skia = raw.contains("skiagl", ignoreCase = true)
                        if (skia != uiState.value.boosterSkiaGl) repository.updateBoosterSkiaGl(skia)
                        val vulkan = raw.contains("skiavk", ignoreCase = true)
                        if (vulkan != uiState.value.boosterVulkan) repository.updateBoosterVulkan(vulkan)
                    }
                }

                // Composición: solo si el sistema devuelve un token conocido
                val comp = bridge.executeShellCommand("getprop persist.sys.composition.type")
                if (comp.first == 0) {
                    val mapped = when (comp.second.trim().lowercase()) {
                        "gpu" -> "GPU"
                        "c2d", "cpu" -> "CPU"
                        "dynamic" -> "Dynamic"
                        else -> null
                    }
                    if (mapped != null && mapped != uiState.value.compositionType) {
                        repository.updateCompositionType(mapped)
                    }
                }

            } catch (_: Exception) {
                // Sync best-effort
            }
        }
    }

    /**
     * ZRAM es una preferencia administrada por la app. No se sincroniza desde
     * el sistema para no pisar el switch cuando el shell no aplica el cambio.
     */
    fun syncExperimentalState() {
        // Intencionalmente vacío: la preferencia manda.
    }

    /**
     * DoH y DNS privado son preferencias administradas por la app. No se
     * sincronizan desde el sistema para evitar que el switch se revierta.
     */
    fun syncSecurityState() {
        // Intencionalmente vacío: la preferencia manda.
    }

    override fun onCleared() {
        silenceDelayJob?.cancel()
        gameWatcherJob?.cancel()
        val ctx = appContext
        val receiver = screenReceiver
        if (ctx != null && receiver != null) {
            try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {}
        }
        super.onCleared()
    }

}
