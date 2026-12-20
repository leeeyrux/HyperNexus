package com.hypernexus

import android.content.Context
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Registro local del último crash.
 *
 * No oculta el fallo: guarda el stack trace en el almacenamiento interno y
 * delega en el handler anterior para que Android cierre el proceso igual.
 * Al siguiente arranque MainActivity puede mostrar un resumen breve.
 */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                File(appContext.filesDir, FILE_NAME).writeText(
                    "time=" + System.currentTimeMillis() + "\n" +
                        "thread=" + thread.name + "\n" + sw.toString()
                )
            } catch (_: Throwable) {
                // Nunca enmascarar el crash original por fallar al registrarlo.
            }
            try {
                Timber.e(error, "Crash no controlado en %s", thread.name)
            } catch (_: Throwable) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
            }
        }
    }

    /** Lee y consume el resumen del crash anterior; null si no había. */
    fun consumeLastCrashSummary(context: Context): String? {
        return try {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val text = file.readText()
            file.delete()
            text.lineSequence()
                .firstOrNull { it.isNotBlank() && !it.startsWith("time=") && !it.startsWith("thread=") }
                ?.take(180)
        } catch (_: Throwable) {
            null
        }
    }
}
