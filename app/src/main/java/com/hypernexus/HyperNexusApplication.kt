package com.hypernexus

import android.app.Application
import android.util.Log
import timber.log.Timber

class HyperNexusApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initTimber()
    }

    private fun initTimber() {
        if (BuildConfig.DEBUG) {
            // Debug: logs bonitos con tag automático (nombre de clase) + línea
            Timber.plant(DebugTree())
        } else {
            // Release: árbol vacío = cero logs, cero overhead
            Timber.plant(ReleaseTree())
        }
    }

    /** Árbol para debug: tag = nombre de clase, muestra línea, color en logcat */
    private class DebugTree : Timber.DebugTree() {
        override fun createStackElementTag(stackElement: StackTraceElement): String {
            // Tag corto: "HyperNexus/ClassName.method:line"
            val className = stackElement.fileName?.replace(".kt", "") ?: stackElement.className
            val method = stackElement.methodName
            val line = stackElement.lineNumber
            return "HyperNexus/$className.$method:$line"
        }

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            // Solo loggear si hay mensaje real (evita spam de throwables null)
            if (message.isNotBlank() || t != null) {
                super.log(priority, tag, message, t)
            }
        }
    }

    /** Árbol para release: no-op, elimina todo overhead de logging */
    private class ReleaseTree : Timber.Tree() {
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            // Intencionalmente vacío: zero cost en release
        }
    }
}