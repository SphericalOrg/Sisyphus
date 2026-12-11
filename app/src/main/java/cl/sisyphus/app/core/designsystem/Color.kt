package cl.sisyphus.app.core.designsystem

import androidx.compose.ui.graphics.Color

object Palette {
    // Base
    val Background = Color(0xFFFBFBFE)   // background
    val Text       = Color(0xFF1D2934)   // text

    // Primary (botones/primary)
    val Primary50  = Color(0xFFF1F8FF)
    val Primary100 = Color(0xFFDFEDFC)
    val Primary300 = Color(0xFFA5C2E0)
    val Primary    = Color(0xFF075997)
    val Primary800 = Color(0xFF024273)   // presionado

    // Secondary (botones/secondary)
    val Secondary50  = Color(0xFFF1F8FE)
    val Secondary400 = Color(0xFF8AA1B4)
    val Secondary500 = Color(0xFF6A849C)
    val Secondary600 = Color(0xFF4A6984)
    val Secondary700 = Color(0xFF2E526F)
    val Secondary    = Color(0xFF103B5B)
    val Secondary900 = Color(0xFF082A43) // presionado

    // Acentuado
    val Accent50  = Color(0xFFFFF5EA)
    val Accent    = Color(0xFFF7A325)
    val Accent400 = Color(0xFFD58A11)    // presionado / borde
    val Accent700 = Color(0xFF734805)    // texto sobre acentuado claro y "error"

    // Neutros (scale/text)
    val Text50  = Color(0xFFF5F7F9)
    val Text100 = Color(0xFFE8EBEE)      // divisor / trazo
    val Text200 = Color(0xFFD3D7DB)      // bordes de campos y botones outline
    val Text300 = Color(0xFFB8BDC2)
    val Text400 = Color(0xFF9AA1A7)      // placeholder / deshabilitado
    val Text600 = Color(0xFF616A73)      // texto secundario

    // Solo para el arte de Rocky (scale/background)
    val Bg200 = Color(0xFFDADAE3); val Bg400 = Color(0xFFA3A3AB); val Bg500 = Color(0xFF88888E)

    // Scrim = text @ 50 %
    val Scrim = Text.copy(alpha = 0.5f)
}