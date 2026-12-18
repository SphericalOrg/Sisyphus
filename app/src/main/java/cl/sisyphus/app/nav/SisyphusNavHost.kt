package cl.sisyphus.app.nav

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.sisyphus.app.BuildConfig
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.RowChevron
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import androidx.navigation.toRoute
import cl.sisyphus.app.feature.inicio.AjustesRuta
import cl.sisyphus.app.feature.inicio.InicioRuta
import cl.sisyphus.app.feature.intervenciones.AccesoIntervenciones
import cl.sisyphus.app.feature.intervenciones.DemoIntervenciones
import cl.sisyphus.app.feature.onboarding.FlujoOnboarding
import cl.sisyphus.app.feature.progreso.ProgresoScreen
import cl.sisyphus.app.feature.reglas.pendientes.CambiosPendientesRuta
import cl.sisyphus.app.feature.reglas.limites.LimiteDiarioRuta
import cl.sisyphus.app.feature.reglas.ReglasRuta

/** Ámbito: Francisco. Navegación con barra inferior (Inicio · Calendario · Reglas · Progreso) y destinos secundarios. */
@Composable
fun SisyphusNavHost(contenedor: Dependencias, nav: NavHostController = rememberNavController()) {
    val alSeleccionar: (MainTab) -> Unit = { nav.irAPestana(it) }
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
                alVerPerfil = { nav.irAPestana(MainTab.Reglas) }, // el detalle de perfil es de Jun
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
            PantallaProvisional(
                MainTab.Calendario, alSeleccionar, "Calendario", "Jun",
                "Semana, agenda del día, Editar bloque y Editar evento (CU-01, CU-10).",
            )
        }
        composable<RutaReglas> {
            ReglasRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alVerTodosPendientes = { nav.navigate(RutaCambiosPendientes) },
                alAbrirLimite = { nav.navigate(RutaLimiteDiario(it)) },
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
