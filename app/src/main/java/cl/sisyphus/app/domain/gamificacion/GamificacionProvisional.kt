package cl.sisyphus.app.domain.gamificacion

import cl.sisyphus.app.core.contracts.GamificacionContract
import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.core.model.EstadoRocky
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Ámbito: Felipe (provisional). Valores fijos del wireframe ("Rocky va subiendo", racha de 5 días) hasta que
 * existan EvaluadorDia, MotorRacha y la tabla `progreso`.
 */
class GamificacionProvisional(
    inicial: EstadoGamificacion = EstadoInicial,
) : GamificacionContract {
    val estado = MutableStateFlow(inicial)

    override fun estado(): Flow<EstadoGamificacion> = estado

    companion object {
        internal val EstadoInicial = EstadoGamificacion(
            rachaActual = 5,
            rachaMaxima = 9,
            estadoRocky = EstadoRocky.SUBE,
            titulo = "Rocky va subiendo",
            mensaje = "Vas cumpliendo tus reglas.",
        )
    }
}
