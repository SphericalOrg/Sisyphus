package cl.sisyphus.app.feature.reglas.pendientes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusTheme
import cl.sisyphus.app.core.designsystem.SisyphusType
import cl.sisyphus.app.core.designsystem.components.BannerTone
import cl.sisyphus.app.core.designsystem.components.SisyphusBackTopBar
import cl.sisyphus.app.core.designsystem.components.SisyphusBanner
import cl.sisyphus.app.di.ContenedorApp

/** Ámbito: Francisco. Lista completa de cambios pendientes, agrupados por cuándo entran en vigor (CU-13). */
@Composable
fun CambiosPendientesScreen(grupos: List<GrupoPendientes>, alVolver: () -> Unit, alCancelar: (Long) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Palette.Background).statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp, bottom = 24.dp),
        Arrangement.spacedBy(Dimens.SectionGap),
    ) {
        SisyphusBackTopBar("Cambios pendientes", alVolver, subtitle = "Reglas")
        if (grupos.isEmpty()) {
            // CU-13 1a
            SisyphusBanner(
                "No tienes cambios pendientes",
                "Cuando relajes una regla, el cambio esperará aquí antes de aplicarse.",
                R.drawable.ic_check,
                Modifier.testTag("sin_pendientes"),
                tone = BannerTone.Primary,
            )
        }
        grupos.forEach { g ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Dimens.CardGap)) {
                Text(g.cuando.uppercase(), style = SisyphusType.Overline, color = Palette.Text600)
                g.cambios.forEach { TarjetaCambioPendiente(it, alCancelar) }
            }
        }
    }
}

@Composable
fun CambiosPendientesRuta(contenedor: ContenedorApp, alVolver: () -> Unit) {
    val vm = viewModel { PendientesViewModel(contenedor.gestorCambios, contenedor.reloj) }
    val grupos by vm.grupos.collectAsStateWithLifecycle()
    CambiosPendientesScreen(grupos, alVolver, vm::cancelar)
}

@Preview(widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun PreviewLista() = SisyphusTheme {
    CambiosPendientesScreen(
        listOf(GrupoPendientes("Se aplica el sábado 00:00", listOf(ejemploPendiente, ejemploPendiente.copy(id = 2, titulo = "Modo estricto: encendido → apagado")))),
        {}, {},
    )
}
