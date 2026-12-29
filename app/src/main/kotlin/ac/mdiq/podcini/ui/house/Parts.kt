package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.ui.sk.SkMenuItem
import androidx.compose.material.icons.rounded.History
import android.content.ClipboardManager
import androidx.core.content.getSystemService
import androidx.compose.material.icons.rounded.ContentPaste
import ac.mdiq.podcini.R
import ac.mdiq.podcini.utils.NetworkUtils.imageLoader
import ac.mdiq.podcini.storage.model.Chapter
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.ui.sk.SK_DISABLED
import ac.mdiq.podcini.ui.sk.SkMenu
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.skIconSize
import ac.mdiq.podcini.ui.sk.skPillFrame
import ac.mdiq.podcini.ui.sk.skPillShape
import ac.mdiq.podcini.ui.sk.skPillWidth
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.SelectAll
import ac.mdiq.podcini.ui.sk.SkPill
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest

// The building blocks of our own pages — Home, the podcast page, the episode page, the player: every colour and measure
// from the UI page's roles, every control an outlined pill or a round one, nothing filled.

/** From this width on a page stands in two panes. */
val TWO_PANES = 560.dp

@Composable
internal fun ink(role: SkRole): Color = SkUi.color(role)

@Composable
internal fun labelSize() = SkUi.size(SkSize.LABEL_SIZE).sp

@Composable
internal fun noteSize() = SkUi.size(SkSize.NOTE_SIZE).sp

// ---------------------------------------------------------------- words

/** An episode's title without the podcast's name in front: “In Moscow's Shadows 277: Orphan Books” reads “277 · Orphan Books”. */
fun shortTitle(title: String?, podcast: String?): String {
    val whole = title?.trim().orEmpty()
    fun plain(s: String) = s.replace('’', '\'').replace('‘', '\'')
    val name = podcast?.trim().orEmpty()
    var rest = whole
    if (name.length > 2 && plain(whole).startsWith(plain(name), ignoreCase = true)) {
        val after = whole.substring(name.length)
        // The name is a whole word of the title, not the beginning of a longer one.
        if (after.isNotEmpty() && !after[0].isLetter()) rest = after.trimStart(' ', ':', '-', '–', '—', '|', ',', '.', '/', '~', '･', '・')
    }
    if (rest.isBlank()) return whole
    val numbered = Regex("""^(#?\d{1,5})\s*[:.\-–—|]\s*(\S.*)$""").find(rest) ?: return rest
    // “10.5 ways” is no number and title.
    if (numbered.groupValues[2][0].isDigit()) return rest
    return numbered.groupValues[1] + " · " + numbered.groupValues[2]
}

fun Episode.shortTitle(): String = shortTitle(title, feed?.title)

/** A place in an episode: 14:08, 1:02:33. */
fun clock(ms: Int): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** A length in words: 25 s, 54 min, 2 h 5 min. */
@Composable
fun lengthWords(ms: Long): String {
    val s = ms / 1000
    return when {
        s < 60 -> stringResource(R.string.kuchusen_seconds, s.toInt())
        s < 3600 -> stringResource(R.string.kuchusen_minutes, ((s + 30) / 60).toInt().coerceAtMost(59))
        s % 3600 < 60 -> stringResource(R.string.kuchusen_hours, (s / 3600).toInt())
        else -> stringResource(R.string.kuchusen_hours_minutes, (s / 3600).toInt(), (s % 3600 / 60).toInt())
    }
}

/** “26 min left”. */
@Composable
fun leftWords(duration: Int, position: Int): String = stringResource(R.string.kuchusen_left, lengthWords((duration - position).coerceAtLeast(0).toLong()))

@Composable
fun episodesWords(n: Int): String = pluralStringResource(R.plurals.kuchusen_episodes, n, n)

// ---------------------------------------------------------------- buttons

/**
 * An icon as a round pill. [main] is the one action of its block (thick frame); [tint] says what it does.
 */
@Composable
fun RoundButton(
    icon: ImageVector, label: String?, modifier: Modifier = Modifier, size: Dp = 42.dp, main: Boolean = false, tint: SkRole = SkRole.PILL_TEXT,
    frame: SkRole = SkRole.PILL_FRAME, enabled: Boolean = true, iconSize: Dp = size * 0.56f, onLongClick: (() -> Unit)? = null, onClick: () -> Unit,
) = RoundBox(label, modifier, size, main, frame, enabled, onLongClick, onClick) { Icon(icon, null, tint = ink(tint), modifier = Modifier.size(iconSize)) }

@Composable
fun RoundBox(
    label: String?, modifier: Modifier = Modifier, size: Dp = 42.dp, main: Boolean = false, frame: SkRole = SkRole.PILL_FRAME, enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null, onClick: () -> Unit, content: @Composable () -> Unit,
) {
    Box(
        modifier.size(size).alpha(if (enabled) 1f else SK_DISABLED).clip(CircleShape).background(ink(SkRole.PILL_GROUND)).skPillFrame(main, ink(frame), CircleShape)
            .combinedClickable(enabled = enabled, role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Play or pause: the main round button. */
@Composable
fun PlayButton(playing: Boolean, modifier: Modifier = Modifier, size: Dp = 50.dp, main: Boolean = true, role: SkRole = SkRole.PLAYER_PLAY, note: String? = null, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    RoundBox(stringResource(if (playing) R.string.pause_label else R.string.play_label), modifier, size, main, role, onLongClick = onLongClick, onClick = onClick) {
        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = ink(role), modifier = Modifier.size(size * 0.62f))
        if (note != null) Text(note, color = ink(role), fontSize = 9.sp, lineHeight = 9.sp, modifier = Modifier.padding(top = size * 0.7f))
    }
}

/** Back or forward by [seconds], the number inside the arrow — whatever number is set. */
@Composable
fun SkipButton(seconds: Int, forward: Boolean, modifier: Modifier = Modifier, size: Dp = 40.dp, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val says = stringResource(if (forward) R.string.kuchusen_forward else R.string.kuchusen_back, seconds)
    RoundBox(says, modifier, size, false, SkRole.PLAYER_SKIP, onLongClick = onLongClick, onClick = onClick) {
        val color = ink(SkRole.PLAYER_SKIP)
        Icon(Icons.Rounded.Replay, null, tint = color, modifier = Modifier.size(size * 0.72f).scale(if (forward) -1f else 1f, 1f))
        Text(seconds.toString(), color = color, fontWeight = FontWeight.Bold, fontSize = (size.value * if (seconds > 99) 0.17f else 0.22f).sp, lineHeight = (size.value * 0.24f).sp, modifier = Modifier.padding(top = size * 0.09f))
    }
}

/** The round ⋮ button with its menu. */
@Composable
fun MoreButton(modifier: Modifier = Modifier, size: Dp = 40.dp, icon: ImageVector = Icons.Rounded.MoreVert, label: String = stringResource(R.string.kuchusen_menu), onHold: (() -> Unit)? = null, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        RoundButton(icon, label, size = size, onLongClick = onHold) { open = true }
        SkMenu(open, { open = false }) { menu { open = false } }
    }
}

/** A tool of the player's shelf: the coloured icon over its word. */
@Composable
fun ToolButton(icon: ImageVector, label: String, tint: SkRole, modifier: Modifier = Modifier, on: Boolean = false, enabled: Boolean = true, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.alpha(if (enabled) 1f else SK_DISABLED).clip(shape).then(if (on) Modifier.border(skPillWidth(true), ink(tint), shape) else Modifier)
            .combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = { if (enabled) onClick() }).padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = ink(tint), modifier = Modifier.size(26.dp))
        Text(label, color = ink(SkRole.PILL_TEXT), fontSize = (SkUi.size(SkSize.NOTE_SIZE) - 1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------- covers and headings

/** A cover in its frame, with rounded corners. */
@Composable
fun Cover(model: Any?, modifier: Modifier = Modifier, radius: Dp = 12.dp, framed: Boolean = true) {
    val shape = RoundedCornerShape(radius)
    val context = LocalContext.current
    val request = remember(model) { ImageRequest.Builder(context).data(model).memoryCachePolicy(CachePolicy.ENABLED).build() }
    AsyncImage(
        model = request, imageLoader = imageLoader, contentDescription = null, contentScale = ContentScale.Crop,
        placeholder = painterResource(R.drawable.ic_launcher_sk_foreground), error = painterResource(R.drawable.ic_launcher_sk_foreground), fallback = painterResource(R.drawable.ic_launcher_sk_foreground),
        modifier = modifier.clip(shape).background(ink(SkRole.CARD_GROUND)).then(if (framed) Modifier.border(skPillWidth(false), ink(SkRole.CARD_FRAME), shape) else Modifier),
    )
}

fun Feed.cover(): String? = images.firstOrNull()?.href
fun Episode.cover(): String? = images.firstOrNull()?.href ?: feed?.images?.firstOrNull()?.href

/** A heading of a page: the coloured icon, the underlined bold words, and what stands at the right end. */
@Composable
fun PageHeading(text: String, icon: ImageVector, tint: SkRole, modifier: Modifier = Modifier, end: @Composable RowScope.() -> Unit = {}) {
    val size = SkUi.size(SkSize.HEADING_SIZE).sp
    val color = ink(SkRole.TEXT_HEADING)
    Row(modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink(tint), modifier = Modifier.size(skIconSize(size)))
        Spacer(Modifier.width(10.dp))
        Text(text, color = color, fontSize = size, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline, modifier = Modifier.weight(1f))
        end()
    }
}

/** A framed card: its ground, its frame — thick for the one that matters — and round corners. */
@Composable
fun Modifier.houseCard(main: Boolean = false, frame: SkRole = SkRole.CARD_FRAME, ground: SkRole = SkRole.CARD_GROUND, radius: Dp = SkUi.dp(SkSize.CARD_RADIUS)): Modifier {
    val shape = RoundedCornerShape(radius)
    val width = if (main) skPillWidth(true) else SkUi.dp(SkSize.CARD_FRAME)
    return clip(shape).background(ink(ground)).then(if (width.value > 0f) Modifier.border(width, ink(frame), shape) else Modifier)
}

// ---------------------------------------------------------------- search

/** The search field of a page: a round field with the count of what is found and, inside at its right end, what was searched before ([history]) and the page's ⋮. */
@Composable
fun SearchPill(
    text: String, hint: String, modifier: Modifier = Modifier, found: Int? = null, total: Int? = null, onSearch: (() -> Unit)? = null, onText: (String) -> Unit,
    onPaste: ((String) -> Unit)? = null, history: List<String> = emptyList(), onHistory: (String) -> Unit = {}, onMenuHold: (() -> Unit)? = null, menu: (@Composable ColumnScope.(close: () -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).clip(skPillShape()).border(skPillWidth(false), ink(SkRole.FIELD_FRAME), skPillShape()).padding(start = 16.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, if (onSearch != null) stringResource(R.string.search_label) else null, tint = ink(SkRole.ICON_VIEW),
            modifier = Modifier.clip(CircleShape).then(if (onSearch != null) Modifier.clickable { focus.clearFocus(); onSearch() } else Modifier).size(24.dp))
        Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            if (text.isEmpty()) Text(hint, color = ink(SkRole.TEXT_NOTE).copy(alpha = 0.7f), fontSize = labelSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                text, onText, singleLine = true, textStyle = TextStyle(color = ink(SkRole.FIELD_TEXT), fontSize = labelSize()), cursorBrush = SolidColor(ink(SkRole.FIELD_CURSOR)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); onSearch?.invoke() }), modifier = Modifier.fillMaxWidth(),
            )
        }
        if (text.isNotEmpty()) Box(Modifier.size(38.dp).clip(CircleShape).clickable { onText("") }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, stringResource(R.string.sk_ui_search_clear), tint = ink(SkRole.ICON_BUTTON), modifier = Modifier.size(20.dp))
        }
        else if (onPaste != null) SkPill(stringResource(R.string.kuchusen_paste), Modifier.padding(end = 4.dp), icon = Icons.Rounded.ContentPaste, iconTint = ink(SkRole.ICON_SHARE)) {
            focus.clearFocus()
            context.getSystemService<ClipboardManager>()?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(onPaste)
        }
        if (found != null) {
            Text(found.toString(), color = ink(SkRole.FILTER_COUNT), fontSize = labelSize(), fontWeight = FontWeight.Bold)
            if (total != null) Text(" / $total", color = ink(SkRole.TEXT_NOTE), fontSize = labelSize())
            Spacer(Modifier.width(6.dp))
        }
        if (history.isNotEmpty()) MoreButton(Modifier.padding(end = 4.dp), size = 38.dp, icon = Icons.Rounded.History, label = stringResource(R.string.kuchusen_searched_before)) { close ->
            for (h in history) SkMenuItem(h, icon = Icons.Rounded.History, tint = SkRole.ICON_MESSAGE, onClick = { close(); focus.clearFocus(); onHistory(h) })
        }
        if (menu != null) MoreButton(size = 38.dp, onHold = onMenuHold, menu = menu)
    }
}

// ---------------------------------------------------------------- the seek bar

/**
 * How far an episode is played, split where its chapters begin: the part played in one colour, what is loaded in a second,
 * the rest in a third. With [onSeek] it has a knob and is dragged or tapped; [onDrag] tells the place under the finger while
 * it is held, and null when it is let go.
 */
@Composable
fun SeekBar(
    duration: Int, position: Int, modifier: Modifier = Modifier, chapters: List<Chapter> = emptyList(), buffered: Int = 0,
    height: Dp = SkUi.dp(SkSize.PLAYER_SEEK_HEIGHT), onDrag: ((Int?) -> Unit)? = null, onSeek: ((Int) -> Unit)? = null,
) {
    val played = ink(SkRole.PLAYER_SEEK)
    val loaded = ink(SkRole.PLAYER_SEEK_BUFFER)
    val rest = ink(SkRole.PLAYER_SEEK_REST)
    val length = duration.coerceAtLeast(1)
    var held by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val drag by rememberUpdatedState(onDrag)
    val total by rememberUpdatedState(length)
    val starts = remember(chapters.size, length) {
        (listOf(0L) + chapters.map { it.start }).filter { it in 0 until length }.distinct().sorted().map { it.toFloat() / length }
    }
    val at = held ?: (position.toFloat() / length).coerceIn(0f, 1f)
    val touch = if (onSeek == null) Modifier else Modifier.pointerInput(Unit) {
        detectTapGestures { p -> seek?.invoke((p.x / size.width * total).toInt().coerceIn(0, total)) }
    }.pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = { p -> held = (p.x / size.width).coerceIn(0f, 1f) },
            onDragEnd = { held?.let { seek?.invoke((it * total).toInt()) }; held = null; drag?.invoke(null) },
            onDragCancel = { held = null; drag?.invoke(null) },
        ) { change, _ ->
            change.consume()
            held = (change.position.x / size.width).coerceIn(0f, 1f)
            drag?.invoke((held!! * total).toInt())
        }
    }
    Canvas(modifier.fillMaxWidth().height(if (onSeek != null) maxOf(26.dp, height * 3) else height).then(touch)) {
        val h = height.toPx()
        val top = (size.height - h) / 2
        val gap = if (starts.size > 1) 3.dp.toPx() else 0f
        val round = CornerRadius(h / 2, h / 2)
        fun part(from: Float, to: Float, color: Color) { if (to > from) drawRoundRect(color, Offset(from, top), Size(to - from, h), round) }
        starts.forEachIndexed { i, start ->
            val from = start * size.width
            val end = (starts.getOrNull(i + 1) ?: 1f) * size.width
            val to = if (i < starts.size - 1) maxOf(end - gap, from + 1.5f.dp.toPx()) else end
            part(from, to, rest)
            if (buffered > 0) part(from, minOf(to, size.width * buffered / 100f), loaded)
            part(from, minOf(to, size.width * at), played)
        }
        if (onSeek != null) drawCircle(played, radius = if (held != null) h * 1.6f else h * 1.25f, center = Offset((size.width * at).coerceIn(h, size.width - h), size.height / 2))
    }
}

// ---------------------------------------------------------------- chapters

/** The chapters of an episode: when each begins, its title and its length; the one that plays now stands in a thick pill. */
@Composable
fun ChapterList(chapters: List<Chapter>, duration: Int, current: Int, modifier: Modifier = Modifier, onLink: (String) -> Unit, onOpen: (Int) -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        chapters.forEachIndexed { i, chapter ->
            val now = i == current
            val end = chapters.getOrNull(i + 1)?.start ?: duration.toLong()
            val text = ink(if (now) SkRole.CHAPTER_ON else if (i < current) SkRole.LIST_SECONDARY else SkRole.LIST_PRIMARY)
            Row(
                Modifier.fillMaxWidth().clip(skPillShape()).then(if (now) Modifier.skPillFrame(true, ink(SkRole.CHAPTER_ON)) else Modifier)
                    .combinedClickable(onClick = { onOpen(i) }, onLongClick = chapter.link?.takeIf { it.isNotBlank() }?.let { { onLink(it) } }).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(clock(chapter.start.toInt()), color = text, fontSize = labelSize(), fontWeight = if (now) FontWeight.Bold else null, modifier = Modifier.widthIn(min = 62.dp))
                Text(chapter.title ?: stringResource(R.string.kuchusen_untitled), color = text, fontSize = labelSize(), fontWeight = if (now) FontWeight.Bold else null, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                if (now) Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = ink(SkRole.EPISODE_PLAY_ICON), modifier = Modifier.size(20.dp))
                else if (end > chapter.start) Text(lengthWords(end - chapter.start), color = ink(SkRole.CHAPTER_TIME), fontSize = noteSize())
            }
        }
    }
}

// ---------------------------------------------------------------- selection

/** The bar over a list while several of its rows are selected: how many, everything above, everything below, all, and what to do with them. */
@Composable
fun SelectBar(count: Int, total: Int, modifier: Modifier = Modifier, onAbove: () -> Unit, onBelow: () -> Unit, onAll: () -> Unit, onClose: () -> Unit, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().houseCard(main = true, frame = SkRole.ACCENT, ground = SkRole.GROUND, radius = 28.dp).padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.Close, stringResource(R.string.kuchusen_select_end), size = 40.dp, onClick = onClose)
        Text("$count / $total", color = ink(SkRole.FILTER_COUNT), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
        RoundButton(Icons.Rounded.ArrowUpward, stringResource(R.string.kuchusen_select_above), size = 40.dp, onClick = onAbove)
        RoundButton(Icons.Rounded.ArrowDownward, stringResource(R.string.kuchusen_select_below), size = 40.dp, onClick = onBelow)
        RoundButton(if (count == total) Icons.Rounded.Deselect else Icons.Rounded.SelectAll, stringResource(R.string.kuchusen_select_all), size = 40.dp, onClick = onAll)
        Box {
            SkPill(stringResource(R.string.kuchusen_actions), main = true, opens = true, enabled = count > 0) { open = true }
            SkMenu(open, { open = false }) { menu { open = false } }
        }
    }
}
