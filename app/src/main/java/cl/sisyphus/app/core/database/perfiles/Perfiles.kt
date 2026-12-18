package cl.sisyphus.app.core.database.perfiles

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.TipoFriccion
import kotlinx.coroutines.flow.Flow

// Ámbito: Jun (provisional). Tablas `perfil` y `perfil_app` en su forma v2, con lo justo para el motor, el
// Bloque rápido (lista de perfiles) y los aplicadores de cambios PERFIL / PERFIL_APP.

@Entity(tableName = "perfil", indices = [Index(value = ["nombre"], unique = true)])
data class PerfilEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    /** Clave del ícono en el design system: `estudio`, `luna`, `escudo`. */
    val icono: String,
    val color: Int,
    @ColumnInfo(name = "nivel_por_defecto") val nivelPorDefecto: NivelRestriccion,
    @ColumnInfo(name = "notif_por_defecto") val notifPorDefecto: Boolean,
    @ColumnInfo(name = "creado_en") val creadoEn: Long = 0,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long = 0,
)

@Entity(
    tableName = "perfil_app",
    foreignKeys = [
        ForeignKey(PerfilEntity::class, ["id"], ["perfil_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(AplicacionEntity::class, ["id"], ["aplicacion_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["perfil_id", "aplicacion_id"], unique = true), Index("aplicacion_id")],
)
data class PerfilAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "perfil_id") val perfilId: Long,
    @ColumnInfo(name = "aplicacion_id") val aplicacionId: Long,
    val nivel: NivelRestriccion,
    @ColumnInfo(name = "limite_minutos") val limiteMinutos: Int? = null,
    @ColumnInfo(name = "tipo_friccion") val tipoFriccion: TipoFriccion? = null,
    @ColumnInfo(name = "notificaciones_permitidas") val notificacionesPermitidas: Boolean = false,
)

/** Resumen para la hoja de Bloque rápido y la lista de Perfiles. */
data class PerfilResumenFila(
    val id: Long,
    val nombre: String,
    val icono: String,
    val nivelPorDefecto: NivelRestriccion,
    val appsBloqueadas: Int,
    val appsConLimite: Int,
    val appsConFriccion: Int,
    val notifPorDefecto: Boolean,
)

@Dao
interface PerfilDao {
    @Insert
    suspend fun insertar(perfil: PerfilEntity): Long

    @Update
    suspend fun actualizar(perfil: PerfilEntity)

    @Query("DELETE FROM perfil WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("SELECT * FROM perfil WHERE id = :id")
    suspend fun porId(id: Long): PerfilEntity?

    @Query(
        """SELECT p.id, p.nombre, p.icono, p.nivel_por_defecto AS nivelPorDefecto,
                  (SELECT COUNT(*) FROM perfil_app a WHERE a.perfil_id = p.id AND a.nivel = 'BLOQUEO_TOTAL') AS appsBloqueadas,
                  (SELECT COUNT(*) FROM perfil_app a WHERE a.perfil_id = p.id AND a.nivel = 'LIMITE_TIEMPO') AS appsConLimite,
                  (SELECT COUNT(*) FROM perfil_app a WHERE a.perfil_id = p.id AND a.nivel = 'FRICCION') AS appsConFriccion,
                  p.notif_por_defecto AS notifPorDefecto
           FROM perfil p ORDER BY p.id""",
    )
    fun observarResumen(): Flow<List<PerfilResumenFila>>

    @Upsert
    suspend fun guardarRegla(regla: PerfilAppEntity)

    @Query("SELECT * FROM perfil_app WHERE perfil_id = :perfilId AND aplicacion_id = :aplicacionId")
    suspend fun regla(perfilId: Long, aplicacionId: Long): PerfilAppEntity?

    @Query("SELECT * FROM perfil_app WHERE perfil_id = :perfilId")
    suspend fun reglasDe(perfilId: Long): List<PerfilAppEntity>

    @Query("SELECT * FROM perfil_app WHERE perfil_id = :perfilId")
    fun observarReglasDe(perfilId: Long): Flow<List<PerfilAppEntity>>

    @Query("DELETE FROM perfil_app WHERE perfil_id = :perfilId AND aplicacion_id = :aplicacionId")
    suspend fun eliminarRegla(perfilId: Long, aplicacionId: Long)
}

/** Lecturas de uso de un perfil que necesita el aplicador PERFIL ("eliminar un perfil en uso"). */
@Dao
interface UsoPerfilDao {
    @Query(
        """SELECT (SELECT COUNT(*) FROM evento WHERE perfil_id = :perfilId)
                + (SELECT COUNT(*) FROM ocurrencia_bloque WHERE perfil_id = :perfilId AND estado IN ('PROGRAMADA','EN_CURSO'))""",
    )
    suspend fun usos(perfilId: Long): Int
}
