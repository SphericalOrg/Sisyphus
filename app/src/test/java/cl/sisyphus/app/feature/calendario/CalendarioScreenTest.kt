package cl.sisyphus.app.feature.calendario

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.feature.reglas.perfiles.EstadoPerfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class CalendarioScreenTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private val agenda = EstadoCalendario()
    private val perfiles = EstadoPerfiles()

    @Before
    fun mostrar() {
        regla.setContent { SisyphusTheme { CalendarioRuta(agenda, perfiles, {}, {}) } }
    }

    @Test
    fun elegir_dia_crear_repetir_y_eliminar() {
        val viernes = agenda.hoy.with(DayOfWeek.FRIDAY)
        regla.onNodeWithText(viernes.dayOfMonth.toString()).performClick()
        regla.onNodeWithText("Viernes ${viernes.dayOfMonth}").assertExists()
        regla.onNodeWithContentDescription("Nuevo bloque").performClick()
        regla.onNode(hasSetTextAction()).performTextReplacement("Taller de gráfica")
        regla.onNodeWithTag("repetir_5").performClick()
        regla.onNodeWithTag("repetir_6").performClick()
        regla.onNodeWithText("Guardar bloque").performClick()
        regla.onNodeWithText("Taller de gráfica").performScrollTo().performClick()
        regla.onNodeWithTag("repetir_5").assertIsOn()
        regla.onNodeWithTag("repetir_6").assertIsOn()
        regla.onNodeWithText("Eliminar").performClick()
        regla.onNodeWithText("Cancelar").performClick()
        regla.onNodeWithText("Eliminar").performClick()
        regla.onNodeWithText("Confirmar eliminación").performClick()
        regla.onNodeWithText("Viernes ${viernes.dayOfMonth}").assertExists()
        regla.onNodeWithText("Taller de gráfica").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun volver_descarta_titulo_y_tiempo_libre() {
        val original = agenda.eventos(agenda.hoy)
        regla.onNodeWithText("Almuerzo con amigos").performScrollTo().performClick()
        regla.onNodeWithTag("tiempo_libre").assertIsOn().performScrollTo().performClick()
        regla.onNodeWithTag("perfil_bloque").assertExists()
        regla.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Cambio sin guardar")
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.onNodeWithText("Almuerzo con amigos").assertExists()
        regla.runOnIdle { assertEquals(original, agenda.eventos(agenda.hoy)) }
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xxhdpi")
    fun elegir_perfil_y_excepcion_se_aplica_solo_al_guardar() {
        val original = agenda.eventos(agenda.hoy).first { it.titulo == "Investigar para el informe" }
        val perfil = perfiles.perfiles.first { it.nombre == "Sueño" }
        val app = perfiles.apps.first { it.id !in original.excepciones }
        regla.onNodeWithText(original.titulo).performScrollTo().performClick()
        regla.onNodeWithTag("perfil_bloque").performScrollTo().performClick()
        regla.onNodeWithText(perfil.nombre).performClick()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.onNodeWithText("Agregar").performScrollTo().performClick()
        regla.onNodeWithText(app.nombre).performScrollTo().performClick()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.runOnIdle {
            assertEquals(original, agenda.eventos(agenda.hoy).first { it.id == original.id })
        }
        regla.onNodeWithText("Guardar bloque").performClick()
        regla.runOnIdle {
            val editado = agenda.eventos(agenda.hoy).first { it.id == original.id }
            assertEquals(perfil.id, editado.perfilId)
            assertTrue(app.id in editado.excepciones)
        }
    }

    @Test
    fun convertir_bloque_a_tiempo_libre_descarta_perfil_y_excepciones() {
        val evento = agenda.eventos(agenda.hoy).first { it.titulo == "Investigar para el informe" }
        regla.onNodeWithText(evento.titulo).performScrollTo().performClick()
        regla.onNodeWithTag("tiempo_libre").assertIsOff().performClick()
        regla.onNodeWithTag("perfil_bloque").assertDoesNotExist()
        regla.onNodeWithText("Agregar").assertDoesNotExist()
        regla.onNodeWithText("Guardar evento").performClick()
        regla.runOnIdle {
            val guardado = agenda.eventos(agenda.hoy).first { it.id == evento.id }
            assertTrue(guardado.libre)
            assertEquals(null, guardado.perfilId)
            assertTrue(guardado.excepciones.isEmpty())
        }
    }
}
