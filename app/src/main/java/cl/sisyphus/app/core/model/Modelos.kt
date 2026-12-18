package cl.sisyphus.app.core.model

import java.time.DayOfWeek
import java.time.Instant

// Modelos de dominio que cruzan los contratos entre áreas. Usan Instant (no epoch ms) para no confundir unidades.

/** Ocurrencia con lo que necesitan Inicio y el motor (título del evento y perfil: datos de Jun). */
data class OcurrenciaConDetalle(
    val id: Long,
    val eventoId: Long,
    val titulo: String,
    val perfilId: Long?,
    val perfilNombre: String?,
    val perfilIcono: String?,
    val inicio: Instant,
    val fin: Instant,
    val esUsoLibre: Boolean,
    val esInmediato: Boolean,
    val estado: EstadoOcurrencia,
    val resultado: ResultadoBloque,
    val excepciones: Int,
)

data class Ocurrencia(
    val id: Long,
    val eventoId: Long,
    val perfilId: Long?,
    val inicio: Instant,
    val fin: Instant,
    val esUsoLibre: Boolean,
    val estado: EstadoOcurrencia,
    val resultado: ResultadoBloque,
)

data class PeriodoSinDatos(
    val id: Long,
    val inicio: Instant,
    val fin: Instant?,
    val motivo: MotivoSinDatos,
)

data class Configuracion(
    val perfilPredeterminadoId: Long,
    val modoEstricto: Boolean,
    val escalaGrises: Boolean,
    val opacidadGris: Float,
    val esperaFriccionSeg: Int,
    val sesionAutorizadaMin: Int,
    val onboardingCompleto: Boolean,
)

/**
 * Cambio que alguien (Jun, Alvaro, Ajustes) quiere hacer en una regla. Los valores van como texto, igual que en
 * `cambio_programado`: minutos ("90"), niveles ("FRICCION"), booleanos ("true"). `null` = quitar.
 */
data class CambioPropuesto(
    val entidad: EntidadCambio,
    val operacion: OperacionCambio,
    val campo: String,
    val valorNuevo: String?,
    val perfilId: Long? = null,
    val aplicacionId: Long? = null,
    val diaSemana: Int? = null,
)

sealed interface ResultadoPropuesta {
    /** Era igual o más restrictivo: ya quedó aplicado. */
    data object AplicadoAhora : ResultadoPropuesta

    /** Era menos restrictivo: quedó en `cambio_programado` hasta [aplicaEn]. */
    data class Programado(val id: Long, val aplicaEn: Instant) : ResultadoPropuesta

    /** El valor nuevo es igual al actual. */
    data object SinCambios : ResultadoPropuesta
}

/** Cambio pendiente listo para mostrarse (con nombres resueltos). */
data class CambioPendiente(
    val id: Long,
    val entidad: EntidadCambio,
    val operacion: OperacionCambio,
    val campo: String,
    val valorAnterior: String?,
    val valorNuevo: String?,
    val nombreApp: String?,
    val nombrePerfil: String?,
    val diaSemana: Int?,
    val solicitadoEn: Instant,
    val aplicaEn: Instant,
)

/** Lo que verá el usuario antes de confirmar (aviso "Estás relajando tu límite…"). */
data class Previsualizacion(
    val esMenosRestrictivo: Boolean,
    val aplicaEn: Instant?,
)

// ── Datos de otras áreas que consume el motor ────────────────────────────────────────────────────────────────

/** Ámbito Jun: una ocurrencia concreta de un evento (recurrencias ya expandidas). */
data class InstanciaEvento(
    val eventoId: Long,
    val titulo: String,
    val inicio: Instant,
    val fin: Instant,
    val perfilId: Long?,
    val esUsoLibre: Boolean,
)

/** Ámbito Jun. */
data class PerfilResumen(
    val id: Long,
    val nombre: String,
    val icono: String,
    val nivelPorDefecto: NivelRestriccion,
    val appsBloqueadas: Int,
    val appsConLimite: Int,
    val appsConFriccion: Int = 0,
    val notifPorDefecto: Boolean = false,
)

/** Ámbito Jun. */
data class ReglaApp(
    val aplicacionId: Long,
    val nivel: NivelRestriccion,
    val limiteMinutos: Int?,
    val tipoFriccion: TipoFriccion?,
)

/** Ámbito Jun. */
data class AppInfo(
    val id: Long,
    val paquete: String,
    val nombre: String,
    val esEsencial: Boolean,
    val restringida: Boolean,
    val categoria: String? = null,
)

/** Ámbito Jun: fuente de calendario (Sisyphus, Google Calendar o Teléfono). */
data class CalendarioInfo(
    val id: Long,
    val origen: OrigenCalendario,
    val cuenta: String?,
    val nombre: String,
    val color: Int?,
    val sincronizar: Boolean,
)

/** Ámbito Jun: evento editable del calendario (serie semanal o evento único). */
data class EventoCalendario(
    val id: Long,
    val calendarioId: Long,
    val origenNombre: String,
    val titulo: String,
    val inicio: Instant,
    val fin: Instant,
    val zonaHoraria: String,
    val diasRecurrencia: Set<DayOfWeek> = emptySet(),
    val esInmediato: Boolean = false,
    val esUsoLibre: Boolean = false,
    val perfilId: Long? = null,
    val excepciones: Set<Long> = emptySet(),
)

/** Ámbito Alvaro: límite de hoy con su consumo (`null` = sin datos de uso). */
data class LimiteApp(
    val aplicacionId: Long,
    val nombre: String,
    val minutos: Int,
    val consumidoMin: Int?,
)

/** Ámbito Felipe. Los cuatro estados de "Conoce a Rocky". */
enum class EstadoRocky { EN_LA_BASE, SUBE, RESBALA, LLEGA_ALTO }

/** Ámbito Felipe. */
data class EstadoGamificacion(
    val rachaActual: Int,
    val rachaMaxima: Int,
    val estadoRocky: EstadoRocky,
    val titulo: String,
    val mensaje: String,
)
