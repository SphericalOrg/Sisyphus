package cl.sisyphus.app.demo

import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import cl.sisyphus.app.feature.inicio.ConstructorInicio
import cl.sisyphus.app.feature.inicio.EstadoInicio
import cl.sisyphus.app.feature.inicio.estadoPrincipal
import cl.sisyphus.app.feature.reglas.pendientes.aUi
import cl.sisyphus.app.testutil.RelojFalso
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El modo demo muestra los datos de Figma y simula la regla de cambios protegidos sin Room. */
class ContenedorDemoTest {
    private val reloj = RelojFalso() // jueves 24-09-2026 15:10, igual que DatosFigma.INICIO
    private val demo = ContenedorDemo(reloj)

    private suspend fun inicio() = with(demo) {
        val ahora = reloj.ahora()
        ConstructorInicio.construir(
            ahora, reloj.zona(), ocurrencias.activasEn(ahora).first(), ocurrencias.siguienteDespuesDe(ahora).first(),
            periodos.ultimo().first(), configuracion.leer(), gamificacion.estado().first(),
        )
    }

    private fun limite(app: Long, minutos: Int?) = CambioPropuesto(
        EntidadCambio.LIMITE_DIARIO, OperacionCambio.MODIFICAR, AplicadorLimiteDiario.CAMPO_MINUTOS, minutos?.toString(),
        aplicacionId = app, diaSemana = DatosFigma.JUEVES,
    )

    private fun estricto(valor: Boolean) = CambioPropuesto(
        EntidadCambio.CONFIGURACION, OperacionCambio.MODIFICAR, AplicadorConfiguracion.MODO_ESTRICTO, valor.toString(),
    )

    @Test
    fun el_reloj_demo_parte_en_la_hora_de_figma_y_avanza() {
        var nanos = 0L
        val r = RelojDemo(DatosFigma.INICIO, DatosFigma.ZONA) { nanos }
        assertEquals(RelojFalso().ahora(), r.ahora())
        nanos = Duration.ofMinutes(5).toNanos()
        assertEquals(DatosFigma.INICIO.plusSeconds(300), r.ahora())
    }

    @Test
    fun inicio_muestra_el_bloque_en_curso_del_cuadro_2_1() = runTest {
        val e = inicio()
        assertEquals(EstadoInicio.EN_CURSO, e.estadoPrincipal)
        assertEquals("Estudio para certamen", e.enCurso?.titulo)
        assertEquals("40 min de 2 h", e.enCurso?.textoProgreso)
        assertEquals(2, e.enCurso?.excepciones)
        assertEquals("Después: Trabajo en grupo · 17:00 · perfil General", e.despues)
        assertEquals(null, e.aviso)
    }

    @Test
    fun bloque_rapido_pasa_inicio_a_la_variante_activa_del_cuadro_2_3() = runTest {
        val fin = demo.bloqueRapido.iniciar(45, DatosFigma.PERFIL_ESTUDIO, "Estudio")
        assertEquals(reloj.ahora().plusSeconds(45 * 60), fin)
        val e = inicio()
        assertEquals(EstadoInicio.BLOQUE_RAPIDO, e.estadoPrincipal)
        assertEquals("Estudio (45 min)", e.enCurso?.titulo)
        assertEquals("15:10 – 15:55", e.enCurso?.horario)
        assertEquals(1, e.enParalelo)
    }

    @Test
    fun limites_de_hoy_del_cuadro_4_4() = runTest {
        val filas = demo.limites.limitesDelDia(DatosFigma.JUEVES).first()
        assertEquals(listOf("Instagram", "TikTok", "YouTube", "X"), filas.map { it.nombre })
        assertEquals(listOf(60, 30, 45, 0), filas.map { it.minutos })
        assertEquals(listOf(48, 5, 45, null), filas.map { it.consumidoMin })
    }

    @Test
    fun pendiente_inicial_del_cuadro_4_4() = runTest {
        val p = demo.gestorCambios.pendientes().first().single().aUi(reloj.ahora(), reloj.zona())
        assertEquals("Instagram: 1 h → 1,5 h los jueves", p.titulo)
        assertEquals("Se aplica mañana", p.cuando)
    }

    @Test
    fun subir_un_limite_queda_programado_y_reemplaza_el_pendiente() = runTest {
        assertTrue(demo.gestorCambios.previsualizar(limite(DatosFigma.INSTAGRAM, 120)).esMenosRestrictivo)
        val r = demo.gestorCambios.proponer(limite(DatosFigma.INSTAGRAM, 120))
        assertTrue(r is ResultadoPropuesta.Programado)
        assertEquals(60, demo.limites.minutosLimite(DatosFigma.INSTAGRAM, DatosFigma.JUEVES)) // sigue igual hoy
        val p = demo.gestorCambios.pendientes().first().single().aUi(reloj.ahora(), reloj.zona())
        assertEquals("Instagram: 1 h → 2 h los jueves", p.titulo)
    }

    @Test
    fun bajar_un_limite_se_aplica_al_instante() = runTest {
        assertEquals(ResultadoPropuesta.AplicadoAhora, demo.gestorCambios.proponer(limite(DatosFigma.TIKTOK, 15)))
        assertEquals(15, demo.limites.minutosLimite(DatosFigma.TIKTOK, DatosFigma.JUEVES))
        assertEquals(ResultadoPropuesta.SinCambios, demo.gestorCambios.proponer(limite(DatosFigma.TIKTOK, 15)))
    }

    @Test
    fun modo_estricto_se_enciende_al_instante_y_apagarlo_queda_programado() = runTest {
        assertEquals(ResultadoPropuesta.AplicadoAhora, demo.gestorCambios.proponer(estricto(true)))
        assertTrue(demo.configuracion.leer().modoEstricto)
        assertTrue(demo.gestorCambios.proponer(estricto(false)) is ResultadoPropuesta.Programado)
        assertTrue(demo.configuracion.leer().modoEstricto)
        assertEquals(2, demo.gestorCambios.pendientes().first().size)
    }

    @Test
    fun los_pendientes_vencidos_se_aplican() = runTest {
        reloj.avanzar(Duration.ofHours(9)) // viernes 00:10
        assertEquals(1, demo.gestorCambios.aplicarVencidos())
        assertEquals(90, demo.limites.minutosLimite(DatosFigma.INSTAGRAM, DatosFigma.JUEVES))
        assertTrue(demo.gestorCambios.pendientes().first().isEmpty())
    }

    @Test
    fun cancelar_quita_el_pendiente() = runTest {
        demo.gestorCambios.cancelar(1)
        assertTrue(demo.gestorCambios.pendientes().first().isEmpty())
    }
}
