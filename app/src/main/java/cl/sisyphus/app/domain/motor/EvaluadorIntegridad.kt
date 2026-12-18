package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Instant
import kotlinx.coroutines.flow.first

/**
 * Ámbito: Francisco. Decisión P34, opción B: un bloque terminado que se cruza con un período PERMISO_REVOCADO (el
 * usuario apagó la accesibilidad o forzó la detención) queda **INCUMPLIDO**. Los demás motivos (teléfono apagado,
 * proceso muerto por el sistema) siguen siendo neutros y los evalúa Felipe con `coberturaDe`.
 *
 * Corre antes que el evaluador de Felipe: marca `evaluado_en`, así que `terminadasSinEvaluar()` ya no los entrega.
 */
class EvaluadorIntegridad(
    db: SisyphusDatabase,
    private val reloj: RelojConfiable,
) {
    private val ocurrencias = db.ocurrenciaDao()
    private val periodos = db.periodoSinDatosDao()

    /** Devuelve cuántos bloques quedaron incumplidos. */
    suspend fun evaluar(): Int {
        val ahora = reloj.ahora()
        var incumplidos = 0
        for (o in ocurrencias.observarTerminadasSinEvaluar().first()) {
            if (o.esUsoLibre) continue // en tiempo libre no hay nada que cumplir
            val revocado = periodos.entre(o.inicio, o.fin).firstOrNull { it.motivo == MotivoSinDatos.PERMISO_REVOCADO }
                ?: continue
            val zona = reloj.zona()
            val desde = Formatos.hora(Instant.ofEpochMilli(maxOf(revocado.inicio, o.inicio)), zona)
            val hasta = Formatos.hora(Instant.ofEpochMilli(minOf(revocado.fin ?: ahora.toEpochMilli(), o.fin)), zona)
            ocurrencias.registrarResultado(
                o.id, ResultadoBloque.INCUMPLIDO, "$MOTIVO ($desde–$hasta)", ahora.toEpochMilli(),
            )
            incumplidos++
        }
        return incumplidos
    }

    companion object {
        const val MOTIVO = "Sisyphus se desactivó durante el bloque"
    }
}
