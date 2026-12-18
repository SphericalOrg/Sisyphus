package cl.sisyphus.app.feature.reglas.limites

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import cl.sisyphus.app.domain.uso.LimitesRepositorio
import cl.sisyphus.app.domain.motor.GestorCambiosImpl
import cl.sisyphus.app.domain.motor.ProgramadorAlarmasEnMemoria
import cl.sisyphus.app.domain.perfiles.CatalogoRepositorio
import cl.sisyphus.app.domain.perfiles.PerfilesRepositorio
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.app
import cl.sisyphus.app.testutil.bdEnMemoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowLooper

/** Integración UI → GestorCambios → Room: subir el límite abre el diálogo, bajarlo se aplica. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LimiteDiarioViewModelTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves
    private val ig = runBlocking { db.app("com.instagram.android", "Instagram") }
    private lateinit var vm: LimiteDiarioViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        runBlocking { db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = 4, minutos = 60)) }
        val gestor = GestorCambiosImpl(
            db, listOf(AplicadorLimiteDiario(db.limiteDiarioDao())), reloj, ProgramadorAlarmasEnMemoria(),
            CatalogoRepositorio(db.aplicacionDao()), PerfilesRepositorio(db.perfilDao()),
        )
        vm = LimiteDiarioViewModel(ig, CatalogoRepositorio(db.aplicacionDao()), LimitesRepositorio(db.limiteDiarioDao()), gestor, reloj)
        esperar()
    }

    @After
    fun cerrar() {
        Dispatchers.resetMain()
        db.close()
    }

    private fun esperar() {
        repeat(5) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(30)
        }
    }

    @Test
    fun subir_muestra_aviso_y_dialogo_sin_cambiar_el_limite() {
        assertEquals("Instagram" to 60, vm.estado.value.nombreApp to vm.estado.value.minutos)
        vm.cambiar(30)
        esperar()
        assertEquals(
            "Estás relajando tu límite. Subirlo de 1 h a 1,5 h se aplica el sábado 00:00.",
            vm.estado.value.aviso,
        )
        vm.guardar()
        esperar()
        assertEquals("Instagram: 1 h → 1,5 h los jueves", vm.estado.value.programado?.titulo)
        assertEquals(60, runBlocking { db.limiteDiarioDao().limite(ig, 4)!!.minutos })
    }

    @Test
    fun bajar_se_aplica_al_instante_sin_dialogo() {
        vm.cambiar(-15)
        esperar()
        assertNull(vm.estado.value.aviso)
        vm.guardar()
        esperar()
        assertNull(vm.estado.value.programado)
        assertEquals(45, runBlocking { db.limiteDiarioDao().limite(ig, 4)!!.minutos })
        assertNotNull(vm.estado.value.minutosPorDia[4])
    }
}
