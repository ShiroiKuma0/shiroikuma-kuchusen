package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.sourcing.clientByFeed
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.specs.EpisodeFilter
import ac.mdiq.podcini.storage.specs.EpisodeFilter.EpisodesFilterGroup
import ac.mdiq.podcini.storage.specs.EpisodeFilter.States
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterState
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkTextField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.JoinInner
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// The filters of a list of episodes — a podcast's page, the facets, the search — in the one look of the house
// (ui/sk/SkFilters.kt). What is chosen is written where the dialogs before it wrote it, the podcast's or the facet's own
// filter and order, so that every other place that reads them goes on working.

/** The four states of the share bar and what is left over; every episode falls into exactly one. */
enum class ShareState { NEW, QUEUED, STARTED, PLAYED, REST }

fun Episode.shareState(): ShareState = when {
    playState >= EpisodeState.SKIPPED.code -> ShareState.PLAYED
    playState == EpisodeState.QUEUE.code -> ShareState.QUEUED
    position > 0 -> ShareState.STARTED
    playState == EpisodeState.NEW.code -> ShareState.NEW
    else -> ShareState.REST
}

@Composable
fun shareStates(counts: Map<ShareState, Int>): List<FilterState> = ShareState.entries.map { s ->
    val n = counts[s] ?: 0
    when (s) {
        ShareState.NEW -> FilterState("s:" + s.name, stringResource(R.string.new_label), ink(SkRole.STATE_NEW), Icons.Rounded.FiberNew, n)
        ShareState.QUEUED -> FilterState("s:" + s.name, stringResource(R.string.in_queue), ink(SkRole.EPISODE_QUEUE_ICON), Icons.AutoMirrored.Rounded.PlaylistPlay, n)
        ShareState.STARTED -> FilterState("s:" + s.name, stringResource(R.string.kuchusen_started), ink(SkRole.STATE_GOOD), Icons.Rounded.PlayCircle, n)
        ShareState.PLAYED -> FilterState("s:" + s.name, stringResource(R.string.played), ink(SkRole.STATE_PLAYED), Icons.Rounded.Check, n)
        ShareState.REST -> FilterState("s:" + s.name, stringResource(R.string.unplayed), ink(SkRole.STATE_OTHER), Icons.Rounded.Circle, n)
    }
}

/** What stands in the filter row of a podcast before anything was pinned by hand. */
val PODCAST_PINS = listOf("s:NEW", "downloaded", "order:DATE")

private class Ask(val title: String, val icon: ImageVector, val hints: List<String>, val note: String, val first: List<String>, val onOk: (List<String>) -> Boolean)

private const val DAY = "yyyy-MM-dd"
private fun day(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()
private fun dayStart(text: String): Long? = runCatching { LocalDate.parse(text.trim()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
private fun minutes(ms: Int) = (ms / 60_000).toString()

/** The filters and the orders of a list as the fold-under's groups; [tokens] is what of them is on. */
class PodcastFilters(val groups: List<FilterGroup>, val tokens: List<FilterItem>)

@Composable
fun podcastFilters(feed: Feed, states: List<FilterState>, chosen: String?, onState: (String?) -> Unit, onFilter: (EpisodeFilter) -> Unit, onOrder: (EpisodeSortOrder) -> Unit): PodcastFilters {
    val client = remember(feed.id) { clientByFeed(feed) }
    val counted = buildSet {
        if (client?.attributes?.hasViewCount == true) { add(EpisodeSortOrder.VIEWS_DESC); add(EpisodeSortOrder.TRENDING_DESC) }
        if (client?.attributes?.hasLikeCount == true) add(EpisodeSortOrder.LIKES_DESC)
    }
    return episodeFilters(feed.episodeFilter, feed.episodeSortOrder, states, chosen, onState, onFilter, onOrder, counted)
}

/** The orders that begin with A or with the first number when they are chosen; the others begin with the latest or the most. */
private val RISING = setOf(EpisodeSortOrder.TITLE_DESC, EpisodeSortOrder.FEED_TITLE_DESC, EpisodeSortOrder.EPISODE_FILENAME_DESC, EpisodeSortOrder.TRACK_NUMBER_DESC)

/** The orders: a tap chooses one, a tap on the chosen one turns it round; none is lit while [order] is null. [also] are the ones only some lists can be put in. */
@Composable
fun orderGroup(order: EpisodeSortOrder?, also: Set<EpisodeSortOrder> = emptySet(), onOrder: (EpisodeSortOrder) -> Unit): FilterGroup {
    val sorted = ink(SkRole.ICON_SHARE)
    val newest = stringResource(R.string.kuchusen_newest); val oldest = stringResource(R.string.kuchusen_oldest)
    val orders = EpisodeSortOrder.entries.filterIndexed { i, o -> i % 2 != 0 && (!o.conditional || o in also) }.map { down ->
        val up = EpisodeSortOrder.fromCode(down.reverseCode())
        val label = when {
            down == EpisodeSortOrder.DATE_DESC -> if (order == up) oldest else newest
            down == EpisodeSortOrder.RANDOM1 -> stringResource(down.res)
            order == up || (order != down && down in RISING) -> stringResource(down.res) + " ▲"
            else -> stringResource(down.res) + " ▼"
        }
        FilterItem("order:" + down.name.removeSuffix("_DESC"), label, sorted, icon = if (down == EpisodeSortOrder.RANDOM1) Icons.Rounded.Shuffle else Icons.AutoMirrored.Rounded.Sort, on = order == down || order == up) {
            onOrder(when (order) { down -> up; up -> down; else -> if (down in RISING) up else down })
        }
    }
    return FilterGroup("ORDER", stringResource(R.string.kuchusen_order), sorted, Icons.AutoMirrored.Rounded.Sort, orders)
}

/** An order in words, with the way it runs. */
@Composable
fun orderWords(order: EpisodeSortOrder): String = when {
    order == EpisodeSortOrder.DATE_DESC -> stringResource(R.string.kuchusen_newest)
    order == EpisodeSortOrder.DATE_ASC -> stringResource(R.string.kuchusen_oldest)
    order == EpisodeSortOrder.RANDOM || order == EpisodeSortOrder.RANDOM1 -> stringResource(order.res)
    else -> stringResource(order.res) + if (order.code % 2 == 0) " ▼" else " ▲"
}

/** The order as a token: only one that is not the usual one, the newest first; switched off, the list goes back to that. */
fun orderTokens(group: FilterGroup, order: EpisodeSortOrder, onOrder: (EpisodeSortOrder) -> Unit): List<FilterItem> =
    if (order == EpisodeSortOrder.DATE_DESC) emptyList() else group.items.filter { it.on }.map { it.copy { onOrder(EpisodeSortOrder.DATE_DESC) } }

/** The line “State”: every state of the share bar with its count, “All” first. */
@Composable
fun stateGroup(states: List<FilterState>, chosen: String?, onState: (String?) -> Unit): FilterGroup {
    val base = ink(SkRole.FILTER_ON)
    return FilterGroup("STATE", stringResource(R.string.kuchusen_state), base, Icons.Rounded.Circle,
        listOf(FilterItem("s:ALL", stringResource(R.string.kuchusen_all), base, count = states.sumOf { it.count }, on = chosen == null, fixed = true) { onState(null) }) +
            states.map { st -> FilterItem(st.key, st.label, st.color, st.icon, st.count, on = chosen == st.key) { onState(if (chosen == st.key) null else st.key) } })
}

/**
 * The filters of any list of episodes. [also]: orders only some lists can be put in; [settled]: what the list has already
 * decided and does not ask again; with [ordered] false the list has an order of its own.
 */
@Composable
fun episodeFilters(
    filter: EpisodeFilter, order: EpisodeSortOrder, states: List<FilterState>, chosen: String?, onState: (String?) -> Unit, onFilter: (EpisodeFilter) -> Unit, onOrder: (EpisodeSortOrder) -> Unit,
    also: Set<EpisodeSortOrder> = emptySet(), settled: Set<EpisodesFilterGroup> = emptySet(), ordered: Boolean = true,
): PodcastFilters {
    val on = filter.propertySet
    val attribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf<Ask?>(null) }

    fun write(andOr: String = filter.andOr, change: EpisodeFilter.() -> Unit = {}) {
        val next = EpisodeFilter(*on.toTypedArray(), andOr = andOr.ifBlank { "AND" })
        next.change()
        onFilter(next)
    }
    fun toggle(id: String, others: List<String> = emptyList()) = write { if (id in propertySet) propertySet.remove(id) else { propertySet.removeAll(others.toSet()); propertySet.add(id) } }

    val groups = mutableListOf<FilterGroup>()
    groups += stateGroup(states, chosen, onState)

    @Composable
    fun group(g: EpisodesFilterGroup, name: String, role: SkRole, icon: ImageVector) {
        val color = ink(role)
        val ids = g.properties.map { it.filterId }
        groups += FilterGroup(g.name, name, color, icon, g.properties.map { p -> FilterItem(p.filterId, stringResource(p.displayName), color, on = p.filterId in on) { toggle(p.filterId, if (g.exclusive) ids - p.filterId else emptyList()) } })
    }
    group(EpisodesFilterGroup.PLAY_STATE, stringResource(R.string.playstate), SkRole.STATE_GOOD, Icons.Rounded.PlayCircle)

    // What an episode has or lacks: upstream asks each as a yes or a no; here two lines, one for either answer.
    val traits = listOf(
        EpisodesFilterGroup.DOWNLOADED to R.string.downloaded_label, EpisodesFilterGroup.CHAPTERS to R.string.chapters_label, EpisodesFilterGroup.OPINION to R.string.comments,
        EpisodesFilterGroup.TAGGED to R.string.tags_label, EpisodesFilterGroup.MARKED to R.string.marks, EpisodesFilterGroup.CLIPPED to R.string.clips,
        EpisodesFilterGroup.CAPTIONS to R.string.captions, EpisodesFilterGroup.TRANSCRIPT to R.string.transcript, EpisodesFilterGroup.AUTO_DOWNLOADABLE to R.string.kuchusen_auto_download,
    ).filter { it.first !in settled }
    for (answer in 0..1) {
        val name = stringResource(if (answer == 0) R.string.kuchusen_with else R.string.kuchusen_without)
        val color = ink(if (answer == 0) SkRole.ICON_MESSAGE else SkRole.ICON_BLOCK)
        groups += FilterGroup(if (answer == 0) "WITH" else "WITHOUT", name, color, if (answer == 0) Icons.Rounded.Verified else Icons.Rounded.Block, traits.map { (g, label) ->
            val id = g.properties[answer].filterId
            FilterItem(id, stringResource(label), color, on = id in on, note = name) {
                // An opposite pair: a tap on the lit one turns it into the other; its token's ✕ or “Clear” switches it off.
                val other = g.properties[1 - answer].filterId
                if (id in on) toggle(other, listOf(id)) else toggle(id, listOf(other))
            }
        })
    }

    val date = ink(SkRole.EPISODE_DATE_ICON)
    val dateAsk = stringResource(R.string.kuchusen_ask_day, DAY)
    val dateBad = remember { mutableStateOf(false) }
    val older = stringResource(R.string.kuchusen_older_than); val newer = stringResource(R.string.kuchusen_newer_than); val between = stringResource(R.string.kuchusen_between_days)
    val from = stringResource(R.string.kuchusen_from); val to = stringResource(R.string.kuchusen_to)
    fun floorDay() = day(filter.pubDateFloor.takeIf { it > 0 } ?: (nowInMillis() - 30L * 86_400_000))
    fun ceilDay() = day(filter.pubDateCeiling.takeIf { it in 1 until Long.MAX_VALUE } ?: nowInMillis())
    groups += FilterGroup("PUB_DATE", stringResource(R.string.publish_date), date, Icons.Rounded.CalendarMonth, listOf(
        FilterItem(States.newer.name, newer + if (States.newer.name in on) " " + ceilDay() else "…", date, on = States.newer.name in on) {
            if (States.newer.name in on) toggle(States.newer.name) else ask = Ask(newer, Icons.Rounded.CalendarMonth, listOf(DAY), dateAsk, listOf(day(nowInMillis() - 30L * 86_400_000))) { v -> dayStart(v[0])?.let { d -> write { pubDateCeiling = d; propertySet.add(States.newer.name) }; true } ?: false }
        },
        FilterItem(States.older.name, older + if (States.older.name in on) " " + floorDay() else "…", date, on = States.older.name in on) {
            if (States.older.name in on) toggle(States.older.name) else ask = Ask(older, Icons.Rounded.CalendarMonth, listOf(DAY), dateAsk, listOf(floorDay())) { v -> dayStart(v[0])?.let { d -> write { pubDateFloor = d; propertySet.add(States.older.name) }; true } ?: false }
        },
        FilterItem(States.between.name, if (States.between.name in on) floorDay() + " – " + ceilDay() else "$between…", date, on = States.between.name in on) {
            if (States.between.name in on) toggle(States.between.name) else ask = Ask(between, Icons.Rounded.CalendarMonth, listOf(from, to), dateAsk, listOf(floorDay(), ceilDay())) { v ->
                val a = dayStart(v[0]); val b = dayStart(v[1])
                if (a == null || b == null || b < a) false else { write { pubDateFloor = a; pubDateCeiling = b + 86_399_999; propertySet.add(States.between.name) }; true }
            }
        },
    ))

    val long = ink(SkRole.EPISODE_LENGTH_ICON)
    val lengthAsk = stringResource(R.string.kuchusen_ask_minutes)
    val shorter = stringResource(R.string.kuchusen_shorter_than); val longer = stringResource(R.string.kuchusen_longer_than); val lengthBetween = stringResource(R.string.kuchusen_between_lengths)
    val unit = stringResource(R.string.kuchusen_minutes_hint)
    val floor = filter.durationFloor.takeIf { it > 0 } ?: 900_000
    val ceiling = filter.durationCeiling.takeIf { it < Int.MAX_VALUE } ?: 2_700_000
    fun ms(t: String): Int? = t.trim().toIntOrNull()?.takeIf { it in 1..30_000 }?.times(60_000)
    groups += FilterGroup("DURATION", stringResource(R.string.duration), long, Icons.Rounded.Schedule, listOf(
        FilterItem(States.lower.name, shorter + if (States.lower.name in on) " " + lengthWords(floor.toLong()) else "…", long, on = States.lower.name in on) {
            if (States.lower.name in on) toggle(States.lower.name) else ask = Ask(shorter, Icons.Rounded.Schedule, listOf(unit), lengthAsk, listOf(minutes(floor))) { v -> ms(v[0])?.let { d -> write { durationFloor = d; propertySet.add(States.lower.name) }; true } ?: false }
        },
        FilterItem(States.higher.name, longer + if (States.higher.name in on) " " + lengthWords(ceiling.toLong()) else "…", long, on = States.higher.name in on) {
            if (States.higher.name in on) toggle(States.higher.name) else ask = Ask(longer, Icons.Rounded.Schedule, listOf(unit), lengthAsk, listOf(minutes(ceiling))) { v -> ms(v[0])?.let { d -> write { durationCeiling = d; propertySet.add(States.higher.name) }; true } ?: false }
        },
        FilterItem(States.middle.name, if (States.middle.name in on) lengthWords(floor.toLong()) + " – " + lengthWords(ceiling.toLong()) else "$lengthBetween…", long, on = States.middle.name in on) {
            if (States.middle.name in on) toggle(States.middle.name) else ask = Ask(lengthBetween, Icons.Rounded.Schedule, listOf(from, to), lengthAsk, listOf(minutes(floor), minutes(ceiling))) { v ->
                val a = ms(v[0]); val b = ms(v[1])
                if (a == null || b == null || b < a) false else { write { durationFloor = a; durationCeiling = b; propertySet.add(States.middle.name) }; true }
            }
        },
    ))

    val title = ink(SkRole.ICON_CONTACT)
    val has = stringResource(R.string.kuchusen_title_has); val lacks = stringResource(R.string.kuchusen_title_lacks); val titleAsk = stringResource(R.string.kuchusen_ask_title)
    fun titleItem(id: String, other: String, label: String) = FilterItem(id, if (id in on) "$label “${filter.titleText}”" else "$label…", title, on = id in on) {
        if (id in on) toggle(id) else ask = Ask(label, Icons.Rounded.Title, listOf(""), titleAsk, listOf(filter.titleText)) { v ->
            // A quotation mark or a comma would end the text early where the filter is stored and asked.
            val t = v[0].replace("'", "").replace(",", " ").trim()
            if (t.isEmpty()) false else { write { titleText = t; propertySet.remove(other); propertySet.remove(States.title_off.name); propertySet.add(id) }; true }
        }
    }
    groups += FilterGroup("TITLE_TEXT", stringResource(R.string.title), title, Icons.Rounded.Title, listOf(titleItem(States.title_include.name, States.title_exclude.name, has), titleItem(States.title_exclude.name, States.title_include.name, lacks)))

    group(EpisodesFilterGroup.RATING, stringResource(R.string.rating_label), SkRole.PODCAST_RATE_ICON, Icons.Rounded.Star)
    val tags = attribs.episodeTagSet.sorted()
    if (tags.isNotEmpty()) {
        val color = ink(SkRole.ICON_CONTACT)
        groups += FilterGroup("TAGS", stringResource(R.string.tags_label), color, Icons.AutoMirrored.Rounded.Label, tags.map { t -> FilterItem("tag:$t", t, color, on = filter.containsTag(t)) { write { if (containsTag(t)) removeTag(t) else addTag(t) } } })
    }
    group(EpisodesFilterGroup.MEDIA_TYPE, stringResource(R.string.media_type), SkRole.ICON_VIEW, Icons.Rounded.Movie)
    group(EpisodesFilterGroup.ACCESSIBILITY, stringResource(R.string.accessibility), SkRole.ICON_BLOCK, Icons.Rounded.Lock)

    // More than one line on: all of them, or any.
    val join = ink(SkRole.FILTER_ON)
    val any = filter.andOr == "OR"
    groups += FilterGroup("JOIN", stringResource(R.string.kuchusen_join), join, Icons.Rounded.JoinInner, listOf(
        FilterItem("AND", stringResource(R.string.kuchusen_join_all), join, on = !any, fixed = true) { write(andOr = "AND") },
        FilterItem("OR", stringResource(R.string.kuchusen_join_any), join, on = any, fixed = true) { write(andOr = "OR") },
    ))

    if (ordered) groups += orderGroup(order, also, onOrder)

    val tokens = groups.flatMap { g ->
        when (g.key) {
            "JOIN" -> emptyList()
            "ORDER" -> orderTokens(g, order, onOrder)
            "STATE" -> g.items.filter { it.on && !it.fixed }
            "WITH" -> g.items.filter { it.on }.map { i -> i.copy { toggle(i.key) } }
            "WITHOUT" -> g.items.filter { it.on }.map { i -> i.copy(label = g.name + ": " + i.label).copy { toggle(i.key) } }
            else -> g.items.filter { it.on }
        }
    }

    ask?.let { a -> AskDialog(a, dateBad) { ask = null } }
    return PodcastFilters(groups, tokens)
}

private inline fun FilterItem.copy(noinline toggle: () -> Unit) = copy(onToggle = toggle)

/** Asks for the value a filter needs: a day, a length, a word. */
@Composable
private fun AskDialog(ask: Ask, bad: androidx.compose.runtime.MutableState<Boolean>, onDismiss: () -> Unit) {
    val values = remember(ask) { mutableStateListOf(*ask.first.toTypedArray()) }
    fun ok() { bad.value = !ask.onOk(values.toList()); if (!bad.value) onDismiss() }
    SkDialog(onDismiss = { bad.value = false; onDismiss() }, title = ask.title, icon = ask.icon, buttons = {
        SkPill(stringResource(R.string.cancel_label)) { bad.value = false; onDismiss() }
        SkPill(stringResource(R.string.kuchusen_filter), main = true) { ok() }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            values.forEachIndexed { i, v -> SkTextField(v, { values[i] = it }, singleLine = true, hint = ask.hints.getOrElse(i) { "" }) }
            Text(ask.note, color = ink(if (bad.value) SkRole.WARNING else SkRole.TEXT_NOTE), fontSize = noteSize())
        }
    }
}
