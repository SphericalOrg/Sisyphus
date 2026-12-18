package cl.sisyphus.app.testutil

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import cl.sisyphus.app.feature.onboarding.PreferenciasOnboarding
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** Prepara el estado antes de lanzar MainActivity y lo restaura al terminar la prueba. */
class EstadoOnboardingRule(private val completado: Boolean = true) : TestRule {
    override fun apply(base: Statement, description: Description): Statement = object : Statement() {
        override fun evaluate() {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefs = context.getSharedPreferences(PreferenciasOnboarding.ARCHIVO, Context.MODE_PRIVATE)
            val clave = PreferenciasOnboarding.CLAVE_COMPLETADO
            val existia = prefs.contains(clave)
            val anterior = prefs.getBoolean(clave, false)
            val editor = prefs.edit()
            if (completado) editor.putBoolean(clave, true) else editor.remove(clave)
            check(editor.commit())
            try {
                base.evaluate()
            } finally {
                val restaurar = prefs.edit()
                if (existia) restaurar.putBoolean(clave, anterior) else restaurar.remove(clave)
                check(restaurar.commit())
            }
        }
    }
}
