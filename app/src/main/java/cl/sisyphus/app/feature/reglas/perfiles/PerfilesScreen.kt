package cl.sisyphus.app.feature.reglas.perfiles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*
import cl.sisyphus.app.core.designsystem.components.*
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.feature.reglas.pendientes.CambioPendienteUi
import cl.sisyphus.app.feature.reglas.pendientes.DialogoCambioProgramado
import cl.sisyphus.app.feature.reglas.pendientes.TarjetaCambioPendiente
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private val ICONOS_PERFIL = listOf(
    "escudo" to "Escudo",
    "estudio" to "Estudio",
    "luna" to "Luna",
)

private val ReglasSaver: Saver<Map<Long, RestriccionUi>, Any> = listSaver(
    save = { mapa -> mapa.entries.flatMap { (id, r) -> listOf(id, r.nivel.name, r.minutos) } },
    restore = { lista ->
        buildMap {
            var i = 0
            while (i + 2 < lista.size) {
                val id = (lista[i] as Number).toLong()
                val nivel = NivelRestriccion.valueOf(lista[i + 1] as String)
                val minutos = (lista[i + 2] as Number).toInt()
                put(id, RestriccionUi(nivel, minutos))
                i += 3
            }
        }
    },
)

/** 4.1. Ruta conectada a [Dependencias] para la pestaña Perfiles. */
@Composable
fun PerfilesRuta(contenedor: Dependencias, alEditar: (Long?) -> Unit) {
    val vm = viewModel(key = "perfiles_lista") { PerfilesViewModel(contenedor) }
    val ui by vm.estado.collectAsStateWithLifecycle()
    PerfilesContenido(ui.perfiles, ui.pendientes, alEditar, vm::cancelarPendiente)
}

/** 4.2. Ruta conectada a [Dependencias] para crear o editar un perfil. */
@Composable
fun EditorPerfilRuta(contenedor: Dependencias, perfilId: Long?, alVolver: () -> Unit) {
    val vm = viewModel(key = "editor_perfil_${perfilId ?: "nuevo"}") { PerfilesViewModel(contenedor) }
    val ui by vm.estado.collectAsStateWithLifecycle()
    val cargaPerfil by remember(vm, perfilId) {
        if (perfilId == null) flowOf<EstadoCargaPerfil>(EstadoCargaPerfil.Listo(vm.nuevoBorrador()))
        else vm.observarPerfil(perfilId)
    }.collectAsStateWithLifecycle(initialValue = EstadoCargaPerfil.Cargando)

    var saliendo by remember(perfilId) { mutableStateOf(false) }
    val volverSeguro: () -> Unit = {
        if (!saliendo) {
            saliendo = true
            alVolver()
        }
    }

    if (!ui.cargado) return

    when (val estadoCarga = cargaPerfil) {
        EstadoCargaPerfil.Cargando -> Unit
        is EstadoCargaPerfil.Listo -> {
            val inicial = estadoCarga.perfil
            if (inicial == null) {
                LaunchedEffect(Unit) { volverSeguro() }
            } else {
                EditorPerfilContenido(
                    inicial = inicial,
                    esNuevo = perfilId == null,
                    apps = ui.apps,
                    perfilesExistentes = ui.perfiles,
                    pendientes = if (perfilId == null) emptyList() else ui.pendientesPorPerfil[inicial.nombre].orEmpty(),
                    previsualizarRelajacion = { borrador -> vm.esRelajacion(inicial, borrador) },
                    alGuardar = { borrador -> vm.guardar(if (perfilId == null) null else inicial, borrador) },
                    alEliminar = { vm.eliminar(inicial.id) },
                    alCancelarPendiente = vm::cancelarPendiente,
                    alCancelarCambios = vm::cancelarCambios,
                    alVolver = volverSeguro,
                )
            }
        }
    }
}

/** 4.1. La cabecera, las pestañas y el desplazamiento pertenecen a Reglas. */
@Composable
fun PerfilesContenido(
    perfiles: List<PerfilUi>,
    pendientes: List<CambioPendienteUi>,
    alEditar: (Long?) -> Unit,
    alCancelarPendiente: (Long) -> Unit,
) {
    Text(
        "Cada bloque aplica un perfil: qué apps se permiten, cuáles se restringen y qué notificaciones pasan.",
        style = SisyphusType.Caption, color = Palette.Text600,
    )
    pendientes.forEach { pendiente ->
        TarjetaCambioPendiente(pendiente, alCancelarPendiente)
    }
    perfiles.forEach { perfil ->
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
    Spacer(Modifier.height(16.dp))
}

@Composable
fun PerfilesContenido(estado: EstadoPerfiles, alEditar: (Long?) -> Unit) {
    PerfilesContenido(estado.perfiles, estado.pendientes, alEditar, estado::cancelarPendiente)
}

/** 4.2. La hoja modifica el borrador. Solo Guardar perfil publica sus cambios. */
@Composable
fun EditorPerfil(estado: EstadoPerfiles, perfilId: Long?, alVolver: () -> Unit) {
    val inicial = remember(estado, perfilId) {
        if (perfilId == null) estado.borrador(null)
        else estado.perfiles.firstOrNull { it.id == perfilId }
    }
    if (inicial == null) {
        LaunchedEffect(Unit) { alVolver() }
        return
    }
    EditorPerfilContenido(
        inicial = inicial,
        esNuevo = perfilId == null,
        apps = estado.apps,
        perfilesExistentes = estado.perfiles,
        pendientes = if (perfilId == null) emptyList() else estado.pendientesPorPerfil[inicial.nombre].orEmpty(),
        previsualizarRelajacion = { borrador -> estado.esRelajacion(inicial, borrador) },
        alGuardar = { borrador -> estado.guardarConResultado(if (perfilId == null) null else inicial, borrador) },
        alEliminar = { estado.eliminar(inicial.id) },
        alCancelarPendiente = estado::cancelarPendiente,
        alCancelarCambios = { ids -> estado.cancelarCambios(ids) },
        alVolver = alVolver,
    )
}

@Composable
private fun EditorPerfilContenido(
    inicial: PerfilUi,
    esNuevo: Boolean,
    apps: List<AppUi>,
    perfilesExistentes: List<PerfilUi>,
    pendientes: List<CambioPendienteUi>,
    previsualizarRelajacion: suspend (PerfilUi) -> Boolean,
    alGuardar: suspend (PerfilUi) -> ResultadoGuardadoPerfil,
    alEliminar: suspend () -> ResultadoGuardadoPerfil,
    alCancelarPendiente: (Long) -> Unit,
    alCancelarCambios: suspend (List<Long>) -> Unit,
    alVolver: () -> Unit,
) {
    var nombre by rememberSaveable(inicial.id, esNuevo) { mutableStateOf(inicial.nombre) }
    var icono by rememberSaveable(inicial.id, esNuevo) { mutableStateOf(inicial.icono) }
    var favoritos by rememberSaveable(inicial.id, esNuevo) { mutableStateOf(inicial.favoritos) }
    var appsPermitidas by rememberSaveable(inicial.id, esNuevo) { mutableStateOf(inicial.appsPermitidas) }
    var reglas by rememberSaveable(inicial.id, esNuevo, stateSaver = ReglasSaver) { mutableStateOf(inicial.reglas) }

    val borrador = inicial.copy(
        nombre = nombre,
        icono = icono,
        reglas = reglas,
        favoritos = favoritos,
        appsPermitidas = appsPermitidas,
    )

    var appElegida by remember { mutableStateOf<AppUi?>(null) }
    var esRelajacion by remember { mutableStateOf(false) }
    var mostrarConfirmarEliminar by remember { mutableStateOf(false) }
    var dialogoProgramado by remember { mutableStateOf<ResultadoGuardadoPerfil.Programado?>(null) }
    var guardando by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val foco = LocalFocusManager.current
    val nombreLimpio = nombre.trim()
    val repetido = perfilesExistentes.any {
        (esNuevo || it.id != inicial.id) && it.nombre.equals(nombreLimpio, ignoreCase = true)
    }

    LaunchedEffect(esNuevo, inicial.id, reglas) {
        esRelajacion = if (esNuevo) false else previsualizarRelajacion(borrador)
    }

    BackHandler(
        enabled = appElegida == null && !mostrarConfirmarEliminar && dialogoProgramado == null,
        onBack = alVolver,
    )

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding()
                .navigationBarsPadding().imePadding(),
        ) {
            SisyphusBackTopBar(
                title = if (esNuevo) "Nuevo perfil" else "Perfil ${inicial.nombre}",
                subtitle = "Perfil de permisos",
                onBack = alVolver,
                action = if (!esNuevo && !inicial.predeterminado) "Eliminar" else null,
                onAction = if (!esNuevo && !inicial.predeterminado) {
                    {
                        foco.clearFocus()
                        mostrarConfirmarEliminar = true
                    }
                } else null,
                modifier = Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = 8.dp),
            )
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.ScreenMargin, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SisyphusTextField(
                    nombre, { nombre = it }, "Nombre",
                    Modifier.testTag("perfil-nombre"), placeholder = "Nombre del perfil",
                    errorText = if (repetido) "Ya tienes un perfil con este nombre." else null,
                )
                SelectorIconoPerfil(icono) { icono = it }
                pendientes.forEach { pendiente ->
                    TarjetaCambioPendiente(pendiente, alCancelarPendiente)
                }
                SisyphusSectionHeader("Restricción por app")
                Text("Toca una app para cambiar su nivel.", style = SisyphusType.Caption, color = Palette.Text600)
                Column {
                    apps.forEach { app ->
                        if (app.esEsencial) {
                            FilaAppEsencial(app)
                        } else {
                            FilaApp(app, borrador.restriccion(app.id)) {
                                foco.clearFocus()
                                appElegida = app
                            }
                        }
                    }
                }
                SisyphusSectionHeader("Notificaciones que pasan")
                Notificaciones(borrador, apps) { actualizado ->
                    favoritos = actualizado.favoritos
                    appsPermitidas = actualizado.appsPermitidas
                }
            }
            HorizontalDivider(color = Palette.Text100)
            Column(
                Modifier.padding(horizontal = Dimens.ScreenMargin, vertical = 12.dp),
                Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
            ) {
                if (esRelajacion) {
                    SisyphusBanner(
                        title = "Estás relajando este perfil",
                        body = "Los cambios menos restrictivos se aplicarán más adelante.",
                        icon = R.drawable.ic_hourglass,
                        modifier = Modifier.testTag("aviso_relajar_perfil"),
                    )
                }
                SisyphusButton(
                    "Guardar perfil",
                    onClick = {
                        if (guardando) return@SisyphusButton
                        guardando = true
                        scope.launch {
                            try {
                                when (val res = alGuardar(borrador.copy(nombre = nombreLimpio))) {
                                    ResultadoGuardadoPerfil.Aplicado -> alVolver()
                                    is ResultadoGuardadoPerfil.Programado -> dialogoProgramado = res
                                }
                            } finally {
                                guardando = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = nombreLimpio.isNotEmpty() && !repetido && !guardando,
                )
                Text(
                    if (esRelajacion) {
                        "Los cambios más restrictivos se aplican al instante; los menos restrictivos quedan programados."
                    } else {
                        "Se aplica a todos los bloques que usan este perfil"
                    },
                    style = SisyphusType.Caption, color = Palette.Text600, textAlign = TextAlign.Center,
                )
            }
        }

        appElegida?.let { app ->
            HojaRestriccion(
                app, nombreLimpio.ifEmpty { "Nuevo perfil" }, borrador.restriccion(app.id),
                alCerrar = { appElegida = null },
                alConfirmar = {
                    reglas = reglas + (app.id to it)
                    appElegida = null
                },
            )
        }

        if (mostrarConfirmarEliminar) {
            Box(Modifier.fillMaxSize().testTag("dialogo_eliminar_perfil"), Alignment.Center) {
                SisyphusScrim(onDismiss = { mostrarConfirmarEliminar = false })
                SisyphusDialogCard(
                    title = "¿Eliminar perfil ${inicial.nombre}?",
                    body = "Si algún bloque futuro usa este perfil, la eliminación se programará para más adelante.",
                    primaryText = "Confirmar eliminación",
                    onPrimary = {
                        mostrarConfirmarEliminar = false
                        scope.launch {
                            when (val res = alEliminar()) {
                                ResultadoGuardadoPerfil.Aplicado -> alVolver()
                                is ResultadoGuardadoPerfil.Programado -> dialogoProgramado = res
                            }
                        }
                    },
                    secondaryText = "Cancelar",
                    onSecondary = { mostrarConfirmarEliminar = false },
                )
            }
        }

        dialogoProgramado?.let { prog ->
            DialogoCambioProgramado(
                cambio = prog.primero,
                alEntendido = {
                    dialogoProgramado = null
                    alVolver()
                },
                alCancelarCambio = {
                    scope.launch {
                        alCancelarCambios(prog.ids)
                        dialogoProgramado = null
                    }
                },
            )
        }
    }
}

@Composable
private fun SelectorIconoPerfil(iconoActual: String, alElegir: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Ícono", style = SisyphusType.Label, color = Palette.Text)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ICONOS_PERFIL.forEach { (clave, etiqueta) ->
                val seleccionado = iconoActual == clave
                Row(
                    Modifier.weight(1f).clip(SisyphusShapes.Card)
                        .background(if (seleccionado) Palette.Primary50 else Palette.Background)
                        .border(
                            if (seleccionado) 2.dp else 1.dp,
                            if (seleccionado) Palette.Primary else Palette.Text100,
                            SisyphusShapes.Card,
                        )
                        .sisyphusSelectable(seleccionado, Role.RadioButton) { alElegir(clave) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(iconoDePerfil(clave)),
                        null,
                        Modifier.size(18.dp),
                        tint = if (seleccionado) Palette.Primary else Palette.Text600,
                    )
                    Text(
                        etiqueta,
                        style = if (seleccionado) SisyphusType.LabelStrong else SisyphusType.Label,
                        color = if (seleccionado) Palette.Primary else Palette.Text,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaAppMonograma(app: AppUi) {
    val fondo = when (app.sigla) {
        "IG" -> Palette.Accent
        "TT" -> Palette.Secondary
        "X" -> Palette.Text100
        else -> Palette.Primary
    }
    Box(
        Modifier.size(40.dp).background(fondo, SisyphusShapes.AppIcon).clearAndSetSemantics {},
        Alignment.Center,
    ) {
        val tinta = if (fondo == Palette.Accent || fondo == Palette.Text100) Palette.Text else Palette.Background
        Text(app.sigla, style = SisyphusType.BodyStrong, color = tinta)
    }
}

@Composable
private fun FilaAppEsencial(app: AppUi) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("perfil-app-${app.id}")
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilaAppMonograma(app)
        Column(Modifier.weight(1f).padding(start = 4.dp), Arrangement.spacedBy(2.dp)) {
            Text(app.nombre, style = SisyphusType.BodyStrong)
            Text(app.categoria, style = SisyphusType.Caption, color = Palette.Text600)
        }
        SisyphusChip("Esencial · siempre permitida", tone = ChipTone.Neutral, emphasis = ChipEmphasis.Outline)
    }
}

@Composable
private fun FilaApp(app: AppUi, regla: RestriccionUi, alTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("perfil-app-${app.id}")
            .sisyphusClickable(role = Role.Button, onClick = alTocar).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilaAppMonograma(app)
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
                "Bloqueo total", tone = ChipTone.Secondary,
                emphasis = ChipEmphasis.Solid, icon = R.drawable.ic_lock,
            )
        }
        RowChevron()
    }
}

@Composable
private fun Notificaciones(perfil: PerfilUi, apps: List<AppUi>, alCambiar: (PerfilUi) -> Unit) {
    val permitidas = apps.filter { it.esEsencial || perfil.restriccion(it.id).nivel == NivelRestriccion.PERMITIDA }
    val cambiarFavoritos: (Boolean) -> Unit = { alCambiar(perfil.copy(favoritos = it)) }
    val cambiarApps: (Boolean) -> Unit = { alCambiar(perfil.copy(appsPermitidas = it)) }
    Column {
        SisyphusListRow("Llamadas", subtitle = "Siempre pasan", leadingIcon = R.drawable.ic_phone)
        SisyphusListRow(
            "Contactos favoritos",
            Modifier.testTag("perfil-favoritos").toggleable(
                perfil.favoritos, role = Role.Switch, onValueChange = cambiarFavoritos,
            ),
            subtitle = "Mensajes de tus favoritos", leadingIcon = R.drawable.ic_message,
        ) { SisyphusToggle(perfil.favoritos, cambiarFavoritos, Modifier.clearAndSetSemantics {}) }
        SisyphusListRow(
            "Apps permitidas",
            Modifier.testTag("perfil-apps-permitidas").toggleable(
                perfil.appsPermitidas, role = Role.Switch, onValueChange = cambiarApps,
            ),
            subtitle = permitidas.joinToString { it.nombre }.ifEmpty { "Ninguna app permitida" },
            leadingIcon = R.drawable.ic_check_circle,
        ) { SisyphusToggle(perfil.appsPermitidas, cambiarApps, Modifier.clearAndSetSemantics {}) }
        SisyphusListRow(
            "Todas las demás", subtitle = "Se silencian durante el bloque", leadingIcon = R.drawable.ic_bell_off,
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
