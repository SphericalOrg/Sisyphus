package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.OcurrenciasContract
import cl.sisyphus.app.core.database.motor.ConfiguracionDao
import cl.sisyphus.app.core.database.motor.ConfiguracionEntity
import cl.sisyphus.app.core.database.motor.OcurrenciaBloqueEntity
import cl.sisyphus.app.core.database.motor.OcurrenciaDao
import cl.sisyphus.app.core.database.motor.OcurrenciaDetalleFila
import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.Ocurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.ResultadoBloque
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Ámbito: Francisco. Implementación de los contratos de lectura del motor sobre Room.

class OcurrenciasRepositorio(private val dao: OcurrenciaDao) : OcurrenciasContract {
    override fun activasEn(instante: Instant): Flow<List<OcurrenciaConDetalle>> =
        dao.observarActivasEn(instante.toEpochMilli()).map { filas -> filas.map { it.aDominio() } }

    override fun siguienteDespuesDe(instante: Instant): Flow<OcurrenciaConDetalle?> =
        dao.observarSiguienteDespuesDe(instante.toEpochMilli()).map { it?.aDominio() }

    override suspend fun porId(id: Long): OcurrenciaConDetalle? = dao.detallePorId(id)?.aDominio()

    override fun terminadasSinEvaluar(): Flow<List<Ocurrencia>> =
        dao.observarTerminadasSinEvaluar().map { filas -> filas.map { it.aDominio() } }

    override suspend fun registrarResultado(id: Long, resultado: ResultadoBloque, motivo: String?, evaluadoEn: Instant) {
        check(dao.registrarResultado(id, resultado, motivo, evaluadoEn.toEpochMilli()) == 1) { "Ocurrencia $id no existe" }
    }
}

class ConfiguracionRepositorio(private val dao: ConfiguracionDao) : ConfiguracionContract {
    override fun observar(): Flow<Configuracion> = dao.observar().map { it.aDominio() }

    override suspend fun leer(): Configuracion = dao.leer().aDominio()
}

internal fun OcurrenciaDetalleFila.aDominio() = OcurrenciaConDetalle(
    id = id,
    eventoId = eventoId,
    titulo = titulo,
    perfilId = perfilId,
    perfilNombre = perfilNombre,
    perfilIcono = perfilIcono,
    inicio = Instant.ofEpochMilli(inicio),
    fin = Instant.ofEpochMilli(fin),
    esUsoLibre = esUsoLibre,
    esInmediato = esInmediato,
    estado = estado,
    resultado = resultado,
    excepciones = excepciones,
)

internal fun OcurrenciaBloqueEntity.aDominio() = Ocurrencia(
    id = id,
    eventoId = eventoId,
    perfilId = perfilId,
    inicio = Instant.ofEpochMilli(inicio),
    fin = Instant.ofEpochMilli(fin),
    esUsoLibre = esUsoLibre,
    estado = estado,
    resultado = resultado,
)

internal fun ConfiguracionEntity.aDominio() = Configuracion(
    perfilPredeterminadoId = perfilPredeterminadoId,
    modoEstricto = modoEstricto,
    escalaGrises = escalaGrises,
    opacidadGris = opacidadGris,
    esperaFriccionSeg = esperaFriccionSeg,
    sesionAutorizadaMin = sesionAutorizadaMin,
    onboardingCompleto = onboardingCompleto,
)
