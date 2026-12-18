package cl.sisyphus.app.feature.reglas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.BannerTone
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.core.designsystem.components.SisyphusLargeTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader
import cl.sisyphus.app.core.designsystem.components.SisyphusSegmentedControl
import cl.sisyphus.app.core.designsystem.components.SisyphusTabScreen
import cl.sisyphus.app.core.designsystem.components.SisyphusUsageLimitRow
import cl.sisyphus.app.core.designsystem.components.UsageState
import cl.sisyphus.app.core.model.LimiteApp
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.feature.reglas.pendientes.CambioPendienteUi
import cl.sisyphus.app.feature.reglas.pendientes.PendientesViewModel
import cl.sisyphus.app.feature.reglas.pendientes.TarjetaCambioPendiente
import java.time.format.TextStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

// Ámbito: Alvaro (provisional, pestaña Límites) y Jun (pestaña Perfiles). La tarjeta de cambios
// pendientes es de Francisco y se inserta aquí, como pide el wireframe `4 · Reglas`.

class LimitesViewModel(limites: LimitesContract, reloj: RelojConfiable) : ViewModel() {
    private val hoy = reloj.ahoraLocal()
    val tituloDia = "Hoy · ${hoy.dayOfWeek.getDisplayName(TextStyle.FULL, Formatos.ES)}"
    val limitesHoy = limites.limitesDelDia(hoy.dayOfWeek.value)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

@Composable
fun ReglasScreen(
    tituloDia: String,
    limites: List<LimiteApp>,
    pendientes: List<CambioPendienteUi>,
    alSeleccionarPestana: (MainTab) -> Unit,
    alCancelarPendiente: (Long) -> Unit,
    alVerTodosPendientes: () -> Unit,
    alAbrirLimite: (Long) -> Unit,
    pestanaInicial: Int = 1,
    contenidoPerfiles: (@Composable () -> Unit)? = null,
) {
    var pestana by rememberSaveable { mutableIntStateOf(pestanaInicial) }
    SisyphusTabScreen(
        selected = MainTab.Reglas,
        onSelect = alSeleccionarPestana,
        topBar = { SisyphusLargeTopBar("Reglas", subtitle = "Perfiles y límites") },
    ) {
        SisyphusSegmentedControl(listOf("Perfiles", "Límites"), pestana, { pestana = it })
        if (pestana == 0) {
            if (contenidoPerfiles != null) contenidoPerfiles() else SisyphusBanner(
                "Pendiente: Jun", "Lista de perfiles, detalle y nivel por app (CU-02).", R.drawable.ic_hourglass,
                tone = BannerTone.Primary,
            )
            return@SisyphusTabScreen
        }
        pendientes.firstOrNull()?.let { TarjetaCambioPendiente(it, alCancelarPendiente) }
        if (pendientes.size > 1) {
            SisyphusSectionHeader("${pendientes.size} cambios pendientes", action = "Ver todos", onAction = alVerTodosPendientes)
        }
        Text(
            "Bajar un límite o agregar una app se aplica al instante. Subirlo o quitarlo queda programado.",
            style = SisyphusType.Caption, color = Palette.Text600,
        )
        SisyphusSectionHeader(tituloDia)
        if (limites.isEmpty()) {
            Text("Aún no tienes límites diarios.", style = SisyphusType.Body, color = Palette.Text600)
        }
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Dimens.CardGap)) {
            limites.forEach { l ->
                val consumido = l.consumidoMin
                SisyphusUsageLimitRow(
                    appName = l.nombre,
                    monogram = l.nombre.take(2).uppercase(),
                    usageText = when {
                        l.minutos == 0 -> "Límite 0 h"
                        consumido == null -> "Sin datos de ${Formatos.duracion(l.minutos.toLong())}"
                        else -> "${Formatos.duracion(consumido.toLong())} de ${Formatos.duracion(l.minutos.toLong())}"
                    },
                    state = if (l.minutos == 0) UsageState.Blocked else UsageState.Under,
                    progress = if (consumido == null) 0f else consumido.toFloat() / l.minutos,
                    onClick = { alAbrirLimite(l.aplicacionId) },
                )
            }
        }
    }
}

@Composable
fun ReglasRuta(
    contenedor: Dependencias,
    alSeleccionarPestana: (MainTab) -> Unit,
    alVerTodosPendientes: () -> Unit,
    alAbrirLimite: (Long) -> Unit,
    pestanaInicial: Int = 1,
    contenidoPerfiles: (@Composable () -> Unit)? = null,
) {
    val limitesVm = viewModel { LimitesViewModel(contenedor.limites, contenedor.reloj) }
    val pendientesVm = viewModel { PendientesViewModel(contenedor.gestorCambios, contenedor.reloj) }
    val limites by limitesVm.limitesHoy.collectAsStateWithLifecycle()
    val pendientes by pendientesVm.pendientes.collectAsStateWithLifecycle()
    ReglasScreen(
        limitesVm.tituloDia, limites, pendientes, alSeleccionarPestana, pendientesVm::cancelar, alVerTodosPendientes, alAbrirLimite,
        pestanaInicial, contenidoPerfiles,
    )
}
