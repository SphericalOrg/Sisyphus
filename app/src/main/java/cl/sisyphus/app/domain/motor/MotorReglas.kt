package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.ReglaApp
import cl.sisyphus.app.core.model.TipoFriccion
import java.time.Instant

/** Por qué se restringe una app. Felipe elige la pantalla según la causa (wireframe 6). */
enum class Causa { BLOQUE, LIMITE_DIARIO, MODO_ESTRICTO }

sealed interface Decision {
    val severidad: Int

    data object Permitir : Decision {
        override val severidad = 0
    }

    data class Friccion(val tipo: TipoFriccion, val causa: Causa, val ocurrenciaId: Long?) : Decision {
        override val severidad = 1
    }

    /** [disponibleDesde] = `null` cuando no hay una hora conocida (modo estricto sin tiempo libre próximo). */
    data class Bloquear(val causa: Causa, val disponibleDesde: Instant?, val ocurrenciaId: Long? = null) : Decision {
        override val severidad = 2
    }
}

/** Un bloque activo con todo lo que el motor necesita (sale de ocurrencia_bloque + perfil + excepciones). */
data class BloqueActivo(
    val ocurrenciaId: Long,
    val fin: Instant,
    val esUsoLibre: Boolean,
    val nivelPorDefecto: NivelRestriccion,
    val reglas: Map<Long, ReglaApp>,
    val excepciones: Set<Long>,
)

data class ContextoEvaluacion(
    val app: AppInfo,
    val esSisyphus: Boolean,
    val ahora: Instant,
    val bloquesActivos: List<BloqueActivo>,
    val consumoHoyMin: Int,
    val consumoEnBloqueMin: Map<Long, Int>,
    /** Límite diario del día de la semana; `null` = sin límite. */
    val limiteHoyMin: Int?,
    /** Fin de una autorización vigente (fricción superada o +1 minuto); `null` si no hay. */
    val autorizadaHasta: Instant?,
    val modoEstricto: Boolean,
    /** Próximo 00:00 local: cuándo se reinicia el límite diario. */
    val mananaALas0000: Instant,
    /** Inicio del próximo bloque de tiempo libre, si lo hay (para "disponible de nuevo a las …"). */
    val proximoTiempoLibre: Instant?,
)

/**
 * Ámbito: Francisco. Motor de reglas (plan general §5.1, RF-18, D2, D14). Función pura: sin Android, sin BD, sin
 * reloj. El ObservadorVentanas arma el [ContextoEvaluacion] y entrega la [Decision] al Presentador de Felipe.
 *
 * Precedencia: app esencial o Sisyphus > autorización vigente > **lo más restrictivo** entre límite diario, bloques y
 * modo estricto. El tiempo libre suspende bloques y modo estricto, pero **no** el límite diario (CU-12 5a).
 */
object MotorReglas {
    fun evaluar(c: ContextoEvaluacion): Decision {
        if (c.app.esEsencial || c.esSisyphus) return Decision.Permitir // CU-06 2a, RNF-07
        if (c.autorizadaHasta != null && c.autorizadaHasta > c.ahora) return Decision.Permitir

        val candidatas = mutableListOf<Decision>()

        // 1) Límite diario: siempre, incluso en tiempo libre.
        if (c.limiteHoyMin != null && c.consumoHoyMin >= c.limiteHoyMin) {
            candidatas += Decision.Bloquear(Causa.LIMITE_DIARIO, c.mananaALas0000)
        }

        // 2) Bloques. D14: un bloque de tiempo libre solo libera si TODOS los activos lo son.
        val restrictivos = c.bloquesActivos.filterNot { it.esUsoLibre }
        for (b in restrictivos) {
            if (c.app.id in b.excepciones) continue // RF-06
            val regla = b.reglas[c.app.id]
            when (regla?.nivel ?: b.nivelPorDefecto) {
                NivelRestriccion.PERMITIDA -> Unit
                NivelRestriccion.FRICCION ->
                    candidatas += Decision.Friccion(regla?.tipoFriccion ?: TipoFriccion.ESPERA, Causa.BLOQUE, b.ocurrenciaId)
                NivelRestriccion.LIMITE_TIEMPO -> {
                    // Sin minutos definidos se trata como 0: bloqueada (P16).
                    val limite = regla?.limiteMinutos ?: 0
                    if ((c.consumoEnBloqueMin[b.ocurrenciaId] ?: 0) >= limite) {
                        candidatas += Decision.Bloquear(Causa.BLOQUE, b.fin, b.ocurrenciaId)
                    }
                }
                NivelRestriccion.BLOQUEO_TOTAL -> candidatas += Decision.Bloquear(Causa.BLOQUE, b.fin, b.ocurrenciaId)
            }
        }

        // 3) Modo estricto: "bloquea tus apps restringidas todo el día, salvo en tiempo libre" (wireframe Ajustes, P15).
        val enTiempoLibre = c.bloquesActivos.isNotEmpty() && restrictivos.isEmpty()
        if (c.modoEstricto && c.app.restringida && !enTiempoLibre) {
            candidatas += Decision.Bloquear(Causa.MODO_ESTRICTO, c.proximoTiempoLibre)
        }

        // 4) Gana lo más restrictivo. Entre dos bloqueos se informa el que libera más tarde (null = sin hora: el peor).
        val peor = candidatas.maxOfOrNull { it.severidad } ?: return Decision.Permitir
        val empatadas = candidatas.filter { it.severidad == peor }
        return if (peor == 2) {
            empatadas.filterIsInstance<Decision.Bloquear>().maxBy { it.disponibleDesde ?: Instant.MAX }
        } else {
            empatadas.first()
        }
    }
}
