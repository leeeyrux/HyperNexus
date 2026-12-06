package com.hypernexus

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

class PrivilegedActions(val bridge: ShizukuBridge) {

    suspend fun forceRefreshRate(rate: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (rate <= 0) {
            listOf(
                "settings delete system peak_refresh_rate",
                "settings delete system min_refresh_rate",
                "settings delete system user_refresh_rate",
                "settings delete global oneplus_screen_refresh_rate",
                "settings delete system miui_refresh_rate",
                "setprop debug.layout.force_refresh_rate 0"
            )
        } else {
            listOf(
                "settings put system peak_refresh_rate $rate.0",
                "settings put system min_refresh_rate $rate.0",
                "settings put system user_refresh_rate $rate",
                "settings put global oneplus_screen_refresh_rate ${if (rate >= 90) 2 else 1}",
                "settings put system miui_refresh_rate $rate",
                "service call SurfaceFlinger 1035 i32 $rate",
                "setprop debug.layout.force_refresh_rate $rate"
            )
        }
        executeScriptWithValidation(commands, "Force Refresh Rate: $rate Hz")
    }

    suspend fun setInputLagBypass(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (enable) {
            listOf(
                "setprop persist.sys.touch.latency 0",
                "setprop debug.touch.latency 0",
                "setprop persist.sys.touch_low_latency 1",
                "echo 0 > /sys/devices/virtual/touch/touch_dev/sample_time 2>/dev/null",
                "setprop view.touch_slop 1"
            )
        } else {
            listOf(
                "setprop persist.sys.touch.latency 1",
                "setprop debug.touch.latency 1",
                "setprop view.touch_slop 8"
            )
        }
        executeScriptWithValidation(commands, "Input Lag Bypass: $enable")
    }

    suspend fun setBufferbloatMitigation(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (enable) {
            listOf(
                "setprop net.ipv4.tcp_congestion_control bbr",
                "setprop net.core.default_qdisc fq",
                "sysctl -w net.ipv4.tcp_congestion_control=bbr 2>/dev/null",
                "sysctl -w net.core.default_qdisc=fq 2>/dev/null"
            )
        } else {
            listOf(
                "setprop net.ipv4.tcp_congestion_control cubic"
            )
        }
        executeScriptWithValidation(commands, "Bufferbloat Mitigation: $enable")
    }

    suspend fun optimizePing(): Pair<Int, String> = withContext(Dispatchers.IO) {
        val commands = listOf(
            "ndc resolver flushdefaultif",
            "setprop net.dns1 1.1.1.1",
            "setprop net.dns2 1.0.0.1",
            "setprop net.tcp.buffersize.wifi 524288,1048576,2097152,4096,262144,1048576"
        )
        commands.forEach { bridge.executeShellCommand(it) }
        0 to "DNS Flush ejecutado y Cloudflare DNS inyectado"
    }

    suspend fun setTransitionScale(scale: Float): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("settings put global transition_animation_scale $scale"), "Transition Scale: $scale")
    }

    suspend fun setAnimatorScale(scale: Float): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("settings put global animator_duration_scale $scale"), "Animator Scale: $scale")
    }

    suspend fun setWindowScale(scale: Float): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("settings put global window_animation_scale $scale"), "Window Scale: $scale")
    }

    suspend fun changeDisplayDensity(dpi: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val cmd = if (dpi == 0) "wm density reset" else "wm density $dpi"
        val result = executeScriptWithValidation(listOf(cmd), "Change Density: $dpi")
        
        // Verify the DPI was actually applied by reading it back
        if (result.isSuccess && dpi != 0) {
            Thread.sleep(500) // Give system time to apply
            val verifyResult = bridge.executeShellCommand("wm density")
            if (verifyResult.first == 0) {
                val output = verifyResult.second.trim()
                // Parse output like "Physical density: 320" or "Override density: 320"
                val appliedDpi = output.split(" ").lastOrNull()
                    ?.replace(")", "") // Remove trailing parenthesis if present
                    ?.toIntOrNull()
                if (appliedDpi != null && appliedDpi != dpi) {
                    Timber.w("DPI mismatch: requested %d but system applied %d", dpi, appliedDpi)
                }
            }
        }
        result
    }

    suspend fun setDisableHwOverlays(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        executeScriptWithValidation(listOf(
            "setprop debug.sf.disable_hw_overlays $v",
            "service call SurfaceFlinger 1008 i32 ${if (enable) 1 else 0}"
        ), "Disable HW Overlays: $enable")
    }

    suspend fun setForced4xMsaa(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "4" else "0"
        executeScriptWithValidation(listOf("setprop debug.egl.force_msaa $v"), "Force 4x MSAA: $enable")
    }

    suspend fun setPerformanceGovernor(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val gov = if (enable) "performance" else "schedutil"
        val count = Runtime.getRuntime().availableProcessors()
        val cmds = (0 until count).map { "echo $gov > /sys/devices/system/cpu/cpu$it/cpufreq/scaling_governor 2>/dev/null" }
        executeScriptWithValidation(cmds, "Performance Governor: $gov")
    }

    suspend fun setHighPriorityDex2oat(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val threads = if (enable) "8" else "4"
        val cmds = listOf(
            "setprop dalvik.vm.dex2oat-threads $threads",
            "setprop dalvik.vm.boot-dex2oat-threads $threads",
            "setprop dalvik.vm.dex2oat-cpu-set 0,1,2,3,4,5,6,7"
        )
        executeScriptWithValidation(cmds, "High-Priority Dex2oat: $enable")
    }

    suspend fun configureGpuRenderer(type: String): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = when (type.lowercase()) {
            "vulkan_booster" -> listOf(
                "setprop debug.hwui.renderer skiavk",
                "setprop renderthread.skia.pipeline SkiaVulkan",
                "setprop debug.renderengine.backend 2",
                "setprop debug.hwui.use_buffer_age true",
                "setprop debug.hwui.texture_cache_size 72",
                "setprop debug.hwui.r_buffer_cache_size 16"
            )
            "vulkan" -> listOf(
                "setprop debug.hwui.renderer skiavk",
                "setprop renderthread.skia.pipeline SkiaVulkan",
                "setprop debug.renderengine.backend 2"
            )
            "vulkan_lite" -> listOf(
                "setprop debug.hwui.renderer skiavk",
                "setprop debug.hwui.texture_cache_size 16",
                "setprop debug.renderengine.backend 2"
            )
            "opengl" -> listOf(
                "setprop debug.hwui.renderer skiagl",
                "setprop debug.hwui.renderer opengl",
                "setprop renderthread.skia.pipeline SkiaGL"
            )
            "opengl_lite" -> listOf(
                "setprop debug.hwui.renderer skiagl",
                "setprop debug.egl.force_msaa 0",
                "setprop debug.hwui.fps_divisor 1"
            )
            else -> listOf("setprop debug.hwui.renderer skiagl")
        }
        executeScriptWithValidation(commands, "GPU Renderer: $type")
    }

    suspend fun setFluidGraphics(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        val commands = listOf(
            "setprop debug.sf.latch_unsignaled $v",
            "setprop debug.sf.disable_client_composition_cache $v",
            "setprop debug.sf.enable_gl_backpressure $v"
        )
        executeScriptWithValidation(commands, "Fluid Graphics: $enable")
    }

    suspend fun setSfHardwareAcceleration(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        val commands = listOf(
            "setprop debug.sf.hw $v",
            "setprop debug.sf.disable_hw_overlays $v",
            "setprop persist.sys.composition.type ${if (enable) "gpu" else "dyn"}"
        )
        executeScriptWithValidation(commands, "SF HW Acceleration: $enable")
    }

    suspend fun setGpuPacingControl(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (enable) {
            listOf(
                "setprop debug.sf.early_phase_offset_ns 500000",
                "setprop debug.sf.early_gl_phase_offset_ns 3000000",
                "setprop debug.sf.high_fps_early_phase_offset_ns 500000",
                "setprop debug.sf.high_fps_early_gl_phase_offset_ns 3000000"
            )
        } else {
            listOf(
                "setprop debug.sf.early_phase_offset_ns 0",
                "setprop debug.sf.early_gl_phase_offset_ns 0"
            )
        }
        executeScriptWithValidation(commands, "GPU Pacing: $enable")
    }

    suspend fun setCompositionType(type: String): Result<Unit> = withContext(Dispatchers.IO) {
        val mode = when (type.lowercase()) {
            "cpu" -> "c2d"
            "gpu" -> "gpu"
            else -> "dyn"
        }
        val commands = listOf(
            "setprop persist.sys.composition.type $mode",
            "setprop debug.composition.type $mode"
        )
        executeScriptWithValidation(commands, "Composition Type: $mode")
    }

    suspend fun setThermalController(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        val commands = listOf(
            "setprop debug.thermal.bypass $v",
            "setprop persist.sys.thermal.mitigation ${if (enable) "disabled" else "enabled"}",
            "settings put global thermal_limit_refresh $v",
            "cmd power set-mode ${if (enable) "0" else "1"}"
        )
        executeScriptWithValidation(commands, "Thermal Controller: $enable")
    }

    suspend fun setTouchscreenOptimized(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (enable) {
            listOf(
                "setprop persist.sys.Touchscreen.tap_response_time 0.005",
                "setprop persist.sys.enable.fast_rendering 1",
                "setprop touch.pressure.scale 0.001",
                "setprop view.touch_slop 2"
            )
        } else {
            listOf(
                "setprop persist.sys.Touchscreen.tap_response_time 0.02",
                "setprop view.touch_slop 8"
            )
        }
        executeScriptWithValidation(commands, "Touchscreen Optimized: $enable")
    }

    suspend fun setBoosterRenderSkiaGl(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        val commands = listOf(
            "setprop debug.hwui.renderer skiagl",
            "setprop renderthread.skia.pipeline SkiaGL",
            "setprop debug.hwui.render_dirty_regions false",
            "setprop debug.egl.swapinterval $v"
        )
        executeScriptWithValidation(commands, "Booster SkiaGL: $enable")
    }

    suspend fun setBoosterRenderVulkan(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = if (enable) {
            listOf(
                "setprop debug.hwui.renderer skiavk",
                "setprop renderthread.skia.pipeline SkiaVulkan",
                "setprop debug.renderengine.backend 2",
                "setprop debug.hwui.texture_cache_size 88"
            )
        } else {
            listOf("setprop debug.hwui.renderer skiagl")
        }
        executeScriptWithValidation(commands, "Booster Vulkan: $enable")
    }

    suspend fun cleanHyperEngine(): Pair<Int, String> = withContext(Dispatchers.IO) {
        val commands = listOf(
            "pm trim-caches 999G",
            "fstrim -v /data",
            "am kill-all",
            "rm -rf /data/local/tmp/* 2>/dev/null",
            "echo 3 > /proc/sys/vm/drop_caches"
        )
        commands.forEach { bridge.executeShellCommand(it) }
        0 to "Caché, búferes y memoria purgados correctamente"
    }

    suspend fun executeScriptRaw(content: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        bridge.executeShellCommand(content)
    }

    suspend fun enableDex2OatSpeed(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("settings put global pm.dexopt.bg-dexopt speed-profile", "cmd package compile -m speed-profile -a"),
            "Global Dex2Oat Speed"
        )
    }

    suspend fun compileAppSpeed(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("cmd package compile -m speed -f $packageName"), "DEX2OAT Speed: $packageName")
    }

    suspend fun applyGameMode(packageName: String, fps: Int = 120, downscale: Float = 1.0f): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = mutableListOf(
            "cmd game mode performance $packageName",
            "cmd game set --mode 2 $packageName"
        )
        if (fps > 0) commands.add("cmd game set --fps $fps $packageName")
        if (downscale < 1.0f) commands.add("cmd game set --downscale $downscale $packageName")
        executeScriptWithValidation(commands, "Game API Tuner: $packageName")
    }

    suspend fun enableHighPerformance(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop persist.sys.performance_enabled 3", "settings put global window_animation_scale 0.5"),
            "High Performance"
        )
    }

    suspend fun enableGamingMode(): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = listOf(
            "setprop persist.sys.performance_enabled 3",
            "setprop debug.sf.disable_hw_overlays 1",
            "setprop persist.sys.Touchscreen.tap_response_time 0.01",
            "setprop persist.sys.enable.fast_rendering 1",
            "cmd power set-mode 0",
            "settings put global window_animation_scale 0.25",
            "settings put global transition_animation_scale 0.25",
            "settings put global animator_duration_scale 0.25"
        )
        executeScriptWithValidation(commands, "Gaming Mode Extreme")
    }

    suspend fun enableFastTouch(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop persist.sys.Touchscreen.tap_response_time 0.02", "setprop persist.sys.enable.fast_rendering 1"),
            "Fast Touch"
        )
    }

    suspend fun disableLogging(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop persist.sys.log.tag.event OFF", "setprop persist.sys.enable_logs false"),
            "Disable Logging"
        )
    }

    suspend fun forceGpuRendering(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enable) "1" else "0"
        executeScriptWithValidation(listOf("setprop debug.egl.hw $v", "setprop debug.sf.hw $v"), "Force GPU: $enable")
    }

    suspend fun disableVsync(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop debug.hwui.disable_vsync true", "setprop persist.sys.stable.fps.enable true"),
            "Disable VSYNC"
        )
    }

    suspend fun disableDirtyRegions(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop debug.hwui.render_dirty_regions false", "setprop debug.hwui.show_dirty_regions false"),
            "Disable Dirty Regions"
        )
    }

    suspend fun showDirtyRegions(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("setprop debug.hwui.show_dirty_regions ${if (enable) "true" else "false"}"), "Show Dirty Regions: $enable")
    }

    suspend fun configureAntialiasing(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val v = if (enabled) "4" else "0"
        executeScriptWithValidation(listOf("setprop debug.egl.force_msaa $v"), "Antialiasing: $enabled")
    }

    suspend fun optimizeHwuiCache(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(
            listOf("setprop debug.hwui.texture_cache_size 24", "setprop debug.hwui.layer_cache_size 8"),
            "HWUI Cache Optimization"
        )
    }

    suspend fun clearSmartCache(): Result<Unit> = withContext(Dispatchers.IO) {
        val commands = listOf("pm trim-caches 4096G", "fstrim -v /data")
        executeScriptWithValidation(commands, "Smart Cache Cleaner")
    }

    suspend fun killBackgroundApps(): Result<Unit> = withContext(Dispatchers.IO) {
        executeScriptWithValidation(listOf("cmd activity kill-all", "am kill-all"), "Smart App Killer")
    }

    suspend fun setFixedPerformanceMode(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val state = if (enable) "true" else "false"
        executeScriptWithValidation(
            listOf("cmd power set-fixed-performance-mode-enabled $state"),
            "Fixed Performance Mode: $state"
        )
    }

    suspend fun setExtremeHwuiEglOptimization(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val cmds = if (enable) {
            listOf(
                "setprop debug.hwui.disable_vsync true",
                "setprop debug.hwui.show_dirty_regions false",
                "setprop debug.hwui.render_dirty_regions false",
                "setprop debug.hwui.texture_cache_size 0",
                "setprop debug.hwui.layer_cache_size 2",
                "setprop debug.hwui.path_cache_size 1",
                "setprop debug.hwui.text_large_cache_width 512",
                "setprop debug.hwui.text_large_cache_height 256",
                "setprop debug.hwui.text_small_cache_width 256",
                "setprop debug.hwui.text_small_cache_height 128",
                "setprop debug.hwui.drop_shadow_cache false",
                "setprop debug.hwui.overdraw false",
                "setprop debug.hwui.fps_overlay 0",
                "setprop debug.graphic.quality 0",
                "setprop debug.egl.force_msaa false",
                "setprop debug.egl.force_fxaa false",
                "setprop debug.egl.force_taa false",
                "setprop debug.egl.force_ssaa false",
                "setprop debug.egl.force_smaa false",
                "setprop debug.egl.force_mlaa false",
                "setprop debug.egl.force_txaa false",
                "setprop debug.egl.force_csaa false",
                "setprop debug.hwui.show_layers_updates false",
                "setprop debug.hwui.show_overdraw false",
                "setprop debug.hwui.profile false"
            )
        } else {
            listOf(
                "setprop debug.hwui.disable_vsync false",
                "setprop debug.graphic.quality 1"
            )
        }
        executeScriptWithValidation(cmds, "HWUI/EGL Ultra Optimization: $enable")
    }

    private suspend fun executeScriptWithValidation(commands: List<String>, scriptName: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Timber.i("Lanzando: %s", scriptName)
            bridge.executeScript(commands)
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Fallo en: %s", scriptName)
            Result.failure(e)
        }
    }
}
