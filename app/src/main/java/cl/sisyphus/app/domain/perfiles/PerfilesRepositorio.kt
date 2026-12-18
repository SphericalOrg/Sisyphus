package cl.sisyphus.app.domain.perfiles

import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.database.catalogo.AplicacionDao
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.perfiles.PerfilAppEntity
import cl.sisyphus.app.core.database.perfiles.PerfilDao
import cl.sisyphus.app.core.database.perfiles.PerfilEntity
import cl.sisyphus.app.core.database.perfiles.PerfilResumenFila
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// Ámbito: Jun (provisional). Lecturas y escrituras de perfiles y catálogo sobre Room.

class PerfilesRepositorio(private val dao: PerfilDao) : PerfilesContract {
    private val favoritos = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

    override fun resumenes(): Flow<List<PerfilResumen>> = dao.observarResumen().map { l -> l.map { it.aDominio() } }

    override suspend fun perfil(id: Long): PerfilResumen? = resumenes().first().firstOrNull { it.id == id }

    override suspend fun reglasDe(perfilId: Long): Map<Long, ReglaApp> =
        dao.reglasDe(perfilId).associate {
            it.aplicacionId to ReglaApp(it.aplicacionId, it.nivel, it.limiteMinutos, it.tipoFriccion)
        }

    override fun observarReglasDe(perfilId: Long): Flow<Map<Long, ReglaApp>> =
        dao.observarReglasDe(perfilId).map { lista ->
            lista.associate {
                it.aplicacionId to ReglaApp(it.aplicacionId, it.nivel, it.limiteMinutos, it.tipoFriccion)
            }
        }

    override fun observarFavoritos(): Flow<Map<Long, Boolean>> = favoritos

    override suspend fun crearPerfil(
        nombre: String,
        icono: String,
        nivelPorDefecto: NivelRestriccion,
        notifPorDefecto: Boolean,
        reglas: Map<Long, ReglaApp>,
        favoritos: Boolean,
    ): Long {
        val color = when (icono) {
            "estudio" -> 0xFF075997.toInt()
            "luna" -> 0xFF103B5B.toInt()
            else -> 0xFF6A849C.toInt()
        }
        val id = dao.insertar(
            PerfilEntity(
                nombre = nombre.trim(),
                icono = icono,
                color = color,
                nivelPorDefecto = nivelPorDefecto,
                notifPorDefecto = notifPorDefecto,
            ),
        )
        reglas.values.forEach { r ->
            dao.guardarRegla(
                PerfilAppEntity(
                    perfilId = id,
                    aplicacionId = r.aplicacionId,
                    nivel = r.nivel,
                    limiteMinutos = r.limiteMinutos,
                    tipoFriccion = r.tipoFriccion,
                ),
            )
        }
        this.favoritos.update { it + (id to favoritos) }
        return id
    }

    override suspend fun actualizarMetadatos(
        id: Long,
        nombre: String,
        icono: String,
        notifPorDefecto: Boolean,
        favoritos: Boolean,
    ) {
        val actual = dao.porId(id) ?: return
        dao.actualizar(actual.copy(nombre = nombre.trim(), icono = icono, notifPorDefecto = notifPorDefecto))
        this.favoritos.update { it + (id to favoritos) }
    }

    private fun PerfilResumenFila.aDominio() = PerfilResumen(
        id, nombre, icono, nivelPorDefecto, appsBloqueadas, appsConLimite, appsConFriccion, notifPorDefecto,
    )
}

class CatalogoRepositorio(private val dao: AplicacionDao) : CatalogoContract {
    override fun observarApps(): Flow<List<AppInfo>> =
        dao.observarInstaladas().map { lista -> lista.map { it.aDominio() } }

    override suspend fun app(id: Long): AppInfo? = dao.porId(id)?.aDominio()

    override suspend fun appPorPaquete(paquete: String): AppInfo? = dao.porPaquete(paquete)?.aDominio()

    private fun AplicacionEntity.aDominio() = AppInfo(id, paquete, nombre, esEsencial, restringida, categoria)
}
