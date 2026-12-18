package cl.sisyphus.app.demo

import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.fakes.FakeCatalogo
import cl.sisyphus.app.core.contracts.fakes.FakeConfiguracion
import cl.sisyphus.app.core.contracts.fakes.FakeLimites
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.Previsualizacion
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Versión en memoria de la regla de cambios protegidos (RF-14, CU-13) para la demo. Lo más restrictivo se aplica al
 * instante y lo menos restrictivo queda programado para la medianoche, reemplazando un pendiente con el mismo
 * destino, igual que `GestorCambiosImpl`. Cubre límites diarios y Ajustes; los cambios de perfiles (Jun) quedan
 * siempre programados.
 */
class GestorCambiosDemo(
    private val reloj: RelojConfiable,
    private val catalogo: FakeCatalogo,
    private val limites: FakeLimites,
    private val configuracion: FakeConfiguracion,
    inicial: List<CambioPendiente> = emptyList(),
) : GestorCambios {
    private val lista = MutableStateFlow(inicial)

    override suspend fun previsualizar(cambio: CambioPropuesto) =
        if (esMenosRestrictivo(cambio)) Previsualizacion(true, proximaMedianoche()) else Previsualizacion(false, null)

    override suspend fun proponer(cambio: CambioPropuesto): ResultadoPropuesta {
        val anterior = valorActual(cambio)
        if (anterior == cambio.valorNuevo) return ResultadoPropuesta.SinCambios
        if (!esMenosRestrictivo(cambio)) {
            aplicar(cambio)
            lista.update { l -> l.filterNot { mismoDestino(it, cambio) } }
            return ResultadoPropuesta.AplicadoAhora
        }
        val aplicaEn = proximaMedianoche()
        val id = (lista.value.maxOfOrNull { it.id } ?: 0) + 1
        val nuevo = CambioPendiente(
            id, cambio.entidad, cambio.operacion, cambio.campo, anterior, cambio.valorNuevo,
            nombreApp(cambio), nombrePerfil = null, cambio.diaSemana, reloj.ahora(), aplicaEn,
        )
        lista.update { l -> l.filterNot { mismoDestino(it, cambio) } + nuevo }
        return ResultadoPropuesta.Programado(id, aplicaEn)
    }

    override fun pendientes(): Flow<List<CambioPendiente>> = lista

    override suspend fun cancelar(id: Long) = lista.update { l -> l.filterNot { it.id == id } }

    override suspend fun aplicarVencidos(): Int {
        val vencidos = lista.value.filter { it.aplicaEn <= reloj.ahora() }
        vencidos.forEach { p ->
            // El pendiente guarda el nombre de la app (como la vista de Room); aquí se recupera su id.
            val app = catalogo.apps.firstOrNull { it.nombre == p.nombreApp }?.id
            aplicar(CambioPropuesto(p.entidad, p.operacion, p.campo, p.valorNuevo, aplicacionId = app, diaSemana = p.diaSemana))
        }
        lista.update { l -> l - vencidos.toSet() }
        return vencidos.size
    }

    private suspend fun valorActual(c: CambioPropuesto): String? = when (c.entidad) {
        EntidadCambio.LIMITE_DIARIO ->
            c.aplicacionId?.let { app -> c.diaSemana?.let { dia -> limites.minutosLimite(app, dia)?.toString() } }
        EntidadCambio.CONFIGURACION -> configuracion.leer().let { conf ->
            when (c.campo) {
                AplicadorConfiguracion.MODO_ESTRICTO -> conf.modoEstricto.toString()
                AplicadorConfiguracion.ESCALA_GRISES -> conf.escalaGrises.toString()
                else -> null
            }
        }
        else -> null
    }

    private suspend fun esMenosRestrictivo(c: CambioPropuesto): Boolean {
        val anterior = valorActual(c)
        return when (c.entidad) {
            EntidadCambio.LIMITE_DIARIO -> {
                val antes = anterior?.toIntOrNull()
                val despues = c.valorNuevo?.toIntOrNull()
                when {
                    despues == null -> antes != null // quitar un límite relaja
                    antes == null -> false // agregar un límite restringe
                    else -> despues > antes
                }
            }
            EntidadCambio.CONFIGURACION -> anterior.toBoolean() && !c.valorNuevo.toBoolean() // apagar relaja
            else -> true
        }
    }

    private fun aplicar(c: CambioPropuesto) {
        when (c.entidad) {
            EntidadCambio.LIMITE_DIARIO -> {
                val app = c.aplicacionId ?: return
                val dia = c.diaSemana ?: return
                limites.fijar(app, dia, c.valorNuevo?.toIntOrNull())
            }
            EntidadCambio.CONFIGURACION -> configuracion.configuracion.update { conf ->
                when (c.campo) {
                    AplicadorConfiguracion.MODO_ESTRICTO -> conf.copy(modoEstricto = c.valorNuevo.toBoolean())
                    AplicadorConfiguracion.ESCALA_GRISES -> conf.copy(escalaGrises = c.valorNuevo.toBoolean())
                    else -> conf
                }
            }
            else -> Unit
        }
    }

    private suspend fun nombreApp(c: CambioPropuesto) = c.aplicacionId?.let { catalogo.app(it)?.nombre }

    private suspend fun mismoDestino(p: CambioPendiente, c: CambioPropuesto) =
        p.entidad == c.entidad && p.campo == c.campo && p.diaSemana == c.diaSemana && p.nombreApp == nombreApp(c)

    private fun proximaMedianoche(): Instant =
        reloj.ahoraLocal().toLocalDate().plusDays(1).atStartOfDay(reloj.zona()).toInstant()
}
