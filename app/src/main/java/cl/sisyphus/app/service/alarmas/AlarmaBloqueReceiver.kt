package cl.sisyphus.app.service.alarmas

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import cl.sisyphus.app.service.contenedor
import cl.sisyphus.app.service.ejecutarAsync

/** Ámbito: Francisco. Recibe las alarmas de inicio y fin de bloque y la de cambios programados vencidos. */
class AlarmaBloqueReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = context.contenedor
        val id = intent.getLongExtra(EXTRA_ID, -1)
        ejecutarAsync("AlarmaBloque") {
            when (intent.action) {
                INICIO -> c.planificador.alIniciarBloque(id)
                FIN -> c.planificador.alTerminarBloque(id)
                CAMBIOS -> c.gestorCambios.aplicarVencidos()
            }
            // Respaldo: extiende la ventana de 48 h y corrige estados si alguna alarma se atrasó.
            c.arranque.ponerAlDia()
        }
    }

    companion object {
        const val INICIO = "cl.sisyphus.app.alarma.INICIO_BLOQUE"
        const val FIN = "cl.sisyphus.app.alarma.FIN_BLOQUE"
        const val CAMBIOS = "cl.sisyphus.app.alarma.CAMBIOS"
        const val EXTRA_ID = "ocurrencia_id"
    }
}
