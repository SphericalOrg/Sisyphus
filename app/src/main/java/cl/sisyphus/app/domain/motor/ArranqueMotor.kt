package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.contracts.GestorCambios

/**
 * Ámbito: Francisco. Respaldo de las alarmas (plan personal §9, riesgo Doze): cada vez que la app se abre, el
 * teléfono reinicia o llega una alarma, se ponen al día las ocurrencias y los cambios vencidos.
 */
class ArranqueMotor(
    private val planificador: PlanificadorBloques,
    private val gestor: GestorCambios,
) {
    suspend fun ponerAlDia() {
        gestor.aplicarVencidos()
        planificador.materializar()
        planificador.sincronizarEstados()
    }
}
