package com.hypernexus.ui

import org.json.JSONObject

/** Resultado honesto de un pack: cuántos ajustes aplicaron de cuántos. */
data class PackResult(
    val applied: Int,
    val total: Int,
    val backupJson: String,
    val detail: String = ""
) {
    val success: Boolean get() = applied > 0
}

/**
 * Motor de packs 2.1.
 *
 * Reglas:
 * - Solo comandos shell/settings/device_config/cmd/pm/am/appops vía Shizuku.
 * - Nada de /sys, /proc ni root.
 * - Antes de aplicar se leen y guardan los valores originales en JSON.
 * - Al apagar se restaura el original; si no existía, se borra la clave.
 * - Si la ROM no acepta un ajuste, cuenta como no aplicado (no se finge).
 *
 * El ítem 21 (bloquear sync de device_config) queda como soporte interno
 * opcional y NO como switch visible: bloquear la sincronización puede
 * impedir que Android restaure valores y complica el revertido seguro.
 */
class PackEngine(
    private val execute: (String) -> Pair<Boolean, String>
) {
    private data class Spec(
        val key: String,
        val read: String?,
        val apply: String,
        val revert: String?,
        val optionalIfMissing: Boolean = false,
        val expectedAfter: String? = null
    )

    fun apply(id: String, level: String, existingBackupsJson: String): PackResult {
        val specs = specsFor(id, level)
        if (specs.isEmpty()) return PackResult(0, 0, existingBackupsJson)
        val backups = parseObject(existingBackupsJson)
        val packBackup = backups.optJSONObject(id) ?: JSONObject()

        // 1) Respaldo de originales (solo la primera vez por clave).
        specs.forEach { spec ->
            if (spec.read != null && !packBackup.has(spec.key)) {
                val (_, out) = safeExec(spec.read)
                val value = out.trim().lineSequence().firstOrNull()?.trim().orEmpty()
                packBackup.put(spec.key, if (value == "null") "" else value)
            }
        }
        backups.put(id, packBackup)

        // 2) Aplicar y verificar cuando se puede leer de vuelta.
        var applied = 0
        var total = 0
        specs.forEach { spec ->
            if (spec.optionalIfMissing && spec.read != null) {
                val original = packBackup.optString(spec.key, "")
                if (original.isBlank()) return@forEach
            }
            total++
            val (ok, out) = safeExec(spec.apply)
            val looksOk = ok && !out.contains("Exception", ignoreCase = true) &&
                !out.contains("Unknown command", ignoreCase = true) &&
                !out.contains("not found", ignoreCase = true) &&
                !out.contains("absent", ignoreCase = true) &&
                !out.contains("guarded", ignoreCase = true) &&
                !out.contains("unsupported", ignoreCase = true)
            val verified = if (looksOk && spec.read != null && spec.expectedAfter != null) {
                val (_, after) = safeExec(spec.read)
                after.trim().lineSequence().firstOrNull()?.trim() == spec.expectedAfter
            } else looksOk
            if (verified) applied++
        }
        return PackResult(applied, total, backups.toString())
    }

    fun revert(id: String, level: String, existingBackupsJson: String): PackResult {
        if (id == "battery_hunter") return revertBatteryHunter(existingBackupsJson)
        val specs = specsFor(id, level)
        val backups = parseObject(existingBackupsJson)
        val packBackup = backups.optJSONObject(id) ?: JSONObject()
        var restored = 0
        var total = 0
        specs.asReversed().forEach { spec ->
            val template = spec.revert ?: return@forEach
            total++
            val original = packBackup.optString(spec.key, "")
            val command = template.replace("%ORIGINAL%", shellQuote(original))
                .replace("%ORIGINAL_RAW%", original)
            val (ok, out) = safeExec(command)
            if (ok && !out.contains("Exception", ignoreCase = true)) restored++
        }
        // Solo se limpia el respaldo si se restauró todo; si algo falló,
        // se conserva para poder reintentar apagar.
        if (total == 0 || restored == total) backups.remove(id)
        return PackResult(restored, total, backups.toString())
    }

    /** Acción inmediata: compactar apps en fondo (sin cerrarlas). */
    fun compactBackground(packages: List<String>): PackResult {
        val targets = packages.distinct().take(48)
        var done = 0
        targets.forEach { pkg ->
            if (!isSafePackage(pkg)) return@forEach
            val (ok, out) = safeExec("cmd activity compact full $pkg")
            if (ok && !out.contains("Exception", ignoreCase = true)) done++
        }
        return PackResult(done, targets.size, "{}")
    }

    /** Cazabatería reversible: exige evidencia repetida antes de restringir. */
    fun batteryHunterRestrict(existingBackupsJson: String, sensitivity: String): PackResult {
        val backups = parseObject(existingBackupsJson)
        val hunter = backups.optJSONObject("battery_hunter") ?: JSONObject()
        val counts = hunter.optJSONObject("counts") ?: JSONObject()
        val restricted = hunter.optJSONObject("restricted") ?: JSONObject()
        val threshold = when (sensitivity) { "low" -> 3; "high" -> 1; else -> 2 }
        val evidence = mutableMapOf<String, Int>()
        listOf("dumpsys alarm", "dumpsys power").forEach { command ->
            val (ok, out) = safeExec(command)
            if (!ok) return@forEach
            out.lineSequence().forEach { line ->
                if (!line.contains("Alarm", true) && !line.contains("WakeLock", true) &&
                    !line.contains("wakeup", true) && !line.contains("PARTIAL_WAKE_LOCK", true)
                ) return@forEach
                packageRegex.findAll(line).map { it.value }.distinct().forEach { pkg ->
                    if (!isProtectedPackage(pkg)) evidence[pkg] = (evidence[pkg] ?: 0) + 1
                }
            }
        }
        var applied = 0
        var eligible = 0
        evidence.entries.sortedByDescending { it.value }.take(24).forEach { (pkg, hits) ->
            val totalHits = counts.optInt(pkg, 0) + hits
            counts.put(pkg, totalHits)
            if (totalHits < threshold || restricted.has(pkg)) return@forEach
            eligible++
            val originalOps = safeExec("appops get $pkg RUN_IN_BACKGROUND").second.trim()
            val originalBucket = safeExec("cmd activity get-standby-bucket $pkg").second.trim()
            val commands = listOf(
                "appops set $pkg RUN_IN_BACKGROUND ignore",
                "appops set $pkg RUN_ANY_IN_BACKGROUND ignore",
                "cmd activity set-standby-bucket $pkg restricted",
                "am set-inactive $pkg true"
            )
            var okCount = 0
            commands.forEach { if (safeExec(it).first) okCount++ }
            if (okCount > 0) {
                applied++
                restricted.put(pkg, JSONObject()
                    .put("ops", originalOps)
                    .put("bucket", originalBucket)
                    .put("hits", totalHits))
            }
        }
        hunter.put("counts", counts)
        hunter.put("restricted", restricted)
        backups.put("battery_hunter", hunter)
        val detail = "evidence=" + evidence.size + ",restricted=" + restricted.length()
        return PackResult(applied, maxOf(eligible, 1), backups.toString(), detail)
    }

    fun revertBatteryHunter(existingBackupsJson: String): PackResult {
        val backups = parseObject(existingBackupsJson)
        val hunter = backups.optJSONObject("battery_hunter") ?: JSONObject()
        val restricted = hunter.optJSONObject("restricted") ?: JSONObject()
        var restored = 0
        var total = 0
        restricted.keys().forEach { pkg ->
            if (!isSafePackage(pkg)) return@forEach
            total++
            val original = restricted.optJSONObject(pkg) ?: JSONObject()
            val bucket = original.optString("bucket", "active").lineSequence().firstOrNull()?.trim()
                ?.takeIf { it in setOf("active", "working_set", "frequent", "rare", "restricted", "never") }
                ?: "active"
            var okCount = 0
            listOf(
                "appops set $pkg RUN_IN_BACKGROUND default",
                "appops set $pkg RUN_ANY_IN_BACKGROUND default",
                "cmd activity set-standby-bucket $pkg $bucket",
                "am set-inactive $pkg false"
            ).forEach { if (safeExec(it).first) okCount++ }
            if (okCount > 0) restored++
        }
        if (total == 0 || restored == total) {
            hunter.remove("restricted")
            hunter.remove("counts")
            if (hunter.length() == 0) backups.remove("battery_hunter") else backups.put("battery_hunter", hunter)
        }
        return PackResult(restored, total, backups.toString(), "restricted=" + total)
    }

    private val packageRegex = Regex("[a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z][a-zA-Z0-9_]*)+")

    private fun isProtectedPackage(pkg: String): Boolean {
        if (pkg == "com.hypernexus" || pkg == "android" || pkg.startsWith("com.android.") ||
            pkg.startsWith("com.google.android.gms") || pkg.startsWith("com.google.android.gsf")
        ) return true
        val protected = setOf(
            "com.whatsapp", "org.telegram.messenger", "com.google.android.apps.messaging",
            "com.android.mms", "com.google.android.dialer", "com.android.dialer",
            "com.google.android.deskclock", "com.android.deskclock",
            "com.google.android.inputmethod.latin", "com.android.launcher3",
            "com.google.android.apps.nexuslauncher", "com.google.android.calendar",
            "com.android.calendar", "com.google.android.apps.maps", "com.waze"
        )
        return pkg in protected || pkg.contains("launcher", true) || pkg.contains("keyboard", true) ||
            pkg.contains("inputmethod", true) || pkg.contains("deskclock", true)
    }

    private fun safeExec(command: String): Pair<Boolean, String> = try {
        execute(command)
    } catch (_: Throwable) {
        false to ""
    }

    private fun parseObject(json: String): JSONObject = try {
        if (json.isBlank()) JSONObject() else JSONObject(json)
    } catch (_: Exception) {
        JSONObject()
    }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    private fun isSafePackage(pkg: String): Boolean =
        pkg.matches(Regex("[A-Za-z0-9_.]+"))

    private fun setting(namespace: String, key: String, value: String): Spec = Spec(
        key = "$namespace.$key",
        read = "settings get $namespace $key",
        apply = "settings put $namespace $key ${shellQuote(value)}",
        revert = "if [ -z %ORIGINAL% ]; then settings delete $namespace $key; else settings put $namespace $key %ORIGINAL%; fi",
        expectedAfter = value
    )

    private fun deviceConfig(namespace: String, key: String, value: String): Spec = Spec(
        key = "dc.$namespace.$key",
        read = "device_config get $namespace $key",
        apply = "device_config put $namespace $key ${shellQuote(value)}",
        revert = "if [ -z %ORIGINAL% ]; then device_config delete $namespace $key; else device_config put $namespace $key %ORIGINAL%; fi",
        expectedAfter = value
    )

    private fun packageDisabled(pkg: String): Spec = Spec(
        key = "pkg.$pkg",
        read = "pm list packages -d $pkg",
        apply = "if pm list packages $pkg | grep -q $pkg; then pm disable-user --user 0 $pkg; else echo absent; fi",
        // Si ya estaba deshabilitado antes, se deja como estaba.
        revert = "if [ -z %ORIGINAL% ]; then pm enable $pkg; else echo keep-disabled; fi"
    )

    private fun componentDisabled(component: String): Spec = Spec(
        key = "cmp.$component",
        read = "pm list packages -d ${component.substringBefore('/')}",
        apply = "pm disable $component",
        revert = "pm enable $component"
    )

    private fun specsFor(id: String, level: String): List<Spec> = when (id) {
        "deep_rest" -> deepRestSpecs(level)
        "silence" -> listOf(
            setting("global", "ble_scan_always_enabled", "0"),
            setting("global", "bluetooth_ble_scan_always_enabled", "0"),
            setting("global", "fast_pair_enabled", "0"),
            setting("secure", "nearby_sharing_enabled", "0"),
            deviceConfig("bluetooth", "ble_scan_background_enabled", "false")
        )
        "extreme_saver" -> listOf(
            setting(
                "global", "battery_saver_constants",
                "advertise_is_enabled=false,enable_datasaver=true,enable_night_mode=false," +
                    "launch_boost_disabled=true,vibration_disabled=true,animation_disabled=true," +
                    "soundtrigger_disabled=true,fullbackup_deferred=true,keyvalue_backup_deferred=true," +
                    "gps_mode=2,adjust_brightness_disabled=false,adjust_brightness_factor=0.5," +
                    "force_all_apps_standby=true,force_background_check=true," +
                    "optional_sensors_disabled=true,aod_disabled=true,quick_doze_enabled=true"
            ),
            Spec(
                key = "system.smart_pixels_enable",
                read = "settings get system smart_pixels_enable",
                apply = "settings put system smart_pixels_enable 1",
                revert = "if [ -z %ORIGINAL% ]; then settings delete system smart_pixels_enable; else settings put system smart_pixels_enable %ORIGINAL%; fi",
                optionalIfMissing = true,
                expectedAfter = "1"
            )
        )
        "smart_cleanup" -> listOf(
            // Guardas: no limpiar fuerte si está caliente o con poca batería.
            Spec(
                key = "action.trim_caches",
                read = null,
                apply = "level=\$(dumpsys battery | grep -m1 'level:' | tr -dc '0-9'); " +
                    "temp=\$(dumpsys battery | grep -m1 'temperature:' | tr -dc '0-9'); " +
                    "if [ \"\${level:-100}\" -ge 20 ] && [ \"\${temp:-0}\" -le 420 ]; then pm trim-caches 999G; else echo guarded; fi",
                revert = null
            ),
            Spec(
                key = "action.art_cleanup",
                read = null,
                apply = "cmd package art cleanup || pm art cleanup || echo unsupported",
                revert = null
            ),
            Spec(
                key = "action.art_optimize",
                read = null,
                apply = "level=\$(dumpsys battery | grep -m1 'level:' | tr -dc '0-9'); " +
                    "temp=\$(dumpsys battery | grep -m1 'temperature:' | tr -dc '0-9'); " +
                    "if [ \"\${level:-100}\" -ge 30 ] && [ \"\${temp:-0}\" -le 400 ]; then cmd package compile -a -m speed-profile; else echo guarded; fi",
                revert = null
            )
        )
        "silent_privacy" -> listOf(
            setting("global", "send_action_app_error", "0"),
            setting("global", "netstats_enabled", "0"),
            setting("secure", "limit_ad_tracking", "1"),
            setting("global", "personalized_ads_enabled", "0"),
            deviceConfig("adservices", "ad_measurement_enabled", "false"),
            deviceConfig("adservices", "topics_enabled", "false"),
            deviceConfig("adservices", "fledge_enabled", "false"),
            deviceConfig("privacy", "usage_stats_enabled", "false")
        )
        "battery_hunter" -> emptyList()
        "adv_bloatware" -> listOf(
            "com.facebook.appmanager",
            "com.facebook.services",
            "com.facebook.system",
            "com.netflix.partner.activation",
            "com.amazon.appmanager",
            "com.microsoft.skydrive"
        ).map { packageDisabled(it) }
        "adv_google_ads" -> listOf(
            componentDisabled("com.google.android.gms/com.google.android.gms.ads.AdActivity"),
            componentDisabled("com.google.android.gms/com.google.android.gms.measurement.service.MeasurementBrokerService"),
            setting("secure", "limit_ad_tracking", "1")
        )
        "adv_gms_doze" -> listOf(
            Spec(
                key = "gms.whitelist",
                read = "cmd deviceidle whitelist | grep com.google.android.gms || true",
                apply = "cmd deviceidle whitelist -com.google.android.gms; appops set com.google.android.gms RUN_IN_BACKGROUND ignore",
                revert = "appops set com.google.android.gms RUN_IN_BACKGROUND default; if [ -n %ORIGINAL% ]; then cmd deviceidle whitelist +com.google.android.gms; fi"
            )
        )
        "adv_analytics" -> listOf(
            "com.facebook.analytics",
            "com.samsung.android.analytics",
            "com.google.android.gms.measurement",
            "com.miui.analytics"
        ).map { packageDisabled(it) }
        "adv_light_ui" -> listOf(
            setting("global", "disable_window_blurs", "1"),
            setting("global", "window_blur_enabled", "0"),
            setting("secure", "blur_enabled", "0")
        )
        else -> emptyList()
    }

    private fun deepRestSpecs(level: String): List<Spec> {
        val strong = level == "strong"
        val idleConstants = if (strong) {
            "inactive_to=60000,sensing_to=0,locating_to=30000,location_accuracy=20.0," +
                "motion_inactive_to=60000,idle_after_inactive_to=60000,idle_pending_to=60000," +
                "max_idle_pending_to=120000,idle_pending_factor=2.0,idle_to=1800000," +
                "max_idle_to=21600000,idle_factor=2.0,min_time_to_alarm=1800000," +
                "max_temp_app_whitelist_duration=300000,mms_temp_app_whitelist_duration=60000," +
                "sms_temp_app_whitelist_duration=20000"
        } else {
            "inactive_to=180000,sensing_to=0,locating_to=30000,location_accuracy=20.0," +
                "motion_inactive_to=180000,idle_after_inactive_to=120000,idle_pending_to=120000," +
                "max_idle_pending_to=300000,idle_pending_factor=2.0,idle_to=3600000," +
                "max_idle_to=21600000,idle_factor=2.0,min_time_to_alarm=900000," +
                "max_temp_app_whitelist_duration=300000,mms_temp_app_whitelist_duration=60000," +
                "sms_temp_app_whitelist_duration=20000"
        }
        val protected = listOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.google.android.inputmethod.latin",
            "com.android.launcher3",
            "com.google.android.apps.nexuslauncher"
        )
        return listOf(
            setting("global", "device_idle_constants", idleConstants),
            setting("global", "app_standby_enabled", "1"),
            deviceConfig("activity_manager", "use_freezer", "true"),
            deviceConfig("activity_manager", "freezer_debounce_timeout", if (strong) "5000" else "10000"),
            deviceConfig("activity_manager", "bg_auto_restrict_abusive_apps", "1"),
            deviceConfig("jobscheduler", "flexibility_enabled", "true"),
            deviceConfig("jobscheduler", "runtime_free_quota_max_limit_ms", if (strong) "300000" else "600000"),
            deviceConfig("jobscheduler", "min_periodic_flex_ms", if (strong) "1800000" else "900000"),
            deviceConfig("alarm_manager", "alarm_quota_enabled", "true")
        ) + protected.map { pkg ->
            Spec(
                key = "whitelist.$pkg",
                read = "cmd deviceidle whitelist | grep $pkg || true",
                apply = "if pm list packages $pkg | grep -q $pkg; then cmd deviceidle whitelist +$pkg; else echo absent; fi",
                revert = "if [ -z %ORIGINAL% ]; then cmd deviceidle whitelist -$pkg; else echo keep-whitelisted; fi"
            )
        }
    }
}
