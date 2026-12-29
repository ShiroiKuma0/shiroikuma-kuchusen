package ac.mdiq.podcini.ui.sk

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A tab of [HouseTabBar]: its label, its icon in the colour of what the tab is, and a count after the label where there is one. */
class HouseTab(val key: String, val label: String, val icon: ImageVector, val tint: SkRole, val count: Int? = null)

/** The bar's height; the open tab fills it under [TOP], the tabs behind are [BEHIND] high. */
private val BAR = 42.dp
private val TOP = 4.dp
private val BEHIND = 34.dp

/** How far a tab's right side slants: also the gap between two tabs. */
private val SLANT = 10.dp

/** How strong a tab behind is drawn: its frame and its icon, against the open tab's. */
private const val FRAME_BEHIND = 0.65f
private const val ICON_BEHIND = 0.88f

/**
 * The house tab bar: one border line runs along the bottom of the bar, turns up the left side of
 * the open tab, runs along its top, slants down on its right and runs on under the rest. The tabs
 * behind are lower, each with its own outline at reduced strength. Nothing is filled. The tabs are
 * fixed by the app: a tap opens one, nothing more. With [preview] the bar is only drawn.
 */
@Composable
fun HouseTabBar(tabs: List<HouseTab>, currentKey: String, modifier: Modifier = Modifier, preview: Boolean = false, onOpen: (String) -> Unit) {
    val current = tabs.indexOfFirst { it.key == currentKey }
    val frame = SkUi.dp(SkSize.TAB_FRAME)
    val line = SkUi.color(SkRole.TAB_FRAME)
    val labelSp = SkUi.size(SkSize.TAB_LABEL).sp
    val iconSize = skIconSize(labelSp)
    // Where each tab stands in the row, from its left edge to its right one.
    val spans = remember { mutableStateMapOf<Int, IntRange>() }
    val scroll = rememberScrollState()
    // The open tab is brought into sight.
    LaunchedEffect(current, spans[current]) {
        val span = spans[current] ?: return@LaunchedEffect
        if (span.first < scroll.value) scroll.animateScrollTo(span.first)
        else if (span.last > scroll.value + scroll.viewportSize && scroll.viewportSize > 0) scroll.animateScrollTo(span.last - scroll.viewportSize)
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Row(
            Modifier.horizontalScroll(scroll).widthIn(min = maxWidth).height(BAR).drawBehind {
                val w = frame.toPx()
                if (w <= 0f) return@drawBehind
                val h = size.height - w / 2
                val slant = SLANT.toPx()
                val round = PathEffect.cornerPathEffect(8.dp.toPx())
                // The tabs behind: left side, top, slant.
                val behindTop = size.height - BEHIND.toPx() + w / 2
                spans.forEach { (i, span) ->
                    if (i == current || i >= tabs.size) return@forEach
                    val outline = Path().apply {
                        moveTo(span.first.toFloat(), h); lineTo(span.first.toFloat(), behindTop); lineTo(span.last - slant, behindTop); lineTo(span.last.toFloat(), h)
                    }
                    drawPath(outline, line.copy(alpha = line.alpha * FRAME_BEHIND), style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = round))
                }
                // The one line: along the bottom, round the open tab, and on.
                val open = spans[current]
                val border = Path().apply {
                    moveTo(0f, h)
                    if (open != null) {
                        val top = TOP.toPx() + w / 2
                        lineTo(open.first.toFloat(), h); lineTo(open.first.toFloat(), top); lineTo(open.last - slant, top); lineTo(open.last.toFloat(), h)
                    }
                    lineTo(size.width, h)
                }
                drawPath(border, line, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = round))
            },
            verticalAlignment = Alignment.Bottom,
        ) {
            Spacer(Modifier.width(8.dp))
            tabs.forEachIndexed { i, tab ->
                val front = i == current
                val ink = SkUi.color(if (front) SkRole.TAB_LABEL else SkRole.TAB_DIM)
                Row(
                    Modifier.onGloballyPositioned { val x = it.positionInParent().x.toInt(); val span = x..(x + it.size.width); if (spans[i] != span) spans[i] = span }
                        .height(if (front) BAR - TOP else BEHIND)
                        .then(if (preview) Modifier else Modifier.clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onOpen(tab.key) })
                        .padding(start = 12.dp, end = 8.dp + SLANT),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(tab.icon, null, tint = SkUi.color(tab.tint), modifier = Modifier.size(iconSize).alpha(if (front) 1f else ICON_BEHIND))
                    Spacer(Modifier.width(iconSize / 3))
                    Text(tab.label, color = ink, fontSize = labelSp, fontWeight = if (front) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
                    if (tab.count != null) Text("  " + tab.count, color = ink, fontSize = labelSp, fontWeight = if (front) FontWeight.Bold else null, maxLines = 1)
                }
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}
