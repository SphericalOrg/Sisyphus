package cl.sisyphus.app.feature.intervenciones

import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.ButtonSize
import cl.sisyphus.app.core.designsystem.components.ButtonStyle
import cl.sisyphus.app.core.designsystem.components.ChipEmphasis
import cl.sisyphus.app.core.designsystem.components.ChipTone
import cl.sisyphus.app.core.designsystem.components.SisyphusButton
import cl.sisyphus.app.core.designsystem.components.SisyphusChip

/** Usa iconos claros sobre el fondo oscuro y restaura el estilo al salir. */
@Composable
internal fun BarrasSobreFondoOscuro() {
    val ventana = LocalActivity.current?.window ?: return
    DisposableEffect(ventana) {
        val barras = WindowCompat.getInsetsController(ventana, ventana.decorView)
        val estado = barras.isAppearanceLightStatusBars
        val navegacion = barras.isAppearanceLightNavigationBars
        barras.isAppearanceLightStatusBars = false
        barras.isAppearanceLightNavigationBars = false
        onDispose {
            barras.isAppearanceLightStatusBars = estado
            barras.isAppearanceLightNavigationBars = navegacion
        }
    }
}

@Composable
internal fun IconoIntervencion(@DrawableRes recurso: Int, tamano: Dp) {
    Image(painterResource(recurso), null, Modifier.size(tamano))
}

/** El fondo cubre la ventana. Solo el contenido respeta las barras del sistema y el teclado. */
@Composable
internal fun Intervencion(
    @DrawableRes rocky: Int,
    titulo: String,
    mensaje: String,
    estado: @Composable () -> Unit = {},
    detalle: @Composable () -> Unit,
    acciones: @Composable ColumnScope.() -> Unit,
) {
    BarrasSobreFondoOscuro()
    Column(Modifier.fillMaxSize().background(Palette.Secondary).safeDrawingPadding()) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(horizontal = 24.dp).padding(top = 22.dp, bottom = 36.dp),
                Arrangement.SpaceBetween,
            ) {
                Column(
                    Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(28.8.dp).background(Palette.Background, RoundedCornerShape(8.dp)),
                            Alignment.Center,
                        ) { IconoIntervencion(R.drawable.demo_marca, 17.6.dp) }
                        Text("Sisyphus", style = SisyphusType.ButtonLg, color = Palette.Background)
                    }
                    Image(
                        painterResource(rocky), null,
                        Modifier.height(if (rocky == R.drawable.demo_rocky_mini) 80.dp else 112.dp),
                    )
                    estado()
                    Text(titulo, style = SisyphusType.Title, color = Palette.Background, textAlign = TextAlign.Center)
                    Text(mensaje, style = SisyphusType.Body, color = Palette.Primary100, textAlign = TextAlign.Center)
                    detalle()
                }
                Column(
                    Modifier.fillMaxWidth().padding(top = 24.dp),
                    Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally, content = acciones,
                )
            }
        }
    }
}

internal enum class TipoBloqueo { Horario, LimiteDiario, Estricto }

internal data class BloqueoUi(
    val tipo: TipoBloqueo,
    val titulo: String,
    val mensaje: String,
    val detalle: String,
    val disponibilidad: String? = null,
)

@Composable
internal fun BloqueoScreen(
    bloqueo: BloqueoUi,
    alVolver: () -> Unit,
    alVerDetalle: (() -> Unit)? = null,
) {
    val limite = bloqueo.tipo == TipoBloqueo.LimiteDiario
    Intervencion(
        rocky = R.drawable.demo_rocky_dormido,
        titulo = bloqueo.titulo,
        mensaje = bloqueo.mensaje,
        estado = {
            SisyphusChip(
                when (bloqueo.tipo) {
                    TipoBloqueo.Horario -> "Bloqueada"
                    TipoBloqueo.LimiteDiario -> "Límite alcanzado"
                    TipoBloqueo.Estricto -> "Modo estricto"
                },
                tone = ChipTone.Accent, emphasis = ChipEmphasis.Solid,
                icon = if (limite) R.drawable.demo_limite else R.drawable.demo_bloqueada,
            )
        },
        detalle = {
            Column(
                Modifier.fillMaxWidth().background(Palette.Secondary700, SisyphusShapes.Card).padding(16.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconoIntervencion(if (limite) R.drawable.demo_temporizador else R.drawable.demo_reloj, 20.dp)
                    Text(bloqueo.detalle, style = SisyphusType.Body, color = Palette.Background)
                }
                bloqueo.disponibilidad?.let { disponibilidad ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconoIntervencion(R.drawable.demo_disponible, 20.dp)
                        Text(disponibilidad, style = SisyphusType.BodyStrong, color = Palette.Background)
                    }
                }
            }
        },
    ) {
        SisyphusButton("Volver al teléfono", alVolver, Modifier.fillMaxWidth(), style = ButtonStyle.Accent)
        if (alVerDetalle != null) {
            SisyphusButton(
                when (bloqueo.tipo) {
                    TipoBloqueo.Horario -> "Ver mi calendario"
                    TipoBloqueo.LimiteDiario -> "Ver mis límites"
                    TipoBloqueo.Estricto -> "Ver mis reglas"
                },
                alVerDetalle, style = ButtonStyle.Ghost, size = ButtonSize.Small, onDark = true,
                leadingIcon = if (bloqueo.tipo == TipoBloqueo.Horario) R.drawable.demo_calendario else R.drawable.demo_escudo,
            )
        }
    }
}
