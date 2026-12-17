package cl.sisyphus.app.di

import android.content.Context
import cl.sisyphus.app.core.datastore.AlmacenAnclaDataStore
import cl.sisyphus.app.core.datastore.almacenTecnico
import cl.sisyphus.app.core.time.FuenteTiempoAndroid
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.core.time.RelojConfiableImpl

/**
 * Contenedor de dependencias manual (decisión P2: sin Hilt en el prototipo).
 *
 * Cada integrante agrega aquí la construcción de sus repositorios y contratos. Todo se crea de forma perezosa
 * para no alargar el arranque de la app.
 */
class ContenedorApp(val context: Context) {
    val relojImpl: RelojConfiableImpl by lazy {
        RelojConfiableImpl(FuenteTiempoAndroid(context), AlmacenAnclaDataStore(context.almacenTecnico))
    }
    val reloj: RelojConfiable get() = relojImpl
}
