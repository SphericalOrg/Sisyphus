package cl.sisyphus.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.feature.onboarding.FlujoOnboarding
import cl.sisyphus.app.feature.onboarding.PreferenciasOnboarding
import cl.sisyphus.app.nav.SisyphusNavHost
import cl.sisyphus.app.service.restricciones.SisyphusAccessibilityService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Cada pantalla pinta su propio fondo hasta los bordes de la ventana.
        val lightBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(
            statusBarStyle = lightBarStyle,
            navigationBarStyle = lightBarStyle,
        )
        val dependencias = (application as SisyphusApp).dependencias
        val preferenciasOnboarding = PreferenciasOnboarding(this)
        setContent {
            SisyphusTheme {
                // El onboarding de la demo no solicita permisos reales. No se muestra en producción.
                var onboardingPendiente by rememberSaveable {
                    mutableStateOf(BuildConfig.MODO_DEMO && !preferenciasOnboarding.completado())
                }
                if (onboardingPendiente) {
                    FlujoOnboarding(
                        alSalir = { finish() },
                        alCompletar = {
                            preferenciasOnboarding.marcarCompletado()
                            onboardingPendiente = false
                        },
                    )
                } else {
                    SisyphusNavHost(dependencias)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (BuildConfig.MODO_DEMO) return // la demo no usa el motor: sin alarmas ni períodos sin datos
        val contenedor = (application as SisyphusApp).contenedor
        lifecycleScope.launch {
            // Respaldo de las alarmas: al volver a la app se ponen al día ocurrencias y cambios vencidos, y se
            // reprograman todas (Forzar detención las borra; P34).
            contenedor.arranque.reprogramarTodo()
            // CU-09 4b: si el usuario apagó el servicio de accesibilidad, se abre un período sin datos.
            contenedor.vigilante.verificarPermiso(SisyphusAccessibilityService.estaActivo(this@MainActivity))
            contenedor.arranque.evaluarIntegridad() // P34: bloques cruzados con el período recién abierto
        }
    }
}
