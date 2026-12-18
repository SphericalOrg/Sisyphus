package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.domain.calendario.CalendarioRepositorio
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import cl.sisyphus.app.testutil.bdEnMemoria
import cl.sisyphus.app.testutil.evento
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Decisión P34, opción B: desactivar Sisyphus durante un bloque lo deja incumplido; los cortes involuntarios no. */
@RunWith(AndroidJUnit4::class)
class DesactivacionTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves 15:10
    private val periodos = PeriodosSinDatosRepositorio(db, reloj)
    private val planificador = PlanificadorBloques(db, CalendarioRepositorio(db.calendarioDao()) { reloj.zona() }, reloj, ProgramadorAlarmasEnMemoria())
    private val evaluador = EvaluadorIntegridad(db, reloj)
    private val dao = db.ocurrenciaDao()

    private val almacen = object : AlmacenLatido {
        var l: Latido? = null
        override suspend fun leer() = l
        override suspend fun guardar(latido: Latido) { l = latido }
    }
    private var arranques = 1
    private var salida: SalidaProceso? = null
    private val vigilante = VigilanteIntegridad(almacen, reloj, periodos, { arranques }, ultimaSalida = { salida })

    @After
    fun cerrar() = db.close()

    private fun ms(h: Int, m: Int) = local(2026, 9, 24, h, m).toEpochMilli()

    /** Bloque 14:30–16:30 que ya terminó (reloj a las 17:00). */
    private suspend fun bloqueTerminado(usoLibre: Boolean = false): Long {
        db.evento("Estudio", ms(14, 30), ms(16, 30), usoLibre = usoLibre)
        planificador.materializar()
        reloj.avanzar(Duration.ofMinutes(110)) // 17:00
        planificador.sincronizarEstados()
        return dao.vigentes().ifEmpty { listOf(dao.porId(1)!!) }.first().id
    }

    private suspend fun resultado(id: Long) = dao.porId(id)!!.let { it.resultado to it.motivo }

    @Test
    fun forzar_detencion_se_clasifica_como_desactivacion() = runTest {
        vigilante.latir() // 15:10
        reloj.avanzar(Duration.ofMinutes(10))
        salida = SalidaProceso(local(2026, 9, 24, 15, 11), porUsuario = true) // Forzar detención a las 15:11
        assertEquals(MotivoSinDatos.PERMISO_REVOCADO, vigilante.alArrancar())
    }

    @Test
    fun proceso_muerto_por_el_sistema_o_salida_vieja_sigue_siendo_servicio_detenido() = runTest {
        salida = SalidaProceso(local(2026, 9, 24, 15, 0), porUsuario = true) // antes del último latido: no cuenta
        vigilante.latir()
        reloj.avanzar(Duration.ofMinutes(10))
        assertEquals(MotivoSinDatos.SERVICIO_DETENIDO, vigilante.alArrancar())

        salida = SalidaProceso(reloj.ahora(), porUsuario = false) // lo mató el sistema
        reloj.avanzar(Duration.ofMinutes(10))
        assertEquals(MotivoSinDatos.SERVICIO_DETENIDO, vigilante.alArrancar())
    }

    @Test
    fun reinicio_gana_aunque_haya_salida_por_usuario() = runTest {
        vigilante.latir()
        reloj.avanzar(Duration.ofMinutes(10))
        salida = SalidaProceso(reloj.ahora(), porUsuario = true)
        arranques = 2
        assertEquals(MotivoSinDatos.DISPOSITIVO_APAGADO, vigilante.alArrancar())
    }

    @Test
    fun al_fusionar_gana_la_desactivacion() = runTest {
        // Lo que pasó en el teléfono: el vigilante informa SERVICIO_DETENIDO y la app, PERMISO_REVOCADO, del mismo hueco.
        periodos.reportar(local(2026, 9, 24, 14, 21), local(2026, 9, 24, 14, 25), MotivoSinDatos.SERVICIO_DETENIDO)
        periodos.reportar(local(2026, 9, 24, 14, 21), local(2026, 9, 24, 14, 26), MotivoSinDatos.PERMISO_REVOCADO)
        val p = periodos.ultimo().first()!!
        assertEquals(MotivoSinDatos.PERMISO_REVOCADO, p.motivo)
        assertEquals(local(2026, 9, 24, 14, 26), p.fin)

        // Y en el otro orden.
        periodos.reportar(local(2026, 9, 24, 10, 0), local(2026, 9, 24, 10, 5), MotivoSinDatos.PERMISO_REVOCADO)
        periodos.reportar(local(2026, 9, 24, 9, 55), local(2026, 9, 24, 10, 3), MotivoSinDatos.DISPOSITIVO_APAGADO)
        assertEquals(MotivoSinDatos.PERMISO_REVOCADO, periodos.entre(local(2026, 9, 24, 9, 0), local(2026, 9, 24, 11, 0)).first().single().motivo)
    }

    @Test
    fun desactivar_durante_el_bloque_lo_deja_incumplido_con_motivo() = runTest {
        periodos.reportar(local(2026, 9, 24, 15, 0), local(2026, 9, 24, 15, 20), MotivoSinDatos.PERMISO_REVOCADO)
        val id = bloqueTerminado()
        assertEquals(1, evaluador.evaluar())
        assertEquals(ResultadoBloque.INCUMPLIDO to "Sisyphus se desactivó durante el bloque (15:00–15:20)", resultado(id))
        assertEquals(0, evaluador.evaluar()) // ya evaluado: Felipe no lo vuelve a ver
        assertEquals(emptyList<Long>(), dao.observarTerminadasSinEvaluar().first().map { it.id })
    }

    @Test
    fun periodo_aun_abierto_tambien_cuenta() = runTest {
        periodos.abrir(local(2026, 9, 24, 16, 0), MotivoSinDatos.PERMISO_REVOCADO)
        val id = bloqueTerminado()
        evaluador.evaluar()
        assertEquals(ResultadoBloque.INCUMPLIDO to "Sisyphus se desactivó durante el bloque (16:00–16:30)", resultado(id))
    }

    @Test
    fun cortes_involuntarios_no_deciden_el_resultado() = runTest {
        periodos.reportar(local(2026, 9, 24, 15, 0), local(2026, 9, 24, 15, 20), MotivoSinDatos.DISPOSITIVO_APAGADO)
        val id = bloqueTerminado()
        assertEquals(0, evaluador.evaluar())
        assertEquals(ResultadoBloque.PENDIENTE to null, resultado(id)) // lo evalúa Felipe con coberturaDe
    }

    @Test
    fun desactivar_fuera_del_bloque_o_en_tiempo_libre_no_penaliza() = runTest {
        periodos.reportar(local(2026, 9, 24, 12, 0), local(2026, 9, 24, 13, 0), MotivoSinDatos.PERMISO_REVOCADO)
        val id = bloqueTerminado()
        assertEquals(0, evaluador.evaluar())
        assertNull(resultado(id).second)
    }

    @Test
    fun tiempo_libre_no_se_penaliza() = runTest {
        periodos.reportar(local(2026, 9, 24, 15, 0), local(2026, 9, 24, 15, 20), MotivoSinDatos.PERMISO_REVOCADO)
        bloqueTerminado(usoLibre = true)
        assertEquals(0, evaluador.evaluar())
    }
}
