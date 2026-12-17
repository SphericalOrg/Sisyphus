package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import cl.sisyphus.app.testutil.bdEnMemoria
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntegridadTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso()
    private val periodos = PeriodosSinDatosRepositorio(db, reloj)
    private var arranques = 1
    private val almacen = object : AlmacenLatido {
        var latido: Latido? = null
        override suspend fun leer() = latido
        override suspend fun guardar(latido: Latido) {
            this.latido = latido
        }
    }
    private val vigilante = VigilanteIntegridad(almacen, reloj, periodos, { arranques })

    @After
    fun cerrar() = db.close()

    private suspend fun todos() = periodos.entre(local(2026, 1, 1, 0, 0), local(2027, 1, 1, 0, 0)).first()

    @Test
    fun latido_viejo_con_reinicio_crea_periodo_dispositivo_apagado() = runTest {
        vigilante.alArrancar()
        val antes = reloj.ahora()
        reloj.avanzar(Duration.ofHours(5))
        arranques = 2
        assertEquals(MotivoSinDatos.DISPOSITIVO_APAGADO, vigilante.alArrancar())
        val p = todos().single()
        assertEquals(antes to reloj.ahora(), p.inicio to p.fin)
    }

    @Test
    fun latido_viejo_sin_reinicio_es_servicio_detenido_y_latido_reciente_no_crea_nada() = runTest {
        vigilante.alArrancar()
        reloj.avanzar(Duration.ofSeconds(90))
        assertNull(vigilante.alArrancar())
        reloj.avanzar(Duration.ofMinutes(30))
        assertEquals(MotivoSinDatos.SERVICIO_DETENIDO, vigilante.alArrancar())
    }

    @Test
    fun reportes_solapados_se_fusionan() = runTest {
        val t = reloj.ahora()
        periodos.reportar(t, t.plusSeconds(600), MotivoSinDatos.SERVICIO_DETENIDO)
        periodos.reportar(t.plusSeconds(300), t.plusSeconds(900), MotivoSinDatos.SERVICIO_DETENIDO)
        periodos.reportar(t.plusSeconds(900), t.plusSeconds(1200), MotivoSinDatos.DISPOSITIVO_APAGADO) // contiguo
        val p = todos().single()
        assertEquals(t to t.plusSeconds(1200), p.inicio to p.fin)
        assertEquals(MotivoSinDatos.DISPOSITIVO_APAGADO, p.motivo) // P34: gana el motivo de mayor prioridad
    }

    @Test
    fun permiso_revocado_abre_un_solo_periodo_y_se_cierra_al_volver() = runTest {
        vigilante.permisoRevocado()
        reloj.avanzar(Duration.ofMinutes(10))
        vigilante.permisoRevocado() // no abre otro
        assertEquals(MotivoSinDatos.PERMISO_REVOCADO, periodos.abierto().first()?.motivo)
        reloj.avanzar(Duration.ofMinutes(10))
        vigilante.permisoRestituido()
        assertNull(periodos.abierto().first())
        assertEquals(Duration.ofMinutes(20), todos().single().let { Duration.between(it.inicio, it.fin) })
    }

    @Test
    fun cobertura_con_periodos_que_empiezan_antes_y_terminan_despues() = runTest {
        // Bloque 14:30–16:30. Sin datos 14:00–14:45 y 16:15–17:00 → 15 + 15 = 30 min (25 %).
        periodos.reportar(local(2026, 9, 24, 14, 0), local(2026, 9, 24, 14, 45), MotivoSinDatos.SERVICIO_DETENIDO)
        periodos.reportar(local(2026, 9, 24, 16, 15), local(2026, 9, 24, 17, 0), MotivoSinDatos.SERVICIO_DETENIDO)
        assertEquals(30.minutes, periodos.coberturaDe(local(2026, 9, 24, 14, 30), local(2026, 9, 24, 16, 30)))
    }

    @Test
    fun cobertura_de_un_periodo_abierto_llega_hasta_ahora() = runTest {
        periodos.abrir(local(2026, 9, 24, 15, 0), MotivoSinDatos.PERMISO_REVOCADO) // ahora = 15:10
        assertEquals(10.minutes, periodos.coberturaDe(local(2026, 9, 24, 14, 30), local(2026, 9, 24, 16, 30)))
    }

    @Test
    fun un_reporte_dentro_del_periodo_abierto_se_ignora() = runTest {
        periodos.abrir(local(2026, 9, 24, 15, 0), MotivoSinDatos.PERMISO_REVOCADO)
        periodos.reportar(local(2026, 9, 24, 15, 2), local(2026, 9, 24, 15, 5), MotivoSinDatos.SERVICIO_DETENIDO)
        assertEquals(1, todos().size)
    }
}
