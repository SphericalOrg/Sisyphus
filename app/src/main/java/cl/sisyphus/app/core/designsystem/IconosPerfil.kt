package cl.sisyphus.app.core.designsystem

import androidx.annotation.DrawableRes
import cl.sisyphus.app.R

/** Ámbito: Felipe (provisional). Traduce `perfil.icono` (texto en la BD) al ícono del design system. */
@DrawableRes
fun iconoDePerfil(clave: String?): Int = when (clave) {
    "estudio" -> R.drawable.ic_school
    "luna" -> R.drawable.ic_moon
    else -> R.drawable.ic_shield
}
