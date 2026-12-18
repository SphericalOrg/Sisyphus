package cl.sisyphus.app.core.contracts

import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.Ocurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.PeriodoSinDatos
import cl.sisyphus.app.core.model.Previsualizacion
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.model.ResultadoPropuesta
import java.time.Instant
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

// Ámbito: Francisco. Contratos que el motor de restricciones ofrece al resto del equipo. Nadie fuera del motor
// escribe en ocurrencia_bloque, cambio_programado, periodo_sin_datos ni configuracion: lo hacen a través de estos.

/** Ocurrencias de bloques (tabla `ocurrencia_bloque`). */
interface OcurrenciasContract {
    /** Bloques que cubren [instante], el que termina más tarde primero (F7). Lo usan Inicio y el motor. */
    fun activasEn(instante: Instant): Flow<List<OcurrenciaConDetalle>>

    /** Próximo bloque programado ("Después: …" en Inicio). */
    fun siguienteDespuesDe(instante: Instant): Flow<OcurrenciaConDetalle?>

    suspend fun porId(id: Long): OcurrenciaConDetalle?

    /** Felipe: ocurrencias terminadas que aún no se evalúan. */
    fun terminadasSinEvaluar(): Flow<List<Ocurrencia>>

    /** Felipe: único write ajeno permitido (F4). No modifica estado, inicio ni fin. */
    suspend fun registrarResultado(id: Long, resultado: ResultadoBloque, motivo: String?, evaluadoEn: Instant)
}

/** Cambios protegidos (RF-14, CU-13). Lo usan Jun (perfiles, calendario), Alvaro (límites) y Ajustes. */
interface GestorCambios {
    /** Si es igual o más restrictivo se aplica ya; si es menos restrictivo se programa (F5). */
    suspend fun proponer(cambio: CambioPropuesto): ResultadoPropuesta

    /** Para mostrar "Estás relajando tu límite…" antes de guardar. */
    suspend fun previsualizar(cambio: CambioPropuesto): Previsualizacion

    fun pendientes(): Flow<List<CambioPendiente>>

    /** Cancelar siempre se permite: deja la regla como estaba (más restrictiva). */
    suspend fun cancelar(id: Long)

    /** Aplica los pendientes vencidos. Lo llaman la alarma, la apertura de la app y el BootReceiver. */
    suspend fun aplicarVencidos(): Int
}

/**
 * Lo implementa **cada dueño** para su tabla (F3): el gestor decide *cuándo*, el dueño decide *cómo*.
 * Jun: PERFIL, PERFIL_APP. Alvaro: LIMITE_DIARIO. Francisco: CONFIGURACION.
 */
interface AplicadorCambio {
    val entidad: EntidadCambio

    /** Valor actual del dato como texto (para "1 h → 1,5 h"); `null` si no existe. */
    suspend fun valorActual(cambio: CambioPropuesto): String?

    suspend fun esMenosRestrictivo(cambio: CambioPropuesto): Boolean

    /** Debe ser atómico: si lanza una excepción, los datos del dueño quedan como estaban (CU-13 4a). */
    suspend fun aplicar(cambio: CambioPropuesto)
}

/** Períodos sin datos (RF-17). Felipe (SIN_DATOS), Alvaro (métricas) e Inicio (aviso) los leen. */
interface PeriodosSinDatosContract {
    fun entre(desde: Instant, hasta: Instant): Flow<List<PeriodoSinDatos>>

    /** Cuánto de [desde, hasta) quedó sin datos. Felipe: SIN_DATOS si supera el 20 % del bloque. */
    suspend fun coberturaDe(desde: Instant, hasta: Instant): Duration

    fun abierto(): Flow<PeriodoSinDatos?>

    /** Último período (abierto o cerrado), para el aviso "Sisyphus estuvo detenido de … a …". */
    fun ultimo(): Flow<PeriodoSinDatos?>

    /** Alvaro (RegistradorUso) informa huecos detectados en UsageEvents (F2). Se fusiona con los existentes. */
    suspend fun reportar(inicio: Instant, fin: Instant, motivo: MotivoSinDatos)
}

/** Ajustes globales (tabla `configuracion`, D3). Para cambiarlos se usa [GestorCambios]. */
interface ConfiguracionContract {
    fun observar(): Flow<Configuracion>

    suspend fun leer(): Configuracion
}

/**
 * Bloque rápido (CU-11). Lo usa la hoja de Inicio. Implementación real: `PlanificadorBloques.comoIniciador()`;
 * en modo demo, un fake en memoria. Devuelve el instante en que termina el bloque.
 */
fun interface IniciadorBloqueRapido {
    suspend fun iniciar(duracionMin: Int, perfilId: Long, nombrePerfil: String): Instant
}
