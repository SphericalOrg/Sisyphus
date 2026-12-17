package cl.sisyphus.app.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.di.ContenedorApp
import androidx.navigation.toRoute
import cl.sisyphus.app.feature.inicio.InicioRuta
import cl.sisyphus.app.feature.reglas.pendientes.CambiosPendientesRuta
import cl.sisyphus.app.feature.reglas.limites.LimiteDiarioRuta
import cl.sisyphus.app.feature.reglas.ReglasRuta

/** Ámbito: Francisco. Navegación con barra inferior (Inicio · Calendario · Reglas · Progreso) y destinos secundarios. */
@Composable
fun SisyphusNavHost(contenedor: ContenedorApp, nav: NavHostController = rememberNavController()) {
    val alSeleccionar: (MainTab) -> Unit = { nav.irAPestana(it) }
    NavHost(navController = nav, startDestination = RutaInicio) {
        composable<RutaInicio> {
            InicioRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alAbrirAjustes = { nav.navigate(RutaAjustes) },
                alVerPerfil = { nav.irAPestana(MainTab.Reglas) }, // el detalle de perfil es de Jun
            )
        }
        composable<RutaAjustes> {
            PantallaProvisional(MainTab.Inicio, alSeleccionar, "Ajustes", "Francisco", "Se completa en la etapa 12.")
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
            PantallaProvisional(
                MainTab.Progreso, alSeleccionar, "Progreso", "Alvaro y Felipe",
                "Rocky, racha y gráfico de uso por día (CU-04, CU-05).",
            )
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
    navigate(tab.ruta()) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
