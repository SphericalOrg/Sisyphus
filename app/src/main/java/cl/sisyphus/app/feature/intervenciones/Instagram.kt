package cl.sisyphus.app.feature.intervenciones

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusType

@Composable
internal fun Instagram(cuadro: Cuadro, mostrar: (Cuadro) -> Unit) {
    val aviso = cuadro == Cuadro.AvisoLimite || cuadro == Cuadro.AvisoHorario
    val noche = rememberSaveable { cuadro == Cuadro.InstagramNoche || cuadro == Cuadro.AvisoHorario }
    val extra = cuadro == Cuadro.MinutoExtra
    val mostrarAviso = { mostrar(if (noche) Cuadro.AvisoHorario else Cuadro.AvisoLimite) }
    if (!aviso && !extra) cuentaAtras(5, mostrarAviso)

    val accion = when {
        aviso -> Modifier.clearAndSetSemantics {}
        extra -> Modifier
        else -> Modifier.clickable(role = Role.Button, onClickLabel = "Mostrar aviso", onClick = mostrarAviso)
    }

    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().then(accion)) {
            Column(Modifier.verticalScroll(rememberScrollState(), enabled = !aviso)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 10.dp),
                    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
                ) {
                    Text("Instagram", Modifier.weight(1f), style = SisyphusType.Title)
                    IconoIntervencion(R.drawable.demo_corazon, 24.dp)
                    IconoIntervencion(R.drawable.demo_mensaje, 24.dp)
                }
                Publicacion("cami.rojas", "CR", if (noche) "22:59" else "15:22", "el mejor meme de la semana")
                Publicacion("memes.uc", "MU", null, "última semana de clases")
            }
            if (extra) {
                val segundos = cuentaAtras(60) { mostrar(Cuadro.Telefono) }
                MinutoExtra(
                    segundos = segundos,
                    alTerminar = { mostrar(Cuadro.Telefono) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                )
            }
        }
        if (aviso) {
            AvisoIntervencion(
                titulo = if (noche) "Empezó tu bloque Dormir" else "Se acabó tu tiempo en Instagram",
                mensaje = if (noche) "Instagram queda bloqueada hasta las 07:00." else "Usaste tu límite de 1 h de hoy.",
                alAceptar = { mostrar(Cuadro.Telefono) },
                alPedirMinuto = { mostrar(Cuadro.MinutoExtra) },
            )
        }
    }
}

@Composable
private fun Publicacion(usuario: String, iniciales: String, hora: String?, mensaje: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(Palette.Text100, CircleShape), Alignment.Center) {
            Text(iniciales, style = SisyphusType.CaptionStrong)
        }
        Text(usuario, Modifier.weight(1f), style = SisyphusType.LabelStrong)
        hora?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600) }
    }
    Spacer(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFFCBD8E3)))
    Row(
        Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconoIntervencion(R.drawable.demo_corazon, 24.dp)
        IconoIntervencion(R.drawable.demo_mensaje, 24.dp)
        IconoIntervencion(R.drawable.demo_enviar, 24.dp)
    }
    Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 14.dp), Arrangement.spacedBy(2.dp)) {
        Text("Le gusta a 128 personas", style = SisyphusType.CaptionStrong)
        Text("$usuario $mensaje", style = SisyphusType.Caption, color = Palette.Text600)
    }
}
