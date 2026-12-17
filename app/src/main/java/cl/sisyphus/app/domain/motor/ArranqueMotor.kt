package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.contracts.GestorCambios

/**
 * Ámbito: Francisco. Respaldo de las alarmas (plan personal §9, riesgo Doze): cada vez que la app se abre, el
 * teléfono reinicia o llega una alarma, se ponen al día las ocurrencias y los cambios vencidos.
 */
class ArranqueMotor(
    private val planificador: PlanificadorBloques,
    private val gestor: GestorCambios,
    private val integridad: EvaluadorIntegridad? = null,
) {
    suspend fun ponerAlDia() {
        gestor.aplicarVencidos()
        planificador.materializar()
        planificador.sincronizarEstados()
        integridad?.evaluar() // P34
    }

    /** Tras abrir o cerrar un período sin datos (p. ej. al volver a la app con el permiso apagado). */
    suspend fun evaluarIntegridad() {
        integridad?.evaluar()
    }

    /**
     * Tras reiniciar el teléfono o cambiar la hora: AlarmManager perdió (o tiene corridas) todas las alarmas, así que
     * se vuelven a programar desde la BD (plan personal §5.4).
     */
    suspend fun reprogramarTodo() {
        ponerAlDia()
        planificador.reprogramarAlarmas()
    }
}
