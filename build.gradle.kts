// Top-level build file: Configuración global de plugins y compilación

plugins {
    // Plugin de aplicaciones Android estable y compatible
    // 8.6.1: soporta compileSdk 35 de forma oficial (el 8.5.2 solo
    // estaba probado hasta el 34 y soltaba un warning). Funciona con
    // Gradle 8.7, que ya tenemos.
    id("com.android.application") version "8.6.1" apply false
    // Kotlin 1.9.25: es el que pide el Compose Compiler 1.5.15. Con
    // 1.9.24 el compilador se negaba a compilar (error de la captura).
    id("org.jetbrains.kotlin.android") version "1.9.25" apply false
}

// Configuración global para todas las tareas de compilación de Kotlin
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions {
        // Forzar el uso de Java 17 de forma global en todo el entorno
        jvmTarget = "17"
        
        // Habilitar de forma masiva las APIs experimentales de Material 3
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi"
        )
    }
}
