package cl.sisyphus.app.feature.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.GamificacionContract
import cl.sisyphus.app.core.contracts.OcurrenciasContract
import cl.sisyphus.app.core.contracts.PeriodosSinDatosContract
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.core.time.ticks
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn

/**
 * Ámbito: Francisco. Combina los contratos con un tick de 30 s del reloj confiable: la barra y el porcentaje avanzan
 * solos y, al terminar un bloque, la tarjeta cambia de estado sin reiniciar la app.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModel(
    ocurrencias: OcurrenciasContract,
    periodos: PeriodosSinDatosContract,
    configuracion: ConfiguracionContract,
    gamificacion: GamificacionContract,
    reloj: RelojConfiable,
    tick: Duration = 30.seconds,
) : ViewModel() {
    /** Fuerza una lectura con la hora actual (p. ej. al iniciar un bloque rápido, sin esperar el próximo tick). */
    private val refresco = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val estado: StateFlow<InicioUiState> = merge(reloj.ticks(tick), refresco.map { reloj.ahora() })
        .flatMapLatest { ahora ->
            combine(
                ocurrencias.activasEn(ahora),
                ocurrencias.siguienteDespuesDe(ahora),
                periodos.ultimo(),
                configuracion.observar(),
                gamificacion.estado(),
            ) { activas, siguiente, periodo, config, gam ->
                ConstructorInicio.construir(ahora, reloj.zona(), activas, siguiente, periodo, config, gam)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    fun refrescar() {
        refresco.tryEmit(Unit)
    }
}
