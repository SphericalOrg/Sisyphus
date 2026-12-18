package cl.sisyphus.app.domain.perfiles

import cl.sisyphus.app.core.contracts.AplicadorCambio
import cl.sisyphus.app.core.database.perfiles.PerfilAppEntity
import cl.sisyphus.app.core.database.perfiles.PerfilDao
import cl.sisyphus.app.core.database.perfiles.UsoPerfilDao
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OperacionCambio

// Ámbito: Jun (provisional). Aplicadores de cambios para sus tablas (F3). Jun debe revisar las reglas de "menos
// restrictivo" de su área; aquí se implementa la tabla del plan personal §3.2.

/**
 * `perfil_app`. Campos: `nivel` (valor = nombre de [NivelRestriccion]) y `limite_minutos`.
 * ELIMINAR quita la regla y la app vuelve al nivel por defecto del perfil.
 */
class AplicadorPerfilApp(private val dao: PerfilDao) : AplicadorCambio {
    override val entidad = EntidadCambio.PERFIL_APP

    private suspend fun nivelEfectivo(perfilId: Long, aplicacionId: Long): NivelRestriccion =
        dao.regla(perfilId, aplicacionId)?.nivel
            ?: requireNotNull(dao.porId(perfilId)) { "Perfil $perfilId no existe" }.nivelPorDefecto

    override suspend fun valorActual(cambio: CambioPropuesto): String? {
        val (p, a) = ids(cambio)
        return when (cambio.campo) {
            CAMPO_NIVEL -> nivelEfectivo(p, a).name
            CAMPO_LIMITE -> dao.regla(p, a)?.limiteMinutos?.toString()
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun esMenosRestrictivo(cambio: CambioPropuesto): Boolean {
        val (p, a) = ids(cambio)
        val actual = nivelEfectivo(p, a)
        return when {
            cambio.operacion == OperacionCambio.ELIMINAR -> dao.porId(p)!!.nivelPorDefecto < actual
            cambio.campo == CAMPO_NIVEL -> NivelRestriccion.valueOf(cambio.valorNuevo!!) < actual
            cambio.campo == CAMPO_LIMITE -> {
                val antes = dao.regla(p, a)?.limiteMinutos ?: return false
                (cambio.valorNuevo?.toInt() ?: Int.MAX_VALUE) > antes
            }
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun aplicar(cambio: CambioPropuesto) {
        val (p, a) = ids(cambio)
        if (cambio.operacion == OperacionCambio.ELIMINAR) return dao.eliminarRegla(p, a)
        val base = dao.regla(p, a) ?: PerfilAppEntity(perfilId = p, aplicacionId = a, nivel = nivelEfectivo(p, a))
        dao.guardarRegla(
            when (cambio.campo) {
                CAMPO_NIVEL -> base.copy(nivel = NivelRestriccion.valueOf(cambio.valorNuevo!!))
                CAMPO_LIMITE -> base.copy(limiteMinutos = cambio.valorNuevo?.toInt())
                else -> error("Campo desconocido ${cambio.campo}")
            },
        )
    }

    private fun ids(c: CambioPropuesto) = requireNotNull(c.perfilId) to requireNotNull(c.aplicacionId)

    companion object {
        const val CAMPO_NIVEL = "nivel"
        const val CAMPO_LIMITE = "limite_minutos"
    }
}

/** `perfil`. Campos: `nivel_por_defecto`; ELIMINAR con campo `perfil`. */
class AplicadorPerfil(private val dao: PerfilDao, private val usos: UsoPerfilDao) : AplicadorCambio {
    override val entidad = EntidadCambio.PERFIL

    override suspend fun valorActual(cambio: CambioPropuesto): String? {
        val perfil = dao.porId(requireNotNull(cambio.perfilId)) ?: return null
        return when (cambio.campo) {
            CAMPO_PERFIL -> perfil.nombre
            CAMPO_NIVEL_DEFECTO -> perfil.nivelPorDefecto.name
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun esMenosRestrictivo(cambio: CambioPropuesto): Boolean {
        val id = requireNotNull(cambio.perfilId)
        return when {
            // Eliminar un perfil que usan eventos o bloques próximos relaja esos bloques.
            cambio.operacion == OperacionCambio.ELIMINAR -> usos.usos(id) > 0
            cambio.campo == CAMPO_NIVEL_DEFECTO ->
                NivelRestriccion.valueOf(cambio.valorNuevo!!) < dao.porId(id)!!.nivelPorDefecto
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun aplicar(cambio: CambioPropuesto) {
        val id = requireNotNull(cambio.perfilId)
        if (cambio.operacion == OperacionCambio.ELIMINAR) return dao.eliminar(id) // RESTRICT si es el predeterminado
        val perfil = requireNotNull(dao.porId(id))
        dao.actualizar(perfil.copy(nivelPorDefecto = NivelRestriccion.valueOf(cambio.valorNuevo!!)))
    }

    companion object {
        const val CAMPO_PERFIL = "perfil"
        const val CAMPO_NIVEL_DEFECTO = "nivel_por_defecto"
    }
}
