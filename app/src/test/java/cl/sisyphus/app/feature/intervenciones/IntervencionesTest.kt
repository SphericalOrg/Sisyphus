package cl.sisyphus.app.feature.intervenciones

import android.graphics.Insets
import android.view.WindowInsets
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.drawToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.MainActivity
import cl.sisyphus.app.testutil.EstadoOnboardingRule
import cl.sisyphus.app.core.designsystem.Palette
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h914dp-xxhdpi")
class IntervencionesTest {
    private val regla = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val reglas = RuleChain.outerRule(EstadoOnboardingRule()).around(regla)

    @Before
    fun abrirDemo() {
        assumeTrue(BuildConfig.MODO_DEMO)
        regla.onNodeWithContentDescription("Ajustes").performClick()
        texto("Demo de intervenciones").performScrollTo().performClick()
    }

    private fun texto(valor: String) = regla.onNodeWithText(valor)

    private fun elegir(cuadro: Cuadro) {
        texto(cuadro.titulo).performScrollTo().performClick()
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun botones_accesibles_en_pantalla_pequena() {
        elegir(Cuadro.Frase)
        texto("No abrir, volver").performScrollTo().assertIsDisplayed().performClick()
        texto("TikTok").performClick()
        texto("Ver mi calendario").performScrollTo().assertIsDisplayed().performClick()
        regla.onNode(hasText("Calendario") and isSelected()).assertIsDisplayed()
    }

    @Test
    fun recorrido_de_instagram_con_cuenta_atras_y_minuto_extra() {
        texto("Iniciar recorrido").performClick()
        texto("Instagram").performClick()
        texto("Abrir Instagram").assertIsNotEnabled()
        texto("3").assertIsDisplayed()
        regla.mainClock.advanceTimeBy(1_100)
        texto("2").assertIsDisplayed()
        regla.mainClock.advanceTimeBy(1_000)
        texto("1").assertIsDisplayed()
        texto("Abrir Instagram").assertIsNotEnabled()
        regla.mainClock.advanceTimeBy(1_000)
        texto("LISTO").assertIsDisplayed()
        texto("Abrir Instagram").assertIsEnabled().performClick()
        regla.mainClock.advanceTimeBy(5_100)
        texto("Se acabó tu tiempo en Instagram").assertIsDisplayed()
        texto("+1 minuto").performClick()
        texto("Minuto extra · 1:00").assertIsDisplayed()
        regla.mainClock.advanceTimeBy(1_100)
        texto("Minuto extra · 0:59").assertIsDisplayed()
        regla.mainClock.advanceTimeBy(58_000)
        texto("Minuto extra · 0:01").assertIsDisplayed()
        regla.mainClock.advanceTimeBy(1_000)
        texto("TikTok").performClick()
        texto("TikTok está bloqueada").assertIsDisplayed()
        texto("Volver al teléfono").performClick()
        texto("YouTube").performClick()
        texto("Ya no queda tiempo de YouTube hoy").assertIsDisplayed()
        texto("Ver mis límites").performClick()
        texto("Perfiles y límites").assertIsDisplayed()
    }

    @Test
    fun frase_y_aviso_nocturno_desde_el_indice() {
        elegir(Cuadro.Frase)
        val frase = "Elijo abrir Instagram aunque estoy en mi bloque de estudio."
        val campo = regla.onNodeWithContentDescription("Tu frase")
        campo.performTextReplacement("Elijo")
        texto("5/${frase.length}").assertIsDisplayed()
        texto("Abrir Instagram").assertIsNotEnabled()
        campo.performTextReplacement(frase)
        texto("Abrir Instagram").assertIsEnabled().performClick()
        texto("Instagram").performClick()
        texto("Aceptar").performClick()
        texto("Ver todas las demos").performClick()
        elegir(Cuadro.InstagramNoche)
        texto("22:59").assertIsDisplayed()
        texto("Instagram").performClick()
        texto("Empezó tu bloque Dormir").assertIsDisplayed()
        texto("Aceptar").performClick()
        texto("Sisyphus").performClick()
        regla.onNodeWithContentDescription("Ajustes").assertIsDisplayed()
        texto("Progreso").performClick()
        texto("Rocky va subiendo").assertIsDisplayed()
        texto("5 días de racha").assertIsDisplayed()
        texto("Mejor racha: 9 días").assertIsDisplayed()
    }

    @Test
    fun atras_sale_de_cualquier_cuadro_sin_reabrir_ajustes_ni_la_demo() {
        listOf(Cuadro.Espera, Cuadro.AvisoHorario, Cuadro.MinutoExtra, Cuadro.Telefono).forEachIndexed { i, cuadro ->
            if (i > 0) abrirDemo()
            elegir(cuadro)
            regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
            comprobarInicio()
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun el_fondo_del_bloqueo_cubre_ambas_barras_del_sistema() {
        elegir(Cuadro.BloqueoHorario)
        regla.runOnIdle {
            val barras = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, 72, 0, 0))
                .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, 96))
                .build()
            regla.activity.window.decorView.dispatchApplyWindowInsets(barras)
        }
        regla.runOnIdle {
            val captura = regla.activity.window.decorView.drawToBitmap()
            try {
                assertEquals(Palette.Secondary.toArgb(), captura.getPixel(2, 2))
                assertEquals(Palette.Secondary.toArgb(), captura.getPixel(2, captura.height - 3))
            } finally {
                captura.recycle()
            }
        }
    }

    @Test
    fun las_intervenciones_ocultan_el_menu_y_cancelan_la_cuenta_al_salir() {
        listOf(Cuadro.BloqueoHorario, Cuadro.BloqueoLimite, Cuadro.AvisoLimite, Cuadro.MinutoExtra)
            .forEachIndexed { i, cuadro ->
                if (i > 0) abrirDemo()
                elegir(cuadro)
                listOf("Inicio", "Calendario", "Reglas", "Progreso").forEach {
                    texto(it).assertDoesNotExist()
                }
                regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
                comprobarInicio()
            }
        regla.mainClock.advanceTimeBy(61_000)
        comprobarInicio()
    }

    @Test
    fun atras_cierra_solo_la_hoja_de_inicio_o_el_dialogo_de_limites() {
        regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNodeWithContentDescription("Bloque rápido").performClick()
        regla.onNodeWithTag("hoja_bloque_rapido").assertExists()
        regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
        regla.onNodeWithTag("hoja_bloque_rapido").assertDoesNotExist()
        comprobarInicio()

        texto("Reglas").performClick()
        regla.waitUntil(5_000) { regla.onAllNodes(hasText("Instagram")).fetchSemanticsNodes().isNotEmpty() }
        texto("Instagram").performClick()
        regla.waitUntil(5_000) { regla.onAllNodes(hasText("Límite de uso diario")).fetchSemanticsNodes().isNotEmpty() }
        regla.onNodeWithContentDescription("Sumar 15 minutos").performClick()
        texto("Guardar cambios").performClick()
        regla.waitUntil(5_000) { regla.onAllNodes(hasText("Entendido")).fetchSemanticsNodes().isNotEmpty() }
        regla.runOnIdle { regla.activity.onBackPressedDispatcher.onBackPressed() }
        texto("Entendido").assertDoesNotExist()
        texto("Límite de uso diario").assertExists()
    }

    private fun comprobarInicio() {
        regla.onNodeWithContentDescription("Ajustes").assertIsDisplayed()
        regla.onNode(hasText("Inicio") and isSelected()).assertIsDisplayed()
        texto("Iniciar recorrido").assertDoesNotExist()
        texto("Demo de intervenciones").assertDoesNotExist()
    }
}
