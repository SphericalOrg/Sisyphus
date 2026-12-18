package cl.sisyphus.app.core.contracts

import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.CalendarioInfo
import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.core.model.EventoCalendario
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.LimiteApp
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import java.time.Instant
import kotlinx.coroutines.flow.Flow

// Contratos que el motor de Francisco NECESITA de los demás (plan personal §5). En el prototipo tienen una
// implementación provisional; cada dueño debe revisarlos y reemplazarla por la suya.

/** Ámbito: Jun. */
interface CalendarioContract {
    /** Instancias de eventos visibles que se cruzan con [desde, hasta), con recurrencias expandidas. */
    suspend fun eventosEntre(desde: Instant, hasta: Instant): List<InstanciaEvento>

    /** Emite cuando cambia el calendario (para rematerializar ocurrencias). */
    fun cambios(): Flow<Unit>

    /** Bloque rápido (CU-11): crea un evento inmediato en el calendario SISYPHUS y devuelve su id. */
    suspend fun crearEventoInmediato(titulo: String, inicio: Instant, fin: Instant, perfilId: Long): Long

    /** Apps que el usuario exceptuó en ese evento (RF-06). */
    suspend fun excepcionesDe(eventoId: Long): Set<Long>

    /** Eventos visibles de calendarios sincronizados para la agenda y el editor. */
    fun observarEventos(): Flow<List<EventoCalendario>>

    /** Fuentes de calendario configuradas (CU-01). */
    fun observarCalendarios(): Flow<List<CalendarioInfo>>

    /** Crea (id == 0) o actualiza un evento y sus excepciones, devolviendo su id. */
    suspend fun guardarEvento(evento: EventoCalendario): Long

    /** Elimina un evento y sus excepciones. */
    suspend fun eliminarEvento(eventoId: Long)

    /** Activa o desactiva la sincronización de una fuente de calendario. */
    suspend fun cambiarSincronizacion(calendarioId: Long, sincronizar: Boolean)
}

/** Ámbito: Jun. */
interface PerfilesContract {
    fun resumenes(): Flow<List<PerfilResumen>>

    suspend fun perfil(id: Long): PerfilResumen?

    suspend fun reglasDe(perfilId: Long): Map<Long, ReglaApp>

    fun observarReglasDe(perfilId: Long): Flow<Map<Long, ReglaApp>>

    fun observarFavoritos(): Flow<Map<Long, Boolean>>

    suspend fun crearPerfil(
        nombre: String,
        icono: String,
        nivelPorDefecto: NivelRestriccion = NivelRestriccion.PERMITIDA,
        notifPorDefecto: Boolean = true,
        reglas: Map<Long, ReglaApp> = emptyMap(),
        favoritos: Boolean = true,
    ): Long

    suspend fun actualizarMetadatos(
        id: Long,
        nombre: String,
        icono: String,
        notifPorDefecto: Boolean,
        favoritos: Boolean,
    )
}

/** Ámbito: Jun. */
interface CatalogoContract {
    fun observarApps(): Flow<List<AppInfo>>

    suspend fun app(id: Long): AppInfo?

    suspend fun appPorPaquete(paquete: String): AppInfo?
}

/** Ámbito: Alvaro. */
interface LimitesContract {
    /** Límites del día de la semana [dia] (1 = lunes) con el consumo de hoy si se conoce. */
    fun limitesDelDia(dia: Int): Flow<List<LimiteApp>>

    suspend fun minutosLimite(aplicacionId: Long, dia: Int): Int?
}

/** Ámbito: Felipe. */
interface GamificacionContract {
    fun estado(): Flow<EstadoGamificacion>
}
