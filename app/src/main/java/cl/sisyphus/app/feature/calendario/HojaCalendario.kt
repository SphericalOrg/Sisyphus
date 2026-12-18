package cl.sisyphus.app.feature.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.demo.DatosFigma

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaCalendario(alCerrar: () -> Unit, contenido: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = SisyphusShapes.Sheet, containerColor = Palette.Background,
        scrimColor = Palette.Scrim, dragHandle = null,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) { contenido() }
    }
}

@Composable
internal fun ElegirPerfil(
    perfiles: List<PerfilCalendarioUi>,
    perfilId: Long,
    alConfirmar: (Long) -> Unit,
    alEditar: () -> Unit,
) {
    var seleccion by remember(perfilId) { mutableLongStateOf(perfilId) }
    Column(
        Modifier.fillMaxWidth().background(Palette.Background, SisyphusShapes.Sheet)
            .padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp, bottom = 24.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(36.dp, 4.dp).background(Palette.Text200, SisyphusShapes.Pill))
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            Text("Perfil de permisos", style = SisyphusType.Heading)
            Text(
                "Define qué apps se permiten, cuáles se restringen y qué notificaciones pasan durante el bloque.",
                style = SisyphusType.Caption, color = Palette.Text600,
            )
        }
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp)) {
            perfiles.forEach { perfil ->
                val activo = seleccion == perfil.id
                Row(
                    Modifier.fillMaxWidth().clip(SisyphusShapes.Card)
                        .background(if (activo) Palette.Primary50 else Palette.Background)
                        .border(
                            if (activo) 2.dp else 1.dp,
                            if (activo) Palette.Primary else Palette.Text100, SisyphusShapes.Card,
                        )
                        .selectable(activo, role = Role.RadioButton) { seleccion = perfil.id }
                        .padding(14.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).background(if (activo) Palette.Primary else Palette.Text50, SisyphusShapes.AppIcon),
                        Alignment.Center,
                    ) {
                        Icon(
                            painterResource(iconoDePerfil(perfil.icono)), null, Modifier.size(20.dp),
                            tint = if (activo) Palette.Background else Palette.Text,
                        )
                    }
                    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                        Text(perfil.nombre, style = SisyphusType.BodyStrong)
                        Text(
                            if (perfil.predeterminado) "Tu perfil predeterminado" else perfil.resumen,
                            style = SisyphusType.Caption, color = Palette.Text600,
                        )
                    }
                    SisyphusRadio(activo)
                }
            }
        }
        SisyphusButton("Listo", { alConfirmar(seleccion) }, Modifier.fillMaxWidth())
        SisyphusButton("Editar perfiles", alEditar, Modifier.fillMaxWidth(), style = ButtonStyle.Ghost, leadingIcon = R.drawable.ic_tune)
    }
}

@Composable
internal fun ElegirExcepciones(apps: List<AppCalendarioUi>, actuales: Set<Long>, alConfirmar: (Set<Long>) -> Unit) {
    var seleccion by remember(actuales) { mutableStateOf(actuales) }
    val candidatas = remember(apps) { apps.filterNot { it.esEsencial } }
    SisyphusSheetContent(
        "Excepciones", "Elige las apps que seguirán disponibles durante el bloque.",
        "Listo", { alConfirmar(seleccion) },
    ) {
        candidatas.forEach { app ->
            val activa = app.id in seleccion
            val alternar = { seleccion = if (activa) seleccion - app.id else seleccion + app.id }
            SisyphusListRow(
                app.nombre,
                modifier = Modifier.toggleable(value = activa, role = Role.Checkbox, onValueChange = { alternar() }),
                subtitle = app.categoria,
            ) {
                SisyphusCheckbox(activa, onCheckedChange = null, modifier = Modifier.clearAndSetSemantics {})
            }
        }
    }
}

@Preview(name = "3.4 · Elegir perfil", widthDp = 360, heightDp = 800)
@Composable
private fun ElegirPerfilPreview() {
    SisyphusTheme {
        Box(Modifier.fillMaxSize().background(Palette.Scrim), Alignment.BottomCenter) {
            val perfiles = remember {
                DatosFigma.perfiles.map { it.aCalendarioUi(DatosFigma.PERFIL_GENERAL) }
            }
            ElegirPerfil(perfiles, perfiles.first().id, {}, {})
        }
    }
}
