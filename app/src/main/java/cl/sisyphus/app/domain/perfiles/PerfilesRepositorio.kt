package cl.sisyphus.app.domain.perfiles

import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.database.catalogo.AplicacionDao
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.perfiles.PerfilDao
import cl.sisyphus.app.core.database.perfiles.PerfilResumenFila
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Ámbito: Jun (provisional). Lecturas mínimas de perfiles y catálogo que necesitan el motor e Inicio.

class PerfilesRepositorio(private val dao: PerfilDao) : PerfilesContract {
    override fun resumenes(): Flow<List<PerfilResumen>> = dao.observarResumen().map { l -> l.map { it.aDominio() } }

    override suspend fun perfil(id: Long): PerfilResumen? = resumenes().first().firstOrNull { it.id == id }

    override suspend fun reglasDe(perfilId: Long): Map<Long, ReglaApp> =
        dao.reglasDe(perfilId).associate {
            it.aplicacionId to ReglaApp(it.aplicacionId, it.nivel, it.limiteMinutos, it.tipoFriccion)
        }

    private fun PerfilResumenFila.aDominio() =
        PerfilResumen(id, nombre, icono, nivelPorDefecto, appsBloqueadas, appsConLimite)
}

class CatalogoRepositorio(private val dao: AplicacionDao) : CatalogoContract {
    override suspend fun app(id: Long): AppInfo? = dao.porId(id)?.aDominio()

    override suspend fun appPorPaquete(paquete: String): AppInfo? = dao.porPaquete(paquete)?.aDominio()

    private fun AplicacionEntity.aDominio() = AppInfo(id, paquete, nombre, esEsencial, restringida)
}
