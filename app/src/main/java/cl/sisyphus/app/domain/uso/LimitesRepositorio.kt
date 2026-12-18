package cl.sisyphus.app.domain.uso

import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.database.limites.LimiteDiarioDao
import cl.sisyphus.app.core.model.LimiteApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ámbito: Alvaro (provisional). Límites desde `limite_diario`. El consumo queda en `null` ("sin datos") porque
 * `registro_uso` y el ContadorLimites son de Alvaro.
 */
class LimitesRepositorio(private val dao: LimiteDiarioDao) : LimitesContract {
    override fun limitesDelDia(dia: Int): Flow<List<LimiteApp>> =
        dao.observarDelDia(dia).map { filas -> filas.map { LimiteApp(it.aplicacionId, it.nombre, it.minutos, null) } }

    override suspend fun minutosLimite(aplicacionId: Long, dia: Int): Int? = dao.limite(aplicacionId, dia)?.minutos
}
