package cl.sisyphus.app.domain.motor

import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.NivelRestriccion.BLOQUEO_TOTAL
import cl.sisyphus.app.core.model.NivelRestriccion.FRICCION
import cl.sisyphus.app.core.model.NivelRestriccion.LIMITE_TIEMPO
import cl.sisyphus.app.core.model.NivelRestriccion.PERMITIDA
import cl.sisyphus.app.core.model.ReglaApp
import cl.sisyphus.app.core.model.TipoFriccion
import cl.sisyphus.app.testutil.RelojFalso.Companion.local
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tabla de casos del plan general §5.1 con el escenario del wireframe "Estudio para certamen 14:30–16:30". */
class MotorReglasTest {
    private val ahora = local(2026, 9, 24, 15, 10)
    private val finEstudio = local(2026, 9, 24, 16, 30)
    private val manana = local(2026, 9, 25, 0, 0)

    private val instagram = AppInfo(1, "com.instagram.android", "Instagram", esEsencial = false, restringida = true)
    private val tiktok = AppInfo(2, "com.zhiliaoapp.musically", "TikTok", esEsencial = false, restringida = true)
    private val youtube = AppInfo(3, "com.google.android.youtube", "YouTube", esEsencial = false, restringida = true)
    private val chrome = AppInfo(4, "com.android.chrome", "Chrome", esEsencial = false, restringida = false)
    private val telefono = AppInfo(5, "com.android.dialer", "Teléfono", esEsencial = true, restringida = false)

    private val estudio = BloqueActivo(
        ocurrenciaId = 10, fin = finEstudio, esUsoLibre = false, nivelPorDefecto = PERMITIDA,
        reglas = mapOf(
            1L to ReglaApp(1, FRICCION, null, TipoFriccion.ESPERA),
            2L to ReglaApp(2, BLOQUEO_TOTAL, null, null),
            3L to ReglaApp(3, LIMITE_TIEMPO, 45, null),
        ),
        excepciones = emptySet(),
    )
    private val sueno = BloqueActivo(20, local(2026, 9, 25, 7, 0), false, BLOQUEO_TOTAL, emptyMap(), emptySet())
    private val libre = BloqueActivo(30, local(2026, 9, 24, 17, 0), true, PERMITIDA, emptyMap(), emptySet())

    private fun ctx(
        app: AppInfo,
        bloques: List<BloqueActivo> = listOf(estudio),
        consumoHoy: Int = 0,
        enBloque: Map<Long, Int> = emptyMap(),
        limiteHoy: Int? = null,
        autorizada: java.time.Instant? = null,
        estricto: Boolean = false,
    ) = ContextoEvaluacion(app, false, ahora, bloques, consumoHoy, enBloque, limiteHoy, autorizada, estricto, manana, null)

    private fun decide(c: ContextoEvaluacion) = MotorReglas.evaluar(c)

    @Test
    fun cada_nivel_del_perfil_estudio() {
        assertEquals(Decision.Friccion(TipoFriccion.ESPERA, Causa.BLOQUE, 10), decide(ctx(instagram)))
        assertEquals(Decision.Bloquear(Causa.BLOQUE, finEstudio, 10), decide(ctx(tiktok)))
        assertEquals(Decision.Permitir, decide(ctx(youtube, enBloque = mapOf(10L to 44))))
        assertEquals(Decision.Bloquear(Causa.BLOQUE, finEstudio, 10), decide(ctx(youtube, enBloque = mapOf(10L to 45))))
        assertEquals(Decision.Permitir, decide(ctx(chrome)))
    }

    @Test
    fun excepcion_dentro_del_bloque() {
        assertEquals(Decision.Permitir, decide(ctx(tiktok, bloques = listOf(estudio.copy(excepciones = setOf(2L))))))
    }

    @Test
    fun sueno_bloquea_por_nivel_por_defecto() {
        assertEquals(Decision.Bloquear(Causa.BLOQUE, sueno.fin, 20), decide(ctx(chrome, bloques = listOf(sueno))))
    }

    @Test
    fun apps_esenciales_y_sisyphus_nunca_se_bloquean() {
        assertEquals(Decision.Permitir, decide(ctx(telefono, bloques = listOf(sueno), estricto = true)))
        assertEquals(Decision.Permitir, decide(ctx(chrome, bloques = listOf(sueno)).copy(esSisyphus = true)))
    }

    @Test
    fun tiempo_libre_con_limite_diario_agotado_bloquea() {
        assertEquals(
            Decision.Bloquear(Causa.LIMITE_DIARIO, manana),
            decide(ctx(instagram, bloques = listOf(libre), consumoHoy = 60, limiteHoy = 60)),
        )
    }

    @Test
    fun tiempo_libre_solo_libera_si_todos_los_bloques_activos_lo_son() {
        assertEquals(Decision.Permitir, decide(ctx(tiktok, bloques = listOf(libre), estricto = true)))
        assertEquals(Decision.Bloquear(Causa.BLOQUE, finEstudio, 10), decide(ctx(tiktok, bloques = listOf(libre, estudio))))
    }

    @Test
    fun bloques_superpuestos_gana_lo_mas_restrictivo_y_libera_mas_tarde() {
        // Instagram: fricción en Estudio, bloqueo total en Sueño → bloquear hasta el fin de Sueño.
        assertEquals(Decision.Bloquear(Causa.BLOQUE, sueno.fin, 20), decide(ctx(instagram, bloques = listOf(estudio, sueno))))
    }

    @Test
    fun autorizacion_vencida_un_milisegundo_antes_ya_no_vale() {
        assertEquals(Decision.Permitir, decide(ctx(tiktok, autorizada = ahora.plusMillis(1))))
        assertEquals(Decision.Bloquear(Causa.BLOQUE, finEstudio, 10), decide(ctx(tiktok, autorizada = ahora)))
    }

    @Test
    fun limite_cero_es_siempre_bloqueada() {
        assertEquals(Decision.Bloquear(Causa.LIMITE_DIARIO, manana), decide(ctx(chrome, bloques = emptyList(), limiteHoy = 0)))
    }

    @Test
    fun limite_diario_gana_a_la_friccion_del_bloque() {
        assertEquals(Decision.Bloquear(Causa.LIMITE_DIARIO, manana), decide(ctx(instagram, consumoHoy = 60, limiteHoy = 60)))
    }

    @Test
    fun modo_estricto_con_y_sin_bloque() {
        assertEquals(Decision.Bloquear(Causa.MODO_ESTRICTO, null), decide(ctx(instagram, bloques = emptyList(), estricto = true)))
        // Dentro de un bloque también bloquea (P15): "todo el día, salvo en tiempo libre".
        assertEquals(Decision.Bloquear(Causa.MODO_ESTRICTO, null), decide(ctx(instagram, estricto = true)))
        // Una app no restringida no se ve afectada.
        assertEquals(Decision.Permitir, decide(ctx(chrome, bloques = emptyList(), estricto = true)))
    }

    @Test
    fun limite_de_tiempo_sin_minutos_se_trata_como_cero() {
        val raro = estudio.copy(nivelPorDefecto = LIMITE_TIEMPO, reglas = emptyMap())
        assertEquals(Decision.Bloquear(Causa.BLOQUE, finEstudio, 10), decide(ctx(chrome, bloques = listOf(raro))))
    }
}
