package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.contracts.AplicadorCambio
import cl.sisyphus.app.core.database.motor.ConfiguracionDao
import cl.sisyphus.app.core.database.perfiles.PerfilDao
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.time.RelojConfiable

/** Ámbito: Francisco. Aplicador de la fila única `configuracion` (D3: modo estricto y escala de grises globales). */
class AplicadorConfiguracion(
    private val dao: ConfiguracionDao,
    private val perfiles: PerfilDao,
    private val reloj: RelojConfiable,
) : AplicadorCambio {
    override val entidad = EntidadCambio.CONFIGURACION

    override suspend fun valorActual(cambio: CambioPropuesto): String {
        val c = dao.leer()
        return when (cambio.campo) {
            MODO_ESTRICTO -> c.modoEstricto.toString()
            ESCALA_GRISES -> c.escalaGrises.toString()
            ESPERA_FRICCION -> c.esperaFriccionSeg.toString()
            SESION_AUTORIZADA -> c.sesionAutorizadaMin.toString()
            PERFIL_PREDETERMINADO -> c.perfilPredeterminadoId.toString()
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun esMenosRestrictivo(cambio: CambioPropuesto): Boolean {
        val c = dao.leer()
        val nuevo = requireNotNull(cambio.valorNuevo)
        return when (cambio.campo) {
            MODO_ESTRICTO -> c.modoEstricto && !nuevo.toBoolean() // apagarlo
            ESCALA_GRISES -> c.escalaGrises && !nuevo.toBoolean()
            ESPERA_FRICCION -> nuevo.toInt() < c.esperaFriccionSeg // esperar menos
            SESION_AUTORIZADA -> nuevo.toInt() > c.sesionAutorizadaMin // más minutos tras la fricción
            PERFIL_PREDETERMINADO -> {
                val antes = perfiles.porId(c.perfilPredeterminadoId)!!.nivelPorDefecto
                val despues = requireNotNull(perfiles.porId(nuevo.toLong())) { "Perfil $nuevo no existe" }.nivelPorDefecto
                despues < antes
            }
            else -> error("Campo desconocido ${cambio.campo}")
        }
    }

    override suspend fun aplicar(cambio: CambioPropuesto) {
        val c = dao.leer()
        val v = requireNotNull(cambio.valorNuevo)
        val nueva = when (cambio.campo) {
            MODO_ESTRICTO -> c.copy(modoEstricto = v.toBoolean())
            ESCALA_GRISES -> c.copy(escalaGrises = v.toBoolean())
            ESPERA_FRICCION -> c.copy(esperaFriccionSeg = v.toInt())
            SESION_AUTORIZADA -> c.copy(sesionAutorizadaMin = v.toInt())
            PERFIL_PREDETERMINADO -> c.copy(perfilPredeterminadoId = v.toLong())
            else -> error("Campo desconocido ${cambio.campo}")
        }
        dao.actualizar(nueva.copy(actualizadoEn = reloj.ahora().toEpochMilli()))
    }

    companion object {
        const val MODO_ESTRICTO = "modo_estricto"
        const val ESCALA_GRISES = "escala_grises"
        const val ESPERA_FRICCION = "espera_friccion_seg"
        const val SESION_AUTORIZADA = "sesion_autorizada_min"
        const val PERFIL_PREDETERMINADO = "perfil_predeterminado_id"
    }
}
