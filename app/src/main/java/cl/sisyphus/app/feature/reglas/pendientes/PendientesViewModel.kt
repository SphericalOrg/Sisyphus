package cl.sisyphus.app.feature.reglas.pendientes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.domain.motor.DescriptorCambio
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ámbito: Francisco. Un cambio pendiente listo para la tarjeta o la lista. */
data class CambioPendienteUi(
    val id: Long,
    val titulo: String,
    /** "Se aplica el sábado 00:00". */
    val cuando: String,
    val aplicaEn: Instant,
)

data class GrupoPendientes(val cuando: String, val cambios: List<CambioPendienteUi>)

fun CambioPendiente.aUi(ahora: Instant, zona: ZoneId) =
    CambioPendienteUi(id, DescriptorCambio.titulo(this), DescriptorCambio.cuando(aplicaEn, ahora, zona), aplicaEn)

/** "Se aplica mañana" → "Se aplicará mañana" (título del diálogo del wireframe). */
fun tituloDialogo(cuando: String) = cuando.replaceFirst("Se aplica", "Se aplicará")

/**
 * Ámbito: Francisco. Lo comparten la tarjeta de Reglas → Límites, la lista completa y Ajustes. Todas leen
 * `GestorCambios.pendientes()`, así que cancelar en una se refleja en las demás sin recargar.
 */
class PendientesViewModel(
    private val gestor: GestorCambios,
    private val reloj: RelojConfiable,
) : ViewModel() {
    val pendientes: StateFlow<List<CambioPendienteUi>> = gestor.pendientes()
        .map { l -> l.map { it.aUi(reloj.ahora(), reloj.zona()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Agrupados por fecha de entrada en vigor (lista completa). */
    val grupos: StateFlow<List<GrupoPendientes>> = pendientes
        .map { l -> l.groupBy { it.cuando }.map { (cuando, cambios) -> GrupoPendientes(cuando, cambios) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cancelar(id: Long) {
        viewModelScope.launch { gestor.cancelar(id) }
    }
}
