package cl.sisyphus.app.feature.inicio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.RowValue
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusRadio
import cl.sisyphus.app.core.designsystem.components.SisyphusScrim
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader
import cl.sisyphus.app.core.designsystem.components.SisyphusSheetContent
import cl.sisyphus.app.core.designsystem.components.SisyphusToggle
import cl.sisyphus.app.core.designsystem.iconoDePerfil
import cl.sisyphus.app.core.model.CalendarioInfo
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.OrigenCalendario
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.Dependencias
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
import kotlinx.coroutines.flow.flowOf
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
    val calendarios: List<CalendarioInfo> = emptyList(),
    val perfilesDisponibles: List<PerfilResumen> = emptyList(),
    val perfilPredeterminadoId: Long? = null,
)

class AjustesViewModel(
    configuracion: ConfiguracionContract,
    perfiles: PerfilesContract,
    private val gestor: GestorCambios,
    private val reloj: RelojConfiable,
    private val calendario: CalendarioContract? = null,
) : ViewModel() {
    private val programado = MutableStateFlow<CambioPendienteUi?>(null)

    val estado: StateFlow<AjustesUi> = combine(
        configuracion.observar(),
        perfiles.resumenes(),
        gestor.pendientes(),
        programado,
        calendario?.observarCalendarios() ?: flowOf(emptyList()),
    ) { c, ps, pend, prog, cals ->
        AjustesUi(
            modoEstricto = c.modoEstricto,
            escalaGrises = c.escalaGrises,
            perfilPredeterminado = ps.firstOrNull { it.id == c.perfilPredeterminadoId }?.nombre.orEmpty(),
            pendientes = pend.filter { it.entidad == EntidadCambio.CONFIGURACION }.map { it.aUi(reloj.ahora(), reloj.zona()) },
            programado = prog,
            calendarios = cals,
            perfilesDisponibles = ps,
            perfilPredeterminadoId = c.perfilPredeterminadoId,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AjustesUi())

    fun cambiarModoEstricto(valor: Boolean) = proponer(AplicadorConfiguracion.MODO_ESTRICTO, valor.toString())

    fun cambiarEscalaGrises(valor: Boolean) = proponer(AplicadorConfiguracion.ESCALA_GRISES, valor.toString())

    fun cambiarPerfilPredeterminado(perfilId: Long) =
        proponer(AplicadorConfiguracion.PERFIL_PREDETERMINADO, perfilId.toString())

    fun cambiarSincronizacion(calendarioId: Long, sincronizar: Boolean) {
        val repo = calendario ?: return
        viewModelScope.launch { repo.cambiarSincronizacion(calendarioId, sincronizar) }
    }

    private fun proponer(campo: String, valor: String) {
        viewModelScope.launch {
            val r = gestor.proponer(CambioPropuesto(EntidadCambio.CONFIGURACION, OperacionCambio.MODIFICAR, campo, valor))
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

private fun OrigenCalendario.etiqueta() = when (this) {
    OrigenCalendario.GOOGLE -> "Google Calendar"
    OrigenCalendario.TELEFONO -> "Calendario del teléfono"
    OrigenCalendario.SISYPHUS -> "Calendario local"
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
    alCambiarCalendario: (Long, Boolean) -> Unit = { _, _ -> },
    alCambiarPerfilPredeterminado: (Long) -> Unit = {},
) {
    var mostrarSelectorPerfil by remember { mutableStateOf(false) }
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
                    onClick = { mostrarSelectorPerfil = true },
                    trailing = { RowValue(e.perfilPredeterminado) },
                )
            }
            e.pendientes.forEach { TarjetaCambioPendiente(it, alCancelar) }
            SisyphusSectionHeader("Calendarios")
            if (e.calendarios.isEmpty()) {
                Text("No hay calendarios sincronizados.", style = SisyphusType.Caption, color = Palette.Text600)
            } else {
                Column(
                    Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).border(1.dp, Palette.Text100, SisyphusShapes.CardLarge)
                        .padding(horizontal = 16.dp),
                ) {
                    e.calendarios.forEach { c ->
                        SisyphusListRow(
                            title = c.nombre,
                            subtitle = c.cuenta ?: c.origen.etiqueta(),
                            leadingIcon = R.drawable.ic_calendar,
                            trailing = {
                                SisyphusToggle(
                                    c.sincronizar,
                                    { alCambiarCalendario(c.id, it) },
                                    Modifier.testTag("toggle_calendario_${c.id}"),
                                )
                            },
                        )
                    }
                }
            }
            extras()
        }
        if (mostrarSelectorPerfil) {
            BackHandler { mostrarSelectorPerfil = false }
            Box(Modifier.fillMaxSize()) {
                SisyphusScrim(onDismiss = { mostrarSelectorPerfil = false })
                SisyphusSheetContent(
                    title = "Perfil predeterminado",
                    subtitle = "Se aplica a los eventos sincronizados que no tienen un perfil asignado.",
                    ctaText = "Cerrar",
                    onCta = { mostrarSelectorPerfil = false },
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
                ) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                        e.perfilesDisponibles.forEach { p ->
                            val seleccionado = p.id == e.perfilPredeterminadoId ||
                                (e.perfilPredeterminadoId == null && p.nombre == e.perfilPredeterminado)
                            SisyphusListRow(
                                title = p.nombre,
                                subtitle = p.descripcion(seleccionado),
                                leadingIcon = iconoDePerfil(p.icono),
                                onClick = {
                                    alCambiarPerfilPredeterminado(p.id)
                                    mostrarSelectorPerfil = false
                                },
                                trailing = { SisyphusRadio(seleccionado) },
                            )
                        }
                    }
                }
            }
        }
        e.programado?.let { DialogoCambioProgramado(it, alCerrarDialogo, alCancelar) }
    }
}

@Composable
fun AjustesRuta(contenedor: Dependencias, alVolver: () -> Unit, extras: @Composable () -> Unit = {}) {
    val vm = viewModel { with(contenedor) { AjustesViewModel(configuracion, perfiles, gestorCambios, reloj, calendario) } }
    val e by vm.estado.collectAsStateWithLifecycle()
    AjustesScreen(
        e, alVolver, vm::cambiarModoEstricto, vm::cambiarEscalaGrises, vm::cerrarDialogo, vm::cancelar, extras,
        vm::cambiarSincronizacion, vm::cambiarPerfilPredeterminado,
    )
}
