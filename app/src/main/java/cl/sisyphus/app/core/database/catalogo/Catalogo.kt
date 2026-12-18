package cl.sisyphus.app.core.database.catalogo

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Ámbito: Jun (provisional). Versión mínima de la tabla `aplicacion` para que el motor y los cambios programados
// tengan a qué apuntar. La sincronización real con PackageManager (CatalogoApps) es de Jun.

@Entity(tableName = "aplicacion", indices = [Index(value = ["paquete"], unique = true)])
data class AplicacionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val paquete: String,
    val nombre: String,
    val categoria: String? = null,
    @ColumnInfo(name = "es_esencial") val esEsencial: Boolean = false,
    val restringida: Boolean = false,
    val instalada: Boolean = true,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long = 0,
)

@Dao
interface AplicacionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(app: AplicacionEntity): Long

    @Query("SELECT * FROM aplicacion WHERE id = :id")
    suspend fun porId(id: Long): AplicacionEntity?

    @Query("SELECT * FROM aplicacion WHERE paquete = :paquete")
    suspend fun porPaquete(paquete: String): AplicacionEntity?

    @Query("SELECT * FROM aplicacion WHERE instalada = 1 ORDER BY nombre")
    fun observarInstaladas(): Flow<List<AplicacionEntity>>

    @Query("UPDATE aplicacion SET restringida = :restringida, actualizado_en = :en WHERE id = :id")
    suspend fun marcarRestringida(id: Long, restringida: Boolean, en: Long)
}
