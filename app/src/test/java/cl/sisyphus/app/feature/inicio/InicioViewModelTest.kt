package cl.sisyphus.app.feature.inicio

import app.cash.turbine.test
import cl.sisyphus.app.core.contracts.fakes.FakeConfiguracion
import cl.sisyphus.app.core.contracts.fakes.FakeOcurrencias
import cl.sisyphus.app.core.contracts.fakes.FakePeriodosSinDatos
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import java.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val reloj = RelojFalso(local(2026, 9, 24, 16, 29))
    private val estudio = OcurrenciaConDetalle(
        1, 1, "Estudio para certamen", 2, "Estudio", "estudio", local(2026, 9, 24, 14, 30), local(2026, 9, 24, 16, 30),
        false, false, EstadoOcurrencia.EN_CURSO, ResultadoBloque.PENDIENTE, 0,
    )

    @Before
    fun main() = Dispatchers.setMain(dispatcher)

    @After
    fun restaurar() = Dispatchers.resetMain()

    @Test
    fun el_bloque_avanza_y_termina_solo_sin_reiniciar() = runTest(dispatcher) {
        val vm = InicioViewModel(
            FakeOcurrencias(listOf(estudio)), FakePeriodosSinDatos(), FakeConfiguracion(), GamificacionProvisional(), reloj, 30.seconds,
        )
        vm.estado.test {
            assertEquals(true, awaitItem().cargando)
            assertEquals("1 h 59 min de 2 h", awaitItem().enCurso?.textoProgreso)

            reloj.avanzar(Duration.ofSeconds(60)) // 16:30: el bloque terminó
            advanceTimeBy(31_000)
            assertEquals(EstadoInicio.SIN_BLOQUES, awaitItem().estadoPrincipal)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refrescar_muestra_un_bloque_rapido_sin_esperar_el_tick() = runTest(dispatcher) {
        val fake = FakeOcurrencias(listOf(estudio))
        val vm = InicioViewModel(fake, FakePeriodosSinDatos(), FakeConfiguracion(), GamificacionProvisional(), reloj, 30.seconds)
        vm.estado.test {
            awaitItem() // cargando
            assertEquals(0, awaitItem().enParalelo)
            reloj.avanzar(Duration.ofSeconds(5))
            val rapido = estudio.copy(
                id = 2, titulo = "Estudio (15 min)", esInmediato = true, inicio = reloj.ahora(), fin = reloj.ahora().plusSeconds(900),
            )
            fake.ocurrencias.value = listOf(estudio, rapido)
            runCurrent() // sin avanzar el tiempo virtual
            // Con la hora del tick anterior el bloque rápido aún no "empezó": no se ve.
            assertEquals(0, vm.estado.value.enParalelo)
            vm.refrescar()
            runCurrent()
            val e = vm.estado.value
            assertEquals("Estudio (15 min)", e.enCurso?.titulo)
            assertEquals(1, e.enParalelo)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
