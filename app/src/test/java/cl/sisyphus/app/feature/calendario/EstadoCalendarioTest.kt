package cl.sisyphus.app.feature.calendario

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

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
}
