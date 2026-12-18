package cl.sisyphus.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import cl.sisyphus.app.demo.DatosFigma

@Composable
internal fun FlujoOnboarding(alSalir: () -> Unit, alCompletar: () -> Unit) {
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    var permisos by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var cuenta by rememberSaveable { mutableIntStateOf(0) }
    var calendarios by rememberSaveable { mutableStateOf(listOf(1, 2, 4)) }
    var apps by rememberSaveable { mutableStateOf(DatosFigma.appsRestringidasOnboarding) }
    var consulta by rememberSaveable { mutableStateOf("") }

    val volver: () -> Unit = { if (pagina == 0) alSalir() else pagina-- }
    val avanzar: () -> Unit = { pagina++ }
    val elegirIntroduccion: (Int) -> Unit = { pagina = it }
    BackHandler(onBack = volver)

    key(pagina) {
        when (pagina) {
            0 -> Bienvenida(avanzar, elegirIntroduccion)
            1 -> ComoFunciona(avanzar, elegirIntroduccion)
            2 -> ConoceARocky(avanzar, elegirIntroduccion)
            3 -> PermisosOnboarding(permisos, { permisos = permisos + it }, volver, avanzar)
            4 -> CalendarioOnboarding(
                cuenta, calendarios, { cuenta = it },
                { calendarios = calendarios.alternar(it) }, volver, avanzar,
            )
            5 -> AppsOnboarding(
                apps, consulta, { consulta = it }, { apps = apps.alternar(it) }, volver, alCompletar,
            )
        }
    }
}

private fun <T> List<T>.alternar(elemento: T): List<T> =
    if (elemento in this) this - elemento else this + elemento
