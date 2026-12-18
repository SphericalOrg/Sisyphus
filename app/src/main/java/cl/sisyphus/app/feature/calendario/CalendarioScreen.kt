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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.time.Formatos
import cl.sisyphus.app.feature.reglas.perfiles.EstadoPerfiles
import cl.sisyphus.app.feature.reglas.perfiles.PerfilUi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CalendarioRuta(
    estado: EstadoCalendario,
    perfiles: EstadoPerfiles,
    alSeleccionarPestana: (MainTab) -> Unit,
    alEditarPerfiles: () -> Unit,
) {
    var dia by rememberSaveable { mutableStateOf(estado.hoy) }
    var borrador by estado::borrador
    val evento = borrador
    if (evento == null) {
        AgendaSemanal(estado, perfiles.perfiles, dia, { dia = it }, { borrador = it }, alSeleccionarPestana)
    } else {
        BackHandler { borrador = null }
        EditorBloque(
            evento, perfiles,
            alCambiar = { borrador = it },
            alVolver = { borrador = null },
            alGuardar = {
                estado.guardar(evento)
                if (dia.dayOfWeek !in evento.dias) evento.dias.minOrNull()?.let { dia = dia.with(it) }
                borrador = null
            },
            alEliminar = {
                estado.eliminar(evento.id)
                borrador = null
            },
            alEditarPerfiles = alEditarPerfiles,
        )
    }
}

private val diasCortos = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

private fun LocalDate.etiqueta(formato: String) =
    format(DateTimeFormatter.ofPattern(formato, Formatos.ES)).replaceFirstChar { it.titlecase(Formatos.ES) }

internal fun List<PerfilUi>.perfilPara(id: Long?) = firstOrNull { it.id == id } ?: first { it.predeterminado }

private val PerfilUi.color: Color
    get() = when {
        predeterminado -> Palette.Text300
        icono == "luna" -> Palette.Secondary
        else -> Palette.Primary
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgendaSemanal(
    estado: EstadoCalendario,
    perfiles: List<PerfilUi>,
    dia: LocalDate,
    alElegirDia: (LocalDate) -> Unit,
    alAbrir: (EventoUi) -> Unit,
    alSeleccionarPestana: (MainTab) -> Unit,
) {
    val lunes = dia.with(DayOfWeek.MONDAY)
    val semana = (0L..6L).associate { i ->
        val fecha = lunes.plusDays(i)
        fecha to estado.eventos(fecha)
    }
    SisyphusTabScreen(MainTab.Calendario, alSeleccionarPestana, topBar = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SisyphusLargeTopBar("Calendario", Modifier.weight(1f), subtitle = dia.etiqueta("MMMM yyyy"))
            SisyphusIconButton(
                R.drawable.ic_add, "Nuevo bloque", { alAbrir(estado.nuevo(dia)) },
                style = IconButtonStyle.Tonal, large = false,
            )
        }
    }) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(2.dp)) {
            semana.forEach { (fecha, eventos) ->
                SisyphusCalendarDay(
                    diasCortos[fecha.dayOfWeek.value - 1], fecha.dayOfMonth.toString(),
                    Modifier.weight(1f).semantics { selected = fecha == dia },
                    selected = fecha == dia,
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
private fun TarjetaEvento(evento: EventoUi, perfil: PerfilUi, alAbrir: () -> Unit) {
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
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = alAbrir)) {
        Text(
            evento.inicio.toString(), Modifier.width(52.dp).padding(top = 12.dp),
            style = SisyphusType.Caption, color = Palette.Text600,
        )
        Row(
            Modifier.weight(1f).height(IntrinsicSize.Min).clip(SisyphusShapes.Card).background(fondo)
                .drawBehind {
                    if (libre) drawRoundRect(
                        color, cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(6.dp.toPx(), 4.dp.toPx()),
                        )),
                    )
                }.padding(12.dp),
            Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color, SisyphusShapes.Bar))
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Text(evento.titulo, style = SisyphusType.BodyStrong)
                Text(detalles, style = SisyphusType.Caption, color = Palette.Text600)
                if (libre) {
                    SisyphusChip("Tiempo libre", tone = ChipTone.Accent, emphasis = ChipEmphasis.Solid, icon = R.drawable.jun_sun)
                } else {
                    val tono = when {
                        perfil.predeterminado -> ChipTone.Neutral
                        perfil.icono == "luna" -> ChipTone.Secondary
                        else -> ChipTone.Primary
                    }
                    SisyphusChip(perfil.nombre, tone = tono)
                }
            }
        }
    }
}

@Preview(name = "3.1 · Calendario", widthDp = 360, heightDp = 800)
@Composable
private fun CalendarioPreview() {
    SisyphusTheme {
        CalendarioRuta(remember { EstadoCalendario() }, remember { EstadoPerfiles() }, {}, {})
    }
}
