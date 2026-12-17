package cl.sisyphus.app.domain.motor

import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.contracts.AplicadorCambio
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.core.database.perfiles.PerfilAppEntity
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import cl.sisyphus.app.domain.perfiles.AplicadorPerfil
import cl.sisyphus.app.domain.perfiles.AplicadorPerfilApp
import cl.sisyphus.app.domain.perfiles.CatalogoRepositorio
import cl.sisyphus.app.domain.perfiles.PerfilesRepositorio
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.PERFIL_SUENO
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import cl.sisyphus.app.testutil.app
import cl.sisyphus.app.testutil.bdEnMemoria
import cl.sisyphus.app.testutil.evento
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GestorCambiosTest {
    private val db = bdEnMemoria()
    private val reloj = RelojFalso() // jueves 24-09-2026 15:10
    private val alarmas = ProgramadorAlarmasEnMemoria()
    private val aplicadores = mutableListOf(
        AplicadorLimiteDiario(db.limiteDiarioDao()),
        AplicadorPerfilApp(db.perfilDao()),
        AplicadorPerfil(db.perfilDao(), db.usoPerfilDao()),
        AplicadorConfiguracion(db.configuracionDao(), db.perfilDao(), reloj),
    )

    private fun gestor(lista: List<AplicadorCambio> = aplicadores) = GestorCambiosImpl(
        db, lista, reloj, alarmas, CatalogoRepositorio(db.aplicacionDao()), PerfilesRepositorio(db.perfilDao()),
    )

    private val ig: Long = runBlocking { db.app("com.instagram.android", "Instagram") }
    private val jueves = 4

    @After
    fun cerrar() = db.close()

    private fun limite(min: String?) =
        CambioPropuesto(EntidadCambio.LIMITE_DIARIO, OperacionCambio.MODIFICAR, "minutos", min, aplicacionId = ig, diaSemana = jueves)

    private fun nivel(n: NivelRestriccion, perfil: Long = PERFIL_ESTUDIO) =
        CambioPropuesto(EntidadCambio.PERFIL_APP, OperacionCambio.MODIFICAR, "nivel", n.name, perfilId = perfil, aplicacionId = ig)

    private fun estricto(on: Boolean) =
        CambioPropuesto(EntidadCambio.CONFIGURACION, OperacionCambio.MODIFICAR, "modo_estricto", on.toString())

    private suspend fun limiteActual() = db.limiteDiarioDao().limite(ig, jueves)?.minutos

    @Test
    fun politica_espera_00_00_con_minimo_de_12_horas() {
        val p = PoliticaEspera()
        // 15:10 del jueves: el viernes 00:00 está a 8 h 50 min, así que pasa al sábado 00:00.
        assertEquals(local(2026, 9, 26, 0, 0), p.aplicaEn(local(2026, 9, 24, 15, 10), RelojFalso.SANTIAGO))
        // 09:00: el viernes 00:00 está a 15 h.
        assertEquals(local(2026, 9, 25, 0, 0), p.aplicaEn(local(2026, 9, 24, 9, 0), RelojFalso.SANTIAGO))
        // Sin mínimo es siempre la medianoche siguiente (lo que dice el wireframe).
        assertEquals(local(2026, 9, 25, 0, 0), PoliticaEspera(Duration.ZERO).aplicaEn(local(2026, 9, 24, 23, 59), RelojFalso.SANTIAGO))
    }

    // ── Tabla "menos restrictivo" (plan personal §3.2): cada fila se programa y su inversa se aplica ya ──────────

    @Test
    fun subir_un_limite_se_programa_y_bajarlo_se_aplica_ya() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val g = gestor()
        assertTrue(g.proponer(limite("90")) is ResultadoPropuesta.Programado)
        assertEquals(60, limiteActual())
        assertEquals(ResultadoPropuesta.AplicadoAhora, g.proponer(limite("45")))
        assertEquals(45, limiteActual())
    }

    @Test
    fun quitar_un_limite_se_programa_y_crearlo_se_aplica_ya() = runTest {
        val g = gestor()
        assertEquals(ResultadoPropuesta.AplicadoAhora, g.proponer(limite("30")))
        assertTrue(g.proponer(limite(null)) is ResultadoPropuesta.Programado)
        assertEquals(30, limiteActual())
    }

    @Test
    fun bajar_el_nivel_de_una_app_se_programa_y_subirlo_se_aplica_ya() = runTest {
        db.perfilDao().guardarRegla(PerfilAppEntity(perfilId = PERFIL_ESTUDIO, aplicacionId = ig, nivel = NivelRestriccion.BLOQUEO_TOTAL))
        val g = gestor()
        assertTrue(g.proponer(nivel(NivelRestriccion.FRICCION)) is ResultadoPropuesta.Programado)
        assertEquals(ResultadoPropuesta.SinCambios, g.proponer(nivel(NivelRestriccion.BLOQUEO_TOTAL)))

        db.perfilDao().guardarRegla(db.perfilDao().regla(PERFIL_ESTUDIO, ig)!!.copy(nivel = NivelRestriccion.FRICCION))
        assertEquals(ResultadoPropuesta.AplicadoAhora, g.proponer(nivel(NivelRestriccion.BLOQUEO_TOTAL)))
    }

    @Test
    fun apagar_el_modo_estricto_se_programa_y_encenderlo_se_aplica_ya() = runTest {
        val g = gestor()
        assertEquals(ResultadoPropuesta.AplicadoAhora, g.proponer(estricto(true)))
        assertTrue(db.configuracionDao().leer().modoEstricto)
        assertTrue(g.proponer(estricto(false)) is ResultadoPropuesta.Programado)
        assertTrue(db.configuracionDao().leer().modoEstricto)
    }

    @Test
    fun eliminar_un_perfil_en_uso_se_programa_y_uno_sin_uso_se_elimina_ya() = runTest {
        val g = gestor()
        db.evento("Dormir", local(2026, 9, 24, 23, 0).toEpochMilli(), local(2026, 9, 25, 7, 0).toEpochMilli(), PERFIL_SUENO)
        val eliminar = { p: Long -> CambioPropuesto(EntidadCambio.PERFIL, OperacionCambio.ELIMINAR, "perfil", null, perfilId = p) }
        assertTrue(g.proponer(eliminar(PERFIL_SUENO)) is ResultadoPropuesta.Programado)
        assertEquals(ResultadoPropuesta.AplicadoAhora, g.proponer(eliminar(PERFIL_ESTUDIO)))
        assertEquals(null, db.perfilDao().porId(PERFIL_ESTUDIO))
    }

    // ── Comportamiento del gestor ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun proponer_dos_veces_el_mismo_dato_deja_un_solo_pendiente() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val g = gestor()
        g.proponer(limite("90"))
        g.proponer(limite("120"))
        assertEquals(listOf("120"), g.pendientes().first().map { it.valorNuevo })
    }

    @Test
    fun algo_mas_restrictivo_anula_el_pendiente_del_mismo_dato() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val g = gestor()
        g.proponer(limite("90"))
        g.proponer(limite("30"))
        assertEquals(0, g.pendientes().first().size)
        reloj.avanzar(Duration.ofDays(3))
        g.aplicarVencidos()
        assertEquals(30, limiteActual())
    }

    @Test
    fun se_aplica_al_vencer_segun_el_reloj_confiable_y_no_antes() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val g = gestor()
        val p = g.proponer(limite("90")) as ResultadoPropuesta.Programado
        assertEquals(local(2026, 9, 26, 0, 0), p.aplicaEn)
        assertEquals(p.aplicaEn, alarmas.cambios)

        // Cambiar la hora del teléfono no mueve el RelojConfiable: hasta que no pase el tiempo real no se aplica.
        reloj.avanzar(Duration.ofHours(32))
        assertEquals(0, g.aplicarVencidos())
        assertEquals(60, limiteActual())

        reloj.avanzar(Duration.ofHours(1))
        assertEquals(1, g.aplicarVencidos())
        assertEquals(90, limiteActual())
        assertEquals(0, g.pendientes().first().size)
        assertEquals(null, alarmas.cambios)
    }

    @Test
    fun si_el_aplicador_falla_el_cambio_sigue_pendiente_y_los_datos_intactos() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val real = AplicadorLimiteDiario(db.limiteDiarioDao())
        val quebrado = object : AplicadorCambio by real {
            override suspend fun aplicar(cambio: CambioPropuesto) {
                db.limiteDiarioDao().guardar(db.limiteDiarioDao().limite(ig, jueves)!!.copy(minutos = 999))
                error("falla a mitad de camino")
            }
        }
        val g = gestor(listOf(quebrado))
        g.proponer(limite("90"))
        reloj.avanzar(Duration.ofDays(3))

        assertEquals(0, g.aplicarVencidos())
        assertEquals(60, limiteActual()) // la transacción revirtió el 999
        assertEquals(1, g.pendientes().first().size)
        assertEquals(reloj.ahora().plus(GestorCambiosImpl.REINTENTO), alarmas.cambios)
    }

    @Test
    fun cancelar_deja_la_regla_como_estaba() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        val g = gestor()
        val p = g.proponer(limite("90")) as ResultadoPropuesta.Programado
        g.cancelar(p.id)
        reloj.avanzar(Duration.ofDays(3))
        g.aplicarVencidos()
        assertEquals(60, limiteActual())
    }

    @Test
    fun pendientes_traen_nombres_y_valor_anterior() = runTest {
        db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = jueves, minutos = 60))
        gestor().proponer(limite("90"))
        val c = gestor().pendientes().first().single()
        assertEquals("Instagram: 1 h → 1,5 h los jueves", DescriptorCambio.titulo(c))
    }
}
