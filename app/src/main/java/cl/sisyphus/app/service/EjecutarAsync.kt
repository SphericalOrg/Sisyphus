package cl.sisyphus.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.util.Log
import cl.sisyphus.app.SisyphusApp
import cl.sisyphus.app.di.ContenedorApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** Alcance de procesos que sobreviven a la pantalla (receptores, servicio). */
internal val alcanceServicio = CoroutineScope(SupervisorJob() + Dispatchers.IO)

internal val Context.contenedor: ContenedorApp get() = (applicationContext as SisyphusApp).contenedor

/**
 * Ejecuta trabajo suspendido desde un BroadcastReceiver con `goAsync()`: el sistema da ~10 s antes de matar el
 * receptor, así que se corta a los 8 s.
 */
internal fun BroadcastReceiver.ejecutarAsync(etiqueta: String, bloque: suspend () -> Unit) {
    val pendiente = goAsync()
    alcanceServicio.launch {
        try {
            withTimeout(8_000) { bloque() }
        } catch (e: Exception) {
            Log.e(etiqueta, "Falló el trabajo del receptor", e)
        } finally {
            pendiente.finish()
        }
    }
}
