package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.ui.sk.SkRole
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Rearranges a list of episodes by their handles: the cards make room under the finger, whatever their heights are. */
class RowMover internal constructor(private val list: LazyListState) {
    /** The episodes as they stand, also while one of them is carried. */
    val rows = mutableStateListOf<Episode>()

    /** The episode that is carried, and how far it stands from its place. */
    var held by mutableStateOf<Long?>(null)
        private set
    var shift by mutableFloatStateOf(0f)
        private set
    private var changed = false
    private var waiting: List<Episode>? = null

    internal fun load(episodes: List<Episode>) {
        if (held != null) { waiting = episodes; return }
        rows.clear()
        rows.addAll(episodes)
    }

    internal fun take(id: Long) { held = id; shift = 0f; changed = false; waiting = null }

    internal fun carry(by: Float) { shift += by; settle() }

    /** Changes places with the neighbour whose middle was passed. */
    private fun settle() {
        val seen = list.layoutInfo.visibleItemsInfo
        val me = seen.find { it.key == held } ?: return
        // The last change is not laid out yet; the next movement goes on from there.
        if (rows.getOrNull(me.index)?.id != held) return
        val top = me.offset + shift
        val down = seen.find { it.index == me.index + 1 && top + me.size > it.offset + it.size / 2f }
        val up = seen.find { it.index == me.index - 1 && top < it.offset + it.size / 2f }
        val to = down ?: up ?: return
        if (to.index !in rows.indices) return
        // The list holds on to the first card in sight; when that one moves, it would run along with it.
        if (me.index == list.firstVisibleItemIndex || to.index == list.firstVisibleItemIndex) list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        rows.add(to.index, rows.removeAt(me.index))
        shift = top - (if (down != null) to.offset + to.size - me.size else to.offset)
        changed = true
    }

    /** At the upper or lower edge the list runs on under the carried card. */
    internal suspend fun runOn() {
        val info = list.layoutInfo
        val me = info.visibleItemsInfo.find { it.key == held } ?: return
        val top = me.offset + shift
        val by = when {
            top < info.viewportStartOffset && list.canScrollBackward -> -EDGE_SPEED
            top + me.size > info.viewportEndOffset && list.canScrollForward -> EDGE_SPEED
            else -> return
        }
        shift += list.scrollBy(by)
        settle()
    }

    /** Lets go; true when the order is another one now. */
    internal fun release(): Boolean {
        held = null
        shift = 0f
        if (!changed) waiting?.let(::load)
        waiting = null
        return changed
    }

    private companion object { const val EDGE_SPEED = 14f }
}

@Composable
fun rememberRowMover(list: LazyListState, episodes: List<Episode>): RowMover {
    val mover = remember(list) { RowMover(list).also { it.load(episodes) } }
    LaunchedEffect(episodes) { mover.load(episodes) }
    LaunchedEffect(mover.held) { while (mover.held != null) { mover.runOn(); withFrameNanos { } } }
    return mover
}

/** The handle at the left of a card. */
@Composable
fun MoveHandle(mover: RowMover, id: Long, onMoved: (List<Episode>) -> Unit) {
    val moved by rememberUpdatedState(onMoved)
    Icon(Icons.Rounded.DragIndicator, stringResource(R.string.kuchusen_move), tint = ink(SkRole.ICON_BUTTON), modifier = Modifier
        .draggable(rememberDraggableState { mover.carry(it) }, Orientation.Vertical, onDragStarted = { mover.take(id) }, onDragStopped = { if (mover.release()) moved(mover.rows.toList()) })
        .padding(end = 8.dp, top = 12.dp, bottom = 12.dp).size(26.dp))
}
