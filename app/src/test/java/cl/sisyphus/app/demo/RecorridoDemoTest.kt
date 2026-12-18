package cl.sisyphus.app.demo

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Pasos 2 y 4 del recorrido de la presentación con la app completa en modo demo: sin base de datos, permisos ni
 * servicio de accesibilidad.
 */
// Tamaño del teléfono de la presentación (Motorola edge 40 neo): con la pantalla por defecto de Robolectric los
// botones inferiores quedan fuera de la ventana.
@Config(qualifiers = "w411dp-h914dp-xxhdpi")
@RunWith(AndroidJUnit4::class)
class RecorridoDemoTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule()).around(regla)

    @Before
    fun soloEnModoDemo() = assumeTrue("Compilado con sisyphus.modoDemo=false", BuildConfig.MODO_DEMO)

    private fun esperarTexto(texto: String) {
        try {
            regla.waitUntil(5_000) { regla.onAllNodes(hasText(texto)).fetchSemanticsNodes().isNotEmpty() }
        } catch (e: Throwable) {
            println("DEPURAR esperando '$texto':\n" + regla.onRoot(useUnmergedTree = true).printToString())
            throw e
        }
    }

    @Test
    fun inicio_y_bloque_rapido() {
        esperarTexto("Estudio para certamen")
        regla.onNodeWithText("2 excepciones activas").assertExists()
        regla.onNodeWithText("Sisyphus no está vigilando").assertDoesNotExist()

        regla.onNodeWithContentDescription("Bloque rápido").performClick()
        regla.onNodeWithTag("hoja_bloque_rapido").assertExists()
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithText("Empezar ahora").performClick()
        esperarTexto("Estudio (45 min)")
        regla.onNodeWithText("BLOQUE RÁPIDO · PERFIL ESTUDIO").assertExists()
    }

    @Test
    fun limites_instagram_y_cambio_pendiente() {
        regla.onNodeWithText("Reglas", useUnmergedTree = true).performClick()
        esperarTexto("Instagram")
        regla.onNodeWithText("Instagram: 1 h → 1,5 h los jueves").assertExists()
        regla.onNodeWithText("Siempre bloqueada").assertExists()

        regla.onNodeWithText("Instagram").performClick()
        esperarTexto("Límite de uso diario")
        regla.onNodeWithContentDescription("Sumar 15 minutos").performClick()
        regla.onNodeWithContentDescription("Sumar 15 minutos").performClick()
        esperarTexto("Estás relajando tu límite")
        regla.onNodeWithText("Guardar cambios").performClick()
        esperarTexto("Se aplicará mañana")
        regla.onNodeWithText("Entendido").performClick()
        regla.onNodeWithTag("dialogo_programado").assertDoesNotExist()
    }
}
