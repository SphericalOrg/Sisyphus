package cl.sisyphus.app.feature.reglas.perfiles

import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.demo.DatosFigma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EstadoPerfilesTest {
    @Test
    fun los_resumenes_se_calculan_desde_las_reglas_de_cada_perfil() {
        val estado = EstadoPerfiles()
        val estudio = estado.borrador(DatosFigma.PERFIL_ESTUDIO)
        val general = estado.borrador(DatosFigma.PERFIL_GENERAL)
        val regla = RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 20)
        estado.guardar(estudio.copy(reglas = estudio.reglas + (DatosFigma.YOUTUBE to regla)))
        assertTrue(estado.borrador(estudio.id).resumen.contains("1 con límite"))
        assertEquals(regla, estado.borrador(estudio.id).restriccion(DatosFigma.YOUTUBE))
        assertEquals(general, estado.borrador(general.id))
        assertEquals(estudio, EstadoPerfiles().borrador(estudio.id))
    }

    @Test
    fun el_nuevo_perfil_conserva_su_id_al_cambiar_de_nombre() {
        val estado = EstadoPerfiles()
        val cantidad = estado.perfiles.size
        val creado = estado.borrador(null).copy(nombre = "Lectura")
        estado.guardar(creado)
        estado.guardar(creado.copy(nombre = "  Biblioteca "))
        assertEquals(cantidad + 1, estado.perfiles.size)
        assertEquals("Biblioteca", estado.borrador(creado.id).nombre)
        assertEquals(1, estado.perfiles.count { it.predeterminado })
    }
}
