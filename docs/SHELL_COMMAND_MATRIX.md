# Matriz de Comandos Shell ↔ Features de HyperNexus

> **Propósito**: Auditoría de seguridad, onboarding de contributors, debugging.
> Cada fila = un comando `sh -c` ejecutado vía Shizuku. Columna `Toggle UI` = switch en la app que lo dispara.

---

## 📋 Índice por Pantalla

| Pantalla | Sección |
|----------|---------|
| Rendimiento | [Hz, DPI, Animaciones, Input Lag, Resolución, HW Overlays, MSAA, Governor, Glass, Fixed Perf, HWUI/EGL] |
| Gráficos | [Renderer, Composición, Fluid Graphics, SF HW Accel, GPU Pacing, Thermal, Touch, SkiaGL, Vulkan, VSync, Dirty Regions, Force GPU, HWUI Cache, Dex2oat, High Perf, Fast Touch, Silent Logging] |
| Seguridad | [Private DNS, DoH, Bufferbloat, Ping, VPN Gaming, Antivirus, Booster] |
| Experimental | [ZRAM, Hibernar Apps, Configurar Juego (perfil), Módulos custom] |
| Perfil de Juego | [Game Mode API, DEX2OAT, Resolución, Hz, FPS, VPN, DoH, RAM, Graphics Engine, Game Driver] |

---

## 🎯 Rendimiento

| # | Comando Shell | Toggle UI | Efecto Real | Archivo |
|---|---------------|-----------|-------------|---------|
| 1 | `settings put system peak_refresh_rate N`<br>`settings put system min_refresh_rate N`<br>`settings put system user_refresh_rate N`<br>`settings put global oneplus_screen_refresh_rate X`<br>`settings put system miui_refresh_rate N`<br>`service call SurfaceFlinger 1035 i32 N`<br>`setprop debug.layout.force_refresh_rate N` | Hz de Pantalla (60/90/120/144) | Fuerza refresh rate del panel. `N=0` = auto. | `PrivilegedActions.forceRefreshRate()` |
| 2 | `wm density N` / `wm density reset` | Tamaño de Interfaz (DPI) | Cambia DPI lógico. `N=320..500`. `reset` = nativo. | `PrivilegedActions.changeDisplayDensity()` |
| 3 | `settings put global transition_animation_scale S` | Animación de Transición | Velocidad transiciones entre actividades. `S=0..2`. | `PrivilegedActions.setTransitionScale()` |
| 4 | `settings put global animator_duration_scale S` | Animación General | Duración animaciones internas (lists, etc). `S=0..2`. | `PrivilegedActions.setAnimatorScale()` |
| 5 | `settings put global window_animation_scale S` | Animación de Ventanas | Apertura/cierre de ventanas. `S=0..2`. | `PrivilegedActions.setWindowScale()` |
| 6 | `setprop persist.sys.touch.latency 0`<br>`setprop debug.touch.latency 0`<br>`setprop persist.sys.touch_low_latency 1`<br>`echo 0 > /sys/devices/virtual/touch/touch_dev/sample_time`<br>`setprop view.touch_slop 1` | Respuesta Táctil Rápida (Input Lag Bypass) | Reduce latencia toque→frame. Props persistentes. | `PrivilegedActions.setInputLagBypass(true)` |
| 7 | `wm size WxH` / `wm size reset`<br>`wm density D` (proporcional) | Resolución de Pantalla | Cambia resolución física + DPI proporcional. `reset` = nativo. | `HyperNexusViewModel.applyScreenResolution()` |
| 8 | `setprop debug.sf.disable_hw_overlays 1`<br>`service call SurfaceFlinger 1008 i32 1` | GPU Directa (sin capas) | Desactiva composición por HW overlays → GPU dibuja directo. | `PrivilegedActions.setDisableHwOverlays(true)` |
| 9 | `setprop debug.egl.force_msaa 4` | Suavizado 4x (bordes) | Fuerza 4x MSAA system-wide. | `PrivilegedActions.setForced4xMsaa(true)` |
| 10 | `echo performance > /sys/devices/system/cpu/cpuN/cpufreq/scaling_governor` (∀ cores) | CPU al Máximo | Governor "performance" en todos los núcleos. | `PrivilegedActions.setPerformanceGovernor(true)` |
| 11 | `setprop debug.hwui.disable_vsync true`<br>`setprop debug.hwui.show_dirty_regions false`<br>`setprop debug.hwui.render_dirty_regions false`<br>`setprop debug.hwui.texture_cache_size 0`<br>`setprop debug.hwui.layer_cache_size 2`<br>`setprop debug.hwui.path_cache_size 1`<br>`setprop debug.hwui.text_large_cache_width 512`<br>`...` (18 props más) | Optimización Extrema HWUI / EGL | Desactiva VSync, sombras, caches, AA, overdraw, perfilado. | `PrivilegedActions.setExtremeHwuiEglOptimization(true)` |
| 12 | `cmd power set-fixed-performance-mode-enabled true` | Rendimiento Fijo (Android 11+) | Pide al sistema frecuencias estables sin throttling agresivo. | `PrivilegedActions.setFixedPerformanceMode(true)` |

---

## 🎨 Gráficos

| # | Comando Shell | Toggle UI | Efecto Real | Archivo |
|---|---------------|-----------|-------------|---------|
| 13 | `setprop debug.hwui.renderer skiavk`<br>`setprop renderthread.skia.pipeline SkiaVulkan`<br>`setprop debug.renderengine.backend 2`<br>`setprop debug.hwui.use_buffer_age true`<br>`setprop debug.hwui.texture_cache_size 72`<br>`setprop debug.hwui.r_buffer_cache_size 16` | Motor de gráficos → Vulkan Booster | Vulkan + SkiaVK + buffers grandes. Máximo rendimiento GPU. | `PrivilegedActions.configureGpuRenderer("vulkan_booster")` |
| 14 | `setprop debug.hwui.renderer skiavk`<br>`setprop renderthread.skia.pipeline SkiaVulkan`<br>`setprop debug.renderengine.backend 2` | Motor de gráficos → Vulkan | Vulkan estándar. | `PrivilegedActions.configureGpuRenderer("vulkan")` |
| 15 | `setprop debug.hwui.renderer skiavk`<br>`setprop debug.hwui.texture_cache_size 16`<br>`setprop debug.renderengine.backend 2` | Motor de gráficos → Vulkan Lite | Vulkan con caches mínimos (baja VRAM). | `PrivilegedActions.configureGpuRenderer("vulkan_lite")` |
| 16 | `setprop debug.hwui.renderer skiagl`<br>`setprop debug.hwui.renderer opengl`<br>`setprop renderthread.skia.pipeline SkiaGL` | Motor de gráficos → OpenGL | OpenGL + SkiaGL. Compatibilidad amplia. | `PrivilegedActions.configureGpuRenderer("opengl")` |
| 17 | `setprop debug.hwui.renderer skiagl`<br>`setprop debug.egl.force_msaa 0`<br>`setprop debug.hwui.fps_divisor 1` | Motor de gráficos → OpenGL Lite | OpenGL mínimo, sin MSAA forzado. | `PrivilegedActions.configureGpuRenderer("opengl_lite")` |
| 18 | `setprop debug.sf.latch_unsignaled 1`<br>`setprop debug.sf.disable_client_composition_cache 1`<br>`setprop debug.sf.enable_gl_backpressure 1` | Gráficos fluidos | Reduce frame drops, backpressure GL. | `PrivilegedActions.setFluidGraphics(true)` |
| 19 | `setprop debug.sf.hw 1`<br>`setprop debug.sf.disable_hw_overlays 1`<br>`setprop persist.sys.composition.type gpu` | Aceleración HW SurfaceFlinger | GPU compose + no overlays. | `PrivilegedActions.setSfHardwareAcceleration(true)` |
| 20 | `setprop debug.sf.early_phase_offset_ns 500000`<br>`setprop debug.sf.early_gl_phase_offset_ns 3000000`<br>`setprop debug.sf.high_fps_early_phase_offset_ns 500000`<br>`setprop debug.sf.high_fps_early_gl_phase_offset_ns 3000000` | Control de ritmo GPU | Ajusta fase temprana SF para alto FPS. | `PrivilegedActions.setGpuPacingControl(true)` |
| 21 | `setprop debug.thermal.bypass 1`<br>`setprop persist.sys.thermal.mitigation disabled`<br>`settings put global thermal_limit_refresh 1`<br>`cmd power set-mode 0` | Control térmico | Desactiva throttling térmico + modo performance. | `PrivilegedActions.setThermalController(true)` |
| 22 | `setprop persist.sys.Touchscreen.tap_response_time 0.005`<br>`setprop persist.sys.enable.fast_rendering 1`<br>`setprop touch.pressure.scale 0.001`<br>`setprop view.touch_slop 2` | Tacto optimizado | Touch ultra-rápido + render prioritario. | `PrivilegedActions.setTouchscreenOptimized(true)` |
| 23 | `setprop debug.hwui.renderer skiagl`<br>`setprop renderthread.skia.pipeline SkiaGL`<br>`setprop debug.hwui.render_dirty_regions false`<br>`setprop debug.egl.swapinterval 1` | SkiaGL | OpenGL + Skia pipeline + dirty regions off + VSync. | `PrivilegedActions.setBoosterRenderSkiaGl(true)` |
| 24 | `setprop debug.hwui.renderer skiavk`<br>`setprop renderthread.skia.pipeline SkiaVulkan`<br>`setprop debug.renderengine.backend 2`<br>`setprop debug.hwui.texture_cache_size 88` | Vulkan | Vulkan + SkiaVK + cache texturas 88MB. | `PrivilegedActions.setBoosterRenderVulkan(true)` |
| 25 | `setprop debug.hwui.disable_vsync true`<br>`setprop persist.sys.stable.fps.enable true` | VSync | Desactiva VSync + FPS estable. | `PrivilegedActions.disableVsync()` |
| 26 | `setprop debug.hwui.render_dirty_regions false`<br>`setprop debug.hwui.show_dirty_regions false` | Regiones sucias | Desactiva dirty region rendering + debug visual. | `PrivilegedActions.disableDirtyRegions()` |
| 27 | `setprop debug.hwui.show_dirty_regions true/false` | Mostrar regiones sucias | Overlay visual de áreas redibujadas. | `PrivilegedActions.showDirtyRegions()` |
| 28 | `setprop debug.egl.hw 1`<br>`setprop debug.sf.hw 1` | Forzar GPU | Fuerza renderizado por GPU en todo. | `PrivilegedActions.forceGpuRendering(true)` |
| 29 | `setprop debug.hwui.texture_cache_size 24`<br>`setprop debug.hwui.layer_cache_size 8` | Caché HWUI | Optimiza caches texturas/capas. | `PrivilegedActions.optimizeHwuiCache()` |
| 30 | `settings put global pm.dexopt.bg-dexopt speed-profile`<br>`cmd package compile -m speed-profile -a` | Dex2oat velocidad | Compilación AOT perfilada en background. | `PrivilegedActions.enableDex2OatSpeed()` |
| 31 | `setprop persist.sys.performance_enabled 3`<br>`settings put global window_animation_scale 0.5` | Alto rendimiento | Prop de performance + animaciones 0.5x. | `PrivilegedActions.enableHighPerformance()` |
| 32 | `setprop persist.sys.Touchscreen.tap_response_time 0.02`<br>`setprop persist.sys.enable.fast_rendering 1` | Tacto rápido | Touch response 20ms + fast rendering. | `PrivilegedActions.enableFastTouch()` |
| 33 | `setprop persist.sys.log.tag.event OFF`<br>`setprop persist.sys.enable_logs false` | Logs silenciosos | Apaga logging de eventos sistema. | `PrivilegedActions.disableLogging()` |

---

## 🔒 Seguridad

| # | Comando Shell | Toggle UI | Efecto Real | Archivo |
|---|---------------|-----------|-------------|---------|
| 34 | `settings put global private_dns_mode hostname`<br>`settings put global private_dns_specifier one.one.one.one` | DNS Privado (1.1.1.1) | DoT a Cloudflare. | `HyperNexusViewModel.togglePrivateDns(true)` |
| 35 | `settings put global private_dns_mode opportunistic` | DNS Privado (off) | Restaura DNS del operador. | `HyperNexusViewModel.togglePrivateDns(false)` |
| 36 | `setprop net.ipv4.tcp_congestion_control bbr`<br>`setprop net.core.default_qdisc fq`<br>`sysctl -w net.ipv4.tcp_congestion_control=bbr`<br>`sysctl -w net.core.default_qdisc=fq` | Bufferbloat Mitigation | BBR + FQ = menos latencia bajo carga. | `PrivilegedActions.setBufferbloatMitigation(true)` |
| 37 | `ndc resolver flushdefaultif`<br>`setprop net.dns1 1.1.1.1`<br>`setprop net.dns2 1.0.0.1`<br>`setprop net.tcp.buffersize.wifi 524288,1048576,2097152,4096,262144,1048576` | Optimizar Ping | Flush DNS + Cloudflare + buffers WiFi grandes. | `PrivilegedActions.optimizePing()` |
| 38 | `am set-inactive PKG true`<br>`am force-stop PKG` | Hibernar apps | App en bucket "restricted" + kill proceso. | `ExperimentalScreen` hibernar |
| 39 | `am set-inactive PKG false` | Despertar app | Saca app de bucket restricted. | `ExperimentalScreen` despertar |

---

## 🧪 Experimental

| # | Comando Shell | Toggle UI | Efecto Real | Archivo |
|---|---------------|-----------|-------------|---------|
| 40 | `echo 130 > /proc/sys/vm/swappiness`<br>`echo 50 > /proc/sys/vm/vfs_cache_pressure`<br>`setprop persist.sys.zram_tuning 1` | ZRAM para Juegos | Swappiness alta + pressure baja + flag zram. | `PrivilegedActions.toggleZramGamer(true)` |
| 41 | `echo 60 > /proc/sys/vm/swappiness`<br>`echo 100 > /proc/sys/vm/vfs_cache_pressure`<br>`setprop persist.sys.zram_tuning 0` | ZRAM para Juegos (off) | Valores stock. | `PrivilegedActions.toggleZramGamer(false)` |
| 42 | `pm trim-caches 999G`<br>`fstrim -v /data`<br>`am kill-all`<br>`rm -rf /data/local/tmp/*`<br>`echo 3 > /proc/sys/vm/drop_caches` | Booster (Limpiar) | Trim caches + fstrim + kill all + drop_caches. | `PrivilegedActions.cleanHyperEngine()` |
| 43 | `cmd game mode performance PKG`<br>`cmd game set --mode 2 PKG`<br>`cmd game set --fps N PKG`<br>`cmd game set --downscale D PKG` | Perfil de Juego → Guardar | Game Mode API: performance + FPS + downscale. | `PrivilegedActions.applyGameMode()` |
| 44 | `cmd package compile -m speed -f PKG` | Perfil de Juego → DEX2OAT | Compilación AOT speed para el paquete. | `PrivilegedActions.compileAppSpeed()` |
| 45 | `pm trim-caches 4096G`<br>`fstrim -v /data` | Limpiar RAM al abrir (perfil) | Limpieza ligera antes de lanzar juego. | `PrivilegedActions.clearSmartCache()` |

---

## 📦 Módulos Custom (ExperimentalScreen)

| # | Comando Shell | Origen | Descripción |
|---|---------------|--------|-------------|
| 46 | *Script arbitrario* | `AppFilterManager.installCustomModule(path)` | Usuario selecciona `.sh` → se guarda en `installedModulePaths` → toggle activa `executeScriptRaw(content)` |

---

## 🔄 Sincronización de Estado (Sync on Resume)

| Pantalla | Método | Qué Lee | Qué Hace |
|----------|--------|---------|----------|
| Rendimiento | `syncSystemState()` | `debug.sf.disable_hw_overlays`, `debug.egl.force_msaa`, `scaling_governor`, `animation_scales`, `wm density` | Actualiza prefs **solo si lectura concluyente** (no pisa toggle por fallo shell) |
| Gráficos | `syncGraphicsState()` | `debug.sf.latch_unsignaled`, `debug.sf.hw`, `early_phase_offset_ns`, `thermal.bypass`, `Touchscreen.tap_response_time`, `hwui.renderer`, `persist.sys.composition.type` | Idem: solo aplica si valor definitivo |
| Seguridad | `syncSecurityState()` | *(intencionalmente vacío)* | DoH/DNS Privado son "preferencia manda" |
| Experimental | `syncExperimentalState()` | *(intencionalmente vacío)* | ZRAM es "preferencia manda" |

---

## ⚠️ Notas de Seguridad / Auditoría

1. **Todos los comandos pasan por `ShizukuBridge.executeShellCommand()` / `executeScript()`** → requieren Shizuku activo + permiso concedido.
2. **Props `persist.*` sobreviven a reboot** (zram_tuning, thermal.mitigation, Touchscreen.*, composition.type).
3. **Props `debug.*` / `settings` NO sobreviven a reboot** (se reaplican en `syncSystemState()` / `syncGraphicsState()` al abrir app).
4. **`service call SurfaceFlinger ...`** requiere binder SF (Android 10+).
5. **`cmd game ...` / `cmd power ...`** requieren API 29+ (GameManager, PowerManager).
6. **`wm size/density`** cambian resolución/DPI global → **riesgo de soft-brick** si valores inválidos (por eso diálogo "Anti-Curioso").
7. **`setprop net.ipv4.tcp_congestion_control bbr`** afecta TODO el tráfico TCP del dispositivo.

---

## 📁 Archivos Clave

| Archivo | Responsabilidad |
|---------|-----------------|
| `PrivilegedActions.kt` | Ejecución privilegiada (40+ métodos `suspend fun`) |
| `ShizukuBridge.kt` | Comunicación binder Shizuku → `Process` + I/O |
| `HyperNexusViewModel.kt` | Orquestación: prefs + privileged actions + sync |
| `AppFilterManager.kt` | Lista apps instaladas + iconos + detección juegos |
| `RendimientoScreen.kt` / `ExperimentalScreen.kt` / `GameProfileDialog.kt` | UI que dispara comandos |

---

*Generado automáticamente desde código fuente. Última actualización: v2.0.0 (commit actual).*