package ac.mdiq.podcini.ui.sk.m3

import ac.mdiq.podcini.ui.sk.SkMenuActs
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderState
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ac.mdiq.podcini.ui.sk.SK_DISABLED
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkMenu
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkSwitch
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.skPillFrame
import ac.mdiq.podcini.ui.sk.skPillShape

// The theme's widgets under Material's names and parameters. A screen imports these in place of
// androidx.compose.material3's, so that code written the Material way is drawn black and yellow
// without a filled button, a stock switch or a bare-text button slipping in.

/** Set inside a dialog's confirm slot: the button there is the main pill of its block. */
private val LocalSkMain = compositionLocalOf { false }

@Composable
private fun PillButton(onClick: () -> Unit, modifier: Modifier, enabled: Boolean, main: Boolean, contentPadding: PaddingValues? = null, content: @Composable RowScope.() -> Unit) {
    val shape = skPillShape()
    val ink = SkUi.color(SkRole.PILL_TEXT)
    Row(
        modifier.alpha(if (enabled) 1f else SK_DISABLED).clip(shape).background(SkUi.color(SkRole.PILL_GROUND))
            .skPillFrame(main, SkUi.color(SkRole.PILL_FRAME), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (contentPadding == null) Modifier.defaultMinSize(minHeight = 38.dp).padding(horizontal = 16.dp, vertical = 8.dp) else Modifier.defaultMinSize(minHeight = 32.dp).padding(contentPadding)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                color = ink, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = if (main) FontWeight.Bold else FontWeight.Normal,
            ),
        ) { content() }
    }
}

/** Material's filled button: here the main pill of its block (thick frame, bold), never filled. */
@Composable
fun Button(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, contentPadding: PaddingValues? = null, content: @Composable RowScope.() -> Unit) =
    PillButton(onClick, modifier, enabled, main = true, contentPadding = contentPadding, content = content)

/**
 * Material's outlined button: a regular pill. Upstream's filter and sort dialogs mark the chosen
 * one of a row by another frame colour; a [border] that is not the pill's own colour is therefore
 * read as "chosen" and drawn as the thick pill.
 */
@Composable
fun OutlinedButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, border: BorderStroke? = null,
    @Suppress("UNUSED_PARAMETER") elevation: ButtonElevation? = null, contentPadding: PaddingValues? = null, content: @Composable RowScope.() -> Unit,
) {
    val ink = (border?.brush as? SolidColor)?.value
    val chosen = ink != null && ink != SkUi.color(SkRole.PILL_FRAME)
    PillButton(onClick, modifier, enabled, main = chosen || LocalSkMain.current, contentPadding = contentPadding, content = content)
}

/** Material's bare-text button: a regular pill, and the main one in a dialog's confirm slot. */
@Composable
fun TextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    PillButton(onClick, modifier, enabled, main = LocalSkMain.current, content = content)

@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true, @Suppress("UNUSED_PARAMETER") colors: SwitchColors? = null, @Suppress("UNUSED_PARAMETER") thumbContent: (@Composable () -> Unit)? = null) =
    SkSwitch(checked, onCheckedChange, modifier, enabled)

/** A selection mark, not a switch: Material's check box, in its own roles and never filled. */
@Composable
fun Checkbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true, @Suppress("UNUSED_PARAMETER") colors: CheckboxColors? = null) {
    val on = SkUi.color(SkRole.MARK_ON)
    val off = SkUi.color(SkRole.MARK_OFF)
    androidx.compose.material3.Checkbox(
        checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled,
        colors = CheckboxDefaults.colors(
            checkedColor = Color.Transparent, uncheckedColor = off, checkmarkColor = on,
            disabledCheckedColor = Color.Transparent, disabledUncheckedColor = off.copy(alpha = SK_DISABLED),
        ).copy(checkedBorderColor = on, uncheckedBorderColor = off),
    )
}

/** A selection mark: Material's radio button, in its own roles. */
@Composable
fun RadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val on = SkUi.color(SkRole.MARK_ON)
    val off = SkUi.color(SkRole.MARK_OFF)
    androidx.compose.material3.RadioButton(
        selected = selected, onClick = onClick, modifier = modifier, enabled = enabled,
        colors = RadioButtonDefaults.colors(
            selectedColor = on, unselectedColor = off,
            disabledSelectedColor = on.copy(alpha = SK_DISABLED), disabledUnselectedColor = off.copy(alpha = SK_DISABLED),
        ),
    )
}

/**
 * Material's filter chip: a selection control, not an action — an outlined pill, never filled.
 * Chosen: the thick frame and a bold label in its own role; not chosen: the thin frame and a
 * normal label in the dimmer one, so that the choice reads at a glance.
 */
@Composable
fun FilterChip(
    selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, leadingIcon: @Composable (() -> Unit)? = null, trailingIcon: @Composable (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") border: BorderStroke? = null,
) {
    val shape = skPillShape()
    val ink = SkUi.color(if (selected) SkRole.CHIP_ON else SkRole.CHIP_OFF)
    Row(
        modifier.alpha(if (enabled) 1f else SK_DISABLED).clip(shape).background(SkUi.color(SkRole.CHIP_GROUND))
            .skPillFrame(selected, ink, shape)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .defaultMinSize(minHeight = 32.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides ink,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                color = ink, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            ),
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(6.dp)) }
            label()
            if (trailingIcon != null) { Spacer(Modifier.width(6.dp)); trailingIcon() }
        }
    }
}

@Composable
fun Slider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0, onValueChangeFinished: (() -> Unit)? = null,
) {
    val active = SkUi.color(SkRole.SLIDER_ACTIVE)
    val track = SkUi.color(SkRole.SLIDER_TRACK)
    androidx.compose.material3.Slider(
        value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
        valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            thumbColor = active, activeTrackColor = active, inactiveTrackColor = track,
            activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
        ),
    )
}

/** The slider that keeps its own state: a round thumb on a thin line, in the slider's roles. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Slider(
    state: SliderState, modifier: Modifier = Modifier, onValueChange: ((Float) -> Unit)? = null, enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") colors: SliderColors? = null, onValueChangeFinished: (() -> Unit)? = null,
) {
    val active = SkUi.color(SkRole.SLIDER_ACTIVE)
    val roles = SliderDefaults.colors(
        thumbColor = active, activeTrackColor = active, inactiveTrackColor = SkUi.color(SkRole.SLIDER_TRACK),
        activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
    )
    androidx.compose.material3.Slider(
        state = state, onValueChange = onValueChange ?: { state.value = it }, modifier = modifier, enabled = enabled, colors = roles,
        onValueChangeFinished = onValueChangeFinished,
    )
}

/** Material's floating button: a round pill with the thick frame, never filled. */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") containerColor: Color? = null,
    @Suppress("UNUSED_PARAMETER") contentColor: Color? = null, content: @Composable () -> Unit,
) {
    val ink = SkUi.color(SkRole.PILL_TEXT)
    Box(
        modifier.size(56.dp).clip(CircleShape).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(true, SkUi.color(SkRole.PILL_FRAME), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { CompositionLocalProvider(LocalContentColor provides ink) { content() } }
}

/** Material's alert dialog: the theme's panel, with every button a pill and the confirm one the main. */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    @Suppress("UNUSED_PARAMETER") modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    SkDialog(
        onDismiss = onDismissRequest,
        buttons = {
            dismissButton?.invoke()
            CompositionLocalProvider(LocalSkMain provides true) { confirmButton() }
        },
    ) {
        if (icon != null || title != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    CompositionLocalProvider(LocalContentColor provides SkUi.color(SkRole.DIALOG_TITLE)) { icon() }
                    Spacer(Modifier.width(10.dp))
                }
                if (title != null) CompositionLocalProvider(
                    LocalContentColor provides SkUi.color(SkRole.DIALOG_TITLE),
                    LocalTextStyle provides MaterialTheme.typography.titleLarge.copy(
                        color = SkUi.color(SkRole.DIALOG_TITLE), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
                        fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)),
                    ),
                ) { title() }
            }
            Spacer(Modifier.height(12.dp))
        }
        text?.invoke()
    }
}

/** Material's drop-down menu, in the menu's roles. The frame and shape upstream asks for are the menu's own here. */
@Composable
fun DropdownMenu(
    expanded: Boolean, onDismissRequest: () -> Unit, modifier: Modifier = Modifier, @Suppress("UNUSED_PARAMETER") shape: Shape? = null,
    @Suppress("UNUSED_PARAMETER") border: BorderStroke? = null, content: @Composable ColumnScope.() -> Unit,
) = SkMenu(expanded, onDismissRequest, modifier.width(IntrinsicSize.Max), content)

/**
 * A row of a menu with Material's slots: a full-width outlined pill, 8 dp from the menu's sides and
 * 3 dp from its neighbours. [act] is the string that names the row; [SkMenuActs] knows by it the
 * icon, its colour, the › of a row that leads somewhere and the red of one that destroys.
 */
@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes act: Int = 0,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") contentPadding: PaddingValues? = null,
) {
    val how = SkMenuActs[act]
    val shape = skPillShape()
    val red = SkUi.color(SkRole.ICON_DELETE)
    val label = if (how?.destructive == true) red else SkUi.color(SkRole.MENU_LABEL)
    val width = SkUi.dp(SkSize.MENU_FRAME)
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp).alpha(if (enabled) 1f else SK_DISABLED).clip(shape)
            .then(if (width.value > 0f) Modifier.border(width, if (how?.destructive == true) red else SkUi.color(SkRole.MENU_FRAME), shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 42.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides label,
            LocalTextStyle provides LocalTextStyle.current.copy(color = label, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp),
        ) {
            if (how != null) {
                Icon(how.icon, null, tint = if (how.destructive) red else SkUi.color(how.tint), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
            } else if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(12.dp)) }
            Box(Modifier.weight(1f)) { text() }
            if (trailingIcon != null) { Spacer(Modifier.width(8.dp)); trailingIcon() }
            if (how?.opens == true) Text("›", color = label, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
