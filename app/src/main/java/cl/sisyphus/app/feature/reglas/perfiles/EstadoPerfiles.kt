package cl.sisyphus.app.feature.reglas.perfiles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.sisyphus.app.core.model.AppInfo
import cl.sisyphus.app.core.model.CambioPendiente
import cl.sisyphus.app.core.model.CambioPropuesto
import cl.sisyphus.app.core.model.EntidadCambio
import cl.sisyphus.app.core.model.NivelRestriccion
import cl.sisyphus.app.core.model.OperacionCambio
import cl.sisyphus.app.core.model.PerfilResumen
import cl.sisyphus.app.core.model.ReglaApp
import cl.sisyphus.app.core.model.ResultadoPropuesta
import cl.sisyphus.app.demo.ContenedorDemo
import cl.sisyphus.app.demo.DatosFigma
import cl.sisyphus.app.di.Dependencias
import cl.sisyphus.app.domain.perfiles.AplicadorPerfil
import cl.sisyphus.app.domain.perfiles.AplicadorPerfilApp
import cl.sisyphus.app.feature.reglas.pendientes.CambioPendienteUi
import cl.sisyphus.app.feature.reglas.pendientes.aUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

data class AppUi(
    val id: Long,
    val nombre: String,
    val sigla: String,
    val categoria: String,
    val esEsencial: Boolean = false,
)

data class RestriccionUi(val nivel: NivelRestriccion, val minutos: Int = 15)

data class PerfilUi(
    val id: Long,
    val nombre: String,
    val icono: String,
    val predeterminado: Boolean,
    val reglas: Map<Long, RestriccionUi>,
    val favoritos: Boolean,
    val appsPermitidas: Boolean,
    val nivelPorDefecto: NivelRestriccion = NivelRestriccion.PERMITIDA,
) {
    fun restriccion(appId: Long): RestriccionUi = reglas[appId] ?: RestriccionUi(nivelPorDefecto)

    val resumen: String
        get() = PerfilResumen(
            id = id,
            nombre = nombre,
            icono = icono,
            nivelPorDefecto = nivelPorDefecto,
            appsBloqueadas = reglas.values.count { it.nivel == NivelRestriccion.BLOQUEO_TOTAL },
            appsConLimite = reglas.values.count { it.nivel == NivelRestriccion.LIMITE_TIEMPO },
            appsConFriccion = reglas.values.count { it.nivel == NivelRestriccion.FRICCION },
            notifPorDefecto = appsPermitidas,
        ).descripcionResumen(predeterminado)
}

/** Texto de resumen compartido entre la pestaña Perfiles y la hoja Bloque rápido. */
fun PerfilResumen.descripcionResumen(predeterminado: Boolean = false): String {
    if (nivelPorDefecto == NivelRestriccion.BLOQUEO_TOTAL &&
        appsBloqueadas == 0 &&
        appsConLimite == 0 &&
        appsConFriccion == 0
    ) {
        return "Todas bloqueadas"
    }
    return buildList {
        if (appsBloqueadas > 0) add(if (appsBloqueadas == 1) "1 app bloqueada" else "$appsBloqueadas apps bloqueadas")
        if (appsConLimite > 0) add("$appsConLimite con límite")
        if (appsConFriccion > 0) add("$appsConFriccion con fricción")
    }.joinToString(" · ").ifEmpty {
        if (predeterminado) "Se usa en eventos sin perfil" else "Todas las apps permitidas"
    }
}

private val SIGLAS_CONOCIDAS = mapOf(
    "com.instagram.android" to "IG",
    "com.zhiliaoapp.musically" to "TT",
    "com.google.android.youtube" to "YT",
    "com.twitter.android" to "X",
    "com.whatsapp" to "WA",
    "com.android.chrome" to "CH",
    "com.google.android.apps.docs.editors.docs" to "GD",
)

internal fun AppInfo.aUi(): AppUi {
    val sigla = SIGLAS_CONOCIDAS[paquete] ?: run {
        val palabras = nombre.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (palabras.size >= 2) {
            "${palabras[0].first()}${palabras[1].first()}".uppercase()
        } else {
            nombre.trim().take(2).uppercase()
        }
    }
    return AppUi(
        id = id,
        nombre = nombre,
        sigla = sigla,
        categoria = categoria ?: "Otras",
        esEsencial = esEsencial,
    )
}

internal fun PerfilResumen.aUi(
    predeterminado: Boolean,
    reglas: Map<Long, ReglaApp>,
    favoritos: Boolean,
    appsEsenciales: Set<Long> = emptySet(),
): PerfilUi = PerfilUi(
    id = id,
    nombre = nombre,
    icono = icono,
    predeterminado = predeterminado,
    reglas = reglas
        .filterKeys { it !in appsEsenciales }
        .mapValues { (_, r) -> RestriccionUi(r.nivel, (r.limiteMinutos ?: 15).coerceIn(5, 240)) },
    favoritos = favoritos,
    appsPermitidas = notifPorDefecto,
    nivelPorDefecto = nivelPorDefecto,
)

private fun Map<Long, RestriccionUi>.aReglasApp(appsEsenciales: Set<Long>): Map<Long, ReglaApp> =
    filterKeys { it !in appsEsenciales }
        .mapValues { (appId, r) ->
            ReglaApp(
                aplicacionId = appId,
                nivel = r.nivel,
                limiteMinutos = if (r.nivel == NivelRestriccion.LIMITE_TIEMPO) r.minutos.coerceIn(5, 240) else null,
                tipoFriccion = null,
            )
        }

/**
 * Construye las propuestas de cambio por app entre [inicial] y [borrador].
 * Cuando una app entra a `LIMITE_TIEMPO` o cambia su límite en minutos, propone `CAMPO_LIMITE`
 * antes de `CAMPO_NIVEL` para que `limiteMinutos` quede poblado antes de activar el nivel.
 */
internal fun propuestasDeEdicion(
    inicial: PerfilUi,
    borrador: PerfilUi,
    apps: List<AppUi>,
): List<CambioPropuesto> = buildList {
    apps.forEach { app ->
        if (app.esEsencial) return@forEach
        val actual = inicial.restriccion(app.id)
        val nuevo = borrador.restriccion(app.id)
        val nivelCambio = nuevo.nivel != actual.nivel
        val cambioMinutos = nuevo.nivel == NivelRestriccion.LIMITE_TIEMPO &&
            (nivelCambio || nuevo.minutos != actual.minutos)
        if (cambioMinutos) {
            add(
                CambioPropuesto(
                    entidad = EntidadCambio.PERFIL_APP,
                    operacion = OperacionCambio.MODIFICAR,
                    campo = AplicadorPerfilApp.CAMPO_LIMITE,
                    valorNuevo = nuevo.minutos.coerceIn(5, 240).toString(),
                    perfilId = inicial.id,
                    aplicacionId = app.id,
                ),
            )
        }
        if (nivelCambio) {
            add(
                CambioPropuesto(
                    entidad = EntidadCambio.PERFIL_APP,
                    operacion = OperacionCambio.MODIFICAR,
                    campo = AplicadorPerfilApp.CAMPO_NIVEL,
                    valorNuevo = nuevo.nivel.name,
                    perfilId = inicial.id,
                    aplicacionId = app.id,
                ),
            )
        }
    }
}

sealed interface ResultadoGuardadoPerfil {
    data object Aplicado : ResultadoGuardadoPerfil
    data class Programado(val primero: CambioPendienteUi, val ids: List<Long>) : ResultadoGuardadoPerfil
}

sealed interface EstadoCargaPerfil {
    data object Cargando : EstadoCargaPerfil
    data class Listo(val perfil: PerfilUi?) : EstadoCargaPerfil
}

data class PerfilesUiState(
    val perfiles: List<PerfilUi> = emptyList(),
    val apps: List<AppUi> = emptyList(),
    val predeterminadoId: Long? = null,
    val pendientes: List<CambioPendienteUi> = emptyList(),
    val pendientesPorPerfil: Map<String, List<CambioPendienteUi>> = emptyMap(),
    val favoritos: Map<Long, Boolean> = emptyMap(),
    val cargado: Boolean = false,
)

private fun CambioPendiente.esDePerfil(): Boolean =
    entidad == EntidadCambio.PERFIL || entidad == EntidadCambio.PERFIL_APP

private suspend fun ejecutarGuardadoPerfil(
    dependencias: Dependencias,
    inicial: PerfilUi?,
    borrador: PerfilUi,
    apps: List<AppUi>,
): ResultadoGuardadoPerfil {
    val nombreLimpio = borrador.nombre.trim()
    val esenciales = apps.filter { it.esEsencial }.map { it.id }.toSet()
    if (inicial == null) {
        dependencias.perfiles.crearPerfil(
            nombre = nombreLimpio,
            icono = borrador.icono,
            nivelPorDefecto = borrador.nivelPorDefecto,
            notifPorDefecto = borrador.appsPermitidas,
            reglas = borrador.reglas.aReglasApp(esenciales),
            favoritos = borrador.favoritos,
        )
        return ResultadoGuardadoPerfil.Aplicado
    }
    dependencias.perfiles.actualizarMetadatos(
        id = inicial.id,
        nombre = nombreLimpio,
        icono = borrador.icono,
        notifPorDefecto = borrador.appsPermitidas,
        favoritos = borrador.favoritos,
    )
    val programados = mutableListOf<ResultadoPropuesta.Programado>()
    propuestasDeEdicion(inicial, borrador, apps).forEach { cambio ->
        val res = dependencias.gestorCambios.proponer(cambio)
        if (res is ResultadoPropuesta.Programado) programados += res
    }
    return resolverResultadoProgramado(dependencias, programados)
}

private suspend fun ejecutarEliminacionPerfil(
    dependencias: Dependencias,
    perfilId: Long,
): ResultadoGuardadoPerfil {
    val res = dependencias.gestorCambios.proponer(
        CambioPropuesto(
            entidad = EntidadCambio.PERFIL,
            operacion = OperacionCambio.ELIMINAR,
            campo = AplicadorPerfil.CAMPO_PERFIL,
            valorNuevo = null,
            perfilId = perfilId,
        ),
    )
    val programados = if (res is ResultadoPropuesta.Programado) listOf(res) else emptyList()
    return resolverResultadoProgramado(dependencias, programados)
}

private suspend fun resolverResultadoProgramado(
    dependencias: Dependencias,
    programados: List<ResultadoPropuesta.Programado>,
): ResultadoGuardadoPerfil {
    if (programados.isEmpty()) return ResultadoGuardadoPerfil.Aplicado
    val ahora = dependencias.reloj.ahora()
    val zona = dependencias.reloj.zona()
    val lista = dependencias.gestorCambios.pendientes().first()
    val ids = programados.map { it.id }
    val primero = lista.firstOrNull { it.id in ids }?.aUi(ahora, zona)
        ?: CambioPendienteUi(
            id = programados.first().id,
            titulo = "Cambio en perfil",
            cuando = "Se aplica más adelante",
            aplicaEn = programados.first().aplicaEn,
        )
    return ResultadoGuardadoPerfil.Programado(primero, ids)
}

private suspend fun hayRelajacionEnPropuestas(
    dependencias: Dependencias,
    inicial: PerfilUi,
    borrador: PerfilUi,
    apps: List<AppUi>,
): Boolean = propuestasDeEdicion(inicial, borrador, apps)
    .any { dependencias.gestorCambios.previsualizar(it).esMenosRestrictivo }

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilesViewModel(private val dependencias: Dependencias) : ViewModel() {
    private val reglasPorPerfil: Flow<Map<Long, Map<Long, ReglaApp>>> =
        dependencias.perfiles.resumenes().flatMapLatest { lista ->
            if (lista.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(lista.map { r -> dependencias.perfiles.observarReglasDe(r.id).map { r.id to it } }) { pares ->
                    pares.toMap()
                }
            }
        }

    val estado: StateFlow<PerfilesUiState> = combine(
        combine(
            dependencias.perfiles.resumenes(),
            reglasPorPerfil,
            dependencias.catalogo.observarApps(),
        ) { resumenes, reglas, apps -> Triple(resumenes, reglas, apps) },
        combine(
            dependencias.perfiles.observarFavoritos(),
            dependencias.configuracion.observar(),
            dependencias.gestorCambios.pendientes(),
        ) { favs, config, pendientes -> Triple(favs, config, pendientes) },
    ) { (resumenes, reglas, appsDominio), (favoritos, config, pendientesLista) ->
        val apps = appsDominio.map { it.aUi() }
        val esenciales = apps.filter { it.esEsencial }.map { it.id }.toSet()
        val perfiles = resumenes.map { r ->
            r.aUi(
                predeterminado = r.id == config.perfilPredeterminadoId,
                reglas = reglas[r.id].orEmpty(),
                favoritos = favoritos[r.id] ?: r.notifPorDefecto,
                appsEsenciales = esenciales,
            )
        }.sortedBy { it.predeterminado }

        val ahora = dependencias.reloj.ahora()
        val zona = dependencias.reloj.zona()
        val pendientesDePerfiles = pendientesLista.filter { it.esDePerfil() }
        val pendientesUi = pendientesDePerfiles.map { it.aUi(ahora, zona) }
        val porPerfil = pendientesDePerfiles
            .filter { !it.nombrePerfil.isNullOrBlank() }
            .groupBy { it.nombrePerfil!! }
            .mapValues { (_, items) -> items.map { it.aUi(ahora, zona) } }

        PerfilesUiState(
            perfiles = perfiles,
            apps = apps,
            predeterminadoId = config.perfilPredeterminadoId,
            pendientes = pendientesUi,
            pendientesPorPerfil = porPerfil,
            favoritos = favoritos,
            cargado = true,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PerfilesUiState())

    fun nuevoBorrador(): PerfilUi = PerfilUi(
        id = 0L,
        nombre = "",
        icono = "escudo",
        predeterminado = false,
        reglas = emptyMap(),
        favoritos = true,
        appsPermitidas = true,
        nivelPorDefecto = NivelRestriccion.PERMITIDA,
    )

    fun observarPerfil(perfilId: Long): Flow<EstadoCargaPerfil> = combine(
        dependencias.perfiles.resumenes(),
        dependencias.perfiles.observarReglasDe(perfilId),
        dependencias.perfiles.observarFavoritos(),
        dependencias.configuracion.observar(),
        dependencias.catalogo.observarApps(),
    ) { resumenes, reglas, favs, config, apps ->
        val resumen = resumenes.firstOrNull { it.id == perfilId }
            ?: return@combine EstadoCargaPerfil.Listo(null)
        val esenciales = apps.filter { it.esEsencial }.map { it.id }.toSet()
        EstadoCargaPerfil.Listo(
            resumen.aUi(
                predeterminado = resumen.id == config.perfilPredeterminadoId,
                reglas = reglas,
                favoritos = favs[resumen.id] ?: resumen.notifPorDefecto,
                appsEsenciales = esenciales,
            ),
        )
    }

    suspend fun cargarReglas(perfilId: Long): Map<Long, RestriccionUi> =
        dependencias.perfiles.reglasDe(perfilId)
            .mapValues { (_, r) -> RestriccionUi(r.nivel, (r.limiteMinutos ?: 15).coerceIn(5, 240)) }

    suspend fun esRelajacion(inicial: PerfilUi, borrador: PerfilUi): Boolean =
        hayRelajacionEnPropuestas(dependencias, inicial, borrador, estado.value.apps)

    suspend fun guardar(inicial: PerfilUi?, borrador: PerfilUi): ResultadoGuardadoPerfil =
        ejecutarGuardadoPerfil(dependencias, inicial, borrador, estado.value.apps)

    suspend fun eliminar(perfilId: Long): ResultadoGuardadoPerfil =
        ejecutarEliminacionPerfil(dependencias, perfilId)

    fun cancelarPendiente(id: Long) {
        viewModelScope.launch { dependencias.gestorCambios.cancelar(id) }
    }

    suspend fun cancelarCambios(ids: List<Long>) {
        ids.forEach { dependencias.gestorCambios.cancelar(it) }
    }
}

/**
 * Adaptador síncrono sobre [Dependencias] (por defecto [ContenedorDemo]) para pruebas unitarias,
 * previews y pantallas que aún reciben `EstadoPerfiles`.
 */
class EstadoPerfiles(val dependencias: Dependencias = ContenedorDemo()) {
    val apps: List<AppUi> = runBlocking {
        dependencias.catalogo.observarApps().first().map { it.aUi() }
    }
    private val esenciales = apps.filter { it.esEsencial }.map { it.id }.toSet()

    var perfiles by mutableStateOf<List<PerfilUi>>(emptyList())
        private set

    var pendientes by mutableStateOf<List<CambioPendienteUi>>(emptyList())
        private set

    var pendientesPorPerfil by mutableStateOf<Map<String, List<CambioPendienteUi>>>(emptyMap())
        private set

    init {
        recargar()
    }

    private fun recargar() {
        runBlocking {
            val resumenes = dependencias.perfiles.resumenes().first()
            val config = dependencias.configuracion.leer()
            val favs = dependencias.perfiles.observarFavoritos().first()
            perfiles = resumenes.map { r ->
                val reglas = dependencias.perfiles.reglasDe(r.id)
                r.aUi(
                    predeterminado = r.id == config.perfilPredeterminadoId,
                    reglas = reglas,
                    favoritos = favs[r.id] ?: r.notifPorDefecto,
                    appsEsenciales = esenciales,
                )
            }.sortedBy { it.predeterminado }

            val ahora = dependencias.reloj.ahora()
            val zona = dependencias.reloj.zona()
            val lista = dependencias.gestorCambios.pendientes().first().filter { it.esDePerfil() }
            pendientes = lista.map { it.aUi(ahora, zona) }
            pendientesPorPerfil = lista
                .filter { !it.nombrePerfil.isNullOrBlank() }
                .groupBy { it.nombrePerfil!! }
                .mapValues { (_, items) -> items.map { it.aUi(ahora, zona) } }
        }
    }

    fun borrador(id: Long?): PerfilUi = if (id == null) {
        PerfilUi(
            id = (perfiles.maxOfOrNull { it.id } ?: 0L) + 1,
            nombre = "",
            icono = "escudo",
            predeterminado = false,
            reglas = emptyMap(),
            favoritos = true,
            appsPermitidas = true,
            nivelPorDefecto = NivelRestriccion.PERMITIDA,
        )
    } else {
        perfiles.first { it.id == id }
    }

    fun guardar(perfil: PerfilUi) {
        if (perfil.nombre.isBlank()) return
        val existente = perfiles.firstOrNull { it.id == perfil.id }
        runBlocking {
            ejecutarGuardadoPerfil(dependencias, existente, perfil, apps)
        }
        recargar()
    }

    suspend fun guardarConResultado(inicial: PerfilUi?, perfil: PerfilUi): ResultadoGuardadoPerfil {
        if (perfil.nombre.isBlank()) return ResultadoGuardadoPerfil.Aplicado
        val res = ejecutarGuardadoPerfil(dependencias, inicial, perfil, apps)
        recargar()
        return res
    }

    suspend fun esRelajacion(inicial: PerfilUi, borrador: PerfilUi): Boolean =
        hayRelajacionEnPropuestas(dependencias, inicial, borrador, apps)

    suspend fun eliminar(id: Long): ResultadoGuardadoPerfil {
        val res = ejecutarEliminacionPerfil(dependencias, id)
        recargar()
        return res
    }

    fun cancelarPendiente(id: Long) {
        runBlocking { dependencias.gestorCambios.cancelar(id) }
        recargar()
    }

    suspend fun cancelarCambios(ids: List<Long>) {
        ids.forEach { dependencias.gestorCambios.cancelar(it) }
        recargar()
    }
}
