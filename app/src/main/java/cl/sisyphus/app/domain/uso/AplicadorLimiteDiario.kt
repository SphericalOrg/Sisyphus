package cl.sisyphus.app.domain.uso

import cl.sisyphus.app.core.contracts.AplicadorCambio
import cl.sisyphus.app.core.database.limites.LimiteDiarioDao
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio

/**
 * Ámbito: Alvaro (provisional). Aplicador de `limite_diario` (F3). Campo `minutos`; `null` = sin límite.
 * Subir o quitar un límite es menos restrictivo; bajarlo o crearlo se aplica al instante.
 */
class AplicadorLimiteDiario(private val dao: LimiteDiarioDao) : AplicadorCambio {
    override val entidad = EntidadCambio.LIMITE_DIARIO

    override suspend fun valorActual(cambio: CambioPropuesto): String? =
        dao.limite(app(cambio), dia(cambio))?.minutos?.toString()

    override suspend fun esMenosRestrictivo(cambio: CambioPropuesto): Boolean {
        val actual = dao.limite(app(cambio), dia(cambio))?.minutos ?: return false // sin límite: nada es más laxo
        val nuevo = cambio.valorNuevo?.toInt() ?: return true // quitar el límite
        return nuevo > actual
    }

    override suspend fun aplicar(cambio: CambioPropuesto) {
        val a = app(cambio)
        val d = dia(cambio)
        val nuevo = cambio.valorNuevo?.toInt() ?: return dao.eliminar(a, d)
        // @Upsert actualiza por clave primaria, así que se parte de la fila existente para no chocar con UNIQUE.
        val existente = dao.limite(a, d)
        dao.guardar(existente?.copy(minutos = nuevo) ?: LimiteDiarioEntity(aplicacionId = a, diaSemana = d, minutos = nuevo))
    }

    private fun app(c: CambioPropuesto) = requireNotNull(c.aplicacionId)
    private fun dia(c: CambioPropuesto) = requireNotNull(c.diaSemana)

    companion object {
        const val CAMPO_MINUTOS = "minutos"
    }
}
