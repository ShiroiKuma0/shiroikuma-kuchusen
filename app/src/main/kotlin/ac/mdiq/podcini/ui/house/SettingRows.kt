package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.specs.AVQuality
import ac.mdiq.podcini.storage.specs.VideoMode
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSwitch
import ac.mdiq.podcini.ui.sk.SkTextField
import ac.mdiq.podcini.ui.sk.skIconSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// The rows of a page of settings: a thin rule at the left, the bold label with its icon, what is set at the right, and beneath
// it what the setting does.

/** A setting. [end] stands at the right of its label, [below] between the label and [note]. */
@Composable
fun SettingRow(label: String, note: String?, icon: ImageVector, tint: SkRole, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, end: @Composable RowScope.() -> Unit = {}, below: (@Composable ColumnScope.() -> Unit)? = null) {
    val rule = ink(SkRole.ROW_RULE)
    Column(modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 5.dp)
        .drawBehind { drawRect(rule, Offset.Zero, Size(2.dp.toPx(), size.height)) }.padding(start = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = ink(tint), modifier = Modifier.size(skIconSize(labelSize())))
            Text(label, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            end()
        }
        below?.invoke(this)
        if (!note.isNullOrBlank()) SettingNote(note)
    }
}

/** What a setting does, or what holds for the whole page. */
@Composable
fun SettingNote(text: String, modifier: Modifier = Modifier) = Text(text, modifier.padding(top = 2.dp), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())

@Composable
fun SettingSwitch(label: String, note: String?, icon: ImageVector, tint: SkRole, checked: Boolean, onChange: (Boolean) -> Unit) =
    SettingRow(label, note, icon, tint, onClick = { onChange(!checked) }, end = { SkSwitch(checked, null) })

/** A setting whose value stands in a pill; the pill asks for another. */
@Composable
fun SettingValue(label: String, value: String, note: String?, icon: ImageVector, tint: SkRole, onClick: () -> Unit) =
    SettingRow(label, note, icon, tint, end = { SkPill(value, Modifier.widthIn(max = 240.dp), opens = true, onClick = onClick) })

/** A setting with a few values, all of them in sight: the one that is set has the thick pill. */
@Composable
fun SettingChoice(label: String, note: String?, icon: ImageVector, tint: SkRole, options: List<String>, chosen: Int, enabled: (Int) -> Boolean = { true }, onChoose: (Int) -> Unit) =
    SettingRow(label, note, icon, tint, below = {
        androidx.compose.foundation.layout.FlowRow(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { i, o -> SkPill(o, main = i == chosen, enabled = enabled(i), onClick = { onChoose(i) }) }
        }
    })

/** Asks for one of several values: each a pill over the whole width, the present one thick. */
@Composable
fun <T> ChoiceDialog(title: String, icon: ImageVector, options: List<Pair<T, String>>, current: T?, onDismiss: () -> Unit, note: String? = null, onPick: (T) -> Unit) =
    SkDialog(onDismiss, title, icon, buttons = { SkPill(stringResource(R.string.cancel_label), onClick = onDismiss) }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (note != null) SettingNote(note)
            for ([value, words] in options) SkPill(words, Modifier.fillMaxWidth(), main = value == current, fillWidth = true) { onPick(value); onDismiss() }
        }
    }

/** One number [NumbersDialog] asks for. */
class AskedNumber(val label: String, val value: Int)

/** Asks for whole numbers, none of them below [least]. */
@Composable
fun NumbersDialog(title: String, icon: ImageVector, numbers: List<AskedNumber>, onDismiss: () -> Unit, note: String? = null, least: Int = 0, onOk: (List<Int>) -> Unit) {
    val typed = remember { mutableStateListOf(*numbers.map { it.value.toString() }.toTypedArray()) }
    var bad by remember { mutableStateOf(false) }
    SkDialog(onDismiss, title, icon, buttons = {
        SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
        SkPill(stringResource(R.string.kuchusen_save), main = true) {
            val values = typed.map { it.trim().toIntOrNull() }
            bad = values.any { it == null || it < least }
            if (!bad) { onOk(values.filterNotNull()); onDismiss() }
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            numbers.forEachIndexed { i, n ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(n.label, color = ink(SkRole.DIALOG_TEXT), fontSize = labelSize(), modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    SkTextField(typed[i], { typed[i] = it }, Modifier.width(110.dp), singleLine = true, numeric = true)
                }
            }
            if (bad) Text(stringResource(R.string.kuchusen_whole_number, least), color = ink(SkRole.WARNING), fontSize = noteSize())
            if (note != null) SettingNote(note)
        }
    }
}

/** Asks for a line of text or two; [refuse] says why what was typed cannot be taken, or null. */
@Composable
fun TextsDialog(title: String, icon: ImageVector, hints: List<String>, first: List<String>, onDismiss: () -> Unit, note: String? = null, secret: Int = -1, refuse: (List<String>) -> String? = { null }, onOk: (List<String>) -> Unit) {
    val typed = remember { mutableStateListOf(*first.toTypedArray()) }
    var why by remember { mutableStateOf<String?>(null) }
    SkDialog(onDismiss, title, icon, buttons = {
        SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
        SkPill(stringResource(R.string.kuchusen_save), main = true) {
            why = refuse(typed.toList())
            if (why == null) { onOk(typed.toList()); onDismiss() }
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            typed.forEachIndexed { i, t -> SkTextField(t, { typed[i] = it }, singleLine = true, hint = hints.getOrElse(i) { "" }, secret = i == secret) }
            why?.let { Text(it, color = ink(SkRole.WARNING), fontSize = noteSize()) }
            if (note != null) SettingNote(note)
        }
    }
}

/** A value that is only read. */
@Composable
fun SettingText(text: String) = Text(text, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), modifier = Modifier.padding(vertical = 4.dp))

// ---------------------------------------------------------------- values in words

@Composable
fun AVQuality.words(): String = stringResource(when (this) {
    AVQuality.GLOBAL -> R.string.global
    AVQuality.LOW -> R.string.kuchusen_low
    AVQuality.MEDIUM -> R.string.kuchusen_middle
    AVQuality.HIGH -> R.string.kuchusen_high
})

@Composable
fun VideoMode.words(): String = stringResource(when (this) {
    VideoMode.DEFAULT -> R.string.global
    VideoMode.WINDOW -> R.string.video_mode_window
    VideoMode.FULL_SCREEN -> R.string.video_mode_fullscreen
    VideoMode.AUDIO_ONLY -> R.string.video_mode_audio_only
})

@Composable
fun Feed.AudioType.words(): String = stringResource(when (this) {
    Feed.AudioType.UNKNOWN -> R.string.kuchusen_unknown
    Feed.AudioType.SPEECH -> R.string.kuchusen_speech
    Feed.AudioType.MUSIC -> R.string.kuchusen_music
    Feed.AudioType.MOVIE -> R.string.kuchusen_movie
})
