# =============================================================================
# REGLAS DE OPTIMIZACIÓN Y ESTABILIDAD PARA HYPERNEXUS (PROGUARD / R8)
# =============================================================================

# 1. Blindaje del Núcleo y Puentes de Privilegios (Shizuku)
# Evita que el optimizador altere o recorte las clases encargadas de la comunicación raíz
-keep class com.hypernexus.ShizukuBridge { *; }
-keep class com.hypernexus.PrivilegedActions { *; }

# 2. Preservación del Entorno Gráfico (UI) y Jetpack Compose
# Mantiene intactas las pantallas, componentes y estados mutables para evitar cierres en Release
-keep class com.hypernexus.ui.** { *; }

# 3. Supresión de Alertas de Compilación (Silenciar Advertencias Externas)
# Evita que el compilador se detenga por referencias faltantes en las librerías oficiales de Shizuku
-dontwarn rikka.shizuku.**
-dontwarn com.hypernexus.**

# 4. Reglas Genéricas de Estabilidad para Kotlin y Atributos Críticos
# Conserva anotaciones y firmas genéricas necesarias para la inyección de dependencias y reflexión
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# =============================================================================
# REGLAS ESPECÍFICAS POR LIBRERÍA
# =============================================================================

# --- Kotlin Coroutines & Flows ---
# Necesario para que suspend functions y StateFlow/SharedFlow no se rompan en Release
-keep class kotlinx.coroutines.** { *; }
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# --- Kotlinx Serialization (si se usa en futuro) ---
# -keep class kotlinx.serialization.** { *; }

# --- Jetpack Compose & Material3 ---
# Preserva @Composable, @Preview, remember, mutableStateOf, CompositionLocal
-keep class androidx.compose.** { *; }
-keepclassmembers class androidx.compose.** { *; }
-keep class androidx.compose.material3.** { *; }
-keepclassmembers class androidx.compose.material3.** { *; }
-dontwarn androidx.compose.**

# --- Jetpack Lifecycle & ViewModel ---
# ViewModelProvider.Factory, SavedStateHandle, ViewModelStore
-keep class androidx.lifecycle.** { *; }
-keepclassmembers class androidx.lifecycle.** { *; }
-dontwarn androidx.lifecycle.**

# --- DataStore (Preferences) ---
# Serialización de preferencias y Flow
-keep class androidx.datastore.** { *; }
-keepclassmembers class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# --- Activity & Fragment (ComponentActivity, Fragment) ---
-keep class androidx.activity.** { *; }
-keepclassmembers class androidx.activity.** { *; }
-dontwarn androidx.activity.**

# --- Shizuku (ya cubierto arriba, pero expandido) ---
# API pública, Provider, Binder
-keep class moe.shizuku.** { *; }
-keepclassmembers class moe.shizuku.** { *; }
-dontwarn moe.shizuku.**

# --- Room (si se usa en futuro) ---
# -keep class androidx.room.** { *; }
# -keepclassmembers class androidx.room.** { *; }

# --- WorkManager (si se usa en futuro) ---
# -keep class androidx.work.** { *; }

# =============================================================================
# REGLAS PARA EL CÓDIGO PROPIO DE HYPERNEXUS
# =============================================================================

# Data classes y sealed classes usadas en prefs / viewmodels / domain
-keep class com.hypernexus.data.** { *; }
-keepclassmembers class com.hypernexus.data.** { *; }
-keep class com.hypernexus.domain.** { *; }
-keepclassmembers class com.hypernexus.domain.** { *; }

# ViewModels y StateFlows
-keep class com.hypernexus.ui.HyperNexusViewModel { *; }
-keepclassmembers class com.hypernexus.ui.HyperNexusViewModel { *; }

# Servicios (FPS overlay, Refresh rate keeper, VPN)
-keep class com.hypernexus.services.** { *; }
-keepclassmembers class com.hypernexus.services.** { *; }

# Componentes UI personalizados (GlassCard, IOSSwitch, etc.)
-keep class com.hypernexus.ui.components.** { *; }
-keepclassmembers class com.hypernexus.ui.components.** { *; }

# Temas y strings
-keep class com.hypernexus.ui.theme.** { *; }
-keepclassmembers class com.hypernexus.ui.theme.** { *; }

# =============================================================================
# OPTIMIZACIONES R8 (ya activas por defecto en AGP 8+, pero explícitas)
# =============================================================================

# Eliminar código muerto (unused resources, unused code)
# -assumenosideeffects class android.util.Log { *; }  # Quita logs en release si se desea

# Ofuscación segura para Reflection/Serialization
-keepattributes EnclosingMethod,InnerClasses,Signature,*Annotation*

# Permitir shrinking de recursos no usados (R8 lo hace automáticamente)
# -shrinkresources (en build.gradle.kts: isShrinkResources = true)

# =============================================================================
# DEBUGGING: Conservar nombres de línea para stack traces legibles
# =============================================================================
-keepattributes SourceFile,LineNumberTable

# Renombrar paquetes ofuscados a un solo nivel (más legible en crashes)
-repackageclasses 'com.hypernexus.obf'

# =============================================================================
# ADVERTENCIAS SILENCIADAS (ruido conocido inofensivo)
# =============================================================================
-dontwarn org.jetbrains.annotations.**
-dontwarn kotlin.jvm.internal.**
-dontwarn kotlin.coroutines.**
-dontwarn sun.misc.Unsafe