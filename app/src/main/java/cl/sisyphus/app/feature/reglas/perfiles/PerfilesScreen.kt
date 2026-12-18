package cl.sisyphus.app.feature.reglas.perfiles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.demo.DatosFigma

/** 4.1. La cabecera, las pestañas y el desplazamiento pertenecen a Reglas. */
@Composable
fun PerfilesContenido(estado: EstadoPerfiles, alEditar: (Long?) -> Unit) {
    Text(
        "Cada bloque aplica un perfil: qué apps se permiten, cuáles se restringen y qué notificaciones pasan.",
        style = SisyphusType.Caption, color = Palette.Text600,
    )
    estado.perfiles.forEach { perfil ->
        Row(
            Modifier.fillMaxWidth().clip(SisyphusShapes.CardLarge)
                .border(1.dp, Palette.Text100, SisyphusShapes.CardLarge)
                .sisyphusClickable(role = Role.Button) { alEditar(perfil.id) }.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fondo = if (perfil.predeterminado) Palette.Text100 else Palette.Primary50
            val tinta = when (perfil.icono) {
                "estudio" -> Palette.Primary
                "luna" -> Palette.Secondary
                else -> Palette.Text
            }
            Box(Modifier.size(44.dp).background(fondo, SisyphusShapes.IconButtonL), Alignment.Center) {
                Icon(painterResource(iconoDePerfil(perfil.icono)), null, Modifier.size(22.dp), tint = tinta)
            }
            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                Text(perfil.nombre, style = SisyphusType.Heading)
                Text(perfil.resumen, style = SisyphusType.Caption, color = Palette.Text600)
                if (perfil.predeterminado) SisyphusChip("Predeterminado", tone = ChipTone.Neutral)
            }
            RowChevron()
        }
    }
    SisyphusButton(
        "Nuevo perfil", { alEditar(null) }, Modifier.fillMaxWidth(), style = ButtonStyle.Outline,
        leadingIcon = R.drawable.ic_add,
    )
}

/** 4.2. La hoja modifica el borrador. Solo Guardar perfil publica sus cambios. */
@Composable
fun EditorPerfil(estado: EstadoPerfiles, perfilId: Long?, alVolver: () -> Unit) {
    val inicial = remember(estado, perfilId) { estado.borrador(perfilId) }
    var perfil by remember(inicial) { mutableStateOf(inicial) }
    var appElegida by remember(inicial) { mutableStateOf<AppUi?>(null) }
    val foco = LocalFocusManager.current
    val nombre = perfil.nombre.trim()
    val repetido = estado.perfiles.any { it.id != perfilId && it.nombre.equals(nombre, ignoreCase = true) }

    BackHandler(enabled = appElegida == null, onBack = alVolver)
    Column(
        Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding()
            .navigationBarsPadding().imePadding(),
    ) {
        SisyphusBackTopBar(
            title = if (perfilId == null) "Nuevo perfil" else "Perfil ${inicial.nombre}",
            subtitle = "Perfil de permisos", onBack = alVolver,
            modifier = Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = 8.dp),
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            SisyphusTextField(
                perfil.nombre, { perfil = perfil.copy(nombre = it) }, "Nombre",
                Modifier.testTag("perfil-nombre"), placeholder = "Nombre del perfil",
                errorText = if (repetido) "Ya tienes un perfil con este nombre." else null,
            )
            SisyphusSectionHeader("Restricción por app")
            Text("Toca una app para cambiar su nivel.", style = SisyphusType.Caption, color = Palette.Text600)
            Column {
                estado.apps.forEach { app ->
                    FilaApp(app, perfil.restriccion(app.id)) {
                        foco.clearFocus()
                        appElegida = app
                    }
                }
            }
            SisyphusSectionHeader("Notificaciones que pasan")
            Notificaciones(perfil, estado.apps) { perfil = it }
        }
        HorizontalDivider(color = Palette.Text100)
        Column(
            Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = 12.dp),
            Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
        ) {
            SisyphusButton(
                "Guardar perfil",
                onClick = {
                    estado.guardar(perfil.copy(nombre = nombre))
                    alVolver()
                },
                modifier = Modifier.fillMaxWidth(), enabled = nombre.isNotEmpty() && !repetido,
            )
            Text(
                "Se aplica a todos los bloques que usan este perfil",
                style = SisyphusType.Caption, color = Palette.Text600, textAlign = TextAlign.Center,
            )
        }
    }
    appElegida?.let { app ->
        HojaRestriccion(
            app, nombre.ifEmpty { "Nuevo perfil" }, perfil.restriccion(app.id),
            alCerrar = { appElegida = null },
            alConfirmar = {
                perfil = perfil.copy(reglas = perfil.reglas + (app.id to it))
                appElegida = null
            },
        )
    }
}

@Composable
private fun FilaApp(app: AppUi, regla: RestriccionUi, alTocar: () -> Unit) {
    val fondo = when (app.sigla) {
        "IG" -> Palette.Accent
        "TT" -> Palette.Secondary
        "X" -> Palette.Text100
        else -> Palette.Primary
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = Dimens.ListRowMin).testTag("perfil-app-${app.id}")
            .sisyphusClickable(role = Role.Button, onClick = alTocar).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(fondo, SisyphusShapes.AppIcon).clearAndSetSemantics {},
            Alignment.Center,
        ) {
            val tinta = if (fondo == Palette.Accent || fondo == Palette.Text100) Palette.Text else Palette.Background
            Text(app.sigla, style = SisyphusType.BodyStrong, color = tinta)
        }
        Column(Modifier.weight(1f).padding(start = 4.dp), Arrangement.spacedBy(2.dp)) {
            Text(app.nombre, style = SisyphusType.BodyStrong)
            Text(app.categoria, style = SisyphusType.Caption, color = Palette.Text600)
        }
        when (regla.nivel) {
            NivelRestriccion.PERMITIDA -> SisyphusChip(
                "Permitida", tone = ChipTone.Neutral, emphasis = ChipEmphasis.Outline,
            )
            NivelRestriccion.FRICCION -> SisyphusChip("Fricción")
            NivelRestriccion.LIMITE_TIEMPO -> SisyphusChip("Límite ${regla.minutos} min", tone = ChipTone.Accent)
            NivelRestriccion.BLOQUEO_TOTAL -> SisyphusChip(
                "Bloqueo total", tone = ChipTone.Secondary, emphasis = ChipEmphasis.Solid, icon = R.drawable.ic_lock,
            )
        }
        RowChevron()
    }
}

@Composable
private fun Notificaciones(perfil: PerfilUi, apps: List<AppUi>, alCambiar: (PerfilUi) -> Unit) {
    val permitidas = apps.filter { perfil.restriccion(it.id).nivel == NivelRestriccion.PERMITIDA }
    val cambiarFavoritos: (Boolean) -> Unit = { alCambiar(perfil.copy(favoritos = it)) }
    val cambiarApps: (Boolean) -> Unit = { alCambiar(perfil.copy(appsPermitidas = it)) }
    Column {
        SisyphusListRow("Llamadas", subtitle = "Siempre pasan", leadingIcon = R.drawable.jun_phone)
        SisyphusListRow(
            "Contactos favoritos",
            Modifier.testTag("perfil-favoritos").toggleable(
                perfil.favoritos, role = Role.Switch, onValueChange = cambiarFavoritos,
            ),
            subtitle = "Mensajes de tus favoritos", leadingIcon = R.drawable.jun_message,
        ) { SisyphusToggle(perfil.favoritos, cambiarFavoritos, Modifier.clearAndSetSemantics {}) }
        SisyphusListRow(
            "Apps permitidas",
            Modifier.testTag("perfil-apps-permitidas").toggleable(
                perfil.appsPermitidas, role = Role.Switch, onValueChange = cambiarApps,
            ),
            subtitle = permitidas.joinToString { it.nombre }.ifEmpty { "Ninguna app permitida" },
            leadingIcon = R.drawable.jun_check_circle,
        ) { SisyphusToggle(perfil.appsPermitidas, cambiarApps, Modifier.clearAndSetSemantics {}) }
        SisyphusListRow(
            "Todas las demás", subtitle = "Se silencian durante el bloque", leadingIcon = R.drawable.jun_bell_off,
        )
    }
}

@Preview(name = "4.1 · Perfiles", widthDp = 360, heightDp = 800)
@Composable
private fun VistaPerfiles() {
    SisyphusTheme {
        SisyphusTabScreen(
            MainTab.Reglas, {},
            topBar = { SisyphusLargeTopBar("Reglas", subtitle = "Perfiles y límites") },
        ) {
            SisyphusSegmentedControl(listOf("Perfiles", "Límites"), 0, {})
            PerfilesContenido(remember { EstadoPerfiles() }) {}
        }
    }
}

@Preview(name = "4.2 · Editor de perfil", widthDp = 360, heightDp = 800)
@Composable
private fun VistaEditorPerfil() {
    SisyphusTheme {
        // La maqueta muestra una configuración posible, distinta de la inicial de la demo.
        val estado = remember {
            EstadoPerfiles().apply {
                val perfil = borrador(DatosFigma.PERFIL_ESTUDIO)
                val reglas = perfil.reglas + mapOf(
                    DatosFigma.INSTAGRAM to RestriccionUi(NivelRestriccion.FRICCION),
                    DatosFigma.YOUTUBE to RestriccionUi(NivelRestriccion.LIMITE_TIEMPO, 15),
                    DatosFigma.X to RestriccionUi(NivelRestriccion.BLOQUEO_TOTAL),
                )
                guardar(perfil.copy(reglas = reglas))
            }
        }
        EditorPerfil(estado, DatosFigma.PERFIL_ESTUDIO) {}
    }
}
