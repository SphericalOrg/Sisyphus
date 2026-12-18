package cl.sisyphus.app.feature.intervenciones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.RowChevron
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader

import kotlinx.coroutines.delay

internal enum class Cuadro(val titulo: String) {
    Telefono("6.1 · Inicio del teléfono"),
    Espera("6.2 · Fricción en espera"),
    Listo("6.3 · Fricción lista"),
    Frase("6.4 · Frase de reflexión"),
    BloqueoHorario("6.5 · Bloqueo por horario"),
    BloqueoLimite("6.6 · Límite de YouTube"),
    Instagram("6.7 · Instagram abierta"),
    AvisoLimite("6.8 · Aviso de límite diario"),
    AvisoHorario("6.9 · Inicio del bloque Dormir"),
    MinutoExtra("6.10 · Minuto extra"),
    InstagramNoche("6.11 · Instagram a las 22:59"),
}

@Composable
fun AccesoIntervenciones(alAbrir: () -> Unit) {
    SisyphusButton(
        "Demo de intervenciones", alAbrir,
        Modifier.fillMaxWidth().navigationBarsPadding(), leadingIcon = R.drawable.ic_hourglass,
    )
}

/** Un solo destino sin pestañas. Atrás regresa directamente a Inicio. */
@Composable
fun DemoIntervenciones(alSeleccionar: (MainTab) -> Unit) {
    var seleccionado by rememberSaveable { mutableStateOf<Cuadro?>(null) }
    val actual = seleccionado
    if (actual == null) {
        Indice({ alSeleccionar(MainTab.Inicio) }) { seleccionado = it }
    } else {
        PantallaDemo(actual, { seleccionado = it }, alSeleccionar, { seleccionado = null })
    }
}

@Composable
private fun Indice(alVolver: () -> Unit, alElegir: (Cuadro) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Palette.Background).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenMargin)
            .padding(top = 8.dp, bottom = 24.dp),
        Arrangement.spacedBy(Dimens.SectionGap),
    ) {
        SisyphusBackTopBar("Intervenciones", alVolver, subtitle = "Demostración")
        Text(
            "Abre Instagram y espera 3 segundos. El aviso aparece al tocar la publicación o después de 5 segundos. " +
                "Para volver a Inicio, usa Atrás.",
            style = SisyphusType.Body, color = Palette.Text600,
        )
        SisyphusButton("Iniciar recorrido", { alElegir(Cuadro.Telefono) }, Modifier.fillMaxWidth())
        SisyphusSectionHeader("Todas las pantallas")
        Column {
            Cuadro.entries.forEach { cuadro ->
                SisyphusListRow(cuadro.titulo, onClick = { alElegir(cuadro) }, trailing = { RowChevron() })
                HorizontalDivider(color = Palette.Text100)
            }
        }
    }
}

@Composable
private fun PantallaDemo(
    cuadro: Cuadro,
    mostrar: (Cuadro) -> Unit,
    alSeleccionar: (MainTab) -> Unit,
    alVerIndice: () -> Unit,
) {
    val volverAlTelefono = { mostrar(Cuadro.Telefono) }
    when (cuadro) {
        Cuadro.Telefono -> Telefono(mostrar, { alSeleccionar(MainTab.Inicio) }, alVerIndice)
        Cuadro.Espera, Cuadro.Listo, Cuadro.Frase -> FriccionDemo(cuadro, volverAlTelefono, mostrar)
        Cuadro.BloqueoHorario -> BloqueoScreen(
            BloqueoUi(
                tipo = TipoBloqueo.Horario,
                titulo = "TikTok está bloqueada",
                mensaje = "Estás en tu bloque Estudio para certamen.",
                detalle = "El bloque termina a las 16:30",
                disponibilidad = "Disponible de nuevo hoy a las 16:30",
            ),
            alVolver = volverAlTelefono,
            alVerDetalle = { alSeleccionar(MainTab.Calendario) },
        )
        Cuadro.BloqueoLimite -> BloqueoScreen(
            BloqueoUi(
                tipo = TipoBloqueo.LimiteDiario,
                titulo = "Ya no queda tiempo de YouTube hoy",
                mensaje = "Usaste tus 45 min de hoy.",
                detalle = "Tu límite diario es de 45 min",
                disponibilidad = "Disponible de nuevo mañana a las 00:00",
            ),
            alVolver = volverAlTelefono,
            alVerDetalle = { alSeleccionar(MainTab.Reglas) },
        )
        Cuadro.Instagram, Cuadro.InstagramNoche, Cuadro.AvisoLimite,
        Cuadro.AvisoHorario, Cuadro.MinutoExtra -> Instagram(cuadro, mostrar)
    }
}

@Composable
private fun FriccionDemo(cuadro: Cuadro, alVolver: () -> Unit, mostrar: (Cuadro) -> Unit) {
    val objetivo = "Elijo abrir Instagram aunque estoy en mi bloque de estudio."
    var texto by rememberSaveable { mutableStateOf("") }
    val friccion = if (cuadro == Cuadro.Frase) {
        FriccionUi.Frase(objetivo, texto, lista = texto.trim() == objetivo)
    } else {
        val duracion = 3
        val segundos = if (cuadro == Cuadro.Espera) cuentaAtras(duracion) { mostrar(Cuadro.Listo) } else 0
        FriccionUi.Espera(segundos, duracion)
    }
    FriccionScreen(
        aplicacion = "Instagram",
        mensaje = if (cuadro == Cuadro.Frase) "Escribir esta frase te da un momento para decidir con calma."
        else "Estás en tu bloque Estudio para certamen y ya usaste 48 min de tu hora de hoy.",
        friccion = friccion,
        alVolver = alVolver,
        alAbrir = { mostrar(Cuadro.Instagram) },
        alEscribir = { texto = it },
    )
}

// Solo vive mientras el cuadro está visible. La rotación conserva los segundos restantes.
@Composable
internal fun cuentaAtras(duracion: Int, alTerminar: () -> Unit): Int {
    var segundos by rememberSaveable(duracion) { mutableIntStateOf(duracion) }
    LaunchedEffect(duracion) {
        while (segundos > 0) {
            delay(1_000)
            segundos--
        }
        alTerminar()
    }
    return segundos
}

internal class CuadrosPreview : PreviewParameterProvider<Cuadro> {
    override val values = Cuadro.entries.asSequence()
    override fun getDisplayName(index: Int) = Cuadro.entries[index].titulo
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun IntervencionesPreview(@PreviewParameter(CuadrosPreview::class) cuadro: Cuadro) {
    SisyphusTheme { PantallaDemo(cuadro, {}, {}, {}) }
}
