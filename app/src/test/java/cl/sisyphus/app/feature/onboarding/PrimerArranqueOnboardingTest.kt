package cl.sisyphus.app.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@Config(qualifiers = "w360dp-h800dp-xxhdpi")
@RunWith(AndroidJUnit4::class)
class PrimerArranqueOnboardingTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule(completado = false)).around(regla)

    @Before
    fun soloEnModoDemo() = assumeTrue(BuildConfig.MODO_DEMO)

    @Test
    fun primera_apertura_muestra_onboarding_y_solo_listo_lo_marca_completado() {
        val prefs = PreferenciasOnboarding(regla.activity)
        regla.onNodeWithText("Tú pones las reglas.\nSisyphus las cumple.").assertIsDisplayed()
        regla.onNodeWithContentDescription("Ajustes").assertDoesNotExist()
        assertFalse(prefs.completado())

        listOf("Siguiente", "Siguiente", "Empezar", "Continuar", "Continuar").forEach {
            regla.onNodeWithText(it).performClick()
        }
        regla.onNodeWithText("Elige tus apps restringidas").assertIsDisplayed()
        assertFalse(prefs.completado())
        regla.onNodeWithText("Listo").performClick()
        regla.onNodeWithContentDescription("Ajustes").assertIsDisplayed()
        assertTrue(prefs.completado())

        // La recreación de la Activity mantiene Inicio y no vuelve a mostrar onboarding.
        regla.activityRule.scenario.recreate()
        regla.onNodeWithContentDescription("Ajustes").assertIsDisplayed()
        regla.onNodeWithText("Tú pones las reglas.\nSisyphus las cumple.").assertDoesNotExist()
        regla.onNodeWithText("Progreso", useUnmergedTree = true).performClick()
        regla.onNodeWithText("Rocky va subiendo").assertIsDisplayed()
        regla.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Ajustes").performClick()
        regla.onNodeWithText("Ver onboarding").performScrollTo().performClick()
        regla.onNodeWithText("Tú pones las reglas.\nSisyphus las cumple.").assertIsDisplayed()
        assertTrue(prefs.completado())
    }

    @Test
    fun avance_incompleto_no_marca_onboarding_completado() {
        regla.onNodeWithText("Siguiente").performClick()
        regla.onNodeWithText("Así funciona").assertIsDisplayed()
        assertFalse(PreferenciasOnboarding(regla.activity).completado())
        regla.runOnUiThread { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNodeWithText("Tú pones las reglas.\nSisyphus las cumple.").assertIsDisplayed()
        assertFalse(PreferenciasOnboarding(regla.activity).completado())
    }
}
