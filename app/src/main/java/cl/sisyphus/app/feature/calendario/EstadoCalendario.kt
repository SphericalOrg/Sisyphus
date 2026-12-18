package cl.sisyphus.app.feature.calendario

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sisyphus.app.core.contracts.fakes.FakeCalendario
import cl.sisyphus.app.core.contracts.fakes.FakeConfiguracion
import cl.sisyphus.app.core.contracts.fakes.FakeOcurrencias
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.EventoCalendario
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.feature.reglas.perfiles.AppUi
import cl.sisyphus.app.feature.reglas.perfiles.PerfilUi
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val calendarioId: Long = 1L,
    val zonaHoraria: String = DatosFigma.ZONA.id,
    val esInmediato: Boolean = false,
) {
    // La agenda muestra la hora de inicio. Un fin anterior al inicio corresponde al día siguiente.
    val fechaFin: LocalDate get() = if (fin < inicio) fecha.plusDays(1) else fecha
}

data class PerfilCalendarioUi(
    val id: Long,
    val nombre: String,
    val icono: String,
    val predeterminado: Boolean,
    val resumen: String,
)

data class AppCalendarioUi(
    val id: Long,
    val nombre: String,
    val sigla: String,
    val categoria: String,
    val esEsencial: Boolean = false,
)

data class CalendarioUiState(
    val hoy: LocalDate,
    val dia: LocalDate,
    val eventos: List<EventoUi> = emptyList(),
    val perfiles: List<PerfilCalendarioUi> = emptyList(),
    val apps: List<AppCalendarioUi> = emptyList(),
    val predeterminadoId: Long = DatosFigma.PERFIL_GENERAL,
    val activasRestrictivasIds: Set<Long> = emptySet(),
    val borrador: EventoUi? = null,
    val enCursoRestrictivo: Boolean = false,
    val errorHoraFin: String? = null,
)

internal fun List<EventoUi>.eventosDelDia(dia: LocalDate): List<EventoUi> = mapNotNull { evento ->
    when {
        evento.dias.isEmpty() -> evento.takeIf { it.fecha == dia }
        dia.dayOfWeek in evento.dias -> evento.copy(fecha = dia)
        else -> null
    }
}.sortedBy { it.inicio }

internal fun List<PerfilCalendarioUi>.perfilPara(id: Long?): PerfilCalendarioUi =
    firstOrNull { it.id == id }
        ?: firstOrNull { it.predeterminado }
        ?: firstOrNull()
        ?: PerfilCalendarioUi(DatosFigma.PERFIL_GENERAL, "General", "escudo", true, "Tu perfil predeterminado")

internal fun PerfilResumen.aCalendarioUi(predeterminadoId: Long): PerfilCalendarioUi {
    val predeterminado = id == predeterminadoId
    val resumen = buildList {
        if (appsBloqueadas > 0) add(if (appsBloqueadas == 1) "1 app bloqueada" else "$appsBloqueadas apps bloqueadas")
        if (appsConLimite > 0) add("$appsConLimite con límite")
        if (appsConFriccion > 0) add("$appsConFriccion con fricción")
    }.joinToString(" · ").ifEmpty {
        when {
            predeterminado -> "Tu perfil predeterminado"
            nivelPorDefecto == NivelRestriccion.BLOQUEO_TOTAL -> "Todas las apps bloqueadas"
            else -> "Todas las apps permitidas"
        }
    }
    return PerfilCalendarioUi(id, nombre, icono, predeterminado, resumen)
}

internal fun AppInfo.aCalendarioUi(): AppCalendarioUi {
    val sigla = when (paquete) {
        "com.instagram.android" -> "IG"
        "com.zhiliaoapp.musically" -> "TT"
        "com.google.android.youtube" -> "YT"
        "com.twitter.android" -> "X"
        "com.whatsapp" -> "WA"
        "com.android.chrome" -> "CH"
        "com.google.android.apps.docs.editors.docs" -> "GD"
        else -> nombre.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1) }
            .ifBlank { nombre.take(2) }
            .uppercase()
    }
    return AppCalendarioUi(id, nombre, sigla, categoria ?: "Otras", esEsencial)
}

internal fun PerfilUi.aCalendarioUi(): PerfilCalendarioUi =
    PerfilCalendarioUi(id, nombre, icono, predeterminado, resumen)

internal fun AppUi.aCalendarioUi(): AppCalendarioUi =
    AppCalendarioUi(id, nombre, sigla, categoria, esEsencial = id == DatosFigma.WHATSAPP)

internal fun EventoCalendario.aUi(zonaFallback: ZoneId): EventoUi {
    val zona = runCatching { ZoneId.of(zonaHoraria) }.getOrDefault(zonaFallback)
    val inicioLocal = inicio.atZone(zona)
    val finLocal = fin.atZone(zona)
    return EventoUi(
        id = id,
        titulo = titulo,
        fecha = inicioLocal.toLocalDate(),
        inicio = inicioLocal.toLocalTime(),
        fin = finLocal.toLocalTime(),
        origen = origenNombre,
        dias = diasRecurrencia,
        perfilId = perfilId,
        libre = esUsoLibre,
        excepciones = excepciones,
        calendarioId = calendarioId,
        zonaHoraria = zona.id,
        esInmediato = esInmediato,
    )
}

internal fun EventoUi.aDominio(zonaFallback: ZoneId): EventoCalendario {
    val zona = runCatching { ZoneId.of(zonaHoraria) }.getOrDefault(zonaFallback)
    return EventoCalendario(
        id = id,
        calendarioId = calendarioId,
        origenNombre = origen,
        titulo = titulo.trim(),
        inicio = ZonedDateTime.of(fecha, inicio, zona).toInstant(),
        fin = ZonedDateTime.of(fechaFin, fin, zona).toInstant(),
        zonaHoraria = zona.id,
        diasRecurrencia = dias,
        esInmediato = esInmediato,
        esUsoLibre = libre,
        perfilId = if (libre) null else perfilId,
        excepciones = if (libre) emptySet() else excepciones,
    )
}

private fun duracionMinutos(inicio: LocalTime, fin: LocalTime): Int {
    val iniMin = inicio.hour * 60 + inicio.minute
    val finMin = fin.hour * 60 + fin.minute
    return if (fin < inicio) (24 * 60 - iniMin) + finMin else finMin - iniMin
}

internal fun esFinMasTemprano(original: EventoUi, nuevoFin: LocalTime): Boolean =
    original.inicio == nuevoFin || duracionMinutos(original.inicio, nuevoFin) < duracionMinutos(original.inicio, original.fin)

internal fun protegerEdicionEnCurso(original: EventoUi, propuesto: EventoUi): Pair<EventoUi, String?> {
    val errorFin = if (propuesto.fin != original.fin && esFinMasTemprano(original, propuesto.fin)) {
        "No puedes acortar un bloque en curso (mínimo ${original.fin})."
    } else {
        null
    }
    val finSeguro = if (errorFin != null) original.fin else propuesto.fin
    val seguro = propuesto.copy(
        inicio = original.inicio,
        fin = finSeguro,
        libre = false,
        perfilId = original.perfilId,
        excepciones = propuesto.excepciones.intersect(original.excepciones),
    )
    return seguro to errorFin
}

private data class DatosCalendario(
    val eventos: List<EventoUi>,
    val perfiles: List<PerfilCalendarioUi>,
    val apps: List<AppCalendarioUi>,
    val predeterminadoId: Long,
    val activasRestrictivasIds: Set<Long>,
)

/** Estado reactivo de la pestaña Calendario para ambos modos (`modoDemo=true` y `modoDemo=false`). */
class CalendarioViewModel(private val dependencias: Dependencias) : ViewModel() {
    private val zona: ZoneId = dependencias.reloj.zona()
    val hoy: LocalDate = dependencias.reloj.ahoraLocal().toLocalDate()

    private val _dia = MutableStateFlow(hoy)
    private val _borrador = MutableStateFlow<EventoUi?>(null)
    private val _originalActivo = MutableStateFlow<EventoUi?>(null)
    private val _errorHoraFin = MutableStateFlow<String?>(null)

    private val datos = combine(
        dependencias.calendario.observarEventos(),
        dependencias.perfiles.resumenes(),
        dependencias.catalogo.observarApps(),
        dependencias.configuracion.observar(),
        dependencias.ocurrencias.activasEn(dependencias.reloj.ahora()),
    ) { eventos, perfiles, apps, config, activas ->
        DatosCalendario(
            eventos = eventos.map { it.aUi(zona) },
            perfiles = perfiles.map { it.aCalendarioUi(config.perfilPredeterminadoId) }
                .sortedBy { it.predeterminado },
            apps = apps.map { it.aCalendarioUi() },
            predeterminadoId = config.perfilPredeterminadoId,
            activasRestrictivasIds = activas.filter { !it.esUsoLibre }.map { it.eventoId }.toSet(),
        )
    }

    val estado: StateFlow<CalendarioUiState> = combine(
        datos,
        _dia,
        _borrador,
        _errorHoraFin,
    ) { base, dia, borrador, errorFin ->
        val enCurso = borrador != null && borrador.id != 0L && borrador.id in base.activasRestrictivasIds
        CalendarioUiState(
            hoy = hoy,
            dia = dia,
            eventos = base.eventos,
            perfiles = base.perfiles,
            apps = base.apps,
            predeterminadoId = base.predeterminadoId,
            activasRestrictivasIds = base.activasRestrictivasIds,
            borrador = borrador,
            enCursoRestrictivo = enCurso,
            errorHoraFin = errorFin,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        CalendarioUiState(hoy = hoy, dia = hoy),
    )

    fun elegirDia(dia: LocalDate) {
        _dia.value = dia
    }

    fun abrirNuevo() {
        _originalActivo.value = null
        _errorHoraFin.value = null
        _borrador.value = EventoUi(
            id = 0L,
            titulo = "",
            fecha = _dia.value,
            inicio = LocalTime.of(9, 0),
            fin = LocalTime.of(10, 0),
            perfilId = estado.value.predeterminadoId,
            zonaHoraria = zona.id,
        )
    }

    fun abrirEvento(evento: EventoUi) {
        val enCurso = evento.id != 0L && evento.id in estado.value.activasRestrictivasIds
        _originalActivo.value = if (enCurso) evento else null
        _errorHoraFin.value = null
        _borrador.value = evento
    }

    fun actualizarBorrador(propuesto: EventoUi) {
        val orig = _originalActivo.value
            ?: propuesto.id.takeIf { it != 0L && it in estado.value.activasRestrictivasIds }
                ?.let { id -> estado.value.eventos.firstOrNull { it.id == id } }
                ?.also { _originalActivo.value = it }
        if (orig != null) {
            val (seguro, errorFin) = protegerEdicionEnCurso(orig, propuesto)
            _errorHoraFin.value = errorFin
            _borrador.value = if (errorFin != null) seguro.copy(fin = _borrador.value?.fin ?: orig.fin) else seguro
        } else {
            _errorHoraFin.value = null
            _borrador.value = propuesto
        }
    }

    fun cerrarEditor() {
        _borrador.value = null
        _originalActivo.value = null
        _errorHoraFin.value = null
    }

    fun guardar() {
        val actual = _borrador.value ?: return
        if (actual.titulo.isBlank() || actual.inicio == actual.fin) return
        val orig = _originalActivo.value
        val seguro = if (orig != null) protegerEdicionEnCurso(orig, actual).first else actual
        val limpio = seguro.copy(
            titulo = seguro.titulo.trim(),
            perfilId = if (seguro.libre) null else (seguro.perfilId ?: estado.value.predeterminadoId),
            excepciones = if (seguro.libre) emptySet() else seguro.excepciones,
        )
        viewModelScope.launch {
            dependencias.calendario.guardarEvento(limpio.aDominio(zona))
            if (limpio.dias.isNotEmpty() && _dia.value.dayOfWeek !in limpio.dias) {
                limpio.dias.minOrNull()?.let { _dia.value = _dia.value.with(it) }
            }
            cerrarEditor()
        }
    }

    fun eliminar() {
        val actual = _borrador.value ?: return
        if (actual.id == 0L || actual.id in estado.value.activasRestrictivasIds) return
        viewModelScope.launch {
            dependencias.calendario.eliminarEvento(actual.id)
            cerrarEditor()
        }
    }
}

/** Estado en memoria para pruebas unitarias y compatibilidad con [SisyphusNavHost]. */
class EstadoCalendario(private val contenedor: Dependencias = ContenedorDemo()) {
    private val zona: ZoneId = contenedor.reloj.zona()
    val hoy: LocalDate = contenedor.reloj.ahoraLocal().toLocalDate()

    // El editor puede abrir Perfiles y volver sin publicar el borrador.
    internal var borrador by mutableStateOf<EventoUi?>(null)
    private val agenda = mutableStateListOf<EventoUi>()
    private var siguienteId = 1L

    internal val predeterminadoId: Long =
        (contenedor.configuracion as? FakeConfiguracion)?.configuracion?.value?.perfilPredeterminadoId
            ?: DatosFigma.configuracion.perfilPredeterminadoId

    internal val activasRestrictivasIds: Set<Long>
        get() {
            val ahora = contenedor.reloj.ahora()
            val fake = contenedor.ocurrencias as? FakeOcurrencias ?: return emptySet()
            return fake.ocurrencias.value
                .filter { it.estado != EstadoOcurrencia.CANCELADA && it.inicio <= ahora && it.fin > ahora && !it.esUsoLibre }
                .map { it.eventoId }
                .toSet()
        }

    init {
        val iniciales = (contenedor.calendario as? FakeCalendario)?.agenda?.value ?: DatosFigma.agendaDemo
        iniciales.forEach { agenda.add(it.aUi(zona)) }
        siguienteId = (agenda.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    fun eventos(dia: LocalDate): List<EventoUi> = agenda.eventosDelDia(dia)

    fun nuevo(dia: LocalDate) = EventoUi(
        id = 0L,
        titulo = "",
        fecha = dia,
        inicio = LocalTime.of(9, 0),
        fin = LocalTime.of(10, 0),
        perfilId = predeterminadoId,
        zonaHoraria = zona.id,
    )

    fun esEnCursoRestrictivo(eventoId: Long): Boolean =
        eventoId != 0L && eventoId in activasRestrictivasIds

    fun guardar(evento: EventoUi) {
        if (evento.titulo.isBlank() || evento.inicio == evento.fin) return
        val indice = if (evento.id != 0L) agenda.indexOfFirst { it.id == evento.id } else -1
        val seguro = if (indice >= 0 && esEnCursoRestrictivo(evento.id)) {
            protegerEdicionEnCurso(agenda[indice], evento).first
        } else {
            evento
        }
        val limpio = seguro.copy(
            titulo = seguro.titulo.trim(),
            perfilId = if (seguro.libre) null else (seguro.perfilId ?: predeterminadoId),
            excepciones = if (seguro.libre) emptySet() else seguro.excepciones,
        )
        if (limpio.id == 0L) {
            agenda.add(limpio.copy(id = siguienteId++))
        } else if (indice >= 0) {
            agenda[indice] = limpio
        }
    }

    fun eliminar(id: Long) {
        if (esEnCursoRestrictivo(id)) return
        agenda.removeAll { it.id == id }
    }
}
