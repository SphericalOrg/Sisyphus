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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.demo.DatosFigma
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

private enum class Modal { Perfil, Excepciones, Eliminar }

@Composable
internal fun EditorBloque(
    evento: EventoUi,
    perfiles: List<PerfilCalendarioUi>,
    apps: List<AppCalendarioUi>,
    predeterminadoId: Long,
    enCursoRestrictivo: Boolean = false,
    errorHoraFin: String? = null,
    alCambiar: (EventoUi) -> Unit,
    alVolver: () -> Unit,
    alGuardar: () -> Unit,
    alEliminar: () -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    var modal by remember(evento.id) { mutableStateOf<Modal?>(null) }
    val nuevo = evento.id == 0L
    val tipo = if (evento.libre) "evento" else "bloque"
    val perfil = perfiles.perfilPara(evento.perfilId)

    Column(Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().imePadding()) {
        SisyphusBackTopBar(
            if (nuevo) "Nuevo $tipo" else "Editar $tipo", alVolver,
            Modifier.padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp),
            subtitle = if (evento.origen == "Sisyphus") "Calendario de Sisyphus" else evento.origen,
            action = if (nuevo || enCursoRestrictivo) null else "Eliminar",
            onAction = { modal = Modal.Eliminar },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin, vertical = 14.dp),
            Arrangement.spacedBy(14.dp),
        ) {
            if (enCursoRestrictivo) {
                SisyphusBanner(
                    "Bloque en curso",
                    "Mientras este bloque esté activo no puedes eliminarlo, acortarlo ni relajar sus permisos.",
                    R.drawable.ic_lock,
                    tone = BannerTone.Accent,
                )
            }
            SisyphusTextField(
                evento.titulo,
                { alCambiar(evento.copy(titulo = it)) },
                "Título",
                placeholder = "Título del $tipo",
            )
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                Hora(
                    "Inicio", evento.inicio, Modifier.weight(1f), "hora_inicio",
                    enabled = !enCursoRestrictivo,
                ) { alCambiar(evento.copy(inicio = it)) }
                Hora(
                    "Fin", evento.fin, Modifier.weight(1f), "hora_fin",
                    enabled = true,
                ) { alCambiar(evento.copy(fin = it)) }
            }
            if (errorHoraFin != null) {
                Text(errorHoraFin, style = SisyphusType.Caption, color = Palette.Accent700)
            } else if (evento.inicio == evento.fin) {
                Text("Elige una hora de fin distinta.", style = SisyphusType.Caption, color = Palette.Accent700)
            } else if (evento.inicio > evento.fin) {
                Text("Termina al día siguiente.", style = SisyphusType.Caption, color = Palette.Text600)
            }
            Repeticion(evento.dias) { alCambiar(evento.copy(dias = it)) }

            val cambiarLibre: (Boolean) -> Unit = { activar ->
                if (!enCursoRestrictivo || !activar) {
                    alCambiar(
                        evento.copy(
                            libre = activar,
                            perfilId = if (!activar && evento.perfilId == null) predeterminadoId else evento.perfilId,
                        ),
                    )
                }
            }
            SisyphusListRow(
                "Tiempo libre",
                Modifier.testTag("tiempo_libre").toggleable(
                    value = evento.libre,
                    enabled = !enCursoRestrictivo,
                    role = Role.Switch,
                    onValueChange = cambiarLibre,
                ),
                subtitle = if (enCursoRestrictivo) {
                    "Bloqueado mientras el bloque está en curso"
                } else {
                    "Uso libre de tus apps durante este evento"
                },
                leadingIcon = R.drawable.ic_sun,
            ) {
                SisyphusToggle(
                    evento.libre,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                    enabled = !enCursoRestrictivo,
                )
            }
            if (evento.libre) {
                val cuerpoLibre = buildString {
                    append("Durante este evento puedes usar tus apps libremente. En el calendario se ve distinto a un bloque.")
                    if (evento.perfilId != null || evento.excepciones.isNotEmpty()) {
                        append("\nAl guardar como tiempo libre se descartarán el perfil y las excepciones de este bloque.")
                    }
                }
                SisyphusBanner("Tiempo libre", cuerpoLibre, R.drawable.ic_sun)
            } else {
                Selector(
                    "Perfil de permisos",
                    perfil.nombre,
                    Modifier.testTag("perfil_bloque"),
                    enabled = !enCursoRestrictivo,
                ) { if (!enCursoRestrictivo) modal = Modal.Perfil }
                if (enCursoRestrictivo) {
                    Text(
                        "No puedes cambiar el perfil mientras el bloque está en curso.",
                        style = SisyphusType.Caption, color = Palette.Text600,
                    )
                }
                Excepciones(
                    apps.filter { it.id in evento.excepciones },
                    puedeAgregar = !enCursoRestrictivo,
                    alAgregar = { if (!enCursoRestrictivo) modal = Modal.Excepciones },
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
            Text(
                if (enCursoRestrictivo) {
                    "Bloque en curso: solo puedes alargar el fin o quitar excepciones."
                } else {
                    "Los cambios en el calendario se aplican de inmediato"
                },
                style = SisyphusType.Caption, color = Palette.Text600,
            )
        }
    }

    val cerrar = { modal = null }
    when (modal) {
        Modal.Perfil -> HojaCalendario(cerrar) {
            ElegirPerfil(
                perfiles, perfil.id,
                alConfirmar = { alCambiar(evento.copy(perfilId = it)); cerrar() },
                alEditar = { cerrar(); alEditarPerfiles() },
            )
        }
        Modal.Excepciones -> HojaCalendario(cerrar) {
            ElegirExcepciones(apps, evento.excepciones) {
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
private fun Hora(
    etiqueta: String,
    hora: LocalTime,
    modifier: Modifier,
    tag: String,
    enabled: Boolean = true,
    alElegir: (LocalTime) -> Unit,
) {
    val contexto = LocalContext.current
    Selector(etiqueta, hora.toString(), modifier.testTag(tag), enabled = enabled) {
        TimePickerDialog(
            contexto, { _, h, m -> alElegir(LocalTime.of(h, m)) }, hora.hour, hora.minute, true,
        ).show()
    }
}

@Composable
private fun Selector(
    etiqueta: String,
    valor: String,
    modifier: Modifier,
    enabled: Boolean = true,
    alAbrir: () -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = alAbrir),
        Arrangement.spacedBy(6.dp),
    ) {
        Text(etiqueta, style = SisyphusType.Label, color = if (enabled) Palette.Text else Palette.Text400)
        Row(
            Modifier.fillMaxWidth().heightIn(min = Dimens.FieldHeight)
                .clip(SisyphusShapes.Field)
                .background(if (enabled) Palette.Background else Palette.Text50)
                .border(1.dp, if (enabled) Palette.Text200 else Palette.Text100, SisyphusShapes.Field)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(valor, Modifier.weight(1f), style = SisyphusType.Body, color = if (enabled) Palette.Text else Palette.Text400)
            Icon(
                painterResource(R.drawable.ic_chevron_down), null, Modifier.size(20.dp),
                tint = if (enabled) Palette.Text600 else Palette.Text400,
            )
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
                            Modifier.clearAndSetSemantics {},
                            style = SisyphusType.Label,
                            color = if (activo) Palette.Background else Palette.Text600,
                        )
                    }
                }
            }
        }
        Text(descripcionDias(dias), style = SisyphusType.Caption, color = Palette.Text600)
    }
}

@Composable
private fun Excepciones(
    apps: List<AppCalendarioUi>,
    puedeAgregar: Boolean,
    alAgregar: () -> Unit,
    alQuitar: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                if (apps.isEmpty()) "Excepciones" else "Excepciones (${apps.size})",
                style = SisyphusType.Heading,
            )
            Row(
                Modifier.clip(SisyphusShapes.Pill)
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = puedeAgregar, role = Role.Button, onClick = alAgregar)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
            ) {
                Text("Agregar", style = SisyphusType.LabelStrong, color = if (puedeAgregar) Palette.Primary else Palette.Text400)
                Icon(
                    painterResource(R.drawable.ic_chevron_right), null, Modifier.size(16.dp),
                    tint = if (puedeAgregar) Palette.Primary else Palette.Text400,
                )
            }
        }
        Text(
            if (puedeAgregar) "Apps que siguen disponibles porque este bloque las necesita."
            else "No puedes agregar excepciones mientras el bloque está en curso.",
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
    val perfiles = remember { DatosFigma.perfiles.map { it.aCalendarioUi(DatosFigma.PERFIL_GENERAL) } }
    val apps = remember { DatosFigma.apps.map { it.aCalendarioUi() } }
    SisyphusTheme {
        EditorBloque(
            ejemplo, perfiles, apps, DatosFigma.PERFIL_GENERAL,
            alCambiar = {}, alVolver = {}, alGuardar = {}, alEliminar = {}, alEditarPerfiles = {},
        )
    }
}

@Preview(name = "3.2 · Editor de bloque", widthDp = 360, heightDp = 800)
@Composable
private fun BloquePreview() = EjemploEditor(libre = false)

@Preview(name = "3.3 · Editor de tiempo libre", widthDp = 360, heightDp = 800)
@Composable
private fun LibrePreview() = EjemploEditor(libre = true)
