package cl.sisyphus.app.feature.intervenciones

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.SisyphusButton

@Composable
internal fun Telefono(mostrar: (Cuadro) -> Unit, alAbrirSisyphus: () -> Unit, alVerIndice: () -> Unit) {
    BarrasSobreFondoOscuro()
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Palette.Secondary).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val margen = if (maxWidth < 336.dp) 12.dp else 24.dp
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = margen).padding(top = 64.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Teléfono de prueba", style = SisyphusType.Display, color = Palette.Background)
            Spacer(Modifier.height(8.dp))
            Text(
                "Toca Instagram, TikTok o YouTube para probar una intervención.",
                style = SisyphusType.Body, color = Palette.Primary100, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(36.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Aplicacion("Instagram", "IG", Palette.Accent, Modifier.weight(1f)) { mostrar(Cuadro.Espera) }
                Aplicacion("TikTok", "TT", Palette.Text100, Modifier.weight(1f)) { mostrar(Cuadro.BloqueoHorario) }
                Aplicacion("YouTube", "YT", Palette.Primary, Modifier.weight(1f)) { mostrar(Cuadro.BloqueoLimite) }
                Aplicacion("X", "X", Palette.Text100, Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Aplicacion("WhatsApp", "WA", Palette.Primary, Modifier.weight(1f))
                Aplicacion("Chrome", "CH", Palette.Accent, Modifier.weight(1f))
                Aplicacion("Cámara", "CA", Palette.Text100, Modifier.weight(1f))
                Aplicacion("Sisyphus", null, Palette.Background, Modifier.weight(1f), alAbrirSisyphus)
            }
            Spacer(Modifier.height(40.dp))
            SisyphusButton("Ver todas las demos", alVerIndice, style = ButtonStyle.Outline, onDark = true)
        }
    }
}

@Composable
private fun Aplicacion(
    nombre: String,
    iniciales: String?,
    fondo: Color,
    modifier: Modifier,
    alAbrir: (() -> Unit)? = null,
) {
    Column(
        if (alAbrir != null) modifier.clickable(role = Role.Button, onClick = alAbrir) else modifier,
        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(56.dp).background(fondo, RoundedCornerShape(15.dp)), Alignment.Center) {
            if (iniciales == null) {
                IconoIntervencion(R.drawable.demo_marca_grande, 34.22.dp)
            } else {
                Text(
                    iniciales, style = SisyphusType.Heading,
                    color = if (fondo == Palette.Primary) Palette.Background else Palette.Text,
                )
            }
        }
        Text(nombre, style = SisyphusType.Caption, color = Palette.Background, textAlign = TextAlign.Center)
    }
}
