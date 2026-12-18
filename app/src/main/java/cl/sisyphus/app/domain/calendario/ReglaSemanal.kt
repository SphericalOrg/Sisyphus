package cl.sisyphus.app.domain.calendario

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Ámbito: Jun (provisional). Expande eventos propios con `RRULE:FREQ=WEEKLY;BYDAY=MO,TU,…` (lo que ofrece el
 * wireframe "Repetir L–D"). Soporta `UNTIL=AAAAMMDD` y `COUNT` no. Los eventos importados no la necesitan:
 * `CalendarContract.Instances` ya entrega cada instancia.
 *
 * La hora local se conserva al cruzar el cambio de horario (un bloque 14:30 sigue a las 14:30 en abril y septiembre).
 */
object ReglaSemanal {
    private val DIAS = mapOf(
        "MO" to DayOfWeek.MONDAY, "TU" to DayOfWeek.TUESDAY, "WE" to DayOfWeek.WEDNESDAY, "TH" to DayOfWeek.THURSDAY,
        "FR" to DayOfWeek.FRIDAY, "SA" to DayOfWeek.SATURDAY, "SU" to DayOfWeek.SUNDAY,
    )
    private val CODIGOS = DIAS.entries.associate { (codigo, dia) -> dia to codigo }

    data class Regla(val dias: Set<DayOfWeek>, val hasta: LocalDate?)

    fun codificar(dias: Set<DayOfWeek>): String? =
        if (dias.isEmpty()) null
        else "FREQ=WEEKLY;BYDAY=" + DayOfWeek.entries.filter { it in dias }.joinToString(",") { CODIGOS.getValue(it) }

    fun diasDe(regla: String?): Set<DayOfWeek> =
        if (regla.isNullOrBlank()) emptySet() else runCatching { parsear(regla).dias }.getOrDefault(emptySet())

    fun parsear(rrule: String): Regla {
        val partes = rrule.removePrefix("RRULE:").split(';').associate {
            val (k, v) = it.split('=', limit = 2).let { p -> p[0].uppercase() to p.getOrElse(1) { "" } }
            k to v
        }
        require(partes["FREQ"] == "WEEKLY") { "Solo se soporta FREQ=WEEKLY: $rrule" }
        val dias = partes["BYDAY"]?.split(',')?.mapNotNull { DIAS[it.trim().uppercase()] }?.toSet().orEmpty()
        val hasta = partes["UNTIL"]?.take(8)?.let { LocalDate.parse("${it.take(4)}-${it.substring(4, 6)}-${it.substring(6, 8)}") }
        return Regla(dias, hasta)
    }

    fun expandir(
        rrule: String,
        inicio: Instant,
        fin: Instant,
        zona: ZoneId,
        desde: Instant,
        hasta: Instant,
    ): List<Pair<Instant, Instant>> {
        val regla = parsear(rrule)
        val primero = inicio.atZone(zona)
        val dias = regla.dias.ifEmpty { setOf(primero.dayOfWeek) }
        val duracion = Duration.between(inicio, fin)
        val resultado = mutableListOf<Pair<Instant, Instant>>()
        // Se parte un día antes de `desde` por si una instancia que empezó ayer sigue en curso.
        var dia = maxOf(primero.toLocalDate(), desde.minus(duracion).atZone(zona).toLocalDate().minusDays(1))
        val ultimo = hasta.atZone(zona).toLocalDate()
        while (!dia.isAfter(ultimo)) {
            if (regla.hasta != null && dia.isAfter(regla.hasta)) break
            if (dia.dayOfWeek in dias) {
                val i = ZonedDateTime.of(dia, primero.toLocalTime(), zona).toInstant()
                val f = i.plus(duracion)
                if (i >= inicio && i < hasta && f > desde) resultado += i to f
            }
            dia = dia.plusDays(1)
        }
        return resultado
    }
}
