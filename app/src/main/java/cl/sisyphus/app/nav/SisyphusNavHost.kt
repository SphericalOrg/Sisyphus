package cl.sisyphus.app.nav

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.RowChevron
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import cl.sisyphus.app.feature.calendario.CalendarioRuta
import cl.sisyphus.app.feature.inicio.AjustesRuta
import cl.sisyphus.app.feature.inicio.InicioRuta
import cl.sisyphus.app.feature.intervenciones.AccesoIntervenciones
import cl.sisyphus.app.feature.intervenciones.DemoIntervenciones
import cl.sisyphus.app.feature.onboarding.FlujoOnboarding
import cl.sisyphus.app.feature.progreso.ProgresoScreen
import cl.sisyphus.app.feature.reglas.ReglasRuta
import cl.sisyphus.app.feature.reglas.limites.LimiteDiarioRuta
import cl.sisyphus.app.feature.reglas.pendientes.CambiosPendientesRuta
import cl.sisyphus.app.feature.reglas.perfiles.EditorPerfilRuta
import cl.sisyphus.app.feature.reglas.perfiles.PerfilesRuta

/** Ámbito: Francisco. Navegación con barra inferior (Inicio · Calendario · Reglas · Progreso) y destinos secundarios. */
@Composable
fun SisyphusNavHost(contenedor: Dependencias, nav: NavHostController = rememberNavController()) {
    val alSeleccionar: (MainTab) -> Unit = { nav.irAPestana(it) }
    val editarPerfil: (Long?) -> Unit = { nav.navigate(RutaEditorPerfil(it)) }
    NavHost(
        navController = nav,
        startDestination = RutaInicio,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable<RutaInicio> {
            InicioRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alAbrirAjustes = { nav.navigate(RutaAjustes) },
                alVerPerfil = { id -> if (id != null) editarPerfil(id) else nav.irAPestana(MainTab.Reglas) },
            )
        }
        composable<RutaAjustes> {
            AjustesRuta(contenedor, alVolver = { nav.popBackStack() }) {
                if (BuildConfig.MODO_DEMO) {
                    SisyphusListRow(
                        "Ver onboarding",
                        leadingIcon = R.drawable.ic_school,
                        onClick = { nav.navigate(RutaOnboarding) },
                        trailing = { RowChevron() },
                    )
                    AccesoIntervenciones {
                        nav.navigate(RutaIntervenciones) {
                            popUpTo<RutaInicio>()
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
        if (BuildConfig.MODO_DEMO) {
            composable<RutaIntervenciones> {
                DemoIntervenciones(alSeleccionar)
            }
            composable<RutaOnboarding> {
                FlujoOnboarding(
                    alSalir = { nav.popBackStack() },
                    alCompletar = { nav.popBackStack<RutaInicio>(inclusive = false) },
                )
            }
        }
        composable<RutaCalendario> {
            CalendarioRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alEditarPerfiles = { nav.navigate(RutaGestionPerfiles) },
            )
        }
        composable<RutaGestionPerfiles> {
            Column(
                Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().navigationBarsPadding(),
            ) {
                SisyphusBackTopBar(
                    title = "Perfiles",
                    onBack = { nav.popBackStack() },
                    subtitle = "Reglas",
                    modifier = Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = 8.dp),
                )
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.ScreenMargin, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
                ) {
                    PerfilesRuta(contenedor, alEditar = editarPerfil)
                }
            }
        }
        composable<RutaEditorPerfil> { entrada ->
            EditorPerfilRuta(contenedor, entrada.toRoute<RutaEditorPerfil>().perfilId, alVolver = { nav.popBackStack() })
        }
        composable<RutaReglas> {
            ReglasRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alVerTodosPendientes = { nav.navigate(RutaCambiosPendientes) },
                alAbrirLimite = { nav.navigate(RutaLimiteDiario(it)) },
                contenidoPerfiles = { PerfilesRuta(contenedor, alEditar = editarPerfil) },
            )
        }
        composable<RutaCambiosPendientes> { CambiosPendientesRuta(contenedor, alVolver = { nav.popBackStack() }) }
        composable<RutaLimiteDiario> { entrada ->
            LimiteDiarioRuta(contenedor, entrada.toRoute<RutaLimiteDiario>().aplicacionId, alVolver = { nav.popBackStack() })
        }
        composable<RutaProgreso> {
            val gamificacion = remember(contenedor) { contenedor.gamificacion.estado() }
            val estado by gamificacion.collectAsStateWithLifecycle(GamificacionProvisional.EstadoInicial)
            ProgresoScreen(estado, alSeleccionar)
        }
    }
}

private fun MainTab.ruta(): Any = when (this) {
    MainTab.Inicio -> RutaInicio
    MainTab.Calendario -> RutaCalendario
    MainTab.Reglas -> RutaReglas
    MainTab.Progreso -> RutaProgreso
}

/** Cambia de pestaña sin apilar destinos y conservando el estado de cada pestaña. */
fun NavHostController.irAPestana(tab: MainTab) {
    // La demo es temporal. Nunca debe restaurarse al volver a otra pestaña.
    val desdeDemo = currentDestination?.hasRoute<RutaIntervenciones>() == true
    if (tab == MainTab.Inicio) {
        popBackStack<RutaInicio>(inclusive = false, saveState = !desdeDemo)
        return
    }
    navigate(tab.ruta()) {
        popUpTo(graph.findStartDestination().id) { saveState = !desdeDemo }
        launchSingleTop = true
        restoreState = !desdeDemo
    }
}
