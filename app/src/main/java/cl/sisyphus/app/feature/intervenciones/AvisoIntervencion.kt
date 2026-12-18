package cl.sisyphus.app.feature.intervenciones

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.shadowElevated

@Composable
internal fun AvisoIntervencion(
    titulo: String,
    mensaje: String,
    alAceptar: () -> Unit,
    alPedirMinuto: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Palette.Scrim)
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
            .safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 312.dp).fillMaxWidth().shadowElevated()
                .background(Palette.Background, SisyphusShapes.Dialog).padding(24.dp),
            Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.demo_rocky_mini), null, Modifier.height(72.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    titulo,
                    style = SisyphusType.Title, textAlign = TextAlign.Center,
                )
                Text(
                    mensaje,
                    style = SisyphusType.Body, color = Palette.Text600, textAlign = TextAlign.Center,
                )
                Text(
                    "¿Quieres un minuto extra para no perder lo que estabas viendo? Solo se ofrece ahora. " +
                        "Después la app se cierra sin aviso.",
                    style = SisyphusType.Caption, color = Palette.Text600, textAlign = TextAlign.Center,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SisyphusButton("Aceptar", alAceptar, Modifier.fillMaxWidth())
                SisyphusButton(
                    "+1 minuto", alPedirMinuto, Modifier.fillMaxWidth(),
                    style = ButtonStyle.Outline, leadingIcon = R.drawable.demo_extra,
                )
            }
        }
    }
}

@Composable
internal fun MinutoExtra(
    segundos: Int,
    alTerminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiempo = "${segundos / 60}:${(segundos % 60).toString().padStart(2, '0')}"
    Row(
        modifier.background(Palette.Secondary, SisyphusShapes.Pill)
            .clickable(role = Role.Button, onClickLabel = "Terminar minuto extra", onClick = alTerminar)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        IconoIntervencion(R.drawable.demo_minuto, 16.dp)
        Text("Minuto extra · $tiempo", style = SisyphusType.CaptionStrong, color = Palette.Background)
        Icon(painterResource(R.drawable.ic_close), null, Modifier.size(16.dp), tint = Palette.Background)
    }
}
