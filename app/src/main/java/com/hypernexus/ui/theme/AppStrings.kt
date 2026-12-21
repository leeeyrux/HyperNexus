package com.hypernexus.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import com.hypernexus.R
import java.util.Locale


/**
 * Textos de la app.
 *
 * ESTRUCTURAL (v23): antes era una data class con 289 parámetros String en
 * el constructor primario. Eso supera el límite JVM de 255 parámetros/slots
 * por método y en release/ART el constructor recibía nulls incluso con
 * literales (logcat 19 dic: langButton null desde <clinit> del fallback).
 * Ahora es una clase sin argumentos: cada campo nace con su literal español
 * de emergencia y getStringsForLanguage() sobrescribe con el recurso
 * localizado vía safeString(). Ningún constructor gigante puede volver.
 */
class AppStrings {

    var langButton: String = "Idioma"
    var howToActivateShizuku: String = "¿Cómo activar Shizuku?"
    var shizukuConnected: String = "● Shizuku Conectado"
    var shizukuDisconnected: String = "○ Shizuku Desconectado"
    var tabPanel: String = "Panel"
    var tabPerformance: String = "Rendimiento"
    var tabGraphics: String = "Gráficos"
    var tabSecurity: String = "Seguridad"
    var tabModules: String = "Módulos"
    var tabTerminal: String = "Terminal"
    var tabExperimental: String = "Experimental"
    var perfTitle: String = "Rendimiento"
    var perfSubtitle: String = "Ajustes por pasos seguros sin deslizamiento errático v2.1.0"
    var universalConfigBtn: String = "Configuración Universal (Recomendado)"
    var resetAllBtn: String = "Restablecer Todo (Quitar Ajustes)"
    var shareConfigBtn: String = "Compartir mi configuración"
    var searchConfigBtn: String = "Buscar configuración"
    var shareConfigTitle: String = "Compartir mi configuración"
    var shareConfigDesc: String = "Copia este código y pásaselo a quien quieras"
    var copyBtn: String = "Copiar"
    var shareBtn: String = "Compartir"
    var searchConfigTitle: String = "Buscar configuración"
    var searchConfigHint: String = "Pega aquí el código que te pasaron"
    var previewWillActivate: String = "Esto va a activar:"
    var applyConfigBtn: String = "Aplicar configuración"
    var cancelBtn: String = "Cancelar"
    var invalidCodeError: String = "Ese código no se entiende. Pídele a quien te lo pasó que te lo mande de nuevo."
    var newerVersionError: String = "Actualiza la app para usar este código."
    var onboardingTitle: String = "¿Sabes cómo usar y activar Shizuku?"
    var onboardingYes: String = "Sí, ya sé"
    var onboardingNo: String = "No, enséñame"
    var assistantTitle: String = "Asistente Inteligente"
    var assistantGoalQ: String = "1. ¿Qué buscas hoy?"
    var assistantProblemQ: String = "2. ¿Cuál es tu problema principal?"
    var assistantApplyBtn: String = "Aplicar Recomendación"
    var assistantCloseBtn: String = "Cerrar"
    var assistantAppliedMsg: String = "Listo, ya quedó aplicado. Si no notas el cambio, cierra el juego o la app y vuelve a abrirlo."
    // Performance screen
    var screenHz: String = "Hz de Pantalla"
    var autoOption: String = "Auto"
    var dpiTitle: String = "Tamaño de Interfaz (DPI)"
    var dpiChooseSafe: String = "Elige un valor seguro"
    var transitionAnim: String = "Animación de Transición"
    var animatorAnim: String = "Animación General"
    var windowAnim: String = "Animación de Ventanas"
    var inputLagBypassTitle: String = "Respuesta Táctil Rápida"
    var inputLagBypassSubtitle: String = "Elimina el retraso al tocar la pantalla"
    var resolutionTitle: String = "Resolución de Pantalla"
    var resolutionNote: String = "Basado en 720x1600 para que no fallen botones ni gestos."
    var hwOverlaysTitle: String = "GPU Directa (sin capas)"
    var hwOverlaysSubtitle: String = "La GPU dibuja directo, más fluidez"
    var msaaTitle: String = "Suavizado 4x (bordes)"
    var msaaSubtitle: String = "Bordes lisos en todo el sistema"
    var governorTitle: String = "CPU al Máximo"
    var governorSubtitle: String = "Todos los núcleos a tope siempre"
    var glassEffectTitle: String = "Efecto Cristal en Tarjetas"
    var glassEffectSubtitle: String = "Apágalo en móviles básicos para ganar FPS. Sin desenfoque = más velocidad."
    var fixedPerfTitle: String = "Rendimiento Fijo (Android 11+)"
    var fixedPerfSubtitle: String = "Mantiene frecuencias estables sin caídas agresivas"
    var hwuiEglTitle: String = "Optimización Extrema HWUI / EGL"
    var hwuiEglSubtitle: String = "Desactiva VSync, sombras y filtros pesados para máximos FPS"
    // Game Profile Dialog
    var gameProfileApplyOnLaunch: String = "Aplicar al abrir el juego"
    var gameProfilePerformance: String = "RENDIMIENTO"
    var gameProfileResolution: String = "Resolución"
    var gameProfileHz: String = "Hz de pantalla"
    var gameProfileFpsTarget: String = "FPS objetivo"
    var gameProfileDex2oat: String = "Compilación optimizada (DEX2OAT)"
    var gameProfileAnimations: String = "Animaciones"
    var gameProfileNetwork: String = "RED"
    var gameProfileVpnGaming: String = "VPN Gaming"
    var gameProfileDoh: String = "DoH anti-lentitud"
    var gameProfileOptimizePing: String = "Optimizar Ping"
    var gameProfileBeforePlay: String = "ANTES DE JUGAR"
    var gameProfileCleanRam: String = "Limpiar RAM al abrir"
    var gameProfileAdvanced: String = "AVANZADO"
    var gameProfileGraphicsEngine: String = "Motor de gráficos"
    var gameProfileGameDriver: String = "Controlador del juego"
    var gameProfileDriverAlways: String = "Default (Game Driver)"
    var gameProfileDriverOriginal: String = "Original"
    var gameProfileDriverAngle: String = "ANGLE"
    var gameProfileDriverRemove: String = "Quitar personalizado"
    var gameProfileResetGame: String = "Volver a como estaba"
    var gameProfileBanTitle: String = "¿Es baneable?"
    var gameProfileBanText: String = "No. HyperNexus no toca tu juego, solo cambia ajustes de tu teléfono."
    var gameProfileBanWhy: String = "Ver por qué"
    var gameProfileBanDialogTitle: String = "¿Por qué no es baneable?"
    var gameProfileBanDialogText: String = "Los baneos son por trampas dentro del juego, como aimbots o archivos modificados. HyperNexus no entra al juego, no lee sus archivos y no te da ventaja dentro de la partida. Solo deja tu teléfono listo: resolución, Hz, RAM, internet."
    var gameProfileBanDialogOk: String = "Entendido"
    var gameProfileShare: String = "Compartir"
    var gameProfileSave: String = "Guardar perfil"
    var gameProfileClose: String = "Cerrar"
    var gameProfileSaved: String = "Perfil guardado para %1${'$'}s"
    // Experimental Screen
    var expConfigureGame: String = "Configura tu juego"
    var expConfigureGameSubtitle: String = "Toca un juego para ver sus opciones v%1${'$'}s"
    var expRefreshGames: String = "Actualizar juegos"
    var expAddGame: String = "+ Añadir juego"
    var expOptimized: String = "Optimizado"
    var expNotConfigured: String = "Sin configurar"
    var expZramTitle: String = "ZRAM para Juegos"
    var expZramSubtitle: String = "Mantiene texturas en RAM, pasa apps en segundo plano a swap. Menos tirones."
    var expZramOn: String = "ZRAM Activada (texturas en RAM)"
    var expZramOff: String = "ZRAM Restablecida"
    var expHibernateTitle: String = "Hibernar apps"
    var expHibernateSubtitle: String = "Duerme las apps que no usas para que no gasten batería ni RAM. Siguen instaladas, y al abrirlas despiertan."
    var expHibernateAdd: String = "+ Hibernar una app"
    var expHibernateWakeAll: String = "Despertar todo"
    var expHibernateWake: String = "Despertar"
    var expHibernateAsleep: String = "Dormida"
    var expHibernateAllWoken: String = "Todas las apps despertadas"
    var expHibernateAppWoken: String = "%1${'$'}s dormida"
    var expHibernateCount: String = "%1${'$'}d dormidas"
    var expHibernateWarning: String = "Ojo: si duermes WhatsApp, no te llegan los mensajes hasta que la abras."
    var expAddGameTitle: String = "Añadir juego o app"
    var expHibernatePickerTitle: String = "Hibernar una app"
    var expSearchPlaceholder: String = "Buscar app…"
    var expGamesRefreshed: String = "Lista de juegos actualizada"
    var expPingOptimized: String = "Ping optimizado"
    var expRemovedFromConfig: String = "eliminado de la configuración"
    // Dialogs & Toasts
    var dlgWarningTitle: String = "¡ADVERTENCIA GRAVE!"
    var dlgWarningText: String = "Si no sabe a lo que le va a mover, mejor déjele ahí. Esta es una herramienta avanzada; un mal valor puede corromper la pantalla o forzar un formateo de fábrica. El creador de la app NO se hace responsable de dispositivos dañados por mal uso. ¿Está absolutamente seguro de proceder?"
    var dlgWarningConfirm: String = "Sí, asumo el riesgo"
    var dlgWarningCancel: String = "Mejor no (Salvar mi teléfono)"
    var dlgResolutionApplied: String = "Resolución aplicada: %1${'$'}dx%2${'$'}d (DPI ajustado)"
    var dlgResolutionReset: String = "Resolución y DPI restablecidos"
    var dlgUpdateAvailable: String = "Actualización disponible (%1${'$'}s)"
    var dlgUpdateText: String = "Hay una nueva versión de HyperNexus lista para descargar."
    var dlgUpdateBtn: String = "Actualizar"
    var dlgUpdateLater: String = "Luego"
    var toastUniversalApplied: String = "Configuración Universal Óptima Activada"
    var toastAllReset: String = "Todo restablecido"
    var toastFreqSet: String = "Frecuencia: %1${'$'}s"
    var toastDpiSet: String = "DPI: %1${'$'}d"
    var toastDpiFailed: String = "La ROM no aceptó ese DPI"
    var toastTransitionSet: String = "Transición: %1${'$'}s"
    var toastAnimatorSet: String = "Duración: %1${'$'}s"
    var toastWindowSet: String = "Ventana: %1${'$'}s"
    var toastInputLagOn: String = "Activado"
    var toastInputLagOff: String = "Desactivado"
    var toastVpnConnected: String = "Gaming VPN Conectado"
    var toastVpnDisconnected: String = "Túnel VPN Desconectado"
    var toastVpnCancelled: String = "Permiso de túnel VPN cancelado"
    // Resolution options
    var res720p: String = "720p"
    var res1080p: String = "1080p"
    var resNative: String = "Nativa"
    // FPS options
    var fps60: String = "60"
    var fps90: String = "90"
    var fps120: String = "120"
    var fps144: String = "144"
    // Hz options
    var hz60: String = "60Hz"
    var hz90: String = "90Hz"
    var hz120: String = "120Hz"
    var hz144: String = "144Hz"
    // Graphics engine options
    var gfxEngineDefault: String = "Default (OpenGL)"
    var gfxEngineAngle: String = "OpenGL (ANGLE)"
    var gfxEngineOriginal: String = "Original"
    // Scale options
    var scale0x: String = "0x"
    var scale05x: String = "0.5x"
    var scale1x: String = "1x"
    var scale15x: String = "1.5x"
    var scale2x: String = "2x"
    // DPI unit
    var dpiUnit: String = "DPI"
    var panelNoBrowser: String = "No se encontró navegador"
    var panelHubTitle: String = "Hub de Telemetría v2.1.0"
    var panelChannelsTitle: String = "Canales Oficiales y Soporte"
    var panelLiveTelemetry: String = "Telemetría de Conectividad en Vivo"
    var panelPingLatency: String = "Latencia Ping"
    var panelSignalPower: String = "Potencia de Señal"
    var panelLinkType: String = "Tipo de Enlace"
    var panelBatteryTelemetry: String = "Telemetría Energética de Batería"
    var panelLoadingSensors: String = "Cargando sensores de energía..."
    var panelRamTitle: String = "Memoria RAM"
    var gfxScreenTitle: String = "Gráficos"
    var gfxScreenSubtitle: String = "Motor gráfico v2.1.0"
    var gfxRendererTitle: String = "Motor de Renderizado"
    var gfxEngineToast: String = "Motor: %1${'$'}s"
    var gfxCompositionTitle: String = "Cómo Dibuja la Pantalla"
    var gfxModeToast: String = "Modo: %1${'$'}s"
    var modLoadedToast: String = "Módulo '%1${'$'}s' cargado con éxito"
    var modReadErrorToast: String = "Error al leer archivo: %1${'$'}s"
    var modScreenTitle: String = "Módulos"
    var modScreenSubtitle: String = "Instala scripts .sh y ve su salida v2.1.0"
    var modInstallTitle: String = "Instalar Módulo desde Almacenamiento (.sh / .txt)"
    var modCustomTitle: String = "Módulos Personalizados (%1${'$'}d)"
    var modQuickTitle: String = "Sugerencias de Inyección Rápida"
    var termScreenTitle: String = "Consola Shizuku v2.1.0"
    var termCopiedToast: String = "Salida copiada"
    var termExamplePlaceholder: String = "Ej. setprop debug.sf.hw 1"
    var termFavUpdatedToast: String = "Favorito actualizado"
    var termFavDesc: String = "Favorito"
    var termSavedTitle: String = "Comandos Guardados"
    var termPredefinedTitle: String = "Comandos Útiles Predefinidos"
    var secScreenTitle: String = "Seguridad & Red"
    var secScreenSubtitle: String = "Limpieza, DNS, VPN v2.1.0"
    var secBoosterToast: String = "Gaming Booster: Memoria Depurada"
    var secRamFreedToast: String = "RAM Liberada"
    var secCleanRamBtn: String = "Limpiar RAM"
    var secGameModeToast: String = "Modo Juego Activado"
    var secGameModeBtn: String = "Modo Juego"
    var secOptimizePingBtn: String = "Optimizar Ping"
    var shareCopiedToast: String = "Código copiado"
    var vpnPermissionToast: String = "Permiso de túnel VPN cancelado"
    var vpnConnectedToast: String = "Gaming VPN Conectado"
    var vpnDisconnectedToast: String = "Túnel VPN Desconectado"
    var expNavigateProfile: String = "Navegar a perfil de %1${'$'}s"
    var previewHz: String = "Hz de Pantalla: %1${'$'}sHz"
    var previewWinAnim: String = "Animación Ventanas: %1${'$'}s"
    var previewTransAnim: String = "Animación Transición: %1${'$'}s"
    var previewAnimAnim: String = "Animación General: %1${'$'}s"
    var previewNoOverlays: String = "GPU Directa (sin capas)"
    var previewHwuiEgl: String = "Optimización Extrema HWUI / EGL"
    var previewFixedPerf: String = "Rendimiento Fijo (Android 11+)"
    var previewComposition: String = "Dibujo de Pantalla: %1${'$'}s"
    var previewRenderer: String = "Renderizado: %1${'$'}s"
    var previewSfAccel: String = "Aceleración Hardware (SF)"
    var previewFluid: String = "Gráficos Fluidos (VSync)"
    var previewZram: String = "ZRAM para Juegos"
    var previewRamPurger: String = "Limpieza Auto (RAM < 15%)"
    var previewDns: String = "DNS Privado Rápido (1.1.1.1)"
    var previewDoh: String = "Anti-Lentitud Red (DoH)"
    var previewGame: String = "Juego %1${'$'}s: %2${'$'}s, %3${'$'}s, %4${'$'}s"
    var previewEmpty: String = "Configuración base (sin tweaks activos)"
    var packsTitle: String = "Packs inteligentes"
    var packsSubtitle: String = "Un interruptor por pack. HyperNexus guarda tus valores originales y los restaura al apagar."
    var packDeepRestTitle: String = "Reposo Profundo"
    var packDeepRestSubtitle: String = "Doze, App Standby, congelador de caché, alarmas y trabajos en segundo plano."
    var packLevelSoft: String = "Suave"
    var packLevelStrong: String = "Fuerte"
    var packSilenceTitle: String = "Silencio al Apagar Pantalla"
    var packSilenceSubtitle: String = "Al apagar pantalla reduce Fast Pair y escaneos Bluetooth; al encender restaura."
    var packExtremeSaverTitle: String = "Ahorro Extremo"
    var packExtremeSaverSubtitle: String = "Battery Saver más fuerte. Smart Pixels solo si tu ROM lo soporta."
    var packCleanTitle: String = "Limpieza Inteligente"
    var packCleanSubtitle: String = "Caché y ART programados con guardas de carga, batería, calor y espacio."
    var packPrivacyTitle: String = "Privacidad Silenciosa"
    var packPrivacySubtitle: String = "Menos telemetría, estadísticas, registros y servicios de anuncios."
    var packBatteryHunterTitle: String = "Cazabatería"
    var packBatteryHunterSubtitle: String = "Restringe solo apps no protegidas con evidencia repetida. Todo reversible."
    var packCompactTitle: String = "Compactar fondo"
    var packCompactSubtitle: String = "Compacta apps en segundo plano ahora, sin cerrarlas a la fuerza."
    var packCompactAction: String = "Compactar ahora"
    var packMultitaskTitle: String = "Multitarea"
    var packMultitaskSubtitle: String = "Elige cuántas apps en caché conserva Android."
    var packMultitaskRam: String = "Más RAM libre"
    var packMultitaskBalanced: String = "Equilibrado"
    var packMultitaskApps: String = "Más apps abiertas"
    var packResultApplied: String = "Aplicado: %1${'$'}d de %2${'$'}d ajustes"
    var packResultReverted: String = "Restaurado: %1${'$'}d de %2${'$'}d ajustes"
    var packResultFailed: String = "No se pudo aplicar. Revisa Shizuku."
    var packHistoryTitle: String = "Último resultado"
    var advancedZoneTitle: String = "Zona avanzada"
    var advancedZoneSubtitle: String = "Individuales y reversibles. Activa solo si sabes qué hacen."
    var advancedZoneWarning: String = "Algunas opciones pueden retrasar notificaciones o desactivar servicios. Todo se puede deshacer apagando el interruptor."
    var advancedShow: String = "Mostrar zona avanzada"
    var advancedHide: String = "Ocultar zona avanzada"
    var advancedBloatTitle: String = "Desactivar bloatware seguro"
    var advancedBloatSubtitle: String = "Solo paquetes conocidos de una lista corta y reversible."
    var advancedGoogleAdsTitle: String = "Congelar anuncios de Google"
    var advancedGoogleAdsSubtitle: String = "Desactiva componentes de anuncios y medición de Google."
    var advancedGmsDozeTitle: String = "GMS Doze"
    var advancedGmsDozeSubtitle: String = "Puede retrasar notificaciones push."
    var advancedAnalyticsTitle: String = "Desactivar analítica y anuncios"
    var advancedAnalyticsSubtitle: String = "Paquetes conocidos de analítica/anuncios, si existen."
    var advancedLightUiTitle: String = "Interfaz ligera"
    var advancedLightUiSubtitle: String = "Reduce el blur del sistema si la ROM lo expone."
    var advancedConfirmTitle: String = "Activar opción avanzada"
    var advancedConfirmText: String = "%1${'$'}s puede afectar servicios o notificaciones. HyperNexus guardará el estado original para revertirlo."
    var advancedConfirmYes: String = "Activar"
    var packSilenceDelayTitle: String = "Espera al apagar pantalla"
    var packDelayImmediate: String = "Ahora"
    var packDelay5: String = "5 min"
    var packDelay15: String = "15 min"
    var packDelay30: String = "30 min"
    var packSilenceWatcherNote: String = "Se aplica al apagar y se restaura al encender. Respeta llamadas, audio y navegación."
    var packCleanScheduledNote: String = "Programado cada 12 horas solo cargando, con batería y temperatura seguras."
    var packBatteryHunterSensitivity: String = "Sensibilidad de Cazabatería"
    var packSensitivityLow: String = "Baja"
    var packSensitivityNormal: String = "Normal"
    var packSensitivityHigh: String = "Alta"
    var packBatteryHunterUndo: String = "Deshacer restricciones"
    var gameSessionRestore: String = "Restaurar No molestar, pantalla y rotación"
    var gameRenderScale: String = "Escala de render"
    var gamePriority: String = "Prioridad / no dormir"
    var gameCompactBefore: String = "Compactar fondo antes de jugar"
    var gameClearCache: String = "Limpiar caché del juego"
    var gameCacheCleared: String = "Caché del juego limpiada"
    var gameDnd: String = "No molestar al jugar"
    var gameKeepScreen: String = "Pantalla encendida"
    var gameLockRotation: String = "Bloquear rotación horizontal"
    var crashPreviousTitle: String = "Se cerró la vez anterior"
    var crashPreviousText: String = "HyperNexus guardó el último error: %1${'$'}s"
    var crashPreviousClose: String = "Cerrar"
    var gameSaveAndOpen: String = "Guardar perfil y abrir juego"
    var gameOpenFailed: String = "Perfil guardado, pero no se pudo abrir %1${'$'}s"
    var packSavedNeedShizuku: String = "Guardado. Activa Shizuku para aplicarlo en el sistema."
    var packMultitaskApplied: String = "Multitarea aplicada"
    var advancedTerminalSubtitle: String = "Consola Shizuku"
    var advancedModulesSubtitle: String = "Instala scripts .sh y ve su salida"
    var advancedBack: String = "Volver"
    var headerStatusActive: String = "Activo"
    var headerStatusInactive: String = "Sin Shizuku"
    var headerSearch: String = "Buscar"
    var headerBadge: String = "HyperNexus"

    // Descripciones y efectos de switches
    var descInputLag: String = "Reduce el retardo táctil entre tu dedo y la pantalla."
    var effectInputLag: String = "setprop persist.sys.touch.latency 0 · setprop debug.touch.latency 0 · setprop view.touch_slop 1"
    var descHwOverlays: String = "Desactiva capas de composición HW para que la GPU dibuje directo."
    var effectHwOverlays: String = "setprop debug.sf.disable_hw_overlays 1 · service call SurfaceFlinger 1008 i32 1"
    var descMsaa: String = "Suavizado 4x en bordes de la interfaz."
    var effectMsaa: String = "setprop debug.egl.force_msaa 4"
    var descGovernor: String = "Todos los núcleos de CPU en modo rendimiento."
    var effectGovernor: String = "echo performance > /sys/devices/system/cpu/cpu*/cpufreq/scaling_governor"
    var descFixedPerf: String = "Mantiene rendimiento fijo en Android 11+."
    var effectFixedPerf: String = "cmd power set-fixed-performance-mode-enabled true"
    var descHwuiEgl: String = "Desactiva VSync, sombras y filtros EGL pesados."
    var effectHwuiEgl: String = "setprop debug.hwui.disable_vsync true · setprop debug.hwui.render_dirty_regions false"
    var descThresholdRam: String = "Limpia automáticamente cuando RAM libre < 15%."
    var effectThresholdRam: String = "pm trim-caches 999G · fstrim -v /data · am kill-all"
    var descDoh: String = "DNS sobre HTTPS (puerto 443) contra limitación del operador."
    var effectDoh: String = "settings put global private_dns_mode hostname · one.one.one.one"
    var descPrivateDns: String = "DNS privado rápido con Cloudflare 1.1.1.1."
    var effectPrivateDns: String = "settings put global private_dns_specifier 1.1.1.1"
    var descZramGamer: String = "ZRAM para juegos: texturas en RAM comprimida y swap."
    var effectZramGamer: String = "echo 130 > /proc/sys/vm/swappiness · echo 50 > /proc/sys/vm/vfs_cache_pressure"
    var descAdvBloatware: String = "Desactiva bloatware conocido (Facebook, Netflix, Amazon, Microsoft)."
    var effectAdvBloatware: String = "pm disable-user --user 0 <paquete> para cada paquete seguro"
    var descAdvGoogleAds: String = "Congela anuncios y medición de Google."
    var effectAdvGoogleAds: String = "pm disable <componente> para anuncios y medición de Google"
    var descAdvGmsDoze: String = "Quita GMS de la lista blanca de Doze."
    var effectAdvGmsDoze: String = "cmd deviceidle whitelist -com.google.android.gms · appops set ... ignore"
    var descAdvAnalytics: String = "Desactiva paquetes de analítica y anuncios conocidos."
    var effectAdvAnalytics: String = "pm disable-user --user 0 <paquete> para cada paquete de analítica"
    var descAdvLightUi: String = "Reduce el blur del sistema si la ROM lo expone."
    var effectAdvLightUi: String = "settings put global disable_window_blurs 1 · window_blur_enabled 0"

    // Gráficos - descripciones y efectos
    var descGfxHud: String = "Muestra FPS, ping, temperatura y batería como overlay flotante."
    var effectGfxHud: String = "RedMagicOverlayService con Choreographer. Mide FPS en tiempo real."
    var descGfxFluid: String = "Sincronización de gráficos para reducir tirones y mejorar fluidez."
    var effectGfxFluid: String = "setprop debug.sf.latch_unsignaled 1 · setprop debug.sf.enable_gl_backpressure 1"
    var descGfxSfAccel: String = "Aceleración HW de SurfaceFlinger para composición de pantalla más rápida."
    var effectGfxSfAccel: String = "setprop debug.sf.hw 1 · setprop persist.sys.composition.type gpu"
    var descGfxPacing: String = "Controla el ritmo de entrega de frames de la GPU."
    var effectGfxPacing: String = "setprop debug.sf.early_phase_offset_ns 500000"
    var descGfxThermal: String = "Desactiva throttling térmico para mantener frecuencias altas."
    var effectGfxThermal: String = "setprop debug.thermal.bypass 1 · settings put global thermal_limit_refresh 1"
    var descGfxTouch: String = "Reduce el tiempo de respuesta táctil de la pantalla."
    var effectGfxTouch: String = "setprop persist.sys.Touchscreen.tap_response_time 0.005 · setprop view.touch_slop 2"
    var descGfxBoosterSkia: String = "Fuerza OpenGL con SkiaGL para mejor rendimiento en juegos 2D/3D."
    var effectGfxBoosterSkia: String = "setprop debug.hwui.renderer skiagl · setprop renderthread.skia.pipeline SkiaGL"
    var descGfxBoosterVk: String = "Fuerza Vulkan para juegos compatibles. Menor latencia y más FPS."
    var effectGfxBoosterVk: String = "setprop debug.hwui.renderer skiavk · setprop renderthread.skia.pipeline SkiaVulkan"
}

/**
 * Lee un string sin tumbar el arranque.
 *
 * En release, un recurso encogido/ausente o una configuración localizada
 * dañada puede devolver null (o lanzar NotFoundException). Kotlin marca
 * Resources.getString como plataforma, pero AppStrings exige non-null:
 * ese choque fue el NPE de langButton en el logcat. Probamos primero el
 * recurso localizado, luego el contexto original y por último el fallback
 * español ya existente. Nunca devuelve null ni vacío.
 */
private fun safeString(
    localizedResources: Resources,
    context: Context,
    @StringRes id: Int,
    fallback: String
): String {
    for (resources in listOf(localizedResources, context.resources)) {
        val value: String? = try {
            resources.getString(id)
        } catch (_: Throwable) {
            null
        }
        if (!value.isNullOrBlank()) return value
    }
    return fallback.ifBlank { "HyperNexus" }
}

fun getStringsForLanguage(context: Context, langCode: String): AppStrings {
    val supported = setOf("es", "en", "pt", "fr")
    val requested = langCode.trim().lowercase(Locale.ROOT)
    val systemLanguage = Locale.getDefault().language.lowercase(Locale.ROOT)
    val resolved = when {
        requested in supported -> requested
        requested.isBlank() && systemLanguage in supported -> systemLanguage
        else -> "es"
    }
    val locale = Locale(resolved)
    // Copia: jamás mutar la configuración viva del contexto original.
    val configuration = Configuration(context.resources.configuration)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.setLocales(android.os.LocaleList(locale))
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
        configuration.setLocale(locale)
    } else {
        @Suppress("DEPRECATION")
        configuration.locale = locale
    }
    val localizedContext = try {
        context.createConfigurationContext(configuration)
    } catch (_: Throwable) {
        context
    }
    val res = localizedContext.resources
    val fb = fallbackAppStrings

    return AppStrings().apply {
        langButton = safeString(res, context, R.string.lang_button, fb.langButton)
        howToActivateShizuku = safeString(res, context, R.string.how_to_activate_shizuku, fb.howToActivateShizuku)
        shizukuConnected = safeString(res, context, R.string.shizuku_connected, fb.shizukuConnected)
        shizukuDisconnected = safeString(res, context, R.string.shizuku_disconnected, fb.shizukuDisconnected)
        tabPanel = safeString(res, context, R.string.tab_panel, fb.tabPanel)
        tabPerformance = safeString(res, context, R.string.tab_rendimiento, fb.tabPerformance)
        tabGraphics = safeString(res, context, R.string.tab_graficos, fb.tabGraphics)
        tabSecurity = safeString(res, context, R.string.tab_seguridad, fb.tabSecurity)
        tabModules = safeString(res, context, R.string.tab_modulos, fb.tabModules)
        tabTerminal = safeString(res, context, R.string.tab_terminal, fb.tabTerminal)
        tabExperimental = safeString(res, context, R.string.tab_experimental, fb.tabExperimental)
        perfTitle = safeString(res, context, R.string.perf_title, fb.perfTitle)
        perfSubtitle = safeString(res, context, R.string.perf_subtitle, fb.perfSubtitle)
        universalConfigBtn = safeString(res, context, R.string.universal_config_btn, fb.universalConfigBtn)
        resetAllBtn = safeString(res, context, R.string.reset_all_btn, fb.resetAllBtn)
        shareConfigBtn = safeString(res, context, R.string.share_config_btn, fb.shareConfigBtn)
        searchConfigBtn = safeString(res, context, R.string.search_config_btn, fb.searchConfigBtn)
        shareConfigTitle = safeString(res, context, R.string.share_config_title, fb.shareConfigTitle)
        shareConfigDesc = safeString(res, context, R.string.share_config_desc, fb.shareConfigDesc)
        copyBtn = safeString(res, context, R.string.copy_btn, fb.copyBtn)
        shareBtn = safeString(res, context, R.string.share_btn, fb.shareBtn)
        searchConfigTitle = safeString(res, context, R.string.search_config_title, fb.searchConfigTitle)
        searchConfigHint = safeString(res, context, R.string.search_config_hint, fb.searchConfigHint)
        previewWillActivate = safeString(res, context, R.string.preview_will_activate, fb.previewWillActivate)
        applyConfigBtn = safeString(res, context, R.string.apply_config_btn, fb.applyConfigBtn)
        cancelBtn = safeString(res, context, R.string.cancel_btn, fb.cancelBtn)
        invalidCodeError = safeString(res, context, R.string.invalid_code_error, fb.invalidCodeError)
        newerVersionError = safeString(res, context, R.string.newer_version_error, fb.newerVersionError)
        onboardingTitle = safeString(res, context, R.string.onboarding_title, fb.onboardingTitle)
        onboardingYes = safeString(res, context, R.string.onboarding_yes, fb.onboardingYes)
        onboardingNo = safeString(res, context, R.string.onboarding_no, fb.onboardingNo)
        assistantTitle = safeString(res, context, R.string.assistant_title, fb.assistantTitle)
        assistantGoalQ = safeString(res, context, R.string.assistant_goal_q, fb.assistantGoalQ)
        assistantProblemQ = safeString(res, context, R.string.assistant_problem_q, fb.assistantProblemQ)
        assistantApplyBtn = safeString(res, context, R.string.assistant_apply_btn, fb.assistantApplyBtn)
        assistantCloseBtn = safeString(res, context, R.string.assistant_close_btn, fb.assistantCloseBtn)
        assistantAppliedMsg = safeString(res, context, R.string.assistant_applied_msg, fb.assistantAppliedMsg)
        screenHz = safeString(res, context, R.string.screen_hz, fb.screenHz)
        autoOption = safeString(res, context, R.string.auto_option, fb.autoOption)
        dpiTitle = safeString(res, context, R.string.dpi_title, fb.dpiTitle)
        dpiChooseSafe = safeString(res, context, R.string.dpi_choose_safe, fb.dpiChooseSafe)
        transitionAnim = safeString(res, context, R.string.transition_anim, fb.transitionAnim)
        animatorAnim = safeString(res, context, R.string.animator_anim, fb.animatorAnim)
        windowAnim = safeString(res, context, R.string.window_anim, fb.windowAnim)
        inputLagBypassTitle = safeString(res, context, R.string.input_lag_bypass_title, fb.inputLagBypassTitle)
        inputLagBypassSubtitle = safeString(res, context, R.string.input_lag_bypass_subtitle, fb.inputLagBypassSubtitle)
        resolutionTitle = safeString(res, context, R.string.resolution_title, fb.resolutionTitle)
        resolutionNote = safeString(res, context, R.string.resolution_note, fb.resolutionNote)
        hwOverlaysTitle = safeString(res, context, R.string.hw_overlays_title, fb.hwOverlaysTitle)
        hwOverlaysSubtitle = safeString(res, context, R.string.hw_overlays_subtitle, fb.hwOverlaysSubtitle)
        msaaTitle = safeString(res, context, R.string.msaa_title, fb.msaaTitle)
        msaaSubtitle = safeString(res, context, R.string.msaa_subtitle, fb.msaaSubtitle)
        governorTitle = safeString(res, context, R.string.governor_title, fb.governorTitle)
        governorSubtitle = safeString(res, context, R.string.governor_subtitle, fb.governorSubtitle)
        glassEffectTitle = safeString(res, context, R.string.glass_effect_title, fb.glassEffectTitle)
        glassEffectSubtitle = safeString(res, context, R.string.glass_effect_subtitle, fb.glassEffectSubtitle)
        fixedPerfTitle = safeString(res, context, R.string.fixed_perf_title, fb.fixedPerfTitle)
        fixedPerfSubtitle = safeString(res, context, R.string.fixed_perf_subtitle, fb.fixedPerfSubtitle)
        hwuiEglTitle = safeString(res, context, R.string.hwui_egl_title, fb.hwuiEglTitle)
        hwuiEglSubtitle = safeString(res, context, R.string.hwui_egl_subtitle, fb.hwuiEglSubtitle)
        gameProfileApplyOnLaunch = safeString(res, context, R.string.game_profile_apply_on_launch, fb.gameProfileApplyOnLaunch)
        gameProfilePerformance = safeString(res, context, R.string.game_profile_performance, fb.gameProfilePerformance)
        gameProfileResolution = safeString(res, context, R.string.game_profile_resolution, fb.gameProfileResolution)
        gameProfileHz = safeString(res, context, R.string.game_profile_hz, fb.gameProfileHz)
        gameProfileFpsTarget = safeString(res, context, R.string.game_profile_fps_target, fb.gameProfileFpsTarget)
        gameProfileDex2oat = safeString(res, context, R.string.game_profile_dex2oat, fb.gameProfileDex2oat)
        gameProfileAnimations = safeString(res, context, R.string.game_profile_animations, fb.gameProfileAnimations)
        gameProfileNetwork = safeString(res, context, R.string.game_profile_network, fb.gameProfileNetwork)
        gameProfileVpnGaming = safeString(res, context, R.string.game_profile_vpn_gaming, fb.gameProfileVpnGaming)
        gameProfileDoh = safeString(res, context, R.string.game_profile_doh, fb.gameProfileDoh)
        gameProfileOptimizePing = safeString(res, context, R.string.game_profile_optimize_ping, fb.gameProfileOptimizePing)
        gameProfileBeforePlay = safeString(res, context, R.string.game_profile_before_play, fb.gameProfileBeforePlay)
        gameProfileCleanRam = safeString(res, context, R.string.game_profile_clean_ram, fb.gameProfileCleanRam)
        gameProfileAdvanced = safeString(res, context, R.string.game_profile_advanced, fb.gameProfileAdvanced)
        gameProfileGraphicsEngine = safeString(res, context, R.string.game_profile_graphics_engine, fb.gameProfileGraphicsEngine)
        gameProfileGameDriver = safeString(res, context, R.string.game_profile_game_driver, fb.gameProfileGameDriver)
        gameProfileDriverAlways = safeString(res, context, R.string.game_profile_driver_always, fb.gameProfileDriverAlways)
        gameProfileDriverOriginal = safeString(res, context, R.string.game_profile_driver_original, fb.gameProfileDriverOriginal)
        gameProfileDriverAngle = safeString(res, context, R.string.game_profile_driver_angle, fb.gameProfileDriverAngle)
        gameProfileDriverRemove = safeString(res, context, R.string.game_profile_driver_remove, fb.gameProfileDriverRemove)
        gameProfileResetGame = safeString(res, context, R.string.game_profile_reset_game, fb.gameProfileResetGame)
        gameProfileBanTitle = safeString(res, context, R.string.game_profile_ban_title, fb.gameProfileBanTitle)
        gameProfileBanText = safeString(res, context, R.string.game_profile_ban_text, fb.gameProfileBanText)
        gameProfileBanWhy = safeString(res, context, R.string.game_profile_ban_why, fb.gameProfileBanWhy)
        gameProfileBanDialogTitle = safeString(res, context, R.string.game_profile_ban_dialog_title, fb.gameProfileBanDialogTitle)
        gameProfileBanDialogText = safeString(res, context, R.string.game_profile_ban_dialog_text, fb.gameProfileBanDialogText)
        gameProfileBanDialogOk = safeString(res, context, R.string.game_profile_ban_dialog_ok, fb.gameProfileBanDialogOk)
        gameProfileShare = safeString(res, context, R.string.game_profile_share, fb.gameProfileShare)
        gameProfileSave = safeString(res, context, R.string.game_profile_save, fb.gameProfileSave)
        gameProfileClose = safeString(res, context, R.string.game_profile_close, fb.gameProfileClose)
        gameProfileSaved = safeString(res, context, R.string.game_profile_saved, fb.gameProfileSaved)
        expConfigureGame = safeString(res, context, R.string.exp_configure_game, fb.expConfigureGame)
        expConfigureGameSubtitle = safeString(res, context, R.string.exp_configure_game_subtitle, fb.expConfigureGameSubtitle)
        expRefreshGames = safeString(res, context, R.string.exp_refresh_games, fb.expRefreshGames)
        expAddGame = safeString(res, context, R.string.exp_add_game, fb.expAddGame)
        expOptimized = safeString(res, context, R.string.exp_optimized, fb.expOptimized)
        expNotConfigured = safeString(res, context, R.string.exp_not_configured, fb.expNotConfigured)
        expZramTitle = safeString(res, context, R.string.exp_zram_title, fb.expZramTitle)
        expZramSubtitle = safeString(res, context, R.string.exp_zram_subtitle, fb.expZramSubtitle)
        expZramOn = safeString(res, context, R.string.exp_zram_on, fb.expZramOn)
        expZramOff = safeString(res, context, R.string.exp_zram_off, fb.expZramOff)
        expHibernateTitle = safeString(res, context, R.string.exp_hibernate_title, fb.expHibernateTitle)
        expHibernateSubtitle = safeString(res, context, R.string.exp_hibernate_subtitle, fb.expHibernateSubtitle)
        expHibernateAdd = safeString(res, context, R.string.exp_hibernate_add, fb.expHibernateAdd)
        expHibernateWakeAll = safeString(res, context, R.string.exp_hibernate_wake_all, fb.expHibernateWakeAll)
        expHibernateWake = safeString(res, context, R.string.exp_hibernate_wake, fb.expHibernateWake)
        expHibernateAsleep = safeString(res, context, R.string.exp_hibernate_asleep, fb.expHibernateAsleep)
        expHibernateAllWoken = safeString(res, context, R.string.exp_hibernate_all_woken, fb.expHibernateAllWoken)
        expHibernateAppWoken = safeString(res, context, R.string.exp_hibernate_app_woken, fb.expHibernateAppWoken)
        expHibernateCount = safeString(res, context, R.string.exp_hibernate_count, fb.expHibernateCount)
        expHibernateWarning = safeString(res, context, R.string.exp_hibernate_warning, fb.expHibernateWarning)
        expAddGameTitle = safeString(res, context, R.string.exp_add_game_title, fb.expAddGameTitle)
        expHibernatePickerTitle = safeString(res, context, R.string.exp_hibernate_picker_title, fb.expHibernatePickerTitle)
        expSearchPlaceholder = safeString(res, context, R.string.exp_search_placeholder, fb.expSearchPlaceholder)
        expGamesRefreshed = safeString(res, context, R.string.exp_games_refreshed, fb.expGamesRefreshed)
        expPingOptimized = safeString(res, context, R.string.exp_ping_optimized, fb.expPingOptimized)
        expRemovedFromConfig = safeString(res, context, R.string.exp_removed_from_config, fb.expRemovedFromConfig)
        dlgWarningTitle = safeString(res, context, R.string.dlg_warning_title, fb.dlgWarningTitle)
        dlgWarningText = safeString(res, context, R.string.dlg_warning_text, fb.dlgWarningText)
        dlgWarningConfirm = safeString(res, context, R.string.dlg_warning_confirm, fb.dlgWarningConfirm)
        dlgWarningCancel = safeString(res, context, R.string.dlg_warning_cancel, fb.dlgWarningCancel)
        dlgResolutionApplied = safeString(res, context, R.string.dlg_resolution_applied, fb.dlgResolutionApplied)
        dlgResolutionReset = safeString(res, context, R.string.dlg_resolution_reset, fb.dlgResolutionReset)
        dlgUpdateAvailable = safeString(res, context, R.string.dlg_update_available, fb.dlgUpdateAvailable)
        dlgUpdateText = safeString(res, context, R.string.dlg_update_text, fb.dlgUpdateText)
        dlgUpdateBtn = safeString(res, context, R.string.dlg_update_btn, fb.dlgUpdateBtn)
        dlgUpdateLater = safeString(res, context, R.string.dlg_update_later, fb.dlgUpdateLater)
        toastUniversalApplied = safeString(res, context, R.string.toast_universal_applied, fb.toastUniversalApplied)
        toastAllReset = safeString(res, context, R.string.toast_all_reset, fb.toastAllReset)
        toastFreqSet = safeString(res, context, R.string.toast_freq_set, fb.toastFreqSet)
        toastDpiSet = safeString(res, context, R.string.toast_dpi_set, fb.toastDpiSet)
        toastDpiFailed = safeString(res, context, R.string.toast_dpi_failed, fb.toastDpiFailed)
        toastTransitionSet = safeString(res, context, R.string.toast_transition_set, fb.toastTransitionSet)
        toastAnimatorSet = safeString(res, context, R.string.toast_animator_set, fb.toastAnimatorSet)
        toastWindowSet = safeString(res, context, R.string.toast_window_set, fb.toastWindowSet)
        toastInputLagOn = safeString(res, context, R.string.toast_input_lag_on, fb.toastInputLagOn)
        toastInputLagOff = safeString(res, context, R.string.toast_input_lag_off, fb.toastInputLagOff)
        toastVpnConnected = safeString(res, context, R.string.toast_vpn_connected, fb.toastVpnConnected)
        toastVpnDisconnected = safeString(res, context, R.string.toast_vpn_disconnected, fb.toastVpnDisconnected)
        toastVpnCancelled = safeString(res, context, R.string.toast_vpn_cancelled, fb.toastVpnCancelled)
        res720p = safeString(res, context, R.string.res_720p, fb.res720p)
        res1080p = safeString(res, context, R.string.res_1080p, fb.res1080p)
        resNative = safeString(res, context, R.string.res_native, fb.resNative)
        fps60 = safeString(res, context, R.string.fps_60, fb.fps60)
        fps90 = safeString(res, context, R.string.fps_90, fb.fps90)
        fps120 = safeString(res, context, R.string.fps_120, fb.fps120)
        fps144 = safeString(res, context, R.string.fps_144, fb.fps144)
        hz60 = safeString(res, context, R.string.hz_60, fb.hz60)
        hz90 = safeString(res, context, R.string.hz_90, fb.hz90)
        hz120 = safeString(res, context, R.string.hz_120, fb.hz120)
        hz144 = safeString(res, context, R.string.hz_144, fb.hz144)
        gfxEngineDefault = safeString(res, context, R.string.gfx_engine_default, fb.gfxEngineDefault)
        gfxEngineAngle = safeString(res, context, R.string.gfx_engine_angle, fb.gfxEngineAngle)
        gfxEngineOriginal = safeString(res, context, R.string.gfx_engine_original, fb.gfxEngineOriginal)
        scale0x = safeString(res, context, R.string.scale_0x, fb.scale0x)
        scale05x = safeString(res, context, R.string.scale_05x, fb.scale05x)
        scale1x = safeString(res, context, R.string.scale_1x, fb.scale1x)
        scale15x = safeString(res, context, R.string.scale_15x, fb.scale15x)
        scale2x = safeString(res, context, R.string.scale_2x, fb.scale2x)
        dpiUnit = safeString(res, context, R.string.dpi_unit, fb.dpiUnit)
        panelNoBrowser = safeString(res, context, R.string.panel_no_browser, fb.panelNoBrowser)
        panelHubTitle = safeString(res, context, R.string.panel_hub_title, fb.panelHubTitle)
        panelChannelsTitle = safeString(res, context, R.string.panel_channels_title, fb.panelChannelsTitle)
        panelLiveTelemetry = safeString(res, context, R.string.panel_live_telemetry, fb.panelLiveTelemetry)
        panelPingLatency = safeString(res, context, R.string.panel_ping_latency, fb.panelPingLatency)
        panelSignalPower = safeString(res, context, R.string.panel_signal_power, fb.panelSignalPower)
        panelLinkType = safeString(res, context, R.string.panel_link_type, fb.panelLinkType)
        panelBatteryTelemetry = safeString(res, context, R.string.panel_battery_telemetry, fb.panelBatteryTelemetry)
        panelLoadingSensors = safeString(res, context, R.string.panel_loading_sensors, fb.panelLoadingSensors)
        panelRamTitle = safeString(res, context, R.string.panel_ram_title, fb.panelRamTitle)
        gfxScreenTitle = safeString(res, context, R.string.gfx_screen_title, fb.gfxScreenTitle)
        gfxScreenSubtitle = safeString(res, context, R.string.gfx_screen_subtitle, fb.gfxScreenSubtitle)
        gfxRendererTitle = safeString(res, context, R.string.gfx_renderer_title, fb.gfxRendererTitle)
        gfxEngineToast = safeString(res, context, R.string.gfx_engine_toast, fb.gfxEngineToast)
        gfxCompositionTitle = safeString(res, context, R.string.gfx_composition_title, fb.gfxCompositionTitle)
        gfxModeToast = safeString(res, context, R.string.gfx_mode_toast, fb.gfxModeToast)
        modLoadedToast = safeString(res, context, R.string.mod_loaded_toast, fb.modLoadedToast)
        modReadErrorToast = safeString(res, context, R.string.mod_read_error_toast, fb.modReadErrorToast)
        modScreenTitle = safeString(res, context, R.string.mod_screen_title, fb.modScreenTitle)
        modScreenSubtitle = safeString(res, context, R.string.mod_screen_subtitle, fb.modScreenSubtitle)
        modInstallTitle = safeString(res, context, R.string.mod_install_title, fb.modInstallTitle)
        modCustomTitle = safeString(res, context, R.string.mod_custom_title, fb.modCustomTitle)
        modQuickTitle = safeString(res, context, R.string.mod_quick_title, fb.modQuickTitle)
        termScreenTitle = safeString(res, context, R.string.term_screen_title, fb.termScreenTitle)
        termCopiedToast = safeString(res, context, R.string.term_copied_toast, fb.termCopiedToast)
        termExamplePlaceholder = safeString(res, context, R.string.term_example_placeholder, fb.termExamplePlaceholder)
        termFavUpdatedToast = safeString(res, context, R.string.term_fav_updated_toast, fb.termFavUpdatedToast)
        termFavDesc = safeString(res, context, R.string.term_fav_desc, fb.termFavDesc)
        termSavedTitle = safeString(res, context, R.string.term_saved_title, fb.termSavedTitle)
        termPredefinedTitle = safeString(res, context, R.string.term_predefined_title, fb.termPredefinedTitle)
        secScreenTitle = safeString(res, context, R.string.sec_screen_title, fb.secScreenTitle)
        secScreenSubtitle = safeString(res, context, R.string.sec_screen_subtitle, fb.secScreenSubtitle)
        secBoosterToast = safeString(res, context, R.string.sec_booster_toast, fb.secBoosterToast)
        secRamFreedToast = safeString(res, context, R.string.sec_ram_freed_toast, fb.secRamFreedToast)
        secCleanRamBtn = safeString(res, context, R.string.sec_clean_ram_btn, fb.secCleanRamBtn)
        secGameModeToast = safeString(res, context, R.string.sec_game_mode_toast, fb.secGameModeToast)
        secGameModeBtn = safeString(res, context, R.string.sec_game_mode_btn, fb.secGameModeBtn)
        secOptimizePingBtn = safeString(res, context, R.string.sec_optimize_ping_btn, fb.secOptimizePingBtn)
        shareCopiedToast = safeString(res, context, R.string.share_copied_toast, fb.shareCopiedToast)
        vpnPermissionToast = safeString(res, context, R.string.vpn_permission_toast, fb.vpnPermissionToast)
        vpnConnectedToast = safeString(res, context, R.string.vpn_connected_toast, fb.vpnConnectedToast)
        vpnDisconnectedToast = safeString(res, context, R.string.vpn_disconnected_toast, fb.vpnDisconnectedToast)
        expNavigateProfile = safeString(res, context, R.string.exp_navigate_profile, fb.expNavigateProfile)
        previewHz = safeString(res, context, R.string.preview_hz, fb.previewHz)
        previewWinAnim = safeString(res, context, R.string.preview_win_anim, fb.previewWinAnim)
        previewTransAnim = safeString(res, context, R.string.preview_trans_anim, fb.previewTransAnim)
        previewAnimAnim = safeString(res, context, R.string.preview_anim_anim, fb.previewAnimAnim)
        previewNoOverlays = safeString(res, context, R.string.preview_no_overlays, fb.previewNoOverlays)
        previewHwuiEgl = safeString(res, context, R.string.preview_hwui_egl, fb.previewHwuiEgl)
        previewFixedPerf = safeString(res, context, R.string.preview_fixed_perf, fb.previewFixedPerf)
        previewComposition = safeString(res, context, R.string.preview_composition, fb.previewComposition)
        previewRenderer = safeString(res, context, R.string.preview_renderer, fb.previewRenderer)
        previewSfAccel = safeString(res, context, R.string.preview_sf_accel, fb.previewSfAccel)
        previewFluid = safeString(res, context, R.string.preview_fluid, fb.previewFluid)
        previewZram = safeString(res, context, R.string.preview_zram, fb.previewZram)
        previewRamPurger = safeString(res, context, R.string.preview_ram_purger, fb.previewRamPurger)
        previewDns = safeString(res, context, R.string.preview_dns, fb.previewDns)
        previewDoh = safeString(res, context, R.string.preview_doh, fb.previewDoh)
        previewGame = safeString(res, context, R.string.preview_game, fb.previewGame)
        previewEmpty = safeString(res, context, R.string.preview_empty, fb.previewEmpty)
        packsTitle = safeString(res, context, R.string.packs_title, fb.packsTitle)
        packsSubtitle = safeString(res, context, R.string.packs_subtitle, fb.packsSubtitle)
        packDeepRestTitle = safeString(res, context, R.string.pack_deep_rest_title, fb.packDeepRestTitle)
        packDeepRestSubtitle = safeString(res, context, R.string.pack_deep_rest_subtitle, fb.packDeepRestSubtitle)
        packLevelSoft = safeString(res, context, R.string.pack_level_soft, fb.packLevelSoft)
        packLevelStrong = safeString(res, context, R.string.pack_level_strong, fb.packLevelStrong)
        packSilenceTitle = safeString(res, context, R.string.pack_silence_title, fb.packSilenceTitle)
        packSilenceSubtitle = safeString(res, context, R.string.pack_silence_subtitle, fb.packSilenceSubtitle)
        packExtremeSaverTitle = safeString(res, context, R.string.pack_extreme_saver_title, fb.packExtremeSaverTitle)
        packExtremeSaverSubtitle = safeString(res, context, R.string.pack_extreme_saver_subtitle, fb.packExtremeSaverSubtitle)
        packCleanTitle = safeString(res, context, R.string.pack_clean_title, fb.packCleanTitle)
        packCleanSubtitle = safeString(res, context, R.string.pack_clean_subtitle, fb.packCleanSubtitle)
        packPrivacyTitle = safeString(res, context, R.string.pack_privacy_title, fb.packPrivacyTitle)
        packPrivacySubtitle = safeString(res, context, R.string.pack_privacy_subtitle, fb.packPrivacySubtitle)
        packBatteryHunterTitle = safeString(res, context, R.string.pack_battery_hunter_title, fb.packBatteryHunterTitle)
        packBatteryHunterSubtitle = safeString(res, context, R.string.pack_battery_hunter_subtitle, fb.packBatteryHunterSubtitle)
        packCompactTitle = safeString(res, context, R.string.pack_compact_title, fb.packCompactTitle)
        packCompactSubtitle = safeString(res, context, R.string.pack_compact_subtitle, fb.packCompactSubtitle)
        packCompactAction = safeString(res, context, R.string.pack_compact_action, fb.packCompactAction)
        packMultitaskTitle = safeString(res, context, R.string.pack_multitask_title, fb.packMultitaskTitle)
        packMultitaskSubtitle = safeString(res, context, R.string.pack_multitask_subtitle, fb.packMultitaskSubtitle)
        packMultitaskRam = safeString(res, context, R.string.pack_multitask_ram, fb.packMultitaskRam)
        packMultitaskBalanced = safeString(res, context, R.string.pack_multitask_balanced, fb.packMultitaskBalanced)
        packMultitaskApps = safeString(res, context, R.string.pack_multitask_apps, fb.packMultitaskApps)
        packResultApplied = safeString(res, context, R.string.pack_result_applied, fb.packResultApplied)
        packResultReverted = safeString(res, context, R.string.pack_result_reverted, fb.packResultReverted)
        packResultFailed = safeString(res, context, R.string.pack_result_failed, fb.packResultFailed)
        packHistoryTitle = safeString(res, context, R.string.pack_history_title, fb.packHistoryTitle)
        advancedZoneTitle = safeString(res, context, R.string.advanced_zone_title, fb.advancedZoneTitle)
        advancedZoneSubtitle = safeString(res, context, R.string.advanced_zone_subtitle, fb.advancedZoneSubtitle)
        advancedZoneWarning = safeString(res, context, R.string.advanced_zone_warning, fb.advancedZoneWarning)
        advancedShow = safeString(res, context, R.string.advanced_show, fb.advancedShow)
        advancedHide = safeString(res, context, R.string.advanced_hide, fb.advancedHide)
        advancedBloatTitle = safeString(res, context, R.string.advanced_bloat_title, fb.advancedBloatTitle)
        advancedBloatSubtitle = safeString(res, context, R.string.advanced_bloat_subtitle, fb.advancedBloatSubtitle)
        advancedGoogleAdsTitle = safeString(res, context, R.string.advanced_google_ads_title, fb.advancedGoogleAdsTitle)
        advancedGoogleAdsSubtitle = safeString(res, context, R.string.advanced_google_ads_subtitle, fb.advancedGoogleAdsSubtitle)
        advancedGmsDozeTitle = safeString(res, context, R.string.advanced_gms_doze_title, fb.advancedGmsDozeTitle)
        advancedGmsDozeSubtitle = safeString(res, context, R.string.advanced_gms_doze_subtitle, fb.advancedGmsDozeSubtitle)
        advancedAnalyticsTitle = safeString(res, context, R.string.advanced_analytics_title, fb.advancedAnalyticsTitle)
        advancedAnalyticsSubtitle = safeString(res, context, R.string.advanced_analytics_subtitle, fb.advancedAnalyticsSubtitle)
        advancedLightUiTitle = safeString(res, context, R.string.advanced_light_ui_title, fb.advancedLightUiTitle)
        advancedLightUiSubtitle = safeString(res, context, R.string.advanced_light_ui_subtitle, fb.advancedLightUiSubtitle)
        advancedConfirmTitle = safeString(res, context, R.string.advanced_confirm_title, fb.advancedConfirmTitle)
        advancedConfirmText = safeString(res, context, R.string.advanced_confirm_text, fb.advancedConfirmText)
        advancedConfirmYes = safeString(res, context, R.string.advanced_confirm_yes, fb.advancedConfirmYes)
        packSilenceDelayTitle = safeString(res, context, R.string.pack_silence_delay_title, fb.packSilenceDelayTitle)
        packDelayImmediate = safeString(res, context, R.string.pack_delay_immediate, fb.packDelayImmediate)
        packDelay5 = safeString(res, context, R.string.pack_delay_5, fb.packDelay5)
        packDelay15 = safeString(res, context, R.string.pack_delay_15, fb.packDelay15)
        packDelay30 = safeString(res, context, R.string.pack_delay_30, fb.packDelay30)
        packSilenceWatcherNote = safeString(res, context, R.string.pack_silence_watcher_note, fb.packSilenceWatcherNote)
        packCleanScheduledNote = safeString(res, context, R.string.pack_clean_scheduled_note, fb.packCleanScheduledNote)
        packBatteryHunterSensitivity = safeString(res, context, R.string.pack_battery_hunter_sensitivity, fb.packBatteryHunterSensitivity)
        packSensitivityLow = safeString(res, context, R.string.pack_sensitivity_low, fb.packSensitivityLow)
        packSensitivityNormal = safeString(res, context, R.string.pack_sensitivity_normal, fb.packSensitivityNormal)
        packSensitivityHigh = safeString(res, context, R.string.pack_sensitivity_high, fb.packSensitivityHigh)
        packBatteryHunterUndo = safeString(res, context, R.string.pack_battery_hunter_undo, fb.packBatteryHunterUndo)
        gameSessionRestore = safeString(res, context, R.string.game_session_restore, fb.gameSessionRestore)
        gameRenderScale = safeString(res, context, R.string.game_render_scale, fb.gameRenderScale)
        gamePriority = safeString(res, context, R.string.game_priority, fb.gamePriority)
        gameCompactBefore = safeString(res, context, R.string.game_compact_before, fb.gameCompactBefore)
        gameClearCache = safeString(res, context, R.string.game_clear_cache, fb.gameClearCache)
        gameCacheCleared = safeString(res, context, R.string.game_cache_cleared, fb.gameCacheCleared)
        gameDnd = safeString(res, context, R.string.game_dnd, fb.gameDnd)
        gameKeepScreen = safeString(res, context, R.string.game_keep_screen, fb.gameKeepScreen)
        gameLockRotation = safeString(res, context, R.string.game_lock_rotation, fb.gameLockRotation)
        crashPreviousTitle = safeString(res, context, R.string.crash_previous_title, fb.crashPreviousTitle)
        crashPreviousText = safeString(res, context, R.string.crash_previous_text, fb.crashPreviousText)
        crashPreviousClose = safeString(res, context, R.string.crash_previous_close, fb.crashPreviousClose)
        gameSaveAndOpen = safeString(res, context, R.string.game_save_and_open, fb.gameSaveAndOpen)
        gameOpenFailed = safeString(res, context, R.string.game_open_failed, fb.gameOpenFailed)
        packSavedNeedShizuku = safeString(res, context, R.string.pack_saved_need_shizuku, fb.packSavedNeedShizuku)
        packMultitaskApplied = safeString(res, context, R.string.pack_multitask_applied, fb.packMultitaskApplied)
        advancedTerminalSubtitle = safeString(res, context, R.string.advanced_terminal_subtitle, fb.advancedTerminalSubtitle)
        advancedModulesSubtitle = safeString(res, context, R.string.advanced_modules_subtitle, fb.advancedModulesSubtitle)
        advancedBack = safeString(res, context, R.string.advanced_back, fb.advancedBack)
        headerStatusActive = safeString(res, context, R.string.header_status_active, fb.headerStatusActive)
        headerStatusInactive = safeString(res, context, R.string.header_status_inactive, fb.headerStatusInactive)
        headerSearch = safeString(res, context, R.string.header_search, fb.headerSearch)
        headerBadge = safeString(res, context, R.string.header_badge, fb.headerBadge)
        descInputLag = safeString(res, context, R.string.desc_input_lag, fb.descInputLag)
        effectInputLag = safeString(res, context, R.string.effect_input_lag, fb.effectInputLag)
        descHwOverlays = safeString(res, context, R.string.desc_hw_overlays, fb.descHwOverlays)
        effectHwOverlays = safeString(res, context, R.string.effect_hw_overlays, fb.effectHwOverlays)
        descMsaa = safeString(res, context, R.string.desc_msaa, fb.descMsaa)
        effectMsaa = safeString(res, context, R.string.effect_msaa, fb.effectMsaa)
        descGovernor = safeString(res, context, R.string.desc_governor, fb.descGovernor)
        effectGovernor = safeString(res, context, R.string.effect_governor, fb.effectGovernor)
        descFixedPerf = safeString(res, context, R.string.desc_fixed_perf, fb.descFixedPerf)
        effectFixedPerf = safeString(res, context, R.string.effect_fixed_perf, fb.effectFixedPerf)
        descHwuiEgl = safeString(res, context, R.string.desc_hwui_egl, fb.descHwuiEgl)
        effectHwuiEgl = safeString(res, context, R.string.effect_hwui_egl, fb.effectHwuiEgl)
        descThresholdRam = safeString(res, context, R.string.desc_threshold_ram, fb.descThresholdRam)
        effectThresholdRam = safeString(res, context, R.string.effect_threshold_ram, fb.effectThresholdRam)
        descDoh = safeString(res, context, R.string.desc_doh, fb.descDoh)
        effectDoh = safeString(res, context, R.string.effect_doh, fb.effectDoh)
        descPrivateDns = safeString(res, context, R.string.desc_private_dns, fb.descPrivateDns)
        effectPrivateDns = safeString(res, context, R.string.effect_private_dns, fb.effectPrivateDns)
        descZramGamer = safeString(res, context, R.string.desc_zram_gamer, fb.descZramGamer)
        effectZramGamer = safeString(res, context, R.string.effect_zram_gamer, fb.effectZramGamer)
        descAdvBloatware = safeString(res, context, R.string.desc_adv_bloatware, fb.descAdvBloatware)
        effectAdvBloatware = safeString(res, context, R.string.effect_adv_bloatware, fb.effectAdvBloatware)
        descAdvGoogleAds = safeString(res, context, R.string.desc_adv_google_ads, fb.descAdvGoogleAds)
        effectAdvGoogleAds = safeString(res, context, R.string.effect_adv_google_ads, fb.effectAdvGoogleAds)
        descAdvGmsDoze = safeString(res, context, R.string.desc_adv_gms_doze, fb.descAdvGmsDoze)
        effectAdvGmsDoze = safeString(res, context, R.string.effect_adv_gms_doze, fb.effectAdvGmsDoze)
        descAdvAnalytics = safeString(res, context, R.string.desc_adv_analytics, fb.descAdvAnalytics)
        effectAdvAnalytics = safeString(res, context, R.string.effect_adv_analytics, fb.effectAdvAnalytics)
        descAdvLightUi = safeString(res, context, R.string.desc_adv_light_ui, fb.descAdvLightUi)
        effectAdvLightUi = safeString(res, context, R.string.effect_adv_light_ui, fb.effectAdvLightUi)
        descGfxHud = safeString(res, context, R.string.desc_gfx_hud, fb.descGfxHud)
        effectGfxHud = safeString(res, context, R.string.effect_gfx_hud, fb.effectGfxHud)
        descGfxFluid = safeString(res, context, R.string.desc_gfx_fluid, fb.descGfxFluid)
        effectGfxFluid = safeString(res, context, R.string.effect_gfx_fluid, fb.effectGfxFluid)
        descGfxSfAccel = safeString(res, context, R.string.desc_gfx_sf_accel, fb.descGfxSfAccel)
        effectGfxSfAccel = safeString(res, context, R.string.effect_gfx_sf_accel, fb.effectGfxSfAccel)
        descGfxPacing = safeString(res, context, R.string.desc_gfx_pacing, fb.descGfxPacing)
        effectGfxPacing = safeString(res, context, R.string.effect_gfx_pacing, fb.effectGfxPacing)
        descGfxThermal = safeString(res, context, R.string.desc_gfx_thermal, fb.descGfxThermal)
        effectGfxThermal = safeString(res, context, R.string.effect_gfx_thermal, fb.effectGfxThermal)
        descGfxTouch = safeString(res, context, R.string.desc_gfx_touch, fb.descGfxTouch)
        effectGfxTouch = safeString(res, context, R.string.effect_gfx_touch, fb.effectGfxTouch)
        descGfxBoosterSkia = safeString(res, context, R.string.desc_gfx_booster_skia, fb.descGfxBoosterSkia)
        effectGfxBoosterSkia = safeString(res, context, R.string.effect_gfx_booster_skia, fb.effectGfxBoosterSkia)
        descGfxBoosterVk = safeString(res, context, R.string.desc_gfx_booster_vk, fb.descGfxBoosterVk)
        effectGfxBoosterVk = safeString(res, context, R.string.effect_gfx_booster_vk, fb.effectGfxBoosterVk)
    }
}

// Fallback español de emergencia: los defaults de la clase ya son los literales.
private val fallbackAppStrings = AppStrings()

val LocalAppStrings = staticCompositionLocalOf { fallbackAppStrings }
