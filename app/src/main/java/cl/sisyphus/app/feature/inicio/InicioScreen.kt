package cl.sisyphus.app.feature.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.BannerTone
import cl.sisyphus.app.core.designsystem.components.ButtonSize
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.ChipEmphasis
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.IconButtonStyle
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.ProgressTone
import cl.sisyphus.app.core.designsystem.components.RowValue
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.designsystem.components.SisyphusIconButton
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.designsystem.components.SisyphusProgressBar
import cl.sisyphus.app.core.designsystem.components.SisyphusTabScreen
import cl.sisyphus.app.feature.progreso.TarjetaRocky

/** Ámbito: Francisco. Pantalla Inicio (wireframe `2 · Inicio`, CU-05 y CU-11). Sin estado: recibe todo hecho. */
@Composable
fun InicioScreen(
    estado: InicioUiState,
    alSeleccionarPestana: (MainTab) -> Unit,
    alAbrirAjustes: () -> Unit,
    alVerPerfil: (Long?) -> Unit,
    alBloqueRapido: () -> Unit,
    modifier: Modifier = Modifier,
    superpuesto: @Composable () -> Unit = {},
) {
    Box(modifier.fillMaxSize()) {
        SisyphusTabScreen(
            selected = MainTab.Inicio,
            onSelect = alSeleccionarPestana,
            topBar = { Encabezado(estado.fecha, alAbrirAjustes) },
        ) {
            estado.gamificacion?.let { TarjetaRocky(it) }
            estado.aviso?.let {
                SisyphusBanner(
                    title = it.titulo,
                    body = it.cuerpo,
                    icon = R.drawable.ic_warning,
                    tone = if (it.grave) BannerTone.Dark else BannerTone.Accent,
                    modifier = Modifier.testTag("aviso"),
                )
            }
            when {
                estado.enCurso != null -> TarjetaEnCurso(estado.enCurso, estado.enParalelo, alVerPerfil)
                estado.despues == null -> TarjetaSinBloques(alBloqueRapido)
                else -> Unit
            }
            estado.despues?.let { FilaDespues(it) }
            SisyphusListRow(
                title = "Modo estricto",
                subtitle = "Bloquea tus apps restringidas",
                leadingIcon = R.drawable.ic_shield,
                onClick = alAbrirAjustes,
                trailing = { RowValue(if (estado.modoEstricto) "Encendido" else "Apagado") },
            )
            Spacer(Modifier.height(64.dp))
        }
        SisyphusIconButton(
            icon = R.drawable.ic_bolt,
            contentDescription = "Bloque rápido",
            onClick = alBloqueRapido,
            style = IconButtonStyle.Filled,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 96.dp).size(56.dp),
        )
        superpuesto()
    }
}

@Composable
private fun Encabezado(fecha: String, alAbrirAjustes: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(fecha, style = SisyphusType.Caption, color = Palette.Text600)
            // P18: la BD no guarda el nombre del usuario ("Hola, Alex" en el wireframe).
            Text("Hola", style = SisyphusType.Display, color = Palette.Text)
        }
        SisyphusIconButton(R.drawable.ic_settings, "Ajustes", alAbrirAjustes, style = IconButtonStyle.Ghost)
    }
}

@Composable
private fun TarjetaEnCurso(b: BloqueEnCursoUi, enParalelo: Int, alVerPerfil: (Long?) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).background(Palette.Secondary).padding(20.dp).testTag("en_curso"),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            SisyphusChip(if (b.esUsoLibre) "Tiempo libre" else "En curso", tone = ChipTone.Accent, emphasis = ChipEmphasis.Solid)
            Text(b.horario, style = SisyphusType.Label, color = Palette.Background)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(b.etiqueta, style = SisyphusType.Overline, color = Palette.Accent)
            Text(b.titulo, style = SisyphusType.Title, color = Palette.Background)
        }
        if (b.esUsoLibre) {
            Text(b.textoProgreso, style = SisyphusType.Caption, color = Palette.Primary100)
        } else {
            SisyphusProgressBar(b.progreso, tone = ProgressTone.Accent, track = Palette.Secondary600)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(b.textoProgreso, style = SisyphusType.Caption, color = Palette.Primary100)
                Text(b.porcentaje, style = SisyphusType.CaptionStrong, color = Palette.Background)
            }
        }
        if (b.excepciones > 0 && !b.esUsoLibre) {
            Row(
                Modifier.fillMaxWidth().clip(SisyphusShapes.ButtonSmall).background(Palette.Secondary700)
                    .clickable { alVerPerfil(b.perfilId) }.semantics { role = Role.Button }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(16.dp), tint = Palette.Accent)
                val n = b.excepciones
                Text("$n ${if (n == 1) "excepción activa" else "excepciones activas"}", Modifier.weight(1f), style = SisyphusType.Label, color = Palette.Background)
                Text("Ver perfil ›", style = SisyphusType.LabelStrong, color = Palette.Accent)
            }
        }
        if (enParalelo > 0) {
            Text("+$enParalelo ${if (enParalelo == 1) "bloque" else "bloques"} en paralelo", style = SisyphusType.Caption, color = Palette.Primary100)
        }
    }
}

@Composable
private fun TarjetaSinBloques(alBloqueRapido: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).border(1.dp, Palette.Text100, SisyphusShapes.CardLarge)
            .padding(20.dp).testTag("sin_bloques"),
        Arrangement.spacedBy(12.dp),
    ) {
        Text("No tienes bloques hoy", style = SisyphusType.Heading, color = Palette.Text)
        Text("Empieza un bloque rápido para concentrarte ahora.", style = SisyphusType.Body, color = Palette.Text600)
        SisyphusButton("Bloque rápido", alBloqueRapido, style = ButtonStyle.Outline, size = ButtonSize.Small)
    }
}

@Composable
private fun FilaDespues(texto: String) {
    Row(Modifier.fillMaxWidth().semantics { contentDescription = texto }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_clock), null, Modifier.size(16.dp), tint = Palette.Text600)
        Text(texto, style = SisyphusType.Caption, color = Palette.Text600)
    }
}

// ── Previews: uno por estado del plan personal §4.1 ───────────────────────────────────────────────────────────

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewEnCurso() = SisyphusTheme {
    InicioScreen(EjemplosInicio.enCurso, {}, {}, {}, {})
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewBloqueRapido() = SisyphusTheme {
    InicioScreen(EjemplosInicio.bloqueRapido, {}, {}, {}, {})
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewTiempoLibre() = SisyphusTheme {
    InicioScreen(EjemplosInicio.tiempoLibre, {}, {}, {}, {})
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewSoloSiguiente() = SisyphusTheme {
    InicioScreen(EjemplosInicio.soloSiguiente, {}, {}, {}, {})
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewSinBloques() = SisyphusTheme {
    InicioScreen(EjemplosInicio.sinBloques, {}, {}, {}, {})
}

@Preview(widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun PreviewSinDatos() = SisyphusTheme {
    InicioScreen(EjemplosInicio.permisoRevocado, {}, {}, {}, {})
}
