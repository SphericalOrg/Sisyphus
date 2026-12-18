package cl.sisyphus.app.di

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
import cl.sisyphus.app.core.time.RelojConfiable

/**
 * Lo que necesitan las pantallas (solo contratos). Hay dos implementaciones:
 *
 * - [ContenedorApp]: lógica real (Room, motor, alarmas y servicio de accesibilidad).
 * - [cl.sisyphus.app.demo.ContenedorDemo]: fakes en memoria con los datos de Figma, para presentar el frontend sin
 *   permisos, base de datos ni servicios.
 *
 * `SisyphusApp` elige una según `BuildConfig.MODO_DEMO` (propiedad `sisyphus.modoDemo` de `gradle.properties`).
 */
interface Dependencias {
    val reloj: RelojConfiable
    val calendario: CalendarioContract
    val perfiles: PerfilesContract
    val catalogo: CatalogoContract
    val limites: LimitesContract
    val gamificacion: GamificacionContract
    val ocurrencias: OcurrenciasContract
    val configuracion: ConfiguracionContract
    val periodos: PeriodosSinDatosContract
    val gestorCambios: GestorCambios
    val bloqueRapido: IniciadorBloqueRapido
}
