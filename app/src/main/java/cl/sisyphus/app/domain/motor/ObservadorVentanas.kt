package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.contracts.OcurrenciasContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Instant
import kotlinx.coroutines.flow.first

/**
 * Consumo de uso de apps. Ámbito: Alvaro (UsageStatsManager, RF-12/13). Mientras no exista, el prototipo usa
 * [SinConsumo] (decisión P23): sin consumo, el límite diario solo bloquea cuando es 0 h.
 */
interface ConsumoContract {
    suspend fun minutosHoy(aplicacionId: Long): Int

    suspend fun minutosEnBloque(aplicacionId: Long, ocurrenciaId: Long): Int
}

object SinConsumo : ConsumoContract {
    override suspend fun minutosHoy(aplicacionId: Long) = 0

    override suspend fun minutosEnBloque(aplicacionId: Long, ocurrenciaId: Long) = 0
}

/** Autorizaciones vigentes (fricción superada, +1 minuto). Ámbito: Felipe (CU-07/08). */
fun interface AutorizacionesContract {
    suspend fun autorizadaHasta(aplicacionId: Long): Instant?
}

/**
 * Ámbito: Francisco. Arma el [ContextoEvaluacion] cuando el servicio de accesibilidad ve una app en primer plano y
 * le pide la [Decision] al [MotorReglas]. No toca Android: se prueba completo en la JVM.
 */
class ObservadorVentanas(
    private val paqueteSisyphus: String,
    private val catalogo: CatalogoContract,
    private val ocurrencias: OcurrenciasContract,
    private val perfiles: PerfilesContract,
    private val calendario: CalendarioContract,
    private val limites: LimitesContract,
    private val configuracion: ConfiguracionContract,
    private val reloj: RelojConfiable,
    private val consumo: ConsumoContract = SinConsumo,
    private val autorizaciones: AutorizacionesContract = AutorizacionesContract { null },
) {
    /** `null` si la app no está en el catálogo (no se restringe lo que no se conoce, RF-02). */
    suspend fun evaluar(paquete: String): Decision? {
        if (paquete == paqueteSisyphus) return Decision.Permitir
        val app = catalogo.appPorPaquete(paquete) ?: return null
        val ahora = reloj.ahora()
        val hoy = reloj.ahoraLocal()
        val activas = ocurrencias.activasEn(ahora).first()
        val bloques = activas.map { o ->
            val perfil = o.perfilId?.let { perfiles.perfil(it) }
            BloqueActivo(
                ocurrenciaId = o.id,
                fin = o.fin,
                esUsoLibre = o.esUsoLibre,
                nivelPorDefecto = perfil?.nivelPorDefecto ?: NivelRestriccion.PERMITIDA,
                reglas = o.perfilId?.let { perfiles.reglasDe(it) }.orEmpty(),
                excepciones = calendario.excepcionesDe(o.eventoId),
            )
        }
        val config = configuracion.observar().first()
        val contexto = ContextoEvaluacion(
            app = app,
            esSisyphus = false,
            ahora = ahora,
            bloquesActivos = bloques,
            consumoHoyMin = consumo.minutosHoy(app.id),
            consumoEnBloqueMin = activas.associate { it.id to consumo.minutosEnBloque(app.id, it.id) },
            limiteHoyMin = limites.minutosLimite(app.id, hoy.dayOfWeek.value),
            autorizadaHasta = autorizaciones.autorizadaHasta(app.id),
            modoEstricto = config.modoEstricto,
            mananaALas0000 = hoy.toLocalDate().plusDays(1).atStartOfDay(reloj.zona()).toInstant(),
            proximoTiempoLibre = activas.firstOrNull { it.esUsoLibre }?.inicio
                ?: ocurrencias.siguienteDespuesDe(ahora).first()?.takeIf { it.esUsoLibre }?.inicio,
        )
        return MotorReglas.evaluar(contexto)
    }
}
