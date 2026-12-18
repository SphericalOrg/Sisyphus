package cl.sisyphus.app.feature.onboarding

import android.content.Context

/** Guarda solo la finalización del onboarding de la demo, no permisos ni selecciones reales. */
internal class PreferenciasOnboarding(context: Context) {
    private val preferencias = context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun completado(): Boolean = preferencias.getBoolean(CLAVE_COMPLETADO, false)

    fun marcarCompletado() {
        preferencias.edit().putBoolean(CLAVE_COMPLETADO, true).apply()
    }

    companion object {
        internal const val ARCHIVO = "sisyphus_onboarding_demo"
        internal const val CLAVE_COMPLETADO = "completado"
    }
}
