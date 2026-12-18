package cl.sisyphus.app.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType

// Top bar
@Composable
fun SisyphusLargeTopBar( // pestañas principales (320 dp de ancho útil)
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    avatarInitials: String? = null,
    onAvatarClick: (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            subtitle?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600) }
            Text(title, style = SisyphusType.Display, color = Palette.Text)
        }
        avatarInitials?.let {
            SisyphusAvatar(
                it,
                Modifier.then(if (onAvatarClick != null) Modifier.sisyphusClickable(role = Role.Button, onClick = onAvatarClick) else Modifier),
            )
        }
    }
}

@Composable
fun SisyphusBackTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        SisyphusIconButton(
            R.drawable.ic_chevron_left,
            stringResource(R.string.action_back),
            onBack,
            style = IconButtonStyle.Outline,
        )
        Column(Modifier.weight(1f)) {
            subtitle?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600, maxLines = 1) }
            Text(title, style = SisyphusType.Heading, color = Palette.Text)
        }
        action?.let {
            Text(
                it,
                style = SisyphusType.Label,
                color = Palette.Text600,
                modifier = Modifier.sisyphusClickable(enabled = onAction != null, role = Role.Button) { onAction?.invoke() },
            )
        }
    }
}

// Indicador de pasos
@Composable
fun SisyphusStepIndicator(current: Int, modifier: Modifier = Modifier, total: Int = 3) {
    Row(modifier.fillMaxWidth().height(6.dp), Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(SisyphusShapes.Step)
                    .background(if (i < current) Palette.Primary else Palette.Text100),
            )
        }
    }
}

// Botón de navegación
enum class MainTab(val label: String, @DrawableRes val icon: Int) {
    Inicio("Inicio", R.drawable.ic_home),
    Calendario("Calendario", R.drawable.ic_calendar),
    Reglas("Reglas", R.drawable.ic_shield),
    Progreso("Progreso", R.drawable.ic_chart),
}

@Composable
fun SisyphusBottomNavigation(selected: MainTab, onSelect: (MainTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(Palette.Background)
            .drawBehind { drawLine(Palette.Text100, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            // El fondo cubre la barra del sistema; el contenido queda sobre ella (3 botones o gestos).
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp),
    ) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                Modifier.weight(1f).sisyphusSelectable(active, Role.Tab) { onSelect(tab) },
                Arrangement.spacedBy(4.dp),
                Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.clip(SisyphusShapes.Pill)
                        .background(if (active) Palette.Primary50 else Color.Transparent)
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                ) {
                    Icon(
                        painterResource(tab.icon),
                        null,
                        Modifier.size(22.dp),
                        tint = if (active) Palette.Primary else Palette.Text600,
                    )
                }
                Text(
                    tab.label,
                    style = if (active) SisyphusType.TabActive else SisyphusType.Tab,
                    color = if (active) Palette.Primary else Palette.Text600,
                    maxLines = 1,
                )
            }
        }
    }
}

// Templates
@Composable
fun SisyphusTabScreen(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(Palette.Background).statusBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
        ) {
            topBar()
            content()
        }
        SisyphusBottomNavigation(selected, onSelect)
    }
}

@Composable
fun SisyphusFlowScreen(
    topBar: @Composable () -> Unit,
    step: Int,
    footer: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    footerPadding: PaddingValues = PaddingValues(horizontal = Dimens.ScreenMargin, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(Palette.Background).statusBarsPadding()) {
        Column(Modifier.padding(horizontal = Dimens.ScreenMargin).padding(top = 8.dp)) {
            topBar()
            Spacer(Modifier.height(16.dp))
            SisyphusStepIndicator(step)
            Spacer(Modifier.height(16.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Dimens.ScreenMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionGap),
            content = content,
        )
        Box(Modifier.padding(footerPadding).navigationBarsPadding()) { footer() }
    }
}

@Composable
fun SisyphusSectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 32.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(title, style = SisyphusType.Heading, color = Palette.Text)
        action?.let {
            Text(
                it,
                style = SisyphusType.Label,
                color = Palette.Primary,
                modifier = Modifier.sisyphusClickable(role = Role.Button, onClick = onAction),
            )
        }
    }
}
