package cl.sisyphus.app.feature.calendario

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class CalendarioPerfilesTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule()).around(regla)

    @Test
    fun editar_perfiles_desde_un_bloque_conserva_el_borrador_y_actualiza_el_selector() {
        assumeTrue(BuildConfig.MODO_DEMO)
        regla.onNodeWithText("Calendario", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Nuevo bloque").performClick()
        regla.onNode(hasSetTextAction()).performTextReplacement("Preparar exposición")
        regla.onNodeWithTag("perfil_bloque").performScrollTo().performClick()
        regla.onNodeWithText("Editar perfiles").performScrollTo().performClick()
        regla.onNodeWithText("Nuevo perfil").performScrollTo().performClick()
        regla.onNode(hasSetTextAction()).performTextReplacement("Presentación")
        regla.onNodeWithText("Guardar perfil").performClick()
        regla.onNodeWithText("Presentación").assertExists()
        regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNode(hasSetTextAction()).assertTextContains("Preparar exposición")
        regla.onNodeWithTag("perfil_bloque").performScrollTo().performClick()
        regla.onNodeWithText("Presentación").performScrollTo().performClick()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.onNodeWithText("Guardar bloque").performClick()
        regla.onNodeWithText("Preparar exposición").assert(hasText("Presentación"))
    }

    @Test
    fun cambiar_de_pestana_no_deja_borrador_pegado() {
        assumeTrue(BuildConfig.MODO_DEMO)
        regla.onNodeWithText("Calendario", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Nuevo bloque").performClick()
        regla.onNode(hasSetTextAction()).performTextReplacement("Borrador temporal")
        regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNodeWithContentDescription("Nuevo bloque").assertExists()

        regla.onNodeWithText("Reglas", useUnmergedTree = true).performClick()
        regla.onNodeWithText("Perfiles y límites").assertExists()

        regla.onNodeWithText("Calendario", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Nuevo bloque").assertExists()
        regla.onNodeWithContentDescription("Nuevo bloque").performClick()
        regla.onNodeWithText("Borrador temporal").assertDoesNotExist()
    }
}
