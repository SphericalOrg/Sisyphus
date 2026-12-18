package cl.sisyphus.app.di

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.provider.Settings
import cl.sisyphus.app.core.contracts.CalendarioContract
import cl.sisyphus.app.core.contracts.CatalogoContract
import cl.sisyphus.app.core.contracts.ConfiguracionContract
import cl.sisyphus.app.core.contracts.GamificacionContract
import cl.sisyphus.app.core.contracts.GestorCambios
import cl.sisyphus.app.core.contracts.IniciadorBloqueRapido
import cl.sisyphus.app.core.contracts.LimitesContract
import cl.sisyphus.app.core.contracts.OcurrenciasContract
import cl.sisyphus.app.core.contracts.PerfilesContract
import cl.sisyphus.app.core.contracts.PeriodosSinDatosContract
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.datastore.AlmacenAnclaDataStore
import cl.sisyphus.app.core.datastore.AlmacenLatidoDataStore
import cl.sisyphus.app.core.datastore.almacenTecnico
import cl.sisyphus.app.core.time.FuenteTiempoAndroid
import cl.sisyphus.app.core.time.RelojConfiable
import cl.sisyphus.app.core.time.RelojConfiableImpl
import cl.sisyphus.app.domain.calendario.CalendarioRepositorio
import cl.sisyphus.app.domain.gamificacion.GamificacionProvisional
import cl.sisyphus.app.domain.uso.AplicadorLimiteDiario
import cl.sisyphus.app.domain.uso.LimitesRepositorio
import cl.sisyphus.app.domain.motor.AplicadorConfiguracion
import cl.sisyphus.app.domain.motor.ArranqueMotor
import cl.sisyphus.app.domain.motor.EvaluadorIntegridad
import cl.sisyphus.app.domain.motor.SalidaProceso
import java.time.Instant
import cl.sisyphus.app.domain.motor.ConfiguracionRepositorio
import cl.sisyphus.app.domain.motor.GestorCambiosImpl
import cl.sisyphus.app.domain.motor.OcurrenciasRepositorio
import cl.sisyphus.app.domain.motor.PeriodosSinDatosRepositorio
import cl.sisyphus.app.domain.motor.PlanificadorBloques
import cl.sisyphus.app.domain.motor.comoIniciador
import cl.sisyphus.app.domain.motor.ProgramadorAlarmas
import cl.sisyphus.app.domain.motor.ObservadorVentanas
import cl.sisyphus.app.domain.motor.VigilanteIntegridad
import cl.sisyphus.app.service.alarmas.ProgramadorAlarmasAndroid
import cl.sisyphus.app.domain.perfiles.AplicadorPerfil
import cl.sisyphus.app.domain.perfiles.AplicadorPerfilApp
import cl.sisyphus.app.domain.perfiles.CatalogoRepositorio
import cl.sisyphus.app.domain.perfiles.PerfilesRepositorio

/**
 * Contenedor de dependencias manual (decisión P2: sin Hilt en el prototipo). Todo se crea de forma perezosa.
 * Cada bloque indica el ámbito del integrante dueño.
 */
class ContenedorApp(val context: Context) : Dependencias {
    // ── Compartido ──────────────────────────────────────────────────────────────────────────────────────────
    val db: SisyphusDatabase by lazy { SisyphusDatabase.construir(context) }

    // ── Francisco: tiempo ───────────────────────────────────────────────────────────────────────────────────
    val relojImpl: RelojConfiableImpl by lazy {
        RelojConfiableImpl(FuenteTiempoAndroid(context), AlmacenAnclaDataStore(context.almacenTecnico))
    }
    override val reloj: RelojConfiable get() = relojImpl

    // ── Jun (provisional) ───────────────────────────────────────────────────────────────────────────────────
    override val calendario: CalendarioContract by lazy {
        CalendarioRepositorio(db.calendarioDao(), { reloj.zona() }) { planificador.materializar() }
    }
    override val perfiles: PerfilesContract by lazy { PerfilesRepositorio(db.perfilDao()) }
    override val catalogo: CatalogoContract by lazy { CatalogoRepositorio(db.aplicacionDao()) }

    // ── Alvaro (provisional) ────────────────────────────────────────────────────────────────────────────────
    override val limites: LimitesContract by lazy { LimitesRepositorio(db.limiteDiarioDao()) }

    // ── Felipe (provisional) ────────────────────────────────────────────────────────────────────────────────
    override val gamificacion: GamificacionContract by lazy { GamificacionProvisional() }

    // ── Francisco: motor ────────────────────────────────────────────────────────────────────────────────────
    val alarmas: ProgramadorAlarmas by lazy { ProgramadorAlarmasAndroid(context, reloj) }
    override val ocurrencias: OcurrenciasContract by lazy { OcurrenciasRepositorio(db.ocurrenciaDao()) }
    override val configuracion: ConfiguracionContract by lazy { ConfiguracionRepositorio(db.configuracionDao()) }
    val periodosRepo: PeriodosSinDatosRepositorio by lazy { PeriodosSinDatosRepositorio(db, reloj) }
    override val periodos: PeriodosSinDatosContract get() = periodosRepo
    val planificador: PlanificadorBloques by lazy { PlanificadorBloques(db, calendario, reloj, alarmas) }
    override val bloqueRapido: IniciadorBloqueRapido by lazy { planificador.comoIniciador() }
    override val gestorCambios: GestorCambios by lazy {
        GestorCambiosImpl(
            db,
            listOf(
                AplicadorPerfil(db.perfilDao(), db.usoPerfilDao()), // Jun
                AplicadorPerfilApp(db.perfilDao()), // Jun
                AplicadorLimiteDiario(db.limiteDiarioDao()), // Alvaro
                AplicadorConfiguracion(db.configuracionDao(), db.perfilDao(), reloj), // Francisco
            ),
            reloj, alarmas, catalogo, perfiles,
        )
    }
    val vigilante: VigilanteIntegridad by lazy {
        VigilanteIntegridad(
            AlmacenLatidoDataStore(context.almacenTecnico), reloj, periodosRepo,
            conteoArranques = { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0) },
            ultimaSalida = {
                context.getSystemService(ActivityManager::class.java)
                    .getHistoricalProcessExitReasons(context.packageName, 0, 1).firstOrNull()
                    ?.let { SalidaProceso(Instant.ofEpochMilli(it.timestamp), it.reason == ApplicationExitInfo.REASON_USER_REQUESTED) }
            },
        )
    }
    val arranque: ArranqueMotor by lazy { ArranqueMotor(planificador, gestorCambios, EvaluadorIntegridad(db, reloj)) }
    /** Consumo (Alvaro) y autorizaciones (Felipe) usan sus valores provisionales por defecto (P23). */
    val observadorVentanas: ObservadorVentanas by lazy {
        ObservadorVentanas(context.packageName, catalogo, ocurrencias, perfiles, calendario, limites, configuracion, reloj)
    }
}
