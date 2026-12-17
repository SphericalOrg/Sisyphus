package cl.sisyphus.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import cl.sisyphus.app.domain.motor.AlmacenLatido
import cl.sisyphus.app.domain.motor.Latido
import java.time.Instant
import kotlinx.coroutines.flow.first

class AlmacenLatidoDataStore(private val dataStore: DataStore<Preferences>) : AlmacenLatido {
    private val en = longPreferencesKey("latido_ms")
    private val arranques = intPreferencesKey("latido_conteo_arranques")

    override suspend fun leer(): Latido? {
        val p = dataStore.data.first()
        val ms = p[en] ?: return null
        return Latido(Instant.ofEpochMilli(ms), p[arranques] ?: -1)
    }

    override suspend fun guardar(latido: Latido) {
        dataStore.edit {
            it[en] = latido.en.toEpochMilli()
            it[arranques] = latido.conteoArranques
        }
    }
}
