package cl.sisyphus.app.feature.reglas.perfiles

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.demo.DatosFigma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class PerfilesScreenTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private val estado = EstadoPerfiles()
    private var probarRutaInexistente by mutableStateOf(false)
    private var volvioDeInexistente by mutableStateOf(false)

    @Before
    fun mostrarPerfiles() {
        regla.setContent {
            SisyphusTheme {
                if (probarRutaInexistente) {
                    val demo = remember { ContenedorDemo() }
                    EditorPerfilRuta(demo, 9999L) { volvioDeInexistente = true }
                } else {
                    var editando by remember { mutableStateOf(false) }
                    var perfilId by remember { mutableStateOf<Long?>(null) }
                    if (editando) {
                        EditorPerfil(estado, perfilId) { editando = false }
                    } else {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            PerfilesContenido(estado) {
                                perfilId = it
                                editando = true
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun nuevo_perfil_rechaza_nombre_vacio_o_repetido_y_conserva_notificaciones() {
        regla.onNodeWithText("Nuevo perfil").performScrollTo().performClick()
        val nombre = regla.onNode(hasSetTextAction())
        nombre.performTextReplacement("  ")
        regla.onNodeWithText("Guardar perfil").assertIsNotEnabled()
        nombre.performTextReplacement(" estudio ")
        regla.onNodeWithText("Guardar perfil").assertIsNotEnabled()
        nombre.performTextReplacement("Lectura")
        val inicial = estado.borrador(null)
        regla.onNodeWithTag("perfil-favoritos").performScrollTo().performClick()
        regla.onNodeWithTag("perfil-apps-permitidas").performScrollTo().performClick()
        regla.onNodeWithText("Guardar perfil").performClick()
        regla.onNodeWithText("Lectura").performScrollTo().assertIsDisplayed()
        regla.runOnIdle {
            val nuevo = estado.perfiles.single { it.nombre == "Lectura" }
            assertEquals(!inicial.favoritos, nuevo.favoritos)
            assertEquals(!inicial.appsPermitidas, nuevo.appsPermitidas)
        }
    }

    @Test
    fun volver_descarta_el_borrador_incluso_despues_de_confirmar_una_restriccion() {
        val inicial = estado.perfiles.toList()
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithText("YouTube").performScrollTo().performClick()
        regla.onNodeWithText("No se puede abrir durante el bloque").performClick()
        regla.onNodeWithText("Listo").performClick()
        regla.onNodeWithTag("perfil-app-${DatosFigma.YOUTUBE}").assert(hasText("Bloqueo total"))
        regla.onNode(hasSetTextAction()).performTextReplacement("Temporal")
        regla.onNodeWithContentDescription("Volver").performClick()
        regla.onNodeWithText("Estudio").assertExists()
        regla.runOnIdle { assertEquals(inicial, estado.perfiles) }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun ajusta_el_limite_de_youtube_solo_en_estudio() {
        val otros = estado.perfiles.filter { it.id != DatosFigma.PERFIL_ESTUDIO }
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithText("YouTube").performScrollTo().performClick()
        regla.onNodeWithText("YouTube en Estudio").assertExists()
        listOf(
            "Sin restricción durante el bloque",
            "Una pausa corta antes de abrirla",
            "No se puede abrir durante el bloque",
            "Un máximo de minutos durante el bloque",
        ).forEach { detalle ->
            regla.onNodeWithText(detalle).performScrollTo().performClick().assertIsSelected()
        }
        regla.onNodeWithText("15").assertExists()
        regla.onNodeWithContentDescription("Aumentar límite").performScrollTo().performClick()
        regla.onNodeWithText("20").assertExists()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.onNodeWithText("Guardar perfil").performClick()
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithTag("perfil-app-${DatosFigma.YOUTUBE}").assert(hasText("Límite 20 min"))
        regla.runOnIdle {
            val estudio = estado.perfiles.single { it.id == DatosFigma.PERFIL_ESTUDIO }
            assertEquals(RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 20), estudio.restriccion(DatosFigma.YOUTUBE))
            assertEquals(otros, estado.perfiles.filter { it.id != estudio.id })
        }
    }

    @Test
    fun sueno_muestra_todas_bloqueadas_y_whatsapp_esencial_no_editable() {
        regla.onNodeWithText("Sueño").assertExists()
        regla.onNodeWithText("Todas bloqueadas").assertExists()
        regla.onNodeWithText("Sueño").performClick()
        regla.onNodeWithTag("perfil-app-${DatosFigma.WHATSAPP}").performScrollTo()
            .assert(hasText("Esencial · siempre permitida"))
            .performClick()
        regla.onNodeWithText("Listo").assertDoesNotExist()
    }

    @Test
    fun selector_de_icono_y_eliminacion_de_perfil_no_predeterminado() {
        regla.onNodeWithText("General").performScrollTo().performClick()
        regla.onNodeWithText("Eliminar").assertDoesNotExist()
        regla.onNodeWithContentDescription("Volver").performClick()

        regla.onNodeWithText("Nuevo perfil").performScrollTo().performClick()
        regla.onNode(hasSetTextAction()).performTextReplacement("Lectura")
        regla.onNodeWithText("Luna").performClick().assertIsSelected()
        regla.onNodeWithText("Guardar perfil").performClick()
        regla.runOnIdle {
            assertEquals("luna", estado.perfiles.single { it.nombre == "Lectura" }.icono)
        }

        regla.onNodeWithText("Lectura").performScrollTo().performClick()
        regla.onNodeWithText("Eliminar").performClick()
        regla.onNodeWithTag("dialogo_eliminar_perfil").assertExists()
        regla.onNodeWithText("Confirmar eliminación").performClick()
        regla.runOnIdle {
            assertFalse(estado.perfiles.any { it.nombre == "Lectura" })
        }
    }

    @Test
    fun relajar_perfil_existente_muestra_aviso_y_dialogo_programado() {
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithText("Instagram").performScrollTo().performClick()
        regla.onNodeWithText("Sin restricción durante el bloque").performClick()
        regla.onNodeWithText("Listo").performClick()
        regla.waitUntil(5_000) {
            regla.onAllNodesWithTag("aviso_relajar_perfil").fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("Estás relajando este perfil").assertExists()
        regla.onNodeWithText("Guardar perfil").performClick()
        regla.onNodeWithTag("dialogo_programado").assertExists()
        regla.onNodeWithText("Entendido").performClick()
        regla.onNodeWithText("Estudio").assertExists()
        regla.runOnIdle {
            assertTrue(estado.pendientes.any { it.titulo.contains("Instagram") })
        }
    }

    @Test
    fun hoja_restriccion_aplica_preset_de_una_hora() {
        regla.onNodeWithText("Estudio").performClick()
        regla.onNodeWithText("YouTube").performScrollTo().performClick()
        regla.onNodeWithText("Un máximo de minutos durante el bloque").performScrollTo().performClick()
        regla.onNodeWithText("1 h").performScrollTo().performClick()
        regla.onNodeWithText("60").assertExists()
        regla.onNodeWithText("Listo").performScrollTo().performClick()
        regla.onNodeWithTag("perfil-app-${DatosFigma.YOUTUBE}").assert(hasText("Límite 60 min"))
    }

    @Test
    fun editor_perfil_ruta_con_id_inexistente_vuelve_sin_excepcion() {
        probarRutaInexistente = true
        regla.waitUntil(5_000) {
            ShadowLooper.idleMainLooper()
            volvioDeInexistente
        }
        assertTrue(volvioDeInexistente)
    }
}
