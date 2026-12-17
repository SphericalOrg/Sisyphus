package cl.sisyphus.app.domain.calendario

import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.database.calendario.CalendarioDao
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.OrigenCalendario
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Ámbito: Jun (provisional). Implementación mínima de [CalendarioContract] sobre la BD local, solo con eventos
 * propios. La versión real debe leer `CalendarContract.Instances` (Calendar Provider), que ya expande recurrencias.
 */
class CalendarioRepositorio(
    private val dao: CalendarioDao,
    private val zona: () -> ZoneId,
) : CalendarioContract {

    override suspend fun eventosEntre(desde: Instant, hasta: Instant): List<InstanciaEvento> =
        dao.eventosVigentes().flatMap { evento -> instancias(evento, desde, hasta) }.sortedBy { it.inicio }

    override fun cambios(): Flow<Unit> = dao.observarCambios().distinctUntilChanged().map { }

    override suspend fun crearEventoInmediato(titulo: String, inicio: Instant, fin: Instant, perfilId: Long): Long {
        val calendario = requireNotNull(dao.calendarioPorOrigen(OrigenCalendario.SISYPHUS)) { "Falta el calendario SISYPHUS" }
        return dao.insertarEvento(
            EventoEntity(
                calendarioId = calendario.id,
                titulo = titulo,
                inicio = inicio.toEpochMilli(),
                fin = fin.toEpochMilli(),
                zonaHoraria = zona().id,
                esInmediato = true,
                perfilId = perfilId,
            ),
        )
    }

    override suspend fun excepcionesDe(eventoId: Long): Set<Long> = dao.excepcionesDe(eventoId).toSet()

    private fun instancias(e: EventoEntity, desde: Instant, hasta: Instant): List<InstanciaEvento> {
        val inicio = Instant.ofEpochMilli(e.inicio)
        val fin = Instant.ofEpochMilli(e.fin)
        if (e.reglaRecurrencia == null) {
            return if (inicio < hasta && fin > desde) listOf(e.instancia(inicio, fin)) else emptyList()
        }
        return ReglaSemanal.expandir(e.reglaRecurrencia, inicio, fin, ZoneId.of(e.zonaHoraria), desde, hasta)
            .map { (i, f) -> e.instancia(i, f) }
    }

    private fun EventoEntity.instancia(i: Instant, f: Instant) =
        InstanciaEvento(id, titulo, i, f, perfilId, esUsoLibre)
}
