package cl.sisyphus.app.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.core.designsystem.Dimens
import cl.sisyphus.app.core.designsystem.Palette
import cl.sisyphus.app.core.designsystem.SisyphusShapes
import cl.sisyphus.app.core.designsystem.SisyphusType

@Composable
internal fun Modifier.sisyphusClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
) = clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = ripple(),
    enabled = enabled,
    role = role,
    onClick = onClick,
)

@Composable
internal fun Modifier.sisyphusSelectable(
    selected: Boolean,
    role: Role? = null,
    onClick: () -> Unit,
) = selectable(
    selected = selected,
    interactionSource = remember { MutableInteractionSource() },
    indication = ripple(),
    role = role,
    onClick = onClick,
)

// Botón
enum class ButtonStyle { Primary, Secondary, Accent, Outline, Ghost }
enum class ButtonSize { Large, Small }
private data class BtnColors(val container: Color, val content: Color, val border: Color?)

private fun btnColors(style: ButtonStyle, onDark: Boolean, pressed: Boolean, enabled: Boolean): BtnColors {
    val p = pressed && enabled
    if (onDark && (style == ButtonStyle.Outline || style == ButtonStyle.Ghost)) {
        val bg = if (p) Palette.Secondary700 else Color.Transparent
        val fg = if (enabled) Palette.Background else Palette.Secondary400
        return if (style == ButtonStyle.Outline) {
            BtnColors(bg, fg, if (enabled) Palette.Secondary500 else Palette.Secondary600)
        } else {
            BtnColors(bg, fg, null)
        }
    }
    if (!enabled && style != ButtonStyle.Ghost) {
        return BtnColors(Palette.Text100, Palette.Text400, if (style == ButtonStyle.Outline) Palette.Text100 else null)
    }
    return when (style) {
        ButtonStyle.Primary -> BtnColors(if (p) Palette.Primary800 else Palette.Primary, Palette.Background, null)
        ButtonStyle.Secondary -> BtnColors(if (p) Palette.Secondary900 else Palette.Secondary, Palette.Background, null)
        ButtonStyle.Accent -> BtnColors(if (p) Palette.Accent400 else Palette.Accent, Palette.Text, null)
        ButtonStyle.Outline -> BtnColors(if (p) Palette.Text50 else Palette.Background, Palette.Text, Palette.Text200)
        ButtonStyle.Ghost -> BtnColors(
            if (p) Palette.Primary50 else Color.Transparent,
            if (enabled) Palette.Primary else Palette.Text400,
            null,
        )
    }
}

@Composable
fun SisyphusButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    size: ButtonSize = ButtonSize.Large,
    enabled: Boolean = true,
    onDark: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
    @DrawableRes trailingIcon: Int? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val c = btnColors(style, onDark, pressed, enabled)
    val large = size == ButtonSize.Large
    val shape = if (large) SisyphusShapes.ButtonLarge else SisyphusShapes.ButtonSmall
    val iconSize = if (large) 20.dp else 18.dp
    Row(
        modifier
            .height(if (large) Dimens.ButtonLarge else Dimens.ButtonSmall)
            .clip(shape)
            .background(c.container)
            .then(if (c.border != null) Modifier.border(1.5.dp, c.border, shape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (large) 20.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(if (large) 8.dp else 6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let { Icon(painterResource(it), null, Modifier.size(iconSize), tint = c.content) }
        Text(text, style = if (large) SisyphusType.ButtonLg else SisyphusType.ButtonSm, color = c.content, maxLines = 1)
        trailingIcon?.let { Icon(painterResource(it), null, Modifier.size(iconSize), tint = c.content) }
    }
}

// Ícono de botón
enum class IconButtonStyle { Filled, Tonal, Outline, Ghost }

@Composable
fun SisyphusIconButton(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Outline,
    large: Boolean = true,
    enabled: Boolean = true,
) {
    val shape = if (large) SisyphusShapes.IconButtonL else SisyphusShapes.IconButtonS
    val (bg, tint) = when (style) {
        IconButtonStyle.Filled -> Palette.Primary to Palette.Background
        IconButtonStyle.Tonal -> Palette.Primary50 to Palette.Primary
        IconButtonStyle.Outline -> Palette.Background to Palette.Text
        IconButtonStyle.Ghost -> Color.Transparent to Palette.Text
    }
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .size(if (large) Dimens.IconButtonLarge else Dimens.IconButtonSmall)
            .clip(shape)
            .background(bg)
            .then(if (style == IconButtonStyle.Outline) Modifier.border(1.5.dp, Palette.Text200, shape) else Modifier)
            .sisyphusClickable(enabled, Role.Button, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription,
            Modifier.size(if (large) 22.dp else 20.dp),
            tint = tint,
        )
    }
}

// Chip
enum class ChipTone { Primary, Accent, Secondary, Neutral }
enum class ChipEmphasis { Soft, Solid, Outline }

@Composable
fun SisyphusChip(
    label: String,
    modifier: Modifier = Modifier,
    tone: ChipTone = ChipTone.Primary,
    emphasis: ChipEmphasis = ChipEmphasis.Soft,
    @DrawableRes icon: Int? = null,
) {
    // (fondo, texto, borde)
    val (bg, fg, border) = when (tone) {
        ChipTone.Primary -> when (emphasis) {
            ChipEmphasis.Soft -> Triple(Palette.Primary50, Palette.Primary, null)
            ChipEmphasis.Solid -> Triple(Palette.Primary, Palette.Background, null)
            ChipEmphasis.Outline -> Triple(Palette.Background, Palette.Primary, Palette.Primary300)
        }
        ChipTone.Accent -> when (emphasis) {
            ChipEmphasis.Soft -> Triple(Palette.Accent50, Palette.Accent700, null)
            ChipEmphasis.Solid -> Triple(Palette.Accent, Palette.Text, null)
            ChipEmphasis.Outline -> Triple(Palette.Background, Palette.Accent700, Palette.Accent400)
        }
        ChipTone.Secondary -> when (emphasis) {
            ChipEmphasis.Soft -> Triple(Palette.Secondary50, Palette.Secondary, null)
            ChipEmphasis.Solid -> Triple(Palette.Secondary, Palette.Background, null)
            ChipEmphasis.Outline -> Triple(Palette.Background, Palette.Secondary, Palette.Text300)
        }
        ChipTone.Neutral -> when (emphasis) {
            ChipEmphasis.Soft -> Triple(Palette.Text100, Palette.Text, null)
            ChipEmphasis.Solid -> Triple(Palette.Text, Palette.Background, null)
            ChipEmphasis.Outline -> Triple(Palette.Background, Palette.Text600, Palette.Text200)
        }
    }
    Row(
        modifier
            .clip(SisyphusShapes.Pill)
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, SisyphusShapes.Pill) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(painterResource(it), null, Modifier.size(14.dp), tint = fg) }
        Text(label, style = SisyphusType.CaptionStrong, color = fg, maxLines = 1)
    }
}

// Avatar
@Composable
fun SisyphusAvatar(initials: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(modifier.size(size).clip(SisyphusShapes.Pill).background(Palette.Primary), Alignment.Center) {
        Text(initials, style = SisyphusType.BodyStrong, color = Palette.Background)
    }
}
