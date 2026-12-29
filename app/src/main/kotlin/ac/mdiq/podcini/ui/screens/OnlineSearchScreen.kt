package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.config.OpmlBackupAgent.Companion.performRestore
import ac.mdiq.podcini.config.settings.OpmlTransporter.OpmlElement
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.shared.EpisodeIPC
import ac.mdiq.podcini.shared.FeedSearchResult
import ac.mdiq.podcini.shared.MediaSearcher
import ac.mdiq.podcini.shared.getEntityId
import ac.mdiq.podcini.shared.prepareUrl
import ac.mdiq.podcini.sourcing.feedTypeOf
import ac.mdiq.podcini.sourcing.mediaSearchersAll
import ac.mdiq.podcini.sourcing.searcher.FeedSearchers
import ac.mdiq.podcini.sourcing.searcher.PodcastSearcherRegistry.searcherInfos
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.feedCountFlow
import ac.mdiq.podcini.storage.database.feedsMap
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.SearchHistorySize
import ac.mdiq.podcini.storage.model.SubscriptionLog.Companion.feedLogsMap
import ac.mdiq.podcini.storage.model.tmpQueue
import ac.mdiq.podcini.storage.model.toEpisode
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.reorderWith
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.compose.AmendSyntheticFeed
import ac.mdiq.podcini.ui.compose.CommonPopupCard
import ac.mdiq.podcini.ui.compose.ConfirmDialog
import ac.mdiq.podcini.ui.compose.EpisodeLazyColumn
import ac.mdiq.podcini.ui.compose.EpisodeScreen
import ac.mdiq.podcini.ui.compose.LayoutMode
import ac.mdiq.podcini.ui.compose.OnlineFeedItem
import ac.mdiq.podcini.ui.compose.OpmlImportSelectionDialog
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.compose.startRandom
import ac.mdiq.podcini.ui.house.EmptyNote
import ac.mdiq.podcini.ui.house.FoldUnder
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.orderGroup
import ac.mdiq.podcini.ui.house.orderTokens
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Logs
import ac.mdiq.podcini.utils.feedAddress
import androidx.collection.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private var searchText by mutableStateOf("")
private var feedSearchResults by mutableStateOf<List<FeedSearchResult>>(listOf())

/** What the podcasts on the page were found for, and with which service. */
private var feedsFoundFor by mutableStateOf<String?>(null)

private var feedSearcher by mutableStateOf(searcherInfos.find { it.tag == "Combined" }!!.searcher)

fun searchSearchString(query: String? = null) {
    searchText = query ?: ""
}

fun setFeedsSearcherAndText(searcherName: String = "", query: String? = null) {
    searchText = query ?: ""
    if (searcherName.isNotBlank()) {
        val searcher_ = searcherInfos.find { it.tag == searcherName }?.searcher
        if (searcher_ != null) feedSearcher = searcher_
    } else feedSearcher = searcherInfos.find { it.tag == "Combined" }!!.searcher
}

private val remoteMediaCache = LruCache<String, List<Episode>>(1)

enum class OnlineSearchTabs(val titleRes: Int) {
    Feeds(R.string.kuchusen_podcasts),
    Media(R.string.episodes_label)
}

class NewSearchVM(modeName: String): ViewModel() {
    internal var readElements by mutableStateOf<List<OpmlElement>>(listOf())

    var showOpmlImportSelectionDialog by mutableStateOf(false)
    val showOPMLRestoreDialog = mutableStateOf(false)
    val numberOPMLFeedsToRestore = mutableIntStateOf(0)

    var episodeSortOrder by mutableStateOf(EpisodeSortOrder.DATE_DESC)

    val mediaSearchers = mutableStateListOf<MediaSearcher>()

    /** What the episodes on the page were found for, and with which services. */
    var mediaFoundFor by mutableStateOf<String?>(null)

    internal var remoteMedia by mutableStateOf<List<Episode>>(listOf())

    var selectedTab by mutableStateOf(OnlineSearchTabs.valueOf(modeName))

    var showProgress by mutableStateOf(false)
    var errorText by mutableStateOf("")

    private var searchJob: Job? = null

    private val mediaAsked get() = searchText + "|" + mediaSearchers.joinToString { it.name }
    private val feedsAsked get() = searchText + "|" + feedSearcher.name

    /** Whether the open tab's list is the answer to what is asked now. */
    val answered get() = if (selectedTab == OnlineSearchTabs.Media) mediaFoundFor == mediaAsked else feedsFoundFor == feedsAsked

    /** Searches for what stands in the field, on the open tab, unless its answer is there already. */
    fun search(again: Boolean = false) {
        if (searchText.isBlank() || feedAddress(searchText) != null || (answered && !again)) return
        searchJob?.cancel()
        errorText = ""
        showProgress = true
        val media = selectedTab == OnlineSearchTabs.Media
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                if (media) searchMedia() else searchFeeds()
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                Logs(TAG, e)
                errorText = e.localizedMessage ?: e.toString()
                showProgress = false
            }
        }
    }

    /** Nothing is asked any more: the lists go too. */
    fun forget() {
        searchJob?.cancel()
        showProgress = false
        errorText = ""
        feedSearchResults = listOf(); feedsFoundFor = null
        remoteMedia = listOf(); mediaFoundFor = null
    }

    init {
        if (appPrefsFlow!!.value.OPMLRestored && feedCountFlow.value == 0) {
            numberOPMLFeedsToRestore.intValue = appPrefsFlow!!.value.OPMLFeedsToRestore
            showOPMLRestoreDialog.value = true
        }
        mediaSearchers.addAll(mediaSearchersAll)
        remoteMediaCache[mediaAsked]?.takeIf { it.isNotEmpty() }?.let { remoteMedia = it; mediaFoundFor = mediaAsked }
        viewModelScope.launch { snapshotFlow { episodeSortOrder }.collectLatest {
            if (remoteMedia.isNotEmpty()) {
                val list = remoteMedia.toMutableList()
                list.reorderWith(episodeSortOrder)
                remoteMedia = list
            }
        } }
    }

    private suspend fun searchMedia() {
        val remoteMediaLimit = 1000
        val asked = mediaAsked
        val text = searchText
        val mediaSearchers = mediaSearchers.toList()
        remoteMedia = listOf()
        val results = mutableSetOf<Episode>()
        fun addItems(items: List<EpisodeIPC>, type: String?) {
            val list = items.toSet().map { it.toEpisode().apply { id = getEntityId(); feedType = type } }
            if (list.isNotEmpty()) results.addAll(list)
        }
        Logd(TAG) { "searchRemoteMedia searchers ${mediaSearchers.size}" }
        for (s in mediaSearchers) {
            val type = feedTypeOf(s)
            val items = s.searchQuick(text)
            Logd(TAG) { "searchQuick ${s.name} items: ${items.size}" }
            addItems(items, type)
        }
        remoteMedia = results.toList()
        var counter = results.size
        while (results.size < remoteMediaLimit) {
            currentCoroutineContext().ensureActive()
            for (s in mediaSearchers) {
                val type = feedTypeOf(s)
                val items = s.getMoreItems()
                Logd(TAG) { "searchRemoteMedia ${s.name} more items: ${items.size}" }
                addItems(items, type)
            }
            remoteMedia = results.toList()
            if (counter >= results.size) break
            counter = results.size
        }
        Logd(TAG) { "searchRemoteMedia found items: $counter" }
        results.forEach { it.id = 0L }
        val list = results.toSet().toMutableList()
        list.reorderWith(episodeSortOrder)
        remoteMedia = list.map { it.apply { id = getEntityId() } }
        currentCoroutineContext().ensureActive()
        remoteMediaCache.put(asked, remoteMedia)
        mediaFoundFor = asked
        showProgress = false
    }

    private suspend fun searchFeeds() {
        val asked = feedsAsked
        val query = searchText
        feedSearchResults = listOf()
        fun feedId(r: FeedSearchResult): Long {
            for (f in feedsMap.values) if (f.downloadUrl == r.feedUrl) return f.id
            return 0L
        }
        val results = feedSearcher.search(query)
        for (r in results) r.feedId = feedId(r)
        currentCoroutineContext().ensureActive()
        feedSearchResults = results.sortedBy { it.title }
        feedsFoundFor = asked
        showProgress = false
    }

    override fun onCleared() {
        Logd(TAG) { "VM onCleared" }
        searchJob?.cancel()
        searchJob = null
    }
}

/** The services podcasts are searched with: all together, each one, and what another app brings. */
@Composable
private fun feedServices(onChange: () -> Unit): FilterGroup {
    val color = ink(SkRole.ICON_CONTACT)
    val all = FeedSearchers.Combined.name
    val chosen = searcherInfos.find { it.searcher.name == feedSearcher.name }?.tag ?: all
    fun pick(tag: String) { searcherInfos.find { it.tag == tag }?.let { feedSearcher = it.searcher; onChange() } }
    return FilterGroup("SERVICES", stringResource(R.string.kuchusen_search_with), color, Icons.Rounded.TravelExplore,
        listOf(FilterItem(all, stringResource(R.string.kuchusen_all), ink(SkRole.FILTER_ON), on = chosen == all, fixed = true) { pick(all) }) + searcherInfos.filter { it.tag != all }.map { info ->
            FilterItem(info.tag, if (info.tag == FeedSearchers.AppleDeep.name) stringResource(R.string.kuchusen_apple_deep) else info.tag, color, Icons.Rounded.TravelExplore, on = chosen == info.tag) { pick(if (chosen == info.tag) all else info.tag) }
        })
}

/** The services episodes are searched with; several can be on at once. */
@Composable
private fun mediaServices(vm: NewSearchVM, onChange: () -> Unit): FilterGroup {
    val color = ink(SkRole.ICON_CONTACT)
    val on = vm.mediaSearchers.map { it.name }.toSet()
    val all = on.size >= mediaSearchersAll.size
    fun set(names: Set<String>) {
        val next = mediaSearchersAll.filter { it.name in names }.ifEmpty { mediaSearchersAll }
        vm.mediaSearchers.clear()
        vm.mediaSearchers.addAll(next)
        onChange()
    }
    return FilterGroup("SERVICES", stringResource(R.string.kuchusen_search_with), color, Icons.Rounded.TravelExplore,
        if (mediaSearchersAll.size < 2) mediaSearchersAll.map { FilterItem(it.name, it.name, color, Icons.Rounded.TravelExplore, on = true, fixed = true) {} }
        else listOf(FilterItem(FeedSearchers.Combined.name, stringResource(R.string.kuchusen_all), ink(SkRole.FILTER_ON), on = all, fixed = true) { set(emptySet()) }) + mediaSearchersAll.map { s ->
            FilterItem(s.name, s.name, color, Icons.Rounded.TravelExplore, on = !all && s.name in on) { set(if (all) setOf(s.name) else if (s.name in on) on - s.name else on + s.name) }
        })
}

@Composable
fun NewSearchScreen(modeName: String = OnlineSearchTabs.Feeds.name) {
    val drawerController = LocalDrawerController.current
    val vm: NewSearchVM = viewModel(key = modeName, factory = viewModelFactory { initializer { NewSearchVM(modeName) } })

    // Addresses an earlier version put into the history leave it.
    LaunchedEffect(Unit) {
        if (appAttribsFlow!!.value.onlineSearchHistory.any { feedAddress(it) != null }) appIOScope.launch { upsert(appAttribsFlow!!.value) { a -> a.onlineSearchHistory.removeAll { feedAddress(it) != null } } }
    }

    ConfirmDialog(R.string.restore_subscriptions_label, stringResource(R.string.restore_subscriptions_summary, vm.numberOPMLFeedsToRestore.intValue), vm.showOPMLRestoreDialog) {
        vm.showProgress = true
        performRestore()
        vm.showProgress = false
    }

    if (vm.showOpmlImportSelectionDialog) OpmlImportSelectionDialog(vm.readElements) { vm.showOpmlImportSelectionDialog = false }

    var showReserveAllDialog by remember { mutableStateOf(false) }
    if (showReserveAllDialog) CommonPopupCard(onDismiss = { showReserveAllDialog = false }) { AmendSyntheticFeed(name_ = "$searchText. By ${vm.mediaSearchers.joinToString { it.name }}", feedType = vm.remoteMedia[0].feedType, onDismiss = { showReserveAllDialog = false }) { feed->
        appIOScope.launch {
            realm.write {
                for (e in vm.remoteMedia) {
                    e.feedId = feed.id
                    copyToRealm(e)
                }
                val eps = query(Episode::class).query("feedId == ${feed.id}").find()
                val dur = eps.sumOf { it.duration }
                findLatest(feed)?.let {
                    it.episodesCount = eps.size
                    it.totleDuration = dur.toLong()
                    it.liveSearchString = searchText
                    it.liveSearchername = vm.mediaSearchers[0].name
                }
            }
        }
    } }

    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    var text by remember(searchText) { mutableStateOf(searchText) }

    fun search(typed: String) {
        val str = typed.trim()
        if (str.isEmpty()) return
        // An address is opened, on either tab. It is neither searched for nor remembered: it may be the listener's own.
        feedAddress(str)?.let { address ->
            navTo(OnlineFeed(url = address))
            return
        }
        searchText = str
        text = str
        appIOScope.launch {
            upsert(appAttribsFlow!!.value) {
                if (str in it.onlineSearchHistory) it.onlineSearchHistory.remove(str)
                it.onlineSearchHistory.add(0, str)
                if (it.onlineSearchHistory.size > SearchHistorySize + 4) it.onlineSearchHistory.apply { subList(SearchHistorySize, size).clear() }
            }
        }
        vm.search(again = true)
    }
    // The words another page brings along are searched for at once; so are the ones in the field on the other tab.
    LaunchedEffect(vm.selectedTab) { vm.search() }

    val head = rememberFilterHead("online", listOf(FeedSearchers.Apple.name, FeedSearchers.PodcastIndex.name, FeedSearchers.AppleDeep.name))
    val headMedia = rememberFilterHead("online-episodes", listOf("order:DATE"))

    @Composable
    fun Head() = PageHead {
        val media = vm.selectedTab == OnlineSearchTabs.Media
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.kuchusen_close), size = 48.dp) { if (!navBack()) drawerController?.open() }
            SearchPill(text, stringResource(if (media) R.string.kuchusen_online_hint else R.string.kuchusen_name_or_address), Modifier.weight(1f), found = if (vm.answered) (if (media) vm.remoteMedia.size else feedSearchResults.size) else null,
                onText = { text = it; if (it.isEmpty()) { searchText = ""; vm.forget() } }, onSearch = { search(text) }, onPaste = { text = it; search(it) }, history = appAttribs.onlineSearchHistory.filter { feedAddress(it) == null }, onHistory = { search(it) }) { close ->
                SkMenuItem(stringResource(R.string.top_podcasts), icon = Icons.Rounded.TrendingUp, tint = SkRole.ICON_SHARE, opens = true, onClick = { close(); navTo(TopChart) })
                SkMenuItem(stringResource(R.string.kuchusen_search_mine), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); if (feedAddress(text) == null) setSearchTerms(text.trim()); navTo(Search) })
                if (media) {
                    SkMenuItem(stringResource(R.string.kuchusen_play_random), icon = Icons.Rounded.Shuffle, tint = SkRole.ICON_CALL, enabled = vm.remoteMedia.isNotEmpty(), onClick = { close(); startRandom(vm.remoteMedia) })
                    if (vm.mediaSearchers.size == 1 && !vm.showProgress && vm.remoteMedia.isNotEmpty()) SkMenuItem(stringResource(R.string.reserve_all), icon = Icons.Rounded.LibraryAdd, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); showReserveAllDialog = true })
                }
                SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
            }
        }
        HouseTabBar(OnlineSearchTabs.entries.map { tab ->
            when (tab) {
                OnlineSearchTabs.Feeds -> HouseTab(tab.name, stringResource(tab.titleRes), Icons.Rounded.Podcasts, SkRole.TAB_ICON_ABOUT, feedSearchResults.size.takeIf { it > 0 })
                OnlineSearchTabs.Media -> HouseTab(tab.name, stringResource(tab.titleRes), Icons.AutoMirrored.Rounded.FormatListBulleted, SkRole.TAB_ICON_EPISODES, vm.remoteMedia.size.takeIf { it > 0 })
            }
        }, vm.selectedTab.name, Modifier.padding(top = 6.dp)) { vm.selectedTab = OnlineSearchTabs.valueOf(it) }
        if (media) {
            val services = mediaServices(vm) { vm.search() }
            val order = orderGroup(vm.episodeSortOrder) { vm.episodeSortOrder = it }
            fun clear() {
                vm.episodeSortOrder = EpisodeSortOrder.DATE_DESC
                services.items.firstOrNull { it.key == FeedSearchers.Combined.name && !it.on }?.onToggle?.invoke()
            }
            FilterRow(headMedia, services.items.filter { it.on && !it.fixed } + orderTokens(order, vm.episodeSortOrder) { vm.episodeSortOrder = it }, listOf(services, order), null, 0, ::clear)
            FoldUnder(headMedia, listOf(services, order), ::clear, stringResource(R.string.kuchusen_search_several_help))
        } else {
            val services = feedServices { vm.search() }
            fun clear() { services.items.first().onToggle() }
            FilterRow(head, services.items.filter { it.on && !it.fixed }, listOf(services), null, 0, ::clear)
            FoldUnder(head, listOf(services), ::clear, stringResource(R.string.kuchusen_search_one_help))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(topBar = { Head() }) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
                val media = vm.selectedTab == OnlineSearchTabs.Media
                when {
                    media && vm.remoteMedia.isNotEmpty() -> EpisodeLazyColumn(vm.remoteMedia, isExternal = true, layoutMode = LayoutMode.WideImage.code, swipeActions = null, preferSingleAction = true, actionButtonCB = { e, type -> if (type in listOf(ButtonTypes.STREAM_ONE, ButtonTypes.STREAM_REPEAT)) actQueueFlow.update { tmpQueue() } })
                    !media && feedSearchResults.isNotEmpty() -> LazyColumn(state = rememberLazyListState(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 10.dp), modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp)) {
                        items(feedSearchResults) { result ->
                            val urlPrepared = remember(result.feedUrl) { result.feedUrl?.let { prepareUrl(it) } }
                            val sLog = remember(urlPrepared, result.title, feedLogsMap) { feedLogsMap?.get(urlPrepared) ?: feedLogsMap?.get(result.title) }
                            OnlineFeedItem(result, sLog)
                        }
                    }
                    vm.showProgress -> {}
                    vm.errorText.isNotEmpty() -> EmptyNote(vm.errorText) { SkPill(stringResource(R.string.retry), main = true, icon = Icons.Rounded.Refresh, iconTint = ink(SkRole.ICON_CALL)) { vm.search(again = true) } }
                    vm.answered && searchText.isNotBlank() -> EmptyNote(stringResource(R.string.no_results_for_query, searchText))
                    else -> EmptyNote(stringResource(if (media) R.string.kuchusen_search_episodes_note else R.string.kuchusen_add_podcast_note)) {
                        SkPill(stringResource(R.string.top_podcasts), opens = true, icon = Icons.Rounded.TrendingUp, iconTint = ink(SkRole.STATE_GOOD)) { navTo(TopChart) }
                    }
                }
                if (vm.showProgress) CircularProgressIndicator(color = ink(SkRole.ACCENT), strokeWidth = 6.dp, modifier = Modifier.size(50.dp))
            }
        }
        if (episodeForInfo != null) EpisodeScreen(episodeForInfo!!, isExternal = true, allowOpenFeed = true)
        FilterDragLayer(head)
        FilterDragLayer(headMedia)
    }
}

private const val TAG = "FindFeeds"
