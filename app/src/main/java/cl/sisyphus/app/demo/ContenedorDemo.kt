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
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.update

/**
 * Modo demo: todas las pantallas leen fakes en memoria con los datos de Figma ([DatosFigma]). No usa Room, permisos,
 * alarmas ni el servicio de accesibilidad, y la lógica real queda intacta en [cl.sisyphus.app.di.ContenedorApp].
 * Lo que se cambia en la demo dura hasta cerrar la app; al abrirla de nuevo vuelve a los datos de Figma.
 */
class ContenedorDemo(
    override val reloj: RelojConfiable = RelojDemo(DatosFigma.INICIO, DatosFigma.ZONA),
) : Dependencias {
    override val catalogo = FakeCatalogo(DatosFigma.apps)
    override val perfiles = FakePerfiles(DatosFigma.perfiles, DatosFigma.reglas)
    val calendario = FakeCalendario(DatosFigma.eventos)
    override val limites = FakeLimites(catalogo, DatosFigma.limites, DatosFigma.consumoHoy)
    override val gamificacion = GamificacionProvisional()
    override val ocurrencias = FakeOcurrencias(DatosFigma.ocurrencias)
    override val configuracion = FakeConfiguracion(DatosFigma.configuracion)
    override val periodos = FakePeriodosSinDatos()
    override val gestorCambios = GestorCambiosDemo(reloj, catalogo, limites, configuracion, DatosFigma.pendientes)
    override val bloqueRapido = BloqueRapidoDemo(reloj, calendario, perfiles, ocurrencias)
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
