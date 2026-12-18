package cl.sisyphus.app.core.contracts.fakes

import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.CalendarioInfo
import cl.sisyphus.app.core.model.EventoCalendario
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.LimiteApp
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import cl.sisyphus.app.domain.calendario.ReglaSemanal
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// Fakes en memoria de los contratos que el motor necesita de Jun y Alvaro (ContratosEquipo.kt). Los usa el modo
// demo y sirven para que cada integrante pruebe sus pantallas sin Room. Cada dueño puede reemplazarlos por los suyos.

/** Ámbito: Jun. */
class FakeCalendario(
    inicial: List<InstanciaEvento> = emptyList(),
    agendaInicial: List<EventoCalendario> = inicial.map {
        EventoCalendario(
            id = it.eventoId,
            calendarioId = 1L,
            origenNombre = "Sisyphus",
            titulo = it.titulo,
            inicio = it.inicio,
            fin = it.fin,
            zonaHoraria = ZoneId.systemDefault().id,
            esUsoLibre = it.esUsoLibre,
            perfilId = it.perfilId,
        )
    },
    calendariosInicial: List<CalendarioInfo> = emptyList(),
    private val onMutacion: () -> Unit = {},
) : CalendarioContract {
    val agenda = MutableStateFlow(agendaInicial)
    val calendarios = MutableStateFlow(calendariosInicial)
    val excepciones = mutableMapOf<Long, Set<Long>>().apply {
        agendaInicial.forEach { if (it.excepciones.isNotEmpty()) put(it.id, it.excepciones) }
    }

    override suspend fun eventosEntre(desde: Instant, hasta: Instant): List<InstanciaEvento> {
        val activos = calendarios.value.associate { it.id to it.sincronizar }
        return agenda.value
            .filter { activos[it.calendarioId] != false }
            .flatMap { e ->
                val rrule = ReglaSemanal.codificar(e.diasRecurrencia)
                if (rrule == null) {
                    if (e.inicio < hasta && e.fin > desde) {
                        listOf(InstanciaEvento(e.id, e.titulo, e.inicio, e.fin, e.perfilId, e.esUsoLibre))
                    } else {
                        emptyList()
                    }
                } else {
                    ReglaSemanal.expandir(rrule, e.inicio, e.fin, ZoneId.of(e.zonaHoraria), desde, hasta)
                        .map { (i, f) -> InstanciaEvento(e.id, e.titulo, i, f, e.perfilId, e.esUsoLibre) }
                }
            }
            .sortedBy { it.inicio }
    }

    override fun cambios(): Flow<Unit> = combine(agenda, calendarios) { _, _ -> }

    override suspend fun crearEventoInmediato(titulo: String, inicio: Instant, fin: Instant, perfilId: Long): Long {
        val id = (agenda.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val nuevo = EventoCalendario(
            id = id,
            calendarioId = 1L,
            origenNombre = "Sisyphus",
            titulo = titulo,
            inicio = inicio,
            fin = fin,
            zonaHoraria = ZoneId.systemDefault().id,
            esInmediato = true,
            perfilId = perfilId,
        )
        agenda.update { it + nuevo }
        return id
    }

    override suspend fun excepcionesDe(eventoId: Long): Set<Long> =
        agenda.value.firstOrNull { it.id == eventoId }?.excepciones ?: excepciones[eventoId].orEmpty()

    override fun observarEventos(): Flow<List<EventoCalendario>> = combine(agenda, calendarios) { lista, cals ->
        val activos = cals.associate { it.id to it.sincronizar }
        lista.filter { activos[it.calendarioId] != false }.sortedBy { it.inicio }
    }

    override fun observarCalendarios(): Flow<List<CalendarioInfo>> = calendarios

    override suspend fun guardarEvento(evento: EventoCalendario): Long {
        val id = if (evento.id == 0L) (agenda.value.maxOfOrNull { it.id } ?: 0L) + 1L else evento.id
        val nombreCal = calendarios.value.firstOrNull { it.id == evento.calendarioId }?.nombre ?: evento.origenNombre
        val limpio = evento.copy(
            id = id,
            origenNombre = nombreCal,
            titulo = evento.titulo.trim(),
            perfilId = if (evento.esUsoLibre) null else evento.perfilId,
            excepciones = if (evento.esUsoLibre) emptySet() else evento.excepciones,
        )
        if (limpio.excepciones.isEmpty()) excepciones.remove(id) else excepciones[id] = limpio.excepciones
        agenda.update { lista ->
            if (lista.any { it.id == id }) lista.map { if (it.id == id) limpio else it } else lista + limpio
        }
        onMutacion()
        return id
    }

    override suspend fun eliminarEvento(eventoId: Long) {
        excepciones.remove(eventoId)
        agenda.update { lista -> lista.filterNot { it.id == eventoId } }
        onMutacion()
    }

    override suspend fun cambiarSincronizacion(calendarioId: Long, sincronizar: Boolean) {
        calendarios.update { lista ->
            lista.map { if (it.id == calendarioId) it.copy(sincronizar = sincronizar) else it }
        }
        onMutacion()
    }
}

/** Ámbito: Jun. [reglasIniciales] va por perfil y luego por aplicación. */
class FakePerfiles(
    inicial: List<PerfilResumen> = emptyList(),
    reglasIniciales: Map<Long, Map<Long, ReglaApp>> = emptyMap(),
    favoritosIniciales: Map<Long, Boolean> = inicial.associate { it.id to it.notifPorDefecto },
    private val onPerfilActualizado: (PerfilResumen) -> Unit = {},
) : PerfilesContract {
    val perfiles = MutableStateFlow(inicial.map { recalcular(it, reglasIniciales[it.id].orEmpty()) })
    val reglas = MutableStateFlow(reglasIniciales)
    val favoritos = MutableStateFlow(favoritosIniciales)

    override fun resumenes(): Flow<List<PerfilResumen>> = perfiles

    override suspend fun perfil(id: Long) = perfiles.value.firstOrNull { it.id == id }

    override suspend fun reglasDe(perfilId: Long): Map<Long, ReglaApp> = reglas.value[perfilId].orEmpty()

    override fun observarReglasDe(perfilId: Long): Flow<Map<Long, ReglaApp>> =
        reglas.map { it[perfilId].orEmpty() }

    override fun observarFavoritos(): Flow<Map<Long, Boolean>> = favoritos

    override suspend fun crearPerfil(
        nombre: String,
        icono: String,
        nivelPorDefecto: NivelRestriccion,
        notifPorDefecto: Boolean,
        reglas: Map<Long, ReglaApp>,
        favoritos: Boolean,
    ): Long {
        val id = (perfiles.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val nuevo = recalcular(
            PerfilResumen(id, nombre.trim(), icono, nivelPorDefecto, 0, 0, 0, notifPorDefecto),
            reglas,
        )
        this.reglas.update { it + (id to reglas) }
        this.favoritos.update { it + (id to favoritos) }
        perfiles.update { it + nuevo }
        return id
    }

    override suspend fun actualizarMetadatos(
        id: Long,
        nombre: String,
        icono: String,
        notifPorDefecto: Boolean,
        favoritos: Boolean,
    ) {
        var actualizado: PerfilResumen? = null
        perfiles.update { lista ->
            lista.map { p ->
                if (p.id == id) {
                    p.copy(nombre = nombre.trim(), icono = icono, notifPorDefecto = notifPorDefecto).also {
                        actualizado = it
                    }
                } else {
                    p
                }
            }
        }
        this.favoritos.update { it + (id to favoritos) }
        actualizado?.let(onPerfilActualizado)
    }

    fun regla(perfilId: Long, appId: Long): ReglaApp? = reglas.value[perfilId]?.get(appId)

    fun nivelEfectivo(perfilId: Long, appId: Long): NivelRestriccion =
        regla(perfilId, appId)?.nivel ?: perfiles.value.first { it.id == perfilId }.nivelPorDefecto

    fun aplicarNivel(perfilId: Long, appId: Long, nivel: NivelRestriccion) {
        val actual = reglas.value[perfilId].orEmpty()
        val previa = actual[appId]
        val nuevaRegla = (previa ?: ReglaApp(appId, nivel, null, null)).copy(nivel = nivel)
        val mapa = actual + (appId to nuevaRegla)
        reglas.update { it + (perfilId to mapa) }
        actualizarResumen(perfilId, mapa)
    }

    fun aplicarLimite(perfilId: Long, appId: Long, limiteMinutos: Int?) {
        val actual = reglas.value[perfilId].orEmpty()
        val previa = actual[appId] ?: ReglaApp(appId, nivelEfectivo(perfilId, appId), null, null)
        val nuevaRegla = previa.copy(limiteMinutos = limiteMinutos)
        val mapa = actual + (appId to nuevaRegla)
        reglas.update { it + (perfilId to mapa) }
        actualizarResumen(perfilId, mapa)
    }

    fun eliminarRegla(perfilId: Long, appId: Long) {
        val mapa = reglas.value[perfilId].orEmpty() - appId
        reglas.update { it + (perfilId to mapa) }
        actualizarResumen(perfilId, mapa)
    }

    fun aplicarNivelPorDefecto(perfilId: Long, nivel: NivelRestriccion) {
        var actualizado: PerfilResumen? = null
        perfiles.update { lista ->
            lista.map {
                if (it.id == perfilId) it.copy(nivelPorDefecto = nivel).also { u -> actualizado = u } else it
            }
        }
        actualizado?.let(onPerfilActualizado)
    }

    fun eliminarPerfil(perfilId: Long) {
        reglas.update { it - perfilId }
        favoritos.update { it - perfilId }
        perfiles.update { lista -> lista.filterNot { it.id == perfilId } }
    }

    private fun actualizarResumen(perfilId: Long, mapa: Map<Long, ReglaApp>) {
        var actualizado: PerfilResumen? = null
        perfiles.update { lista ->
            lista.map { p ->
                if (p.id == perfilId) recalcular(p, mapa).also { actualizado = it } else p
            }
        }
        actualizado?.let(onPerfilActualizado)
    }

    private fun recalcular(p: PerfilResumen, mapa: Map<Long, ReglaApp>): PerfilResumen = p.copy(
        appsBloqueadas = mapa.values.count { it.nivel == NivelRestriccion.BLOQUEO_TOTAL },
        appsConLimite = mapa.values.count { it.nivel == NivelRestriccion.LIMITE_TIEMPO },
        appsConFriccion = mapa.values.count { it.nivel == NivelRestriccion.FRICCION },
    )
}

/** Ámbito: Jun. */
class FakeCatalogo(val apps: List<AppInfo> = emptyList()) : CatalogoContract {
    private val flujo = MutableStateFlow(apps)

    override fun observarApps(): Flow<List<AppInfo>> = flujo

    override suspend fun app(id: Long) = apps.firstOrNull { it.id == id }

    override suspend fun appPorPaquete(paquete: String) = apps.firstOrNull { it.paquete == paquete }
}

/**
 * Ámbito: Alvaro. [minutos] va por (aplicación, día de la semana 1–7). [consumoHoy] son los minutos usados hoy por
 * aplicación (`null` = sin datos de uso). Las filas salen en el orden de los ids del catálogo.
 */
class FakeLimites(
    private val catalogo: FakeCatalogo,
    minutos: Map<Pair<Long, Int>, Int> = emptyMap(),
    private val consumoHoy: Map<Long, Int> = emptyMap(),
) : LimitesContract {
    val minutos = MutableStateFlow(minutos)

    override fun limitesDelDia(dia: Int): Flow<List<LimiteApp>> = minutos.map { m ->
        m.filterKeys { (_, d) -> d == dia }
            .mapNotNull { (clave, min) ->
                catalogo.apps.firstOrNull { it.id == clave.first }?.let { LimiteApp(it.id, it.nombre, min, consumoHoy[it.id]) }
            }
            .sortedBy { it.aplicacionId }
    }

    override suspend fun minutosLimite(aplicacionId: Long, dia: Int): Int? = minutos.value[aplicacionId to dia]

    /** `null` quita el límite de ese día. */
    fun fijar(aplicacionId: Long, dia: Int, min: Int?) = minutos.update {
        if (min == null) it - (aplicacionId to dia) else it + ((aplicacionId to dia) to min)
    }
}
