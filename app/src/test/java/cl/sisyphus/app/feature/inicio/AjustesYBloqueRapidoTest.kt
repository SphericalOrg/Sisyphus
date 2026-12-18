package cl.sisyphus.app.feature.inicio

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.domain.calendario.CalendarioRepositorio
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import cl.sisyphus.app.domain.motor.ConfiguracionRepositorio
import cl.sisyphus.app.domain.motor.GestorCambiosImpl
import cl.sisyphus.app.domain.motor.ObservadorBloques
import cl.sisyphus.app.domain.motor.PlanificadorBloques
import cl.sisyphus.app.domain.motor.ProgramadorAlarmasEnMemoria
import cl.sisyphus.app.domain.perfiles.CatalogoRepositorio
import cl.sisyphus.app.domain.perfiles.PerfilesRepositorio
import cl.sisyphus.app.feature.inicio.BloqueRapidoViewModel
import cl.sisyphus.app.feature.inicio.HojaBloqueRapido
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.PERFIL_GENERAL
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.bdEnMemoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** Integración pantalla → ViewModel → motor → Room para Ajustes (CU-12) y Bloque rápido (CU-11). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class AjustesYBloqueRapidoTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves 15:10
    private val alarmas = ProgramadorAlarmasEnMemoria()
    private val perfiles = PerfilesRepositorio(db.perfilDao())
    private val configuracion = ConfiguracionRepositorio(db.configuracionDao())
    private val gestor = GestorCambiosImpl(
        db, listOf(AplicadorConfiguracion(db.configuracionDao(), db.perfilDao(), reloj)), reloj, alarmas,
        CatalogoRepositorio(db.aplicacionDao()), perfiles,
    )
    private val planificador = PlanificadorBloques(
        db, CalendarioRepositorio(db.calendarioDao()) { reloj.zona() }, reloj, alarmas, object : ObservadorBloques {},
    )

    @Before
    fun main() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun cerrar() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun esperar() = repeat(5) {
        ShadowLooper.idleMainLooper()
        Thread.sleep(30)
    }

    private fun estricto() = runBlocking { db.configuracionDao().leer().modoEstricto }

    @Test
    fun encender_modo_estricto_es_inmediato_y_apagarlo_queda_programado() {
        val vm = AjustesViewModel(configuracion, perfiles, gestor, reloj)
        regla.setContent { SisyphusTheme { AjustesScreen(vm.estado.value, {}, vm::cambiarModoEstricto, vm::cambiarEscalaGrises, vm::cerrarDialogo, vm::cancelar) } }
        esperar()
        assertEquals("General", vm.estado.value.perfilPredeterminado)

        vm.cambiarModoEstricto(true)
        esperar()
        assertTrue(estricto())
        assertTrue(vm.estado.value.modoEstricto)

        vm.cambiarModoEstricto(false)
        esperar()
        assertTrue(estricto()) // sigue encendido hasta que venza la espera
        assertEquals("Modo estricto: encendido → apagado", vm.estado.value.programado?.titulo)
        assertEquals(1, vm.estado.value.pendientes.size)

        vm.cancelar(vm.estado.value.programado!!.id)
        esperar()
        assertEquals(0, vm.estado.value.pendientes.size)
    }

    @Test
    fun ajustes_muestra_el_cambio_pendiente() {
        val vm = AjustesViewModel(configuracion, perfiles, gestor, reloj)
        vm.cambiarModoEstricto(true)
        esperar()
        vm.cambiarModoEstricto(false)
        esperar()
        val e = vm.estado.value
        regla.setContent { SisyphusTheme { AjustesScreen(e.copy(programado = null), {}, {}, {}, {}, {}) } }
        regla.onNodeWithText("Modo estricto: encendido → apagado").assertExists()
    }

    @Test
    fun bloque_rapido_de_45_min_con_estudio() {
        val vm = BloqueRapidoViewModel(perfiles, configuracion, planificador, reloj)
        esperar()
        assertEquals(PERFIL_GENERAL, vm.estado.value.perfilId) // predeterminado
        vm.abrir()
        vm.elegirPerfil(PERFIL_ESTUDIO)
        assertEquals("Terminará a las 15:55", vm.estado.value.terminaA)

        regla.setContent { SisyphusTheme { HojaBloqueRapido(vm.estado.value, {}, vm::elegirDuracion, vm::elegirPerfil, vm::empezar) } }
        regla.onNodeWithTag("hoja_bloque_rapido").assertExists()
        regla.onNodeWithText("Sueño").assertExists()
        regla.onNodeWithText("Empezar ahora").performClick()
        esperar()

        assertFalse(vm.estado.value.visible)
        assertEquals("Bloque rápido iniciado · termina 15:55", vm.estado.value.toast)
        val o = runBlocking { db.ocurrenciaDao().vigentes() }.single()
        assertEquals(EstadoOcurrencia.EN_CURSO, o.estado)
        assertEquals(PERFIL_ESTUDIO, o.perfilId)
        assertNotNull(alarmas.fines[o.id])
    }
}
