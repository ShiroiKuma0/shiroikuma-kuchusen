package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.automation.AutoDownloadAlgorithm
import ac.mdiq.podcini.automation.AutoEnqueueAlgorithm
import ac.mdiq.podcini.playback.PlaybackService
import ac.mdiq.podcini.playback.PlaybackService.Companion.mediaBrowser
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.runOrAsk
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.feedsMap
import ac.mdiq.podcini.storage.database.persistOrdered
import ac.mdiq.podcini.storage.database.queuesFlow
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.shouldPreserve
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.Feed.Companion.feedQueueUpdated
import ac.mdiq.podcini.storage.model.PlayQueue
import ac.mdiq.podcini.storage.model.QueueEntry
import ac.mdiq.podcini.storage.model.VIRTUAL_QUEUE_ID
import ac.mdiq.podcini.storage.specs.EnqueueLocation
import ac.mdiq.podcini.storage.specs.EpisodeFilter
import ac.mdiq.podcini.storage.specs.EpisodeFilter.States
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.reorderWith
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.SwipeActions
import ac.mdiq.podcini.ui.compose.AssociatedFeedsGrid
import ac.mdiq.podcini.ui.compose.EpisodeLazyColumn
import ac.mdiq.podcini.ui.compose.EpisodeScreen
import ac.mdiq.podcini.ui.compose.LayoutMode
import ac.mdiq.podcini.ui.compose.confirm
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.compose.feedOperationText
import ac.mdiq.podcini.ui.compose.showSwipeActionsDialog
import ac.mdiq.podcini.ui.compose.startRandom
import ac.mdiq.podcini.ui.house.AskedNumber
import ac.mdiq.podcini.ui.house.ChoiceDialog
import ac.mdiq.podcini.ui.house.EmptyNote
import ac.mdiq.podcini.ui.house.FoldUnder
import ac.mdiq.podcini.ui.house.NumbersDialog
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.SettingRow
import ac.mdiq.podcini.ui.house.SettingSwitch
import ac.mdiq.podcini.ui.house.SettingValue
import ac.mdiq.podcini.ui.house.ShareState
import ac.mdiq.podcini.ui.house.TextsDialog
import ac.mdiq.podcini.ui.house.episodeFilters
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.lengthWords
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.house.orderGroup
import ac.mdiq.podcini.ui.house.shareState
import ac.mdiq.podcini.ui.house.shareStates
import ac.mdiq.podcini.ui.house.words
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterGroup
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.FilterShareBar
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkMenuToggle
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.ui.sk.skFold
import ac.mdiq.podcini.utils.EventFlow
import ac.mdiq.podcini.utils.FlowEvent
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logt
import android.content.ComponentName
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.session.MediaBrowser
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import io.github.xilinjia.krdb.ext.query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private val TAG = Screens.Queues.name

private const val QUEUES_LIMIT = 20

enum class QueuesScreenMode {
    Queue,
    Bin,
    Feed,
    Settings
}

/** What the open tab lists: the episodes left by the filters, how many of each state there are, and of how many. */
class QueueList(val episodes: List<Episode> = emptyList(), val counts: Map<ShareState, Int> = emptyMap(), val total: Int = 0)

/** A queue as it is called on the screen; the two the app makes itself have a name in every language. */
@Composable
fun PlayQueue.words(): String = when {
    isVirtual() -> stringResource(R.string.kuchusen_queue_virtual)
    id == 0L && name == "Default" -> stringResource(R.string.kuchusen_queue_default)
    else -> name.ifBlank { stringResource(R.string.kuchusen_no_title) }
}

class QueuesVM(id_: Long): ViewModel() {
    /** The queue the page was opened with; below 0 it shows the one that was chosen last. */
    var useId by mutableStateOf(id_)

    val queuesStateFlow: StateFlow<List<PlayQueue>> = queuesFlow.map { it.list }.distinctUntilChanged().stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = listOf())

    var queuesMode by mutableStateOf(QueuesScreenMode.entries.find { it.name == appAttribsFlow!!.value.queuesMode } ?: QueuesScreenMode.Queue)
        private set

    fun open(mode: QueuesScreenMode) {
        if (mode == queuesMode) return
        queuesMode = mode
        appIOScope.launch { upsert(appAttribsFlow!!.value) { it.queuesMode = mode.name } }
    }

    // What narrows the list. It only changes what is seen, never the queue, and is gone with the page.
    var query by mutableStateOf("")
    var chosenState by mutableStateOf<String?>(null)
    var filter by mutableStateOf(EpisodeFilter(""))
    val narrowed get() = query.isNotBlank() || chosenState != null || filter.propertySet.isNotEmpty()

    fun clear() { chosenState = null; filter = EpisodeFilter("") }

    val curQueueFlow: StateFlow<PlayQueue> = combine(snapshotFlow { useId }, appAttribsFlow!!) { use, a -> if (use >= 0) use else a.curQueueId }.distinctUntilChanged().flatMapLatest { id ->
        realm.query<PlayQueue>("id == $0", id).first().asFlow().map { change -> change.obj ?: actQueueFlow.value }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), actQueueFlow.value)

    val queueEntriesFlow: StateFlow<List<QueueEntry>> = curQueueFlow.map { it.id }.distinctUntilChanged()
        .flatMapLatest { queueId -> realm.query<QueueEntry>("queueId == $0 SORT(position ASC)", queueId).asFlow().map { it.list } }
        .distinctUntilChanged().stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList())

    /** The whole queue, in its order. */
    val episodesSortedFlow: StateFlow<List<Episode>> = queueEntriesFlow.map { entries -> entries.map { it.episodeId } }.distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList())
            else realm.query<Episode>("id IN $0", ids).asFlow().map { r -> r.list.associateBy { it.id }.let { byId -> ids.mapNotNull { byId[it] } } }
        }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList())

    /** What left the queue, the latest first. */
    private val binFlow: Flow<List<Episode>> = curQueueFlow.map { it.idsBinList.toList() }.distinctUntilChanged().flatMapLatest { bin ->
        val place = bin.withIndex().associate { it.value to it.index }
        realm.query(Episode::class, "id IN $0", bin).asFlow().map { r -> r.list.sortedByDescending { place[it.id] ?: -1 } }
    }

    private data class Narrow(val filter: EpisodeFilter, val state: String?, val query: String)

    /** The list of the open tab with its filters applied; null until it is read. */
    val shownFlow: StateFlow<QueueList?> = combine(
        snapshotFlow { queuesMode }.distinctUntilChanged().flatMapLatest { if (it == QueuesScreenMode.Bin) binFlow else episodesSortedFlow },
        snapshotFlow { Narrow(filter, chosenState, skFold(query.trim())) },
    ) { whole, n ->
        val fit = if (n.filter.propertySet.isEmpty()) whole
        else realm.query(Episode::class).query("id IN $0", whole.map { it.id }).query(n.filter.queryString()).find().map { it.id }.toSet().let { ids -> whole.filter { it.id in ids } }
        val left = fit.filter { e -> (n.state == null || "s:" + e.shareState().name == n.state) && (n.query.isEmpty() || skFold(e.title.orEmpty() + " " + e.feed?.title.orEmpty()).contains(n.query)) }
        QueueList(left, fit.groupingBy { it.shareState() }.eachCount(), whole.size)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val shownEpisodesFlow: StateFlow<List<Episode>> = shownFlow.map { it?.episodes ?: emptyList() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

/** What stands in the filter row of a queue before anything was pinned by hand. */
private val QUEUE_PINS = listOf("s:STARTED", "downloaded", EpisodeFilter.States.lower.name)

/** The orders a queue can be put in besides those of every list. */
private val QUEUE_ORDERS = setOf(EpisodeSortOrder.FEED_TITLE_DESC, EpisodeSortOrder.FEED_SCORE_DESC, EpisodeSortOrder.FEED_SCORE_COUNT_DESC, EpisodeSortOrder.RANDOM1, EpisodeSortOrder.SMART_SHUFFLE_DESC)

@ExperimentalMaterial3Api
@Composable
fun QueuesScreen(id: Long = -1L) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val context by rememberUpdatedState(LocalContext.current)
    val drawerController = LocalDrawerController.current

    val vm: QueuesVM = viewModel(key = id.toString(), factory = viewModelFactory { initializer { QueuesVM(id) } })
    val mode = vm.queuesMode

    var browserFuture: ListenableFuture<MediaBrowser>? by remember { mutableStateOf(null) }

    val swipeActions = remember(mode == QueuesScreenMode.Bin) { SwipeActions(if (mode == QueuesScreenMode.Bin) "${TAG}_Bin" else TAG) }
    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()

    val actQueue by actQueueFlow.collectAsStateWithLifecycle()
    val queues by vm.queuesStateFlow.collectAsStateWithLifecycle()
    val curQueue by vm.curQueueFlow.collectAsStateWithLifecycle()
    var curQueuePosition by remember { mutableIntStateOf(curQueue.scrollPosition) }
    val leaving by rememberUpdatedState(curQueue)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
                    browserFuture = MediaBrowser.Builder(context, sessionToken).buildAsync()
                    browserFuture?.addListener({
                        try {
                            if (browserFuture?.isCancelled != true) {
                                mediaBrowser = browserFuture?.get()
                                mediaBrowser?.subscribe("ActQueue", null)
                            }
                        } catch (e: Exception) { Loge(TAG, "Adding browserFuture listener failed or was cancelled safely") }
                    }, MoreExecutors.directExecutor())
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            mediaBrowser?.unsubscribe("ActQueue")
            mediaBrowser = null
            val queue = leaving
            val position = curQueuePosition
            appIOScope.launch {
                upsert(queue) {
                    it.scrollPosition = position
                    it.update()
                }
            }
            if (browserFuture != null) MediaBrowser.releaseFuture(browserFuture!!)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(mode, episodeForInfo) {
        if (mode != QueuesScreenMode.Queue || episodeForInfo != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }
    BackHandler(enabled = handleBackSubScreens.contains(TAG)) {
        if (episodeForInfo != null) episodeForInfo = null
        else vm.open(QueuesScreenMode.Queue)
    }

    val whole by vm.episodesSortedFlow.collectAsStateWithLifecycle()
    val shown by vm.shownFlow.collectAsStateWithLifecycle()
    val episodes = shown?.episodes ?: emptyList()
    val queueEntries by vm.queueEntriesFlow.collectAsStateWithLifecycle()

    var feedsAssociated by remember { mutableStateOf<List<Feed>>(listOf()) }
    val feedUpdated by feedQueueUpdated.collectAsStateWithLifecycle()
    LaunchedEffect(curQueue.id, feedUpdated, mode) { feedsAssociated = feedsMap.values.filter { it.queueId == curQueue.id } }
    val wanted = skFold(vm.query.trim())
    val feedsShown = remember(feedsAssociated, wanted) { if (wanted.isEmpty()) feedsAssociated else feedsAssociated.filter { skFold(it.title.orEmpty() + " " + it.author.orEmpty()).contains(wanted) } }

    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = curQueuePosition)
    val lazyListStateBin = rememberLazyListState()

    val player0 by theatres[0].mPlayerFlow.collectAsStateWithLifecycle()
    val curMedia0 by player0?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }

    var showAddQueueDialog by remember { mutableStateOf(false) }
    var showChooseQueue by remember { mutableStateOf(false) }

    // Where the list of a queue just chosen was left, until it is there to be scrolled.
    var goTo by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    LaunchedEffect(curQueue.id, shown) {
        val to = goTo ?: return@LaunchedEffect
        if (to.first != curQueue.id || episodes.isEmpty()) return@LaunchedEffect
        lazyListState.scrollToItem(to.second.coerceIn(episodes.indices))
        goTo = null
    }

    fun choose(queue: PlayQueue) {
        val left = curQueue
        val position = curQueuePosition
        appIOScope.launch {
            if (left.id != queue.id) upsert(left) { it.scrollPosition = position }
            upsert(queue) { it.update() }
            upsert(appAttribs) { it.curQueueId = queue.id }
        }
        vm.clear()
        vm.query = ""
        vm.useId = -1L
        curQueuePosition = queue.scrollPosition
        goTo = queue.id to queue.scrollPosition
    }

    /** To the episode that plays, or, on another queue, to the one that is played from. */
    fun toWhatPlays() {
        if (curQueue.id == actQueue.id) {
            vm.open(QueuesScreenMode.Queue)
            val index = episodes.indexOfFirst { it.id == curMedia0?.id }
            if (index >= 0) scope.launch { lazyListState.scrollToItem(index) }
            else Logt(TAG, context.getString(R.string.kuchusen_playing_not_here))
        } else queues.find { it.id == actQueue.id }?.let(::choose)
    }

    fun clearQueue() = confirm(context.getString(R.string.clear_queue_label), context.getString(R.string.clear_queue_confirmation_msg), R.string.clear_queue_label, cancelRes = R.string.cancel_label, onConfirm = {
        appIOScope.launch {
            val qes = curQueue.entries
            val episodeIds = qes.map { it.episodeId }
            upsert(curQueue) {
                it.idsBinList.removeAll(episodeIds)
                it.idsBinList.addAll(episodeIds)
                it.trimBin()
                it.update()
            }
            val toSetStat = whole.filter { it.playState < EpisodeState.SKIPPED.code && !shouldPreserve(it.playState) }
            if (toSetStat.isNotEmpty()) realm.write { for (e in toSetStat) findLatest(e)?.setPlayState(EpisodeState.SKIPPED, false) }
            if (curQueue.id == actQueue.id) EventFlow.postEvent(FlowEvent.QueueEvent.cleared())
            curQueue.checkAndFill()
            realm.write { for (qe in qes) findLatest(qe)?.let { delete(it) } }
        }
    })

    fun setLocked(on: Boolean) {
        appIOScope.launch {
            upsert(curQueue) {
                it.isLocked = on
                if (!on) it.autoSort = false
            }
        }
        Logt(TAG, context.getString(if (on) R.string.queue_locked else R.string.queue_unlocked))
    }

    swipeActions.ActionOptionsDialog()

    if (showAddQueueDialog) TextsDialog(stringResource(R.string.add_queue), Icons.AutoMirrored.Rounded.PlaylistAdd, listOf(stringResource(R.string.kuchusen_queue_name)), listOf(""), { showAddQueueDialog = false },
        refuse = { [name] -> if (name.isBlank() || queues.any { it.name == name.trim() }) context.getString(R.string.kuchusen_queue_name_new) else null }) { [name] ->
        val newQueue = PlayQueue()
        newQueue.id = (queues.map { it.id }.filter { it < VIRTUAL_QUEUE_ID }.maxOrNull() ?: -1) + 1
        newQueue.name = name.trim()
        upsertBlk(newQueue) {}
    }

    if (showChooseQueue) SkDialog({ showChooseQueue = false }, stringResource(R.string.kuchusen_select_queue), Icons.AutoMirrored.Rounded.PlaylistPlay, buttons = {
        if (queues.size < QUEUES_LIMIT) SkPill(stringResource(R.string.add_queue), opens = true, icon = Icons.AutoMirrored.Rounded.PlaylistAdd, iconTint = ink(SkRole.ICON_CALL)) { showChooseQueue = false; showAddQueueDialog = true }
        SkPill(stringResource(R.string.cancel_label)) { showChooseQueue = false }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (q in queues) SkPill(q.words() + "  ·  " + q.size(), Modifier.fillMaxWidth(), main = q.id == curQueue.id, fillWidth = true, icon = if (q.id == actQueue.id) Icons.Rounded.PlayCircle else Icons.AutoMirrored.Rounded.PlaylistPlay,
                iconTint = ink(if (q.id == actQueue.id) SkRole.STATE_GOOD else SkRole.EPISODE_QUEUE_ICON)) { showChooseQueue = false; choose(q) }
            Text(stringResource(R.string.kuchusen_queue_active_note), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
        }
    }

    val head = rememberFilterHead("queues", QUEUE_PINS)
    val lists = mode == QueuesScreenMode.Queue || mode == QueuesScreenMode.Bin

    @Composable
    fun QueuePill(modifier: Modifier = Modifier) = SkPill(curQueue.words(), modifier, main = true, unfolds = true, icon = if (curQueue.id == actQueue.id) Icons.Rounded.PlayCircle else Icons.AutoMirrored.Rounded.PlaylistPlay,
        iconTint = ink(if (curQueue.id == actQueue.id) SkRole.STATE_GOOD else SkRole.EPISODE_QUEUE_ICON), onLongClick = ::toWhatPlays) { showChooseQueue = true }

    @Composable
    fun Search(modifier: Modifier = Modifier) {
        val podcasts = mode == QueuesScreenMode.Feed
        SearchPill(vm.query, stringResource(if (podcasts) R.string.kuchusen_search_mine else R.string.kuchusen_search_in_queue), modifier,
            found = if (podcasts) feedsShown.size else if (lists) episodes.size else null, total = if (podcasts) feedsAssociated.size else if (lists) shown?.total else null,
            onText = { vm.query = it; if (mode == QueuesScreenMode.Settings) vm.open(QueuesScreenMode.Queue) }) { close ->
            if (lists) {
                val left = remember(episodes) { episodes.sumOf { (it.duration - it.position).coerceAtLeast(0).toLong() } }
                if (left > 0) Text(stringResource(R.string.kuchusen_left, lengthWords(left)), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
                SkMenuItem(stringResource(R.string.kuchusen_play_random), icon = Icons.Rounded.Shuffle, tint = SkRole.ICON_CALL, enabled = episodes.isNotEmpty(), onClick = { close(); startRandom(episodes, playNext = true) })
                SkMenuItem(stringResource(if (curQueue.id == actQueue.id) R.string.kuchusen_to_playing else R.string.kuchusen_to_active_queue), icon = Icons.Rounded.PlayCircle, tint = SkRole.ICON_VIEW, onClick = { close(); toWhatPlays() })
            }
            if (podcasts) {
                val name = curQueue.words()
                SkMenuItem(stringResource(R.string.kuchusen_their_episodes), icon = Icons.AutoMirrored.Rounded.FormatListBulleted, tint = SkRole.ICON_MESSAGE, opens = true, enabled = feedsShown.isNotEmpty(), onClick = {
                    close()
                    facetsCustomTag = name
                    facetsCustomQuery = realm.query(Episode::class).query("feedId IN $0", feedsShown.map { it.id })
                    navTo(Facets(modeName = QuickAccess.Custom.name))
                })
                SkMenuItem(stringResource(R.string.kuchusen_in_library), icon = Icons.AutoMirrored.Rounded.LibraryBooks, tint = SkRole.ICON_VIEW, opens = true, enabled = feedsShown.isNotEmpty(), onClick = {
                    close()
                    feedIdsToUse = feedsShown.map { it.id }
                    navTo(Library)
                })
            }
            SkMenuItem(stringResource(R.string.kuchusen_search_everywhere), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); navTo(Search) })
            if (lists) SkMenuItem(stringResource(R.string.swipeactions_label), icon = Icons.Rounded.Swipe, tint = SkRole.ICON_CONTACT, opens = true, onClick = { close(); showSwipeActionsDialog = true })
            SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
            if (queues.size < QUEUES_LIMIT) SkMenuItem(stringResource(R.string.add_queue), icon = Icons.AutoMirrored.Rounded.PlaylistAdd, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); showAddQueueDialog = true })
            SkMenuDivider()
            SkMenuToggle(stringResource(R.string.lock_queue), curQueue.isLocked, ::setLocked, icon = Icons.Rounded.Lock, tint = SkRole.ICON_BLOCK)
            SkMenuDivider()
            SkMenuItem(stringResource(R.string.clear_bin_label), icon = Icons.Rounded.CleaningServices, tint = SkRole.ICON_BLOCK, enabled = curQueue.idsBinList.isNotEmpty(), onClick = {
                close()
                appIOScope.launch {
                    upsert(curQueue) {
                        it.idsBinList.clear()
                        it.update()
                    }
                }
            })
            SkMenuItem(stringResource(R.string.clear_queue_label), icon = Icons.Rounded.Delete, tint = SkRole.ICON_DELETE, opens = true, destructive = true, enabled = queueEntries.isNotEmpty(), onClick = { close(); clearQueue() })
        }
    }

    /** Puts the queue itself in another order, once it was asked for. */
    fun askOrder(order: EpisodeSortOrder, name: String) {
        val random = order == EpisodeSortOrder.RANDOM || order == EpisodeSortOrder.RANDOM1
        val words = when {
            order == EpisodeSortOrder.DATE_DESC -> context.getString(R.string.kuchusen_newest)
            order == EpisodeSortOrder.DATE_ASC -> context.getString(R.string.kuchusen_oldest)
            random -> context.getString(order.res)
            else -> context.getString(order.res) + if (order.code % 2 == 0) " ▼" else " ▲"
        }
        fun put(o: EpisodeSortOrder) {
            val entries = queueEntries
            val rows = whole.toMutableList()
            appIOScope.launch {
                upsert(curQueue) { it.sortOrder = o }
                rows.reorderWith(o)
                persistOrdered(rows, entries)
            }
        }
        confirm(context.getString(R.string.kuchusen_reorder_title), context.getString(R.string.kuchusen_reorder_note, name, words), R.string.kuchusen_reorder, cancelRes = R.string.cancel_label,
            neutralRes = if (random) 0 else R.string.kuchusen_reorder_other_way, onNeutral = { put(EpisodeSortOrder.fromCode(order.reverseCode())) }, onConfirm = { put(order) })
    }

    @Composable
    fun Filters() {
        val states = shareStates(shown?.counts ?: emptyMap())
        FilterShareBar(states, vm.chosenState, { vm.chosenState = it }, Modifier.padding(top = 8.dp))
        val filters = episodeFilters(vm.filter, EpisodeSortOrder.DATE_DESC, states, vm.chosenState, { vm.chosenState = it }, { vm.filter = it }, {}, ordered = false)
        val first = listOf("STATE", "WITH", "WITHOUT", "DURATION")
        val groups = first.mapNotNull { k -> filters.groups.find { it.key == k } }.toMutableList()
        if (mode == QueuesScreenMode.Queue) {
            // The orders of every list, but none of them is lit unless the queue is kept in it: a queue goes by hand.
            val sorted = ink(SkRole.ICON_SHARE)
            val name = curQueue.words()
            val offered = orderGroup(if (curQueue.autoSort) curQueue.sortOrder else null, QUEUE_ORDERS) { askOrder(it, name) }
            groups += FilterGroup("QUEUE_ORDER", stringResource(R.string.kuchusen_queue_order), sorted, Icons.AutoMirrored.Rounded.Sort,
                listOf(FilterItem("order:HAND", stringResource(R.string.kuchusen_by_hand), sorted, Icons.Rounded.DragIndicator, on = !curQueue.autoSort, fixed = true) { if (curQueue.isLocked) setLocked(false) }) + offered.items)
        }
        groups += filters.groups.filter { it.key !in first }
        FilterRow(head, filters.tokens, groups, null, shown?.total ?: 0, vm::clear)
        FoldUnder(head, groups, vm::clear, if (mode == QueuesScreenMode.Queue) stringResource(R.string.kuchusen_queue_order_help) else null)
    }

    @Composable
    fun Head() = PageHead {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val room = maxWidth
            if (room >= 560.dp) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { QueuePill(Modifier.widthIn(max = room * 0.4f)); Search(Modifier.weight(1f)) }
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { QueuePill(); Search() }
        }
        HouseTabBar(listOf(
            HouseTab(QueuesScreenMode.Queue.name, stringResource(R.string.queue), Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.TAB_ICON_QUEUE, queueEntries.size),
            HouseTab(QueuesScreenMode.Bin.name, stringResource(R.string.kuchusen_bin), Icons.Rounded.History, SkRole.ICON_SHARE, curQueue.idsBinList.size),
            HouseTab(QueuesScreenMode.Feed.name, stringResource(R.string.kuchusen_podcasts), Icons.Rounded.Podcasts, SkRole.ICON_CONTACT, feedsAssociated.size),
            HouseTab(QueuesScreenMode.Settings.name, stringResource(R.string.settings_label), Icons.Rounded.Settings, SkRole.TAB_ICON_SETTINGS),
        ), mode.name, Modifier.padding(top = 8.dp)) { vm.open(QueuesScreenMode.valueOf(it)) }
        if (lists) Filters() else Spacer(Modifier.height(8.dp))
        if (lists && feedOperationText.isNotBlank()) Text(feedOperationText, color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
    }

    @Composable
    fun Settings() = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 5.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        fun set(change: (PlayQueue) -> Unit) { appIOScope.launch { upsert(curQueue) { change(it) } } }
        val ours = curQueue.id == 0L || curQueue.isVirtual()
        var asked by remember { mutableStateOf("") }
        val none = { asked = "" }
        if (!ours) SettingValue(stringResource(R.string.rename), curQueue.name, null, Icons.Rounded.Edit, SkRole.ICON_CONTACT) { asked = "name" }
        SettingSwitch(stringResource(R.string.pref_followQueue_title), stringResource(R.string.pref_followQueue_sum), Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.ICON_CALL, curQueue.playInSequence) { v -> set { it.playInSequence = v } }
        SettingSwitch(stringResource(R.string.pref_keep_in_queue), stringResource(R.string.pref_keep_in_queue_sum), Icons.Rounded.PushPin, SkRole.ICON_BLOCK, curQueue.keepInQueueAfterPlay) { v -> set { it.keepInQueueAfterPlay = v } }
        SettingValue(stringResource(R.string.bin_limit), if (curQueue.binLimit > 0) curQueue.binLimit.toString() else stringResource(R.string.kuchusen_unlimited), stringResource(R.string.kuchusen_bin_limit_note), Icons.Rounded.History, SkRole.ICON_SHARE) { asked = "bin" }
        SettingSwitch(stringResource(R.string.pref_auto_sort_queue), stringResource(R.string.pref_auto_sort_queue_sum), Icons.AutoMirrored.Rounded.Sort, SkRole.ICON_SHARE, curQueue.autoSort) { v ->
            set {
                it.autoSort = v
                if (v) it.isLocked = true
            }
        }
        val location = EnqueueLocation.fromCode(curQueue.enqueueLocation)
        if (!curQueue.autoSort) SettingValue(stringResource(R.string.pref_enqueue_location_title), stringResource(location.res), stringResource(R.string.kuchusen_enqueue_location_note), Icons.AutoMirrored.Rounded.PlaylistAdd, SkRole.ICON_MESSAGE) { asked = "location" }
        SettingSwitch(stringResource(R.string.pref_autodl_queue_empty_title), stringResource(R.string.pref_autodl_queue_empty_sum), Icons.Rounded.SmartToy, SkRole.ICON_CALL, curQueue.launchAutoEQDlWhenEmpty) { v -> set { it.launchAutoEQDlWhenEmpty = v } }
        SettingSwitch(stringResource(R.string.auto_download_items_in_queue), stringResource(R.string.auto_download_items_in_queue_sum), Icons.Rounded.Download, SkRole.EPISODE_DOWNLOAD_ICON, curQueue.autoDownloadEpisodes) { v -> set { it.autoDownloadEpisodes = v } }
        if (!ours) SettingRow(stringResource(R.string.remove_queue), stringResource(R.string.remove_queue_sum), Icons.Rounded.Delete, SkRole.ICON_DELETE, end = {
            SkPill(stringResource(R.string.remove_queue), opens = true, destructive = true) {
                confirm(title = context.getString(R.string.remove_queue) + "?", message = curQueue.name, confirmRes = R.string.confirm_label, cancelRes = R.string.cancel_label, onConfirm = {
                    val gone = curQueue
                    val were = whole
                    vm.open(QueuesScreenMode.Queue)
                    vm.useId = -1L
                    appIOScope.launch {
                        realm.write {
                            were.forEach { e -> findLatest(e)?.let { if (it.playState == EpisodeState.QUEUE.code) it.setPlayState(EpisodeState.UNPLAYED) } }
                            // Its places go with it: a later queue may be given the same number.
                            delete(query(QueueEntry::class, "queueId == $0", gone.id))
                            val qDef = queuesLive.find { q -> q.id == 0L }
                            feedsMap.values.filter { it.queueId == gone.id }.forEach { findLatest(it)?.queue = qDef }
                            findLatest(gone)?.let { delete(it) }
                        }
                        upsert(appAttribsFlow!!.value) { it.curQueueId = 0L }
                    }
                })
            }
        })
        when (asked) {
            "name" -> TextsDialog(stringResource(R.string.rename), Icons.Rounded.Edit, listOf(stringResource(R.string.kuchusen_queue_name)), listOf(curQueue.name), none,
                refuse = { [name] -> if (name.isBlank() || queues.any { it.id != curQueue.id && it.name == name.trim() }) context.getString(R.string.kuchusen_queue_name_new) else null }) { [name] -> set { it.name = name.trim() } }
            "bin" -> NumbersDialog(stringResource(R.string.bin_limit), Icons.Rounded.History, listOf(AskedNumber(stringResource(R.string.episodes_label), curQueue.binLimit)), none, stringResource(R.string.kuchusen_zero_unlimited)) { [n] -> set { it.binLimit = n } }
            "location" -> ChoiceDialog(stringResource(R.string.pref_enqueue_location_title), Icons.AutoMirrored.Rounded.PlaylistAdd, EnqueueLocation.entries.map { it to stringResource(it.res) }, location, none) { l -> set { it.enqueueLocation = l.code } }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(topBar = { Head() }) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 9.dp)) {
                when (mode) {
                    QueuesScreenMode.Feed -> if (feedsShown.isEmpty()) EmptyNote(stringResource(if (feedsAssociated.isEmpty()) R.string.kuchusen_queue_no_podcasts else R.string.kuchusen_nothing_found)) else AssociatedFeedsGrid(feedsShown)
                    QueuesScreenMode.Settings -> key(curQueue.id) { Settings() }
                    QueuesScreenMode.Bin -> if (shown != null) EpisodeLazyColumn(episodes, layoutMode = LayoutMode.FeedTitle.code, swipeActions = swipeActions, lazyListState = lazyListStateBin, preferSingleAction = true,
                        emptyText = stringResource(if (vm.narrowed) R.string.kuchusen_nothing_found else R.string.kuchusen_bin_empty))
                    QueuesScreenMode.Queue -> if (shown != null) {
                        LaunchedEffect(lazyListState) {
                            snapshotFlow { lazyListState.isScrollInProgress }.collect { isScrolling -> if (!isScrolling && !vm.narrowed) curQueuePosition = lazyListState.firstVisibleItemIndex }
                        }
                        // The active queue opens at the episode that plays — not while the cards are put in order by hand, nor while filters are on.
                        val scrollToOnStart = if (curQueue.id != actQueue.id || vm.narrowed || !curQueue.isLocked) -1 else episodes.indexOfFirst { it.id == curMedia0?.id }
                        EpisodeLazyColumn(episodes, curQueue = curQueue, layoutMode = LayoutMode.FeedTitle.code, swipeActions = swipeActions, lazyListState = lazyListState, scrollToOnStart = scrollToOnStart,
                            refreshCB = {
                                confirm(title = context.getString(R.string.refresh_associates) + "?", message = "", cancelRes = R.string.cancel_label, confirmRes = R.string.enqueue,
                                    onConfirm = {
                                        appIOScope.launch {
                                            val feeds = curQueue.normalFeeds
                                            AutoEnqueueAlgorithm().run(feeds, true)
                                            if (curQueue.launchAutoEQDlWhenEmpty && appPrefsFlow!!.value.enableAutoDl) AutoDownloadAlgorithm().run(feeds, false, noRefreshing = true)
                                        }
                                    },
                                    neutralRes = R.string.refresh_label, onNeutral = { runOrAsk(feeds = curQueue.normalFeeds) })
                            },
                            actionButtonCB = { _, type -> if (type in listOf(ButtonTypes.PLAY, ButtonTypes.PLAY_LOCAL, ButtonTypes.STREAM) && actQueue.id != curQueue.id) queuesLive.find { it.id == curQueue.id }?.let { q -> actQueueFlow.update { q } } },
                            emptyText = stringResource(if (vm.narrowed) R.string.kuchusen_nothing_found else R.string.kuchusen_queue_empty),
                            onMoved = if (curQueue.isLocked || vm.narrowed) null else { rows -> val entries = queueEntries; appIOScope.launch { persistOrdered(rows, entries) } },
                        )
                    }
                }
            }
        }
        if (episodeForInfo != null) EpisodeScreen(episodeForInfo!!, listFlow = vm.shownEpisodesFlow, allowOpenFeed = true)
        if (lists) FilterDragLayer(head)
    }
}
