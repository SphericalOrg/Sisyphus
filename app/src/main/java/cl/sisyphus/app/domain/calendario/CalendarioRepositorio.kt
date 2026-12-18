package cl.sisyphus.app.domain.calendario

import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.database.calendario.CalendarioDao
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.database.calendario.ExcepcionEventoEntity
import cl.sisyphus.app.core.model.CalendarioInfo
import cl.sisyphus.app.core.model.EventoCalendario
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.OrigenCalendario
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Ámbito: Jun (provisional). Implementación de [CalendarioContract] sobre la BD local.
 */
class CalendarioRepositorio(
    private val dao: CalendarioDao,
    private val zona: () -> ZoneId,
    private val alCambiar: suspend () -> Unit,
) : CalendarioContract {
    constructor(dao: CalendarioDao, zona: () -> ZoneId) : this(dao, zona, {})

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

    override fun observarEventos(): Flow<List<EventoCalendario>> = combine(
        dao.observarEventosVigentes(),
        dao.observarCalendarios(),
        dao.observarExcepciones(),
    ) { eventos, calendarios, excepciones ->
        val nombres = calendarios.associate { it.id to it.nombre }
        val excPorEvento = excepciones.groupBy({ it.eventoId }, { it.aplicacionId })
        eventos.map { e ->
            EventoCalendario(
                id = e.id,
                calendarioId = e.calendarioId,
                origenNombre = nombres[e.calendarioId] ?: "Sisyphus",
                titulo = e.titulo,
                inicio = Instant.ofEpochMilli(e.inicio),
                fin = Instant.ofEpochMilli(e.fin),
                zonaHoraria = e.zonaHoraria,
                diasRecurrencia = ReglaSemanal.diasDe(e.reglaRecurrencia),
                esInmediato = e.esInmediato,
                esUsoLibre = e.esUsoLibre,
                perfilId = e.perfilId,
                excepciones = excPorEvento[e.id].orEmpty().toSet(),
            )
        }
    }

    override fun observarCalendarios(): Flow<List<CalendarioInfo>> = dao.observarCalendarios().map { lista ->
        lista.map { c -> CalendarioInfo(c.id, c.origen, c.cuenta, c.nombre, c.color, c.sincronizar) }
    }

    override suspend fun guardarEvento(evento: EventoCalendario): Long {
        val regla = ReglaSemanal.codificar(evento.diasRecurrencia)
        val calId = if (evento.calendarioId > 0L) evento.calendarioId
        else requireNotNull(dao.calendarioPorOrigen(OrigenCalendario.SISYPHUS)) { "Falta el calendario SISYPHUS" }.id
        val id = if (evento.id == 0L) {
            dao.insertarEvento(
                EventoEntity(
                    calendarioId = calId,
                    titulo = evento.titulo.trim(),
                    inicio = evento.inicio.toEpochMilli(),
                    fin = evento.fin.toEpochMilli(),
                    zonaHoraria = evento.zonaHoraria.ifBlank { zona().id },
                    reglaRecurrencia = regla,
                    esInmediato = evento.esInmediato,
                    esUsoLibre = evento.esUsoLibre,
                    perfilId = if (evento.esUsoLibre) null else evento.perfilId,
                ),
            )
        } else {
            val previo = dao.eventoPorId(evento.id)
            dao.actualizarEvento(
                EventoEntity(
                    id = evento.id,
                    calendarioId = previo?.calendarioId ?: calId,
                    providerEventId = previo?.providerEventId,
                    titulo = evento.titulo.trim(),
                    inicio = evento.inicio.toEpochMilli(),
                    fin = evento.fin.toEpochMilli(),
                    zonaHoraria = evento.zonaHoraria.ifBlank { previo?.zonaHoraria ?: zona().id },
                    reglaRecurrencia = regla,
                    esInmediato = previo?.esInmediato ?: evento.esInmediato,
                    esUsoLibre = evento.esUsoLibre,
                    perfilId = if (evento.esUsoLibre) null else evento.perfilId,
                    modificadoLocalmente = true,
                    oculto = previo?.oculto ?: false,
                    sincronizadoEn = previo?.sincronizadoEn,
                ),
            )
            evento.id
        }
        dao.eliminarExcepciones(id)
        if (!evento.esUsoLibre) {
            evento.excepciones.forEach { appId ->
                dao.agregarExcepcion(ExcepcionEventoEntity(eventoId = id, aplicacionId = appId))
            }
        }
        alCambiar()
        return id
    }

    override suspend fun eliminarEvento(eventoId: Long) {
        dao.eliminarEvento(eventoId)
        alCambiar()
    }

    override suspend fun cambiarSincronizacion(calendarioId: Long, sincronizar: Boolean) {
        dao.actualizarSincronizar(calendarioId, sincronizar)
        alCambiar()
    }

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
