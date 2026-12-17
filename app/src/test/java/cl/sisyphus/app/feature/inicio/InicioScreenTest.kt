package cl.sisyphus.app.feature.inicio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class InicioScreenTest {
    @get:Rule
    val regla = createAndroidComposeRule<ComponentActivity>()

    private fun mostrar(estado: InicioUiState, alBloqueRapido: () -> Unit = {}, alVerPerfil: (Long?) -> Unit = {}) =
        regla.setContent { SisyphusTheme { InicioScreen(estado, {}, {}, alVerPerfil, alBloqueRapido) } }

    @Test
    fun estado_en_curso_muestra_la_tarjeta_del_wireframe() {
        var perfil: Long? = null
        mostrar(EjemplosInicio.enCurso, alVerPerfil = { perfil = it })
        regla.onNodeWithText("Estudio para certamen").assertExists()
        regla.onNodeWithText("40 min de 2 h").assertExists()
        regla.onNodeWithText("2 excepciones activas").performClick()
        assertEquals(2L, perfil)
    }

    @Test
    fun boton_de_bloque_rapido() {
        var pulsado = false
        mostrar(EjemplosInicio.sinBloques, alBloqueRapido = { pulsado = true })
        regla.onNodeWithTag("sin_bloques").assertExists()
        regla.onNodeWithContentDescription("Bloque rápido").performClick()
        assertEquals(true, pulsado)
    }
}
