package cl.sisyphus.app.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusListRow
import cl.sisyphus.app.core.model.EstadoRocky
import cl.sisyphus.app.feature.progreso.MontanaRocky

@Composable
internal fun Bienvenida(alAvanzar: () -> Unit, alElegirPagina: (Int) -> Unit) {
    PantallaIntroduccion(0, "Siguiente", alAvanzar, alElegirPagina) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).clip(SisyphusShapes.AppIcon).background(Palette.Primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.figma_sisyphus_marca), null,
                    Modifier.size(22.dp), tint = Palette.Background,
                )
            }
            Text("Sisyphus", style = SisyphusType.Title, color = Palette.Text)
        }
        MontanaRocky(EstadoRocky.EN_LA_BASE, Modifier.clip(SisyphusShapes.CardLarge))
        EncabezadoIntroduccion(
            "Tú pones las reglas.\nSisyphus las cumple.",
            "Bloquea tus apps según tu calendario y tus límites diarios. Decides antes, no en el momento.",
        )
    }
}

@Composable
internal fun ComoFunciona(alAvanzar: () -> Unit, alElegirPagina: (Int) -> Unit) {
    PantallaIntroduccion(1, "Siguiente", alAvanzar, alElegirPagina) {
        EncabezadoIntroduccion(
            "Así funciona",
            "Tres ideas simples para usar menos el celular sin pensarlo en el momento.",
        )
        Column(
            Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge).background(Palette.Text50)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SisyphusListRow(
                "Bloques desde tu calendario",
                subtitle = "Cuando empieza un evento, se aplica su perfil de permisos. Tú no activas nada.",
                leadingIcon = R.drawable.ic_calendar,
            )
            SisyphusListRow(
                "Límites diarios por app",
                subtitle = "Por ejemplo, 1 h de Instagram al día. 0 h significa siempre bloqueada.",
                leadingIcon = R.drawable.figma_temporizador,
            )
            SisyphusListRow(
                "Sin atajos en el momento",
                subtitle = "Si relajas una regla, el cambio se aplica al día siguiente.",
                leadingIcon = R.drawable.ic_shield,
            )
        }
    }
}

@Composable
internal fun ConoceARocky(alAvanzar: () -> Unit, alElegirPagina: (Int) -> Unit) {
    PantallaIntroduccion(2, "Empezar", alAvanzar, alElegirPagina, separacion = 20.dp) {
        EncabezadoIntroduccion("Conoce a Rocky", "Rocky es tu roca y sube la montaña contigo. Nunca se rinde.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimoRocky(R.drawable.figma_rocky_sube, "Sube", "Cuando cumples tus bloques y límites.", Modifier.weight(1f))
                AnimoRocky(R.drawable.figma_rocky_resbala, "Resbala", "Cuando usas tus apps restringidas.", Modifier.weight(1f))
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimoRocky(R.drawable.figma_rocky_base, "Vuelve a la base", "Si se corta tu racha.", Modifier.weight(1f))
                AnimoRocky(R.drawable.figma_rocky_alto, "Llega alto", "Si mantienes tu racha.", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PantallaIntroduccion(
    pagina: Int,
    accion: String,
    alAvanzar: () -> Unit,
    alElegirPagina: (Int) -> Unit,
    separacion: Dp = 24.dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin).padding(top = 48.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(separacion),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = contenido,
        )
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Dimens.ScreenMargin).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { indice ->
                    val activa = indice == pagina
                    Box(
                        Modifier.size(if (activa) 26.dp else 14.dp, 48.dp)
                            .selectable(activa, role = Role.Tab, onClick = { alElegirPagina(indice) })
                            .semantics { contentDescription = "Página ${indice + 1} de 3" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(if (activa) 20.dp else 8.dp, 8.dp).clip(SisyphusShapes.Pill)
                                .background(if (activa) Palette.Primary else Palette.Text200),
                        )
                    }
                }
            }
            SisyphusButton(accion, alAvanzar, Modifier.fillMaxWidth(), trailingIcon = R.drawable.figma_flecha)
        }
    }
}

@Composable
private fun EncabezadoIntroduccion(titulo: String, descripcion: String) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Text(titulo, style = SisyphusType.Display, color = Palette.Text, textAlign = TextAlign.Center)
        Text(descripcion, style = SisyphusType.Body, color = Palette.Text600, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AnimoRocky(imagen: Int, titulo: String, descripcion: String, modifier: Modifier) {
    Column(
        modifier.fillMaxHeight().clip(SisyphusShapes.Card).background(Palette.Text50)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(imagen), null, Modifier.size(96.dp, 80.dp))
        Text(titulo, style = SisyphusType.BodyStrong, color = Palette.Text, textAlign = TextAlign.Center)
        Text(descripcion, style = SisyphusType.Caption, color = Palette.Text600, textAlign = TextAlign.Center)
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewBienvenida() = SisyphusTheme { Bienvenida({}, {}) }

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewComoFunciona() = SisyphusTheme { ComoFunciona({}, {}) }

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewConoceARocky() = SisyphusTheme { ConoceARocky({}, {}) }
