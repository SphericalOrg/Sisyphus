package cl.sisyphus.app.service.alarmas

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cl.sisyphus.app.service.contenedor
import cl.sisyphus.app.service.ejecutarAsync

/**
 * Ámbito: Francisco. Eventos del sistema que invalidan las alarmas o el reloj:
 * - Reinicio del teléfono o actualización de la app: AlarmManager borró todas las alarmas.
 * - Cambio de hora o zona: se reancla el [cl.sisyphus.app.core.time.RelojConfiableImpl] y se reprograma (P4).
 * - Permiso de alarmas exactas concedido: se reprograma para pasar de inexactas a exactas.
 */
class SistemaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACCIONES) return
        val c = context.contenedor
        ejecutarAsync("Sistema") {
            if (intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
                c.relojImpl.reanclar()
            }
            c.arranque.reprogramarTodo()
        }
    }

    companion object {
        val ACCIONES = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}
