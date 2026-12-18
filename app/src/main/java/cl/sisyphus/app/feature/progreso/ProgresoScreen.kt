package cl.sisyphus.app.feature.progreso

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.DayState
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.SisyphusChip
import cl.sisyphus.app.core.designsystem.components.SisyphusDayIndicator
import cl.sisyphus.app.core.designsystem.components.SisyphusLargeTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusSectionHeader
import cl.sisyphus.app.core.designsystem.components.SisyphusTabScreen
import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.demo.FilaAppDemo
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional

@Composable
internal fun ProgresoScreen(estado: EstadoGamificacion, alSeleccionarPestana: (MainTab) -> Unit) {
    SisyphusTabScreen(
        MainTab.Progreso,
        alSeleccionarPestana,
        topBar = { SisyphusLargeTopBar("Progreso", Modifier.padding(top = 24.dp), subtitle = "Esta semana") },
    ) {
        TarjetaRocky(estado)
        RachaSemanal(estado)
        UsoPorDia()
        UsoPorApp(alVerLimites = { alSeleccionarPestana(MainTab.Reglas) })
    }
}

@Composable
private fun RachaSemanal(estado: EstadoGamificacion) {
    Column(
        Modifier.fillMaxWidth().border(1.dp, Palette.Text100, SisyphusShapes.CardLarge).padding(16.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(SisyphusShapes.ButtonSmall).background(Palette.Accent50),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.figma_racha), null, Modifier.size(20.dp), tint = Palette.Accent700)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val unidades = if (estado.rachaActual == 1) "día" else "días"
                val unidadesMejor = if (estado.rachaMaxima == 1) "día" else "días"
                Text("${estado.rachaActual} $unidades de racha", style = SisyphusType.Heading, color = Palette.Text)
                Text("Mejor racha: ${estado.rachaMaxima} $unidadesMejor", style = SisyphusType.Caption, color = Palette.Text600)
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            DatosFigma.semanaProgreso.forEachIndexed { indice, uso ->
                val estadoDia = when (indice) {
                    0 -> DayState.Missed
                    DatosFigma.semanaProgreso.lastIndex -> DayState.Today
                    else -> DayState.Done
                }
                val descripcion = when (estadoDia) {
                    DayState.Missed -> "${uso.dia}, sin objetivo cumplido"
                    DayState.Today -> "Hoy, en curso"
                    else -> "${uso.dia}, objetivo cumplido"
                }
                SisyphusDayIndicator(
                    uso.dia, estadoDia, Modifier.clearAndSetSemantics { contentDescription = descripcion },
                )
            }
        }
    }
}

@Composable
private fun UsoPorDia() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SisyphusSectionHeader("Uso por día")
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Leyenda("Apps restringidas", Palette.Primary)
                Leyenda("Hoy", Palette.Accent)
            }
            Tendencia(DatosFigma.reduccionUsoSemanal, baja = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.fillMaxWidth().height(120.dp)) {
                Column(Modifier.matchParentSize(), Arrangement.SpaceBetween) {
                    repeat(3) { HorizontalDivider(color = Palette.Text100) }
                }
                Row(Modifier.matchParentSize(), verticalAlignment = Alignment.Bottom) {
                    DatosFigma.semanaProgreso.forEach { dia ->
                        Box(
                            Modifier.weight(1f).clearAndSetSemantics {
                                contentDescription = "${dia.dia}, ${dia.minutos} minutos"
                            },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                Modifier.width(24.dp)
                                    .height(dia.minutos.dp).clip(RoundedCornerShape(6.dp, 6.dp, 2.dp, 2.dp))
                                    .background(if (dia.dia == "Hoy") Palette.Accent else Palette.Primary),
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                DatosFigma.semanaProgreso.forEach { dia ->
                    val hoy = dia.dia == "Hoy"
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            dia.dia, style = if (hoy) SisyphusType.CaptionStrong else SisyphusType.Caption,
                            color = if (hoy) Palette.Primary else Palette.Text600,
                        )
                    }
                }
            }
        }
        Text(
            "Tiempo diario en apps restringidas durante los últimos 7 días.",
            style = SisyphusType.Caption,
            color = Palette.Text600,
        )
    }
}

@Composable
private fun Leyenda(texto: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(texto, style = SisyphusType.Caption, color = Palette.Text600)
    }
}

@Composable
private fun Tendencia(porcentaje: String, baja: Boolean) {
    val descripcion = if (baja) "Disminución del $porcentaje" else "Aumento del $porcentaje"
    SisyphusChip(
        porcentaje,
        Modifier.clearAndSetSemantics { contentDescription = descripcion },
        tone = if (baja) ChipTone.Primary else ChipTone.Accent,
        icon = if (baja) R.drawable.figma_tendencia_baja else R.drawable.figma_tendencia_sube,
    )
}

@Composable
private fun UsoPorApp(alVerLimites: () -> Unit) {
    Column(Modifier.padding(bottom = 16.dp)) {
        SisyphusSectionHeader("Uso por app", action = "Ver límites", onAction = alVerLimites)
        DatosFigma.usoPorAppProgreso.forEach { (app, detalle, tendencia, baja) ->
            FilaAppDemo(app, detalle) {
                tendencia?.let { Tendencia(it, baja) }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun PreviewProgreso() = SisyphusTheme { ProgresoScreen(GamificacionProvisional.EstadoInicial, {}) }
