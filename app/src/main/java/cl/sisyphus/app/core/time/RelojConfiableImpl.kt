package cl.sisyphus.app.core.time

import java.time.Instant
import java.time.ZoneId

/** Lecturas del sistema que necesita el reloj. Se separan para poder probarlo con valores falsos. */
interface FuenteTiempo {
    /** Hora de pared (la que el usuario puede cambiar). */
    fun paredMs(): Long

    /** Milisegundos desde el arranque; monótono, el usuario no lo puede cambiar (`SystemClock.elapsedRealtime`). */
    fun transcurridoMs(): Long

    /** Número de arranques del teléfono (`Settings.Global.BOOT_COUNT`). Cambia en cada reinicio. */
    fun conteoArranques(): Int

    /** `Settings.Global.AUTO_TIME == 1`. */
    fun horaAutomatica(): Boolean

    fun zona(): ZoneId
}

/** Par (hora de pared, tiempo transcurrido) tomado en un momento en que la hora se consideró correcta. */
data class Ancla(
    val paredMs: Long,
    val transcurridoMs: Long,
    val conteoArranques: Int,
    val conHoraAutomatica: Boolean,
)

interface AlmacenAncla {
    fun leer(): Ancla?

    fun guardar(ancla: Ancla)
}

/**
 * Implementación del reloj confiable (plan general §5.3).
 *
 * - Dentro de un mismo arranque: `ahora = ancla.pared + (transcurrido − ancla.transcurrido)`. Cambiar la hora de
 *   pared no lo mueve.
 * - Tras un reinicio el tiempo transcurrido vuelve a cero, así que se toma un ancla nueva. Con hora automática se usa
 *   la hora de pared. Sin hora automática no hay referencia confiable: se usa la hora de pared, pero **nunca antes**
 *   que la última hora conocida (decisión P4: el adelanto de reloj tras reiniciar con hora manual queda abierto).
 * - [reanclar] se llama cuando llega `ACTION_TIME_CHANGED` y la hora automática está activa (la red corrigió la hora).
 */
class RelojConfiableImpl(
    private val fuente: FuenteTiempo,
    private val almacen: AlmacenAncla,
) : RelojConfiable {
    @Volatile
    private var ancla: Ancla? = null
    private val candado = Any()

    override fun ahora(): Instant {
        val a = anclaVigente()
        return Instant.ofEpochMilli(a.paredMs + (fuente.transcurridoMs() - a.transcurridoMs))
    }

    override fun zona(): ZoneId = fuente.zona()

    override fun esConfiable(): Boolean = anclaVigente().conHoraAutomatica

    /** Toma un ancla nueva con la hora de pared actual, solo si la hora automática está activada. */
    fun reanclar(): Boolean {
        if (!fuente.horaAutomatica()) return false
        synchronized(candado) { fijar(fuente.paredMs()) }
        return true
    }

    private fun anclaVigente(): Ancla {
        ancla?.let { if (it.conteoArranques == fuente.conteoArranques()) return it }
        synchronized(candado) {
            val guardada = ancla ?: almacen.leer()
            if (guardada != null && guardada.conteoArranques == fuente.conteoArranques()) {
                ancla = guardada
                return guardada
            }
            val pared = fuente.paredMs()
            val inicio = if (fuente.horaAutomatica() || guardada == null) pared else maxOf(pared, guardada.paredMs)
            return fijar(inicio)
        }
    }

    private fun fijar(paredMs: Long): Ancla {
        val nueva = Ancla(paredMs, fuente.transcurridoMs(), fuente.conteoArranques(), fuente.horaAutomatica())
        almacen.guardar(nueva)
        ancla = nueva
        return nueva
    }
}
