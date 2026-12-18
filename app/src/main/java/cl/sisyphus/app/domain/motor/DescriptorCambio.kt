package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OperacionCambio
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Ámbito: Francisco. Textos de los cambios pendientes (plan personal §4.2). Funciones puras: el mismo texto en la
 * tarjeta de Límites, en el diálogo "Se aplicará mañana" y en la lista completa.
 */
object DescriptorCambio {
    private val ES = Locale.forLanguageTag("es-CL")

    /** "Instagram: 1 h → 1,5 h los jueves". */
    fun titulo(c: CambioPendiente): String = when (c.entidad) {
        EntidadCambio.LIMITE_DIARIO -> buildString {
            append("${c.nombreApp ?: "App"}: ${limite(c.valorAnterior)} → ${limite(c.valorNuevo)}")
            c.diaSemana?.let { append(" los ${diaPlural(it)}") }
        }
        EntidadCambio.PERFIL_APP -> {
            val app = "${c.nombreApp ?: "App"} en ${c.nombrePerfil ?: "perfil"}"
            when {
                c.operacion == OperacionCambio.ELIMINAR -> "$app: quitar regla (${nivel(c.valorAnterior)})"
                c.campo == "limite_minutos" -> "$app: ${limite(c.valorAnterior)} → ${limite(c.valorNuevo)}"
                else -> "$app: ${nivel(c.valorAnterior)} → ${nivel(c.valorNuevo)}"
            }
        }
        EntidadCambio.PERFIL ->
            if (c.operacion == OperacionCambio.ELIMINAR) "Eliminar perfil ${c.nombrePerfil ?: c.valorAnterior}"
            else "Perfil ${c.nombrePerfil}: ${nivel(c.valorAnterior)} → ${nivel(c.valorNuevo)}"
        EntidadCambio.CONFIGURACION -> when (c.campo) {
            "modo_estricto" -> "Modo estricto: ${onOff(c.valorAnterior)} → ${onOff(c.valorNuevo)}"
            "escala_grises" -> "Escala de grises: ${onOff(c.valorAnterior)} → ${onOff(c.valorNuevo)}"
            "espera_friccion_seg" -> "Espera de fricción: ${c.valorAnterior} s → ${c.valorNuevo} s"
            "sesion_autorizada_min" -> "Sesión tras la fricción: ${c.valorAnterior} min → ${c.valorNuevo} min"
            else -> "Ajuste ${c.campo}: ${c.valorAnterior} → ${c.valorNuevo}"
        }
    }

    /** "Se aplica mañana", "Se aplica hoy a las 23:00", "Se aplica el sábado 00:00". */
    fun cuando(aplicaEn: Instant, ahora: Instant, zona: ZoneId): String {
        val destino = aplicaEn.atZone(zona)
        val dias = ChronoUnit.DAYS.between(ahora.atZone(zona).toLocalDate(), destino.toLocalDate())
        val hora = "%02d:%02d".format(destino.hour, destino.minute)
        return when {
            dias <= 0L -> "Se aplica hoy a las $hora"
            dias == 1L && hora == "00:00" -> "Se aplica mañana"
            dias == 1L -> "Se aplica mañana a las $hora"
            dias < 7L -> "Se aplica el ${destino.dayOfWeek.getDisplayName(TextStyle.FULL, ES)} $hora"
            else -> "Se aplica el ${destino.dayOfMonth} de ${destino.month.getDisplayName(TextStyle.FULL, ES)}"
        }
    }

    /** 45 → "45 min", 60 → "1 h", 90 → "1,5 h", 75 → "1 h 15 min", null → "sin límite", 0 → "0 h". */
    fun limite(valor: String?): String {
        val m = valor?.toIntOrNull() ?: return "sin límite"
        return when {
            m == 0 -> "0 h"
            m < 60 -> "$m min"
            m % 60 == 0 -> "${m / 60} h"
            m % 30 == 0 -> "${m / 60},5 h"
            else -> "${m / 60} h ${m % 60} min"
        }
    }

    fun nivel(valor: String?): String = when (valor?.let { runCatching { NivelRestriccion.valueOf(it) }.getOrNull() }) {
        NivelRestriccion.PERMITIDA -> "Permitida"
        NivelRestriccion.FRICCION -> "Fricción"
        NivelRestriccion.LIMITE_TIEMPO -> "Límite de tiempo"
        NivelRestriccion.BLOQUEO_TOTAL -> "Bloqueo total"
        null -> valor ?: "—"
    }

    private fun onOff(v: String?) = if (v.toBoolean()) "encendido" else "apagado"

    private fun diaPlural(d: Int) = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábados", "domingos")[d - 1]
}
