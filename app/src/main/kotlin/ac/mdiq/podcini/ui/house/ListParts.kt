package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.specs.EpisodeFilter.EpisodesFilterGroup
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.reorderWith
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.sortPairOf
import ac.mdiq.podcini.ui.screens.QuickAccess
import ac.mdiq.podcini.ui.screens.facetsCustomTag
import ac.mdiq.podcini.ui.sk.FilterChip
import ac.mdiq.podcini.ui.sk.FilterFoldUnder
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterHeadState
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.xilinjia.krdb.query.RealmQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// What the pages that show found or gathered lists have in common: Facets, Search, Online search.

/** The orders the database cannot make, or makes by the letter (“10” before “9”); these are made here. */
private val MADE_HERE = EpisodeSortOrder.entries.filter { o ->
    listOf("TITLE", "EPISODE_FILENAME", "FEED_", "TRENDING", "TRACK_NUMBER", "RANDOM", "SMART_SHUFFLE").any { o.name.startsWith(it) }
}.toSet()

fun RealmQuery<Episode>.inOrder(order: EpisodeSortOrder): Flow<List<Episode>> =
    if (order in MADE_HERE) asFlow().map { r -> r.list.toMutableList().also { it.reorderWith(order) } }
    else sort(sortPairOf(order)).asFlow().map { it.list }

/** The head of a page: it begins under the clock of the status bar, whatever hangs down from it. */
@Composable
fun PageHead(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().background(ink(SkRole.GROUND)).statusBarsPadding().padding(start = 14.dp, end = 14.dp, top = 16.dp), content = content)

/** The fold-under in a page's head: at most as high as leaves room for the list, and scrolling. */
@Composable
fun FoldUnder(head: FilterHeadState, groups: List<FilterGroup>, onClear: () -> Unit, help: String? = null) {
    if (head.open) Box(Modifier.padding(bottom = 8.dp).heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
        if (help == null) FilterFoldUnder(head, groups, onClear) else FilterFoldUnder(head, groups, onClear, help = help)
    }
}

/** A podcast in a list: its cover, its name, who makes it, a line about it; [mark] stands on the cover's corner. */
@Composable
fun PodcastCard(cover: Any?, title: String, author: String?, line: String?, modifier: Modifier = Modifier, mark: ImageVector? = null, markTint: SkRole = SkRole.STATE_GOOD, lineIcon: ImageVector? = null, lineTint: SkRole = SkRole.ICON_CONTACT, onCover: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(modifier.fillMaxWidth().houseCard().combinedClickable(onLongClick = onLongClick, onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Cover(cover, Modifier.size(64.dp).then(if (onCover != null) Modifier.combinedClickable(onLongClick = onLongClick, onClick = onCover) else Modifier))
            if (mark != null) Icon(mark, null, tint = ink(markTint), modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).background(ink(SkRole.GROUND), CircleShape).padding(2.dp).size(18.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!author.isNullOrBlank()) Text(author, color = ink(SkRole.EPISODE_PODCAST), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!line.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                if (lineIcon != null) { Icon(lineIcon, null, tint = ink(lineTint), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp)) }
                Text(line, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink(SkRole.ICON_BUTTON), modifier = Modifier.size(24.dp))
    }
}

/** What a page says while it has nothing to show, with what can be done about it beneath. */
@Composable
fun EmptyNote(text: String, modifier: Modifier = Modifier, below: @Composable ColumnScope.() -> Unit = {}) = Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Text(text, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), textAlign = TextAlign.Center)
    below()
}

// ---------------------------------------------------------------- the facets

/** What a facet is called, its icon and the colour of what it gathers. */
class FacetLook(val name: Int, val icon: ImageVector, val tint: SkRole)

val QuickAccess.look: FacetLook get() = when (this) {
    QuickAccess.All, QuickAccess.None -> FacetLook(R.string.kuchusen_facet_all, Icons.Rounded.Apps, SkRole.ICON_VIEW)
    QuickAccess.New -> FacetLook(R.string.kuchusen_new_episodes, Icons.Rounded.FiberNew, SkRole.STATE_NEW)
    QuickAccess.Queued -> FacetLook(R.string.in_queue, Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.EPISODE_QUEUE_ICON)
    QuickAccess.Downloaded -> FacetLook(R.string.downloaded_label, Icons.Rounded.Verified, SkRole.ICON_MESSAGE)
    QuickAccess.History -> FacetLook(R.string.kuchusen_only_history, Icons.Rounded.History, SkRole.ICON_MESSAGE)
    QuickAccess.Liked -> FacetLook(R.string.kuchusen_facet_liked, Icons.Rounded.Star, SkRole.PODCAST_RATE_ICON)
    QuickAccess.Planned -> FacetLook(R.string.kuchusen_facet_planned, Icons.Rounded.WatchLater, SkRole.STATE_LATER)
    QuickAccess.Repeats -> FacetLook(R.string.kuchusen_facet_repeats, Icons.Rounded.Repeat, SkRole.STATE_AGAIN)
    QuickAccess.Due -> FacetLook(R.string.kuchusen_facet_due, Icons.Rounded.Notifications, SkRole.ICON_SHARE)
    QuickAccess.Todos -> FacetLook(R.string.kuchusen_facet_todos, Icons.Rounded.Checklist, SkRole.STATE_GOOD)
    QuickAccess.Timers -> FacetLook(R.string.kuchusen_facet_timers, Icons.Rounded.Alarm, SkRole.ICON_SHARE)
    QuickAccess.Commented -> FacetLook(R.string.kuchusen_facet_commented, Icons.AutoMirrored.Rounded.Comment, SkRole.ICON_MESSAGE)
    QuickAccess.Tagged -> FacetLook(R.string.kuchusen_facet_tagged, Icons.AutoMirrored.Rounded.Label, SkRole.ICON_CONTACT)
    QuickAccess.Recorded -> FacetLook(R.string.kuchusen_facet_recorded, Icons.Rounded.Bookmark, SkRole.ICON_BLOCK)
    QuickAccess.Chaptered -> FacetLook(R.string.kuchusen_facet_chaptered, Icons.Rounded.FormatListNumbered, SkRole.TAB_ICON_CHAPTERS)
    QuickAccess.Captions -> FacetLook(R.string.kuchusen_facet_captions, Icons.Rounded.ClosedCaption, SkRole.TAB_ICON_TRANSCRIPT)
    QuickAccess.Transcript -> FacetLook(R.string.kuchusen_facet_transcript, Icons.Rounded.Description, SkRole.TAB_ICON_TRANSCRIPT)
    QuickAccess.Archived -> FacetLook(R.string.kuchusen_facet_archived, Icons.Rounded.Inventory2, SkRole.STATE_OTHER)
    QuickAccess.Frozen -> FacetLook(R.string.kuchusen_facet_frozen, Icons.Rounded.AcUnit, SkRole.ICON_CONTACT)
    QuickAccess.Custom -> FacetLook(R.string.kuchusen_facet_custom, Icons.Rounded.Tune, SkRole.ICON_VIEW)
}

/** What the facet has already decided, so that its filters do not ask for it again. */
val QuickAccess.settled: Set<EpisodesFilterGroup> get() = when (this) {
    QuickAccess.Downloaded -> setOf(EpisodesFilterGroup.DOWNLOADED)
    QuickAccess.Commented -> setOf(EpisodesFilterGroup.OPINION)
    QuickAccess.Tagged -> setOf(EpisodesFilterGroup.TAGGED)
    QuickAccess.Chaptered -> setOf(EpisodesFilterGroup.CHAPTERS)
    QuickAccess.Captions -> setOf(EpisodesFilterGroup.CAPTIONS)
    QuickAccess.Transcript -> setOf(EpisodesFilterGroup.TRANSCRIPT)
    else -> emptySet()
}

@Composable
fun QuickAccess.words(): String = if (this == QuickAccess.Custom && facetsCustomTag.isNotBlank()) facetsCustomTag else stringResource(look.name)

/** The facets in the order they are offered; a list handed over by another page only while there is one. */
private fun offered() = listOf(
    QuickAccess.All, QuickAccess.New, QuickAccess.Queued, QuickAccess.Downloaded, QuickAccess.History, QuickAccess.Liked, QuickAccess.Planned, QuickAccess.Repeats, QuickAccess.Due, QuickAccess.Todos,
    QuickAccess.Timers, QuickAccess.Commented, QuickAccess.Tagged, QuickAccess.Recorded, QuickAccess.Chaptered, QuickAccess.Captions, QuickAccess.Transcript, QuickAccess.Archived, QuickAccess.Frozen,
) + if (facetsCustomTag.isNotBlank()) listOf(QuickAccess.Custom) else emptyList()

/** Asks which list to show: every facet at once, each a chip in its colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacetDialog(current: QuickAccess, onDismiss: () -> Unit, onPick: (QuickAccess) -> Unit) = SkDialog(onDismiss, stringResource(R.string.kuchusen_facet_pick), Icons.Rounded.Apps, wide = true, buttons = { SkPill(stringResource(R.string.cancel_label), onClick = onDismiss) }) {
    FlowRow(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (f in offered()) FilterChip(f.words(), ink(f.look.tint), on = f == current, icon = f.look.icon, wraps = true, onClick = { onPick(f); onDismiss() })
    }
}
