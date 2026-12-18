package cl.sisyphus.app.demo

import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.CalendarioInfo
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.Configuracion
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.EstadoOcurrencia
import cl.sisyphus.app.core.model.EventoCalendario
import cl.sisyphus.app.core.model.InstanciaEvento
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OcurrenciaConDetalle
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.OrigenCalendario
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import cl.sisyphus.app.core.model.ResultadoBloque
import cl.sisyphus.app.core.model.TipoFriccion
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Datos de ejemplo del prototipo de Figma (Wireframe-Sisyphus). La demo parte el jueves 24-09-2026 a las 15:10, la
 * hora que muestran los cuadros, para que cada pantalla se vea igual que su cuadro.
 */
object DatosFigma {
    val ZONA: ZoneId = ZoneId.of("America/Santiago")
    val INICIO: Instant = hoy(15, 10)
    const val JUEVES = 4

    const val PERFIL_GENERAL = 1L
    const val PERFIL_ESTUDIO = 2L
    const val PERFIL_SUENO = 3L

    const val INSTAGRAM = 1L
    const val TIKTOK = 2L
    const val YOUTUBE = 3L
    const val X = 4L
    const val WHATSAPP = 5L
    const val NETFLIX = 6L
    const val CHROME = 7L
    const val DOCUMENTOS = 8L

    val apps = listOf(
        AppInfo(INSTAGRAM, "com.instagram.android", "Instagram", esEsencial = false, restringida = true, categoria = "Redes sociales"),
        AppInfo(TIKTOK, "com.zhiliaoapp.musically", "TikTok", esEsencial = false, restringida = true, categoria = "Redes sociales"),
        AppInfo(YOUTUBE, "com.google.android.youtube", "YouTube", esEsencial = false, restringida = true, categoria = "Video"),
        AppInfo(X, "com.twitter.android", "X", esEsencial = false, restringida = true, categoria = "Redes sociales"),
        AppInfo(WHATSAPP, "com.whatsapp", "WhatsApp", esEsencial = true, restringida = false, categoria = "Mensajería"),
        AppInfo(CHROME, "com.android.chrome", "Chrome", esEsencial = false, restringida = false, categoria = "Navegador"),
        AppInfo(DOCUMENTOS, "com.google.android.apps.docs.editors.docs", "Google Docs", esEsencial = false, restringida = false, categoria = "Documentos"),
    )

    data class AppOnboarding(val id: Long, val nombre: String, val iniciales: String, val usoDiario: String)

    private fun appOnboarding(id: Long, iniciales: String, uso: String) =
        AppOnboarding(id, apps.first { it.id == id }.nombre, iniciales, uso)

    val appsOnboarding = listOf(
        appOnboarding(INSTAGRAM, "IG", "2 h 10 min al día"),
        appOnboarding(TIKTOK, "TT", "1 h 30 min al día"),
        appOnboarding(YOUTUBE, "YT", "1 h al día"),
        appOnboarding(X, "X", "40 min al día"),
        AppOnboarding(NETFLIX, "Netflix", "NF", "25 min al día"),
        appOnboarding(WHATSAPP, "WA", "1 h al día"),
    )
    val appsRestringidasOnboarding = apps.filter { it.restringida }.map { it.id }
    val cuentasOnboarding = listOf(
        "Alex Rivera" to "alex.rivera@gmail.com",
        "Alex Rivera · Estudios" to "alex.estudios@example.com",
    )

    data class DiaProgreso(val dia: String, val minutos: Int)

    val semanaProgreso = listOf(
        DiaProgreso("Vie", 108), DiaProgreso("Sáb", 120), DiaProgreso("Dom", 96),
        DiaProgreso("Lun", 84), DiaProgreso("Mar", 72), DiaProgreso("Mié", 60), DiaProgreso("Hoy", 48),
    )
    const val reduccionUsoSemanal = "35%"

    data class UsoAppProgreso(val app: AppOnboarding, val detalle: String, val tendencia: String? = null, val baja: Boolean = true)

    val usoPorAppProgreso = listOf(
        UsoAppProgreso(appsOnboarding.first { it.id == INSTAGRAM }, "58 min al día", "22%"),
        UsoAppProgreso(appsOnboarding.first { it.id == TIKTOK }, "25 min al día", "40%"),
        UsoAppProgreso(appsOnboarding.first { it.id == YOUTUBE }, "17 min al día", "6%", baja = false),
        UsoAppProgreso(appsOnboarding.first { it.id == X }, "Siempre bloqueada"),
    )

    /** Mismos perfiles que las semillas de la BD (ReglasIntegridad.SEMILLAS). */
    val perfiles = listOf(
        PerfilResumen(PERFIL_GENERAL, "General", "escudo", NivelRestriccion.PERMITIDA, appsBloqueadas = 0, appsConLimite = 0, appsConFriccion = 0, notifPorDefecto = true),
        PerfilResumen(PERFIL_ESTUDIO, "Estudio", "estudio", NivelRestriccion.PERMITIDA, appsBloqueadas = 2, appsConLimite = 0, appsConFriccion = 1, notifPorDefecto = true),
        PerfilResumen(PERFIL_SUENO, "Sueño", "luna", NivelRestriccion.BLOQUEO_TOTAL, appsBloqueadas = 0, appsConLimite = 0, appsConFriccion = 0, notifPorDefecto = false),
    )

    val reglas = mapOf(
        PERFIL_ESTUDIO to mapOf(
            INSTAGRAM to ReglaApp(INSTAGRAM, NivelRestriccion.BLOQUEO_TOTAL, null, null),
            TIKTOK to ReglaApp(TIKTOK, NivelRestriccion.BLOQUEO_TOTAL, null, null),
            YOUTUBE to ReglaApp(YOUTUBE, NivelRestriccion.FRICCION, null, TipoFriccion.ESPERA),
        ),
    )

    /** Cuadro 4.5: Instagram 1 h de lunes a viernes y 2 h el fin de semana. Las demás, igual todos los días. */
    val limites: Map<Pair<Long, Int>, Int> = buildMap {
        (1..7).forEach { dia ->
            put(INSTAGRAM to dia, if (dia <= 5) 60 else 120)
            put(TIKTOK to dia, 30)
            put(YOUTUBE to dia, 45)
            put(X to dia, 0)
        }
    }

    /** Cuadro 4.4: consumo de hoy. */
    val consumoHoy = mapOf(INSTAGRAM to 48, TIKTOK to 5, YOUTUBE to 45)

    val eventos = listOf(
        InstanciaEvento(1, "Estudio para certamen", hoy(14, 30), hoy(16, 30), PERFIL_ESTUDIO, esUsoLibre = false),
        InstanciaEvento(2, "Trabajo en grupo", hoy(17, 0), hoy(18, 30), PERFIL_GENERAL, esUsoLibre = false),
    )

    val calendarios = listOf(
        CalendarioInfo(1L, OrigenCalendario.SISYPHUS, null, "Sisyphus", 0xFF075997.toInt(), sincronizar = true),
        CalendarioInfo(2L, OrigenCalendario.GOOGLE, "alex.rivera@gmail.com", "Google Calendar", 0xFF39C18D.toInt(), sincronizar = true),
        CalendarioInfo(3L, OrigenCalendario.TELEFONO, null, "Teléfono", 0xFF6A849C.toInt(), sincronizar = true),
    )

    val agendaDemo = listOf(
        EventoCalendario(
            id = 1L,
            calendarioId = 3L,
            origenNombre = "Teléfono",
            titulo = "Estudio para certamen",
            inicio = hoy(14, 30),
            fin = hoy(16, 30),
            zonaHoraria = ZONA.id,
            perfilId = PERFIL_ESTUDIO,
            excepciones = setOf(CHROME, DOCUMENTOS),
        ),
        EventoCalendario(
            id = 2L,
            calendarioId = 3L,
            origenNombre = "Teléfono",
            titulo = "Trabajo en grupo",
            inicio = hoy(17, 0),
            fin = hoy(18, 30),
            zonaHoraria = ZONA.id,
            perfilId = PERFIL_GENERAL,
        ),
        EventoCalendario(
            id = 3L,
            calendarioId = 2L,
            origenNombre = "Google Calendar",
            titulo = "Clase de Cálculo II",
            inicio = hoy(8, 30),
            fin = hoy(10, 0),
            zonaHoraria = ZONA.id,
            perfilId = PERFIL_ESTUDIO,
        ),
        EventoCalendario(
            id = 4L,
            calendarioId = 1L,
            origenNombre = "Sisyphus",
            titulo = "Investigar para el informe",
            inicio = hoy(10, 30),
            fin = hoy(12, 0),
            zonaHoraria = ZONA.id,
            diasRecurrencia = DayOfWeek.entries.take(5).toSet(),
            perfilId = PERFIL_ESTUDIO,
            excepciones = setOf(CHROME, DOCUMENTOS),
        ),
        EventoCalendario(
            id = 5L,
            calendarioId = 2L,
            origenNombre = "Google Calendar",
            titulo = "Almuerzo con amigos",
            inicio = hoy(13, 0),
            fin = hoy(14, 0),
            zonaHoraria = ZONA.id,
            esUsoLibre = true,
        ),
        EventoCalendario(
            id = 6L,
            calendarioId = 1L,
            origenNombre = "Sisyphus",
            titulo = "Dormir",
            inicio = hoy(23, 0),
            fin = LocalDateTime.of(2026, 9, 25, 7, 0).atZone(ZONA).toInstant(),
            zonaHoraria = ZONA.id,
            perfilId = PERFIL_SUENO,
        ),
    )

    /** Cuadro 2.1: bloque en curso con 2 excepciones y el siguiente a las 17:00. */
    val ocurrencias = listOf(
        OcurrenciaConDetalle(
            1, 1, "Estudio para certamen", PERFIL_ESTUDIO, "Estudio", "estudio", hoy(14, 30), hoy(16, 30),
            esUsoLibre = false, esInmediato = false, EstadoOcurrencia.EN_CURSO, ResultadoBloque.PENDIENTE, excepciones = 2,
        ),
        OcurrenciaConDetalle(
            2, 2, "Trabajo en grupo", PERFIL_GENERAL, "General", "escudo", hoy(17, 0), hoy(18, 30),
            esUsoLibre = false, esInmediato = false, EstadoOcurrencia.PROGRAMADA, ResultadoBloque.PENDIENTE, excepciones = 0,
        ),
    )

    /** Cuadro 4.4: "Instagram: 1 h → 1,5 h los jueves · Se aplica mañana". */
    val pendientes = listOf(
        CambioPendiente(
            1, EntidadCambio.LIMITE_DIARIO, OperacionCambio.MODIFICAR, AplicadorLimiteDiario.CAMPO_MINUTOS,
            valorAnterior = "60", valorNuevo = "90", nombreApp = "Instagram", nombrePerfil = null, diaSemana = JUEVES,
            solicitadoEn = hoy(14, 0), aplicaEn = LocalDateTime.of(2026, 9, 25, 0, 0).atZone(ZONA).toInstant(),
        ),
    )

    /** Cuadro 2.4: modo estricto y escala de grises apagados, perfil predeterminado General. */
    val configuracion = Configuracion(
        perfilPredeterminadoId = PERFIL_GENERAL,
        modoEstricto = false,
        escalaGrises = false,
        opacidadGris = 0.6f,
        esperaFriccionSeg = 3,
        sesionAutorizadaMin = 5,
        onboardingCompleto = true,
    )

    private fun hoy(h: Int, m: Int): Instant = LocalDateTime.of(2026, 9, 24, h, m).atZone(ZONA).toInstant()
}
