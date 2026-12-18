package cl.sisyphus.app.nav

import kotlinx.serialization.Serializable

// Ámbito: Francisco (navegación, Fase 1). Rutas type-safe de Navigation Compose.

@Serializable data object RutaInicio

@Serializable data object RutaCalendario

@Serializable data object RutaReglas

@Serializable data object RutaProgreso

@Serializable data object RutaAjustes

@Serializable internal data object RutaOnboarding
@Serializable internal data object RutaIntervenciones

@Serializable data object RutaCambiosPendientes

@Serializable data class RutaLimiteDiario(val aplicacionId: Long)

@Serializable data object RutaGestionPerfiles

@Serializable data class RutaEditorPerfil(val perfilId: Long?)
