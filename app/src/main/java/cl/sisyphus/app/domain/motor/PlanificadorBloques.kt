package cl.sisyphus.app.domain.motor

import androidx.room.withTransaction
import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.IniciadorBloqueRapido
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.database.motor.OcurrenciaBloqueEntity
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.EstadoOcurrencia.CANCELADA
import cl.sisyphus.app.core.model.EstadoOcurrencia.EN_CURSO
import cl.sisyphus.app.core.model.EstadoOcurrencia.PROGRAMADA
import cl.sisyphus.app.core.model.EstadoOcurrencia.TERMINADA
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.toJavaDuration

/** Transiciones válidas de `ocurrencia_bloque.estado` (plan personal §3.1 + decisión P10). */
object TransicionesOcurrencia {
    private val validas = mapOf(
        PROGRAMADA to setOf(EN_CURSO, CANCELADA, TERMINADA), // → TERMINADA solo si el bloque pasó sin que la app corriera
        EN_CURSO to setOf(TERMINADA),
        TERMINADA to emptySet(),
        CANCELADA to emptySet(),
    )

    fun esValida(desde: EstadoOcurrencia, hacia: EstadoOcurrencia) = hacia in validas.getValue(desde)
}

class TransicionInvalida(id: Long, desde: EstadoOcurrencia, hacia: EstadoOcurrencia) :
    IllegalStateException("Ocurrencia $id: transición $desde → $hacia no permitida")

/**
 * Ámbito: Francisco. Crea y mueve las filas de `ocurrencia_bloque` (plan general §5.2).
 *
 * - [materializar]: ventana de 48 h a partir del calendario de Jun; no duplica (`UNIQUE (evento_id, inicio)`).
 * - [sincronizarEstados]: respaldo de las alarmas; se llama al abrir la app, al reiniciar y cada vez que llega una
 *   alarma, y deja cada ocurrencia en el estado que le corresponde según el reloj confiable.
 */
class PlanificadorBloques(
    private val db: SisyphusDatabase,
    private val calendario: CalendarioContract,
    private val reloj: RelojConfiable,
    private val alarmas: ProgramadorAlarmas,
    private val observador: ObservadorBloques = object : ObservadorBloques {},
    private val ventana: Duration = 48.hours,
) {
    private val dao = db.ocurrenciaDao()

    /** Margen para alarmas que llegan unos segundos antes (las exactas no siempre son al milisegundo). */
    private val TOLERANCIA_ALARMA = java.time.Duration.ofMinutes(1)

    /** Devuelve cuántas ocurrencias nuevas se crearon. */
    suspend fun materializar(): Int {
        val ahora = reloj.ahora()
        val hasta = ahora.plus(ventana.toJavaDuration())
        val instancias = calendario.eventosEntre(ahora, hasta)
        val predeterminado = db.configuracionDao().leer().perfilPredeterminadoId
        var creadas = 0
        db.withTransaction {
            val vigentes = dao.vigentes()
            val porClave = vigentes.associateBy { it.eventoId to it.inicio }
            for (i in instancias) {
                val existente = porClave[i.eventoId to i.inicio.toEpochMilli()]
                if (existente == null) {
                    val id = dao.insertarSiNoExiste(
                        OcurrenciaBloqueEntity(
                            eventoId = i.eventoId,
                            perfilId = i.perfilId ?: predeterminado, // CU-10 2a: sin perfil → predeterminado (P9)
                            inicio = i.inicio.toEpochMilli(),
                            fin = i.fin.toEpochMilli(),
                            esUsoLibre = i.esUsoLibre,
                        ),
                    )
                    if (id > 0) creadas++
                } else if (existente.fin != i.fin.toEpochMilli()) {
                    // El evento cambió de hora de término. Alargar siempre se permite; acortar un bloque en curso
                    // es menos restrictivo y se ignora en el prototipo (F6, decisión P11).
                    val alarga = i.fin.toEpochMilli() > existente.fin
                    if (existente.estado == PROGRAMADA || alarga) dao.cambiarFin(existente.id, i.fin.toEpochMilli())
                }
            }
            limpiarHuerfanas(vigentes, instancias.map { it.eventoId to it.inicio.toEpochMilli() }.toSet(), ahora, hasta)
        }
        reprogramarAlarmas()
        return creadas
    }

    /** Las PROGRAMADA de la ventana cuyo evento cambió de hora o desapareció pasan a CANCELADA (no se borran). */
    private suspend fun limpiarHuerfanas(
        vigentes: List<OcurrenciaBloqueEntity>,
        claves: Set<Pair<Long, Long>>,
        ahora: Instant,
        hasta: Instant,
    ) {
        vigentes.filter {
            it.estado == PROGRAMADA && it.inicio >= ahora.toEpochMilli() && it.inicio < hasta.toEpochMilli() &&
                (it.eventoId to it.inicio) !in claves
        }.forEach {
            dao.cambiarEstado(it.id, PROGRAMADA, CANCELADA)
            alarmas.cancelarOcurrencia(it.id)
        }
    }

    suspend fun reprogramarAlarmas() {
        for (o in dao.vigentes()) {
            if (o.estado == PROGRAMADA) alarmas.programarInicio(o.id, Instant.ofEpochMilli(o.inicio))
            alarmas.programarFin(o.id, Instant.ofEpochMilli(o.fin))
        }
    }

    /** Ajusta los estados según el reloj. Devuelve cuántas ocurrencias cambiaron. */
    suspend fun sincronizarEstados(): Int {
        val ahora = reloj.ahora().toEpochMilli()
        var cambios = 0
        for (o in dao.vigentes()) {
            val destino = when {
                o.fin <= ahora -> TERMINADA
                o.inicio <= ahora && o.estado == PROGRAMADA -> EN_CURSO
                else -> continue
            }
            transicionar(o.id, destino)
            cambios++
        }
        return cambios
    }

    /** Alarma de inicio (`BlockAlarmReceiver`). */
    suspend fun alIniciarBloque(id: Long) {
        val o = dao.porId(id) ?: return
        if (o.inicio > limiteAlarmaTemprana()) return alarmas.programarInicio(id, Instant.ofEpochMilli(o.inicio)) // P35
        if (o.estado == PROGRAMADA) transicionar(id, EN_CURSO)
    }

    /** Alarma de fin. */
    suspend fun alTerminarBloque(id: Long) {
        val o = dao.porId(id) ?: return
        // P35: una alarma que llega antes según el reloj confiable (hora cambiada a mano) no termina el bloque.
        if (o.fin > limiteAlarmaTemprana()) return alarmas.programarFin(id, Instant.ofEpochMilli(o.fin))
        if (o.estado == PROGRAMADA || o.estado == EN_CURSO) transicionar(id, TERMINADA)
    }

    private fun limiteAlarmaTemprana() = reloj.ahora().plus(TOLERANCIA_ALARMA).toEpochMilli()

    /**
     * Bloque rápido (CU-11): crea un evento inmediato en el calendario SISYPHUS (escritura en la tabla de Jun a través
     * de su contrato) y una ocurrencia que nace EN_CURSO, con alarma de fin. Devuelve la ocurrencia creada.
     */
    suspend fun iniciarBloqueRapido(duracionMin: Int, perfilId: Long, nombrePerfil: String): OcurrenciaBloqueEntity {
        require(duracionMin > 0) { "La duración debe ser mayor que cero" } // CU-11 2a
        val inicio = reloj.ahora()
        val fin = inicio.plusSeconds(duracionMin * 60L)
        val eventoId = calendario.crearEventoInmediato("$nombrePerfil ($duracionMin min)", inicio, fin, perfilId)
        val ocurrencia = OcurrenciaBloqueEntity(
            eventoId = eventoId,
            perfilId = perfilId,
            inicio = inicio.toEpochMilli(),
            fin = fin.toEpochMilli(),
            esUsoLibre = false,
            estado = EN_CURSO,
        )
        val id = dao.insertarSiNoExiste(ocurrencia)
        check(id > 0) { "No se pudo crear la ocurrencia del bloque rápido" } // CU-11 3a
        alarmas.programarFin(id, fin)
        observador.alIniciar(id)
        return ocurrencia.copy(id = id)
    }

    suspend fun transicionar(id: Long, hacia: EstadoOcurrencia) {
        val actual = requireNotNull(dao.porId(id)) { "Ocurrencia $id no existe" }
        if (!TransicionesOcurrencia.esValida(actual.estado, hacia)) throw TransicionInvalida(id, actual.estado, hacia)
        if (dao.cambiarEstado(id, actual.estado, hacia) == 0) return // otro hilo ya la movió
        when (hacia) {
            EN_CURSO -> observador.alIniciar(id)
            TERMINADA -> {
                alarmas.cancelarOcurrencia(id)
                observador.alTerminar(id)
            }
            CANCELADA -> alarmas.cancelarOcurrencia(id)
            PROGRAMADA -> Unit
        }
    }
}

/** Adapta el planificador real al contrato que usa la hoja de Bloque rápido. */
fun PlanificadorBloques.comoIniciador() = IniciadorBloqueRapido { duracionMin, perfilId, nombrePerfil ->
    Instant.ofEpochMilli(iniciarBloqueRapido(duracionMin, perfilId, nombrePerfil).fin)
}
