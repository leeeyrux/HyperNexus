package com.hypernexus

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import timber.log.Timber

class ShizukuBridge(private val context: Context) {
    
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected
    
    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission
    
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == 0) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            _hasPermission.value = granted
            if (granted) {
                bindService()
            }
        }
    }
    
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        Timber.w("El binder de Shizuku ha muerto de forma inesperada.")
        _isConnected.value = false
        _hasPermission.value = false
    }
    
    init {
        try {
            if (Shizuku.pingBinder()) {
                _hasPermission.value = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                Shizuku.addRequestPermissionResultListener(permissionListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
                
                if (_hasPermission.value) {
                    bindService()
                }
            } else {
                Timber.w("Shizuku no esta corriendo en el dispositivo.")
            }
        } catch (e: Exception) {
            Timber.e(e, "Error al inicializar los listeners de Shizuku")
        }
    }
    
    fun requestPermission() {
        try {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(0)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error al solicitar permisos a Shizuku")
        }
    }
    
    fun bindService() {
        try {
            if (!Shizuku.pingBinder()) {
                _isConnected.value = false
                return
            }
            
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                _isConnected.value = true
                _hasPermission.value = true
                Timber.i("Conectado exitosamente al puente privilegiado de Shizuku")
            } else {
                _isConnected.value = false
            }
        } catch (e: Exception) {
            Timber.e(e, "Error al enlazar el servicio de Shizuku")
            _isConnected.value = false
        }
    }
    
    fun unbindService() {
        _isConnected.value = false
    }

    private fun createShizukuProcess(cmd: Array<String>): Process {
        // En Shizuku 13.x newProcess es package-private, se accede limpiamente por reflexión
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return method.invoke(null, cmd, null, null) as Process
    }
    
    fun executeShellCommand(command: String): Pair<Int, String> {
        if (!_isConnected.value || !Shizuku.pingBinder()) {
            return -1 to "Error: No conectado a Shizuku o el servicio esta apagado"
        }
        
        return try {
            val process = createShizukuProcess(arrayOf("sh", "-c", command))
            
            val outputReader = BufferedReader(InputStreamReader(process.inputStream))
            val errorReader = BufferedReader(InputStreamReader(process.errorStream))
            
            val output = outputReader.readText()
            val error = errorReader.readText()
            
            val exitCode = process.waitFor()
            
            outputReader.close()
            errorReader.close()
            
            exitCode to (output + error).trim()
        } catch (e: Exception) {
            Timber.e(e, "Fallo critico al ejecutar el comando con Shizuku: %s", command)
            -1 to "Error de ejecucion: ${e.message}"
        }
    }
    
    fun executeScript(commands: List<String>): List<Pair<Int, String>> {
        return commands.map { cmd ->
            val result = executeShellCommand(cmd)
            Timber.d("Comando ejecutado: %s -> Codigo de salida: %d", cmd, result.first)
            result
        }
    }
    
    fun cleanup() {
        try {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (e: Exception) {
            Timber.e(e, "Error durante el cleanup de Shizuku")
        }
        unbindService()
    }
}
