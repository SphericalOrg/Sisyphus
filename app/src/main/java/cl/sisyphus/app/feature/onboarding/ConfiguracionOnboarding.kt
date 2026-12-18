package cl.sisyphus.app.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonSize
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusCheckbox
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.designsystem.components.SisyphusFlowScreen
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader
import cl.sisyphus.app.core.designsystem.components.SisyphusToggle
import cl.sisyphus.app.core.designsystem.shadowCard
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.demo.FilaAppDemo

private data class Permiso(val id: Int, val titulo: String, val descripcion: String, @DrawableRes val icono: Int)

private val permisos = listOf(
    Permiso(1, "Acceso de uso", "Para saber qué app abres y cuánto la usas.", R.drawable.figma_permiso_uso),
    Permiso(2, "Mostrar sobre otras apps", "Para mostrar la pausa o el bloqueo encima de la app.", R.drawable.figma_permiso_superposicion),
    Permiso(3, "Calendario", "Para leer tus eventos y aplicar sus perfiles.", R.drawable.ic_calendar),
    Permiso(4, "Notificaciones", "Para avisarte cuando empieza un bloque.", R.drawable.figma_permiso_notificaciones),
)

@Composable
internal fun PermisosOnboarding(
    concedidos: List<Int>,
    alPermitir: (Int) -> Unit,
    alVolver: () -> Unit,
    alContinuar: () -> Unit,
) {
    PasoOnboarding(1, "Permisos", "Continuar", "Puedes cambiarlos después en Ajustes", alVolver, alContinuar) {
        TextoBody("Sisyphus necesita estos permisos para aplicar tus reglas. Tú decides cada uno.")
        permisos.forEach { permiso ->
            Row(
                Modifier.fillMaxWidth().border(1.dp, Palette.Text100, SisyphusShapes.Card).padding(15.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                IconoEnCaja(permiso.icono, if (permiso.id == 1) Palette.Text else Palette.Primary)
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(permiso.titulo, style = SisyphusType.BodyStrong, color = Palette.Text)
                    Text(permiso.descripcion, style = SisyphusType.Caption, color = Palette.Text600)
                }
                Box(Modifier.width(120.dp), contentAlignment = Alignment.Center) {
                    if (permiso.id in concedidos) {
                        SisyphusChip("Permitido", tone = ChipTone.Primary, icon = R.drawable.ic_check)
                    } else {
                        SisyphusButton(
                            "Permitir", { alPermitir(permiso.id) },
                            Modifier.fillMaxWidth().semantics { onClick(label = "Permitir ${permiso.titulo}", action = null) },
                            size = ButtonSize.Small,
                        )
                    }
                }
            }
        }
    }
}

private data class Fuente(val id: Int, val nombre: String, val descripcion: String)

private val fuentesGoogle = listOf(
    Fuente(1, "Personal", "12 eventos esta semana"),
    Fuente(2, "Universidad", "8 eventos esta semana"),
    Fuente(3, "Cumpleaños", "Solo recordatorios"),
)

@Composable
internal fun CalendarioOnboarding(
    cuenta: Int,
    seleccion: List<Int>,
    alCambiarCuenta: (Int) -> Unit,
    alSeleccionar: (Int) -> Unit,
    alVolver: () -> Unit,
    alContinuar: () -> Unit,
) {
    var eligiendoCuenta by rememberSaveable { mutableStateOf(false) }
    PasoOnboarding(
        2, "Conecta tu calendario", "Continuar", "Los eventos sin perfil usarán tu perfil predeterminado",
        alVolver, alContinuar,
    ) {
        TextoBody("Tus bloques salen de tu calendario. Puedes usar Google, el calendario del teléfono y el de Sisyphus al mismo tiempo.")
        Column(
            Modifier.fillMaxWidth().shadowCard(20.dp).clip(SisyphusShapes.CardLarge).background(Palette.Background)
                .border(1.dp, Palette.Text100, SisyphusShapes.CardLarge).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val (nombre, correo) = DatosFigma.cuentasOnboarding[cuenta]
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(SisyphusShapes.ButtonSmall).background(Palette.Text50),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.figma_google), null, Modifier.size(24.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(nombre, style = SisyphusType.BodyStrong, color = Palette.Text)
                    Text(correo, style = SisyphusType.Caption, color = Palette.Text600)
                    SisyphusChip("Conectado", tone = ChipTone.Primary, icon = R.drawable.ic_check)
                }
            }
            HorizontalDivider(color = Palette.Text100)
            SisyphusButton(
                "Usar otra cuenta", { eligiendoCuenta = true }, Modifier.fillMaxWidth(),
                style = ButtonStyle.Ghost, size = ButtonSize.Small,
            )
        }
        SisyphusSectionHeader("Calendarios de Google")
        Column {
            fuentesGoogle.forEach { fuente ->
                FilaFuente(fuente, R.drawable.ic_calendar, fuente.id in seleccion) { alSeleccionar(fuente.id) }
            }
        }
        SisyphusSectionHeader("Otros calendarios")
        Column {
            val telefonoActivo = 4 in seleccion
            SisyphusListRow(
                "Calendario del teléfono",
                Modifier.toggleable(telefonoActivo, role = Role.Switch) { alSeleccionar(4) },
                subtitle = "Eventos guardados en tu celular",
                leadingIcon = R.drawable.figma_calendario_telefono,
                trailing = {
                    Box(Modifier.clearAndSetSemantics { }) {
                        SisyphusToggle(telefonoActivo, onCheckedChange = null)
                    }
                },
            )
            SisyphusListRow(
                "Calendario de Sisyphus",
                subtitle = "Siempre activo · guarda los bloques que creas en la app",
                leadingIcon = R.drawable.figma_calendario_sisyphus,
            )
        }
    }
    if (eligiendoCuenta) {
        AlertDialog(
            onDismissRequest = { eligiendoCuenta = false },
            title = { Text("Elige una cuenta de ejemplo") },
            text = {
                Column {
                    DatosFigma.cuentasOnboarding.forEachIndexed { indice, (nombre, correo) ->
                        SisyphusListRow(nombre, subtitle = correo, onClick = {
                            alCambiarCuenta(indice)
                            eligiendoCuenta = false
                        })
                    }
                }
            },
            confirmButton = {
                SisyphusButton("Cancelar", { eligiendoCuenta = false }, style = ButtonStyle.Ghost, size = ButtonSize.Small)
            },
        )
    }
}

@Composable
private fun FilaFuente(fuente: Fuente, icono: Int, marcada: Boolean, alPulsar: () -> Unit) {
    SisyphusListRow(
        fuente.nombre, Modifier.toggleable(marcada, role = Role.Checkbox) { alPulsar() },
        subtitle = fuente.descripcion, leadingIcon = icono,
        trailing = { CasillaOnboarding(marcada) },
    )
}

@Composable
internal fun AppsOnboarding(
    seleccion: List<Long>,
    consulta: String,
    alBuscar: (String) -> Unit,
    alSeleccionar: (Long) -> Unit,
    alVolver: () -> Unit,
    alCompletar: () -> Unit,
) {
    val resumen = when (seleccion.size) {
        0 -> "Ninguna app seleccionada"
        1 -> "1 app seleccionada"
        else -> "${seleccion.size} apps seleccionadas"
    }
    PasoOnboarding(
        3, "Elige tus apps restringidas", "Listo", "$resumen · puedes cambiarlas después", alVolver, alCompletar,
        modifier = Modifier.imePadding(),
    ) {
        TextoBody("Son las apps que más te distraen. Sisyphus las restringe según tus bloques y límites.")
        BuscarApps(consulta, alBuscar)
        SisyphusSectionHeader("Más usadas esta semana")
        Column {
            val visibles = DatosFigma.appsOnboarding.filter { it.nombre.contains(consulta.trim(), ignoreCase = true) }
            if (visibles.isEmpty()) TextoBody("No se encontraron apps.")
            visibles.forEach { app ->
                val marcada = app.id in seleccion
                FilaAppDemo(
                    app, app.usoDiario,
                    Modifier.toggleable(marcada, role = Role.Checkbox) { alSeleccionar(app.id) },
                ) {
                    CasillaOnboarding(marcada)
                }
            }
        }
    }
}

@Composable
private fun BuscarApps(consulta: String, alBuscar: (String) -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    BasicTextField(
        value = consulta,
        onValueChange = alBuscar,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Buscar apps" },
        textStyle = SisyphusType.Body.copy(color = Palette.Text),
        cursorBrush = SolidColor(Palette.Primary),
        interactionSource = interaccion,
        singleLine = true,
        decorationBox = { campo ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(SisyphusShapes.Field)
                    .background(Palette.Text50)
                    .border(1.dp, if (enfocado) Palette.Primary else Color.Transparent, SisyphusShapes.Field)
                    .padding(start = 14.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.figma_buscar), null, Modifier.size(20.dp), tint = Palette.Text600)
                Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    if (consulta.isEmpty()) Text("Buscar apps", style = SisyphusType.Body, color = Palette.Text400)
                    campo()
                }
                if (consulta.isNotEmpty()) {
                    IconButton(onClick = { alBuscar("") }, modifier = Modifier.size(44.dp)) {
                        Icon(painterResource(R.drawable.ic_close), "Limpiar búsqueda")
                    }
                }
            }
        },
    )
}

@Composable
private fun PasoOnboarding(
    paso: Int,
    titulo: String,
    accion: String,
    ayuda: String,
    alVolver: () -> Unit,
    alContinuar: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    SisyphusFlowScreen(
        topBar = {
            SisyphusBackTopBar(titulo, alVolver, Modifier.padding(top = 24.dp), subtitle = "Paso $paso de 3")
        },
        step = paso,
        footer = {
            Column {
                HorizontalDivider(color = Palette.Text100)
                Column(
                    Modifier.padding(horizontal = Dimens.ScreenMargin).padding(top = 12.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SisyphusButton(
                        accion, alContinuar, Modifier.fillMaxWidth(),
                        trailingIcon = if (paso < 3) R.drawable.figma_flecha else null,
                    )
                    Text(ayuda, style = SisyphusType.Caption, color = Palette.Text600, textAlign = TextAlign.Center)
                }
            }
        },
        modifier = modifier,
        footerPadding = PaddingValues(0.dp),
        content = contenido,
    )
}

@Composable
private fun TextoBody(texto: String) {
    Text(texto, style = SisyphusType.Body, color = Palette.Text600)
}

@Composable
private fun CasillaOnboarding(marcada: Boolean) {
    Box(Modifier.clearAndSetSemantics { }) {
        SisyphusCheckbox(marcada, onCheckedChange = null)
    }
}

@Composable
private fun IconoEnCaja(icono: Int, tinta: Color) {
    Box(Modifier.size(40.dp).clip(SisyphusShapes.ButtonSmall).background(Palette.Primary50), Alignment.Center) {
        Icon(painterResource(icono), null, Modifier.size(20.dp), tint = tinta)
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewPermisos() = SisyphusTheme { PermisosOnboarding(emptyList(), {}, {}, {}) }

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewCalendario() = SisyphusTheme { CalendarioOnboarding(0, listOf(1, 2, 4), {}, {}, {}, {}) }

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewApps() = SisyphusTheme { AppsOnboarding(DatosFigma.appsRestringidasOnboarding, "", {}, {}, {}, {}) }
