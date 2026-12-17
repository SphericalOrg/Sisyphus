package cl.sisyphus.app.testutil

import androidx.room.withTransaction
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.core.database.perfiles.PerfilAppEntity
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.TipoFriccion
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.temporal.ChronoUnit

/**
 * Ámbito: compartido (solo depuración). Carga datos parecidos a los wireframes para probar en el teléfono sin las
 * pantallas de Jun (catálogo, perfiles, calendario) ni el Onboarding de Alvaro. Usa paquetes reales para que el
 * servicio de accesibilidad los reconozca si están instalados.
 *
 * - Bloque "Estudio para certamen" desde hace 40 min hasta dentro de 80 min (Instagram y TikTok bloqueadas).
 * - "Trabajo en grupo" en 2 h, sin perfil (usa el predeterminado).
 * - Límites diarios para hoy: Instagram 1 h, TikTok 30 min, X 0 h.
 */
object DatosDemo {
    val APPS = listOf(
        Triple("com.instagram.android", "Instagram", false),
        Triple("com.zhiliaoapp.musically", "TikTok", false),
        Triple("com.twitter.android", "X", false),
        Triple("com.google.android.youtube", "YouTube", false),
        Triple("com.whatsapp", "WhatsApp", true),
    )

    suspend fun cargar(db: SisyphusDatabase, reloj: RelojConfiable): Int = db.withTransaction {
        val ahora = reloj.ahora().truncatedTo(ChronoUnit.MINUTES)
        val dia = reloj.ahoraLocal().dayOfWeek.value
        val ids = APPS.associate { (paquete, nombre, esencial) ->
            val existente = db.aplicacionDao().porPaquete(paquete)
            nombre to (existente?.id ?: db.aplicacionDao().insertar(
                AplicacionEntity(paquete = paquete, nombre = nombre, esEsencial = esencial, restringida = !esencial),
            ))
        }
        val perfiles = db.perfilDao()
        perfiles.guardarRegla(PerfilAppEntity(perfilId = 2, aplicacionId = ids.getValue("Instagram"), nivel = NivelRestriccion.BLOQUEO_TOTAL))
        perfiles.guardarRegla(PerfilAppEntity(perfilId = 2, aplicacionId = ids.getValue("TikTok"), nivel = NivelRestriccion.BLOQUEO_TOTAL))
        perfiles.guardarRegla(
            PerfilAppEntity(perfilId = 2, aplicacionId = ids.getValue("YouTube"), nivel = NivelRestriccion.FRICCION, tipoFriccion = TipoFriccion.ESPERA),
        )
        val limites = db.limiteDiarioDao()
        listOf("Instagram" to 60, "TikTok" to 30, "X" to 0).forEach { (app, min) ->
            limites.guardar(LimiteDiarioEntity(aplicacionId = ids.getValue(app), diaSemana = dia, minutos = min))
        }
        val zona = reloj.zona().id
        val cal = db.calendarioDao()
        cal.insertarEvento(
            EventoEntity(
                calendarioId = 1, titulo = "Estudio para certamen", inicio = ahora.minus(40, ChronoUnit.MINUTES).toEpochMilli(),
                fin = ahora.plus(80, ChronoUnit.MINUTES).toEpochMilli(), zonaHoraria = zona, perfilId = 2,
            ),
        )
        cal.insertarEvento(
            EventoEntity(
                calendarioId = 1, titulo = "Trabajo en grupo", inicio = ahora.plus(2, ChronoUnit.HOURS).toEpochMilli(),
                fin = ahora.plus(3, ChronoUnit.HOURS).toEpochMilli(), zonaHoraria = zona, perfilId = null,
            ),
        )
        ids.size
    }
}
