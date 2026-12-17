package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.testutil.RelojFalso.Companion.SANTIAGO
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class DescriptorCambioTest {
    private fun c(
        entidad: EntidadCambio,
        campo: String,
        antes: String?,
        despues: String?,
        op: OperacionCambio = OperacionCambio.MODIFICAR,
        app: String? = null,
        perfil: String? = null,
        dia: Int? = null,
    ) = CambioPendiente(1, entidad, op, campo, antes, despues, app, perfil, dia, Instant.EPOCH, Instant.EPOCH)

    @Test
    fun las_cuatro_entidades() {
        assertEquals(
            "Instagram: 1 h → 1,5 h los jueves",
            DescriptorCambio.titulo(c(EntidadCambio.LIMITE_DIARIO, "minutos", "60", "90", app = "Instagram", dia = 4)),
        )
        assertEquals(
            "YouTube en Estudio: Bloqueo total → Fricción",
            DescriptorCambio.titulo(c(EntidadCambio.PERFIL_APP, "nivel", "BLOQUEO_TOTAL", "FRICCION", app = "YouTube", perfil = "Estudio")),
        )
        assertEquals(
            "Modo estricto: encendido → apagado",
            DescriptorCambio.titulo(c(EntidadCambio.CONFIGURACION, "modo_estricto", "true", "false")),
        )
        assertEquals(
            "Eliminar perfil Sueño",
            DescriptorCambio.titulo(c(EntidadCambio.PERFIL, "perfil", "Sueño", null, OperacionCambio.ELIMINAR, perfil = "Sueño")),
        )
    }

    @Test
    fun formato_de_limites() {
        assertEquals(listOf("45 min", "1 h", "1,5 h", "1 h 15 min", "sin límite", "0 h"),
            listOf("45", "60", "90", "75", null, "0").map(DescriptorCambio::limite))
    }

    @Test
    fun fecha_relativa() {
        val ahora = local(2026, 9, 24, 15, 10)
        assertEquals("Se aplica mañana", DescriptorCambio.cuando(local(2026, 9, 25, 0, 0), ahora, SANTIAGO))
        assertEquals("Se aplica el sábado 00:00", DescriptorCambio.cuando(local(2026, 9, 26, 0, 0), ahora, SANTIAGO))
        assertEquals("Se aplica hoy a las 23:00", DescriptorCambio.cuando(local(2026, 9, 24, 23, 0), ahora, SANTIAGO))
    }
}
