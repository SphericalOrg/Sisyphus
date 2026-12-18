package cl.sisyphus.app.nav

import androidx.compose.runtime.Composable
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.components.BannerTone
import cl.sisyphus.app.core.designsystem.components.MainTab
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.core.designsystem.components.SisyphusLargeTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusTabScreen

/** Destino vacío para las pantallas de otros integrantes: deja claro a quién le toca. */
@Composable
fun PantallaProvisional(tab: MainTab, alSeleccionar: (MainTab) -> Unit, titulo: String, dueno: String, detalle: String) {
    SisyphusTabScreen(
        selected = tab,
        onSelect = alSeleccionar,
        topBar = { SisyphusLargeTopBar(title = titulo, subtitle = "Pantalla provisional") },
    ) {
        SisyphusBanner(title = "Pendiente: $dueno", body = detalle, icon = R.drawable.ic_hourglass, tone = BannerTone.Primary)
    }
}
