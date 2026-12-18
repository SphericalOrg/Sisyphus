package cl.sisyphus.app.feature.inicio

import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.PeriodoSinDatos
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.testutil.RelojFalso.Companion.SANTIAGO
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstructorInicioTest {
    private val ahora = local(2026, 9, 24, 15, 10)
    private val config = Configuracion(1, false, false, 0.6f, 3, 5, true)

    private fun o(
        id: Long, titulo: String, i: Instant, f: Instant, perfil: String? = "Estudio",
        libre: Boolean = false, inmediato: Boolean = false, excepciones: Int = 0,
    ) = OcurrenciaConDetalle(id, id, titulo, 2, perfil, "estudio", i, f, libre, inmediato, EstadoOcurrencia.EN_CURSO, ResultadoBloque.PENDIENTE, excepciones)

    private val estudio = o(1, "Estudio para certamen", local(2026, 9, 24, 14, 30), local(2026, 9, 24, 16, 30), excepciones = 2)
    private val trabajo = o(2, "Trabajo en grupo", local(2026, 9, 24, 17, 0), local(2026, 9, 24, 18, 0), perfil = "General")

    private fun construir(
        activas: List<OcurrenciaConDetalle> = emptyList(),
        siguiente: OcurrenciaConDetalle? = null,
        periodo: PeriodoSinDatos? = null,
    ) = ConstructorInicio.construir(ahora, SANTIAGO, activas, siguiente, periodo, config, null)

    @Test
    fun estado_1_sin_bloques() {
        val e = construir()
        assertEquals(EstadoInicio.SIN_BLOQUES, e.estadoPrincipal)
        assertEquals("Jueves, 24 de septiembre", e.fecha)
    }

    @Test
    fun estado_2_solo_siguiente() {
        val e = construir(siguiente = trabajo)
        assertEquals(EstadoInicio.SOLO_SIGUIENTE, e.estadoPrincipal)
        assertEquals("Después: Trabajo en grupo · 17:00 · perfil General", e.despues)
    }

    @Test
    fun estado_3_en_curso_como_el_wireframe() {
        val b = construir(listOf(estudio), trabajo).enCurso!!
        assertEquals("PERFIL ESTUDIO", b.etiqueta)
        assertEquals("14:30 – 16:30", b.horario)
        assertEquals("40 min de 2 h", b.textoProgreso)
        assertEquals("33%", b.porcentaje) // el wireframe dice 38 %, pero 40/120 = 33 % (P19)
        assertEquals(2, b.excepciones)
    }

    @Test
    fun estado_4_bloque_rapido_recien_empieza() {
        val rapido = o(3, "Estudio (45 min)", ahora, local(2026, 9, 24, 15, 55), inmediato = true)
        val e = construir(listOf(rapido))
        assertEquals(EstadoInicio.BLOQUE_RAPIDO, e.estadoPrincipal)
        assertEquals("BLOQUE RÁPIDO · PERFIL ESTUDIO", e.enCurso!!.etiqueta)
        assertEquals("Recién empieza", e.enCurso!!.textoProgreso)
    }

    @Test
    fun estado_5_tiempo_libre() {
        val libre = o(4, "Almuerzo", local(2026, 9, 24, 15, 0), local(2026, 9, 24, 16, 0), libre = true)
        val e = construir(listOf(libre))
        assertEquals(EstadoInicio.TIEMPO_LIBRE, e.estadoPrincipal)
        assertEquals("Tus apps no se restringen hasta las 16:00", e.enCurso!!.textoProgreso)
    }

    @Test
    fun estado_6_permiso_revocado_y_periodo_reciente() {
        val abierto = PeriodoSinDatos(1, local(2026, 9, 24, 14, 50), null, MotivoSinDatos.PERMISO_REVOCADO)
        assertTrue(construir(periodo = abierto).aviso!!.grave)

        val cerrado = PeriodoSinDatos(2, local(2026, 9, 24, 2, 10), local(2026, 9, 24, 7, 30), MotivoSinDatos.SERVICIO_DETENIDO)
        assertEquals("Sisyphus estuvo detenido de 02:10 a 07:30", construir(periodo = cerrado).aviso!!.titulo)

        val viejo = cerrado.copy(inicio = local(2026, 9, 22, 2, 10), fin = local(2026, 9, 22, 7, 30))
        assertNull(construir(periodo = viejo).aviso)
    }

    @Test
    fun bloques_superpuestos_muestra_el_primero_y_cuenta_el_resto() {
        val e = construir(listOf(estudio, trabajo.copy(inicio = local(2026, 9, 24, 15, 0))))
        assertEquals("Estudio para certamen", e.enCurso!!.titulo)
        assertEquals(1, e.enParalelo)
    }

    @Test
    fun siguiente_de_otro_dia_dice_cuando() {
        val manana = trabajo.copy(inicio = local(2026, 9, 25, 8, 0), fin = local(2026, 9, 25, 9, 0))
        assertEquals("Después: Trabajo en grupo · mañana 08:00 · perfil General", construir(siguiente = manana).despues)
    }
}
