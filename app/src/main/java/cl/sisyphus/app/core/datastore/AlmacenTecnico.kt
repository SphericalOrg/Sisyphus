package cl.sisyphus.app.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.sisyphus.app.core.time.AlmacenAncla
import cl.sisyphus.app.core.time.Ancla
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Valores técnicos que no son datos del usuario (no van a Room): ancla del reloj, latido, cierre limpio. */
val Context.almacenTecnico: DataStore<Preferences> by preferencesDataStore(name = "tecnico")

private object Claves {
    val anclaPared = longPreferencesKey("ancla_pared_ms")
    val anclaTranscurrido = longPreferencesKey("ancla_transcurrido_ms")
    val anclaArranques = intPreferencesKey("ancla_conteo_arranques")
    val anclaAutomatica = booleanPreferencesKey("ancla_hora_automatica")
}

/**
 * El reloj necesita leer el ancla de forma síncrona. Se lee una sola vez por proceso (después queda en memoria en
 * `RelojConfiableImpl`) y se escribe solo al reiniciar o al corregirse la hora, así que bloquear es aceptable.
 */
class AlmacenAnclaDataStore(private val dataStore: DataStore<Preferences>) : AlmacenAncla {
    override fun leer(): Ancla? = runBlocking {
        val p = dataStore.data.first()
        val pared = p[Claves.anclaPared] ?: return@runBlocking null
        Ancla(
            paredMs = pared,
            transcurridoMs = p[Claves.anclaTranscurrido] ?: 0L,
            conteoArranques = p[Claves.anclaArranques] ?: -1,
            conHoraAutomatica = p[Claves.anclaAutomatica] ?: false,
        )
    }

    override fun guardar(ancla: Ancla) {
        runBlocking {
            dataStore.edit {
                it[Claves.anclaPared] = ancla.paredMs
                it[Claves.anclaTranscurrido] = ancla.transcurridoMs
                it[Claves.anclaArranques] = ancla.conteoArranques
                it[Claves.anclaAutomatica] = ancla.conHoraAutomatica
            }
        }
    }
}
