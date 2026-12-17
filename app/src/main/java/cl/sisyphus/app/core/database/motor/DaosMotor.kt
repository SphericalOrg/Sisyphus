package cl.sisyphus.app.core.database.motor

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cl.sisyphus.app.core.model.EstadoCambio
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.ResultadoBloque
import kotlinx.coroutines.flow.Flow

// Ámbito: Francisco. Únicos DAOs que escriben en las tablas del motor (regla de propiedad del Avance).

/** Ocurrencia unida al título del evento y al perfil (lectura de tablas de Jun). */
data class OcurrenciaDetalleFila(
    val id: Long,
    val eventoId: Long,
    val titulo: String,
    val perfilId: Long?,
    val perfilNombre: String?,
    val perfilIcono: String?,
    val perfilNivelPorDefecto: NivelRestriccion?,
    val inicio: Long,
    val fin: Long,
    val esUsoLibre: Boolean,
    val esInmediato: Boolean,
    val estado: EstadoOcurrencia,
    val resultado: ResultadoBloque,
    val excepciones: Int,
)

private const val SELECT_DETALLE = """
    SELECT o.id, o.evento_id AS eventoId, e.titulo, o.perfil_id AS perfilId, p.nombre AS perfilNombre,
           p.icono AS perfilIcono, p.nivel_por_defecto AS perfilNivelPorDefecto, o.inicio, o.fin,
           o.es_uso_libre AS esUsoLibre, e.es_inmediato AS esInmediato, o.estado, o.resultado,
           (SELECT COUNT(*) FROM excepcion_evento x WHERE x.evento_id = o.evento_id) AS excepciones
    FROM ocurrencia_bloque o
    JOIN evento e ON e.id = o.evento_id
    LEFT JOIN perfil p ON p.id = o.perfil_id
"""

@Dao
interface OcurrenciaDao {
    /** `INSERT OR IGNORE`: con `UNIQUE (evento_id, inicio)` rematerializar no duplica. Devuelve -1 si ya existía. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSiNoExiste(ocurrencia: OcurrenciaBloqueEntity): Long

    @Query("SELECT * FROM ocurrencia_bloque WHERE id = :id")
    suspend fun porId(id: Long): OcurrenciaBloqueEntity?

    @Query("$SELECT_DETALLE WHERE o.id = :id")
    suspend fun detallePorId(id: Long): OcurrenciaDetalleFila?

    /** Bloques que cubren el instante [t], el que termina más tarde primero (F7). */
    @Query("$SELECT_DETALLE WHERE o.estado != 'CANCELADA' AND o.inicio <= :t AND o.fin > :t ORDER BY o.fin DESC")
    fun observarActivasEn(t: Long): Flow<List<OcurrenciaDetalleFila>>

    @Query("$SELECT_DETALLE WHERE o.estado != 'CANCELADA' AND o.inicio <= :t AND o.fin > :t ORDER BY o.fin DESC")
    suspend fun activasEn(t: Long): List<OcurrenciaDetalleFila>

    @Query("$SELECT_DETALLE WHERE o.estado = 'PROGRAMADA' AND o.inicio > :t ORDER BY o.inicio LIMIT 1")
    fun observarSiguienteDespuesDe(t: Long): Flow<OcurrenciaDetalleFila?>

    @Query("SELECT * FROM ocurrencia_bloque WHERE estado = 'TERMINADA' AND evaluado_en IS NULL ORDER BY fin")
    fun observarTerminadasSinEvaluar(): Flow<List<OcurrenciaBloqueEntity>>

    @Query("SELECT * FROM ocurrencia_bloque WHERE estado IN ('PROGRAMADA', 'EN_CURSO') ORDER BY inicio")
    suspend fun vigentes(): List<OcurrenciaBloqueEntity>

    /** Cambio de estado condicionado al estado anterior; devuelve 0 si la ocurrencia no estaba en [desde]. */
    @Query("UPDATE ocurrencia_bloque SET estado = :hacia WHERE id = :id AND estado = :desde")
    suspend fun cambiarEstado(id: Long, desde: EstadoOcurrencia, hacia: EstadoOcurrencia): Int

    /** Único write permitido a Felipe (F4): no toca estado, inicio ni fin. */
    @Query("UPDATE ocurrencia_bloque SET resultado = :resultado, motivo = :motivo, evaluado_en = :evaluadoEn WHERE id = :id")
    suspend fun registrarResultado(id: Long, resultado: ResultadoBloque, motivo: String?, evaluadoEn: Long): Int

    @Query("UPDATE ocurrencia_bloque SET fin = :fin WHERE id = :id")
    suspend fun cambiarFin(id: Long, fin: Long)
}

@Dao
interface CambioProgramadoDao {
    @Insert
    suspend fun insertar(cambio: CambioProgramadoEntity): Long

    @Query("SELECT * FROM cambio_programado WHERE id = :id")
    suspend fun porId(id: Long): CambioProgramadoEntity?

    @Query("SELECT * FROM cambio_programado WHERE estado = 'PENDIENTE' ORDER BY aplica_en, id")
    fun observarPendientes(): Flow<List<CambioProgramadoEntity>>

    @Query("SELECT * FROM cambio_programado WHERE estado = 'PENDIENTE' AND aplica_en <= :t ORDER BY aplica_en, id")
    suspend fun vencidos(t: Long): List<CambioProgramadoEntity>

    @Query("SELECT MIN(aplica_en) FROM cambio_programado WHERE estado = 'PENDIENTE'")
    suspend fun proximoVencimiento(): Long?

    /** Pendiente que afecta el mismo dato (para reemplazarlo en vez de acumular). */
    @Query(
        """SELECT * FROM cambio_programado WHERE estado = 'PENDIENTE' AND entidad = :entidad AND campo = :campo
           AND IFNULL(perfil_id, -1) = IFNULL(:perfilId, -1) AND IFNULL(aplicacion_id, -1) = IFNULL(:aplicacionId, -1)
           AND IFNULL(dia_semana, -1) = IFNULL(:diaSemana, -1)""",
    )
    suspend fun pendienteDelMismoDato(
        entidad: String,
        campo: String,
        perfilId: Long?,
        aplicacionId: Long?,
        diaSemana: Int?,
    ): CambioProgramadoEntity?

    @Query("UPDATE cambio_programado SET estado = :hacia WHERE id = :id AND estado = 'PENDIENTE'")
    suspend fun cerrar(id: Long, hacia: EstadoCambio): Int
}

@Dao
interface PeriodoSinDatosDao {
    @Insert
    suspend fun insertar(periodo: PeriodoSinDatosEntity): Long

    @Update
    suspend fun actualizar(periodo: PeriodoSinDatosEntity)

    @Query("DELETE FROM periodo_sin_datos WHERE id IN (:ids)")
    suspend fun eliminar(ids: List<Long>)

    @Query("SELECT * FROM periodo_sin_datos WHERE fin IS NULL LIMIT 1")
    fun observarAbierto(): Flow<PeriodoSinDatosEntity?>

    @Query("SELECT * FROM periodo_sin_datos WHERE fin IS NULL LIMIT 1")
    suspend fun abierto(): PeriodoSinDatosEntity?

    /** Períodos que se cruzan con [desde, hasta). Un período abierto se considera que llega hasta "ahora". */
    @Query("SELECT * FROM periodo_sin_datos WHERE inicio < :hasta AND IFNULL(fin, :hasta) > :desde ORDER BY inicio")
    suspend fun entre(desde: Long, hasta: Long): List<PeriodoSinDatosEntity>

    @Query("SELECT * FROM periodo_sin_datos WHERE inicio < :hasta AND IFNULL(fin, :hasta) > :desde ORDER BY inicio")
    fun observarEntre(desde: Long, hasta: Long): Flow<List<PeriodoSinDatosEntity>>

    /** Cerrados que se tocan o solapan con [inicio, fin] (para fusionar). */
    @Query("SELECT * FROM periodo_sin_datos WHERE fin IS NOT NULL AND inicio <= :fin AND fin >= :inicio ORDER BY inicio")
    suspend fun cerradosQueTocan(inicio: Long, fin: Long): List<PeriodoSinDatosEntity>

    @Query("SELECT * FROM periodo_sin_datos ORDER BY inicio DESC LIMIT 1")
    fun observarUltimo(): Flow<PeriodoSinDatosEntity?>
}

@Dao
interface ConfiguracionDao {
    @Query("SELECT * FROM configuracion WHERE id = 1")
    fun observar(): Flow<ConfiguracionEntity>

    @Query("SELECT * FROM configuracion WHERE id = 1")
    suspend fun leer(): ConfiguracionEntity

    @Update
    suspend fun actualizar(configuracion: ConfiguracionEntity)
}
