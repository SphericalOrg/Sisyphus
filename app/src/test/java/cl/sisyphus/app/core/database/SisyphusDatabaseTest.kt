package cl.sisyphus.app.core.database

import android.database.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.core.database.motor.CambioProgramadoEntity
import cl.sisyphus.app.core.database.motor.OcurrenciaBloqueEntity
import cl.sisyphus.app.core.database.motor.PeriodoSinDatosEntity
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.EstadoCambio
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.PERFIL_GENERAL
import cl.sisyphus.app.testutil.app
import cl.sisyphus.app.testutil.bdEnMemoria
import cl.sisyphus.app.testutil.evento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SisyphusDatabaseTest {
    private val db = bdEnMemoria()

    @After
    fun cerrar() = db.close()

    private fun ocurrencia(eventoId: Long, inicio: Long, fin: Long, perfilId: Long? = PERFIL_ESTUDIO) =
        OcurrenciaBloqueEntity(eventoId = eventoId, perfilId = perfilId, inicio = inicio, fin = fin, esUsoLibre = false)

    @Test
    fun semillas_crean_perfiles_calendario_y_configuracion() = runTest {
        val perfiles = db.perfilDao().observarResumen().first()
        assertEquals(listOf("General", "Estudio", "Sueño"), perfiles.map { it.nombre })
        assertEquals(PERFIL_GENERAL, db.configuracionDao().leer().perfilPredeterminadoId)
    }

    @Test
    fun rematerializar_no_duplica_ocurrencias() = runTest {
        val e = db.evento("Estudio", 1_000, 2_000)
        assertTrue(db.ocurrenciaDao().insertarSiNoExiste(ocurrencia(e, 1_000, 2_000)) > 0)
        assertEquals(-1L, db.ocurrenciaDao().insertarSiNoExiste(ocurrencia(e, 1_000, 2_000)))
        assertEquals(1, db.ocurrenciaDao().vigentes().size)
    }

    @Test
    fun borrar_evento_borra_sus_ocurrencias_y_borrar_perfil_deja_null() = runTest {
        val e = db.evento("Estudio", 1_000, 2_000)
        val id = db.ocurrenciaDao().insertarSiNoExiste(ocurrencia(e, 1_000, 2_000))

        db.perfilDao().eliminar(PERFIL_ESTUDIO)
        assertNull(db.ocurrenciaDao().porId(id)!!.perfilId)
        assertNull(db.calendarioDao().eventoPorId(e)!!.perfilId)

        db.calendarioDao().eliminarEvento(e)
        assertNull(db.ocurrenciaDao().porId(id))
    }

    @Test
    fun check_fin_mayor_que_inicio() = runTest {
        val e = db.evento("Estudio", 1_000, 2_000)
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking { db.ocurrenciaDao().insertarSiNoExiste(ocurrencia(e, 2_000, 2_000)) }
        }
    }

    @Test
    fun registrar_resultado_no_toca_estado_ni_horario() = runTest {
        val e = db.evento("Estudio", 1_000, 2_000)
        val id = db.ocurrenciaDao().insertarSiNoExiste(ocurrencia(e, 1_000, 2_000))
        db.ocurrenciaDao().registrarResultado(id, ResultadoBloque.CUMPLIDO, null, 3_000)
        val o = db.ocurrenciaDao().porId(id)!!
        assertEquals(EstadoOcurrencia.PROGRAMADA, o.estado)
        assertEquals(1_000L to 2_000L, o.inicio to o.fin)
        assertEquals(ResultadoBloque.CUMPLIDO, o.resultado)
    }

    @Test
    fun solo_un_periodo_sin_datos_abierto() = runTest {
        db.periodoSinDatosDao().insertar(PeriodoSinDatosEntity(inicio = 1, fin = null, motivo = MotivoSinDatos.PERMISO_REVOCADO))
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking {
                db.periodoSinDatosDao().insertar(PeriodoSinDatosEntity(inicio = 5, fin = null, motivo = MotivoSinDatos.SERVICIO_DETENIDO))
            }
        }
    }

    @Test
    fun cambio_pendiente_unico_por_dato_y_cascada_al_borrar_app() = runTest {
        val ig = db.app("com.instagram.android", "Instagram")
        fun cambio() = CambioProgramadoEntity(
            entidad = EntidadCambio.LIMITE_DIARIO, operacion = OperacionCambio.MODIFICAR, aplicacionId = ig,
            diaSemana = 4, campo = "minutos", valorAnterior = "60", valorNuevo = "90", solicitadoEn = 0, aplicaEn = 10,
        )
        val id = db.cambioProgramadoDao().insertar(cambio())
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking { db.cambioProgramadoDao().insertar(cambio()) }
        }
        db.cambioProgramadoDao().cerrar(id, EstadoCambio.CANCELADO)
        db.cambioProgramadoDao().insertar(cambio()) // con el anterior cancelado sí se puede

        db.query("DELETE FROM aplicacion WHERE id = $ig", null).use { it.moveToFirst() }
        assertEquals(0, db.cambioProgramadoDao().observarPendientes().first().size)
    }

    @Test
    fun cambio_limite_diario_exige_app_y_dia() = runTest {
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking {
                db.cambioProgramadoDao().insertar(
                    CambioProgramadoEntity(
                        entidad = EntidadCambio.LIMITE_DIARIO, operacion = OperacionCambio.MODIFICAR, campo = "minutos",
                        valorAnterior = null, valorNuevo = "90", solicitadoEn = 0, aplicaEn = 10,
                    ),
                )
            }
        }
    }

    @Test
    fun limite_diario_valida_dia_y_minutos() = runTest {
        val ig = db.app("com.instagram.android", "Instagram")
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking { db.limiteDiarioDao().guardar(LimiteDiarioEntity(aplicacionId = ig, diaSemana = 8, minutos = 30)) }
        }
    }

    @Test
    fun no_se_puede_borrar_el_perfil_predeterminado() = runTest {
        assertThrows(SQLiteException::class.java) {
            kotlinx.coroutines.runBlocking { db.perfilDao().eliminar(PERFIL_GENERAL) }
        }
    }
}
