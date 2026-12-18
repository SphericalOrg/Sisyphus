package cl.sisyphus.app.feature.reglas.pendientes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonSize
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusDialogCard
import cl.sisyphus.app.core.designsystem.components.SisyphusScrim
import java.time.Instant

/**
 * Ámbito: Francisco. Tarjeta de cambio pendiente (wireframe `4 · Reglas`, pestaña Límites). Se exporta para que
 * Alvaro la inserte en Límites y Jun en Perfil.
 */
@Composable
fun TarjetaCambioPendiente(cambio: CambioPendienteUi, alCancelar: (Long) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(SisyphusShapes.Card).background(Palette.Accent50).padding(14.dp).testTag("pendiente_${cambio.id}"),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(SisyphusShapes.IconBox).background(Palette.Accent.copy(alpha = 0.25f)), Alignment.Center) {
            Icon(painterResource(R.drawable.ic_hourglass), null, Modifier.size(18.dp), tint = Palette.Accent700)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(cambio.titulo, style = SisyphusType.BodyStrong, color = Palette.Text)
            Text("Cambio menos estricto · ${cambio.cuando}", style = SisyphusType.Caption, color = Palette.Accent700)
        }
        SisyphusButton("Cancelar", { alCancelar(cambio.id) }, style = ButtonStyle.Ghost, size = ButtonSize.Small)
    }
}

/**
 * Ámbito: Francisco. Diálogo "Se aplicará mañana" (CU-13). Lo muestran Jun, Alvaro y Ajustes cuando
 * `GestorCambios.proponer()` devuelve `Programado`.
 */
@Composable
fun DialogoCambioProgramado(
    cambio: CambioPendienteUi,
    alEntendido: () -> Unit,
    alCancelarCambio: (Long) -> Unit,
) {
    BackHandler(onBack = alEntendido)
    Box(Modifier.fillMaxSize().testTag("dialogo_programado"), Alignment.Center) {
        SisyphusScrim(onDismiss = alEntendido)
        val cuando = cambio.cuando.removePrefix("Se aplica ")
        SisyphusDialogCard(
            title = tituloDialogo(cambio.cuando),
            body = "${cambio.titulo}. Para que no deshagas tu plan en el momento, este cambio empieza $cuando.",
            primaryText = "Entendido",
            onPrimary = alEntendido,
            secondaryText = "Cancelar cambio",
            onSecondary = { alCancelarCambio(cambio.id) },
        )
    }
}

internal val ejemploPendiente = CambioPendienteUi(1, "Instagram: 1 h → 1,5 h los jueves", "Se aplica el sábado 00:00", Instant.EPOCH)

@Preview(widthDp = 360, showBackground = true)
@Composable
private fun PreviewTarjeta() = SisyphusTheme { TarjetaCambioPendiente(ejemploPendiente, {}, Modifier.padding(20.dp)) }

@Preview(widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun PreviewDialogo() = SisyphusTheme { DialogoCambioProgramado(ejemploPendiente, {}, {}) }
