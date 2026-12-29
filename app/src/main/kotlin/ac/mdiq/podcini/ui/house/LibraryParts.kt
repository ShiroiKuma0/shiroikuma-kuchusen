package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.SubscriptionsPrefs
import ac.mdiq.podcini.storage.model.Volume
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.specs.FeedFilter
import ac.mdiq.podcini.storage.specs.FeedFilter.FeedFilterGroup
import ac.mdiq.podcini.storage.specs.FeedFilter.States
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.ui.screens.FeedDateSortIndex
import ac.mdiq.podcini.ui.screens.FeedPropertySortIndex
import ac.mdiq.podcini.ui.screens.FeedSortIndex
import ac.mdiq.podcini.ui.screens.FeedTimeSortIndex
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterState
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.utils.formatDateTimeFlex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

// The library: how a podcast stands, what it can be filtered and sorted by, and its card.

/** How a podcast stands: a failed refresh comes before everything else. */
enum class FeedStanding { FRESH, QUIET, FAILED }

fun Feed.standing(fresh: Map<Long, Int>): FeedStanding = when {
    lastUpdateFailed -> FeedStanding.FAILED
    (fresh[id] ?: 0) > 0 -> FeedStanding.FRESH
    else -> FeedStanding.QUIET
}

@Composable
fun standings(counts: Map<FeedStanding, Int>): List<FilterState> = FeedStanding.entries.map { s ->
    val n = counts[s] ?: 0
    when (s) {
        FeedStanding.FRESH -> FilterState("s:" + s.name, stringResource(R.string.kuchusen_new_episodes), ink(SkRole.STATE_NEW), Icons.Rounded.FiberNew, n)
        FeedStanding.QUIET -> FilterState("s:" + s.name, stringResource(R.string.kuchusen_nothing_new), ink(SkRole.STATE_OTHER), Icons.Rounded.Check, n)
        FeedStanding.FAILED -> FilterState("s:" + s.name, stringResource(R.string.kuchusen_failed), ink(SkRole.HOME_ERROR), Icons.Rounded.Warning, n)
    }
}

/** What stands in the filter row of the library before anything was pinned by hand. */
val LIBRARY_PINS = listOf("s:FRESH", "s:FAILED", "order:TITLE")

/**
 * The orders of the library. [property] is the field the database sorts by; “sortValue” is one that is measured first, from the
 * episodes of each podcast. A [rising] one begins with A when it is chosen, the others with the latest or the most.
 */
enum class LibrarySort(val label: Int, val index: FeedSortIndex, val sub: Int, val property: String, val rising: Boolean = false) {
    TITLE(R.string.title, FeedSortIndex.Feed, FeedPropertySortIndex.Title.code, "eigenTitle", rising = true),
    PUBLISHED(R.string.kuchusen_sort_published, FeedSortIndex.Date, FeedDateSortIndex.Publish.code, "sortValue"),
    PLAYED(R.string.kuchusen_sort_played, FeedSortIndex.Date, FeedDateSortIndex.Played.code, "sortValue"),
    TOTAL(R.string.kuchusen_sort_total, FeedSortIndex.Feed, FeedPropertySortIndex.TotleDuration.code, "totleDuration"),
    COUNT(R.string.kuchusen_sort_count, FeedSortIndex.Count, 0, "sortValue"),
    REFRESHED(R.string.kuchusen_sort_refreshed, FeedSortIndex.Feed, FeedPropertySortIndex.Updated.code, "lastUpdateTime"),
    AUTHOR(R.string.author, FeedSortIndex.Feed, FeedPropertySortIndex.Author.code, "author", rising = true),
    RATING(R.string.rating_label, FeedSortIndex.Feed, FeedPropertySortIndex.Rating.code, "rating"),
    SCORE(R.string.score, FeedSortIndex.Feed, FeedPropertySortIndex.Score.code, "score"),
    SCORES(R.string.kuchusen_sort_scores, FeedSortIndex.Feed, FeedPropertySortIndex.ScoreCount.code, "scoreCount"),
    OPENED(R.string.kuchusen_sort_opened, FeedSortIndex.Feed, FeedPropertySortIndex.Visited.code, "lastVisited"),
    PLAYED_FROM(R.string.kuchusen_sort_played_from, FeedSortIndex.Feed, FeedPropertySortIndex.PlayedFrom.code, "lastPlayed"),
    DOWNLOADED(R.string.kuchusen_sort_downloaded, FeedSortIndex.Date, FeedDateSortIndex.Downloaded.code, "sortValue"),
    AVERAGE(R.string.kuchusen_sort_average, FeedSortIndex.Time, FeedTimeSortIndex.Average.code, "sortValue"),
    SHORTEST(R.string.kuchusen_sort_shortest, FeedSortIndex.Time, FeedTimeSortIndex.Min.code, "sortValue"),
    LONGEST(R.string.kuchusen_sort_longest, FeedSortIndex.Time, FeedTimeSortIndex.Max.code, "sortValue"),
    COMMENTED(R.string.kuchusen_sort_commented, FeedSortIndex.Feed, FeedPropertySortIndex.Commented.code, "commentTime"),
    EPISODE_COMMENTED(R.string.kuchusen_sort_episode_commented, FeedSortIndex.Date, FeedDateSortIndex.Commented.code, "sortValue"),
    EPISODE_RATED(R.string.kuchusen_sort_episode_rated, FeedSortIndex.Date, FeedDateSortIndex.Rated.code, "sortValue"),
    FULLY_REFRESHED(R.string.kuchusen_sort_fully_refreshed, FeedSortIndex.Feed, FeedPropertySortIndex.FullUpdate.code, "lastFullUpdateTime");

    val measured get() = property == "sortValue"
}

val SubscriptionsPrefs.sort: LibrarySort get() {
    val sub = when (sortIndex) {
        FeedSortIndex.Feed.code -> propertySortIndex
        FeedSortIndex.Date.code -> dateSortIndex
        FeedSortIndex.Time.code -> timeSortIndex
        else -> 0
    }
    return LibrarySort.entries.find { it.index.code == sortIndex && it.sub == sub } ?: if (sortIndex == FeedSortIndex.Time.code) LibrarySort.TOTAL else LibrarySort.TITLE
}

/** What of the library's filters is not kept: gone when the page is left. */
data class LibraryNarrow(val query: String = "", val state: String? = null, val tags: Set<String> = emptySet(), val languages: Set<String> = emptySet(), val queues: Set<Long> = emptySet())

/** Stands among the tags or languages chosen for “none at all”. */
const val NO_WORD = ""
/** Stands among the queues chosen for “no queue”; upstream keeps -2 with such a podcast. */
const val NO_QUEUE = -2L

/** What of the count of episodes is counted; nothing chosen counts them all. */
class Counted(val states: Set<String>, val ratings: Set<String>, val downloaded: Int, val commented: Int)

@Composable
fun libraryFilters(
    filter: FeedFilter, narrow: LibraryNarrow, states: List<FilterState>, sort: LibrarySort, ascending: Boolean, counted: Counted, tags: List<String>, languages: List<String>, queues: List<Pair<Long, String>>,
    onFilter: (Set<String>) -> Unit, onNarrow: (LibraryNarrow) -> Unit, onSort: (LibrarySort) -> Unit, onUnsorted: () -> Unit, onCounted: (Counted) -> Unit,
): PodcastFilters {
    val on = filter.properties
    fun toggle(id: String, others: List<String> = emptyList()) = onFilter(if (id in on) on - id else on - others.toSet() + id)

    val groups = mutableListOf<FilterGroup>()
    groups += stateGroup(states, narrow.state) { onNarrow(narrow.copy(state = it)) }

    // What a podcast has or lacks: two lines, one for either answer.
    val traits = listOf(
        Triple(R.string.kuchusen_kept_updated, States.keepUpdated, States.not_keepUpdated), Triple(R.string.kuchusen_comment, States.has_comments, States.no_comments), Triple(R.string.kuchusen_video, States.has_video, States.no_video),
        Triple(R.string.kuchusen_skips, States.has_skips, States.no_skips), Triple(R.string.kuchusen_own_speed, States.custom_playSpeed, States.global_playSpeed), Triple(R.string.kuchusen_local, States.is_local, States.remote),
        Triple(R.string.kuchusen_streaming_first, States.pref_streaming, States.not_pref_streaming),
    )
    val with = stringResource(R.string.kuchusen_with); val without = stringResource(R.string.kuchusen_without)
    for (has in listOf(true, false)) {
        val color = ink(if (has) SkRole.ICON_MESSAGE else SkRole.ICON_BLOCK)
        groups += FilterGroup(if (has) "WITH" else "WITHOUT", if (has) with else without, color, if (has) Icons.Rounded.Verified else Icons.Rounded.Block, traits.map { [label, yes, no] ->
            val id = (if (has) yes else no).name; val other = (if (has) no else yes).name
            // An opposite pair: a tap on the lit one turns it into the other; its token's ✕ or “Clear” switches it off.
            FilterItem(id, stringResource(label), color, on = id in on, note = if (has) with else without) { if (id in on) toggle(other, listOf(id)) else toggle(id, listOf(other)) }
        })
    }

    @Composable
    fun group(key: String, name: String, role: SkRole, icon: ImageVector, items: List<FeedFilterGroup.ItemProperties>, exclusive: Boolean = false) {
        val color = ink(role)
        val ids = items.map { it.filterId }
        groups += FilterGroup(key, name, color, icon, items.map { i -> FilterItem(i.filterId, stringResource(i.nameRes), color, on = i.filterId in on) { toggle(i.filterId, if (exclusive) ids - i.filterId else emptyList()) } })
    }
    group("RATING", stringResource(R.string.rating_label), SkRole.PODCAST_RATE_ICON, Icons.Rounded.Star, FeedFilterGroup.RATING.values.reversed())
    if (queues.isNotEmpty()) {
        val color = ink(SkRole.EPISODE_QUEUE_ICON)
        groups += FilterGroup("QUEUE", stringResource(R.string.queue), color, Icons.AutoMirrored.Rounded.PlaylistPlay, (queues + (NO_QUEUE to stringResource(R.string.kuchusen_none))).map { [id, name] ->
            FilterItem("queue:$id", name, color, on = id in narrow.queues) { onNarrow(narrow.copy(queues = narrow.queues.flip(id))) }
        })
    }
    group("AUTO", stringResource(R.string.automation), SkRole.ICON_CALL, Icons.Rounded.SmartToy, FeedFilterGroup.AUTO.values.toList())
    fun words(key: String, name: String, none: String, color: androidx.compose.ui.graphics.Color, icon: ImageVector, all: List<String>, chosen: Set<String>, put: (Set<String>) -> Unit) {
        if (all.isNotEmpty()) groups += FilterGroup(key, name, color, icon, (all + NO_WORD).map { w -> FilterItem("$key:$w", w.ifEmpty { none }, color, on = w in chosen) { put(chosen.flip(w)) } })
    }
    words("TAGS", stringResource(R.string.tags_label), stringResource(R.string.kuchusen_none), ink(SkRole.ICON_CONTACT), Icons.AutoMirrored.Rounded.Label, tags, narrow.tags) { onNarrow(narrow.copy(tags = it)) }
    words("LANGUAGE", stringResource(R.string.kuchusen_language), stringResource(R.string.kuchusen_unknown), ink(SkRole.ICON_CONTACT), Icons.Rounded.Language, languages, narrow.languages) { onNarrow(narrow.copy(languages = it)) }
    group("ORIGIN", stringResource(R.string.kuchusen_source), SkRole.ICON_SHARE, Icons.Rounded.RssFeed, FeedFilterGroup.ORIGIN.values.toList())
    group("TYPE", stringResource(R.string.kuchusen_kind), SkRole.ICON_VIEW, Icons.Rounded.Category, FeedFilterGroup.TYPE.values.toList(), exclusive = true)
    group("AUTO_DELETE", stringResource(R.string.auto_delete), SkRole.ICON_DELETE, Icons.Rounded.Delete, FeedFilterGroup.AUTO_DELETE.values.toList())

    val sorted = ink(SkRole.ICON_SHARE)
    groups += FilterGroup("ORDER", stringResource(R.string.kuchusen_order), sorted, Icons.AutoMirrored.Rounded.Sort, LibrarySort.entries.map { s ->
        val up = if (s == sort) ascending else s.rising
        FilterItem("order:" + s.name, stringResource(s.label) + if (up) " ▲" else " ▼", sorted, Icons.AutoMirrored.Rounded.Sort, on = s == sort) { onSort(s) }
    })
    // What is counted, while the podcasts are sorted by that; the date of the latest episode can be asked of some states only, too.
    if (sort == LibrarySort.COUNT || sort == LibrarySort.PUBLISHED) {
        val color = ink(SkRole.STATE_GOOD)
        val items = mutableListOf<FilterItem>()
        EpisodeState.entries.filter { it != EpisodeState.UNSPECIFIED }.forEach { st -> val c = st.code.toString(); items += FilterItem("c:s$c", stringResource(st.word()), color, on = c in counted.states) { onCounted(Counted(counted.states.flip(c), counted.ratings, counted.downloaded, counted.commented)) } }
        if (sort == LibrarySort.COUNT) {
            fun pair(key: String, yes: String, no: String, now: Int, put: (Int) -> Unit) { for (i in 0..1) items += FilterItem("c:$key$i", if (i == 0) yes else no, color, on = now == i) { put(if (now == i) -1 else i) } }
            val down = stringResource(R.string.downloaded_label); val comment = stringResource(R.string.comments)
            pair("d", down, "$without: $down", counted.downloaded) { onCounted(Counted(counted.states, counted.ratings, it, counted.commented)) }
            pair("c", comment, "$without: $comment", counted.commented) { onCounted(Counted(counted.states, counted.ratings, counted.downloaded, it)) }
            Rating.entries.reversed().forEach { r -> val c = r.code.toString(); items += FilterItem("c:r$c", stringResource(r.word()), color, ImageVector.vectorResource(r.res), on = c in counted.ratings) { onCounted(Counted(counted.states, counted.ratings.flip(c), counted.downloaded, counted.commented)) } }
        }
        groups += FilterGroup("COUNTED", stringResource(if (sort == LibrarySort.COUNT) R.string.kuchusen_counted else R.string.kuchusen_dated), color, Icons.Rounded.Numbers, items)
    }

    val tokens = groups.flatMap { g ->
        when (g.key) {
            "STATE" -> g.items.filter { it.on && !it.fixed }
            "ORDER" -> if (sort == LibrarySort.TITLE && ascending) emptyList() else g.items.filter { it.on }.map { i -> i.copy(onToggle = onUnsorted) }
            "COUNTED" -> emptyList()
            "WITH" -> g.items.filter { it.on }.map { i -> i.copy(onToggle = { toggle(i.key) }) }
            "WITHOUT" -> g.items.filter { it.on }.map { i -> i.copy(label = g.name + ": " + i.label, onToggle = { toggle(i.key) }) }
            "AUTO", "AUTO_DELETE", "QUEUE" -> g.items.filter { it.on }.map { i -> i.copy(label = g.name + ": " + i.label) }
            else -> g.items.filter { it.on }
        }
    }
    return PodcastFilters(groups, tokens)
}

private fun <T> Set<T>.flip(x: T): Set<T> = if (x in this) this - x else this + x

// ---------------------------------------------------------------- the cards

/** The line under a podcast: how much there is of it, and what it is sorted by — or when it was refreshed. */
@Composable
private fun feedLine(feed: Feed, sort: LibrarySort): String {
    fun date(ms: Long) = if (ms > 0) formatDateTimeFlex(ms).trim() else "—"
    val info = when (sort) {
        LibrarySort.TITLE, LibrarySort.AUTHOR, LibrarySort.RATING, LibrarySort.TOTAL, LibrarySort.REFRESHED -> if (feed.lastUpdateTime > 0) stringResource(R.string.kuchusen_refreshed_at, date(feed.lastUpdateTime)) else null
        LibrarySort.SCORE, LibrarySort.SCORES -> stringResource(sort.label) + ": " + if (feed.scoreCount > 0) "${feed.score} (${feed.scoreCount})" else "—"
        LibrarySort.OPENED -> stringResource(sort.label) + ": " + date(feed.lastVisited)
        LibrarySort.PLAYED_FROM -> stringResource(sort.label) + ": " + date(feed.lastPlayed)
        LibrarySort.COMMENTED -> stringResource(sort.label) + ": " + date(feed.commentTime)
        LibrarySort.FULLY_REFRESHED -> stringResource(sort.label) + ": " + date(feed.lastFullUpdateTime)
        LibrarySort.AVERAGE, LibrarySort.SHORTEST, LibrarySort.LONGEST -> stringResource(sort.label) + ": " + lengthWords(feed.sortValue)
        LibrarySort.COUNT -> stringResource(sort.label) + ": " + feed.sortValue
        else -> stringResource(sort.label) + ": " + date(feed.sortValue)
    }
    return listOfNotNull(episodesWords(feed.episodesCount), if (feed.totleDuration > 0) lengthWords(feed.totleDuration) else null, info).joinToString(" · ")
}

@Composable
private fun BoxScope.Mark(icon: ImageVector, tint: SkRole, says: String, at: Alignment, size: Int = 18) =
    Icon(icon, says, tint = ink(tint), modifier = Modifier.align(at).padding(3.dp).background(ink(SkRole.GROUND), CircleShape).padding(2.dp).size(size.dp))

@Composable
private fun BoxScope.Marks(feed: Feed) {
    if (feed.rating != Rating.UNRATED.code) { val r = Rating.fromCode(feed.rating); Mark(ImageVector.vectorResource(r.res), SkRole.PODCAST_RATE_ICON, stringResource(r.word()), Alignment.BottomStart, 14) }
    if (feed.lastUpdateFailed) Mark(Icons.Rounded.Warning, SkRole.HOME_ERROR, stringResource(R.string.kuchusen_refresh_failed), Alignment.BottomEnd)
}

/** The number of new episodes, in its thick ring. */
@Composable
private fun NewBadge(n: Int, modifier: Modifier = Modifier) = Box(
    modifier.defaultMinSize(28.dp, 28.dp).clip(CircleShape).background(ink(SkRole.GROUND)).border(2.dp, ink(SkRole.HOME_BADGE_FRAME), CircleShape).padding(horizontal = 8.dp),
    contentAlignment = Alignment.Center,
) { Text(if (n > 999) "999+" else n.toString(), color = ink(SkRole.HOME_BADGE_TEXT), fontSize = noteSize(), fontWeight = FontWeight.Bold) }

/** A podcast of the library in a line of its own. */
@Composable
fun LibraryCard(feed: Feed, fresh: Int, sort: LibrarySort, selected: Boolean, onCover: () -> Unit, onHold: () -> Unit, onOpen: () -> Unit) = Row(
    Modifier.fillMaxWidth().houseCard(main = selected, ground = if (selected) SkRole.SELECTED_GROUND else SkRole.CARD_GROUND).combinedClickable(onLongClick = onHold, onClick = onOpen).padding(8.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.combinedClickable(onLongClick = onHold, onClick = onCover)) {
        // One put away in the archive or frozen stands back.
        Cover(feed.cover(), Modifier.size(64.dp).alpha(if (feed.inNormalVolume) 1f else 0.5f))
        Marks(feed)
    }
    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
        Text(feed.title ?: stringResource(R.string.kuchusen_no_title), color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!feed.author.isNullOrBlank()) Text(feed.author!!, color = ink(SkRole.EPISODE_PODCAST), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            @Composable
            fun Has(icon: ImageVector, says: Int, tint: SkRole) { Spacer(Modifier.width(6.dp)); Icon(icon, stringResource(says), tint = ink(tint), modifier = Modifier.size(15.dp)) }
            if (feed.hasVideoMedia) Has(Icons.Rounded.Videocam, R.string.kuchusen_video, SkRole.LIST_SECONDARY)
            if (feed.comment.isNotBlank()) Has(Icons.AutoMirrored.Rounded.Comment, R.string.kuchusen_comment, SkRole.ICON_MESSAGE)
            if (feed.tags.isNotEmpty()) Has(Icons.AutoMirrored.Rounded.Label, R.string.tags_label, SkRole.ICON_CONTACT)
            if (feed.autoDownload || feed.autoEnqueue) Has(Icons.Rounded.SmartToy, R.string.automation, SkRole.ICON_CALL)
        }
        val failed = stringResource(R.string.kuchusen_failed)
        val line = feedLine(feed, sort)
        val red = ink(SkRole.HOME_ERROR)
        Text(remember(line, feed.lastUpdateFailed, failed, red) {
            buildAnnotatedString {
                if (feed.lastUpdateFailed) { withStyle(SpanStyle(color = red, fontWeight = FontWeight.Bold)) { append(failed) }; append(" · ") }
                append(line)
            }
        }, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (fresh > 0) NewBadge(fresh, Modifier.padding(end = 4.dp))
}

/** A podcast of the library as its cover. */
@Composable
fun LibraryCover(feed: Feed, fresh: Int, selected: Boolean, onHold: () -> Unit, onOpen: () -> Unit) = Column(Modifier.combinedClickable(onLongClick = onHold, onClick = onOpen)) {
    Box(Modifier.padding(top = 6.dp)) {
        Cover(feed.cover(), Modifier.fillMaxWidth().aspectRatio(1f).alpha(if (feed.inNormalVolume) 1f else 0.5f).then(if (selected) Modifier.border(SkUi.dp(SkSize.PILL_MAIN), ink(SkRole.PILL_FRAME), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)) else Modifier), radius = 14.dp)
        Marks(feed)
        if (selected) Mark(Icons.Rounded.Check, SkRole.STATE_GOOD, stringResource(R.string.kuchusen_chosen), Alignment.TopStart)
        if (fresh > 0) NewBadge(fresh, Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-6).dp))
    }
    Text(feed.title ?: stringResource(R.string.kuchusen_no_title), color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), fontWeight = if (selected) FontWeight.Bold else null, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
}

/** A volume: podcasts kept together. */
@Composable
fun VolumeCard(volume: Volume, onHold: () -> Unit, onOpen: () -> Unit) = Row(
    Modifier.fillMaxWidth().houseCard().combinedClickable(onLongClick = onHold, onClick = onOpen).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(Icons.AutoMirrored.Rounded.LibraryBooks, null, tint = ink(SkRole.ICON_CONTACT), modifier = Modifier.size(28.dp))
    Text(volume.name, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
    val inside = remember(volume.id) { volume.directChildrenCount }
    Text(inside.toString(), color = ink(SkRole.FILTER_COUNT), fontSize = labelSize(), fontWeight = FontWeight.Bold)
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink(SkRole.ICON_BUTTON), modifier = Modifier.size(24.dp))
}
