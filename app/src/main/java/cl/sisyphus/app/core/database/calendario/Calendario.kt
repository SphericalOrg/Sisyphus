package cl.sisyphus.app.core.database.calendario

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.perfiles.PerfilEntity
import cl.sisyphus.app.core.model.OrigenCalendario
import kotlinx.coroutines.flow.Flow

// Ámbito: Jun (provisional). `calendario`, `evento` y `excepcion_evento` v2. La importación desde el Calendar
// Provider queda para Jun; aquí solo se usan eventos propios (calendario SISYPHUS) y el Bloque rápido.

@Entity(tableName = "calendario", indices = [Index(value = ["provider_calendar_id"], unique = true)])
data class CalendarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val origen: OrigenCalendario,
    @ColumnInfo(name = "provider_calendar_id") val providerCalendarId: Long? = null,
    val cuenta: String? = null,
    val nombre: String,
    val color: Int? = null,
    val sincronizar: Boolean = true,
    @ColumnInfo(name = "ultima_sincronizacion") val ultimaSincronizacion: Long? = null,
)

@Entity(
    tableName = "evento",
    foreignKeys = [
        ForeignKey(CalendarioEntity::class, ["id"], ["calendario_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PerfilEntity::class, ["id"], ["perfil_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index(value = ["calendario_id", "provider_event_id"], unique = true), Index("perfil_id")],
)
data class EventoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "calendario_id") val calendarioId: Long,
    @ColumnInfo(name = "provider_event_id") val providerEventId: Long? = null,
    val titulo: String,
    val inicio: Long,
    val fin: Long,
    @ColumnInfo(name = "zona_horaria") val zonaHoraria: String,
    /** Solo se soporta `FREQ=WEEKLY;BYDAY=MO,TU,...` (lo que permite el wireframe "Repetir L–D"). */
    @ColumnInfo(name = "regla_recurrencia") val reglaRecurrencia: String? = null,
    @ColumnInfo(name = "es_inmediato") val esInmediato: Boolean = false,
    @ColumnInfo(name = "es_uso_libre") val esUsoLibre: Boolean = false,
    @ColumnInfo(name = "perfil_id") val perfilId: Long? = null,
    @ColumnInfo(name = "modificado_localmente") val modificadoLocalmente: Boolean = false,
    val oculto: Boolean = false,
    @ColumnInfo(name = "sincronizado_en") val sincronizadoEn: Long? = null,
)

@Entity(
    tableName = "excepcion_evento",
    primaryKeys = ["evento_id", "aplicacion_id"],
    foreignKeys = [
        ForeignKey(EventoEntity::class, ["id"], ["evento_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(AplicacionEntity::class, ["id"], ["aplicacion_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("aplicacion_id")],
)
data class ExcepcionEventoEntity(
    @ColumnInfo(name = "evento_id") val eventoId: Long,
    @ColumnInfo(name = "aplicacion_id") val aplicacionId: Long,
    @ColumnInfo(name = "agregada_en") val agregadaEn: Long = 0,
)

@Dao
interface CalendarioDao {
    @Insert
    suspend fun insertarCalendario(calendario: CalendarioEntity): Long

    @Query("SELECT * FROM calendario ORDER BY id")
    fun observarCalendarios(): Flow<List<CalendarioEntity>>

    @Query("SELECT * FROM calendario ORDER BY id")
    suspend fun calendarios(): List<CalendarioEntity>

    @Query("UPDATE calendario SET sincronizar = :sincronizar WHERE id = :id")
    suspend fun actualizarSincronizar(id: Long, sincronizar: Boolean)

    @Query("SELECT * FROM calendario WHERE origen = :origen LIMIT 1")
    suspend fun calendarioPorOrigen(origen: OrigenCalendario): CalendarioEntity?

    @Insert
    suspend fun insertarEvento(evento: EventoEntity): Long

    @Update
    suspend fun actualizarEvento(evento: EventoEntity)

    @Query("DELETE FROM evento WHERE id = :id")
    suspend fun eliminarEvento(id: Long)

    @Query("SELECT * FROM evento WHERE id = :id")
    suspend fun eventoPorId(id: Long): EventoEntity?

    /** Eventos que pueden generar ocurrencias: visibles, de calendarios sincronizados. */
    @Query(
        """SELECT e.* FROM evento e JOIN calendario c ON c.id = e.calendario_id
           WHERE e.oculto = 0 AND c.sincronizar = 1""",
    )
    suspend fun eventosVigentes(): List<EventoEntity>

    @Query(
        """SELECT e.* FROM evento e JOIN calendario c ON c.id = e.calendario_id
           WHERE e.oculto = 0 AND c.sincronizar = 1 ORDER BY e.inicio""",
    )
    fun observarEventosVigentes(): Flow<List<EventoEntity>>

    /** Se emite cada vez que cambia algo del calendario (sirve como aviso para rematerializar). */
    @Query("SELECT COUNT(*) FROM evento")
    fun observarCambios(): Flow<Int>

    @Insert
    suspend fun agregarExcepcion(excepcion: ExcepcionEventoEntity)

    @Query("DELETE FROM excepcion_evento WHERE evento_id = :eventoId")
    suspend fun eliminarExcepciones(eventoId: Long)

    @Query("SELECT aplicacion_id FROM excepcion_evento WHERE evento_id = :eventoId")
    suspend fun excepcionesDe(eventoId: Long): List<Long>

    @Query("SELECT * FROM excepcion_evento")
    fun observarExcepciones(): Flow<List<ExcepcionEventoEntity>>
}
