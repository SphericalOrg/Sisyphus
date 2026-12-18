package cl.sisyphus.app.core.time

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Hora que el usuario no puede adelantar cambiando el reloj del teléfono (CU-13 2a).
 *
 * Toda la lógica de Sisyphus que compara instantes (bloques, cambios programados, autorizaciones) debe pedir la hora
 * aquí y **nunca** a `System.currentTimeMillis()`.
 */
interface RelojConfiable {
    fun ahora(): Instant

    fun zona(): ZoneId

    /** `true` si la hora sale de un ancla tomada con la hora automática activada. */
    fun esConfiable(): Boolean

    fun ahoraLocal(): ZonedDateTime = ahora().atZone(zona())
}

/** Emite la hora confiable de inmediato y luego cada [periodo]. Lo usan los ViewModels para refrescar el progreso. */
fun RelojConfiable.ticks(periodo: Duration): Flow<Instant> = flow {
    while (true) {
        emit(ahora())
        delay(periodo)
    }
}
