package cl.sisyphus.app.feature.calendario

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.feature.reglas.perfiles.AppUi
import cl.sisyphus.app.feature.reglas.perfiles.EstadoPerfiles
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

private enum class Modal { Perfil, Excepciones, Eliminar }

@Composable
internal fun EditorBloque(
    evento: EventoUi,
    perfiles: EstadoPerfiles,
    alCambiar: (EventoUi) -> Unit,
    alVolver: () -> Unit,
    alGuardar: () -> Unit,
    alEliminar: () -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    var modal by remember { mutableStateOf<Modal?>(null) }
    val nuevo = evento.id == 0L
    val tipo = if (evento.libre) "evento" else "bloque"
    val perfil = perfiles.perfiles.perfilPara(evento.perfilId)
    Column(Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().imePadding()) {
        SisyphusBackTopBar(
            if (nuevo) "Nuevo $tipo" else "Editar $tipo", alVolver,
            Modifier.padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp),
            subtitle = if (evento.origen == "Sisyphus") "Calendario de Sisyphus" else evento.origen,
            action = if (nuevo) null else "Eliminar",
            onAction = { modal = Modal.Eliminar },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin, vertical = 18.dp),
            Arrangement.spacedBy(18.dp),
        ) {
            SisyphusTextField(evento.titulo, { alCambiar(evento.copy(titulo = it)) }, "Título", placeholder = "Título del $tipo")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                Hora("Inicio", evento.inicio, Modifier.weight(1f), "hora_inicio") { alCambiar(evento.copy(inicio = it)) }
                Hora("Fin", evento.fin, Modifier.weight(1f), "hora_fin") { alCambiar(evento.copy(fin = it)) }
            }
            if (evento.inicio == evento.fin) {
                Text("Elige una hora de fin distinta.", style = SisyphusType.Caption, color = Palette.Accent700)
            } else if (evento.inicio > evento.fin) {
                Text("Termina al día siguiente.", style = SisyphusType.Caption, color = Palette.Text600)
            }
            Repeticion(evento.dias) { alCambiar(evento.copy(dias = it)) }
            SisyphusListRow(
                "Tiempo libre", subtitle = "Uso libre de tus apps durante este evento", leadingIcon = R.drawable.jun_sun,
                onClick = { alCambiar(evento.copy(libre = !evento.libre)) },
            ) {
                SisyphusToggle(
                    evento.libre, { alCambiar(evento.copy(libre = it)) },
                    Modifier.testTag("tiempo_libre").semantics { contentDescription = "Tiempo libre" },
                )
            }
            if (evento.libre) {
                SisyphusBanner(
                    "Tiempo libre",
                    "Durante este evento puedes usar tus apps libremente. En el calendario se ve distinto a un bloque.",
                    R.drawable.jun_sun,
                )
            } else {
                Selector("Perfil de permisos", perfil.nombre, Modifier.testTag("perfil_bloque")) { modal = Modal.Perfil }
                Excepciones(
                    perfiles.apps.filter { it.id in evento.excepciones },
                    alAgregar = { modal = Modal.Excepciones },
                    alQuitar = { alCambiar(evento.copy(excepciones = evento.excepciones - it)) },
                )
            }
        }
        HorizontalDivider(color = Palette.Text100)
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = Dimens.ScreenMargin, vertical = 12.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
        ) {
            SisyphusButton(
                "Guardar $tipo", alGuardar, Modifier.fillMaxWidth(),
                enabled = evento.titulo.isNotBlank() && evento.inicio != evento.fin,
            )
            Text("Los cambios en el calendario se aplican de inmediato", style = SisyphusType.Caption, color = Palette.Text600)
        }
    }

    val cerrar = { modal = null }
    when (modal) {
        Modal.Perfil -> HojaCalendario(cerrar) {
            ElegirPerfil(
                perfiles.perfiles, perfil.id,
                alConfirmar = { alCambiar(evento.copy(perfilId = it)); cerrar() },
                alEditar = { cerrar(); alEditarPerfiles() },
            )
        }
        Modal.Excepciones -> HojaCalendario(cerrar) {
            ElegirExcepciones(perfiles.apps, evento.excepciones) {
                alCambiar(evento.copy(excepciones = it))
                cerrar()
            }
        }
        Modal.Eliminar -> Dialog(onDismissRequest = cerrar) {
            SisyphusDialogCard(
                "¿Eliminar $tipo?", "Se eliminará «${evento.titulo}» del calendario, incluidas sus repeticiones.",
                "Cancelar", cerrar, "Confirmar eliminación", alEliminar,
            )
        }
        null -> Unit
    }
}

@Composable
private fun Hora(etiqueta: String, hora: LocalTime, modifier: Modifier, tag: String, alElegir: (LocalTime) -> Unit) {
    val contexto = LocalContext.current
    Selector(etiqueta, hora.toString(), modifier.testTag(tag)) {
        TimePickerDialog(
            contexto, { _, h, m -> alElegir(LocalTime.of(h, m)) }, hora.hour, hora.minute, true,
        ).show()
    }
}

@Composable
private fun Selector(etiqueta: String, valor: String, modifier: Modifier, alAbrir: () -> Unit) {
    Column(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = alAbrir),
        Arrangement.spacedBy(6.dp),
    ) {
        Text(etiqueta, style = SisyphusType.Label)
        Row(
            Modifier.fillMaxWidth().heightIn(min = Dimens.FieldHeight)
                .border(1.dp, Palette.Text200, SisyphusShapes.Field).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(valor, Modifier.weight(1f), style = SisyphusType.Body)
            Icon(painterResource(R.drawable.jun_chevron_down), null, Modifier.size(20.dp), tint = Palette.Text600)
        }
    }
}

private fun DayOfWeek.nombre() = getDisplayName(TextStyle.FULL, Formatos.ES)

private fun descripcionDias(dias: Set<DayOfWeek>) = when {
    dias.isEmpty() -> "No se repite"
    dias.size == 7 -> "Se repite todos los días"
    dias == DayOfWeek.entries.take(5).toSet() -> "Se repite de lunes a viernes"
    else -> "Se repite los " + dias.sorted().joinToString { it.nombre() }
}

@Composable
private fun Repeticion(dias: Set<DayOfWeek>, alCambiar: (Set<DayOfWeek>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Repetir", style = SisyphusType.Label)
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { dia ->
                val activo = dia in dias
                Box(
                    Modifier.weight(1f).height(Dimens.MinTouch).testTag("repetir_${dia.value}")
                        .semantics { contentDescription = dia.nombre() }
                        .toggleable(activo, role = Role.Checkbox) { alCambiar(if (it) dias + dia else dias - dia) },
                    Alignment.Center,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(if (activo) Palette.Primary else Palette.Text50)
                            .border(1.dp, if (activo) Palette.Primary else Palette.Text100, CircleShape),
                        Alignment.Center,
                    ) {
                        Text(
                            dia.nombre().take(1).uppercase(Formatos.ES),
                            style = SisyphusType.Label, color = if (activo) Palette.Background else Palette.Text600,
                        )
                    }
                }
            }
        }
        Text(descripcionDias(dias), style = SisyphusType.Caption, color = Palette.Text600)
    }
}

@Composable
private fun Excepciones(apps: List<AppUi>, alAgregar: () -> Unit, alQuitar: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Excepciones", style = SisyphusType.Heading)
            Row(
                Modifier.clickable(role = Role.Button, onClick = alAgregar).padding(vertical = 8.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
            ) {
                Text("Agregar", style = SisyphusType.LabelStrong, color = Palette.Primary)
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(16.dp), tint = Palette.Primary)
            }
        }
        Text(
            "Apps que siguen disponibles porque este bloque las necesita.",
            style = SisyphusType.Caption, color = Palette.Text600,
        )
        apps.forEach { app ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(Palette.Primary, SisyphusShapes.AppIcon), Alignment.Center) {
                    Text(app.sigla, style = SisyphusType.BodyStrong, color = Palette.Background)
                }
                Column(Modifier.weight(1f)) {
                    Text(app.nombre, style = SisyphusType.BodyStrong)
                    Text(app.categoria, style = SisyphusType.Caption, color = Palette.Text600)
                }
                SisyphusIconButton(
                    R.drawable.ic_close, "Quitar ${app.nombre}", { alQuitar(app.id) },
                    style = IconButtonStyle.Ghost, large = false,
                )
            }
        }
    }
}

@Composable
private fun EjemploEditor(libre: Boolean) {
    val estado = remember { EstadoCalendario() }
    val ejemplo = estado.eventos(estado.hoy).first { it.libre == libre && (libre || it.dias.isNotEmpty()) }
    SisyphusTheme { EditorBloque(ejemplo, remember { EstadoPerfiles() }, {}, {}, {}, {}, {}) }
}

@Preview(name = "3.2 · Editor de bloque", widthDp = 360, heightDp = 800)
@Composable
private fun BloquePreview() = EjemploEditor(libre = false)

@Preview(name = "3.3 · Editor de tiempo libre", widthDp = 360, heightDp = 800)
@Composable
private fun LibrePreview() = EjemploEditor(libre = true)
