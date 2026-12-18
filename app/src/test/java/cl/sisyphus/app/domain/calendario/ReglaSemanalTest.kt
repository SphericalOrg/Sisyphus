package cl.sisyphus.app.domain.calendario

import cl.sisyphus.app.testutil.RelojFalso.Companion.SANTIAGO
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglaSemanalTest {
    // Evento creado el lunes 21-09-2026 14:30–16:30, se repite lunes a viernes.
    private val inicio = local(2026, 9, 21, 14, 30)
    private val fin = local(2026, 9, 21, 16, 30)

    @Test
    fun ventana_de_48_horas_desde_el_jueves_da_jueves_y_viernes() {
        val desde = local(2026, 9, 24, 10, 0)
        val r = ReglaSemanal.expandir("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", inicio, fin, SANTIAGO, desde, desde.plusSeconds(48 * 3600))
        assertEquals(listOf(DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), r.map { it.first.atZone(SANTIAGO).dayOfWeek })
    }

    @Test
    fun incluye_la_instancia_que_ya_esta_en_curso() {
        val desde = local(2026, 9, 24, 15, 10)
        val r = ReglaSemanal.expandir("RRULE:FREQ=WEEKLY;BYDAY=TH", inicio, fin, SANTIAGO, desde, desde.plusSeconds(3600))
        assertEquals(local(2026, 9, 24, 14, 30), r.single().first)
    }

    @Test
    fun conserva_la_hora_local_al_cambiar_el_horario_de_verano() {
        // Chile adelanta la hora el primer domingo de septiembre y la atrasa el primer domingo de abril.
        val desde = local(2027, 4, 2, 0, 0)
        val r = ReglaSemanal.expandir("FREQ=WEEKLY;BYDAY=FR,MO", inicio, fin, SANTIAGO, desde, local(2027, 4, 6, 0, 0))
        assertEquals(2, r.size)
        r.forEach { assertEquals(LocalTime.of(14, 30), it.first.atZone(SANTIAGO).toLocalTime()) }
    }

    @Test
    fun respeta_until_y_no_genera_antes_del_primer_dia() {
        val r = ReglaSemanal.expandir(
            "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR;UNTIL=20260922T235959Z", inicio, fin, SANTIAGO,
            local(2026, 9, 14, 0, 0), local(2026, 9, 30, 0, 0),
        )
        assertEquals(listOf(21, 22), r.map { it.first.atZone(SANTIAGO).dayOfMonth })
    }

    @Test
    fun codifica_y_decodifica_dias_de_la_semana() {
        assertEquals(null, ReglaSemanal.codificar(emptySet()))
        val dias = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        val rrule = ReglaSemanal.codificar(dias)
        assertEquals("FREQ=WEEKLY;BYDAY=MO,WE,FR", rrule)
        assertEquals(dias, ReglaSemanal.diasDe(rrule))
    }
}
