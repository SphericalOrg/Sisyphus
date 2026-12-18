package cl.sisyphus.app.domain.motor

import java.time.Instant

/**
 * Ámbito: Francisco. Abstracción de `AlarmManager` para que el planificador y el gestor de cambios se prueben en la
 * JVM. La implementación real (`setExactAndAllowWhileIdle`) está en `service/alarmas`.
 */
interface ProgramadorAlarmas {
    fun programarInicio(ocurrenciaId: Long, en: Instant)

    fun programarFin(ocurrenciaId: Long, en: Instant)

    fun cancelarOcurrencia(ocurrenciaId: Long)

    /** Una sola alarma para el próximo `cambio_programado` que vence. `null` la cancela. */
    fun programarCambios(en: Instant?)
}

/** Reacciones al empezar o terminar un bloque. Felipe engancha aquí el barrido de notificaciones y la evaluación. */
interface ObservadorBloques {
    suspend fun alIniciar(ocurrenciaId: Long) {}

    suspend fun alTerminar(ocurrenciaId: Long) {}
}

/** Programador que solo registra lo pedido: para pruebas y mientras no hay teléfono. */
class ProgramadorAlarmasEnMemoria : ProgramadorAlarmas {
    val inicios = mutableMapOf<Long, Instant>()
    val fines = mutableMapOf<Long, Instant>()
    var cambios: Instant? = null

    override fun programarInicio(ocurrenciaId: Long, en: Instant) {
        inicios[ocurrenciaId] = en
    }

    override fun programarFin(ocurrenciaId: Long, en: Instant) {
        fines[ocurrenciaId] = en
    }

    override fun cancelarOcurrencia(ocurrenciaId: Long) {
        inicios.remove(ocurrenciaId)
        fines.remove(ocurrenciaId)
    }

    override fun programarCambios(en: Instant?) {
        cambios = en
    }
}
