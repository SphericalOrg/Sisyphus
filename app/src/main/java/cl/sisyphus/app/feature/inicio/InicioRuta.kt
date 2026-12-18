package cl.sisyphus.app.feature.inicio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.di.ContenedorApp

/** Ámbito: Francisco. Conecta [InicioScreen] con su ViewModel. */
@Composable
fun InicioRuta(
    contenedor: ContenedorApp,
    alSeleccionarPestana: (MainTab) -> Unit,
    alAbrirAjustes: () -> Unit,
    alVerPerfil: (Long?) -> Unit,
) {
    val vm = viewModel {
        with(contenedor) { InicioViewModel(ocurrencias, periodos, configuracion, gamificacion, reloj) }
    }
    val estado by vm.estado.collectAsStateWithLifecycle()
    InicioScreen(
        estado = estado,
        alSeleccionarPestana = alSeleccionarPestana,
        alAbrirAjustes = alAbrirAjustes,
        alVerPerfil = alVerPerfil,
        alBloqueRapido = {}, // etapa 12
    )
}
