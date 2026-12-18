package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.domain.calendario.CalendarioRepositorio
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.PERFIL_GENERAL
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import cl.sisyphus.app.testutil.bdEnMemoria
import cl.sisyphus.app.testutil.evento
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanificadorBloquesTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves 24-09-2026 15:10
    private val alarmas = ProgramadorAlarmasEnMemoria()
    private val terminadas = mutableListOf<Long>()
    private val planificador = PlanificadorBloques(
        db, CalendarioRepositorio(db.calendarioDao()) { reloj.zona() }, reloj, alarmas,
        object : ObservadorBloques {
            override suspend fun alTerminar(ocurrenciaId: Long) {
                terminadas += ocurrenciaId
            }
        },
    )
    private val dao = db.ocurrenciaDao()

    @After
    fun cerrar() = db.close()

    private fun ms(a: Int, m: Int, d: Int, h: Int, min: Int) = local(a, m, d, h, min).toEpochMilli()

    @Test
    fun rematerializar_dos_veces_no_duplica() = runTest {
        db.evento("Estudio para certamen", ms(2026, 9, 24, 14, 30), ms(2026, 9, 24, 16, 30))
        assertEquals(1, planificador.materializar())
        assertEquals(0, planificador.materializar())
        assertEquals(1, dao.vigentes().size)
    }

    @Test
    fun evento_semanal_genera_una_ocurrencia_por_dia_en_la_ventana() = runTest {
        db.evento("Estudio", ms(2026, 9, 21, 14, 30), ms(2026, 9, 21, 16, 30), rrule = "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR")
        // Ventana jueves 15:10 → sábado 15:10: jueves (en curso) y viernes.
        assertEquals(2, planificador.materializar())
    }

    @Test
    fun evento_sin_perfil_usa_el_predeterminado() = runTest {
        db.evento("Trabajo en grupo", ms(2026, 9, 24, 17, 0), ms(2026, 9, 24, 18, 0), perfilId = null)
        planificador.materializar()
        assertEquals(PERFIL_GENERAL, dao.vigentes().single().perfilId)
    }

    @Test
    fun mover_el_evento_cancela_la_ocurrencia_vieja_y_crea_otra() = runTest {
        val e = db.evento("Trabajo", ms(2026, 9, 24, 17, 0), ms(2026, 9, 24, 18, 0))
        planificador.materializar()
        val vieja = dao.vigentes().single().id
        val evento = db.calendarioDao().eventoPorId(e)!!
        db.calendarioDao().actualizarEvento(evento.copy(inicio = ms(2026, 9, 24, 19, 0), fin = ms(2026, 9, 24, 20, 0)))

        planificador.materializar()
        assertEquals(EstadoOcurrencia.CANCELADA, dao.porId(vieja)!!.estado)
        assertEquals(ms(2026, 9, 24, 19, 0), dao.vigentes().single().inicio)
        assertTrue(vieja !in alarmas.inicios)
    }

    @Test
    fun acortar_un_bloque_en_curso_no_se_aplica_pero_alargarlo_si() = runTest {
        val e = db.evento("Estudio", ms(2026, 9, 24, 14, 30), ms(2026, 9, 24, 16, 30))
        planificador.materializar()
        planificador.sincronizarEstados()
        val evento = db.calendarioDao().eventoPorId(e)!!

        db.calendarioDao().actualizarEvento(evento.copy(fin = ms(2026, 9, 24, 15, 15)))
        planificador.materializar()
        assertEquals(ms(2026, 9, 24, 16, 30), dao.vigentes().single().fin)

        db.calendarioDao().actualizarEvento(evento.copy(fin = ms(2026, 9, 24, 17, 0)))
        planificador.materializar()
        assertEquals(ms(2026, 9, 24, 17, 0), dao.vigentes().single().fin)
    }

    @Test
    fun programa_alarmas_de_inicio_y_fin() = runTest {
        db.evento("Trabajo", ms(2026, 9, 24, 17, 0), ms(2026, 9, 24, 18, 0))
        planificador.materializar()
        val id = dao.vigentes().single().id
        assertEquals(local(2026, 9, 24, 17, 0), alarmas.inicios[id])
        assertEquals(local(2026, 9, 24, 18, 0), alarmas.fines[id])
    }

    @Test
    fun bloque_a_mas_un_minuto_pasa_a_en_curso_y_luego_a_terminada() = runTest {
        db.evento("Prueba", ms(2026, 9, 24, 15, 11), ms(2026, 9, 24, 15, 12), perfilId = PERFIL_ESTUDIO)
        planificador.materializar()
        val id = dao.vigentes().single().id

        reloj.avanzar(Duration.ofMinutes(1))
        planificador.alIniciarBloque(id)
        assertEquals(EstadoOcurrencia.EN_CURSO, dao.porId(id)!!.estado)

        reloj.avanzar(Duration.ofMinutes(1))
        planificador.alTerminarBloque(id)
        assertEquals(EstadoOcurrencia.TERMINADA, dao.porId(id)!!.estado)
        assertEquals(listOf(id), terminadas)
    }

    @Test
    fun sincronizar_estados_termina_un_bloque_que_paso_con_el_telefono_apagado() = runTest {
        db.evento("Noche", ms(2026, 9, 24, 15, 30), ms(2026, 9, 24, 16, 0))
        planificador.materializar()
        val id = dao.vigentes().single().id
        reloj.avanzar(Duration.ofHours(3)) // nunca pasó por EN_CURSO
        assertEquals(1, planificador.sincronizarEstados())
        assertEquals(EstadoOcurrencia.TERMINADA, dao.porId(id)!!.estado)
    }

    @Test
    fun transicion_invalida_lanza_error() = runTest {
        db.evento("Estudio", ms(2026, 9, 24, 14, 30), ms(2026, 9, 24, 16, 30))
        planificador.materializar()
        val id = dao.vigentes().single().id
        reloj.avanzar(Duration.ofHours(2))
        planificador.sincronizarEstados() // ya terminó
        assertThrows(TransicionInvalida::class.java) {
            kotlinx.coroutines.runBlocking { planificador.transicionar(id, EstadoOcurrencia.EN_CURSO) }
        }
    }

    @Test
    fun bloque_rapido_crea_evento_y_ocurrencia_en_curso_con_alarma_de_fin() = runTest {
        val o = planificador.iniciarBloqueRapido(45, PERFIL_ESTUDIO, "Estudio")
        assertEquals(EstadoOcurrencia.EN_CURSO, dao.porId(o.id)!!.estado)
        assertEquals(ms(2026, 9, 24, 15, 55), o.fin)
        assertEquals(local(2026, 9, 24, 15, 55), alarmas.fines[o.id])
        val evento = db.calendarioDao().eventoPorId(o.eventoId)!!
        assertEquals("Estudio (45 min)", evento.titulo)
        assertTrue(evento.esInmediato)
        // Rematerializar no lo duplica ni lo cancela.
        planificador.materializar()
        assertEquals(listOf(o.id), dao.vigentes().map { it.id })
    }

    @Test
    fun bloque_rapido_sin_duracion_falla() = runTest {
        assertThrows(IllegalArgumentException::class.java) { kotlinx.coroutines.runBlocking { planificador.iniciarBloqueRapido(0, PERFIL_ESTUDIO, "Estudio") } }
    }

    @Test
    fun alarma_de_fin_adelantada_por_cambio_de_hora_no_termina_el_bloque() = runTest {
        db.evento("Estudio", ms(2026, 9, 24, 14, 30), ms(2026, 9, 24, 16, 30))
        planificador.materializar()
        planificador.sincronizarEstados()
        val id = dao.vigentes().single().id
        alarmas.fines.clear()
        // 15:10 según el reloj confiable: la alarma de las 16:30 llegó antes porque se adelantó la hora a mano.
        planificador.alTerminarBloque(id)
        assertEquals(EstadoOcurrencia.EN_CURSO, dao.porId(id)!!.estado)
        assertEquals(local(2026, 9, 24, 16, 30), alarmas.fines[id]) // reprogramada

        reloj.avanzar(Duration.ofMinutes(80)) // 16:30 de verdad
        planificador.alTerminarBloque(id)
        assertEquals(EstadoOcurrencia.TERMINADA, dao.porId(id)!!.estado)
    }

    @Test
    fun alarma_de_inicio_adelantada_no_empieza_el_bloque() = runTest {
        db.evento("Trabajo", ms(2026, 9, 24, 17, 0), ms(2026, 9, 24, 18, 0))
        planificador.materializar()
        val id = dao.vigentes().single().id
        planificador.alIniciarBloque(id)
        assertEquals(EstadoOcurrencia.PROGRAMADA, dao.porId(id)!!.estado)
    }
}
