package cl.sisyphus.app.feature.calendario

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.feature.reglas.perfiles.CHROME
import cl.sisyphus.app.feature.reglas.perfiles.DOCUMENTOS
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class EventoUi(
    val id: Long,
    val titulo: String,
    val fecha: LocalDate,
    val inicio: LocalTime,
    val fin: LocalTime,
    val origen: String = "Sisyphus",
    val dias: Set<DayOfWeek> = emptySet(),
    val perfilId: Long? = null,
    val libre: Boolean = false,
    val excepciones: Set<Long> = emptySet(),
) {
    // La agenda muestra la hora de inicio. Un fin anterior al inicio corresponde al día siguiente.
    val fechaFin: LocalDate get() = if (fin < inicio) fecha.plusDays(1) else fecha
}

/** Ediciones en memoria para la semana del prototipo. Una serie tiene un solo id. */
class EstadoCalendario {
    val hoy: LocalDate = DatosFigma.INICIO.atZone(DatosFigma.ZONA).toLocalDate()
    // El editor puede abrir Perfiles y volver sin publicar el borrador.
    internal var borrador by mutableStateOf<EventoUi?>(null)
    private val agenda = mutableStateListOf<EventoUi>()
    private var siguienteId = 1L

    init {
        DatosFigma.eventos.forEach { evento ->
            val inicio = evento.inicio.atZone(DatosFigma.ZONA)
            agenda.add(EventoUi(
                evento.eventoId, evento.titulo, inicio.toLocalDate(), inicio.toLocalTime(),
                evento.fin.atZone(DatosFigma.ZONA).toLocalTime(), "Teléfono",
                perfilId = evento.perfilId, libre = evento.esUsoLibre,
                excepciones = if (evento.perfilId == DatosFigma.PERFIL_ESTUDIO) setOf(CHROME, DOCUMENTOS) else emptySet(),
            ))
        }
        siguienteId = (agenda.maxOfOrNull { it.id } ?: 0L) + 1
        guardar(EventoUi(
            0, "Clase de Cálculo II", hoy, LocalTime.of(8, 30), LocalTime.of(10, 0),
            "Google Calendar", perfilId = DatosFigma.PERFIL_ESTUDIO,
        ))
        guardar(EventoUi(
            0, "Investigar para el informe", hoy, LocalTime.of(10, 30), LocalTime.NOON,
            dias = DayOfWeek.entries.take(5).toSet(), perfilId = DatosFigma.PERFIL_ESTUDIO,
            excepciones = setOf(CHROME, DOCUMENTOS),
        ))
        guardar(EventoUi(
            0, "Almuerzo con amigos", hoy, LocalTime.of(13, 0), LocalTime.of(14, 0),
            "Google Calendar", libre = true,
        ))
        guardar(EventoUi(
            0, "Dormir", hoy, LocalTime.of(23, 0), LocalTime.of(7, 0), perfilId = DatosFigma.PERFIL_SUENO,
        ))
    }

    fun eventos(dia: LocalDate): List<EventoUi> = agenda.mapNotNull { evento ->
        when {
            evento.dias.isEmpty() -> evento.takeIf { it.fecha == dia }
            dia.dayOfWeek in evento.dias -> evento.copy(fecha = dia)
            else -> null
        }
    }.sortedBy { it.inicio }

    fun nuevo(dia: LocalDate) = EventoUi(
        0, "", dia, LocalTime.of(9, 0), LocalTime.of(10, 0),
        perfilId = DatosFigma.configuracion.perfilPredeterminadoId,
    )

    fun guardar(evento: EventoUi) {
        if (evento.titulo.isBlank() || evento.inicio == evento.fin) return
        val limpio = evento.copy(
            titulo = evento.titulo.trim(),
            perfilId = evento.perfilId.takeUnless { evento.libre },
            excepciones = if (evento.libre) emptySet() else evento.excepciones,
        )
        if (evento.id == 0L) {
            agenda.add(limpio.copy(id = siguienteId++))
        } else {
            val indice = agenda.indexOfFirst { it.id == evento.id }
            if (indice >= 0) agenda[indice] = limpio
        }
    }

    fun eliminar(id: Long) {
        agenda.removeAll { it.id == id }
    }
}
