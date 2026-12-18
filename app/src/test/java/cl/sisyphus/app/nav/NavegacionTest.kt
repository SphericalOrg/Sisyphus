package cl.sisyphus.app.nav

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavegacionTest {
    @get:Rule
    val regla = createAndroidComposeRule<MainActivity>()

    @Test
    fun se_puede_llegar_a_las_cuatro_pestanas() {
        val calendario = if (BuildConfig.MODO_DEMO) "Jueves 24" else "Pendiente: Jun"
        listOf("Calendario" to calendario, "Reglas" to "Perfiles y límites", "Progreso" to "Pendiente: Alvaro y Felipe")
            .forEach { (pestana, banner) ->
                regla.onNodeWithText(pestana, useUnmergedTree = true).performClick()
                regla.onNodeWithText(banner).assertExists()
            }
        regla.onNodeWithText("Inicio", useUnmergedTree = true).performClick()
    }
}
