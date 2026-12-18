package cl.sisyphus.app.testutil

import androidx.test.core.app.ApplicationProvider
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity

/** BD en memoria con triggers y semillas reales. Perfiles semilla: 1 General, 2 Estudio, 3 Sueño; calendario 1. */
fun bdEnMemoria(): SisyphusDatabase = SisyphusDatabase.enMemoria(ApplicationProvider.getApplicationContext())

const val PERFIL_GENERAL = 1L
const val PERFIL_ESTUDIO = 2L
const val PERFIL_SUENO = 3L
const val CALENDARIO_SISYPHUS = 1L

suspend fun SisyphusDatabase.app(paquete: String, nombre: String, restringida: Boolean = true): Long =
    aplicacionDao().insertar(AplicacionEntity(paquete = paquete, nombre = nombre, restringida = restringida))

suspend fun SisyphusDatabase.evento(
    titulo: String,
    inicio: Long,
    fin: Long,
    perfilId: Long? = PERFIL_ESTUDIO,
    rrule: String? = null,
    usoLibre: Boolean = false,
): Long = calendarioDao().insertarEvento(
    EventoEntity(
        calendarioId = CALENDARIO_SISYPHUS,
        titulo = titulo,
        inicio = inicio,
        fin = fin,
        zonaHoraria = "America/Santiago",
        reglaRecurrencia = rrule,
        esUsoLibre = usoLibre,
        perfilId = perfilId,
    ),
)
