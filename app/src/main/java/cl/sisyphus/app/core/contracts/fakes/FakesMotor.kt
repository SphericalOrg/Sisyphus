package cl.sisyphus.app.core.contracts.fakes

import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.OcurrenciasContract
import cl.sisyphus.app.core.contracts.PeriodosSinDatosContract
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.Ocurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.PeriodoSinDatos
import cl.sisyphus.app.core.model.Previsualizacion
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.model.ResultadoPropuesta
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// Ámbito: Francisco. Fakes en memoria de los contratos del motor para que Jun, Alvaro y Felipe trabajen (y prueben
// sus ViewModels) sin esperar la implementación real. Mismo comportamiento observable que la versión con Room.

class FakeOcurrencias(inicial: List<OcurrenciaConDetalle> = emptyList()) : OcurrenciasContract {
    val ocurrencias = MutableStateFlow(inicial)

    override fun activasEn(instante: Instant): Flow<List<OcurrenciaConDetalle>> = ocurrencias.map { l ->
        l.filter { it.estado != EstadoOcurrencia.CANCELADA && it.inicio <= instante && it.fin > instante }
            .sortedByDescending { it.fin }
    }

    override fun siguienteDespuesDe(instante: Instant): Flow<OcurrenciaConDetalle?> = ocurrencias.map { l ->
        l.filter { it.estado == EstadoOcurrencia.PROGRAMADA && it.inicio > instante }.minByOrNull { it.inicio }
    }

    override suspend fun porId(id: Long) = ocurrencias.value.firstOrNull { it.id == id }

    override fun terminadasSinEvaluar(): Flow<List<Ocurrencia>> = ocurrencias.map { l ->
        l.filter { it.estado == EstadoOcurrencia.TERMINADA && it.resultado == ResultadoBloque.PENDIENTE }.map {
            Ocurrencia(it.id, it.eventoId, it.perfilId, it.inicio, it.fin, it.esUsoLibre, it.estado, it.resultado)
        }
    }

    override suspend fun registrarResultado(id: Long, resultado: ResultadoBloque, motivo: String?, evaluadoEn: Instant) {
        ocurrencias.update { l -> l.map { if (it.id == id) it.copy(resultado = resultado) else it } }
    }
}

class FakePeriodosSinDatos(inicial: List<PeriodoSinDatos> = emptyList()) : PeriodosSinDatosContract {
    val periodos = MutableStateFlow(inicial)

    override fun entre(desde: Instant, hasta: Instant) = periodos.map { l ->
        l.filter { it.inicio < hasta && (it.fin ?: hasta) > desde }
    }

    override suspend fun coberturaDe(desde: Instant, hasta: Instant): Duration =
        entre(desde, hasta).first().fold(ZERO) { acc, p ->
            val i = maxOf(p.inicio, desde)
            val f = minOf(p.fin ?: hasta, hasta)
            acc + (f.toEpochMilli() - i.toEpochMilli()).milliseconds
        }

    override fun abierto() = periodos.map { l -> l.firstOrNull { it.fin == null } }

    override fun ultimo() = periodos.map { l -> l.maxByOrNull { it.inicio } }

    override suspend fun reportar(inicio: Instant, fin: Instant, motivo: MotivoSinDatos) {
        periodos.update { it + PeriodoSinDatos((it.maxOfOrNull { p -> p.id } ?: 0) + 1, inicio, fin, motivo) }
    }
}

class FakeConfiguracion(
    inicial: Configuracion = Configuracion(1, false, false, 0.6f, 3, 5, true),
) : ConfiguracionContract {
    val configuracion = MutableStateFlow(inicial)

    override fun observar(): Flow<Configuracion> = configuracion

    override suspend fun leer() = configuracion.value
}

/** Programa todo lo que se propone (como si siempre fuera menos restrictivo) para mostrar las vistas de pendientes. */
class FakeGestorCambios(
    inicial: List<CambioPendiente> = emptyList(),
    private val aplicaEn: Instant = Instant.parse("2026-09-25T03:00:00Z"),
) : GestorCambios {
    val lista = MutableStateFlow(inicial)
    val propuestos = mutableListOf<CambioPropuesto>()

    override suspend fun proponer(cambio: CambioPropuesto): ResultadoPropuesta {
        propuestos += cambio
        val id = (lista.value.maxOfOrNull { it.id } ?: 0) + 1
        lista.update {
            it + CambioPendiente(
                id, cambio.entidad, cambio.operacion, cambio.campo, null, cambio.valorNuevo, null, null,
                cambio.diaSemana, aplicaEn, aplicaEn,
            )
        }
        return ResultadoPropuesta.Programado(id, aplicaEn)
    }

    override suspend fun previsualizar(cambio: CambioPropuesto) = Previsualizacion(true, aplicaEn)

    override fun pendientes(): Flow<List<CambioPendiente>> = lista

    override suspend fun cancelar(id: Long) = lista.update { l -> l.filterNot { it.id == id } }

    override suspend fun aplicarVencidos(): Int = 0
}
