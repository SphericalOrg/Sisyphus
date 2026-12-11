package cl.sisyphus.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object SisyphusShapes {
    val Pill        = RoundedCornerShape(percent = 50)
    val ButtonLarge = RoundedCornerShape(16.dp)
    val ButtonSmall = RoundedCornerShape(12.dp)
    val IconButtonL = RoundedCornerShape(14.dp)
    val IconButtonS = RoundedCornerShape(12.dp)
    val Field       = RoundedCornerShape(12.dp)
    val Card        = RoundedCornerShape(16.dp)
    val StatCard    = RoundedCornerShape(18.dp)
    val CardLarge   = RoundedCornerShape(20.dp)
    val CardHero    = RoundedCornerShape(22.dp)
    val Toast       = RoundedCornerShape(14.dp)
    val Segmented   = RoundedCornerShape(14.dp)
    val Segment     = RoundedCornerShape(10.dp)
    val IconBox     = RoundedCornerShape(10.dp)
    val IconBoxSm   = RoundedCornerShape(9.dp)
    val AppIcon     = RoundedCornerShape(11.dp)
    val Checkbox    = RoundedCornerShape(7.dp)
    val Dialog      = RoundedCornerShape(24.dp)
    val Sheet       = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val Bar         = RoundedCornerShape(4.dp)
    val Step        = RoundedCornerShape(3.dp)
}

val MaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
