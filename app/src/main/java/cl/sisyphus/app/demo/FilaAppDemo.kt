package cl.sisyphus.app.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType

@Composable
internal fun FilaAppDemo(
    app: DatosFigma.AppOnboarding,
    detalle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val (fondo, tinta) = when (app.id) {
        DatosFigma.INSTAGRAM -> Palette.Accent to Palette.Text
        DatosFigma.X -> Palette.Text100 to Palette.Text
        DatosFigma.TIKTOK, DatosFigma.NETFLIX -> Palette.Secondary to Palette.Background
        else -> Palette.Primary to Palette.Background
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(SisyphusShapes.AppIcon).background(fondo), Alignment.Center) {
            Text(app.iniciales, style = SisyphusType.BodyStrong, color = tinta)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(app.nombre, style = SisyphusType.BodyStrong, color = Palette.Text)
            Text(detalle, style = SisyphusType.Caption, color = Palette.Text600)
        }
        trailing()
    }
}
