package cl.sisyphus.app.demo

import cl.sisyphus.app.core.contracts.IniciadorBloqueRapido
import cl.sisyphus.app.core.contracts.fakes.FakeCalendario
import cl.sisyphus.app.core.contracts.fakes.FakeCatalogo
import cl.sisyphus.app.core.contracts.fakes.FakeConfiguracion
import cl.sisyphus.app.core.contracts.fakes.FakeLimites
import cl.sisyphus.app.core.contracts.fakes.FakeOcurrencias
import cl.sisyphus.app.core.contracts.fakes.FakePerfiles
import cl.sisyphus.app.core.contracts.fakes.FakePeriodosSinDatos
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.calendario.ReglaSemanal
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.update

/**
 * Modo demo: todas las pantallas leen fakes en memoria con los datos de Figma ([DatosFigma]). No usa Room, permisos,
 * alarmas ni el servicio de accesibilidad, y la lógica real queda intacta en [cl.sisyphus.app.di.ContenedorApp].
 * Lo que se cambia en la demo dura hasta cerrar la app; al abrirla de nuevo vuelve a los datos de Figma.
 */

/**
 * Modo demo: todas las pantallas leen fakes en memoria con los datos de Figma ([DatosFigma]). No usa Room, permisos,
 * alarmas ni el servicio de accesibilidad, y la lógica real queda intacta en [cl.sisyphus.app.di.ContenedorApp].
 * Lo que se cambia en la demo dura hasta cerrar la app; al abrirla de nuevo vuelve a los datos de Figma.
 */
class ContenedorDemo(
    override val reloj: RelojConfiable = RelojDemo(DatosFigma.INICIO, DatosFigma.ZONA),
) : Dependencias {
    override val catalogo = FakeCatalogo(DatosFigma.apps)
    override val perfiles = FakePerfiles(DatosFigma.perfiles, DatosFigma.reglas) { sincronizarPerfilEnOcurrencias(it) }
    override val calendario = FakeCalendario(
        agendaInicial = DatosFigma.agendaDemo,
        calendariosInicial = DatosFigma.calendarios,
        onMutacion = { sincronizarOcurrencias() },
    )
    override val limites = FakeLimites(catalogo, DatosFigma.limites, DatosFigma.consumoHoy)
    override val gamificacion = GamificacionProvisional()
    override val ocurrencias = FakeOcurrencias(DatosFigma.ocurrencias)
    override val configuracion = FakeConfiguracion(DatosFigma.configuracion)
    override val periodos = FakePeriodosSinDatos()
    override val gestorCambios = GestorCambiosDemo(
        reloj = reloj,
        catalogo = catalogo,
        limites = limites,
        configuracion = configuracion,
        inicial = DatosFigma.pendientes,
        perfiles = perfiles,
        perfilEnUso = { id ->
            calendario.agenda.value.any { it.perfilId == id } ||
                ocurrencias.ocurrencias.value.any {
                    it.perfilId == id && (it.estado == EstadoOcurrencia.PROGRAMADA || it.estado == EstadoOcurrencia.EN_CURSO)
                }
        },
    )
    override val bloqueRapido = BloqueRapidoDemo(reloj, calendario, perfiles, ocurrencias)

    init {
        sincronizarOcurrencias()
    }

    private fun sincronizarPerfilEnOcurrencias(actualizado: PerfilResumen) {
        ocurrencias.ocurrencias.update { lista ->
            lista.map { o ->
                if (o.perfilId == actualizado.id) {
                    o.copy(perfilNombre = actualizado.nombre, perfilIcono = actualizado.icono)
                } else {
                    o
                }
            }
        }
    }

    private fun sincronizarOcurrencias() {
        val ahora = reloj.ahora()
        val zona = reloj.zona()
        val desde = reloj.ahoraLocal().toLocalDate().atStartOfDay(zona).toInstant()
        val hasta = desde.plusSeconds(48 * 3600L)
        val activos = calendario.calendarios.value.associate { it.id to it.sincronizar }
        val perfilesPorId = perfiles.perfiles.value.associateBy { it.id }
        val predeterminadoId = configuracion.configuracion.value.perfilPredeterminadoId
        val inmediatas = ocurrencias.ocurrencias.value.filter { it.esInmediato }
        var siguienteId = (inmediatas.maxOfOrNull { it.id } ?: 0L) + 1L

        val generadas = calendario.agenda.value
            .filter { !it.esInmediato && activos[it.calendarioId] != false }
            .flatMap { e ->
                val rrule = ReglaSemanal.codificar(e.diasRecurrencia)
                val instancias = if (rrule == null) {
                    if (e.inicio < hasta && e.fin > desde) listOf(e.inicio to e.fin) else emptyList()
                } else {
                    ReglaSemanal.expandir(rrule, e.inicio, e.fin, ZoneId.of(e.zonaHoraria), desde, hasta)
                }
                val perfilIdEfectivo = if (e.esUsoLibre) null else (e.perfilId ?: predeterminadoId)
                val perfil = perfilIdEfectivo?.let { perfilesPorId[it] }
                instancias.map { (i, f) ->
                    val estado = when {
                        f <= ahora -> EstadoOcurrencia.TERMINADA
                        i <= ahora -> EstadoOcurrencia.EN_CURSO
                        else -> EstadoOcurrencia.PROGRAMADA
                    }
                    OcurrenciaConDetalle(
                        id = siguienteId++,
                        eventoId = e.id,
                        titulo = e.titulo,
                        perfilId = perfilIdEfectivo,
                        perfilNombre = perfil?.nombre,
                        perfilIcono = perfil?.icono,
                        inicio = i,
                        fin = f,
                        esUsoLibre = e.esUsoLibre,
                        esInmediato = false,
                        estado = estado,
                        resultado = ResultadoBloque.PENDIENTE,
                        excepciones = if (e.esUsoLibre) 0 else e.excepciones.size,
                    )
                }
            }

        ocurrencias.ocurrencias.value = generadas + inmediatas
    }
}

/** Reloj que parte en [inicio] (la hora de Figma) y avanza al ritmo real, para que la barra de progreso se mueva. */
class RelojDemo(
    private val inicio: Instant,
    private val zonaId: ZoneId,
    private val nanos: () -> Long = System::nanoTime,
) : RelojConfiable {
    private val base = nanos()

    override fun ahora(): Instant = inicio.plusNanos(nanos() - base)

    override fun zona(): ZoneId = zonaId

    override fun esConfiable() = true
}

/** Bloque rápido en memoria: crea el evento y una ocurrencia EN_CURSO, como `PlanificadorBloques`, sin alarmas. */
class BloqueRapidoDemo(
    private val reloj: RelojConfiable,
    private val calendario: FakeCalendario,
    private val perfiles: FakePerfiles,
    private val ocurrencias: FakeOcurrencias,
) : IniciadorBloqueRapido {
    override suspend fun iniciar(duracionMin: Int, perfilId: Long, nombrePerfil: String): Instant {
        require(duracionMin > 0) { "La duración debe ser mayor que cero" } // CU-11 2a
        val inicio = reloj.ahora()
        val fin = inicio.plusSeconds(duracionMin * 60L)
        val titulo = "$nombrePerfil ($duracionMin min)"
        val eventoId = calendario.crearEventoInmediato(titulo, inicio, fin, perfilId)
        val icono = perfiles.perfil(perfilId)?.icono
        ocurrencias.ocurrencias.update { l ->
            l + OcurrenciaConDetalle(
                (l.maxOfOrNull { it.id } ?: 0) + 1, eventoId, titulo, perfilId, nombrePerfil, icono, inicio, fin,
                esUsoLibre = false, esInmediato = true, EstadoOcurrencia.EN_CURSO, ResultadoBloque.PENDIENTE, excepciones = 0,
            )
        }
        return fin
    }
}
