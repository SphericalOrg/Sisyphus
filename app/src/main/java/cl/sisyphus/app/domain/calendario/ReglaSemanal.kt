package cl.sisyphus.app.domain.calendario

import java.time.Instant
import java.time.ZoneId

/** Ámbito: Jun (provisional). Se completa en la etapa 5 (expansión de RRULE semanal). */
internal object ReglaSemanal {
    fun expandir(
        rrule: String,
        inicio: Instant,
        fin: Instant,
        zona: ZoneId,
        desde: Instant,
        hasta: Instant,
    ): List<Pair<Instant, Instant>> = if (inicio < hasta && fin > desde) listOf(inicio to fin) else emptyList()
}
