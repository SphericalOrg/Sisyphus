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
        val contenedor = (application as SisyphusApp).contenedor
        // Respaldo de las alarmas: al abrir la app se ponen al día ocurrencias y cambios vencidos.
        lifecycleScope.launch { contenedor.arranque.ponerAlDia() }
        setContent {
            SisyphusTheme {
                SisyphusNavHost(contenedor)
            }
        }
    }
}
