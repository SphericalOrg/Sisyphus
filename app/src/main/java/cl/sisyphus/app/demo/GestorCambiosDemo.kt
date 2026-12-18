package cl.sisyphus.app.demo

import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.fakes.FakeCatalogo
import cl.sisyphus.app.core.contracts.fakes.FakeConfiguracion
import cl.sisyphus.app.core.contracts.fakes.FakeLimites
import cl.sisyphus.app.core.contracts.fakes.FakePerfiles
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.Previsualizacion
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import cl.sisyphus.app.domain.perfiles.AplicadorPerfil
import cl.sisyphus.app.domain.perfiles.AplicadorPerfilApp
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Versión en memoria de la regla de cambios protegidos (RF-14, CU-13) para la demo. Lo más restrictivo se aplica al
 * instante y lo menos restrictivo queda programado para la medianoche, reemplazando un pendiente con el mismo
 * destino, igual que `GestorCambiosImpl`. Cubre límites diarios, Ajustes y perfiles.
 */
class GestorCambiosDemo(
    private val reloj: RelojConfiable,
    private val catalogo: FakeCatalogo,
    private val limites: FakeLimites,
    private val configuracion: FakeConfiguracion,
    inicial: List<CambioPendiente> = emptyList(),
    private val perfiles: FakePerfiles? = null,
    private val perfilEnUso: (Long) -> Boolean = { false },
) : GestorCambios {
    private val lista = MutableStateFlow(inicial)

    override suspend fun previsualizar(cambio: CambioPropuesto) =
        if (esMenosRestrictivo(cambio)) Previsualizacion(true, proximaMedianoche()) else Previsualizacion(false, null)

    override suspend fun proponer(cambio: CambioPropuesto): ResultadoPropuesta {
        val anterior = valorActual(cambio)
        if (cambio.operacion != OperacionCambio.ELIMINAR && anterior == cambio.valorNuevo) return ResultadoPropuesta.SinCambios
        if (!esMenosRestrictivo(cambio)) {
            aplicar(cambio)
            lista.update { l -> l.filterNot { mismoDestino(it, cambio) } }
            return ResultadoPropuesta.AplicadoAhora
        }
        val aplicaEn = proximaMedianoche()
        val id = (lista.value.maxOfOrNull { it.id } ?: 0) + 1
        val nuevo = CambioPendiente(
            id, cambio.entidad, cambio.operacion, cambio.campo, anterior, cambio.valorNuevo,
            nombreApp(cambio), nombrePerfil(cambio), cambio.diaSemana, reloj.ahora(), aplicaEn,
        )
        lista.update { l -> l.filterNot { mismoDestino(it, cambio) } + nuevo }
        return ResultadoPropuesta.Programado(id, aplicaEn)
    }

    override fun pendientes(): Flow<List<CambioPendiente>> = lista

    override suspend fun cancelar(id: Long) = lista.update { l -> l.filterNot { it.id == id } }

    override suspend fun aplicarVencidos(): Int {
        val vencidos = lista.value.filter { it.aplicaEn <= reloj.ahora() }
        vencidos.forEach { p ->
            val app = catalogo.apps.firstOrNull { it.nombre == p.nombreApp }?.id
            val perfil = perfiles?.perfiles?.value?.firstOrNull { it.nombre == p.nombrePerfil }?.id
            aplicar(
                CambioPropuesto(
                    p.entidad, p.operacion, p.campo, p.valorNuevo,
                    perfilId = perfil, aplicacionId = app, diaSemana = p.diaSemana,
                ),
            )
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
                AplicadorConfiguracion.PERFIL_PREDETERMINADO -> conf.perfilPredeterminadoId.toString()
                else -> null
            }
        }
        EntidadCambio.PERFIL_APP -> {
            val p = c.perfilId
            val a = c.aplicacionId
            if (p == null || a == null || perfiles == null) null
            else when (c.campo) {
                AplicadorPerfilApp.CAMPO_NIVEL -> perfiles.nivelEfectivo(p, a).name
                AplicadorPerfilApp.CAMPO_LIMITE -> perfiles.regla(p, a)?.limiteMinutos?.toString()
                else -> null
            }
        }
        EntidadCambio.PERFIL -> {
            val p = c.perfilId?.let { perfiles?.perfil(it) }
            when (c.campo) {
                AplicadorPerfil.CAMPO_PERFIL -> p?.nombre
                AplicadorPerfil.CAMPO_NIVEL_DEFECTO -> p?.nivelPorDefecto?.name
                else -> null
            }
        }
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
            EntidadCambio.CONFIGURACION -> when (c.campo) {
                AplicadorConfiguracion.PERFIL_PREDETERMINADO -> {
                    val antesId = anterior?.toLongOrNull() ?: return true
                    val nuevoId = c.valorNuevo?.toLongOrNull() ?: return true
                    val antes = perfiles?.perfil(antesId)?.nivelPorDefecto ?: return true
                    val despues = perfiles.perfil(nuevoId)?.nivelPorDefecto ?: return true
                    despues < antes
                }
                else -> anterior.toBoolean() && !c.valorNuevo.toBoolean() // apagar relaja
            }
            EntidadCambio.PERFIL_APP -> {
                val p = c.perfilId ?: return true
                val a = c.aplicacionId ?: return true
                val repo = perfiles ?: return true
                val actual = repo.nivelEfectivo(p, a)
                when {
                    c.operacion == OperacionCambio.ELIMINAR -> repo.perfil(p)!!.nivelPorDefecto < actual
                    c.campo == AplicadorPerfilApp.CAMPO_NIVEL -> NivelRestriccion.valueOf(c.valorNuevo!!) < actual
                    c.campo == AplicadorPerfilApp.CAMPO_LIMITE -> {
                        val antes = repo.regla(p, a)?.limiteMinutos ?: return false
                        (c.valorNuevo?.toInt() ?: Int.MAX_VALUE) > antes
                    }
                    else -> true
                }
            }
            EntidadCambio.PERFIL -> {
                val id = c.perfilId ?: return true
                val repo = perfiles ?: return true
                when {
                    c.operacion == OperacionCambio.ELIMINAR -> perfilEnUso(id)
                    c.campo == AplicadorPerfil.CAMPO_NIVEL_DEFECTO ->
                        NivelRestriccion.valueOf(c.valorNuevo!!) < repo.perfil(id)!!.nivelPorDefecto
                    else -> true
                }
            }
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
                    AplicadorConfiguracion.PERFIL_PREDETERMINADO ->
                        c.valorNuevo?.toLongOrNull()?.let { conf.copy(perfilPredeterminadoId = it) } ?: conf
                    else -> conf
                }
            }
            EntidadCambio.PERFIL_APP -> {
                val p = c.perfilId ?: return
                val a = c.aplicacionId ?: return
                val repo = perfiles ?: return
                when {
                    c.operacion == OperacionCambio.ELIMINAR -> repo.eliminarRegla(p, a)
                    c.campo == AplicadorPerfilApp.CAMPO_NIVEL ->
                        repo.aplicarNivel(p, a, NivelRestriccion.valueOf(c.valorNuevo!!))
                    c.campo == AplicadorPerfilApp.CAMPO_LIMITE ->
                        repo.aplicarLimite(p, a, c.valorNuevo?.toIntOrNull())
                }
            }
            EntidadCambio.PERFIL -> {
                val id = c.perfilId ?: return
                val repo = perfiles ?: return
                when {
                    c.operacion == OperacionCambio.ELIMINAR -> repo.eliminarPerfil(id)
                    c.campo == AplicadorPerfil.CAMPO_NIVEL_DEFECTO ->
                        repo.aplicarNivelPorDefecto(id, NivelRestriccion.valueOf(c.valorNuevo!!))
                }
            }
        }
    }

    private suspend fun nombreApp(c: CambioPropuesto) = c.aplicacionId?.let { catalogo.app(it)?.nombre }

    private suspend fun nombrePerfil(c: CambioPropuesto) = c.perfilId?.let { perfiles?.perfil(it)?.nombre }

    private suspend fun mismoDestino(p: CambioPendiente, c: CambioPropuesto) =
        p.entidad == c.entidad && p.campo == c.campo && p.diaSemana == c.diaSemana &&
            p.nombreApp == nombreApp(c) && p.nombrePerfil == nombrePerfil(c)

    private fun proximaMedianoche(): Instant =
        reloj.ahoraLocal().toLocalDate().plusDays(1).atStartOfDay(reloj.zona()).toInstant()
}
