package cl.sisyphus.app.service.alarmas

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Duration
import cl.sisyphus.app.domain.motor.ProgramadorAlarmas
import java.time.Instant

/**
 * Ámbito: Francisco. Alarmas reales con `setExactAndAllowWhileIdle` (funcionan en Doze). Si el usuario no concedió
 * "Alarmas y recordatorios" se usa `setAndAllowWhileIdle` (inexacta, hasta ~10 min de atraso) y el respaldo de
 * [cl.sisyphus.app.domain.motor.ArranqueMotor] corrige al abrir la app (decisión P24).
 *
 * Usa `ELAPSED_REALTIME_WAKEUP` calculado con el [RelojConfiable] y no `RTC_WAKEUP`: en el teléfono se vio que
 * cambiar la hora a mano adelanta o atrasa las alarmas RTC, y adelantarla terminaba los bloques antes (P35).
 */
class ProgramadorAlarmasAndroid(
    private val context: Context,
    private val reloj: RelojConfiable,
    private val transcurrido: () -> Long = SystemClock::elapsedRealtime,
) : ProgramadorAlarmas {
    private val am = context.getSystemService(AlarmManager::class.java)

    override fun programarInicio(ocurrenciaId: Long, en: Instant) =
        programar(intent(AlarmaBloqueReceiver.INICIO, ocurrenciaId), codigo(ocurrenciaId, 0), en)

    override fun programarFin(ocurrenciaId: Long, en: Instant) =
        programar(intent(AlarmaBloqueReceiver.FIN, ocurrenciaId), codigo(ocurrenciaId, 1), en)

    override fun cancelarOcurrencia(ocurrenciaId: Long) {
        cancelar(intent(AlarmaBloqueReceiver.INICIO, ocurrenciaId), codigo(ocurrenciaId, 0))
        cancelar(intent(AlarmaBloqueReceiver.FIN, ocurrenciaId), codigo(ocurrenciaId, 1))
    }

    override fun programarCambios(en: Instant?) {
        val i = intent(AlarmaBloqueReceiver.CAMBIOS, 0)
        if (en == null) cancelar(i, CODIGO_CAMBIOS) else programar(i, CODIGO_CAMBIOS, en)
    }

    fun exactasPermitidas(): Boolean = am.canScheduleExactAlarms()

    private fun programar(intent: Intent, codigo: Int, en: Instant) {
        val pi = PendingIntent.getBroadcast(context, codigo, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val enTranscurrido = transcurrido() + Duration.between(reloj.ahora(), en).toMillis().coerceAtLeast(0)
        if (exactasPermitidas()) {
            am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, enTranscurrido, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, enTranscurrido, pi)
        }
    }

    private fun cancelar(intent: Intent, codigo: Int) {
        PendingIntent.getBroadcast(context, codigo, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
            ?.let { am.cancel(it); it.cancel() }
    }

    private fun intent(accion: String, id: Long) =
        Intent(context, AlarmaBloqueReceiver::class.java).setAction(accion).putExtra(AlarmaBloqueReceiver.EXTRA_ID, id)

    companion object {
        const val CODIGO_CAMBIOS = Int.MAX_VALUE

        /** Un código por (ocurrencia, tipo). Los ids de ocurrencia caben de sobra en 2^30. */
        fun codigo(ocurrenciaId: Long, tipo: Int): Int = ((ocurrenciaId % (1L shl 30)) * 2 + tipo).toInt()
    }
}
