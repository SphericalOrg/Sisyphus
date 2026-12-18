package cl.sisyphus.app.feature.calendario

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.demo.ContenedorDemo
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class CalendarioScreenTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private lateinit var contenedor: ContenedorDemo
    private val hoy: LocalDate get() = contenedor.reloj.ahoraLocal().toLocalDate()

    private fun eventosDeHoy(): List<EventoUi> =
        contenedor.calendario.agenda.value
            .map { it.aUi(contenedor.reloj.zona()) }
            .eventosDelDia(hoy)

    @Before
    fun mostrar() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        contenedor = ContenedorDemo()
        regla.setContent { SisyphusTheme { CalendarioRuta(contenedor, {}, {}) } }
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun elegir_dia_crear_repetir_y_eliminar() {
        val viernes = hoy.with(DayOfWeek.FRIDAY)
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
        val original = eventosDeHoy()
        regla.onNodeWithText("Almuerzo con amigos").performScrollTo().performClick()
        regla.onNodeWithTag("tiempo_libre").assertIsOn().performScrollTo().performClick()
        regla.onNodeWithTag("perfil_bloque").assertExists()
        regla.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Cambio sin guardar")
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.onNodeWithText("Almuerzo con amigos").assertExists()
        regla.runOnIdle { assertEquals(original, eventosDeHoy()) }
    }

    @Test
    @Config(qualifiers = "w411dp-h914dp-xxhdpi")
    fun elegir_perfil_y_excepcion_se_aplica_solo_al_guardar() {
        val original = eventosDeHoy().first { it.titulo == "Investigar para el informe" }
        val perfil = contenedor.perfiles.perfiles.value.first { it.nombre == "Sueño" }
        val app = contenedor.catalogo.apps.first { !it.esEsencial && it.id !in original.excepciones }
        regla.onNodeWithText(original.titulo).performScrollTo().performClick()
        regla.onNodeWithTag("perfil_bloque").performScrollTo().performClick()
        regla.onNodeWithText(perfil.nombre).performClick()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.onNodeWithText("Agregar").performScrollTo().performClick()
        regla.onNodeWithText(app.nombre).performScrollTo().performClick()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.runOnIdle {
            assertEquals(original, eventosDeHoy().first { it.id == original.id })
        }
        regla.onNodeWithText("Guardar bloque").performClick()
        regla.runOnIdle {
            val editado = eventosDeHoy().first { it.id == original.id }
            assertEquals(perfil.id, editado.perfilId)
            assertTrue(app.id in editado.excepciones)
        }
    }

    @Test
    fun convertir_bloque_a_tiempo_libre_descarta_perfil_y_excepciones() {
        val evento = eventosDeHoy().first { it.titulo == "Investigar para el informe" }
        regla.onNodeWithText(evento.titulo).performScrollTo().performClick()
        regla.onNodeWithTag("tiempo_libre").assertIsOff().performClick()
        regla.onNodeWithText(
            "Al guardar como tiempo libre se descartarán el perfil y las excepciones de este bloque.",
            substring = true,
        ).assertExists()
        regla.onNodeWithTag("perfil_bloque").assertDoesNotExist()
        regla.onNodeWithText("Agregar").assertDoesNotExist()
        regla.onNodeWithText("Guardar evento").performClick()
        regla.runOnIdle {
            val guardado = eventosDeHoy().first { it.id == evento.id }
            assertTrue(guardado.libre)
            assertEquals(null, guardado.perfilId)
            assertTrue(guardado.excepciones.isEmpty())
        }
    }

    @Test
    fun navegar_entre_semanas_y_volver_a_hoy() {
        regla.onNodeWithText("Jueves 24").assertExists()
        regla.onNodeWithText("Hoy").assertDoesNotExist()

        regla.onNodeWithContentDescription("Semana siguiente").performClick()
        regla.onNodeWithText("Jueves 1").assertExists()
        regla.onNodeWithText("Hoy").assertExists()

        regla.onNodeWithText("Hoy").performClick()
        regla.onNodeWithText("Jueves 24").assertExists()
        regla.onNodeWithText("Hoy").assertDoesNotExist()

        regla.onNodeWithContentDescription("Semana anterior").performClick()
        regla.onNodeWithText("Jueves 17").assertExists()
        regla.onNodeWithText("Hoy").assertExists()
    }

    @Test
    fun bloque_en_curso_no_se_puede_eliminar_ni_relajar() {
        regla.onNodeWithText("Estudio para certamen").performScrollTo().performClick()
        regla.onNodeWithText("Bloque en curso").assertExists()
        regla.onNodeWithText("Eliminar").assertDoesNotExist()
        regla.onNodeWithTag("tiempo_libre").performScrollTo().assertIsNotEnabled()
        regla.onNodeWithTag("perfil_bloque").performScrollTo().assertIsNotEnabled()
        regla.onNodeWithText("Agregar").performScrollTo().assertIsNotEnabled()
        regla.onNodeWithText("Bloque en curso: solo puedes alargar el fin o quitar excepciones.").assertExists()
    }

    @Test
    fun desactivar_tiempo_libre_asigna_perfil_predeterminado() {
        regla.onNodeWithText("Almuerzo con amigos").performScrollTo().performClick()
        regla.onNodeWithTag("tiempo_libre").assertIsOn().performScrollTo().performClick()
        regla.onNodeWithTag("perfil_bloque").performScrollTo().assert(hasText("General"))
        regla.onNodeWithText("Guardar bloque").performClick()
        regla.onNodeWithText("Almuerzo con amigos").assert(hasText("General"))
        regla.onNodeWithText("sin perfil", substring = true).assertDoesNotExist()
        regla.runOnIdle {
            val guardado = eventosDeHoy().first { it.titulo == "Almuerzo con amigos" }
            assertFalse(guardado.libre)
            assertEquals(contenedor.configuracion.configuracion.value.perfilPredeterminadoId, guardado.perfilId)
        }
    }

    @Test
    fun elegir_excepciones_excluye_apps_esenciales() {
        regla.onNodeWithText("Investigar para el informe").performScrollTo().performClick()
        regla.onNodeWithText("Agregar").performScrollTo().performClick()
        regla.onNodeWithText("Instagram").assertExists()
        regla.onNodeWithText("WhatsApp").assertDoesNotExist()
    }
}
