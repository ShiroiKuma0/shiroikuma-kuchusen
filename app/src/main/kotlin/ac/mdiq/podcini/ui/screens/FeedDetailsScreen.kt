package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.ui.house.PrivateShareDialog
import ac.mdiq.podcini.ui.house.seemsPrivate
import ac.mdiq.podcini.ui.compose.showSwipeActionsDialog
import ac.mdiq.podcini.ui.compose.startRandom
import ac.mdiq.podcini.ui.house.Cover
import ac.mdiq.podcini.ui.house.MoreButton
import ac.mdiq.podcini.ui.house.PODCAST_PINS
import ac.mdiq.podcini.ui.house.PageHeading
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.episodesWords
import ac.mdiq.podcini.ui.house.houseCard
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.labelSize
import ac.mdiq.podcini.ui.house.lengthWords
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.house.podcastFilters
import ac.mdiq.podcini.ui.house.shareState
import ac.mdiq.podcini.ui.house.shareStates
import ac.mdiq.podcini.ui.sk.FilterChip
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterFoldUnder
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.FilterShareBar
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkMenuToggle
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.ui.sk.skFold
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.sp
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.sourcing.download.RequestType
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.runOrAsk
import ac.mdiq.podcini.sourcing.feed.Updater
import ac.mdiq.podcini.sourcing.feed.Updater.Companion.updateFeedFull
import ac.mdiq.podcini.sourcing.isExtFeed
import ac.mdiq.podcini.sourcing.sendFeed
import ac.mdiq.podcini.sourcing.typeClientMap
import ac.mdiq.podcini.storage.database.cleanUp
import ac.mdiq.podcini.storage.database.deleteFeed
import ac.mdiq.podcini.storage.database.getEpisodes
import ac.mdiq.podcini.storage.database.getEpisodesAsListFlow
import ac.mdiq.podcini.storage.database.getHistoryAsFlow
import ac.mdiq.podcini.storage.database.queueToVirtual
import ac.mdiq.podcini.storage.database.realm

import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.DownloadResult
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.SubscriptionLog
import ac.mdiq.podcini.storage.model.SubscriptionLog.Companion.feedLogsMap
import ac.mdiq.podcini.storage.model.SubscriptionLog.Companion.takeCodePoints
import ac.mdiq.podcini.storage.model.allVolumes
import ac.mdiq.podcini.storage.specs.EpisodeFilter
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.compareToNatural
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.storage.specs.Rating.Companion.fromCode
import ac.mdiq.podcini.storage.utils.AddLocalFolder
import ac.mdiq.podcini.storage.utils.persistedTrees
import ac.mdiq.podcini.storage.utils.toSafeUri
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.SwipeActions
import ac.mdiq.podcini.ui.actions.playActions
import ac.mdiq.podcini.ui.actions.streamActions
import ac.mdiq.podcini.ui.compose.ChooseRatingDialog
import ac.mdiq.podcini.ui.compose.CommentEditingDialog
import ac.mdiq.podcini.ui.compose.ConfirmDialog
import ac.mdiq.podcini.ui.compose.EpisodeLazyColumn
import ac.mdiq.podcini.ui.compose.EpisodeScreen
import ac.mdiq.podcini.ui.compose.LayoutMode
import ac.mdiq.podcini.ui.compose.RemoveFeedDialog
import ac.mdiq.podcini.ui.compose.SendToDevice
import ac.mdiq.podcini.ui.compose.TagSettingDialog
import ac.mdiq.podcini.ui.compose.TagType
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.compose.feedOperationText
import ac.mdiq.podcini.ui.utils.HtmlToPlainText
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logs
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.copyToClipboard
import ac.mdiq.podcini.utils.formatAbbrev
import ac.mdiq.podcini.utils.formatDateTimeFlex
import ac.mdiq.podcini.utils.fullDateTimeString
import ac.mdiq.podcini.utils.isCallable
import ac.mdiq.podcini.utils.openInSystemDefault
import ac.mdiq.podcini.utils.shareText
import ac.mdiq.podcini.utils.timeIt
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import ac.mdiq.podcini.ui.sk.m3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.xilinjia.krdb.query.Sort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


enum class FeedScreenMode {
    List,
    History,
    Info,
    Statistics
}

class FeedDetailsVM(feedId: Long = 0L, modeName: String = FeedScreenMode.List.name): ViewModel() {
    val screenModeFlow = MutableStateFlow(FeedScreenMode.valueOf(modeName))

    var enableFilter by  mutableStateOf(true)

    val feedFlow: StateFlow<Feed?> = realm.query(Feed::class).query("id == $0", feedId).asFlow().map { change -> change.list.firstOrNull() }
    .stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = null)

    val episodesFlow: StateFlow<List<Episode>> = combine(feedFlow.filterNotNull(), screenModeFlow, snapshotFlow { enableFilter })
        { feed, mode, enableFilter -> Triple(feed, mode, enableFilter) }.distinctUntilChanged().flatMapLatest { [feed, mode, enableFilter] ->
            Logd(TAG) { "episodesFlow rebuilding flow" }
            listIdentity = "FeedDetails.${feed.id}"
            when {
                mode == FeedScreenMode.Info || mode == FeedScreenMode.Statistics -> emptyFlow()
                mode == FeedScreenMode.History -> {
                    listIdentity += ".History"
                    getHistoryAsFlow(feed.id).map { it.list }
                }
                enableFilter && feed.filterString.isNotBlank() -> {
                    listIdentity += ".${feed.filterString}.${feed.episodeSortOrder.name}"
                    try {
                        getEpisodesAsListFlow(feed.episodeFilter, feed.episodeSortOrder, feed.id)
                    } catch (e: Throwable) {
                        Loge(TAG, e, "getEpisodesAsFlow error, retry")
                        val feed_ = upsert(feed) {
                            it.episodeFilter = EpisodeFilter("")
                            it.episodeSortOrder = EpisodeSortOrder.DATE_DESC
                        }
                        getEpisodesAsListFlow(feed_.episodeFilter, feed_.episodeSortOrder, feed_.id)
                    }
                }
                else -> {
                    listIdentity += "..${feed.episodeSortOrder.name}"
                    getEpisodesAsListFlow(EpisodeFilter(""), feed.episodeSortOrder, feed.id)
                }
            }.map {
                when (feed.episodeSortOrder) {
                    EpisodeSortOrder.TITLE_ASC -> it.sortedWith { episode, episode1 -> episode.title?.compareToNatural(episode1.title?:"") ?: -1 }
                    EpisodeSortOrder.TITLE_DESC -> it.sortedWith { episode, episode1 -> episode1.title?.compareToNatural(episode.title?:"") ?: -1 }
                    else -> it
                }

            }
        }.distinctUntilChanged().stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList())

    var listIdentity by  mutableStateOf("")
    var showHeader by mutableStateOf(true)

    var feedEpisodesSize by mutableIntStateOf(0)

    val logs: List<DownloadResult>

    init {
        Logd(TAG) { "FeedDetailsVM init feedId: $feedId" }
        timeIt("$TAG start of init")
        feedEpisodesSize = realm.query(Episode::class).query("feedId == $feedId").count().find().toInt()
        logs = realm.query(DownloadResult::class).query("feedfileId == $feedId AND feedfileType == ${RequestType.FEED.code}").sort("completionTime",  Sort.DESCENDING).find()
        timeIt("$TAG end of init")
    }

    override fun onCleared() {
        Logd(TAG) { "FeedDetailsVM onCleared" }
    }
}

@Composable
fun FeedDetailsScreen(feedId: Long = 0L, modeName: String = FeedScreenMode.List.name) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val context by rememberUpdatedState(LocalContext.current)
    val drawerController = LocalDrawerController.current

    val vm: FeedDetailsVM = viewModel(key = feedId.toString(), factory = viewModelFactory { initializer { FeedDetailsVM(feedId = feedId, modeName = modeName) } })

    val feed by vm.feedFlow.collectAsStateWithLifecycle()
    val screenMode by vm.screenModeFlow.collectAsStateWithLifecycle()

//    Logd(TAG) { "FeedDetailsScreen guid: ${feed?.identifier} medium: ${feed?.medium} aiContent: ${feed?.aiContent} images: ${feed?.images?.size}" }
//    feed?.images?.forEach { Logd(TAG) { "FeedDetailsScreen image: ${it.type} ${it.purpose} ${it.aspectRatio} ${it.width} ${it.height} ${it.href}" } }
    val deletionLogs = remember { mutableStateSetOf<SubscriptionLog>() }
    LaunchedEffect(feed?.id) {
        deletionLogs.clear()
        if (feed != null) {
            val logs = mutableSetOf<SubscriptionLog>()
            feedLogsMap?.get(feed!!.id.toString())?.apply { logs.add(this) }
            if (!feed?.title.isNullOrBlank()) feedLogsMap?.get(feed!!.title)?.apply { logs.add(this) }
            if (!feed?.downloadUrl.isNullOrBlank()) feedLogsMap?.get(feed!!.downloadUrl)?.apply { logs.add(this) }
            feed?.description?.takeCodePoints(100).takeIf { !it.isNullOrBlank() }.apply { feedLogsMap?.get(this)?.apply { logs.add(this) } }
            if (logs.isNotEmpty()) deletionLogs.addAll(logs)
            appIOScope.launch { upsert(feed!!) { it.lastVisited = nowInMillis() } }
        }
    }

    val swipeActions = remember { SwipeActions(TAG) }

    val connectLocalFolderLauncher: ActivityResultLauncher<Uri?> = rememberLauncherForActivityResult(contract = AddLocalFolder()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val context = getAppContext()
        persistedTrees.add(uri)
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        appIOScope.launch {
            try {
                if (feed != null) {
                    val feed_ = upsert(feed!!) {
                        it.downloadUrl = uri.toString()
                        it.isLocal = true
                    }
                    updateFeedFull(feed_, removeUnlistedItems = true)
                }
                Logt(TAG, "Folder $uri connected " + context.getString(R.string.OK))
            } catch (e: Throwable) { Loge(TAG, e.localizedMessage ?: "No message") }
        }
    }

    DisposableEffect(lifecycleOwner) {
        Logd(TAG) { "in DisposableEffect" }
        val observer = LifecycleEventObserver { _, event ->
            Logd(TAG) { "DisposableEffect LifecycleEventObserver: $event" }
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    Logd(TAG) { "ON_CREATE feedId: $feedId" }
                    //                    val testNum = 1
                    //                    val eList = realm.query(Episode::class).query("feedId == ${vm.feedID} AND playState == ${PlayState.SOON.code} SORT(pubDate DESC) LIMIT($testNum)").find()
                    //                    Logd(TAG) { "test eList: ${eList.size}" }
                }
                Lifecycle.Event.ON_START -> {}
                Lifecycle.Event.ON_RESUME -> {}
                Lifecycle.Event.ON_STOP -> {}
                Lifecycle.Event.ON_DESTROY -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            Logd(TAG) { "DisposableEffect onDispose" }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val showConnectLocalFolderConfirm = remember { mutableStateOf(false) }
    var showChooseRatingDialog by remember { mutableStateOf(false) }
    var sharePrivate by remember { mutableStateOf(false) }
    if (sharePrivate) PrivateShareDialog({ sharePrivate = false }) { feed?.downloadUrl?.let { context.shareText(it, R.string.share_url_label) } }
    var showRemoveFeedDialog by remember { mutableStateOf(false) }
    var showTagsSettingDialog by remember { mutableStateOf(false) }
    var showToDeviceDialog by remember { mutableStateOf(false) }

    val episodes by vm.episodesFlow.collectAsStateWithLifecycle()
    var query by rememberSaveable(feedId) { mutableStateOf("") }
    var chosenState by rememberSaveable(feedId) { mutableStateOf<String?>(null) }
    val counts = remember(episodes) { episodes.groupingBy { it.shareState() }.eachCount() }
    val shown = remember(episodes, query, chosenState, screenMode) {
        val wanted = skFold(query.trim())
        if (screenMode == FeedScreenMode.List || screenMode == FeedScreenMode.History) episodes.filter { e -> (chosenState == null || screenMode == FeedScreenMode.History || "s:" + e.shareState().name == chosenState) && (wanted.isEmpty() || skFold(e.title.orEmpty()).contains(wanted)) }
        else episodes
    }

    LaunchedEffect(feedOperationText) {
        if (feedOperationText.isEmpty()) vm.feedEpisodesSize = realm.query(Episode::class).query("feedId == $feedId").count().find().toInt()
    }

    LaunchedEffect(modeName) { vm.screenModeFlow.update { FeedScreenMode.valueOf(modeName) } }

    @Composable
    fun OpenDialogs() {
        ConfirmDialog(0, stringResource(R.string.reconnect_local_folder_warning), showConnectLocalFolderConfirm) {
            try { connectLocalFolderLauncher.launch(null) } catch (e: ActivityNotFoundException) { Logs(TAG, e, "No activity found. Should never happen...") }
        }
        if (showChooseRatingDialog) ChooseRatingDialog(listOf(feed!!)) { showChooseRatingDialog = false }
        if (showRemoveFeedDialog) RemoveFeedDialog(listOf(feed!!), onDismiss = { showRemoveFeedDialog = false }) { navBack() }
        swipeActions.ActionOptionsDialog()
        if (showTagsSettingDialog && feed != null) TagSettingDialog(TagType.Feed, feed!!.tags, onDismiss = { showTagsSettingDialog = false }) { tags ->
            appIOScope.launch {
                upsert(feed!!) {
                    it.tags.clear()
                    it.tags.addAll(tags)
                }
            }
        }
        if (showToDeviceDialog) SendToDevice(onDismiss = { showToDeviceDialog = false}) { host, port, remove, note ->
            appIOScope.launch {
                sendFeed(host, port, feed!!.id) {
                    if (remove) appIOScope.launch { deleteFeed(feed!!.id) }
                    else if (note.isNotBlank()) {
                        appIOScope.launch {
                            upsert(feed!!) {
                                if (it.comment.isNotBlank()) it.comment += "\n"
                                it.comment += fullDateTimeString() + "\n$note"
                            }
                        }
                    }
                    showToDeviceDialog =  false
                }
            }
        }
    }

    val lazyListState = rememberLazyListState()
    fun onImgLongClick() {
        for (i in 0..1) {
            if (theatres[i].mPlayerFlow.value?.curMediaFlow?.value?.feedId == feedId) {
                if (screenMode == FeedScreenMode.List) {
                    if (episodes.size > 5) {
                        val index = shown.indexOfFirst { it.id == theatres[i].mPlayerFlow.value?.curMediaFlow?.value?.id }
                        if (index >= 0) scope.launch { lazyListState.scrollToItem(index) }
                        else Logt(TAG, "can not find curMediaFlow.value to scroll to")
                    } else Logt(TAG, "only scroll when episodes number is larger than 5")
                } else vm.screenModeFlow.update { FeedScreenMode.List }
            } else if (theatres[i].mPlayerFlow.value?.curMediaFlow?.value?.feedId != null) navTo(FeedDetails(feedId = theatres[i].mPlayerFlow.value?.curMediaFlow?.value!!.feedId!!))
        }
    }

    // The head folds away as the list is scrolled up and comes back as it is scrolled down.
    val foldPx = with(LocalDensity.current) { 140.dp.toPx() }
    val folded = remember { mutableFloatStateOf(0f) }
    val nestedScrollConnection = remember(foldPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val before = folded.floatValue
                folded.floatValue = (before - available.y / foldPx).coerceIn(0f, 1f)
                return if (folded.floatValue != before) Offset(0f, available.y) else Offset.Zero
            }
        }
    }
    LaunchedEffect(screenMode) { folded.floatValue = 0f }
    fun Modifier.folding() = clipToBounds().layout { measurable, constraints ->
        val placed = measurable.measure(constraints)
        val height = (placed.height * (1f - folded.floatValue)).toInt()
        layout(placed.width, height) { placed.place(0, height - placed.height) }
    }
    @Stable
    class PullDismissState {
        var offsetPx by mutableFloatStateOf(0f)
        var heightPx by mutableFloatStateOf(0f)
        suspend fun settle(velocity: Float, dismissFraction: Float = 0.25f): Boolean {
            val dismiss = offsetPx > heightPx * dismissFraction || velocity > 2000f
            animate(offsetPx, if (dismiss) heightPx else 0f, velocity) { v, _ -> offsetPx = v }
            return dismiss
        }
    }
    val dismissState = remember { PullDismissState() }

    val head = rememberFilterHead("podcast", PODCAST_PINS)

    @Composable
    fun FilterHead() {
        val history = screenMode == FeedScreenMode.History
        SearchPill(query, stringResource(if (history) R.string.kuchusen_search_history else R.string.kuchusen_search_episodes), Modifier.padding(top = 10.dp), found = shown.size, total = if (history) episodes.size else vm.feedEpisodesSize, onText = { query = it }) { close ->
            SkMenuItem(stringResource(R.string.kuchusen_play_random), icon = Icons.Rounded.Shuffle, tint = SkRole.ICON_CALL, enabled = shown.isNotEmpty(), onClick = { close(); startRandom(shown) })
            SkMenuItem(stringResource(R.string.kuchusen_search_everywhere), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); navTo(Search) })
            SkMenuItem(stringResource(R.string.swipeactions_label), icon = Icons.Rounded.Swipe, tint = SkRole.ICON_CONTACT, opens = true, onClick = { close(); showSwipeActionsDialog = true })
            SkMenuDivider()
            SkMenuToggle(stringResource(R.string.kuchusen_only_history), history, { on -> vm.screenModeFlow.update { if (on) FeedScreenMode.History else FeedScreenMode.List } }, icon = Icons.Rounded.History, tint = SkRole.ICON_MESSAGE)
            if (!history) SkMenuToggle(stringResource(R.string.kuchusen_filters_apply), vm.enableFilter, { vm.enableFilter = it }, icon = Icons.Rounded.FilterAlt, tint = SkRole.ICON_VIEW)
        }
        if (history) {
            Row(Modifier.padding(vertical = 8.dp)) { FilterChip(stringResource(R.string.kuchusen_only_history), ink(SkRole.FILTER_ON), on = true, onClick = { vm.screenModeFlow.update { FeedScreenMode.List } }, icon = Icons.Rounded.History, closable = true) }
            return
        }
        val states = shareStates(counts)
        fun order(o: EpisodeSortOrder) { feed?.let { f -> appIOScope.launch { upsert(f) { it.episodeSortOrder = o } } } }
        fun filter(set: EpisodeFilter) { feed?.let { f -> appIOScope.launch { upsert(f) { it.episodeFilter = set } }; vm.enableFilter = true } }
        FilterShareBar(states, chosenState, { chosenState = it }, Modifier.folding().padding(top = 8.dp))
        if (feed == null) return
        val filters = podcastFilters(feed!!, states, chosenState, { chosenState = it }, ::filter, ::order)
        fun clear() {
            chosenState = null
            filter(EpisodeFilter(""))
            order(EpisodeSortOrder.DATE_DESC)
        }
        FilterRow(head, filters.tokens, filters.groups, shown.size, vm.feedEpisodesSize, ::clear)
        if (head.open) Box(Modifier.folding().padding(bottom = 8.dp).heightIn(max = 380.dp).verticalScroll(rememberScrollState())) { FilterFoldUnder(head, filters.groups, ::clear) }
    }

    fun refresh() {
        when {
            feed == null -> Logt(TAG, "feed is null, can not refresh")
            feed!!.isSynthetic() && feed!!.liveSearchString.isNotBlank() && !feed!!.liveSearchername.isNullOrBlank() -> runOrAsk(feeds = listOf(feed!!))
            feed!!.isSynthetic() -> {
                val eps = realm.query(Episode::class).query("feedId == ${feed!!.id}").find()
                val count = eps.size
                val dur = eps.sumOf { it.duration }
                appIOScope.launch {
                    upsert(feed!!) {
                        it.episodesCount = count
                        it.totleDuration = dur.toLong()
                    }
                }
                Logt(TAG, "episode count updated for synthetic feed: $count")
            }
            feed!!.inNormalVolume -> runOrAsk(feeds = listOf(feed!!))
            else -> Logt(TAG, "feed is archived, can not refresh")
        }
    }

    @Composable
    fun TopHeader() {
        @Composable
        fun Modifier.pullDismissHandle(state: PullDismissState, onDismiss: () -> Unit): Modifier {
            val currentOnDismiss by rememberUpdatedState(onDismiss)
            val dragState = rememberDraggableState { delta -> state.offsetPx = (state.offsetPx + delta).coerceAtLeast(0f) }
            return draggable(state = dragState, orientation = Orientation.Vertical, onDragStopped = { velocity -> if (state.settle(velocity)) currentOnDismiss() })
        }
        Column(Modifier.fillMaxWidth().background(ink(SkRole.GROUND)).statusBarsPadding().pullDismissHandle(dismissState) { navBack() }.padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().folding().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Cover(feed?.images?.firstOrNull()?.href, Modifier.size(SkUi.dp(SkSize.PODCAST_COVER)).combinedClickable(
                    onClick = { if (feed != null) vm.screenModeFlow.update { if (screenMode == FeedScreenMode.List) FeedScreenMode.Info else FeedScreenMode.List } }, onLongClick = { onImgLongClick() }), radius = 14.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(feed?.title ?: stringResource(R.string.kuchusen_no_title), color = ink(SkRole.PODCAST_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 3).sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val length = remember(shown) { shown.sumOf { it.duration.toLong() } }
                    val line = if (feedOperationText.isNotBlank()) feedOperationText
                    else listOfNotNull(feed?.author?.takeIf { it.isNotBlank() }, episodesWords(vm.feedEpisodesSize), if (length > 0) lengthWords(length) else null).joinToString(" · ")
                    Text(line, color = ink(SkRole.PODCAST_META), fontSize = noteSize(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (feed != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundButton(Icons.Rounded.Refresh, stringResource(R.string.refresh_label), tint = SkRole.PODCAST_REFRESH_ICON) { refresh() }
                    RoundButton(ImageVector.vectorResource(remember(feed?.rating) { Rating.fromCode(feed?.rating ?: 0).res }), stringResource(R.string.set_rating_label), tint = SkRole.PODCAST_RATE_ICON) { showChooseRatingDialog = true }
                    MoreButton(size = 42.dp) { close ->
                        SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
                        if (feed?.queue != null) SkMenuItem(stringResource(R.string.kuchusen_its_queue), icon = Icons.AutoMirrored.Rounded.PlaylistPlay, tint = SkRole.ICON_MESSAGE, opens = true, onClick = {
                            close()
                            navTo(Queues(id = feed?.queue?.id ?: -1L))
                            sheetState.value = SheetPos.Partial
                        })
                        if (!feed?.downloadUrl.isNullOrBlank()) DropdownMenuItem(act = R.string.share_label, text = { Text(stringResource(R.string.share_label)) }, onClick = {
                            if (feed?.seemsPrivate() == true) sharePrivate = true else context.shareText(feed?.downloadUrl!!, R.string.share_url_label)
                            close()
                        })
                        if (!feed?.link.isNullOrBlank()) DropdownMenuItem(act = R.string.visit_website_label, text = { Text(stringResource(R.string.visit_website_label)) }, onClick = {
                            val isCallable = !feed?.link.isNullOrEmpty() && isCallable(Intent(Intent.ACTION_VIEW, feed!!.link!!.toSafeUri()))
                            if (isCallable) openInSystemDefault(feed!!.link!!)
                            else Loge(TAG, "feed link is not valid: ${feed?.link}")
                            close()
                        })
                        if (feed?.isSynthetic() == false) DropdownMenuItem(act = R.string.transfer_to_device, text = { Text(stringResource(R.string.transfer_to_device)) }, onClick = {
                            showToDeviceDialog = true
                            close()
                        })
                        if (feed?.isLocal == true) DropdownMenuItem(act = R.string.reconnect_local_folder, text = { Text(stringResource(R.string.reconnect_local_folder)) }, onClick = {
                            showConnectLocalFolderConfirm.value = true
                            close()
                        })
                        val isExtFeed = remember(feed?.id) { isExtFeed(feed) }
                        if (vm.feedEpisodesSize > 0 && !isExtFeed) DropdownMenuItem(act = R.string.fetch_size, text = { Text(stringResource(R.string.fetch_size)) }, onClick = {
                            feedOperationText = context.getString(R.string.fetch_size)
                            scope.launch(Dispatchers.IO) {
                                val feedEpisodes = getEpisodes(null, null, feedId, copy = false)
                                for (e in feedEpisodes) e.fetchMediaSize(force = true)
                                withContext(Dispatchers.Main) { feedOperationText = "" }
                            }
                            close()
                        })
                        DropdownMenuItem(act = R.string.clean_up, text = { Text(stringResource(R.string.clean_up)) }, onClick = {
                            feedOperationText = context.getString(R.string.clean_up)
                            appIOScope.launch {
                                val f = realm.copyFromRealm(feed!!)
                                cleanUp(f)
                                withContext(Dispatchers.Main) { feedOperationText = "" }
                            }
                            close()
                        })
                        DropdownMenuItem(act = R.string.refresh_complete_feed, text = { Text(stringResource(R.string.refresh_complete_feed)) }, onClick = {
                            appIOScope.launch { Updater(listOf(feed!!), fullUpdate = true, doItAnyway = true, removeUnlisted = true).start() }
                            close()
                        })
                        DropdownMenuItem(act = R.string.remove_feed, text = { Text(stringResource(R.string.remove_feed)) }, onClick = {
                            showRemoveFeedDialog = true
                            close()
                        })
                    }
                }
            }
            HouseTabBar(listOf(
                HouseTab("episodes", stringResource(R.string.episodes_label), Icons.AutoMirrored.Rounded.FormatListBulleted, SkRole.TAB_ICON_EPISODES, vm.feedEpisodesSize),
                HouseTab("about", stringResource(R.string.kuchusen_about), Icons.Rounded.Description, SkRole.TAB_ICON_ABOUT),
                HouseTab("statistics", stringResource(R.string.statistics_label), Icons.Rounded.BarChart, SkRole.TAB_ICON_STATISTICS),
                HouseTab("settings", stringResource(R.string.settings_label), Icons.Rounded.Settings, SkRole.TAB_ICON_SETTINGS),
            ), when (screenMode) { FeedScreenMode.Info -> "about"; FeedScreenMode.Statistics -> "statistics"; else -> "episodes" }) { key ->
                when (key) {
                    "about" -> vm.screenModeFlow.update { FeedScreenMode.Info }
                    "statistics" -> vm.screenModeFlow.update { FeedScreenMode.Statistics }
                    "settings" -> feed?.let {
                        feedsToSet = listOf(it)
                        navTo(FeedsSettings)
                    }
                    else -> vm.screenModeFlow.update { FeedScreenMode.List }
                }
            }
            if ((screenMode == FeedScreenMode.List || screenMode == FeedScreenMode.History) && vm.showHeader) FilterHead()
        }
    }

    @Composable
    fun InfoUI() {
        var showEditComment by remember { mutableStateOf(false) }
        val localTime = remember { nowInMillis() }
        val editCommentText = rememberTextFieldState(initialText = feed?.comment ?: "")
        if (feed != null && showEditComment) CommentEditingDialog(textState = editCommentText, onDismiss = {showEditComment = false},
            onSave = {
                upsert(feed!!) {
                    it.comment = editCommentText.text.toString()
                    it.commentTime = localTime
                }
            })
        @Composable
        fun Fact(label: String, value: String, onClick: (() -> Unit)? = null) = Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 3.dp)) {
            Text(label, color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.width(150.dp).padding(end = 10.dp))
            SelectionContainer { Text(value, color = ink(SkRole.TEXT_BODY), fontSize = labelSize()) }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            if (deletionLogs.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).houseCard(frame = SkRole.WARNING).padding(12.dp)) {
                Text(stringResource(R.string.feed_likely_removed), color = ink(SkRole.WARNING), fontSize = labelSize(), fontWeight = FontWeight.Bold)
                for (sLog in deletionLogs) {
                    if (sLog.comment.isNotBlank()) Text(sLog.comment, color = ink(SkRole.TEXT_BODY), fontSize = labelSize())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.rating_label) + " ", color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
                        Icon(imageVector = ImageVector.vectorResource(remember(sLog.id) { fromCode(sLog.rating).res }), tint = ink(SkRole.PODCAST_RATE_ICON), contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    if (!sLog.description.isNullOrBlank()) Text(sLog.description ?: "", color = ink(SkRole.TEXT_BODY), fontSize = noteSize())
                    Text(stringResource(R.string.removed_on) + ": " + remember(sLog.id) { formatAbbrev(sLog.cancelDate) }, color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(bottom = 6.dp))
                }
            }
            val plain = remember(feed?.description) { HtmlToPlainText.getPlainText(feed?.description ?: "").trim() }
            if (plain.isNotEmpty()) SelectionContainer { Text(plain, color = ink(SkRole.TEXT_BODY), fontSize = labelSize(), lineHeight = (SkUi.size(SkSize.LABEL_SIZE) * 1.45f).sp) }

            PageHeading(stringResource(R.string.kuchusen_facts), Icons.Rounded.Info, SkRole.TAB_ICON_ABOUT)
            Fact(stringResource(R.string.by), feed?.author?.takeIf { it.isNotBlank() } ?: stringResource(R.string.kuchusen_unknown))
            if (!feed?.medium.isNullOrBlank()) Fact(stringResource(R.string.medium), feed!!.medium!!)
            Fact(stringResource(R.string.score), "${feed?.score} (${feed?.scoreCount})")
            val noVolume = stringResource(R.string.kuchusen_none)
            Fact(stringResource(R.string.kuchusen_volume), remember(feed?.volumeId, noVolume) { if (feed?.volumeId == -1L) noVolume else allVolumes.find { it.id == feed?.volumeId }?.name ?: noVolume })
            Fact(stringResource(R.string.kuchusen_its_queue), feed?.queue?.name ?: noVolume)
            if (feed?.isSynthetic() == false || !feed?.liveSearchString.isNullOrBlank()) Fact(stringResource(R.string.full_update), formatDateTimeFlex(feed?.lastFullUpdateTime ?: 0L))
            if (feed?.inNormalVolume != true) Fact(stringResource(R.string.kuchusen_note), stringResource(R.string.archived_feed))
            if (!feed?.liveSearchString.isNullOrBlank()) Fact(stringResource(R.string.kuchusen_note), stringResource(R.string.live_synthetic))
            if (feed?.aiContent == true) Fact(stringResource(R.string.kuchusen_note), stringResource(R.string.is_ai_content))
            if (feed?.isSynthetic() != true && !feed?.downloadUrl.isNullOrBlank()) {
                Fact(stringResource(R.string.kuchusen_address), feed!!.downloadUrl!!)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    SkPill(stringResource(R.string.kuchusen_open_address), opens = true, icon = Icons.AutoMirrored.Rounded.OpenInNew, iconTint = ink(SkRole.ICON_VIEW)) { openInSystemDefault(feed!!.downloadUrl!!) }
                    SkPill(stringResource(R.string.kuchusen_copy_address), icon = Icons.Rounded.ContentCopy, iconTint = ink(SkRole.ICON_SHARE)) { copyToClipboard(feed!!.downloadUrl!!, feed!!.downloadUrl!!) }
                }
            }

            PageHeading(stringResource(R.string.tags_label), Icons.AutoMirrored.Rounded.Label, SkRole.ICON_CONTACT)
            if (!feed?.tagsAsString.isNullOrBlank()) Text(feed!!.tagsAsString, color = ink(SkRole.TEXT_BODY), fontSize = labelSize(), modifier = Modifier.padding(bottom = 6.dp))
            SkPill(stringResource(R.string.edit_tags), opens = true, icon = Icons.Rounded.Edit, iconTint = ink(SkRole.ICON_CONTACT)) { showTagsSettingDialog = true }

            PageHeading(stringResource(R.string.comments), Icons.AutoMirrored.Rounded.Comment, SkRole.ICON_MESSAGE)
            if (!feed?.comment.isNullOrBlank()) SelectionContainer { Text(feed?.comment ?: "", color = ink(SkRole.TEXT_BODY), fontSize = labelSize(), modifier = Modifier.padding(bottom = 6.dp)) }
            SkPill(stringResource(R.string.add_comments), opens = true, icon = Icons.Rounded.Edit, iconTint = ink(SkRole.ICON_MESSAGE)) {
                editCommentText.edit { replace(0, length, (if (feed?.comment.isNullOrBlank()) "" else feed!!.comment + "\n") + fullDateTimeString(localTime) + ":\n") }
                showEditComment = true
            }

            if (feed?.isSynthetic() == false && !feed?.author.isNullOrBlank()) {
                PageHeading(stringResource(R.string.kuchusen_related), Icons.Rounded.Hub, SkRole.ICON_SHARE)
                SkPill(stringResource(R.string.kuchusen_more_by_author), opens = true, icon = Icons.Rounded.Search, iconTint = ink(SkRole.ICON_VIEW)) {
                    setFeedsSearcherAndText(query = "${feed?.author} podcasts")
                    navTo(OnlineSearch())
                }
            }
            if (feed?.isSynthetic() == false && !feed?.fundings.isNullOrEmpty()) {
                PageHeading(stringResource(R.string.kuchusen_support), Icons.Rounded.Favorite, SkRole.ICON_BLOCK)
                for (fund in feed!!.fundings) {
                    val url = fund.url.takeIf { !it.isNullOrBlank() } ?: continue
                    SkPill(fund.content?.takeIf { it.isNotBlank() } ?: url, Modifier.padding(vertical = 3.dp), opens = true, icon = Icons.AutoMirrored.Rounded.OpenInNew, iconTint = ink(SkRole.ICON_VIEW)) {
                        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        try { context.startActivity(intent) } catch (e: ActivityNotFoundException) { Loge(TAG, e,"No app found to handle this link") }
                    }
                }
            }
            if (vm.logs.isNotEmpty() && (feed?.isSynthetic() == false || !feed?.liveSearchString.isNullOrBlank())) {
                var showLogs by remember { mutableStateOf(false) }
                PageHeading(stringResource(R.string.logs), Icons.AutoMirrored.Rounded.ReceiptLong, SkRole.ICON_VIEW, Modifier.clickable { showLogs = !showLogs }) { Text(if (showLogs) "⌄" else "›", color = ink(SkRole.TEXT_HEADING), fontSize = labelSize()) }
                if (showLogs) for (log in vm.logs) {
                    Text(formatDateTimeFlex(log.completionTime) + ": " + stringResource(if (!log.isSuccessful) R.string.failed else R.string.download_successful), color = ink(if (log.isSuccessful) SkRole.TEXT_BODY else SkRole.WARNING), fontSize = noteSize())
                    if (log.reasonDetailed.isNotBlank()) Text(log.reasonDetailed, color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(start = 12.dp))
                    if (!log.isSuccessful) Text(stringResource(log.reason?.res ?: R.string.download_error_error_unknown), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(start = 12.dp, bottom = 4.dp))
                }
            }
            if (feed?.isSynthetic() == false) Cover(feed?.images?.firstOrNull()?.href, Modifier.padding(vertical = 16.dp).fillMaxWidth(0.6f).aspectRatio(1f).align(Alignment.CenterHorizontally), radius = 18.dp)
        }
    }

    DisposableEffect(screenMode, vm.enableFilter, episodeForInfo) {
        Logd(TAG) { "DisposableEffect feedScreenMode: $screenMode" }
        if (screenMode !in listOf(FeedScreenMode.Info, FeedScreenMode.List) || !vm.enableFilter || episodeForInfo != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }

    BackHandler(enabled = handleBackSubScreens.contains(TAG)) {
        Logd(TAG) { "BackHandler" }
        when {
            episodeForInfo != null -> episodeForInfo = null
            !vm.enableFilter -> vm.enableFilter = true
            vm.screenModeFlow.value != FeedScreenMode.List -> vm.screenModeFlow.update { FeedScreenMode.List }
        }
    }

    OpenDialogs()

    fun Modifier.pullDismissTarget(state: PullDismissState): Modifier =
        this.onSizeChanged { state.heightPx = it.height.toFloat() }.drawWithContent { translate(top = state.offsetPx) { this@drawWithContent.drawContent() } }

    Box(modifier = Modifier.fillMaxSize().pullDismissTarget(dismissState)) {
        Scaffold(topBar = { TopHeader() }) { innerPadding ->
            if (screenMode in listOf(FeedScreenMode.List, FeedScreenMode.History)) {
                Column(modifier = Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 9.dp).nestedScroll(nestedScrollConnection)) {
                    val player0 by theatres[0].mPlayerFlow.collectAsStateWithLifecycle()
                    val player1 by theatres[1].mPlayerFlow.collectAsStateWithLifecycle()
                    val curMedia0 by player0?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
                    val curMedia1 by player1?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
                    val scrollToOnStart = remember(shown.size, curMedia0?.id, curMedia1?.id, screenMode) {
                        when {
                            screenMode == FeedScreenMode.History || screenMode == FeedScreenMode.Info -> -1
                            curMedia0?.feedId == feedId -> shown.indexOfFirst { it.id == curMedia0?.id }
                            curMedia1?.feedId == feedId -> shown.indexOfFirst { it.id == curMedia1?.id }
                            else -> -1
                        }
                    } //                Logd(TAG) { "feed?.prefActionType: ${feed?.prefActionType}" }
                    val actionButtonName = remember(feed?.prefActionType, feed?.downloadUrl) {
                        when {
                            feed == null -> null
                            feed?.isLocal == true -> ButtonTypes.PLAY.name
                            feed?.prefActionType != null -> feed!!.prefActionType!!
                            feed?.downloadUrl == null -> null
                            else -> {
                                val client = if (feed?.type != null) typeClientMap[feed!!.type!!] else null
                                if (client != null && !client.supportDownload) ButtonTypes.STREAM.name else null
                            }
                        }
                    }
                    EpisodeLazyColumn(shown, feed = feed, layoutMode = if (feed?.useWideLayout == true) LayoutMode.WideImage.code else LayoutMode.Normal.code,
                        swipeActions = swipeActions, lazyListState = lazyListState, scrollToOnStart = scrollToOnStart,
                        refreshCB = { refresh() },
                        selectModeCB = { vm.showHeader = !it },
                        preferSingleAction = screenMode == FeedScreenMode.History,
                        actionButtonType = if (screenMode == FeedScreenMode.List && actionButtonName != null) ButtonTypes.valueOf(actionButtonName) else null,
                        actionButtonCB = { e, type ->
                            Logd(TAG) { "actionButtonCB type: $type ${e.feed?.id} ${feed?.id}" }
                            if (e.feed?.id == feed?.id) {
                                if (type in streamActions + playActions + listOf(ButtonTypes.PLAY_LOCAL)) appIOScope.launch { upsert(feed!!) { it.lastPlayed = nowInMillis() } }
                                if (type in listOf(ButtonTypes.PLAY, ButtonTypes.PLAY_LOCAL, ButtonTypes.STREAM)) appIOScope.launch { queueToVirtual(e, shown, vm.listIdentity, feed!!.episodeSortOrder, true) }
                            }
                        },
                    )
                }
            } else if (screenMode == FeedScreenMode.Statistics) FeedStatisticsContent(feedId, 0, Long.MAX_VALUE, Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 14.dp, vertical = 10.dp)) { list ->
                if (list.isNotEmpty()) SkPill(stringResource(R.string.kuchusen_as_a_list), Modifier.padding(vertical = 8.dp), opens = true, icon = Icons.AutoMirrored.Rounded.FormatListBulleted, iconTint = ink(SkRole.TAB_ICON_EPISODES)) { openAsFacet(feed?.title.orEmpty(), list) }
            } else Column(modifier = Modifier.padding(innerPadding).fillMaxSize().verticalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface)) { InfoUI() }
        }
        if (episodeForInfo != null) EpisodeScreen(episodeForInfo!!, listFlow = vm.episodesFlow)
        FilterDragLayer(head)
    }
}

private val TAG = Screens.FeedDetails.name
