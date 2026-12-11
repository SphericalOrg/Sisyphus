package cl.sisyphus.app.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Sombras del Figma (color #103B5B). Android no permite offset en Modifier.shadow, así que se dibujan con setShadowLayer.
// Android convierte el radio de setShadowLayer en sigma ≈ 0.57735 * r + 0.5, por lo que r = (sigma - 0.5) / 0.57735.
fun Modifier.softShadow(color: Color, offsetY: Dp, blur: Dp, corner: Dp): Modifier = drawBehind {
    drawIntoCanvas { canvas ->
        val sigma = blur.toPx() / 2f
        val radius = ((sigma - 0.5f) / 0.57735f).coerceAtLeast(0.1f)
        val paint = Paint().also {
            it.asFrameworkPaint().apply {
                isAntiAlias = true
                this.color = android.graphics.Color.TRANSPARENT
                setShadowLayer(radius, 0f, offsetY.toPx(), color.toArgb())
            }
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, corner.toPx(), corner.toPx(), paint)
    }
}

fun Modifier.shadowCard(corner: Dp = 16.dp)     = softShadow(Color(0x14103B5B), 6.dp, 18.dp, corner)
fun Modifier.shadowElevated(corner: Dp = 24.dp) = softShadow(Color(0x24103B5B), 12.dp, 28.dp, corner)
fun Modifier.shadowSegment(corner: Dp = 10.dp)  = softShadow(Color(0x1A103B5B), 1.dp, 3.dp, corner)
