package cl.sisyphus.app.feature.calendario

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.feature.reglas.perfiles.EstadoPerfiles
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CalendarioRuta(
    contenedor: Dependencias,
    alSeleccionarPestana: (MainTab) -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    val vm = viewModel(key = "calendario_${System.identityHashCode(contenedor)}") {
        CalendarioViewModel(contenedor)
    }
    val ui by vm.estado.collectAsStateWithLifecycle()
    CalendarioContenido(
        ui = ui,
        alElegirDia = vm::elegirDia,
        alNuevo = vm::abrirNuevo,
        alAbrirEvento = vm::abrirEvento,
        alCambiarBorrador = vm::actualizarBorrador,
        alVolver = vm::cerrarEditor,
        alGuardar = vm::guardar,
        alEliminar = vm::eliminar,
        alSeleccionarPestana = { tab ->
            vm.cerrarEditor()
            alSeleccionarPestana(tab)
        },
        alEditarPerfiles = alEditarPerfiles,
    )
}

@Composable
fun CalendarioRuta(
    estado: EstadoCalendario,
    perfiles: EstadoPerfiles,
    alSeleccionarPestana: (MainTab) -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    var dia by rememberSaveable { mutableStateOf(estado.hoy) }
    var borrador by estado::borrador
    var originalActivo by remember(borrador?.id) { mutableStateOf<EventoUi?>(null) }
    var errorHoraFin by remember(borrador?.id) { mutableStateOf<String?>(null) }

    val perfilesUi = remember(perfiles.perfiles) { perfiles.perfiles.map { it.aCalendarioUi() } }
    val appsUi = remember(perfiles.apps) { perfiles.apps.map { it.aCalendarioUi() } }
    val activasIds = estado.activasRestrictivasIds
    val eventoActual = borrador
    val enCursoRestrictivo = eventoActual != null && estado.esEnCursoRestrictivo(eventoActual.id)

    val ui = CalendarioUiState(
        hoy = estado.hoy,
        dia = dia,
        eventos = emptyList(),
        perfiles = perfilesUi,
        apps = appsUi,
        predeterminadoId = estado.predeterminadoId,
        activasRestrictivasIds = activasIds,
        borrador = eventoActual,
        enCursoRestrictivo = enCursoRestrictivo,
        errorHoraFin = errorHoraFin,
    )

    CalendarioContenido(
        ui = ui,
        eventosDe = { estado.eventos(it) },
        alElegirDia = { dia = it },
        alNuevo = {
            originalActivo = null
            errorHoraFin = null
            borrador = estado.nuevo(dia)
        },
        alAbrirEvento = { evento ->
            originalActivo = if (estado.esEnCursoRestrictivo(evento.id)) evento else null
            errorHoraFin = null
            borrador = evento
        },
        alCambiarBorrador = { propuesto ->
            val orig = originalActivo
            if (orig != null && estado.esEnCursoRestrictivo(propuesto.id)) {
                val (seguro, errorFin) = protegerEdicionEnCurso(orig, propuesto)
                errorHoraFin = errorFin
                borrador = if (errorFin != null) seguro.copy(fin = borrador?.fin ?: orig.fin) else seguro
            } else {
                errorHoraFin = null
                borrador = propuesto
            }
        },
        alVolver = {
            borrador = null
            originalActivo = null
            errorHoraFin = null
        },
        alGuardar = {
            val actual = borrador ?: return@CalendarioContenido
            estado.guardar(actual)
            if (actual.dias.isNotEmpty() && dia.dayOfWeek !in actual.dias) {
                actual.dias.minOrNull()?.let { dia = dia.with(it) }
            }
            borrador = null
            originalActivo = null
            errorHoraFin = null
        },
        alEliminar = {
            val actual = borrador ?: return@CalendarioContenido
            estado.eliminar(actual.id)
            borrador = null
            originalActivo = null
            errorHoraFin = null
        },
        alSeleccionarPestana = { tab ->
            borrador = null
            originalActivo = null
            errorHoraFin = null
            alSeleccionarPestana(tab)
        },
        alEditarPerfiles = alEditarPerfiles,
    )
}

@Composable
private fun CalendarioContenido(
    ui: CalendarioUiState,
    eventosDe: (LocalDate) -> List<EventoUi> = { fecha -> ui.eventos.eventosDelDia(fecha) },
    alElegirDia: (LocalDate) -> Unit,
    alNuevo: () -> Unit,
    alAbrirEvento: (EventoUi) -> Unit,
    alCambiarBorrador: (EventoUi) -> Unit,
    alVolver: () -> Unit,
    alGuardar: () -> Unit,
    alEliminar: () -> Unit,
    alSeleccionarPestana: (MainTab) -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    val evento = ui.borrador
    if (evento == null) {
        AgendaSemanal(
            hoy = ui.hoy,
            dia = ui.dia,
            perfiles = ui.perfiles,
            eventosDe = eventosDe,
            alElegirDia = alElegirDia,
            alNuevo = alNuevo,
            alAbrir = alAbrirEvento,
            alSeleccionarPestana = alSeleccionarPestana,
        )
    } else {
        BackHandler(onBack = alVolver)
        EditorBloque(
            evento = evento,
            perfiles = ui.perfiles,
            apps = ui.apps,
            predeterminadoId = ui.predeterminadoId,
            enCursoRestrictivo = ui.enCursoRestrictivo,
            errorHoraFin = ui.errorHoraFin,
            alCambiar = alCambiarBorrador,
            alVolver = alVolver,
            alGuardar = alGuardar,
            alEliminar = alEliminar,
            alEditarPerfiles = alEditarPerfiles,
        )
    }
}

private val diasCortos = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

private fun LocalDate.etiqueta(formato: String) =
    format(DateTimeFormatter.ofPattern(formato, Formatos.ES)).replaceFirstChar { it.titlecase(Formatos.ES) }

private val PerfilCalendarioUi.color: Color
    get() = when {
        predeterminado -> Palette.Text300
        icono == "luna" -> Palette.Secondary
        else -> Palette.Primary
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgendaSemanal(
    hoy: LocalDate,
    dia: LocalDate,
    perfiles: List<PerfilCalendarioUi>,
    eventosDe: (LocalDate) -> List<EventoUi>,
    alElegirDia: (LocalDate) -> Unit,
    alNuevo: () -> Unit,
    alAbrir: (EventoUi) -> Unit,
    alSeleccionarPestana: (MainTab) -> Unit,
) {
    val lunes = dia.with(DayOfWeek.MONDAY)
    val otraSemana = lunes != hoy.with(DayOfWeek.MONDAY)
    val semana = (0L..6L).associate { i ->
        val fecha = lunes.plusDays(i)
        fecha to eventosDe(fecha)
    }
    val rangoSemana = remember(lunes) {
        val domingo = lunes.plusDays(6)
        if (lunes.month == domingo.month) {
            "${lunes.dayOfMonth}–${domingo.dayOfMonth} ${lunes.etiqueta("MMMM").lowercase(Formatos.ES)}"
        } else {
            "${lunes.dayOfMonth} ${lunes.etiqueta("MMM").lowercase(Formatos.ES)} – ${domingo.dayOfMonth} ${domingo.etiqueta("MMM").lowercase(Formatos.ES)}"
        }
    }

    SisyphusTabScreen(MainTab.Calendario, alSeleccionarPestana, topBar = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SisyphusLargeTopBar("Calendario", Modifier.weight(1f), subtitle = dia.etiqueta("MMMM yyyy"))
            if (otraSemana) {
                SisyphusButton(
                    "Hoy",
                    { alElegirDia(hoy) },
                    Modifier.padding(end = 8.dp),
                    style = ButtonStyle.Outline,
                    size = ButtonSize.Small,
                )
            }
            SisyphusIconButton(
                R.drawable.ic_add, "Nuevo bloque", alNuevo,
                style = IconButtonStyle.Tonal, large = false,
            )
        }
    }) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SisyphusIconButton(
                R.drawable.ic_chevron_left, "Semana anterior",
                { alElegirDia(dia.minusWeeks(1)) },
                style = IconButtonStyle.Ghost, large = false,
            )
            Text(rangoSemana, style = SisyphusType.LabelStrong, color = Palette.Text600)
            SisyphusIconButton(
                R.drawable.ic_chevron_right, "Semana siguiente",
                { alElegirDia(dia.plusWeeks(1)) },
                style = IconButtonStyle.Ghost, large = false,
            )
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
            semana.forEach { (fecha, eventos) ->
                SisyphusCalendarDay(
                    diasCortos[fecha.dayOfWeek.value - 1], fecha.dayOfMonth.toString(),
                    Modifier.weight(1f).semantics { selected = fecha == dia },
                    selected = fecha == dia,
                    today = fecha == hoy,
                    hasEvent = eventos.isNotEmpty(),
                    onClick = { alElegirDia(fecha) },
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            perfiles.forEach { Leyenda(it.nombre, it.color) }
            Leyenda("Tiempo libre", Palette.Accent)
        }
        SisyphusSectionHeader(dia.etiqueta("EEEE d"))
        val agenda = semana.getValue(dia)
        if (agenda.isEmpty()) {
            Text("No hay eventos para este día.", style = SisyphusType.Body, color = Palette.Text600)
        }
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(Dimens.CardGap)) {
            agenda.forEach { evento ->
                TarjetaEvento(evento, perfiles.perfilPara(evento.perfilId)) { alAbrir(evento) }
            }
        }
    }
}

@Composable
private fun Leyenda(nombre: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(nombre, style = SisyphusType.Caption, color = Palette.Text600)
    }
}

@Composable
private fun TarjetaEvento(evento: EventoUi, perfil: PerfilCalendarioUi, alAbrir: () -> Unit) {
    val libre = evento.libre
    val color = if (libre) Palette.Accent else perfil.color
    val fondo = when {
        libre -> Palette.Accent50
        perfil.predeterminado -> Palette.Text50
        perfil.icono == "luna" -> Palette.Secondary50
        else -> Palette.Primary50
    }
    val detalles = buildString {
        append("${evento.inicio} – ${evento.fin} · ${evento.origen}")
        if (!libre) {
            if (evento.perfilId == null) append(" · sin perfil")
            val cantidad = evento.excepciones.size
            if (cantidad == 1) append(" · 1 excepción")
            if (cantidad > 1) append(" · $cantidad excepciones")
        }
    }
    val density = LocalDensity.current
    val (bordeLibre, radioPx) = remember(density) {
        with(density) {
            Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
            ) to 16.dp.toPx()
        }
    }

    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = alAbrir)) {
        Text(
            evento.inicio.toString(), Modifier.width(52.dp).padding(top = 12.dp),
            style = SisyphusType.Caption, color = Palette.Text600,
        )
        Row(
            Modifier.weight(1f).height(IntrinsicSize.Min).clip(SisyphusShapes.Card).background(fondo)
                .drawBehind {
                    if (libre) {
                        val mitad = bordeLibre.width / 2f
                        val radio = (radioPx - mitad).coerceAtLeast(0f)
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(mitad, mitad),
                            size = Size(size.width - bordeLibre.width, size.height - bordeLibre.width),
                            cornerRadius = CornerRadius(radio, radio),
                            style = bordeLibre,
                        )
                    }
                }.padding(12.dp),
            Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color, SisyphusShapes.Bar))
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Text(evento.titulo, style = SisyphusType.BodyStrong)
                Text(detalles, style = SisyphusType.Caption, color = Palette.Text600)
                if (libre) {
                    SisyphusChip("Tiempo libre", tone = ChipTone.Accent, emphasis = ChipEmphasis.Solid, icon = R.drawable.ic_sun)
                } else {
                    val tono = when {
                        perfil.predeterminado -> ChipTone.Neutral
                        perfil.icono == "luna" -> ChipTone.Secondary
                        else -> ChipTone.Primary
                    }
                    SisyphusChip(perfil.nombre, tone = tono, emphasis = ChipEmphasis.Outline)
                }
            }
        }
    }
}

@Preview(name = "3.1 · Calendario", widthDp = 360, heightDp = 800)
@Composable
private fun CalendarioPreview() {
    SisyphusTheme {
        CalendarioRuta(remember { ContenedorDemo() }, {}, {})
    }
}
