package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.runOrAsk
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.ui.screens.EpisodeInfo
import ac.mdiq.podcini.ui.screens.Facets
import ac.mdiq.podcini.ui.screens.FeedDetails
import ac.mdiq.podcini.ui.screens.Library
import ac.mdiq.podcini.ui.screens.LocalDrawerController
import ac.mdiq.podcini.ui.screens.OnlineSearch
import ac.mdiq.podcini.ui.screens.QuickAccess
import ac.mdiq.podcini.ui.screens.Search
import ac.mdiq.podcini.ui.screens.TopChart
import ac.mdiq.podcini.ui.screens.feedIdsToUse
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.ui.screens.setSearchTerms
import ac.mdiq.podcini.ui.sk.SkDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.skFold
import ac.mdiq.podcini.utils.formatDateTimeFlex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.xilinjia.krdb.query.Sort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** The new episodes: the latest few, how many there are, and how many each podcast has. */
class NewOnes(val latest: List<Episode> = emptyList(), val count: Int = 0, val perFeed: Map<Long, Int> = emptyMap())

class HomeVM : ViewModel() {
    private val started = SharingStarted.WhileSubscribed(5_000)

    val feeds: StateFlow<List<Feed>?> = realm.query(Feed::class).asFlow().map { c -> c.list.filter { it.inNormalVolume }.sortedWith(compareByDescending<Feed> { it.lastPlayed }.thenBy { it.title.orEmpty().lowercase() }) }
        .flowOn(Dispatchers.IO).stateIn(viewModelScope, started, null)

    val fresh: StateFlow<NewOnes> = realm.query(Episode::class).query("playState == ${EpisodeState.NEW.code}").sort("pubDate", Sort.DESCENDING).asFlow()
        .map { c -> NewOnes(c.list.take(NEW_SHOWN), c.list.size, c.list.groupingBy { it.feedId ?: 0L }.eachCount()) }.flowOn(Dispatchers.IO).stateIn(viewModelScope, started, NewOnes())

    /** What was heard last and is not finished. */
    val unfinished: StateFlow<Episode?> = realm.query(Episode::class).query("lastPlayedTime > 0 AND position > 0 AND playState < ${EpisodeState.SKIPPED.code}").sort("lastPlayedTime", Sort.DESCENDING).limit(10).asFlow()
        .map { c -> c.list.firstOrNull { !it.hasAlmostEnded() } }.flowOn(Dispatchers.IO).stateIn(viewModelScope, started, null)

    companion object { const val NEW_SHOWN = 6 }
}

/** Plays [episode] from where it was left, or pauses it where it plays. */
private fun playOrPause(episode: Episode, playing: Boolean) {
    if (playing) theatres.firstOrNull { it.mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id }?.mPlayerFlow?.value?.pause(false)
    else playAt(episode, episode.position)
}

/**
 * Home: what to go on with, what is new, the podcasts. The search field finds podcasts and episodes by their titles while it
 * is typed in; the keyboard's search key opens the full search with the same words.
 */
@Composable
fun HomeScreen() {
    val vm: HomeVM = viewModel()
    val feeds by vm.feeds.collectAsStateWithLifecycle()
    val fresh by vm.fresh.collectAsStateWithLifecycle()
    val unfinished by vm.unfinished.collectAsStateWithLifecycle()
    val drawer = LocalDrawerController.current

    val player by theatres[0].mPlayerFlow.collectAsStateWithLifecycle()
    val loaded by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val runs by player?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val at by player?.positionFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }

    var query by rememberSaveable { mutableStateOf("") }
    val all = feeds.orEmpty()
    val wanted = skFold(query.trim())
    val podcasts = remember(all, wanted) { if (wanted.isEmpty()) all else all.filter { skFold(it.title.orEmpty() + " " + it.author.orEmpty()).contains(wanted) } }
    var hits by remember { mutableStateOf<List<Episode>>(emptyList()) }
    LaunchedEffect(wanted) {
        if (wanted.length < 2) { hits = emptyList(); return@LaunchedEffect }
        delay(250)
        hits = withContext(Dispatchers.IO) { realm.query(Episode::class).query("title CONTAINS[c] $0", query.trim()).sort("pubDate", Sort.DESCENDING).limit(30).find().toList() }
    }
    fun everywhere() {
        if (query.isNotBlank()) setSearchTerms(query.trim())
        navTo(Search)
    }

    Column(Modifier.fillMaxSize().background(ink(SkRole.GROUND)).statusBarsPadding().padding(horizontal = 14.dp)) {
        Row(Modifier.padding(top = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Rounded.FormatListBulleted, stringResource(R.string.kuchusen_pages), size = 48.dp) { drawer?.open() }
            SearchPill(query, stringResource(R.string.kuchusen_search_home), Modifier.weight(1f), found = podcasts.size, total = all.size, onSearch = ::everywhere, onText = { query = it }) { close ->
                SkMenuItem(stringResource(R.string.kuchusen_add_podcast), icon = Icons.Rounded.Add, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); navTo(OnlineSearch()) })
                SkMenuItem(stringResource(R.string.kuchusen_refresh_all), icon = Icons.Rounded.Refresh, tint = SkRole.ICON_CALL, onClick = { close(); runOrAsk() })
                SkMenuItem(stringResource(R.string.kuchusen_search_everywhere), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); everywhere() })
                SkMenuItem(stringResource(R.string.top_podcasts), icon = Icons.Rounded.TrendingUp, tint = SkRole.ICON_SHARE, opens = true, onClick = { close(); navTo(TopChart) })
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            val searching = wanted.isNotEmpty()
            val current = loaded?.takeIf { it.playState < EpisodeState.SKIPPED.code || runs } ?: unfinished
            if (!searching && current != null) {
                PageHeading(stringResource(R.string.kuchusen_continue), Icons.Rounded.Headphones, SkRole.HOME_CONTINUE_ICON)
                val mine = loaded?.id == current.id
                ContinueCard(current, if (mine && at > 0) at else current.position, playing = mine && runs)
            }
            if (!searching && fresh.count > 0) {
                PageHeading(stringResource(R.string.kuchusen_new_episodes), Icons.Rounded.FiberNew, SkRole.HOME_NEW_ICON) { AllPill(fresh.count) { navTo(Facets(modeName = QuickAccess.New.name)) } }
                Rows(fresh.latest, loaded?.id, runs)
            }
            if (!searching || podcasts.isNotEmpty()) {
                PageHeading(stringResource(R.string.kuchusen_podcasts), Icons.Rounded.Podcasts, SkRole.HOME_PODCASTS_ICON) { if (all.isNotEmpty()) AllPill(all.size) { feedIdsToUse = listOf(); navTo(Library) } }
                if (feeds != null && all.isEmpty()) Text(stringResource(R.string.kuchusen_no_podcasts), color = ink(SkRole.TEXT_NOTE), fontSize = labelSize(), modifier = Modifier.padding(vertical = 6.dp))
                CoverGrid(if (searching) podcasts else podcasts.take(12), fresh.perFeed)
            }
            if (!searching) {
                SkPill(stringResource(R.string.kuchusen_add_podcast), Modifier.padding(top = 14.dp), main = all.isEmpty(), opens = true, icon = Icons.Rounded.Add, iconTint = ink(SkRole.HOME_ADD_ICON)) { navTo(OnlineSearch()) }
                Text(stringResource(R.string.kuchusen_add_podcast_note), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            } else {
                if (hits.isNotEmpty()) {
                    PageHeading(stringResource(R.string.episodes_label), Icons.AutoMirrored.Rounded.FormatListBulleted, SkRole.TAB_ICON_EPISODES)
                    Rows(hits, loaded?.id, runs)
                } else if (podcasts.isEmpty()) Text(stringResource(R.string.kuchusen_nothing_found), color = ink(SkRole.TEXT_NOTE), fontSize = labelSize(), modifier = Modifier.padding(vertical = 14.dp))
                SkPill(stringResource(R.string.kuchusen_search_everywhere), Modifier.padding(top = 14.dp), opens = true, icon = Icons.Rounded.Search, iconTint = ink(SkRole.ICON_VIEW), onClick = ::everywhere)
            }
        }
    }
}

@Composable
private fun AllPill(count: Int, onClick: () -> Unit) = SmallPill(stringResource(R.string.kuchusen_all_n, count) + "  ›", onClick = onClick)

/** What was heard last: its cover, its podcast, its title, how far it is with what is left, and the large button. */
@Composable
private fun ContinueCard(e: Episode, position: Int, playing: Boolean) = Row(
    Modifier.fillMaxWidth().houseCard(main = true, frame = SkRole.HOME_CONTINUE_FRAME).clickable { navTo(EpisodeInfo(e.id)) }.padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Cover(e.cover(), Modifier.size(SkUi.dp(SkSize.HOME_COVER)), radius = 14.dp)
    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
        Text(e.feed?.title.orEmpty(), color = ink(SkRole.EPISODE_PODCAST), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(remember(e.id, e.title) { e.shortTitle() }, color = ink(SkRole.LIST_PRIMARY), fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 3).sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (e.duration > 0) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SeekBar(e.duration, position, Modifier.weight(1f), remember(e.id, e.chapters.size) { e.chapters.toList() })
            Spacer(Modifier.width(12.dp))
            Text(leftWords(e.duration, position), color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), fontWeight = FontWeight.Bold)
        }
    }
    PlayButton(playing, size = 58.dp, main = true) { playOrPause(e, playing) }
}

@Composable
private fun Rows(episodes: List<Episode>, loaded: Long?, runs: Boolean) = episodes.forEach { e ->
    Row(Modifier.fillMaxWidth().clickable { navTo(EpisodeInfo(e.id)) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(e.cover(), Modifier.size(46.dp), radius = 10.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(remember(e.id, e.title) { e.shortTitle() }, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = listOfNotNull(e.feed?.title, formatDateTimeFlex(e.pubDate).trim().takeIf { e.pubDate > 0 }, if (e.duration > 0) lengthWords(e.duration.toLong()) else null).joinToString(" · ")
            Text(line, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val playing = e.id == loaded && runs
        PlayButton(playing, size = 40.dp) { playOrPause(e, playing) }
    }
    SkDivider()
}

/** The podcasts as covers, six to a line on a wide screen, three on a narrow one, each with the number of its new episodes. */
@Composable
private fun CoverGrid(feeds: List<Feed>, fresh: Map<Long, Int>) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val across = if (maxWidth >= TWO_PANES) 6 else 3
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        feeds.chunked(across).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                line.forEach { f ->
                    Column(Modifier.weight(1f).clickable { navTo(FeedDetails(feedId = f.id)) }) {
                        Box(Modifier.padding(top = 6.dp)) {
                            Cover(f.cover(), Modifier.fillMaxWidth().aspectRatio(1f), radius = 14.dp)
                            if (f.lastUpdateFailed) Icon(Icons.Rounded.Warning, stringResource(R.string.kuchusen_refresh_failed), tint = ink(SkRole.HOME_ERROR), modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(CircleShape).background(ink(SkRole.GROUND)).padding(3.dp).size(20.dp))
                            val n = fresh[f.id] ?: 0
                            if (n > 0) Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-6).dp).defaultMinSize(28.dp, 28.dp).clip(CircleShape).background(ink(SkRole.GROUND)).border(2.dp, ink(SkRole.HOME_BADGE_FRAME), CircleShape).padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (n > 999) "999+" else n.toString(), color = ink(SkRole.HOME_BADGE_TEXT), fontSize = noteSize(), fontWeight = FontWeight.Bold) }
                        }
                        Text(f.title.orEmpty(), color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                repeat(across - line.size) { Spacer(Modifier.weight(1f).height(1.dp)) }
            }
        }
    }
}
