plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.hypernexus"
    // compileSdk 35: lo exige androidx.activity 1.10.1 (que trae Compose
    // 1.7). targetSdk sigue en 34 para no cambiar el comportamiento en
    // tiempo de ejecución, y minSdk sigue en 26.
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hypernexus"
        minSdk = 26
        targetSdk = 34
        versionCode = 9
        versionName = "2.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Estabilidad > tamaño: el logcat v21 mostró strings null al arrancar
            // en release. Sin shrinkResources, AAPT no reemplaza recursos.
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi"
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Haze 1.1.1: blur real de fondo (liquid glass) para el bar. Necesita
    // Compose 1.7 (por eso se subió el BOM). Sin él, el bar no puede
    // desenfocar lo de detrás.
    // OJO: Haze 1.2.0+ está compilado con Kotlin 2.1 (metadata 2.1.0) y
    // el compilador Kotlin 1.9 no lo puede leer ("Incompatible classes").
    // Haze 1.1.1 usa Kotlin 2.0.21 (metadata 2.0), que el compilador
    // 1.9 sí lee. Misma API de blur (haze/hazeChild), solo es más viejo.
    implementation("dev.chrisbanes.haze:haze:1.1.1")

    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.6.2")
    implementation("androidx.activity:activity-compose:1.8.2")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    implementation("androidx.datastore:datastore-preferences:1.0.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    // Timber logging
    implementation("com.jakewharton.timber:timber:5.0.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Tests unitarios (se corren con ./gradlew testDebugUnitTest)
    testImplementation("junit:junit:4.13.2")
    // org.json real para los tests: en la JVM el org.json de Android es solo
    // un "stub" que lanza RuntimeException; sin esta librería los 10 tests
    // que tocan JSONObject fallan aunque la app esté bien.
    testImplementation("org.json:json:20240303")
}
