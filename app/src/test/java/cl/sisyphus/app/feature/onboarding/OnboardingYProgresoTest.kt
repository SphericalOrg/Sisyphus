package cl.sisyphus.app.feature.onboarding

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import cl.sisyphus.app.core.designsystem.Dimens
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@Config(qualifiers = "w360dp-h800dp-xxhdpi")
@RunWith(AndroidJUnit4::class)
class OnboardingYProgresoTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule()).around(regla)

    @Before
    fun soloEnModoDemo() = assumeTrue(BuildConfig.MODO_DEMO)

    @Test
    fun completa_onboarding_y_conserva_selecciones_al_volver() {
        regla.onNodeWithContentDescription("Ajustes").performClick()
        regla.onNodeWithText("Ver onboarding").performScrollTo().performClick()
        regla.onNodeWithText("Tú pones las reglas.\nSisyphus las cumple.").assertIsDisplayed()

        pulsar("Siguiente")
        regla.onNodeWithText("Así funciona").assertIsDisplayed()
        regla.runOnUiThread { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNodeWithContentDescription("Página 1 de 3").assertIsSelected()
        pulsar("Siguiente")
        pulsar("Siguiente")
        regla.onNodeWithText("Conoce a Rocky").assertIsDisplayed()
        regla.onNodeWithText("Vuelve a la base").assertIsDisplayed()
        pulsar("Empezar")

        regla.onNodeWithText("Permisos").assertIsDisplayed()
        regla.onAllNodesWithText("Permitir")[0].performClick()
        regla.onNodeWithText("Permitido").assertIsDisplayed()
        pulsar("Continuar")

        regla.onNodeWithText("Conecta tu calendario").assertIsDisplayed()
        pulsar("Usar otra cuenta")
        pulsar("Alex Rivera · Estudios")
        regla.onNodeWithText("alex.estudios@example.com").assertIsDisplayed()
        regla.onNodeWithText("Personal").assertIsOn().performTouchInput { click(center) }.assertIsOff()
        regla.onNodeWithText("Cumpleaños").performScrollTo().assertIsOff().tocarControlFinal().assertIsOn()
        regla.onNodeWithText("Calendario del teléfono").performScrollTo().assertIsOn().tocarControlFinal().assertIsOff()
        pulsar("Continuar")

        regla.onNodeWithText("Elige tus apps restringidas").assertIsDisplayed()
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.onNodeWithText("Personal").assertIsOff()
        regla.onNodeWithText("Cumpleaños").assertIsOn()
        regla.onNodeWithText("Calendario del teléfono").assertIsOff()
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.onNodeWithText("Permitido").assertIsDisplayed()
        pulsar("Continuar")
        pulsar("Continuar")

        regla.onNodeWithText("Instagram").assertIsOn()
        regla.onNodeWithContentDescription("Buscar apps").performTextInput("net")
        regla.onNodeWithText("Instagram").assertDoesNotExist()
        regla.onNodeWithText("Netflix").assertIsOff().tocarControlFinal().assertIsOn()
        regla.onNodeWithText("5 apps seleccionadas · puedes cambiarlas después").assertExists()
        regla.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        regla.onNodeWithText("Netflix").performScrollTo().assertIsOn()
        pulsar("Listo")

        regla.onNodeWithContentDescription("Ajustes").assertExists()
        regla.onNodeWithText("Elige tus apps restringidas").assertDoesNotExist()
    }

    @Test
    fun progreso_muestra_rocky_racha_y_grafico_sin_perder_la_barra_inferior() {
        regla.onNodeWithText("Progreso", useUnmergedTree = true).performClick()
        regla.onNodeWithText("Rocky va subiendo").assertIsDisplayed()
        regla.onNodeWithText("5 días de racha").assertIsDisplayed()
        regla.onNodeWithText("Mejor racha: 9 días").assertIsDisplayed()
        regla.onNodeWithText("Uso por día").performScrollTo().assertIsDisplayed()
        regla.onNodeWithContentDescription("Disminución del 35%").assertExists()
        regla.onNodeWithContentDescription("Hoy, 48 minutos").performScrollTo().assertIsDisplayed()
        regla.onNode(hasText("Progreso") and hasClickAction()).assertIsSelected()
        regla.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Ajustes").assertExists()
    }

    private fun pulsar(texto: String) {
        regla.onNodeWithText(texto).performClick()
    }

    private fun SemanticsNodeInteraction.tocarControlFinal() = performTouchInput {
        click(Offset(right - (Dimens.Check / 2).toPx(), centerY))
    }
}
