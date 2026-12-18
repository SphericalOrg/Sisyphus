package cl.sisyphus.app.feature.reglas.perfiles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.demo.DatosFigma

data class AppUi(val id: Long, val nombre: String, val sigla: String, val categoria: String)

data class RestriccionUi(val nivel: NivelRestriccion, val minutos: Int = 15)

data class PerfilUi(
    val id: Long,
    val nombre: String,
    val icono: String,
    val predeterminado: Boolean,
    val reglas: Map<Long, RestriccionUi>,
    val favoritos: Boolean,
    val appsPermitidas: Boolean,
) {
    fun restriccion(appId: Long) = reglas[appId] ?: RestriccionUi(NivelRestriccion.PERMITIDA)

    val resumen: String
        get() {
            val bloqueadas = reglas.values.count { it.nivel == NivelRestriccion.BLOQUEO_TOTAL }
            val limitadas = reglas.values.count { it.nivel == NivelRestriccion.LIMITE_TIEMPO }
            val friccion = reglas.values.count { it.nivel == NivelRestriccion.FRICCION }
            return buildList {
                if (bloqueadas > 0) add(if (bloqueadas == 1) "1 app bloqueada" else "$bloqueadas apps bloqueadas")
                if (limitadas > 0) add("$limitadas con límite")
                if (friccion > 0) add("$friccion con fricción")
            }.joinToString(" · ").ifEmpty {
                if (predeterminado) "Se usa en eventos sin perfil" else "Todas las apps permitidas"
            }
        }
}

// Los identificadores locales no se escriben en el catálogo del teléfono.
internal const val CHROME = -1L
internal const val DOCUMENTOS = -2L

class EstadoPerfiles {
    val apps = DatosFigma.apps.map { app ->
        val (sigla, categoria) = when (app.id) {
            DatosFigma.INSTAGRAM -> "IG" to "Redes sociales"
            DatosFigma.TIKTOK -> "TT" to "Redes sociales"
            DatosFigma.YOUTUBE -> "YT" to "Video"
            DatosFigma.X -> "X" to "Redes sociales"
            DatosFigma.WHATSAPP -> "WA" to "Mensajería"
            else -> app.nombre.take(2).uppercase() to "Otras"
        }
        AppUi(app.id, app.nombre, sigla, categoria)
    } + listOf(AppUi(CHROME, "Chrome", "CH", "Navegador"), AppUi(DOCUMENTOS, "Google Docs", "GD", "Documentos"))

    var perfiles by mutableStateOf(DatosFigma.perfiles.map { perfil ->
        val reglas = DatosFigma.reglas[perfil.id].orEmpty()
        PerfilUi(
            perfil.id, perfil.nombre, perfil.icono,
            predeterminado = perfil.id == DatosFigma.configuracion.perfilPredeterminadoId,
            reglas = apps.associate { app ->
                val regla = reglas[app.id]
                app.id to RestriccionUi(regla?.nivel ?: perfil.nivelPorDefecto, regla?.limiteMinutos ?: 15)
            },
            favoritos = perfil.id != DatosFigma.PERFIL_SUENO,
            appsPermitidas = perfil.id != DatosFigma.PERFIL_SUENO,
        )
    }.sortedBy { it.predeterminado })
        private set

    fun borrador(id: Long?): PerfilUi = if (id == null) {
        PerfilUi((perfiles.maxOfOrNull { it.id } ?: 0L) + 1, "", "escudo", false, emptyMap(), true, true)
    } else {
        perfiles.first { it.id == id }
    }

    fun guardar(perfil: PerfilUi) {
        val limpio = perfil.copy(nombre = perfil.nombre.trim())
        if (limpio.nombre.isBlank()) return
        perfiles = if (perfiles.any { it.id == limpio.id }) {
            perfiles.map { if (it.id == limpio.id) limpio else it }
        } else {
            perfiles + limpio
        }
    }
}
