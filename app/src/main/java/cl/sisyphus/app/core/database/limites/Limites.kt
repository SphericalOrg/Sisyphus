package cl.sisyphus.app.core.database.limites

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import kotlinx.coroutines.flow.Flow

// Ámbito: Alvaro (provisional). Tabla `limite_diario` mínima para el aplicador LIMITE_DIARIO y la pantalla
// Reglas → Límites. El consumo real (registro_uso, ContadorLimites) es de Alvaro.

@Entity(
    tableName = "limite_diario",
    foreignKeys = [ForeignKey(AplicacionEntity::class, ["id"], ["aplicacion_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["aplicacion_id", "dia_semana"], unique = true)],
)
data class LimiteDiarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "aplicacion_id") val aplicacionId: Long,
    /** 1 = lunes … 7 = domingo (`java.time.DayOfWeek.value`). */
    @ColumnInfo(name = "dia_semana") val diaSemana: Int,
    /** 0 = siempre bloqueada ese día. */
    val minutos: Int,
)

data class LimiteConAppFila(
    val aplicacionId: Long,
    val nombre: String,
    val paquete: String,
    val diaSemana: Int,
    val minutos: Int,
)

@Dao
interface LimiteDiarioDao {
    @Upsert
    suspend fun guardar(limite: LimiteDiarioEntity)

    @Query("SELECT * FROM limite_diario WHERE aplicacion_id = :aplicacionId AND dia_semana = :dia")
    suspend fun limite(aplicacionId: Long, dia: Int): LimiteDiarioEntity?

    @Query("DELETE FROM limite_diario WHERE aplicacion_id = :aplicacionId AND dia_semana = :dia")
    suspend fun eliminar(aplicacionId: Long, dia: Int)

    @Query(
        """SELECT l.aplicacion_id AS aplicacionId, a.nombre, a.paquete, l.dia_semana AS diaSemana, l.minutos
           FROM limite_diario l JOIN aplicacion a ON a.id = l.aplicacion_id
           WHERE l.dia_semana = :dia ORDER BY a.nombre""",
    )
    fun observarDelDia(dia: Int): Flow<List<LimiteConAppFila>>
}
