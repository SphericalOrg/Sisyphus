package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Duration
import java.time.Instant

/** Último latido del servicio de restricciones (en DataStore: es un valor técnico, no un dato del usuario). */
data class Latido(val en: Instant, val conteoArranques: Int)

/**
 * Última vez que terminó el proceso de Sisyphus (`ApplicationExitInfo`). [porUsuario] es `true` cuando el usuario lo
 * detuvo a propósito (Forzar detención, `REASON_USER_REQUESTED`), no cuando lo mató el sistema o una actualización.
 */
data class SalidaProceso(val en: Instant, val porUsuario: Boolean)

interface AlmacenLatido {
    suspend fun leer(): Latido?

    suspend fun guardar(latido: Latido)
}

/**
 * Ámbito: Francisco. Vigilante de integridad (proceso 3 del BPMN, RF-17). Detecta cuándo Sisyphus no pudo vigilar
 * y lo deja en `periodo_sin_datos`, para que Felipe no cuente esos tramos como cumplidos ni incumplidos.
 *
 * - El servicio llama a [latir] cada [intervalo].
 * - Al arrancar el servicio se llama a [alArrancar]: si el último latido es más viejo que [tolerancia], hubo un
 *   hueco. Si cambió el número de arranques el motivo es DISPOSITIVO_APAGADO; si el usuario forzó la detención,
 *   PERMISO_REVOCADO (P34); si no, SERVICIO_DETENIDO (lo mató el sistema).
 * - [permisoRevocado] / [permisoRestituido] abren y cierran un período PERMISO_REVOCADO (CU-09 4b).
 */
class VigilanteIntegridad(
    private val almacen: AlmacenLatido,
    private val reloj: RelojConfiable,
    private val periodos: PeriodosSinDatosRepositorio,
    private val conteoArranques: () -> Int,
    val intervalo: Duration = Duration.ofSeconds(60),
    private val tolerancia: Duration = Duration.ofMinutes(2),
    private val ultimaSalida: () -> SalidaProceso? = { null },
) {
    suspend fun latir() {
        almacen.guardar(Latido(reloj.ahora(), conteoArranques()))
    }

    /** Devuelve el motivo del hueco detectado, o `null` si no hubo. */
    suspend fun alArrancar(): MotivoSinDatos? {
        val ahora = reloj.ahora()
        val ultimo = almacen.leer()
        latir()
        if (ultimo == null) return null // primera vez
        if (Duration.between(ultimo.en, ahora) <= tolerancia) return null
        val salida = ultimaSalida()
        val motivo = when {
            ultimo.conteoArranques != conteoArranques() -> MotivoSinDatos.DISPOSITIVO_APAGADO
            // P34: Forzar detención después del último latido = el usuario desactivó Sisyphus.
            salida != null && salida.porUsuario && !salida.en.isBefore(ultimo.en) -> MotivoSinDatos.PERMISO_REVOCADO
            else -> MotivoSinDatos.SERVICIO_DETENIDO
        }
        periodos.reportar(ultimo.en, ahora, motivo)
        return motivo
    }

    suspend fun permisoRevocado() = periodos.abrir(reloj.ahora(), MotivoSinDatos.PERMISO_REVOCADO)

    suspend fun permisoRestituido() = periodos.cerrarAbierto(reloj.ahora())

    /**
     * Se llama al abrir la app. Si el servicio de accesibilidad está apagado y alguna vez latió, el permiso fue
     * revocado (CU-09 4b). Si nunca latió, el usuario aún no termina el Onboarding: no es un hueco.
     */
    suspend fun verificarPermiso(servicioActivo: Boolean) {
        if (servicioActivo) return
        // P34: el hueco empieza en el último latido, no al abrir la app (Forzar detención apaga el servicio en
        // silencio y el usuario puede tardar en volver).
        val ultimo = almacen.leer() ?: return
        periodos.abrir(minOf(ultimo.en, reloj.ahora()), MotivoSinDatos.PERMISO_REVOCADO)
    }
}
