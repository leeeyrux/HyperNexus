package com.hypernexus.workers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.BatteryManager
import android.os.PowerManager
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hypernexus.ShizukuBridge
import com.hypernexus.data.PreferencesRepository
import com.hypernexus.ui.PackEngine
import com.hypernexus.ui.PackResult
import kotlinx.coroutines.delay
import timber.log.Timber
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object PackWorkScheduler {
    private const val CLEANUP = "hypernexus_smart_cleanup"
    private const val SILENCE = "hypernexus_silence_verify"

    fun scheduleCleanup(context: Context, runNow: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresBatteryNotLow(true)
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()
        val periodic = PeriodicWorkRequestBuilder<SmartCleanupWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        runCatching { WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(CLEANUP, ExistingPeriodicWorkPolicy.UPDATE, periodic) }.onFailure { Timber.e(it, "WorkManager cleanup schedule falló") }
        if (runNow) {
            val once = OneTimeWorkRequestBuilder<SmartCleanupWorker>()
                .setConstraints(constraints)
                .build()
            runCatching { WorkManager.getInstance(context.applicationContext).enqueue(once) }.onFailure { Timber.e(it, "WorkManager cleanup once falló") }
        }
    }

    fun cancelCleanup(context: Context) {
        runCatching { WorkManager.getInstance(context.applicationContext).cancelUniqueWork(CLEANUP) }.onFailure { Timber.e(it, "WorkManager cleanup cancel falló") }
    }

    fun scheduleSilenceVerify(context: Context) {
        val periodic = PeriodicWorkRequestBuilder<SilenceVerifyWorker>(15, TimeUnit.MINUTES)
            .build()
        runCatching { WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(SILENCE, ExistingPeriodicWorkPolicy.UPDATE, periodic) }.onFailure { Timber.e(it, "WorkManager silence schedule falló") }
    }

    fun cancelSilenceVerify(context: Context) {
        runCatching { WorkManager.getInstance(context.applicationContext).cancelUniqueWork(SILENCE) }.onFailure { Timber.e(it, "WorkManager silence cancel falló") }
    }
}

private suspend fun connectedBridge(context: Context): ShizukuBridge? {
    val bridge = ShizukuBridge(context.applicationContext)
    bridge.bindService()
    repeat(30) {
        if (bridge.isConnected.value) return bridge
        delay(100)
    }
    return if (bridge.isConnected.value) bridge else null
}

private fun packEngine(bridge: ShizukuBridge): PackEngine = PackEngine { command ->
    val (code, output) = bridge.executeShellCommand(command)
    (code == 0) to output
}

private fun historyWith(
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

class SmartCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val repository = PreferencesRepository(applicationContext)
            val settings = repository.settingsFlow.first()
            if (!settings.packSmartCleanup) return Result.success()

            val battery = applicationContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) level * 100 / scale else 100
            val temperature = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (!charging || percent < 30 || temperature > 400) return Result.success()

            val stat = StatFs(applicationContext.filesDir.absolutePath)
            val freeBefore = stat.availableBytes
            val bridge = connectedBridge(applicationContext) ?: return Result.retry()
            val result = packEngine(bridge).apply(
                "smart_cleanup",
                settings.packDeepRestLevel,
                settings.packBackupsJson
            )
            val freeAfter = StatFs(applicationContext.filesDir.absolutePath).availableBytes
            val freedMb = ((freeAfter - freeBefore).coerceAtLeast(0L) / (1024L * 1024L))
            val detailed = result.copy(detail = "freed_mb=$freedMb")
            repository.updatePackRecord(
                id = "smart_cleanup",
                active = true,
                backupJson = detailed.backupJson,
                historyJson = historyWith(settings.packHistoryJson, "smart_cleanup", detailed, true)
            )
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

class SilenceVerifyWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val repository = PreferencesRepository(applicationContext)
            val settings = repository.settingsFlow.first()
            if (!settings.packSilence) return Result.success()
            val power = applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val audio = applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val exception = audio.mode != AudioManager.MODE_NORMAL || audio.isMusicActive
            val bridge = connectedBridge(applicationContext) ?: return Result.retry()
            val engine = packEngine(bridge)
            if (!power.isInteractive && !exception && !settings.packSilenceApplied) {
                val result = engine.apply("silence", settings.packDeepRestLevel, settings.packBackupsJson)
                repository.updatePackRecord(
                    "silence",
                    true,
                    result.backupJson,
                    historyWith(settings.packHistoryJson, "silence", result, true)
                )
                repository.updatePackSilenceApplied(result.success)
            } else if ((power.isInteractive || exception) && settings.packSilenceApplied) {
                val result = engine.revert("silence", settings.packDeepRestLevel, settings.packBackupsJson)
                repository.updatePackRecord(
                    "silence",
                    true,
                    result.backupJson,
                    historyWith(settings.packHistoryJson, "silence", result, false)
                )
                repository.updatePackSilenceApplied(false)
            }
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}
