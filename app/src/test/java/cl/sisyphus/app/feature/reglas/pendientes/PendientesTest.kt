package cl.sisyphus.app.feature.reglas.pendientes

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import cl.sisyphus.app.core.contracts.fakes.FakeGestorCambios
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.LimiteApp
import cl.sisyphus.app.feature.reglas.ReglasScreen
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class PendientesTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private val reloj = RelojFalso()
    private val instagram = CambioPendiente(
        1, EntidadCambio.LIMITE_DIARIO, OperacionCambio.MODIFICAR, "minutos", "60", "90", "Instagram", null, 4,
        reloj.ahora(), local(2026, 9, 26, 0, 0),
    )
    private val estricto = CambioPendiente(
        2, EntidadCambio.CONFIGURACION, OperacionCambio.MODIFICAR, "modo_estricto", "true", "false", null, null, null,
        reloj.ahora(), local(2026, 9, 26, 0, 0),
    )

    @Before
    fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun restaurar() = Dispatchers.resetMain()

    @Test
    fun cancelar_quita_la_tarjeta_al_instante() = runTest {
        val vm = PendientesViewModel(FakeGestorCambios(listOf(instagram, estricto)), reloj)
        vm.pendientes.test {
            assertEquals(listOf("Instagram: 1 h → 1,5 h los jueves", "Modo estricto: encendido → apagado"), awaitItem().map { it.titulo })
            vm.cancelar(1)
            assertEquals(listOf(2L), awaitItem().map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun se_agrupan_por_fecha_de_entrada_en_vigor() = runTest {
        val vm = PendientesViewModel(FakeGestorCambios(listOf(instagram, estricto)), reloj)
        vm.grupos.test {
            val g = awaitItem().single()
            assertEquals("Se aplica el sábado 00:00", g.cuando)
            assertEquals(2, g.cambios.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun lista_vacia_muestra_el_estado_vacio() {
        regla.setContent { SisyphusTheme { CambiosPendientesScreen(emptyList(), {}, {}) } }
        regla.onNodeWithTag("sin_pendientes").assertExists()
    }

    @Test
    fun tarjeta_en_limites_y_boton_cancelar() {
        var cancelado = -1L
        val ui = instagram.aUi(reloj.ahora(), reloj.zona())
        regla.setContent {
            SisyphusTheme {
                ReglasScreen(
                    "Hoy · jueves",
                    listOf(LimiteApp(1, "Instagram", 60, null), LimiteApp(2, "TikTok", 30, null), LimiteApp(3, "X", 0, null)),
                    listOf(ui), {}, { cancelado = it }, {}, {},
                )
            }
        }
        regla.onNodeWithText("Cancelar").performClick()
        assertEquals(1L, cancelado)
    }

    @Test
    fun dialogo_se_aplicara() {
        regla.setContent { SisyphusTheme { DialogoCambioProgramado(instagram.aUi(reloj.ahora(), reloj.zona()), {}, {}) } }
        regla.onNodeWithText("Se aplicará el sábado 00:00").assertExists()
    }
}
