package cl.sisyphus.app.feature.reglas.perfiles

import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.feature.inicio.descripcion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun sueno_muestra_todas_bloqueadas_y_alineado_con_bloque_rapido() {
        val estado = EstadoPerfiles()
        val sueno = estado.borrador(DatosFigma.PERFIL_SUENO)
        assertEquals("Todas bloqueadas", sueno.resumen)

        val resumenSueno = DatosFigma.perfiles.first { it.id == DatosFigma.PERFIL_SUENO }
        assertEquals("Todas bloqueadas", resumenSueno.descripcionResumen(predeterminado = false))
        assertEquals(resumenSueno.descripcionResumen(false), resumenSueno.descripcion(false))

        val resumenEstudio = DatosFigma.perfiles.first { it.id == DatosFigma.PERFIL_ESTUDIO }
        assertEquals("2 apps bloqueadas · 1 con fricción", resumenEstudio.descripcionResumen(false))
        assertEquals(resumenEstudio.descripcionResumen(false), resumenEstudio.descripcion(false))

        val resumenGeneral = DatosFigma.perfiles.first { it.id == DatosFigma.PERFIL_GENERAL }
        assertEquals("Se usa en eventos sin perfil", resumenGeneral.descripcionResumen(predeterminado = true))
        assertEquals(resumenGeneral.descripcionResumen(true), resumenGeneral.descripcion(true))

        val vacio = PerfilResumen(99L, "Vacio", "escudo", NivelRestriccion.PERMITIDA, 0, 0, 0, true)
        assertEquals("Todas las apps permitidas", vacio.descripcionResumen(predeterminado = false))
    }

    @Test
    fun apps_se_leen_del_catalogo_real_y_es_esencial_no_se_restringe() {
        val estado = EstadoPerfiles()
        assertTrue(estado.apps.any { it.id == DatosFigma.CHROME && it.sigla == "CH" && it.categoria == "Navegador" })
        assertTrue(estado.apps.any { it.id == DatosFigma.DOCUMENTOS && it.sigla == "GD" && it.categoria == "Documentos" })
        assertEquals("Otras", AppInfo(99L, "com.test.app", "TestApp", esEsencial = false, restringida = false).aUi().categoria)

        val whatsapp = estado.apps.first { it.id == DatosFigma.WHATSAPP }
        assertTrue(whatsapp.esEsencial)

        val sueno = estado.borrador(DatosFigma.PERFIL_SUENO)
        estado.guardar(sueno.copy(reglas = sueno.reglas + (DatosFigma.WHATSAPP to RestriccionUi(NivelRestriccion.BLOQUEO_TOTAL))))
        assertFalse(estado.borrador(DatosFigma.PERFIL_SUENO).reglas.containsKey(DatosFigma.WHATSAPP))
        assertEquals("Todas bloqueadas", estado.borrador(DatosFigma.PERFIL_SUENO).resumen)
    }

    @Test
    fun relajar_perfil_existente_se_programa_y_endurecer_se_aplica_al_instante() = runBlocking {
        val contenedor = ContenedorDemo()
        val estado = EstadoPerfiles(contenedor)
        val estudio = estado.borrador(DatosFigma.PERFIL_ESTUDIO)

        // Endurecer YouTube: FRICCION -> LIMITE_TIEMPO(20)
        val endurecido = estudio.copy(reglas = estudio.reglas + (DatosFigma.YOUTUBE to RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 20)))
        assertFalse(estado.esRelajacion(estudio, endurecido))
        val resEndurecido = estado.guardarConResultado(estudio, endurecido)
        assertTrue(resEndurecido is ResultadoGuardadoPerfil.Aplicado)
        assertEquals(RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 20), estado.borrador(estudio.id).restriccion(DatosFigma.YOUTUBE))

        // Relajar Instagram: BLOQUEO_TOTAL -> PERMITIDA
        val estudioActual = estado.borrador(DatosFigma.PERFIL_ESTUDIO)
        val relajado = estudioActual.copy(reglas = estudioActual.reglas + (DatosFigma.INSTAGRAM to RestriccionUi(NivelRestriccion.PERMITIDA)))
        assertTrue(estado.esRelajacion(estudioActual, relajado))
        val resRelajado = estado.guardarConResultado(estudioActual, relajado)
        assertTrue(resRelajado is ResultadoGuardadoPerfil.Programado)
        assertEquals(NivelRestriccion.BLOQUEO_TOTAL, estado.borrador(estudio.id).restriccion(DatosFigma.INSTAGRAM).nivel)
        assertTrue(estado.pendientes.any { it.titulo.contains("Instagram") })
    }

    @Test
    fun eliminar_perfil_en_uso_se_programa_y_perfil_nuevo_se_elimina_de_inmediato() = runBlocking {
        val estado = EstadoPerfiles()
        val creado = estado.borrador(null).copy(nombre = "Temporal", icono = "luna")
        estado.guardar(creado)
        val nuevo = estado.perfiles.single { it.nombre == "Temporal" }
        assertEquals("luna", nuevo.icono)

        val resNuevo = estado.eliminar(nuevo.id)
        assertTrue(resNuevo is ResultadoGuardadoPerfil.Aplicado)
        assertFalse(estado.perfiles.any { it.id == nuevo.id })

        val resEstudio = estado.eliminar(DatosFigma.PERFIL_ESTUDIO)
        assertTrue(resEstudio is ResultadoGuardadoPerfil.Programado)
        assertTrue(estado.perfiles.any { it.id == DatosFigma.PERFIL_ESTUDIO })
        assertTrue(estado.pendientes.any { it.titulo.contains("Eliminar perfil Estudio") })
    }
}
