package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.queueToVirtual
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.PAFeed
import ac.mdiq.podcini.storage.model.SearchHistorySize
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.SwipeActions
import ac.mdiq.podcini.ui.compose.EpisodeLazyColumn
import ac.mdiq.podcini.ui.compose.EpisodeScreen
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.compose.showSwipeActionsDialog
import ac.mdiq.podcini.ui.compose.startRandom
import ac.mdiq.podcini.ui.house.EmptyNote
import ac.mdiq.podcini.ui.house.FoldUnder
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.PageHeading
import ac.mdiq.podcini.ui.house.PodcastCard
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.ShareState
import ac.mdiq.podcini.ui.house.cover
import ac.mdiq.podcini.ui.house.episodesWords
import ac.mdiq.podcini.ui.house.inOrder
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.lengthWords
import ac.mdiq.podcini.ui.house.orderGroup
import ac.mdiq.podcini.ui.house.orderTokens
import ac.mdiq.podcini.ui.house.shareState
import ac.mdiq.podcini.ui.house.shareStates
import ac.mdiq.podcini.ui.house.stateGroup
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.FilterShareBar
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.ui.utils.SearchAlgo
import ac.mdiq.podcini.ui.utils.SearchBy
import ac.mdiq.podcini.ui.utils.searchWords
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.feedAddress
import ac.mdiq.podcini.utils.formatLargeInteger
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private var curSearchString by mutableStateOf("")
fun setSearchTerms(query: String? = null) {
    Logd("setSearchTerms") { "query: $query" }
    if (query != null) {
        curSearchString = query
        saveToSearchHistory()
    }
}

/** Remembers the words in the field; an address never, it may be the listener's own. */
private fun saveToSearchHistory() {
    val words = curSearchString.trim()
    if (words.length < 2 || feedAddress(words) != null || appAttribsFlow!!.value.searchHistory.firstOrNull() == words) return
    appIOScope.launch {
        upsert(appAttribsFlow!!.value) {
            if (words in it.searchHistory) it.searchHistory.remove(words)
            it.searchHistory.add(0, words)
            if (it.searchHistory.size > SearchHistorySize + 4) it.searchHistory.apply { subList(SearchHistorySize, size).clear() }
        }
    }
}

enum class SearchTabs(val titleRes: Int) {
    Episodes(R.string.episodes_label),
    Feeds(R.string.kuchusen_podcasts),
    PAFeeds(R.string.pafeeds)
}

/** What was found for [text]. */
private class Found(val text: String = "", val episodes: List<Episode> = emptyList(), val counts: Map<ShareState, Int> = emptyMap(), val feeds: List<Feed> = emptyList(), val pafeeds: List<PAFeed> = emptyList())

class SearchVM: ViewModel() {
    // An episode has no author of its own; its podcast's is looked at only where that is chosen, or a name would bring up everything its bearer ever made.
    val episodeAlgo = SearchAlgo(setOf(), quiet = setOf(SearchBy.AUTHOR))
    val feedAlgo = SearchAlgo(setOf(SearchBy.CHAPTERS, SearchBy.TRANSCRIPTS, SearchBy.MARKS))

    var episodeSortOrder by mutableStateOf(EpisodeSortOrder.DATE_DESC)
    var chosenState by mutableStateOf<String?>(null)
    var selectedTab by mutableStateOf(SearchTabs.Episodes)

    val listIdentity get() = "Search.${searchWords(curSearchString).joinToString()}"

    /** Searches while it is typed in, a moment after the last letter. */
    private val found: StateFlow<Found> = combine(episodeAlgo.searchBySet, feedAlgo.searchBySet, snapshotFlow { curSearchString.trim() to episodeSortOrder }) { _, _, asked -> asked }.flatMapLatest { [text, order] ->
        if (text.isNotEmpty()) delay(300)
        val words = searchWords(text)
        if (words.isEmpty()) return@flatMapLatest flowOf(Found(text))
        try {
            val feeds = feedAlgo.searchFeeds(words)
            val pafeeds = episodeAlgo.searchPAFeeds(words)
            val query = episodeAlgo.episodesQueryString(0L, words)
            if (query.isBlank()) flowOf(Found(text, feeds = feeds, pafeeds = pafeeds))
            else realm.query(Episode::class).query(query).inOrder(order).map { Found(text, it, it.groupingBy { e -> e.shareState() }.eachCount(), feeds, pafeeds) }.catch { e ->
                Loge(TAG, e, "Search failed")
                emit(Found(text))
            }
        } catch (e: IllegalArgumentException) {
            Loge(TAG, e, "Search failed")
            flowOf(Found(text))
        }
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, Found())

    /** The words the lists on the page belong to. */
    val answered: StateFlow<String> = found.map { it.text }.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val counts: StateFlow<Map<ShareState, Int>> = found.map { it.counts }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val pafeedsFlow: StateFlow<List<PAFeed>> = found.map { it.pafeeds }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val feedsFlow: StateFlow<List<Feed>> = found.map { it.feeds }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val episodesFlow: StateFlow<List<Episode>> = combine(found, snapshotFlow { chosenState }) { f, state -> if (state == null) f.episodes else f.episodes.filter { "s:" + it.shareState().name == state } }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The podcasts of the episodes found, but for those that were found themselves. */
    val assFeedsFlow: StateFlow<List<Feed>> = found.map { f -> val own = f.feeds.map { it.id }.toSet(); f.episodes.mapNotNull { it.feed }.distinctBy { it.id }.filter { it.id !in own } }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** The line “Search in”: where the words are looked for. Nothing chosen: in all the usual places. */
@Composable
private fun placesGroup(algo: SearchAlgo, chosen: Set<SearchBy>): FilterGroup {
    val color = ink(SkRole.ICON_CONTACT)
    val usual = chosen == algo.usual
    return FilterGroup("PLACES", stringResource(R.string.kuchusen_search_in), color, Icons.AutoMirrored.Rounded.ManageSearch, SearchBy.entries.filter { it !in algo.excluded }.map { by ->
        val name = stringResource(by.nameRes)
        FilterItem("by:" + by.name, name, color, on = !usual && by in chosen, rowLabel = stringResource(R.string.kuchusen_only_in, name)) { algo.toggle(by) }
    })
}

/** The chosen places as one token: “In: Title, Chapters”. */
@Composable
private fun placesToken(algo: SearchAlgo, group: FilterGroup): List<FilterItem> {
    val on = group.items.filter { it.on }
    return if (on.isEmpty()) emptyList() else listOf(FilterItem("places", stringResource(R.string.kuchusen_in, on.joinToString { it.label }), group.color, group.icon, on = true) { algo.setSearchByAll() })
}

@Composable
fun SearchScreen() {
    val drawerController = LocalDrawerController.current
    val vm: SearchVM = viewModel()
    val swipeActions by remember { mutableStateOf(SwipeActions(TAG)) }

    DisposableEffect(episodeForInfo) {
        if (episodeForInfo != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }

    BackHandler(enabled = handleBackSubScreens.contains(TAG)) { episodeForInfo = null }

    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    val episodes by vm.episodesFlow.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val feeds by vm.feedsFlow.collectAsStateWithLifecycle()
    val assFeeds by vm.assFeedsFlow.collectAsStateWithLifecycle()
    val pafeeds by vm.pafeedsFlow.collectAsStateWithLifecycle()
    val answered by vm.answered.collectAsStateWithLifecycle()
    val episodesBy by vm.episodeAlgo.searchBySet.collectAsStateWithLifecycle()
    val feedsBy by vm.feedAlgo.searchBySet.collectAsStateWithLifecycle()

    // The list follows the typing, so the search key is seldom pressed: what stands in the field on leaving is remembered too.
    DisposableEffect(Unit) { onDispose { saveToSearchHistory() } }

    swipeActions.ActionOptionsDialog()

    fun online() {
        val query = curSearchString.trim()
        val address = feedAddress(query)
        when {
            address != null -> navTo(OnlineFeed(url = address))
            vm.selectedTab == SearchTabs.Episodes -> {
                searchSearchString(query)
                navTo(OnlineSearch(OnlineSearchTabs.Media.name))
            }
            else -> {
                setFeedsSearcherAndText(query = query)
                navTo(OnlineSearch(OnlineSearchTabs.Feeds.name))
            }
        }
    }

    val head = rememberFilterHead("search", listOf("s:NEW", "by:TITLE", "order:DATE"))
    val headFeeds = rememberFilterHead("search-podcasts", listOf("by:TITLE", "by:AUTHOR"))
    val onFeeds = vm.selectedTab != SearchTabs.Episodes

    @Composable
    fun Head() = PageHead {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.kuchusen_close), size = 48.dp) { if (!navBack()) drawerController?.open() }
            val found = when (vm.selectedTab) { SearchTabs.Episodes -> episodes.size; SearchTabs.Feeds -> feeds.size + assFeeds.size; SearchTabs.PAFeeds -> pafeeds.size }
            SearchPill(curSearchString, stringResource(R.string.kuchusen_search_mine), Modifier.weight(1f), found = if (answered.isEmpty()) null else found, onText = { curSearchString = it },
                onSearch = { if (feedAddress(curSearchString) != null) online() else saveToSearchHistory() }, history = appAttribs.searchHistory, onHistory = { setSearchTerms(it) }) { close ->
                SkMenuItem(stringResource(R.string.search_online), icon = Icons.Rounded.TravelExplore, tint = SkRole.ICON_CONTACT, opens = true, onClick = { close(); online() })
                if (!onFeeds) {
                    SkMenuItem(stringResource(R.string.kuchusen_play_random), icon = Icons.Rounded.Shuffle, tint = SkRole.ICON_CALL, enabled = episodes.isNotEmpty(), onClick = { close(); startRandom(episodes) })
                    SkMenuItem(stringResource(R.string.swipeactions_label), icon = Icons.Rounded.Swipe, tint = SkRole.ICON_CONTACT, opens = true, enabled = episodes.isNotEmpty(), onClick = { close(); showSwipeActionsDialog = true })
                }
                SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
            }
        }
        HouseTabBar(SearchTabs.entries.filter { it != SearchTabs.PAFeeds || pafeeds.isNotEmpty() }.map { tab ->
            when (tab) {
                SearchTabs.Episodes -> HouseTab(tab.name, stringResource(tab.titleRes), Icons.AutoMirrored.Rounded.FormatListBulleted, SkRole.TAB_ICON_EPISODES, if (answered.isEmpty()) null else episodes.size)
                SearchTabs.Feeds -> HouseTab(tab.name, stringResource(tab.titleRes), Icons.Rounded.Podcasts, SkRole.TAB_ICON_ABOUT, if (answered.isEmpty()) null else feeds.size + assFeeds.size)
                SearchTabs.PAFeeds -> HouseTab(tab.name, stringResource(tab.titleRes), Icons.Rounded.Hub, SkRole.ICON_SHARE, pafeeds.size)
            }
        }, vm.selectedTab.name, Modifier.padding(top = 6.dp)) { vm.selectedTab = SearchTabs.valueOf(it) }
        when (vm.selectedTab) {
            SearchTabs.Episodes -> {
                val states = shareStates(counts)
                FilterShareBar(states, vm.chosenState, { vm.chosenState = it }, Modifier.padding(top = 6.dp))
                val state = stateGroup(states, vm.chosenState) { vm.chosenState = it }
                val places = placesGroup(vm.episodeAlgo, episodesBy)
                val order = orderGroup(vm.episodeSortOrder) { vm.episodeSortOrder = it }
                val tokens = state.items.filter { it.on && !it.fixed } + placesToken(vm.episodeAlgo, places) + orderTokens(order, vm.episodeSortOrder) { vm.episodeSortOrder = it }
                fun clear() { vm.chosenState = null; vm.episodeAlgo.setSearchByAll(); vm.episodeSortOrder = EpisodeSortOrder.DATE_DESC }
                val groups = listOf(state, places, order)
                FilterRow(head, tokens, groups, null, 0, ::clear)
                FoldUnder(head, groups, ::clear, stringResource(R.string.kuchusen_search_help))
            }
            SearchTabs.Feeds -> {
                val places = placesGroup(vm.feedAlgo, feedsBy)
                FilterRow(headFeeds, placesToken(vm.feedAlgo, places), listOf(places), null, 0, vm.feedAlgo::setSearchByAll)
                FoldUnder(headFeeds, listOf(places), vm.feedAlgo::setSearchByAll, stringResource(R.string.kuchusen_search_help))
            }
            SearchTabs.PAFeeds -> {}
        }
    }

    @Composable
    fun FeedCard(feed: Feed) = PodcastCard(
        feed.cover(), feed.title ?: stringResource(R.string.kuchusen_no_title), feed.author, listOfNotNull(episodesWords(feed.episodesCount), if (feed.totleDuration > 0) lengthWords(feed.totleDuration) else null).joinToString(" · "),
        mark = if (feed.lastUpdateFailed) Icons.Rounded.Warning else null, markTint = SkRole.HOME_ERROR, onCover = { if (!feed.isBuilding) navTo(FeedDetails(feedId = feed.id, modeName = FeedScreenMode.Info.name)) },
    ) { if (!feed.isBuilding) navTo(FeedDetails(feedId = feed.id)) }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(topBar = { Head() }) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 9.dp)) {
                val nothing = when (vm.selectedTab) { SearchTabs.Episodes -> episodes.isEmpty(); SearchTabs.Feeds -> feeds.isEmpty() && assFeeds.isEmpty(); SearchTabs.PAFeeds -> pafeeds.isEmpty() }
                when {
                    curSearchString.isBlank() -> EmptyNote(stringResource(R.string.kuchusen_search_begin), Modifier.align(Alignment.Center))
                    nothing && answered != curSearchString.trim() -> EmptyNote(stringResource(R.string.kuchusen_searching), Modifier.align(Alignment.Center))
                    nothing -> EmptyNote(stringResource(R.string.kuchusen_nothing_found), Modifier.align(Alignment.Center)) { SkPill(stringResource(R.string.search_online), opens = true, icon = Icons.Rounded.TravelExplore, iconTint = ink(SkRole.ICON_CONTACT), onClick = ::online) }
                    vm.selectedTab == SearchTabs.Episodes -> EpisodeLazyColumn(episodes, swipeActions = swipeActions, actionButtonCB = { e, type -> if (type in listOf(ButtonTypes.PLAY, ButtonTypes.PLAY_LOCAL, ButtonTypes.STREAM)) appIOScope.launch { queueToVirtual(e, episodes, vm.listIdentity, vm.episodeSortOrder) } })
                    vm.selectedTab == SearchTabs.Feeds -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 5.dp), contentPadding = PaddingValues(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (feeds.isNotEmpty()) {
                            item { PageHeading(stringResource(R.string.kuchusen_podcasts_found), Icons.Rounded.Search, SkRole.ICON_VIEW) }
                            items(items = feeds, key = { "vm_${it.id}" }) { FeedCard(it) }
                        }
                        if (assFeeds.isNotEmpty()) {
                            item { PageHeading(stringResource(R.string.kuchusen_podcasts_of_found), Icons.Rounded.Podcasts, SkRole.TAB_ICON_ABOUT) }
                            items(items = assFeeds, key = { "ass_${it.id}" }) { FeedCard(it) }
                        }
                    }
                    else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 5.dp), contentPadding = PaddingValues(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pafeeds, key = { it.id }) { feed ->
                            val facts = listOf(feed.category.joinToString(), stringResource(R.string.kuchusen_feed_measure, feed.episodesNb.toString(), feed.aveDuration.toString()), stringResource(R.string.kuchusen_subscribers, formatLargeInteger(feed.subscribers)))
                            PodcastCard(feed.imageUrl, feed.name, feed.author, facts.filter { it.isNotBlank() }.joinToString(" · ")) { if (feed.feedUrl.isNotBlank()) navTo(OnlineFeed(url = feed.feedUrl)) }
                        }
                    }
                }
            }
        }
        if (episodeForInfo != null) EpisodeScreen(episodeForInfo!!, listFlow = vm.episodesFlow, allowOpenFeed = true)
        FilterDragLayer(head)
        FilterDragLayer(headFeeds)
    }
}

private const val TAG = "SearchScreen"
