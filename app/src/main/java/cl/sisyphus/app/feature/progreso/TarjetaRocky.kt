package cl.sisyphus.app.feature.progreso

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.model.EstadoGamificacion

/**
 * Ámbito: Felipe (provisional). Tarjeta de Rocky para Inicio: montaña dibujada con Canvas (Rocky = círculo gris en
 * la ladera, según la racha) + título, mensaje y chip de racha. Felipe la reemplaza por el componente real (CU-05).
 */
@Composable
fun TarjetaRocky(estado: EstadoGamificacion, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).background(Palette.Background).border(1.dp, Palette.Text100, SisyphusShapes.CardLarge)) {
        Canvas(Modifier.fillMaxWidth().height(150.dp).background(Palette.Primary50)) {
            val w = size.width
            val h = size.height
            drawCircle(Palette.Accent.copy(alpha = 0.45f), radius = 16.dp.toPx(), center = Offset(w * 0.85f, h * 0.25f))
            drawPath(Path().apply { moveTo(0f, h); lineTo(w * 0.22f, h * 0.55f); lineTo(w * 0.45f, h); close() }, Palette.Secondary400)
            val cima = Offset(w * 0.62f, h * 0.18f)
            drawPath(Path().apply { moveTo(w * 0.12f, h); lineTo(cima.x, cima.y); lineTo(w * 1.05f, h); close() }, Palette.Secondary500)
            drawLine(Palette.Text, cima, cima.copy(y = cima.y - 26.dp.toPx()), 2.dp.toPx())
            drawPath(
                Path().apply { moveTo(cima.x, cima.y - 26.dp.toPx()); lineTo(cima.x + 14.dp.toPx(), cima.y - 20.dp.toPx()); lineTo(cima.x, cima.y - 14.dp.toPx()); close() },
                Palette.Accent,
            )
            val base = Offset(w * 0.18f, h * 0.95f)
            drawLine(Palette.Background, base, cima, 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            val avance = (estado.rachaActual / 14f).coerceIn(0.05f, 1f)
            val rocky = Offset(base.x + (cima.x - base.x) * avance, base.y + (cima.y - base.y) * avance)
            drawCircle(Palette.Bg400, 14.dp.toPx(), rocky.copy(y = rocky.y - 12.dp.toPx()))
            drawCircle(Palette.Bg500, 14.dp.toPx(), rocky.copy(y = rocky.y - 12.dp.toPx()), style = Stroke(2.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(estado.titulo, style = SisyphusType.Heading, color = Palette.Text)
                Text(estado.mensaje, style = SisyphusType.Caption, color = Palette.Text600)
            }
            SisyphusChip("Racha: ${estado.rachaActual} ${if (estado.rachaActual == 1) "día" else "días"}", tone = ChipTone.Accent)
        }
    }
}
