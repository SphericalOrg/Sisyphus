package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.testutil.DatosDemo
import cl.sisyphus.app.domain.calendario.CalendarioRepositorio
import cl.sisyphus.app.domain.uso.LimitesRepositorio
import cl.sisyphus.app.domain.perfiles.CatalogoRepositorio
import cl.sisyphus.app.domain.perfiles.PerfilesRepositorio
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import cl.sisyphus.app.testutil.bdEnMemoria
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Del paquete en primer plano a la decisión, con los datos de demostración cargados en Room. */
@RunWith(AndroidJUnit4::class)
class ObservadorVentanasTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves 15:10
    private val calendario = CalendarioRepositorio(db.calendarioDao()) { reloj.zona() }
    private val planificador = PlanificadorBloques(db, calendario, reloj, ProgramadorAlarmasEnMemoria())
    private val observador = ObservadorVentanas(
        "cl.sisyphus.app", CatalogoRepositorio(db.aplicacionDao()), OcurrenciasRepositorio(db.ocurrenciaDao()),
        PerfilesRepositorio(db.perfilDao()), calendario, LimitesRepositorio(db.limiteDiarioDao()),
        ConfiguracionRepositorio(db.configuracionDao()), reloj,
    )

    @After
    fun cerrar() = db.close()

    private suspend fun preparar() {
        assertEquals(5, DatosDemo.cargar(db, reloj))
        planificador.materializar()
        planificador.sincronizarEstados()
    }

    @Test
    fun datos_demo_crean_el_bloque_del_wireframe() = runTest {
        preparar()
        val enCurso = OcurrenciasRepositorio(db.ocurrenciaDao()).activasEn(reloj.ahora()).first().single()
        assertEquals("Estudio para certamen", enCurso.titulo)
        assertEquals(local(2026, 9, 24, 14, 30), enCurso.inicio)
        assertEquals(local(2026, 9, 24, 16, 30), enCurso.fin)
        // Cargar dos veces no duplica apps.
        assertEquals(5, DatosDemo.cargar(db, reloj))
    }

    @Test
    fun instagram_en_bloque_de_estudio_se_bloquea_hasta_el_fin() = runTest {
        preparar()
        val d = observador.evaluar("com.instagram.android")
        assertTrue(d is Decision.Bloquear)
        assertEquals(Causa.BLOQUE, (d as Decision.Bloquear).causa)
        assertEquals(local(2026, 9, 24, 16, 30), d.disponibleDesde)
    }

    @Test
    fun youtube_tiene_friccion_whatsapp_es_esencial_y_x_tiene_limite_0() = runTest {
        preparar()
        assertTrue(observador.evaluar("com.google.android.youtube") is Decision.Friccion)
        assertEquals(Decision.Permitir, observador.evaluar("com.whatsapp"))
        val x = observador.evaluar("com.twitter.android") as Decision.Bloquear
        assertEquals(Causa.LIMITE_DIARIO, x.causa)
    }

    @Test
    fun sisyphus_siempre_se_permite_y_lo_desconocido_no_se_evalua() = runTest {
        preparar()
        assertEquals(Decision.Permitir, observador.evaluar("cl.sisyphus.app"))
        assertNull(observador.evaluar("com.desconocida"))
    }

    @Test
    fun al_terminar_el_bloque_instagram_se_permite() = runTest {
        preparar()
        reloj.avanzar(Duration.ofHours(2)) // 17:10
        planificador.sincronizarEstados()
        assertEquals(Decision.Permitir, observador.evaluar("com.instagram.android"))
    }

    @Test
    fun permiso_revocado_solo_si_el_servicio_ya_habia_latido() = runTest {
        val almacen = object : AlmacenLatido {
            var l: Latido? = null
            override suspend fun leer() = l
            override suspend fun guardar(latido: Latido) { l = latido }
        }
        val periodos = PeriodosSinDatosRepositorio(db, reloj)
        val vigilante = VigilanteIntegridad(almacen, reloj, periodos, { 1 })
        vigilante.verificarPermiso(servicioActivo = false)
        assertNull(periodos.abierto().first()) // Onboarding sin terminar: no es un hueco

        vigilante.latir() // 15:10
        reloj.avanzar(Duration.ofMinutes(3)) // Forzar detención: el servicio se apaga sin avisar
        vigilante.verificarPermiso(servicioActivo = false)
        val abierto = periodos.abierto().first()!!
        assertEquals(MotivoSinDatos.PERMISO_REVOCADO, abierto.motivo)
        assertEquals(local(2026, 9, 24, 15, 10), abierto.inicio) // desde el último latido, no desde 15:13
    }
}
