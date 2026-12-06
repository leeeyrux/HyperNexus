# HyperNexus — reglas de ProGuard / R8
# El archivo por defecto (proguard-android-optimize.txt) ya cubre lo estándar;
# aquí van solo los keeps específicos de la app. Sin un keep amplio de
# "toda la app" (eso anularía el encogido y el APK saldría enorme).

# Necesario para DataStore / serialización y para que R8 no renombre
# cosas que se leen por nombre.
-keepattributes Signature, *Annotation*, Exceptions, InnerClasses, EnclosingMethod

# Shizuku usa reflexión y binder: si R8 lo toca, la conexión con Shizuku muere.
-keep class rikka.shizuku.** { *; }
-keep class rikka.sui.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn rikka.sui.**
-dontwarn moe.shizuku.**

# Servicios en primer plano (se referencian en el Manifest, pero explícito es mejor).
-keep class com.hypernexus.services.** { *; }
-keep class com.hypernexus.HyperNexusApplication { *; }

# Corrutinas: sus reglas ya vienen en la librería, estos keeps son defensa extra
# para el dispatcher principal y el manejo de errores.
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keep class kotlinx.coroutines.android.AndroidDispatcherFactory { *; }

# Timber: sus reglas ya vienen en la librería.
-dontwarn com.jakewharton.timber.**

# Sin avisos ruidosos de librerías que no se pueden arreglar desde aquí.
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn com.google.common.**
