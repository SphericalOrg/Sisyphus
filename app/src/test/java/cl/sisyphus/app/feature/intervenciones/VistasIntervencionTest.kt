package cl.sisyphus.app.feature.intervenciones

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class VistasIntervencionTest {
    @get:Rule val regla = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun bloqueo_sin_hora_de_retorno_ni_enlace_de_detalle() {
        var volvio = false
        regla.setContent {
            SisyphusTheme {
                BloqueoScreen(
                    BloqueoUi(TipoBloqueo.Estricto, "Chrome en pausa", "Modo de estudio", "Hay una regla activa"),
                    alVolver = { volvio = true },
                )
            }
        }
        regla.onNodeWithText("Chrome en pausa").assertIsDisplayed()
        regla.onNodeWithText("Disponible de nuevo", substring = true).assertDoesNotExist()
        regla.onNodeWithText("Ver mis reglas").assertDoesNotExist()
        regla.onNodeWithText("Volver al teléfono").performScrollTo().performClick()
        regla.runOnIdle { assertTrue(volvio) }
    }

    @Test
    fun la_espera_solo_avanza_al_recibir_nuevo_estado() {
        var abrio = false
        val espera = mutableStateOf(FriccionUi.Espera(8, 10))
        regla.setContent {
            SisyphusTheme {
                FriccionScreen(
                    aplicacion = "Chrome", mensaje = "Momento de pausa", friccion = espera.value,
                    alVolver = {}, alAbrir = { abrio = true }, alEscribir = {},
                )
            }
        }
        regla.mainClock.advanceTimeBy(10_000)
        regla.onNodeWithText("8").assertIsDisplayed()
        regla.onNodeWithText("Abrir Chrome").assertIsNotEnabled()
        regla.runOnIdle { espera.value = FriccionUi.Espera(0, 10) }
        regla.onNodeWithText("Abrir Chrome").performScrollTo().performClick()
        regla.runOnIdle { assertTrue(abrio) }
    }
}
