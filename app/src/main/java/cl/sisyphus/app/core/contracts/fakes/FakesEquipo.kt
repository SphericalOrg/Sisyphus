package cl.sisyphus.app.core.contracts.fakes

import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.LimiteApp
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// Fakes en memoria de los contratos que el motor necesita de Jun y Alvaro (ContratosEquipo.kt). Los usa el modo
// demo y sirven para que cada integrante pruebe sus pantallas sin Room. Cada dueño puede reemplazarlos por los suyos.

/** Ámbito: Jun. */
class FakeCalendario(inicial: List<InstanciaEvento> = emptyList()) : CalendarioContract {
    val eventos = MutableStateFlow(inicial)
    val excepciones = mutableMapOf<Long, Set<Long>>()

    override suspend fun eventosEntre(desde: Instant, hasta: Instant) =
        eventos.value.filter { it.inicio < hasta && it.fin > desde }

    override fun cambios(): Flow<Unit> = eventos.map { }

    override suspend fun crearEventoInmediato(titulo: String, inicio: Instant, fin: Instant, perfilId: Long): Long {
        val id = (eventos.value.maxOfOrNull { it.eventoId } ?: 0) + 1
        eventos.update { it + InstanciaEvento(id, titulo, inicio, fin, perfilId, esUsoLibre = false) }
        return id
    }

    override suspend fun excepcionesDe(eventoId: Long): Set<Long> = excepciones[eventoId].orEmpty()
}

/** Ámbito: Jun. [reglas] va por perfil y luego por aplicación. */
class FakePerfiles(
    inicial: List<PerfilResumen> = emptyList(),
    private val reglas: Map<Long, Map<Long, ReglaApp>> = emptyMap(),
) : PerfilesContract {
    val perfiles = MutableStateFlow(inicial)

    override fun resumenes(): Flow<List<PerfilResumen>> = perfiles

    override suspend fun perfil(id: Long) = perfiles.value.firstOrNull { it.id == id }

    override suspend fun reglasDe(perfilId: Long): Map<Long, ReglaApp> = reglas[perfilId].orEmpty()
}

/** Ámbito: Jun. */
class FakeCatalogo(val apps: List<AppInfo> = emptyList()) : CatalogoContract {
    override suspend fun app(id: Long) = apps.firstOrNull { it.id == id }

    override suspend fun appPorPaquete(paquete: String) = apps.firstOrNull { it.paquete == paquete }
}

/**
 * Ámbito: Alvaro. [minutos] va por (aplicación, día de la semana 1–7). [consumoHoy] son los minutos usados hoy por
 * aplicación (`null` = sin datos de uso). Las filas salen en el orden de los ids del catálogo.
 */
class FakeLimites(
    private val catalogo: FakeCatalogo,
    minutos: Map<Pair<Long, Int>, Int> = emptyMap(),
    private val consumoHoy: Map<Long, Int> = emptyMap(),
) : LimitesContract {
    val minutos = MutableStateFlow(minutos)

    override fun limitesDelDia(dia: Int): Flow<List<LimiteApp>> = minutos.map { m ->
        m.filterKeys { (_, d) -> d == dia }
            .mapNotNull { (clave, min) ->
                catalogo.apps.firstOrNull { it.id == clave.first }?.let { LimiteApp(it.id, it.nombre, min, consumoHoy[it.id]) }
            }
            .sortedBy { it.aplicacionId }
    }

    override suspend fun minutosLimite(aplicacionId: Long, dia: Int): Int? = minutos.value[aplicacionId to dia]

    /** `null` quita el límite de ese día. */
    fun fijar(aplicacionId: Long, dia: Int, min: Int?) = minutos.update {
        if (min == null) it - (aplicacionId to dia) else it + ((aplicacionId to dia) to min)
    }
}
