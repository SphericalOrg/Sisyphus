package cl.sisyphus.app.core.database.motor

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.perfiles.PerfilEntity
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.EstadoCambio
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoBloque

// Ámbito: Francisco. Tablas del motor de restricciones (BD v2, decisión P1/F1). Las reglas que Room no sabe
// declarar (CHECK, "un solo abierto", "un solo pendiente") están como triggers en ReglasIntegridad.

/** Una fila por cada vez que un bloque ocurre. `resultado`, `motivo` y `evaluado_en` los escribe Felipe (F4). */
@Entity(
    tableName = "ocurrencia_bloque",
    foreignKeys = [
        ForeignKey(EventoEntity::class, ["id"], ["evento_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(PerfilEntity::class, ["id"], ["perfil_id"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [
        Index(value = ["evento_id", "inicio"], unique = true),
        Index(value = ["inicio", "fin"]),
        Index("estado"),
        Index("perfil_id"),
    ],
)
data class OcurrenciaBloqueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "evento_id") val eventoId: Long,
    /** Copia del perfil al materializar; NULL si el perfil se borró (v2). */
    @ColumnInfo(name = "perfil_id") val perfilId: Long?,
    val inicio: Long,
    val fin: Long,
    @ColumnInfo(name = "es_uso_libre") val esUsoLibre: Boolean,
    val estado: EstadoOcurrencia = EstadoOcurrencia.PROGRAMADA,
    val resultado: ResultadoBloque = ResultadoBloque.PENDIENTE,
    val motivo: String? = null,
    @ColumnInfo(name = "evaluado_en") val evaluadoEn: Long? = null,
)

/** Cambio que relaja una regla y espera antes de aplicarse (RF-14, CU-13). */
@Entity(
    tableName = "cambio_programado",
    foreignKeys = [
        ForeignKey(PerfilEntity::class, ["id"], ["perfil_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(AplicacionEntity::class, ["id"], ["aplicacion_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["estado", "aplica_en"]), Index("perfil_id"), Index("aplicacion_id")],
)
data class CambioProgramadoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entidad: EntidadCambio,
    val operacion: OperacionCambio,
    @ColumnInfo(name = "perfil_id") val perfilId: Long? = null,
    @ColumnInfo(name = "aplicacion_id") val aplicacionId: Long? = null,
    @ColumnInfo(name = "dia_semana") val diaSemana: Int? = null,
    val campo: String,
    @ColumnInfo(name = "valor_anterior") val valorAnterior: String?,
    @ColumnInfo(name = "valor_nuevo") val valorNuevo: String?,
    @ColumnInfo(name = "solicitado_en") val solicitadoEn: Long,
    @ColumnInfo(name = "aplica_en") val aplicaEn: Long,
    val estado: EstadoCambio = EstadoCambio.PENDIENTE,
)

/** Tramo en que Sisyphus no pudo vigilar (RF-17). `fin = NULL` significa que sigue abierto. */
@Entity(tableName = "periodo_sin_datos", indices = [Index(value = ["inicio", "fin"])])
data class PeriodoSinDatosEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inicio: Long,
    val fin: Long?,
    val motivo: MotivoSinDatos,
)

/** Fila única (id = 1) con los ajustes globales (decisión D3: modo estricto global). */
@Entity(
    tableName = "configuracion",
    foreignKeys = [ForeignKey(PerfilEntity::class, ["id"], ["perfil_predeterminado_id"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("perfil_predeterminado_id")],
)
data class ConfiguracionEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "perfil_predeterminado_id") val perfilPredeterminadoId: Long,
    @ColumnInfo(name = "modo_estricto") val modoEstricto: Boolean = false,
    @ColumnInfo(name = "escala_grises") val escalaGrises: Boolean = false,
    @ColumnInfo(name = "opacidad_gris") val opacidadGris: Float = 0.6f,
    @ColumnInfo(name = "espera_friccion_seg") val esperaFriccionSeg: Int = 3,
    @ColumnInfo(name = "sesion_autorizada_min") val sesionAutorizadaMin: Int = 5,
    @ColumnInfo(name = "onboarding_completo") val onboardingCompleto: Boolean = false,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: Long = 0,
)
