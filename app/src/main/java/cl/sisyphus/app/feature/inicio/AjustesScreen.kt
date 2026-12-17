package cl.sisyphus.app.feature.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.BannerTone
import cl.sisyphus.app.core.designsystem.components.RowValue
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader
import cl.sisyphus.app.core.designsystem.components.SisyphusToggle
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.ContenedorApp
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import cl.sisyphus.app.feature.reglas.pendientes.CambioPendienteUi
import cl.sisyphus.app.feature.reglas.pendientes.DialogoCambioProgramado
import cl.sisyphus.app.feature.reglas.pendientes.TarjetaCambioPendiente
import cl.sisyphus.app.feature.reglas.pendientes.aUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Ámbito: Francisco (Ajustes es trabajo condicionado a F1/D3: tabla `configuracion`). Wireframe `2 · Inicio`,
// pantalla 4. Apagar el modo estricto o la escala de grises pasa por GestorCambios (CU-12 1a).

data class AjustesUi(
    val modoEstricto: Boolean = false,
    val escalaGrises: Boolean = false,
    val perfilPredeterminado: String = "",
    val pendientes: List<CambioPendienteUi> = emptyList(),
    val programado: CambioPendienteUi? = null,
)

class AjustesViewModel(
    configuracion: ConfiguracionContract,
    perfiles: PerfilesContract,
    private val gestor: GestorCambios,
    private val reloj: RelojConfiable,
) : ViewModel() {
    private val programado = MutableStateFlow<CambioPendienteUi?>(null)

    val estado: StateFlow<AjustesUi> = combine(
        configuracion.observar(), perfiles.resumenes(), gestor.pendientes(), programado,
    ) { c, ps, pend, prog ->
        AjustesUi(
            modoEstricto = c.modoEstricto,
            escalaGrises = c.escalaGrises,
            perfilPredeterminado = ps.firstOrNull { it.id == c.perfilPredeterminadoId }?.nombre.orEmpty(),
            pendientes = pend.filter { it.entidad == EntidadCambio.CONFIGURACION }.map { it.aUi(reloj.ahora(), reloj.zona()) },
            programado = prog,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AjustesUi())

    fun cambiarModoEstricto(valor: Boolean) = proponer(AplicadorConfiguracion.MODO_ESTRICTO, valor)

    fun cambiarEscalaGrises(valor: Boolean) = proponer(AplicadorConfiguracion.ESCALA_GRISES, valor)

    private fun proponer(campo: String, valor: Boolean) {
        viewModelScope.launch {
            val r = gestor.proponer(CambioPropuesto(EntidadCambio.CONFIGURACION, OperacionCambio.MODIFICAR, campo, valor.toString()))
            if (r is ResultadoPropuesta.Programado) {
                programado.value = gestor.pendientes().first().firstOrNull { it.id == r.id }?.aUi(reloj.ahora(), reloj.zona())
            }
        }
    }

    fun cerrarDialogo() {
        programado.value = null
    }

    fun cancelar(id: Long) {
        viewModelScope.launch {
            gestor.cancelar(id)
            programado.value = null
        }
    }
}

@Composable
fun AjustesScreen(
    e: AjustesUi,
    alVolver: () -> Unit,
    alCambiarModoEstricto: (Boolean) -> Unit,
    alCambiarEscalaGrises: (Boolean) -> Unit,
    alCerrarDialogo: () -> Unit,
    alCancelar: (Long) -> Unit,
    extras: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp, bottom = 24.dp),
            Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            SisyphusBackTopBar("Ajustes", alVolver, subtitle = "Sisyphus")
            Text("BLOQUEO", style = SisyphusType.Overline, color = Palette.Text600)
            Column(
                Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).border(1.dp, Palette.Text100, SisyphusShapes.CardLarge)
                    .padding(horizontal = 16.dp),
            ) {
                SisyphusListRow(
                    "Modo estricto",
                    subtitle = "Bloquea tus apps restringidas todo el día, salvo en tiempo libre",
                    leadingIcon = R.drawable.ic_shield,
                    trailing = { SisyphusToggle(e.modoEstricto, alCambiarModoEstricto, Modifier.testTag("toggle_estricto")) },
                )
                SisyphusListRow(
                    "Modo escala de grises",
                    subtitle = "Tu pantalla se ve en gris mientras usas una app restringida",
                    leadingIcon = R.drawable.ic_contrast,
                    trailing = { SisyphusToggle(e.escalaGrises, alCambiarEscalaGrises) },
                )
                SisyphusListRow(
                    "Perfil predeterminado",
                    subtitle = "Para eventos sincronizados sin perfil",
                    leadingIcon = R.drawable.ic_tune,
                    trailing = { RowValue(e.perfilPredeterminado) },
                )
            }
            e.pendientes.forEach { TarjetaCambioPendiente(it, alCancelar) }
            SisyphusSectionHeader("Calendarios")
            SisyphusBanner(
                "Pendiente: Jun", "Cuentas de Google, calendarios del teléfono y fuentes (CU-01).", R.drawable.ic_hourglass,
                tone = BannerTone.Primary,
            )
            extras()
        }
        e.programado?.let { DialogoCambioProgramado(it, alCerrarDialogo, alCancelar) }
    }
}

@Composable
fun AjustesRuta(contenedor: ContenedorApp, alVolver: () -> Unit, extras: @Composable () -> Unit = {}) {
    val vm = viewModel { with(contenedor) { AjustesViewModel(configuracion, perfiles, gestorCambios, reloj) } }
    val e by vm.estado.collectAsStateWithLifecycle()
    AjustesScreen(e, alVolver, vm::cambiarModoEstricto, vm::cambiarEscalaGrises, vm::cerrarDialogo, vm::cancelar, extras)
}
