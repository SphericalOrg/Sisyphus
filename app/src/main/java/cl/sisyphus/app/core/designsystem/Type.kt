package cl.sisyphus.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import cl.sisyphus.app.R

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun t(size: Int, line: Int, w: FontWeight, ls: Float = 0f, italic: Boolean = false) = TextStyle(
    fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = w,
    letterSpacing = ls.em,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

object SisyphusType {
    val Display       = t(26, 32, FontWeight.Bold, -0.02f)
    val Title         = t(20, 26, FontWeight.SemiBold, -0.01f)
    val Heading       = t(16, 22, FontWeight.SemiBold)
    val Body          = t(14, 20, FontWeight.Normal)
    val BodyStrong    = t(14, 20, FontWeight.SemiBold)
    val Label         = t(13, 18, FontWeight.Medium)
    val LabelStrong   = t(13, 18, FontWeight.SemiBold)
    val ButtonLg      = t(16, 20, FontWeight.SemiBold)
    val ButtonSm      = t(14, 18, FontWeight.SemiBold)
    val Caption       = t(12, 16, FontWeight.Normal)
    val CaptionStrong = t(12, 16, FontWeight.SemiBold)
    val Overline      = t(11, 14, FontWeight.SemiBold, 0.06f)   // usar .uppercase() en el texto
    val Tab           = t(11, 14, FontWeight.Medium)
    val TabActive     = t(11, 14, FontWeight.SemiBold)
    val Stat          = t(26, 30, FontWeight.Bold, -0.02f)
    val Quote         = t(14, 20, FontWeight.Normal, italic = true)
}

val SisyphusTypography = Typography(
    displayLarge = SisyphusType.Display, displayMedium = SisyphusType.Display, displaySmall = SisyphusType.Display,
    headlineLarge = SisyphusType.Display, headlineMedium = SisyphusType.Title, headlineSmall = SisyphusType.Heading,
    titleLarge = SisyphusType.Title, titleMedium = SisyphusType.Heading, titleSmall = SisyphusType.BodyStrong,
    bodyLarge = SisyphusType.Body, bodyMedium = SisyphusType.Body, bodySmall = SisyphusType.Caption,
    labelLarge = SisyphusType.LabelStrong, labelMedium = SisyphusType.Label, labelSmall = SisyphusType.Tab,
)