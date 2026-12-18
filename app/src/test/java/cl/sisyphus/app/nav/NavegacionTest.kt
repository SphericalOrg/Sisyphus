package cl.sisyphus.app.nav

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavegacionTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule()).around(regla)

    @Test
    fun se_puede_llegar_a_las_cuatro_pestanas() {
        regla.onNodeWithText("Calendario", useUnmergedTree = true).performClick()
        regla.onNodeWithContentDescription("Nuevo bloque").assertExists()

        listOf("Reglas" to "Perfiles y límites", "Progreso" to "Rocky va subiendo")
            .forEach { (pestana, titulo) ->
                regla.onNodeWithText(pestana, useUnmergedTree = true).performClick()
                regla.onNodeWithText(titulo).assertExists()
            }
        regla.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
    }
}
