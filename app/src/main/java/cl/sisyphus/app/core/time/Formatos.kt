package cl.sisyphus.app.core.time

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatos de fecha y duración en español de Chile, compartidos por las pantallas. */
object Formatos {
    val ES: Locale = Locale.forLanguageTag("es-CL")
    private val HORA = DateTimeFormatter.ofPattern("HH:mm")
    private val FECHA_LARGA = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ES)

    fun hora(t: Instant, zona: ZoneId): String = HORA.format(t.atZone(zona))

    /** "Jueves, 24 de septiembre". */
    fun fechaLarga(t: Instant, zona: ZoneId): String =
        FECHA_LARGA.format(t.atZone(zona)).replaceFirstChar { it.titlecase(ES) }

    /** 40 → "40 min", 120 → "2 h", 90 → "1,5 h", 75 → "1 h 15 min". */
    fun duracion(minutos: Long): String = when {
        minutos < 60 -> "$minutos min"
        minutos % 60 == 0L -> "${minutos / 60} h"
        minutos % 30 == 0L -> "${minutos / 60},5 h"
        else -> "${minutos / 60} h ${minutos % 60} min"
    }
}
