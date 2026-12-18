package cl.sisyphus.app.feature.intervenciones

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.SisyphusButton

internal sealed interface FriccionUi {
    val lista: Boolean

    data class Espera(val segundos: Int, val duracion: Int) : FriccionUi {
        override val lista get() = segundos <= 0
    }

    data class Frase(val objetivo: String, val texto: String, override val lista: Boolean) : FriccionUi
}

@Composable
internal fun FriccionScreen(
    aplicacion: String,
    mensaje: String,
    friccion: FriccionUi,
    alVolver: () -> Unit,
    alAbrir: () -> Unit,
    alEscribir: (String) -> Unit,
) {
    val tarea = friccion is FriccionUi.Frase
    Intervencion(
        rocky = if (tarea) R.drawable.demo_rocky_mini else R.drawable.demo_rocky,
        titulo = if (tarea) "Antes de abrir $aplicacion" else "¿Seguro que quieres abrir $aplicacion?",
        mensaje = mensaje,
        detalle = {
            when (friccion) {
                is FriccionUi.Frase -> CampoFrase(friccion, alEscribir)
                is FriccionUi.Espera -> {
                    Contador(friccion)
                    Text(
                        if (friccion.lista) "Listo. Puedes volver a lo tuyo o abrir $aplicacion."
                        else "Respira. Si igual la necesitas, podrás abrirla en unos segundos.",
                        style = SisyphusType.Caption, color = Palette.Primary100, textAlign = TextAlign.Center,
                    )
                }
            }
        },
    ) {
        SisyphusButton(
            "No abrir, volver", alVolver, Modifier.fillMaxWidth(),
            style = ButtonStyle.Accent, leadingIcon = R.drawable.demo_volver,
        )
        SisyphusButton(
            "Abrir $aplicacion", alAbrir, Modifier.fillMaxWidth(),
            style = ButtonStyle.Outline, enabled = friccion.lista, onDark = true,
        )
    }
}

@Composable
private fun Contador(espera: FriccionUi.Espera) {
    val listo = espera.lista
    val segundos = espera.segundos
    val progreso = 1f - (segundos.toFloat() / espera.duracion.coerceAtLeast(1)).coerceIn(0f, 1f)
    Box(Modifier.size(140.dp), Alignment.Center) {
        IconoIntervencion(R.drawable.demo_anillo, 140.dp)
        if (listo) {
            IconoIntervencion(R.drawable.demo_anillo_listo, 140.dp)
        } else {
            Canvas(Modifier.size(124.dp)) {
                drawArc(
                    Palette.Accent, -90f, 360f * progreso, false,
                    style = Stroke(10.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (listo) {
                IconoIntervencion(R.drawable.demo_listo, 34.dp)
            } else {
                Text(
                    segundos.toString(), style = SisyphusType.Display.copy(fontSize = 40.sp, lineHeight = 44.sp),
                    color = Palette.Background,
                )
            }
            Text(if (listo) "LISTO" else if (segundos == 1) "SEGUNDO" else "SEGUNDOS", style = SisyphusType.Overline, color = Palette.Primary100)
        }
    }
}

@Composable
private fun CampoFrase(frase: FriccionUi.Frase, alEscribir: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Palette.Background, SisyphusShapes.CardLarge).padding(16.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Text("Escribe esta frase para continuar", style = SisyphusType.Label, color = Palette.Text600)
        Text("“${frase.objetivo}”", style = SisyphusType.Quote)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tu frase", style = SisyphusType.Label)
            BasicTextField(
                value = frase.texto, onValueChange = alEscribir,
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp)
                    .semantics { contentDescription = "Tu frase" }
                    .border(2.dp, Palette.Primary, SisyphusShapes.Field)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                textStyle = SisyphusType.Body.copy(color = Palette.Text),
            )
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Text(if (frase.lista) "Frase completa" else "Debe coincidir con la frase", Modifier.weight(1f), style = SisyphusType.Caption, color = Palette.Text600)
                Text("${frase.texto.length}/${frase.objetivo.length}", style = SisyphusType.Caption, color = Palette.Text600)
            }
        }
    }
}
