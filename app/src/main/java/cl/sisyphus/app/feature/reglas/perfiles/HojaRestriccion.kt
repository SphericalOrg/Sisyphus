package cl.sisyphus.app.feature.reglas.perfiles

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.model.NivelRestriccion

private const val MIN_LIMITE_MINUTOS = 5
private const val MAX_LIMITE_MINUTOS = 240
private val PRESETS_MINUTOS = listOf(15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "1 h")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaRestriccion(
    app: AppUi,
    perfil: String,
    inicial: RestriccionUi,
    alCerrar: () -> Unit,
    alConfirmar: (RestriccionUi) -> Unit,
) {
    var regla by remember(app.id, inicial) {
        mutableStateOf(inicial.copy(minutos = inicial.minutos.coerceIn(MIN_LIMITE_MINUTOS, MAX_LIMITE_MINUTOS)))
    }
    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SisyphusShapes.Sheet, containerColor = Palette.Background,
        scrimColor = Palette.Scrim, dragHandle = null,
    ) {
        ContenidoRestriccion(
            "${app.nombre} en $perfil",
            regla,
            alCambiar = { regla = it },
            alConfirmar = {
                alConfirmar(regla.copy(minutos = regla.minutos.coerceIn(MIN_LIMITE_MINUTOS, MAX_LIMITE_MINUTOS)))
            },
        )
    }
}

private enum class Opcion(
    val nivel: NivelRestriccion,
    val titulo: String,
    val detalle: String,
    @DrawableRes val icono: Int,
) {
    Permitida(NivelRestriccion.PERMITIDA, "Permitida", "Sin restricción durante el bloque", R.drawable.ic_check),
    Friccion(NivelRestriccion.FRICCION, "Fricción", "Una pausa corta antes de abrirla", R.drawable.ic_hourglass),
    Limite(NivelRestriccion.LIMITE_TIEMPO, "Límite de tiempo", "Un máximo de minutos durante el bloque", R.drawable.ic_timer),
    Bloqueo(NivelRestriccion.BLOQUEO_TOTAL, "Bloqueo total", "No se puede abrir durante el bloque", R.drawable.ic_lock),
}

@Composable
private fun ContenidoRestriccion(
    titulo: String,
    regla: RestriccionUi,
    alCambiar: (RestriccionUi) -> Unit,
    alConfirmar: () -> Unit,
) {
    SisyphusSheetContent(
        title = titulo,
        subtitle = "Elige qué tan restringida queda durante los bloques con este perfil.",
        ctaText = "Listo", onCta = alConfirmar,
        modifier = Modifier.verticalScroll(rememberScrollState()),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
                Opcion.entries.forEach { opcion ->
                    val activa = regla.nivel == opcion.nivel
                    Row(
                        Modifier.fillMaxWidth().clip(SisyphusShapes.Card)
                            .background(if (activa) Palette.Primary50 else Palette.Background)
                            .border(
                                if (activa) 2.dp else 1.dp,
                                if (activa) Palette.Primary else Palette.Text100,
                                SisyphusShapes.Card,
                            )
                            .sisyphusSelectable(activa, Role.RadioButton) { alCambiar(regla.copy(nivel = opcion.nivel)) }
                            .padding(horizontal = 15.dp, vertical = 14.dp),
                        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                    ) {
                        val fondo = if (activa) Palette.Primary else Palette.Text50
                        Box(Modifier.size(40.dp).background(fondo, SisyphusShapes.ButtonSmall), Alignment.Center) {
                            Icon(
                                painterResource(opcion.icono), null, Modifier.size(20.dp),
                                tint = if (activa) Palette.Background else Palette.Text600,
                            )
                        }
                        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                            Text(opcion.titulo, style = SisyphusType.BodyStrong)
                            Text(opcion.detalle, style = SisyphusType.Caption, color = Palette.Text600)
                        }
                        SisyphusRadio(activa)
                    }
                }
            }
            if (regla.nivel == NivelRestriccion.LIMITE_TIEMPO) {
                SelectorMinutos(regla.minutos) { alCambiar(regla.copy(minutos = it)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorMinutos(minutos: Int, alCambiar: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            BotonMinutos(R.drawable.ic_remove, "Reducir límite", minutos > MIN_LIMITE_MINUTOS) {
                alCambiar((minutos - 5).coerceIn(MIN_LIMITE_MINUTOS, MAX_LIMITE_MINUTOS))
            }
            Column(Modifier.widthIn(min = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(minutos.toString(), style = SisyphusType.Stat)
                Text("minutos", style = SisyphusType.Caption, color = Palette.Text600)
            }
            BotonMinutos(R.drawable.ic_add, "Aumentar límite", minutos < MAX_LIMITE_MINUTOS) {
                alCambiar((minutos + 5).coerceIn(MIN_LIMITE_MINUTOS, MAX_LIMITE_MINUTOS))
            }
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PRESETS_MINUTOS.forEach { (valor, etiqueta) ->
                val seleccionado = minutos == valor
                SisyphusChip(
                    label = etiqueta,
                    modifier = Modifier.sisyphusSelectable(seleccionado, Role.Button) { alCambiar(valor) },
                    tone = if (seleccionado) ChipTone.Primary else ChipTone.Neutral,
                    emphasis = if (seleccionado) ChipEmphasis.Solid else ChipEmphasis.Outline,
                )
            }
        }
    }
}

@Composable
private fun BotonMinutos(@DrawableRes icono: Int, descripcion: String, habilitado: Boolean, alTocar: () -> Unit) {
    Box(
        Modifier.size(Dimens.MinTouch).clip(SisyphusShapes.Pill)
            .border(1.5.dp, Palette.Text200, SisyphusShapes.Pill)
            .sisyphusClickable(habilitado, Role.Button, alTocar),
        Alignment.Center,
    ) {
        Icon(
            painterResource(icono), descripcion, Modifier.size(20.dp),
            tint = if (habilitado) Palette.Text else Palette.Text400,
        )
    }
}

@Preview(name = "4.3 · Nivel de restricción", widthDp = 360, heightDp = 800)
@Composable
private fun VistaRestriccion() {
    SisyphusTheme {
        Box(Modifier.fillMaxSize().background(Palette.Text), Alignment.BottomCenter) {
            var regla by remember { mutableStateOf(RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 15)) }
            ContenidoRestriccion("YouTube en Estudio", regla, { regla = it }, {})
        }
    }
}
