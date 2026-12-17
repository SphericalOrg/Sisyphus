package cl.sisyphus.app.core.time

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelojConfiableImplTest {
    private class FuenteFalsa(
        var pared: Long = 1_000_000_000L,
        var transcurrido: Long = 5_000L,
        var arranques: Int = 1,
        var automatica: Boolean = true,
    ) : FuenteTiempo {
        override fun paredMs() = pared
        override fun transcurridoMs() = transcurrido
        override fun conteoArranques() = arranques
        override fun horaAutomatica() = automatica
        override fun zona(): ZoneId = ZoneId.of("America/Santiago")
    }

    private class AlmacenMemoria(var ancla: Ancla? = null) : AlmacenAncla {
        override fun leer() = ancla
        override fun guardar(ancla: Ancla) {
            this.ancla = ancla
        }
    }

    private val hora = 3_600_000L

    @Test
    fun adelantar_la_hora_de_pared_no_adelanta_el_reloj() {
        val fuente = FuenteFalsa()
        val reloj = RelojConfiableImpl(fuente, AlmacenMemoria())
        val inicio = reloj.ahora()

        fuente.pared += 5 * hora // el usuario adelanta 5 h
        fuente.transcurrido += 60_000 // pasa 1 minuto real

        assertEquals(inicio.plusSeconds(60), reloj.ahora())
    }

    @Test
    fun atrasar_la_hora_de_pared_tampoco_lo_mueve() {
        val fuente = FuenteFalsa()
        val reloj = RelojConfiableImpl(fuente, AlmacenMemoria())
        val inicio = reloj.ahora()
        fuente.pared -= 2 * hora
        assertEquals(inicio, reloj.ahora())
    }

    @Test
    fun el_ancla_sobrevive_a_reiniciar_el_proceso_en_el_mismo_arranque() {
        val fuente = FuenteFalsa()
        val almacen = AlmacenMemoria()
        val inicio = RelojConfiableImpl(fuente, almacen).ahora()
        fuente.pared += 3 * hora
        fuente.transcurrido += 1_000

        val otroProceso = RelojConfiableImpl(fuente, almacen)
        assertEquals(inicio.plusSeconds(1), otroProceso.ahora())
    }

    @Test
    fun tras_reiniciar_con_hora_automatica_usa_la_hora_de_pared() {
        val fuente = FuenteFalsa()
        val almacen = AlmacenMemoria()
        RelojConfiableImpl(fuente, almacen).ahora()

        fuente.arranques = 2
        fuente.transcurrido = 10
        fuente.pared += 8 * hora // estuvo apagado 8 h
        val reloj = RelojConfiableImpl(fuente, almacen)

        assertEquals(Instant.ofEpochMilli(fuente.pared), reloj.ahora())
        assertTrue(reloj.esConfiable())
    }

    @Test
    fun tras_reiniciar_con_hora_manual_nunca_retrocede_de_la_ultima_hora_conocida() {
        val fuente = FuenteFalsa(automatica = false)
        val almacen = AlmacenMemoria()
        val antes = RelojConfiableImpl(fuente, almacen).ahora()

        fuente.arranques = 2
        fuente.transcurrido = 10
        fuente.pared -= 24 * hora // la atrasa un día
        val reloj = RelojConfiableImpl(fuente, almacen)

        assertEquals(antes, reloj.ahora())
        assertFalse(reloj.esConfiable())
    }

    @Test
    fun reanclar_solo_con_hora_automatica() {
        val fuente = FuenteFalsa(automatica = false)
        val reloj = RelojConfiableImpl(fuente, AlmacenMemoria())
        val inicio = reloj.ahora()
        fuente.pared += hora
        assertFalse(reloj.reanclar())
        assertEquals(inicio, reloj.ahora())

        fuente.automatica = true
        assertTrue(reloj.reanclar())
        assertEquals(Instant.ofEpochMilli(fuente.pared), reloj.ahora())
    }
}
