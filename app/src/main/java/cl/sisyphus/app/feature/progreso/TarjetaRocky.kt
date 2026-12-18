package cl.sisyphus.app.feature.progreso

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.core.model.EstadoRocky

@Composable
fun TarjetaRocky(estado: EstadoGamificacion, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).background(Palette.Background)
            .border(1.dp, Palette.Text100, SisyphusShapes.CardLarge),
    ) {
        MontanaRocky(estado.estadoRocky)
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(estado.titulo, style = SisyphusType.Heading, color = Palette.Text)
                Text(estado.mensaje, style = SisyphusType.Caption, color = Palette.Text600)
            }
            val unidad = if (estado.rachaActual == 1) "día" else "días"
            SisyphusChip("Racha: ${estado.rachaActual} $unidad", tone = ChipTone.Accent, icon = R.drawable.figma_racha_chip)
        }
    }
}

@Composable
internal fun MontanaRocky(estado: EstadoRocky, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(320f / 180f).background(Palette.Primary50)) {
        Image(painterResource(R.drawable.figma_montana), null, Modifier.fillMaxSize())
        val (imagen, izquierda, arriba) = when (estado) {
            EstadoRocky.EN_LA_BASE -> Triple(R.drawable.figma_montana_rocky_0, 0.0375f, 0.6778f)
            EstadoRocky.SUBE -> Triple(R.drawable.figma_montana_rocky_1, 0.225f, 0.4889f)
            EstadoRocky.RESBALA -> Triple(R.drawable.figma_rocky_resbala, 0.40f, 0.58f)
            EstadoRocky.LLEGA_ALTO -> Triple(R.drawable.figma_rocky_alto, 0.57f, 0.14f)
        }
        Image(
            painterResource(imagen), null,
            Modifier.offset(x = maxWidth * izquierda, y = maxHeight * arriba).width(maxWidth * 0.174f),
        )
    }
}
