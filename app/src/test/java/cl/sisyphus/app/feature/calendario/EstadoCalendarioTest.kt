package cl.sisyphus.app.feature.calendario

import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.demo.DatosFigma
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EstadoCalendarioTest {
    @Test
    fun repetir_y_editar_una_serie_no_duplica_las_ocurrencias() {
        val calendario = EstadoCalendario()
        val sabado = calendario.hoy.with(DayOfWeek.SATURDAY)
        val domingo = sabado.plusDays(1)
        assertTrue(calendario.eventos(sabado).isEmpty())
        val dias = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        calendario.guardar(calendario.nuevo(sabado).copy(titulo = "Lectura", dias = dias))
        val serie = calendario.eventos(domingo).single()
        assertEquals(domingo, serie.fecha)
        calendario.guardar(serie.copy(titulo = "Lectura semanal"))
        assertEquals("Lectura semanal", calendario.eventos(sabado).single().titulo)
        calendario.eliminar(serie.id)
        assertTrue(calendario.eventos(sabado).isEmpty())
        assertTrue(calendario.eventos(domingo).isEmpty())
    }

    @Test
    fun el_bloque_nocturno_termina_manana_y_no_se_duplica() {
        val calendario = EstadoCalendario()
        val noche = calendario.eventos(calendario.hoy).single { it.titulo == "Dormir" }
        assertEquals(calendario.hoy.plusDays(1), noche.fechaFin)
        assertTrue(calendario.eventos(noche.fechaFin).none { it.id == noche.id })
        calendario.guardar(noche.copy(inicio = LocalTime.NOON, fin = LocalTime.NOON))
        calendario.guardar(noche.copy(titulo = "  "))
        assertEquals(noche, calendario.eventos(calendario.hoy).single { it.id == noche.id })
    }

    @Test
    fun bloque_en_curso_no_se_puede_eliminar_acortar_ni_relajar() {
        val calendario = EstadoCalendario()
        val activo = calendario.eventos(calendario.hoy).single { it.titulo == "Estudio para certamen" }
        val futuro = calendario.eventos(calendario.hoy).single { it.titulo == "Investigar para el informe" }
        assertTrue(calendario.esEnCursoRestrictivo(activo.id))
        assertFalse(calendario.esEnCursoRestrictivo(futuro.id))

        // No permite eliminar
        calendario.eliminar(activo.id)
        assertTrue(calendario.eventos(calendario.hoy).any { it.id == activo.id })

        // No permite acortar, pasar a tiempo libre, cambiar perfil ni agregar excepciones
        calendario.guardar(
            activo.copy(
                libre = true,
                inicio = LocalTime.of(15, 0),
                fin = LocalTime.of(16, 0),
                perfilId = DatosFigma.PERFIL_GENERAL,
                excepciones = activo.excepciones + DatosFigma.INSTAGRAM,
            ),
        )
        val sinRelajar = calendario.eventos(calendario.hoy).single { it.id == activo.id }
        assertFalse(sinRelajar.libre)
        assertEquals(LocalTime.of(14, 30), sinRelajar.inicio)
        assertEquals(LocalTime.of(16, 30), sinRelajar.fin)
        assertEquals(DatosFigma.PERFIL_ESTUDIO, sinRelajar.perfilId)
        assertEquals(setOf(DatosFigma.CHROME, DatosFigma.DOCUMENTOS), sinRelajar.excepciones)

        // Sí permite alargar la hora de fin y quitar excepciones
        calendario.guardar(
            activo.copy(
                fin = LocalTime.of(17, 30),
                excepciones = setOf(DatosFigma.CHROME),
            ),
        )
        val alargado = calendario.eventos(calendario.hoy).single { it.id == activo.id }
        assertEquals(LocalTime.of(17, 30), alargado.fin)
        assertEquals(setOf(DatosFigma.CHROME), alargado.excepciones)
    }

    @Test
    fun es_fin_mas_temprano_respeta_cruce_de_medianoche() {
        val hoy = EstadoCalendario().hoy
        val diurno = EventoUi(1, "Estudio", hoy, LocalTime.of(14, 30), LocalTime.of(16, 30))
        assertTrue(esFinMasTemprano(diurno, LocalTime.of(16, 0)))
        assertFalse(esFinMasTemprano(diurno, LocalTime.of(17, 0)))
        assertFalse(esFinMasTemprano(diurno, LocalTime.of(1, 0)))

        val nocturno = EventoUi(2, "Dormir", hoy, LocalTime.of(23, 0), LocalTime.of(7, 0))
        assertTrue(esFinMasTemprano(nocturno, LocalTime.of(6, 0)))
        assertTrue(esFinMasTemprano(nocturno, LocalTime.of(23, 30)))
        assertFalse(esFinMasTemprano(nocturno, LocalTime.of(8, 0)))
    }

    @Test
    fun calendario_view_model_unifica_contratos_y_protege_bloque_en_curso() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            val contenedor = ContenedorDemo()
            val vm = CalendarioViewModel(contenedor)
            val inicial = vm.estado.value
            assertEquals(DatosFigma.agendaDemo.size, inicial.eventos.size)
            assertEquals(DatosFigma.perfiles.size, inicial.perfiles.size)
            assertTrue(inicial.apps.any { it.id == DatosFigma.CHROME })
            assertTrue(inicial.apps.any { it.id == DatosFigma.WHATSAPP && it.esEsencial })

            val activo = inicial.eventos.single { it.titulo == "Estudio para certamen" }
            vm.abrirEvento(activo)
            assertTrue(vm.estado.value.enCursoRestrictivo)

            // Intentar acortar produce error y conserva la hora de fin
            vm.actualizarBorrador(activo.copy(fin = LocalTime.of(16, 0)))
            assertNotNull(vm.estado.value.errorHoraFin)
            assertEquals(LocalTime.of(16, 30), vm.estado.value.borrador?.fin)

            // Alargar está permitido
            vm.actualizarBorrador(activo.copy(fin = LocalTime.of(17, 30)))
            assertNull(vm.estado.value.errorHoraFin)
            assertEquals(LocalTime.of(17, 30), vm.estado.value.borrador?.fin)
            vm.guardar()
            assertNull(vm.estado.value.borrador)
            val guardado = contenedor.calendario.agenda.value.single { it.id == activo.id }
            assertEquals(LocalTime.of(17, 30), guardado.fin.atZone(DatosFigma.ZONA).toLocalTime())
        } finally {
            Dispatchers.resetMain()
        }
    }
}
