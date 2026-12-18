package cl.sisyphus.app.service

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.sisyphus.app.SisyphusApp
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.service.alarmas.AlarmaBloqueReceiver
import cl.sisyphus.app.service.alarmas.ProgramadorAlarmasAndroid
import cl.sisyphus.app.testutil.PERFIL_ESTUDIO
import cl.sisyphus.app.testutil.RelojFalso
import cl.sisyphus.app.testutil.evento
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowLooper

/** Piezas Android de la etapa 13 que sí se pueden probar sin teléfono. */
@RunWith(AndroidJUnit4::class)
class ServicioAndroidTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val am = context.getSystemService(AlarmManager::class.java)
    private val reloj = RelojFalso() // 15:10
    private val arranque = 1_000_000L // elapsedRealtime simulado
    private val alarmas = ProgramadorAlarmasAndroid(context, reloj) { arranque }
    private val t = reloj.ahora().plusSeconds(20 * 60) // 15:30

    /** Momento en elapsedRealtime en que debería sonar una alarma para el instante [i]. */
    private fun transcurrido(i: Instant) = arranque + (i.toEpochMilli() - reloj.ahora().toEpochMilli())

    @Before
    fun exactas() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    private fun programadas() = shadowOf(am).scheduledAlarms

    @Test
    fun programa_inicio_y_fin_exactos_y_los_cancela() {
        alarmas.programarInicio(7, t)
        alarmas.programarFin(7, t.plusSeconds(3600))
        val l = programadas()
        assertEquals(2, l.size)
        assertEquals(setOf(transcurrido(t), transcurrido(t) + 3_600_000), l.map { it.triggerAtMs }.toSet())
        // P35: tiempo desde el arranque, inmune a cambios manuales de la hora del sistema.
        assertTrue(l.all { it.isAllowWhileIdle && it.type == AlarmManager.ELAPSED_REALTIME_WAKEUP })

        alarmas.cancelarOcurrencia(7)
        assertEquals(0, programadas().size)
    }

    @Test
    fun reprogramar_la_misma_ocurrencia_reemplaza_la_alarma() {
        alarmas.programarFin(7, t)
        alarmas.programarFin(7, t.plusSeconds(600))
        assertEquals(listOf(transcurrido(t) + 600_000), programadas().map { it.triggerAtMs })
    }

    @Test
    fun alarma_de_cambios_unica_y_null_la_cancela() {
        alarmas.programarCambios(t)
        alarmas.programarCambios(t.plusSeconds(60))
        assertEquals(1, programadas().size)
        alarmas.programarCambios(null)
        assertEquals(0, programadas().size)
    }

    @Test
    fun sin_permiso_de_exactas_usa_inexacta() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        alarmas.programarInicio(1, t)
        assertEquals(1, programadas().size)
        assertFalse(alarmas.exactasPermitidas())
    }

    @Test
    fun codigos_distintos_por_ocurrencia_y_tipo() {
        val codigos = (1L..500L).flatMap { listOf(ProgramadorAlarmasAndroid.codigo(it, 0), ProgramadorAlarmasAndroid.codigo(it, 1)) }
        assertEquals(codigos.size, codigos.toSet().size)
    }

    @Test
    fun manifiesto_sin_internet_y_con_los_permisos_minimos() {
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permisos = info.requestedPermissions.orEmpty().toSet()
        assertFalse("RNF de privacidad: la app no usa internet", "android.permission.INTERNET" in permisos)
        assertTrue("android.permission.RECEIVE_BOOT_COMPLETED" in permisos)
        assertTrue("android.permission.SCHEDULE_EXACT_ALARM" in permisos)
    }

    @Test
    fun la_alarma_de_fin_termina_el_bloque() {
        val c = (context as SisyphusApp).contenedor
        val ahora = c.reloj.ahora()
        val o = runBlocking {
            // Termina en 20 s: dentro de la tolerancia de 1 min para alarmas que llegan un poco antes (P35).
            c.db.evento("Estudio", ahora.minusSeconds(600).toEpochMilli(), ahora.plusSeconds(20).toEpochMilli(), PERFIL_ESTUDIO)
            c.arranque.ponerAlDia()
            c.db.ocurrenciaDao().vigentes().single()
        }
        assertEquals(EstadoOcurrencia.EN_CURSO, o.estado)

        context.sendBroadcast(
            Intent(context, AlarmaBloqueReceiver::class.java).setAction(AlarmaBloqueReceiver.FIN).putExtra(AlarmaBloqueReceiver.EXTRA_ID, o.id),
        )
        var estado: EstadoOcurrencia? = null
        repeat(40) {
            ShadowLooper.idleMainLooper()
            estado = runBlocking { c.db.ocurrenciaDao().porId(o.id)!!.estado }
            if (estado == EstadoOcurrencia.TERMINADA) return@repeat
            Thread.sleep(50)
        }
        assertEquals(EstadoOcurrencia.TERMINADA, estado)
        assertNull(runBlocking { c.db.ocurrenciaDao().vigentes() }.firstOrNull { it.id == o.id && it.estado == EstadoOcurrencia.EN_CURSO })
        c.db.close()
    }
}
