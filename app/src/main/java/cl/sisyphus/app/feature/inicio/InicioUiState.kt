package cl.sisyphus.app.feature.inicio

import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.PeriodoSinDatos
import cl.sisyphus.app.core.time.Formatos
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Ámbito: Francisco. Todo lo que Inicio muestra, ya formateado: la vista no calcula nada. */
data class InicioUiState(
    val cargando: Boolean = true,
    val fecha: String = "",
    val gamificacion: EstadoGamificacion? = null,
    val enCurso: BloqueEnCursoUi? = null,
    /** Otros bloques activos además del mostrado (F7: "+1 bloque en paralelo"). */
    val enParalelo: Int = 0,
    val despues: String? = null,
    val modoEstricto: Boolean = false,
    val aviso: AvisoUi? = null,
)

data class BloqueEnCursoUi(
    val ocurrenciaId: Long,
    val perfilId: Long?,
    val titulo: String,
    /** "PERFIL ESTUDIO" o "BLOQUE RÁPIDO · PERFIL ESTUDIO". */
    val etiqueta: String,
    val horario: String,
    val esUsoLibre: Boolean,
    val progreso: Float,
    /** "40 min de 2 h", "Recién empieza" o "Tus apps no se restringen hasta las 17:00". */
    val textoProgreso: String,
    val porcentaje: String,
    val excepciones: Int,
)

data class AvisoUi(val titulo: String, val cuerpo: String, val grave: Boolean)

/** Estados del plan personal §4.1. */
enum class EstadoInicio { SIN_BLOQUES, SOLO_SIGUIENTE, EN_CURSO, BLOQUE_RAPIDO, TIEMPO_LIBRE }

val InicioUiState.estadoPrincipal: EstadoInicio
    get() = when {
        enCurso == null && despues == null -> EstadoInicio.SIN_BLOQUES
        enCurso == null -> EstadoInicio.SOLO_SIGUIENTE
        enCurso.esUsoLibre -> EstadoInicio.TIEMPO_LIBRE
        enCurso.etiqueta.startsWith("BLOQUE RÁPIDO") -> EstadoInicio.BLOQUE_RAPIDO
        else -> EstadoInicio.EN_CURSO
    }

/** Función pura que arma el estado. Separada del ViewModel para probar los 6 estados sin corrutinas. */
object ConstructorInicio {
    /** Un período cerrado se avisa durante 24 h (estado 6). */
    val VIGENCIA_AVISO: Duration = Duration.ofHours(24)

    fun construir(
        ahora: Instant,
        zona: ZoneId,
        activas: List<OcurrenciaConDetalle>,
        siguiente: OcurrenciaConDetalle?,
        ultimoPeriodo: PeriodoSinDatos?,
        configuracion: Configuracion,
        gamificacion: EstadoGamificacion?,
    ) = InicioUiState(
        cargando = false,
        fecha = Formatos.fechaLarga(ahora, zona),
        gamificacion = gamificacion,
        // P31: si hay un bloque rápido en curso se destaca, porque el usuario lo acaba de pedir.
        enCurso = (activas.firstOrNull { it.esInmediato } ?: activas.firstOrNull())?.let { enCurso(it, ahora, zona) },
        enParalelo = (activas.size - 1).coerceAtLeast(0),
        despues = siguiente?.let { despues(it, ahora, zona) },
        modoEstricto = configuracion.modoEstricto,
        aviso = ultimoPeriodo?.let { aviso(it, ahora, zona) },
    )

    private fun enCurso(o: OcurrenciaConDetalle, ahora: Instant, zona: ZoneId): BloqueEnCursoUi {
        val total = Duration.between(o.inicio, o.fin).toMinutes().coerceAtLeast(1)
        val pasados = Duration.between(o.inicio, ahora).toMinutes().coerceIn(0, total)
        val perfil = "PERFIL ${(o.perfilNombre ?: "predeterminado").uppercase(Formatos.ES)}"
        return BloqueEnCursoUi(
            ocurrenciaId = o.id,
            perfilId = o.perfilId,
            titulo = o.titulo,
            etiqueta = when {
                o.esUsoLibre -> "TIEMPO LIBRE"
                o.esInmediato -> "BLOQUE RÁPIDO · $perfil"
                else -> perfil
            },
            horario = "${Formatos.hora(o.inicio, zona)} – ${Formatos.hora(o.fin, zona)}",
            esUsoLibre = o.esUsoLibre,
            progreso = pasados.toFloat() / total,
            textoProgreso = when {
                o.esUsoLibre -> "Tus apps no se restringen hasta las ${Formatos.hora(o.fin, zona)}"
                pasados == 0L -> "Recién empieza"
                else -> "${Formatos.duracion(pasados)} de ${Formatos.duracion(total)}"
            },
            porcentaje = "${(pasados * 100 / total)}%",
            excepciones = o.excepciones,
        )
    }

    private fun despues(o: OcurrenciaConDetalle, ahora: Instant, zona: ZoneId): String {
        val dia = when (o.inicio.atZone(zona).toLocalDate()) {
            ahora.atZone(zona).toLocalDate() -> ""
            ahora.atZone(zona).toLocalDate().plusDays(1) -> "mañana "
            else -> "${o.inicio.atZone(zona).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Formatos.ES)} "
        }
        val perfil = o.perfilNombre?.let { " · perfil $it" }.orEmpty()
        return "Después: ${o.titulo} · $dia${Formatos.hora(o.inicio, zona)}$perfil"
    }

    private fun aviso(p: PeriodoSinDatos, ahora: Instant, zona: ZoneId): AvisoUi? {
        if (p.fin == null) {
            return when (p.motivo) {
                MotivoSinDatos.PERMISO_REVOCADO -> AvisoUi(
                    "Sisyphus no está vigilando",
                    "Está desactivado desde las ${Formatos.hora(p.inicio, zona)}. Los bloques de este tramo cuentan como incumplidos.",
                    grave = true,
                )
                else -> AvisoUi("Sisyphus está detenido", "Desde las ${Formatos.hora(p.inicio, zona)}.", grave = true)
            }
        }
        if (Duration.between(p.fin, ahora) > VIGENCIA_AVISO) return null
        val tramo = "de ${Formatos.hora(p.inicio, zona)} a ${Formatos.hora(p.fin, zona)}"
        return when (p.motivo) {
            // P34 opción B: desactivarlo es una decisión del usuario.
            MotivoSinDatos.PERMISO_REVOCADO -> AvisoUi(
                "Desactivaste Sisyphus $tramo",
                "Si coincidió con un bloque, ese bloque cuenta como incumplido.",
                grave = false,
            )
            MotivoSinDatos.DISPOSITIVO_APAGADO -> AvisoUi(
                "El teléfono estuvo apagado $tramo", "Ese tramo no cuenta como cumplido ni incumplido.", grave = false,
            )
            MotivoSinDatos.SERVICIO_DETENIDO -> AvisoUi(
                "Sisyphus estuvo detenido $tramo", "Ese tramo no cuenta como cumplido ni incumplido.", grave = false,
            )
        }
    }
}
