package cl.sisyphus.app.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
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
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.RowChevron
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import cl.sisyphus.app.feature.calendario.CalendarioRuta
import cl.sisyphus.app.feature.calendario.EstadoCalendario
import cl.sisyphus.app.feature.inicio.AjustesRuta
import cl.sisyphus.app.feature.inicio.InicioRuta
import cl.sisyphus.app.feature.onboarding.FlujoOnboarding
import cl.sisyphus.app.feature.progreso.ProgresoScreen
import cl.sisyphus.app.feature.reglas.ReglasRuta
import cl.sisyphus.app.feature.reglas.limites.LimiteDiarioRuta
import cl.sisyphus.app.feature.reglas.pendientes.CambiosPendientesRuta
import cl.sisyphus.app.feature.reglas.perfiles.EditorPerfil
import cl.sisyphus.app.feature.reglas.perfiles.EstadoPerfiles
import cl.sisyphus.app.feature.reglas.perfiles.PerfilesContenido
import kotlinx.serialization.Serializable

@Serializable
private data class RutaEditorPerfil(val perfilId: Long?)

/** Ámbito: Francisco. Navegación con barra inferior (Inicio · Calendario · Reglas · Progreso) y destinos secundarios. */
@Composable
fun SisyphusNavHost(contenedor: Dependencias, nav: NavHostController = rememberNavController()) {
    val alSeleccionar: (MainTab) -> Unit = { nav.irAPestana(it) }
    val perfiles = if (BuildConfig.MODO_DEMO) retain { EstadoPerfiles() } else null
    val calendario = if (BuildConfig.MODO_DEMO) retain { EstadoCalendario() } else null
    val editarPerfil: (Long?) -> Unit = { nav.navigate(RutaEditorPerfil(it)) }
    NavHost(navController = nav, startDestination = RutaInicio) {
        composable<RutaInicio> {
            InicioRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alAbrirAjustes = { nav.navigate(RutaAjustes) },
                alVerPerfil = { id ->
                    if (id != null && perfiles?.perfiles?.any { it.id == id } == true) editarPerfil(id)
                    else nav.irAPestana(MainTab.Reglas)
                },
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
                }
            }
        }
        if (BuildConfig.MODO_DEMO) {
            composable<RutaOnboarding> {
                FlujoOnboarding(
                    alSalir = { nav.popBackStack() },
                    alCompletar = { nav.popBackStack<RutaInicio>(inclusive = false) },
                )
            }
        }
        composable<RutaCalendario> {
            if (calendario != null && perfiles != null) {
                CalendarioRuta(calendario, perfiles, alSeleccionar, alEditarPerfiles = { nav.navigate(RutaReglas) })
            } else PantallaProvisional(
                MainTab.Calendario, alSeleccionar, "Calendario", "Jun",
                "Semana, agenda del día, Editar bloque y Editar evento (CU-01, CU-10).",
            )
        }
        if (perfiles != null) {
            composable<RutaEditorPerfil> { entrada ->
                val id = entrada.toRoute<RutaEditorPerfil>().perfilId
                if (id == null || perfiles.perfiles.any { it.id == id }) {
                    EditorPerfil(perfiles, id, alVolver = { nav.popBackStack() })
                } else {
                    // Tras reiniciar el proceso ya no existe el perfil creado en la demo.
                    LaunchedEffect(id) { nav.popBackStack() }
                }
            }
        }
        composable<RutaReglas> { entrada ->
            val desdeEditor = remember(entrada) {
                nav.previousBackStackEntry?.destination?.hasRoute<RutaCalendario>() == true &&
                    calendario?.borrador != null
            }
            ReglasRuta(
                contenedor = contenedor,
                alSeleccionarPestana = alSeleccionar,
                alVerTodosPendientes = { nav.navigate(RutaCambiosPendientes) },
                pestanaInicial = if (desdeEditor) 0 else 1,
                contenidoPerfiles = if (perfiles == null) null else {
                    { PerfilesContenido(perfiles, editarPerfil) }
                },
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
    navigate(tab.ruta()) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
