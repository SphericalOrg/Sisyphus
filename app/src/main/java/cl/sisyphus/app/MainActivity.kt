package cl.sisyphus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.nav.SisyphusNavHost
import cl.sisyphus.app.service.restricciones.SisyphusAccessibilityService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBarStyle = SystemBarStyle.light(
            Palette.Background.toArgb(),
            Palette.Background.toArgb(),
        )
        enableEdgeToEdge(
            statusBarStyle = lightBarStyle,
            navigationBarStyle = lightBarStyle,
        )
        val dependencias = (application as SisyphusApp).dependencias
        setContent {
            SisyphusTheme {
                SisyphusNavHost(dependencias)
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
