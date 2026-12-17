package cl.sisyphus.app.feature.inicio

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    val rapido = viewModel {
        with(contenedor) { BloqueRapidoViewModel(perfiles, configuracion, planificador, reloj) }
    }
    val estado by vm.estado.collectAsStateWithLifecycle()
    val hoja by rapido.estado.collectAsStateWithLifecycle()
    InicioScreen(
        estado = estado,
        alSeleccionarPestana = alSeleccionarPestana,
        alAbrirAjustes = alAbrirAjustes,
        alVerPerfil = alVerPerfil,
        alBloqueRapido = rapido::abrir,
        superpuesto = {
            Box(Modifier.fillMaxSize()) {
                hoja.toast?.let { ToastBloqueRapido(it, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp)) }
                if (hoja.visible) HojaBloqueRapido(hoja, rapido::cerrar, rapido::elegirDuracion, rapido::elegirPerfil, { rapido.empezar(vm::refrescar) })
            }
        },
    )
}
