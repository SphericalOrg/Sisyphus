package cl.sisyphus.app

import android.app.Application
import cl.sisyphus.app.di.ContenedorApp

/**
 * Punto de entrada del proceso. Construye el [ContenedorApp] (inyección manual, decisión P2) que comparten la UI,
 * los receptores de alarmas y el servicio de restricciones.
 */
class SisyphusApp : Application() {
    lateinit var contenedor: ContenedorApp
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
    }
}
