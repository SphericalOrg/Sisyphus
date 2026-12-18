package cl.sisyphus.app.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*

// Toggle
@Composable
fun SisyphusToggle(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val track = when { checked && enabled -> Palette.Primary; checked -> Palette.Primary300; enabled -> Palette.Text200; else -> Palette.Text100 }
    val x by animateDpAsState(if (checked) 20.dp else 2.dp, label = "thumb")
    val interaction = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked, interactionSource = null, indication = ripple(),
            enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange,
        )
    } else Modifier
    Box(
        modifier
            .then(if (onCheckedChange != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .size(Dimens.ToggleW, Dimens.ToggleH).clip(SisyphusShapes.Pill).background(track)
            .then(interaction),
    ) {
        Box(Modifier.offset(x, 2.dp).size(22.dp).shadowSegment(11.dp).clip(SisyphusShapes.Pill).background(Palette.Background))
    }
}

//  Checkbox
@Composable
fun SisyphusCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val bg = if (checked) (if (enabled) Palette.Primary else Palette.Primary300) else (if (enabled) Palette.Background else Palette.Text50)
    val interaction = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked, interactionSource = null, indication = ripple(),
            enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange,
        )
    } else Modifier
    Box(
        modifier
            .then(if (onCheckedChange != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .size(Dimens.Check).clip(SisyphusShapes.Checkbox).background(bg)
            .then(if (!checked) Modifier.border(1.5.dp, if (enabled) Palette.Text300 else Palette.Text100, SisyphusShapes.Checkbox) else Modifier)
            .then(interaction),
        contentAlignment = Alignment.Center,
    ) { if (checked) Icon(painterResource(R.drawable.ic_check), null, Modifier.size(14.dp), tint = Palette.Background) }
}

@Composable
fun SisyphusRadio(selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier.size(Dimens.Check).clip(SisyphusShapes.Pill)
            .background(if (selected) (if (enabled) Palette.Primary else Palette.Primary300) else Palette.Background)
            .then(if (!selected) Modifier.border(1.5.dp, Palette.Text300, SisyphusShapes.Pill) else Modifier),
        contentAlignment = Alignment.Center,
    ) { if (selected) Box(Modifier.size(8.dp).clip(SisyphusShapes.Pill).background(Palette.Background)) }
}

// Segmented control
@Composable
fun SisyphusSegmentedControl(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(SisyphusShapes.Segmented).background(Palette.Text50).padding(4.dp), Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            Box(
                Modifier.weight(1f)
                    .then(if (sel) Modifier.shadowSegment(10.dp) else Modifier)
                    .clip(SisyphusShapes.Segment).background(if (sel) Palette.Background else Color.Transparent)
                    .sisyphusSelectable(sel, Role.Tab) { onSelect(i) }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = if (sel) SisyphusType.LabelStrong else SisyphusType.Label, color = if (sel) Palette.Primary else Palette.Text600, maxLines = 1) }
        }
    }
}

// Progress bar
enum class ProgressTone { Primary, Accent }

@Composable
fun SisyphusProgressBar(progress: Float, modifier: Modifier = Modifier, tone: ProgressTone = ProgressTone.Primary,
                        track: Color = Palette.Text100) {
    val p = progress.coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().height(8.dp).progressSemantics(p).clip(SisyphusShapes.Bar).background(track)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(p).clip(SisyphusShapes.Bar)
            .background(if (tone == ProgressTone.Primary) Palette.Primary else Palette.Accent))
    }
}

// Input
@Composable
fun SisyphusTextField(
    value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    placeholder: String = "", helper: String? = null, errorText: String? = null,
    enabled: Boolean = true, @DrawableRes leadingIcon: Int? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val isError = errorText != null
    val (borderW, borderC) = when {
        isError -> 1.5.dp to Palette.Accent700
        focused -> 2.dp to Palette.Primary
        !enabled -> 1.dp to Palette.Text100
        else -> 1.dp to Palette.Text200
    }
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Text(label, style = SisyphusType.Label, color = if (enabled) Palette.Text else Palette.Text400)
        BasicTextField(
            value, onValueChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
            textStyle = SisyphusType.Body.copy(color = if (enabled) Palette.Text else Palette.Text400),
            cursorBrush = SolidColor(Palette.Primary), interactionSource = interaction,
            decorationBox = { inner ->
                Row(
                    Modifier.fillMaxWidth().height(Dimens.FieldHeight).clip(SisyphusShapes.Field)
                        .background(if (enabled) Palette.Background else Palette.Text50)
                        .border(borderW, borderC, SisyphusShapes.Field).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(10.dp), Alignment.CenterVertically,
                ) {
                    leadingIcon?.let { Icon(painterResource(it), null, Modifier.size(20.dp), tint = if (focused) Palette.Primary else Palette.Text600) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = SisyphusType.Body, color = Palette.Text400)
                        inner()
                    }
                }
            },
        )
        (errorText ?: helper)?.let {
            Text(it, style = SisyphusType.Caption, color = if (isError) Palette.Accent700 else if (enabled) Palette.Text600 else Palette.Text400)
        }
    }
}

// List row 
@Composable
fun SisyphusListRow(
    title: String, modifier: Modifier = Modifier, subtitle: String? = null,
    @DrawableRes leadingIcon: Int? = null, onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,       // SisyphusToggle / SisyphusCheckbox / RowChevron / RowValue
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Dimens.ListRowMin)
            .then(if (onClick != null) Modifier.sisyphusClickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        leadingIcon?.let {
            Box(Modifier.size(36.dp).clip(SisyphusShapes.IconBox).background(Palette.Primary50), Alignment.Center) {
                Icon(painterResource(it), null, Modifier.size(18.dp), tint = Palette.Primary)
            }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, style = SisyphusType.BodyStrong, color = Palette.Text)
            subtitle?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600) }
        }
        trailing?.invoke()
    }
}
@Composable fun RowChevron() = Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(20.dp), tint = Palette.Text600)
@Composable fun RowValue(text: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(text, style = SisyphusType.Label, color = Palette.Text600); RowChevron()
}
