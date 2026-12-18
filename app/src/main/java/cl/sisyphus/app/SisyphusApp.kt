package cl.sisyphus.app

import android.app.Application
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.di.ContenedorApp
import cl.sisyphus.app.di.Dependencias

/**
 * Punto de entrada del proceso. Construye el [ContenedorApp] (inyección manual, decisión P2) que usan los receptores
 * de alarmas y el servicio de restricciones, y elige las [dependencias] de la UI: las reales o, con
 * `BuildConfig.MODO_DEMO`, el [ContenedorDemo] con datos de ejemplo.
 */
class SisyphusApp : Application() {
    lateinit var contenedor: ContenedorApp
        private set

    lateinit var dependencias: Dependencias
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = ContenedorApp(this)
        dependencias = if (BuildConfig.MODO_DEMO) ContenedorDemo() else contenedor
    }
}
