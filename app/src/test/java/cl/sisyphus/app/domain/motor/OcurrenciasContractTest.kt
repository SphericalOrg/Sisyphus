package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.contracts.fakes.FakeOcurrencias
import cl.sisyphus.app.core.database.motor.OcurrenciaBloqueEntity
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.PERFIL_GENERAL
import cl.sisyphus.app.testutil.bdEnMemoria
import cl.sisyphus.app.testutil.evento
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** El repositorio sobre Room y el fake que usa el equipo deben responder igual al mismo escenario. */
@RunWith(AndroidJUnit4::class)
class OcurrenciasContractTest {
    private val db = bdEnMemoria()

    @After
    fun cerrar() = db.close()

    private val t = Instant.parse("2026-09-24T18:00:00Z")
    private fun ms(min: Long) = t.plusSeconds(min * 60).toEpochMilli()

    private suspend fun escenarioRoom(): OcurrenciasRepositorio {
        val largo = db.evento("Estudio para certamen", ms(-30), ms(90), PERFIL_ESTUDIO)
        val corto = db.evento("Lectura", ms(-10), ms(20), PERFIL_GENERAL)
        val despues = db.evento("Trabajo en grupo", ms(120), ms(180), PERFIL_GENERAL)
        val dao = db.ocurrenciaDao()
        listOf(largo to (-30L to 90L), corto to (-10L to 20L), despues to (120L to 180L)).forEach { (e, r) ->
            dao.insertarSiNoExiste(OcurrenciaBloqueEntity(eventoId = e, perfilId = null, inicio = ms(r.first), fin = ms(r.second), esUsoLibre = false))
        }
        return OcurrenciasRepositorio(dao)
    }

    private fun escenarioFake() = FakeOcurrencias(
        listOf(
            det(1, "Estudio para certamen", -30, 90),
            det(2, "Lectura", -10, 20),
            det(3, "Trabajo en grupo", 120, 180),
        ),
    )

    private fun det(id: Long, titulo: String, i: Long, f: Long) = OcurrenciaConDetalle(
        id, id, titulo, null, null, null, Instant.ofEpochMilli(ms(i)), Instant.ofEpochMilli(ms(f)),
        false, false, EstadoOcurrencia.PROGRAMADA, ResultadoBloque.PENDIENTE, 0,
    )

    @Test
    fun activas_ordenadas_por_el_que_termina_mas_tarde() = runTest {
        for (c in listOf(escenarioRoom(), escenarioFake())) {
            assertEquals(listOf("Estudio para certamen", "Lectura"), c.activasEn(t).first().map { it.titulo })
        }
    }

    @Test
    fun siguiente_es_el_proximo_programado() = runTest {
        for (c in listOf(escenarioRoom(), escenarioFake())) {
            assertEquals("Trabajo en grupo", c.siguienteDespuesDe(t).first()?.titulo)
            assertNull(c.siguienteDespuesDe(Instant.ofEpochMilli(ms(200))).first())
        }
    }

    @Test
    fun room_trae_el_perfil_y_las_excepciones_del_evento() = runTest {
        val e = db.evento("Estudio", ms(-5), ms(5), PERFIL_ESTUDIO)
        db.ocurrenciaDao().insertarSiNoExiste(
            OcurrenciaBloqueEntity(eventoId = e, perfilId = PERFIL_ESTUDIO, inicio = ms(-5), fin = ms(5), esUsoLibre = false),
        )
        val o = OcurrenciasRepositorio(db.ocurrenciaDao()).activasEn(t).first().single()
        assertEquals("Estudio" to "estudio", o.perfilNombre to o.perfilIcono)
    }
}
