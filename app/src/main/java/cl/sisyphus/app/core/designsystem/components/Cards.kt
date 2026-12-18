package cl.sisyphus.app.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.sisyphus.app.R
import cl.sisyphus.app.core.designsystem.*

// Bloque de calendario
enum class RestrictionTone { Friction, Limit, HardBlock }   // Primary / Accent / Secondary en Figma

@Composable
fun SisyphusEventCard(
    time: String, title: String, restriction: String, tone: RestrictionTone,
    selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
) {
    val (bar, chip) = when (tone) {
        RestrictionTone.Friction  -> Palette.Primary to ChipTone.Primary
        RestrictionTone.Limit     -> Palette.Accent to ChipTone.Accent
        RestrictionTone.HardBlock -> Palette.Secondary to ChipTone.Secondary
    }
    Row(
        modifier.fillMaxWidth().clip(SisyphusShapes.Card)
            .background(if (selected) Palette.Primary50 else Palette.Background)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Palette.Primary else Palette.Text100, SisyphusShapes.Card)
            .sisyphusSelectable(selected, Role.RadioButton, onClick).padding(14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(4.dp, 52.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(bar))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Text(time, style = SisyphusType.Caption, color = Palette.Text600)
            Text(title, style = SisyphusType.BodyStrong, color = Palette.Text)
            SisyphusChip(restriction, tone = chip, emphasis = ChipEmphasis.Soft)
        }
        SisyphusRadio(selected)
    }
}

// Stat Card
enum class StatTone { Primary, Accent, Secondary }

@Composable
fun SisyphusStatCard(
    label: String, value: String, @DrawableRes icon: Int, modifier: Modifier = Modifier,
    unit: String? = null, footer: String? = null, tone: StatTone = StatTone.Primary,
) {
    val (boxBg, iconTint) = when (tone) {
        StatTone.Primary   -> Palette.Primary50 to Palette.Primary
        StatTone.Accent    -> Palette.Accent50 to Palette.Accent700
        StatTone.Secondary -> Palette.Secondary to Palette.Background
    }
    Column(
        modifier.clip(SisyphusShapes.StatCard).background(Palette.Background)
            .border(1.dp, Palette.Text100, SisyphusShapes.StatCard).padding(16.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(label.uppercase(), style = SisyphusType.Overline, color = Palette.Text600)
            Box(Modifier.size(28.dp).clip(SisyphusShapes.IconBoxSm).background(boxBg), Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(16.dp), tint = iconTint)
            }
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = SisyphusType.Stat, color = Palette.Text)
            unit?.let { Text(it, style = SisyphusType.Label, color = Palette.Text600) }
        }
        footer?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600) }
    }
}

// Banner
enum class BannerTone { Accent, Primary, Dark }

@Composable
fun SisyphusBanner(title: String, body: String, @DrawableRes icon: Int, modifier: Modifier = Modifier, tone: BannerTone = BannerTone.Accent) {
    val bg = when (tone) { BannerTone.Accent -> Palette.Accent50; BannerTone.Primary -> Palette.Primary50; BannerTone.Dark -> Palette.Secondary }
    val titleC = if (tone == BannerTone.Dark) Palette.Background else Palette.Text
    val bodyC = if (tone == BannerTone.Dark) Palette.Primary100 else Palette.Text600
    Row(modifier.fillMaxWidth().clip(SisyphusShapes.Card).background(bg).padding(horizontal = 14.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = when (tone) {
            BannerTone.Accent -> Palette.Accent700; BannerTone.Primary -> Palette.Primary; BannerTone.Dark -> Palette.Accent })
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, style = SisyphusType.BodyStrong, color = titleC)
            Text(body, style = SisyphusType.Caption, color = bodyC)
        }
    }
}

// Calendario con interacción de selección de día
@Composable
fun SisyphusCalendarDay(
    weekday: String, date: String, modifier: Modifier = Modifier,
    selected: Boolean = false, today: Boolean = false, enabled: Boolean = true, hasEvent: Boolean = false, onClick: () -> Unit = {},
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    val weekC = when { !enabled -> Palette.Text300; selected -> Palette.Primary100; else -> Palette.Text600 }
    val dateC = when { !enabled -> Palette.Text300; selected -> Palette.Background; else -> Palette.Text }
    val dotC = when { !enabled -> Palette.Text300; selected -> Palette.Primary100; else -> Palette.Primary }   // inferido
    Column(
        modifier.width(44.dp).clip(shape).background(if (selected) Palette.Primary else Color.Transparent)
            .then(if (today && !selected) Modifier.border(1.5.dp, Palette.Primary, shape) else Modifier)
            .sisyphusClickable(enabled, Role.Button, onClick).padding(vertical = 10.dp),
        Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
    ) {
        Text(weekday, style = SisyphusType.Caption, color = weekC)
        Text(date, style = SisyphusType.Heading, color = dateC)
        if (hasEvent) Box(Modifier.size(5.dp).clip(CircleShape).background(dotC))
    }
}

enum class DayState { Done, Today, Missed, Future }

@Composable
fun SisyphusDayIndicator(day: String, state: DayState, modifier: Modifier = Modifier) {
    Column(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        val base = Modifier.size(36.dp).clip(CircleShape)
        when (state) {
            DayState.Done -> Box(base.background(Palette.Accent), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_check), null, Modifier.size(18.dp), tint = Palette.Background) }
            DayState.Missed -> Box(base.background(Palette.Text100), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_close), null, Modifier.size(16.dp), tint = Palette.Text400) }
            DayState.Today -> Box(base.border(2.dp, Palette.Primary, CircleShape), Alignment.Center) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Palette.Primary))
            }
            DayState.Future -> Box(base.background(Palette.Text50).drawBehind {
                drawCircle(Palette.Text200, size.minDimension / 2 - 0.5.dp.toPx(),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))) })
        }
        if (state == DayState.Today) Text(stringResource(R.string.day_today), style = SisyphusType.CaptionStrong, color = Palette.Primary)
        else Text(day, style = SisyphusType.Caption, color = Palette.Text600)
    }
}

// Usage limit row (bloque de apps con límite de uso)
enum class UsageState { Under, Near, Reached, Blocked }

@Composable
fun SisyphusUsageLimitRow(
    appName: String, monogram: String, usageText: String, state: UsageState, progress: Float,
    modifier: Modifier = Modifier, onClick: () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().sisyphusClickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(SisyphusShapes.AppIcon).background(Palette.Accent), Alignment.Center) {
            Text(monogram, style = SisyphusType.BodyStrong, color = Palette.Text)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(appName, style = SisyphusType.BodyStrong, color = Palette.Text)
                Text(usageText, style = SisyphusType.Caption,
                    color = if (state == UsageState.Near || state == UsageState.Reached) Palette.Accent700 else Palette.Text600)
            }
            if (state == UsageState.Blocked)
                SisyphusChip(stringResource(R.string.app_always_blocked), tone = ChipTone.Secondary, emphasis = ChipEmphasis.Solid, icon = R.drawable.ic_lock)
            else SisyphusProgressBar(progress, tone = if (state == UsageState.Under) ProgressTone.Primary else ProgressTone.Accent)
        }
        RowChevron()
    }
}

// Timer ring
@Composable
fun SisyphusTimerRing(progress: Float, time: String, label: String, modifier: Modifier = Modifier, dark: Boolean = false) {
    val track = if (dark) Palette.Secondary600 else Palette.Text100
    val arc = if (dark) Palette.Accent else Palette.Primary
    Box(modifier.size(156.dp).then(if (dark) Modifier.background(Palette.Secondary, CircleShape) else Modifier), Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val sw = 8.dp.toPx()
            val tl = Offset(sw / 2, sw / 2); val sz = Size(size.width - sw, size.height - sw)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(sw))
            drawArc(arc, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(time, style = SisyphusType.Display, color = if (dark) Palette.Background else Palette.Text)
            Text(label.uppercase(), style = SisyphusType.Overline, color = if (dark) Palette.Accent else Palette.Primary)
        }
    }
}

// Toast
enum class ToastTone { Dark, Primary, Accent }   // éxito / info / advertencia

@Composable
fun SisyphusToast(message: String, @DrawableRes icon: Int, modifier: Modifier = Modifier, tone: ToastTone = ToastTone.Dark,
                  action: String? = null, onAction: () -> Unit = {}) {
    val bg = when (tone) { ToastTone.Dark -> Palette.Secondary; ToastTone.Primary -> Palette.Primary50; ToastTone.Accent -> Palette.Accent50 }
    val fg = if (tone == ToastTone.Dark) Palette.Background else Palette.Text
    val act = when (tone) { ToastTone.Dark -> Palette.Accent; ToastTone.Primary -> Palette.Primary; ToastTone.Accent -> Palette.Accent700 }
    Row(modifier.fillMaxWidth().shadowElevated(14.dp).clip(SisyphusShapes.Toast).background(bg).padding(horizontal = 14.dp, vertical = 12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = fg)
        Text(message, Modifier.weight(1f), style = SisyphusType.Body, color = fg)
        action?.let { Text(it, style = SisyphusType.BodyStrong, color = act, modifier = Modifier.sisyphusClickable(role = Role.Button, onClick = onAction)) }
    }
}

// Scrim
@Composable
fun SisyphusScrim(onDismiss: () -> Unit, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxSize().background(Palette.Scrim).sisyphusClickable(onClick = onDismiss))

// Dialog
@Composable
fun SisyphusDialogCard(
    title: String, body: String, primaryText: String, onPrimary: () -> Unit,
    secondaryText: String, onSecondary: () -> Unit, modifier: Modifier = Modifier, @DrawableRes mascot: Int? = null,
) {
    Column(
        modifier.width(312.dp).shadowElevated(24.dp).clip(SisyphusShapes.Dialog).background(Palette.Background).padding(24.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
    ) {
        mascot?.let { Image(painterResource(it), null, Modifier.size(96.dp, 80.dp)) }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = SisyphusType.Title, color = Palette.Text, textAlign = TextAlign.Center)
            Text(body, style = SisyphusType.Body, color = Palette.Text600, textAlign = TextAlign.Center)
        }
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            SisyphusButton(primaryText, onPrimary, Modifier.fillMaxWidth())                      // acción segura
            SisyphusButton(secondaryText, onSecondary, Modifier.fillMaxWidth(), style = ButtonStyle.Ghost)   // acción riesgosa
        }
    }
}

// Bottom sheet
@Composable
fun SisyphusSheetContent(
    title: String, subtitle: String?, ctaText: String, onCta: () -> Unit,
    modifier: Modifier = Modifier, rows: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().shadowElevated(24.dp).clip(SisyphusShapes.Sheet).background(Palette.Background)
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(36.dp, 4.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(Palette.Text200))
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
            Text(title, style = SisyphusType.Heading, color = Palette.Text)
            subtitle?.let { Text(it, style = SisyphusType.Caption, color = Palette.Text600) }
        }
        Column(Modifier.fillMaxWidth(), content = rows)
        SisyphusButton(ctaText, onCta, Modifier.fillMaxWidth())
    }
}
