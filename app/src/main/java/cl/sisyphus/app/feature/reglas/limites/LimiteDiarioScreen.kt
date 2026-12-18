package cl.sisyphus.app.feature.reglas.limites

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.IconButtonStyle
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusCalendarDay
import cl.sisyphus.app.core.designsystem.components.SisyphusIconButton
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.di.ContenedorApp
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import cl.sisyphus.app.domain.motor.DescriptorCambio
import cl.sisyphus.app.feature.reglas.pendientes.CambioPendienteUi
import cl.sisyphus.app.feature.reglas.pendientes.DialogoCambioProgramado
import cl.sisyphus.app.feature.reglas.pendientes.aUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Ámbito: Alvaro (provisional). Pantalla "Límite de uso diario" mínima (wireframe `4 · Reglas`, pantalla 5) para
// ejercitar el GestorCambios de Francisco: guardar pasa siempre por proponer() y muestra el diálogo si se programa.

data class LimiteDiarioUi(
    val nombreApp: String = "",
    val dia: Int = 1,
    val minutosPorDia: Map<Int, Int?> = emptyMap(),
    val minutos: Int? = null,
    /** "Estás relajando tu límite…" (texto de GestorCambios.previsualizar). */
    val aviso: String? = null,
    val programado: CambioPendienteUi? = null,
)

class LimiteDiarioViewModel(
    private val aplicacionId: Long,
    private val catalogo: CatalogoContract,
    private val limites: LimitesContract,
    private val gestor: GestorCambios,
    private val reloj: RelojConfiable,
) : ViewModel() {
    private val _estado = MutableStateFlow(LimiteDiarioUi(dia = reloj.ahoraLocal().dayOfWeek.value))
    val estado: StateFlow<LimiteDiarioUi> = _estado

    init {
        viewModelScope.launch { recargar() }
    }

    private suspend fun recargar() {
        val nombre = catalogo.app(aplicacionId)?.nombre ?: "App"
        val porDia = (1..7).associateWith { limites.minutosLimite(aplicacionId, it) }
        _estado.update { it.copy(nombreApp = nombre, minutosPorDia = porDia, minutos = porDia[it.dia], aviso = null) }
    }

    fun seleccionarDia(dia: Int) = _estado.update { it.copy(dia = dia, minutos = it.minutosPorDia[dia], aviso = null) }

    fun cambiar(delta: Int) {
        _estado.update { it.copy(minutos = ((it.minutos ?: 0) + delta).coerceIn(0, 24 * 60)) }
        viewModelScope.launch {
            val p = gestor.previsualizar(propuesta())
            val e = _estado.value
            _estado.update {
                it.copy(
                    aviso = if (p.esMenosRestrictivo && p.aplicaEn != null) {
                        "Estás relajando tu límite. Subirlo de ${DescriptorCambio.limite(e.minutosPorDia[e.dia]?.toString())} a " +
                            "${DescriptorCambio.limite(e.minutos?.toString())} ${DescriptorCambio.cuando(p.aplicaEn, reloj.ahora(), reloj.zona()).lowercase()}."
                    } else null,
                )
            }
        }
    }

    fun guardar() {
        viewModelScope.launch {
            when (val r = gestor.proponer(propuesta())) {
                is ResultadoPropuesta.Programado -> {
                    val pendiente = gestor.pendientes().first().firstOrNull { it.id == r.id }
                    _estado.update { it.copy(programado = pendiente?.aUi(reloj.ahora(), reloj.zona())) }
                }
                else -> recargar()
            }
        }
    }

    fun cerrarDialogo() = _estado.update { it.copy(programado = null) }

    fun cancelarProgramado(id: Long) {
        viewModelScope.launch {
            gestor.cancelar(id)
            cerrarDialogo()
            recargar()
        }
    }

    private fun propuesta() = _estado.value.let {
        CambioPropuesto(
            EntidadCambio.LIMITE_DIARIO, OperacionCambio.MODIFICAR, AplicadorLimiteDiario.CAMPO_MINUTOS,
            it.minutos?.toString(), aplicacionId = aplicacionId, diaSemana = it.dia,
        )
    }
}

private val INICIALES = listOf("L", "M", "M", "J", "V", "S", "D")

@Composable
fun LimiteDiarioScreen(
    e: LimiteDiarioUi,
    alVolver: () -> Unit,
    alSeleccionarDia: (Int) -> Unit,
    alCambiar: (Int) -> Unit,
    alGuardar: () -> Unit,
    alCerrarDialogo: () -> Unit,
    alCancelarProgramado: (Long) -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp),
            Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            SisyphusBackTopBar(e.nombreApp, alVolver, subtitle = "Límite de uso diario")
            Text("Límite por día", style = SisyphusType.Heading, color = Palette.Text)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
                (1..7).forEach { d ->
                    SisyphusCalendarDay(
                        weekday = INICIALES[d - 1],
                        date = e.minutosPorDia[d]?.let { Formatos.duracion(it.toLong()) } ?: "—",
                        selected = d == e.dia,
                        onClick = { alSeleccionarDia(d) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                SisyphusIconButton(R.drawable.ic_remove, "Restar 15 minutos", { alCambiar(-15) }, style = IconButtonStyle.Outline)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(e.minutos?.toString() ?: "—", style = SisyphusType.Stat, color = Palette.Text, modifier = Modifier.testTag("minutos"))
                    Text("min · ${INICIALES[e.dia - 1]}", style = SisyphusType.Caption, color = Palette.Text600)
                }
                SisyphusIconButton(R.drawable.ic_add, "Sumar 15 minutos", { alCambiar(15) }, style = IconButtonStyle.Outline)
            }
            e.aviso?.let { SisyphusBanner("Estás relajando tu límite", it, R.drawable.ic_hourglass, Modifier.testTag("aviso_relajar")) }
            Text("0 h significa que la app queda siempre bloqueada ese día.", style = SisyphusType.Caption, color = Palette.Text600)
            Box(Modifier.weight(1f))
            SisyphusButton("Guardar cambios", alGuardar, Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp))
        }
        e.programado?.let { DialogoCambioProgramado(it, alCerrarDialogo, alCancelarProgramado) }
    }
}

@Composable
fun LimiteDiarioRuta(contenedor: ContenedorApp, aplicacionId: Long, alVolver: () -> Unit) {
    val vm = viewModel(key = "limite_$aplicacionId") {
        with(contenedor) { LimiteDiarioViewModel(aplicacionId, catalogo, limites, gestorCambios, reloj) }
    }
    val e by vm.estado.collectAsStateWithLifecycle()
    LimiteDiarioScreen(e, alVolver, vm::seleccionarDia, vm::cambiar, vm::guardar, vm::cerrarDialogo, vm::cancelarProgramado)
}
