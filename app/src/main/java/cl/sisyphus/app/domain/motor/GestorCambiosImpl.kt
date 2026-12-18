package cl.sisyphus.app.domain.motor

import android.util.Log
import androidx.room.withTransaction
import cl.sisyphus.app.core.contracts.AplicadorCambio
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.database.motor.CambioProgramadoEntity
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EstadoCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.Previsualizacion
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Cuándo entra en vigor un cambio menos restrictivo (F5 / D4): a las 00:00 del día siguiente, pero nunca antes de
 * [minimo] desde la solicitud. Con 12 h, un cambio pedido después del mediodía queda para **pasado mañana**
 * (ver decisión P13: choca con el texto "Se aplica mañana" del wireframe).
 */
class PoliticaEspera(val minimo: Duration = Duration.ofHours(12)) {
    fun aplicaEn(solicitado: Instant, zona: ZoneId): Instant {
        var medianoche = solicitado.atZone(zona).toLocalDate().plusDays(1).atStartOfDay(zona)
        while (Duration.between(solicitado, medianoche.toInstant()) < minimo) medianoche = medianoche.plusDays(1)
        return medianoche.toInstant()
    }
}

/**
 * Ámbito: Francisco. Gestor de cambios protegidos (RF-14, CU-13, plan personal §3.2).
 *
 * Decide *cuándo* se aplica un cambio; el *cómo* lo pone el [AplicadorCambio] del dueño de la tabla (F3).
 */
class GestorCambiosImpl(
    private val db: SisyphusDatabase,
    aplicadores: List<AplicadorCambio>,
    private val reloj: RelojConfiable,
    private val alarmas: ProgramadorAlarmas,
    private val catalogo: CatalogoContract,
    private val perfiles: PerfilesContract,
    private val politica: PoliticaEspera = PoliticaEspera(),
) : GestorCambios {
    private val dao = db.cambioProgramadoDao()
    private val aplicadores = aplicadores.associateBy { it.entidad }

    private fun aplicadorDe(c: CambioPropuesto) =
        requireNotNull(aplicadores[c.entidad]) { "No hay AplicadorCambio para ${c.entidad}" }

    override suspend fun proponer(cambio: CambioPropuesto): ResultadoPropuesta {
        val aplicador = aplicadorDe(cambio)
        val actual = aplicador.valorActual(cambio)
        if (cambio.operacion != OperacionCambio.ELIMINAR && actual == cambio.valorNuevo) return ResultadoPropuesta.SinCambios

        if (!aplicador.esMenosRestrictivo(cambio)) {
            // Más restrictivo o igual: se aplica ya y anula cualquier pendiente del mismo dato (P12).
            db.withTransaction {
                cancelarPendienteDelMismoDato(cambio)
                aplicador.aplicar(cambio)
            }
            reprogramarAlarma()
            return ResultadoPropuesta.AplicadoAhora
        }

        val ahora = reloj.ahora()
        val aplicaEn = politica.aplicaEn(ahora, reloj.zona())
        val id = db.withTransaction {
            cancelarPendienteDelMismoDato(cambio) // uno nuevo reemplaza al anterior
            dao.insertar(
                CambioProgramadoEntity(
                    entidad = cambio.entidad,
                    operacion = cambio.operacion,
                    perfilId = cambio.perfilId,
                    aplicacionId = cambio.aplicacionId,
                    diaSemana = cambio.diaSemana,
                    campo = cambio.campo,
                    valorAnterior = actual,
                    valorNuevo = cambio.valorNuevo,
                    solicitadoEn = ahora.toEpochMilli(),
                    aplicaEn = aplicaEn.toEpochMilli(),
                ),
            )
        }
        reprogramarAlarma()
        return ResultadoPropuesta.Programado(id, aplicaEn)
    }

    override suspend fun previsualizar(cambio: CambioPropuesto): Previsualizacion {
        val menos = aplicadorDe(cambio).esMenosRestrictivo(cambio)
        return Previsualizacion(menos, if (menos) politica.aplicaEn(reloj.ahora(), reloj.zona()) else null)
    }

    override fun pendientes(): Flow<List<CambioPendiente>> = dao.observarPendientes().map { filas ->
        filas.map { f ->
            CambioPendiente(
                id = f.id,
                entidad = f.entidad,
                operacion = f.operacion,
                campo = f.campo,
                valorAnterior = f.valorAnterior,
                valorNuevo = f.valorNuevo,
                nombreApp = f.aplicacionId?.let { catalogo.app(it)?.nombre },
                nombrePerfil = f.perfilId?.let { perfiles.perfil(it)?.nombre },
                diaSemana = f.diaSemana,
                solicitadoEn = Instant.ofEpochMilli(f.solicitadoEn),
                aplicaEn = Instant.ofEpochMilli(f.aplicaEn),
            )
        }
    }

    override suspend fun cancelar(id: Long) {
        dao.cerrar(id, EstadoCambio.CANCELADO)
        reprogramarAlarma()
    }

    override suspend fun aplicarVencidos(): Int {
        var aplicados = 0
        for (f in dao.vencidos(reloj.ahora().toEpochMilli())) {
            val cambio = CambioPropuesto(f.entidad, f.operacion, f.campo, f.valorNuevo, f.perfilId, f.aplicacionId, f.diaSemana)
            try {
                db.withTransaction {
                    aplicadorDe(cambio).aplicar(cambio)
                    dao.cerrar(f.id, EstadoCambio.APLICADO)
                }
                aplicados++
            } catch (e: Exception) {
                // CU-13 4a: se conserva el último estado válido; el pendiente queda para el próximo intento.
                Log.w("GestorCambios", "No se pudo aplicar el cambio ${f.id}", e)
            }
        }
        reprogramarAlarma()
        return aplicados
    }

    private suspend fun cancelarPendienteDelMismoDato(c: CambioPropuesto) {
        dao.pendienteDelMismoDato(c.entidad.name, c.campo, c.perfilId, c.aplicacionId, c.diaSemana)
            ?.let { dao.cerrar(it.id, EstadoCambio.CANCELADO) }
    }

    /** Si queda un pendiente vencido (su aplicador falló), se reintenta en 15 min en vez de disparar en bucle. */
    private suspend fun reprogramarAlarma() {
        val ahora = reloj.ahora()
        val proximo = dao.proximoVencimiento()?.let(Instant::ofEpochMilli)
        alarmas.programarCambios(proximo?.let { if (it > ahora) it else ahora.plus(REINTENTO) })
    }

    companion object {
        val REINTENTO: Duration = Duration.ofMinutes(15)
    }
}
