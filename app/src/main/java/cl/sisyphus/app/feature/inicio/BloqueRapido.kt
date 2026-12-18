package cl.sisyphus.app.feature.inicio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sisyphus.app.R
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.IniciadorBloqueRapido
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ChipEmphasis
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusRadio
import cl.sisyphus.app.core.designsystem.components.SisyphusScrim
import cl.sisyphus.app.core.designsystem.components.SisyphusSheetContent
import cl.sisyphus.app.core.designsystem.components.SisyphusToast
import cl.sisyphus.app.core.designsystem.iconoDePerfil
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.core.time.RelojConfiable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Ámbito: Francisco. Hoja "Bloque rápido" (wireframe `2 · Inicio`, CU-11) y toast de confirmación.

data class PerfilOpcion(val id: Long, val nombre: String, val icono: String, val descripcion: String)

data class BloqueRapidoUi(
    val visible: Boolean = false,
    val duraciones: List<Int> = listOf(15, 25, 45, 60, 90),
    val duracion: Int = 45,
    val perfiles: List<PerfilOpcion> = emptyList(),
    val perfilId: Long? = null,
    val terminaA: String = "",
    val toast: String? = null,
    val error: String? = null,
)

fun PerfilResumen.descripcion(predeterminado: Boolean): String = when {
    predeterminado -> "Tu perfil predeterminado"
    nivelPorDefecto == NivelRestriccion.BLOQUEO_TOTAL -> "Todas bloqueadas"
    appsBloqueadas == 0 && appsConLimite == 0 -> "Sin restricciones por app"
    else -> listOfNotNull(
        "$appsBloqueadas apps bloqueadas".takeIf { appsBloqueadas > 0 },
        "$appsConLimite con límite".takeIf { appsConLimite > 0 },
    ).joinToString(" · ")
}

class BloqueRapidoViewModel(
    private val perfiles: PerfilesContract,
    private val configuracion: ConfiguracionContract,
    private val iniciador: IniciadorBloqueRapido,
    private val reloj: RelojConfiable,
) : ViewModel() {
    private val _estado = MutableStateFlow(BloqueRapidoUi())
    val estado: StateFlow<BloqueRapidoUi> = _estado

    init {
        viewModelScope.launch {
            combine(perfiles.resumenes(), configuracion.observar()) { lista, config ->
                lista.map { PerfilOpcion(it.id, it.nombre, it.icono, it.descripcion(it.id == config.perfilPredeterminadoId)) } to
                    config.perfilPredeterminadoId
            }.collect { (opciones, predeterminado) ->
                _estado.update { it.copy(perfiles = opciones, perfilId = it.perfilId ?: predeterminado) }
            }
        }
    }

    fun abrir() = _estado.update { it.copy(visible = true, error = null, terminaA = terminaA(it.duracion)) }

    fun cerrar() = _estado.update { it.copy(visible = false) }

    fun elegirDuracion(min: Int) = _estado.update { it.copy(duracion = min, terminaA = terminaA(min)) }

    fun elegirPerfil(id: Long) = _estado.update { it.copy(perfilId = id) }

    /** [alIniciar] avisa a Inicio para que muestre el bloque de inmediato. */
    fun empezar(alIniciar: () -> Unit = {}) {
        val e = _estado.value
        val perfil = e.perfiles.firstOrNull { it.id == e.perfilId } ?: return
        viewModelScope.launch {
            runCatching { iniciador.iniciar(e.duracion, perfil.id, perfil.nombre) }
                .onSuccess { fin ->
                    alIniciar()
                    _estado.update {
                        it.copy(visible = false, toast = "Bloque rápido iniciado · termina ${Formatos.hora(fin, reloj.zona())}")
                    }
                    delay(3_000)
                    _estado.update { it.copy(toast = null) }
                }
                .onFailure { err -> _estado.update { it.copy(error = err.message ?: "No se pudo iniciar el bloque") } } // CU-11 3a
        }
    }

    private fun terminaA(min: Int) = "Terminará a las ${Formatos.hora(reloj.ahora().plusSeconds(min * 60L), reloj.zona())}"

    /** Para pruebas: espera a que lleguen los perfiles. */
    suspend fun listo() = estado.first { it.perfiles.isNotEmpty() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HojaBloqueRapido(
    e: BloqueRapidoUi,
    alCerrar: () -> Unit,
    alElegirDuracion: (Int) -> Unit,
    alElegirPerfil: (Long) -> Unit,
    alEmpezar: () -> Unit,
) {
    BackHandler(onBack = alCerrar)
    Box(Modifier.fillMaxSize().testTag("hoja_bloque_rapido")) {
        SisyphusScrim(alCerrar)
        SisyphusSheetContent(
            title = "Bloque rápido",
            subtitle = "Empieza ahora y termina solo. Elige cuánto dura y qué perfil aplica.",
            ctaText = "Empezar ahora",
            onCta = alEmpezar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        ) {
            Text("DURACIÓN", style = SisyphusType.Overline, color = Palette.Text600)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                e.duraciones.forEach { d ->
                    SisyphusChip(
                        "$d min",
                        Modifier.clickable { alElegirDuracion(d) },
                        tone = if (d == e.duracion) ChipTone.Primary else ChipTone.Neutral,
                        emphasis = if (d == e.duracion) ChipEmphasis.Solid else ChipEmphasis.Outline,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("PERFIL", style = SisyphusType.Overline, color = Palette.Text600)
            e.perfiles.forEach { p ->
                SisyphusListRow(
                    title = p.nombre,
                    subtitle = p.descripcion,
                    leadingIcon = iconoDePerfil(p.icono),
                    onClick = { alElegirPerfil(p.id) },
                    trailing = { SisyphusRadio(p.id == e.perfilId) },
                )
            }
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_clock), null, Modifier.size(16.dp), tint = Palette.Text600)
                Text(e.terminaA, style = SisyphusType.Caption, color = Palette.Text600)
            }
            e.error?.let { Text(it, style = SisyphusType.Caption, color = Palette.Accent700) }
        }
    }
}

@Composable
fun ToastBloqueRapido(mensaje: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        SisyphusToast(mensaje, R.drawable.ic_check, Modifier.testTag("toast"))
    }
}
