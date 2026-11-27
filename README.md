# ⚡ HyperNexus v2.0.0

**Optimización Android Simple, Segura y Accesible para Todos**

HyperNexus es una aplicación nativa en **Kotlin + Jetpack Compose** diseñada para exprimir el rendimiento de cualquier dispositivo Android (desde gama baja como Helio G36 hasta gama alta) sin abrumar al usuario con terminología técnica compleja.

---

## 🚀 Novedades en v2.0.0

- **Configuración Universal (1 Toque):** Nuevo botón principal en la pestaña *Rendimiento* que aplica automáticamente el combo óptimo para fluidez y juegos (GPU Directa, Dibujo en GPU, Aceleración HW, SkiaGL, ZRAM Gamer, Auto Limpieza RAM <15%, Rendimiento Fijo, Optimización Extrema HWUI/EGL y escalas de animación `0x`/`0x`/`0.5x`).
- **Resolución Física Real y Dinámica:** Detección exacta de la pantalla mediante `WindowManager` y cálculo automático de resoluciones compatibles (`Nativa`, `1080p`, `720p`, `540p`, `480p`) respetando el *aspect ratio* del dispositivo.
- **Telemetría de CPU con Barras de Carga:** Cada núcleo muestra ahora una barra de fondo dinámica (verde/ámbar/rojo) según su frecuencia actual respecto al máximo.
- **Compatibilidad Vulkan Real:** Verificación automática de soporte Vulkan en la pestaña *Gráficos* para evitar opciones incompatibles.
- **Optimización Extrema HWUI / EGL & Rendimiento Fijo:** Nuevos toggles dedicados para desactivar VSync, sombras, filtros EGL pesados y mantener frecuencias estables (Android 11+).
- **Seguridad & Red Mejorados:** Feedback háptico al usar Booster y Antivirus.
- **Terminal Shizuku Mejorada:** Botón para copiar la salida al portapapeles y auto-scroll automático.
- **Acceso Directo a Shizuku:** El banner superior ahora solicita permisos si Shizuku está activo, abre la app de Shizuku si está detenida, o redirige a Play Store si no está instalada.

---

## 🛠️ Requisitos

- Android 8.0 (API 26) o superior.
- [Shizuku](https://shizuku.rikka.app/) instalado y activo para aplicar ajustes privilegiados del sistema.

---

## 📦 Repositorio

[github.com/leeeyrux/HyperNexus](https://github.com/leeeyrux/HyperNexus)
