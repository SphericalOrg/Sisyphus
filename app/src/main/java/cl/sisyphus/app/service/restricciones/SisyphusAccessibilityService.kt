package cl.sisyphus.app.service.restricciones

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import cl.sisyphus.app.domain.motor.Decision
import cl.sisyphus.app.service.alcanceServicio
import cl.sisyphus.app.service.contenedor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Ámbito: Francisco (esqueleto). Servicio de accesibilidad (D1): detecta la app en primer plano, pide la decisión al
 * motor y late para el vigilante de integridad. **Lo que falta requiere teléfono** (ver decisiones, "Siguiente paso"):
 * - El Presentador de Felipe (pantalla de bloqueo / fricción) consume [ultimaDecision]; hoy solo se registra en Logcat.
 * - Medir en el teléfono la latencia entre abrir una app y recibir el evento.
 */
class SisyphusAccessibilityService : AccessibilityService() {
    private var latidos: Job? = null
    private var ultimoPaquete: String? = null

    override fun onServiceConnected() {
        val c = contenedor
        latidos = alcanceServicio.launch {
            c.vigilante.permisoRestituido()
            c.vigilante.alArrancar()
            // Si vuelve tras Forzar detención, AlarmManager borró las alarmas (P34): se reprograman todas.
            c.arranque.reprogramarTodo()
            while (isActive) {
                delay(c.vigilante.intervalo.toMillis())
                c.vigilante.latir()
            }
        }
        Log.i(TAG, "Servicio conectado")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val paquete = event.packageName?.toString() ?: return
        if (paquete == ultimoPaquete) return // la misma app cambió de pantalla
        ultimoPaquete = paquete
        val c = contenedor
        alcanceServicio.launch {
            val d = c.observadorVentanas.evaluar(paquete) ?: return@launch
            _ultimaDecision.value = paquete to d
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        latidos?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SisyphusA11y"
        private val _ultimaDecision = MutableStateFlow<Pair<String, Decision>?>(null)

        /** Para el Presentador de Felipe y para depurar en el teléfono. */
        val ultimaDecision: StateFlow<Pair<String, Decision>?> = _ultimaDecision

        /** ¿Está el servicio activado en Ajustes → Accesibilidad? */
        fun estaActivo(context: Context): Boolean {
            val nombre = ComponentName(context, SisyphusAccessibilityService::class.java).flattenToString()
            val activos = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            return activos.split(':').any { it.equals(nombre, ignoreCase = true) }
        }
    }
}
