package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.activity.MainActivity
import ac.mdiq.podcini.config.settings.DocumentFileExportWorker
import ac.mdiq.podcini.config.settings.ExportTypes
import ac.mdiq.podcini.config.settings.ExportWorker
import ac.mdiq.podcini.config.settings.OpmlTransporter.OpmlWriter
import ac.mdiq.podcini.shared.getEntityId
import ac.mdiq.podcini.sourcing.CatalogReceiver
import ac.mdiq.podcini.sourcing.ContentType
import ac.mdiq.podcini.sourcing.EpisodesReceiver
import ac.mdiq.podcini.sourcing.FeedReceiver
import ac.mdiq.podcini.sourcing.Receiver
import ac.mdiq.podcini.sourcing.broadcastPresence
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.checkAndScheduleUpdateTaskOnce
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.runOnce
import ac.mdiq.podcini.sourcing.feed.FeedUpdateManager.runOrAsk
import ac.mdiq.podcini.sourcing.feed.loadLocalFolder
import ac.mdiq.podcini.sourcing.sendFeed
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.deleteFeed
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.SubscriptionsPrefs
import ac.mdiq.podcini.storage.model.Volume
import ac.mdiq.podcini.storage.model.allVolumes
import ac.mdiq.podcini.storage.model.deleteVolumeTree
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.specs.FeedFilter
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.storage.utils.AddLocalFolder
import ac.mdiq.podcini.storage.utils.findRootForUri
import ac.mdiq.podcini.storage.utils.persistedTrees
import ac.mdiq.podcini.storage.utils.toSafeUri
import ac.mdiq.podcini.ui.compose.AmendSyntheticFeed
import ac.mdiq.podcini.ui.compose.CommonPopupCard
import ac.mdiq.podcini.ui.compose.CommonToast
import ac.mdiq.podcini.ui.compose.CustomTextStyles
import ac.mdiq.podcini.ui.compose.PutToQueueDialog
import ac.mdiq.podcini.ui.compose.RemoveFeedDialog
import ac.mdiq.podcini.ui.compose.SendToDevice
import ac.mdiq.podcini.ui.compose.Spinner
import ac.mdiq.podcini.ui.compose.TagSettingDialog
import ac.mdiq.podcini.ui.compose.TagType
import ac.mdiq.podcini.ui.compose.confirm
import ac.mdiq.podcini.ui.compose.feedOperationText
import ac.mdiq.podcini.ui.compose.trackAsTextField
import ac.mdiq.podcini.ui.house.ChoiceDialog
import ac.mdiq.podcini.ui.house.Counted
import ac.mdiq.podcini.ui.house.EmptyNote
import ac.mdiq.podcini.ui.house.FeedStanding
import ac.mdiq.podcini.ui.house.FoldUnder
import ac.mdiq.podcini.ui.house.LIBRARY_PINS
import ac.mdiq.podcini.ui.house.LibraryCard
import ac.mdiq.podcini.ui.house.LibraryCover
import ac.mdiq.podcini.ui.house.LibraryNarrow
import ac.mdiq.podcini.ui.house.LibrarySort
import ac.mdiq.podcini.ui.house.NO_QUEUE
import ac.mdiq.podcini.ui.house.NO_WORD
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.SelectBar
import ac.mdiq.podcini.ui.house.TextsDialog
import ac.mdiq.podcini.ui.house.VolumeCard
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.libraryFilters
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.house.sort
import ac.mdiq.podcini.ui.house.standing
import ac.mdiq.podcini.ui.house.standings
import ac.mdiq.podcini.ui.house.word
import ac.mdiq.podcini.ui.house.words
import ac.mdiq.podcini.ui.screens.prefscreens.PFNav
import ac.mdiq.podcini.ui.screens.prefscreens.pfBackStack
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.FilterShareBar
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkMenuToggle
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkTextField
import ac.mdiq.podcini.ui.sk.m3.AlertDialog
import ac.mdiq.podcini.ui.sk.m3.TextButton
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.ui.sk.skFold
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logs
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.NetworkUtils.getLocalIpAddress
import ac.mdiq.podcini.utils.fullDateTimeString
import android.annotation.SuppressLint
import android.app.Activity.RESULT_OK
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.xilinjia.krdb.ext.query
import io.github.xilinjia.krdb.query.Sort
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private const val TAG = "LibraryScreen"

var feedIdsToUse by mutableStateOf<List<Long>>(listOf())

/** What the library shows: the podcasts left by the filters, how many of each standing there are, of how many, and the new episodes of each. */
class LibraryList(val feeds: List<Feed> = emptyList(), val counts: Map<FeedStanding, Int> = emptyMap(), val total: Int = 0, val fresh: Map<Long, Int> = emptyMap())

class LibraryVM : ViewModel() {
    private val subPrefs_ = realm.query(SubscriptionsPrefs::class).query("id == 0").first().find() ?: SubscriptionsPrefs()
    val prefsFlow: StateFlow<SubscriptionsPrefs> = realm.query(SubscriptionsPrefs::class).query("id == 0").first().asFlow().map { it.obj ?: subPrefs_ }
        .distinctUntilChanged().stateIn(scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = subPrefs_ )

    var showAllFeeds by mutableStateOf(feedIdsToUse.isNotEmpty())
    /** The page shows podcasts another page handed over, not the library's own. */
    var isViewGarden by mutableStateOf(feedIdsToUse.isNotEmpty())

    var curVolume by mutableStateOf<Volume?>(null)

    val subVolumesFlow = snapshotFlow { curVolume?.id }.combine(prefsFlow) { volumeId, prefs -> volumeId to prefs.showArchived }.distinctUntilChanged().flatMapLatest { [volumeId, showArchived] ->
        val archive = if (volumeId == null && !showArchived) "AND id >= -1" else ""
        realm.query(Volume::class).query("parentId == ${volumeId ?: -1L} $archive").sort("name").asFlow().map { it.list }
    }.distinctUntilChanged().stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5_000), initialValue = emptyList())

    // ---- the filters

    /** What is gone when the page is left; the rest is kept with the page's settings. */
    var narrow by mutableStateOf(LibraryNarrow())
    private var gardenFilter by mutableStateOf("")

    fun filterOf(prefs: SubscriptionsPrefs) = FeedFilter(if (isViewGarden) gardenFilter else prefs.feedsFilter)

    fun putFilter(ids: Set<String>) {
        val text = ids.filter { it.isNotBlank() }.joinToString(",")
        if (isViewGarden) gardenFilter = text
        else appIOScope.launch { upsert(prefsFlow.value) { it.feedsFilter = text } }
    }

    /** Everything that narrows or sorts the library, off; the words in the search field stay. */
    fun clear() {
        narrow = LibraryNarrow(query = narrow.query)
        if (isViewGarden) gardenFilter = ""
        appIOScope.launch {
            upsert(prefsFlow.value) {
                if (!isViewGarden) it.feedsFilter = ""
                it.putSort(LibrarySort.TITLE, true)
            }
        }
    }

    // ---- the order

    private fun SubscriptionsPrefs.putSort(sort: LibrarySort, up: Boolean) {
        sortIndex = sort.index.code
        when (sort.index) {
            FeedSortIndex.Feed -> { propertySortIndex = sort.sub; propertyAscending = up }
            FeedSortIndex.Date -> { dateSortIndex = sort.sub; dateAscending = up }
            FeedSortIndex.Time -> { timeSortIndex = sort.sub; timeAscending = up }
            FeedSortIndex.Count -> {
                countAscending = up
                // Upstream begins with counting only what is both downloaded and commented; here all of it counts until something is chosen.
                if (downlaodedSortIndex == 0 && commentedSortIndex == 0 && playStateCodeSet.isEmpty() && ratingCodeSet.isEmpty()) { downlaodedSortIndex = -1; commentedSortIndex = -1 }
            }
        }
        sortProperty = sort.property
        sortDirCode = if (up) 0 else 1
    }

    /** Sorts by [sort]; by the one it is sorted by already, the other way round. */
    fun sortBy(sort: LibrarySort) {
        appIOScope.launch { upsert(prefsFlow.value) { it.putSort(sort, if (it.sort == sort) it.sortDirCode != 0 else sort.rising) } }
    }

    fun toTitles() { appIOScope.launch { upsert(prefsFlow.value) { it.putSort(LibrarySort.TITLE, true) } } }

    fun count(c: Counted) {
        appIOScope.launch {
            upsert(prefsFlow.value) {
                it.playStateCodeSet.clear(); it.playStateCodeSet.addAll(c.states)
                it.ratingCodeSet.clear(); it.ratingCodeSet.addAll(c.ratings)
                it.downlaodedSortIndex = c.downloaded
                it.commentedSortIndex = c.commented
            }
        }
    }

    private data class Place(val ids: List<Long>, val volume: Long?, val everywhere: Boolean, val searched: Boolean, val archived: Boolean, val property: String, val dir: Int)

    /** All podcasts of the place that is open, in their order. At the top a search looks into every volume. */
    private val wholeFlow: StateFlow<List<Feed>?> = combine(snapshotFlow { Triple(feedIdsToUse, curVolume?.id, showAllFeeds to narrow.query.isNotBlank()) }, prefsFlow) { p, prefs ->
        Place(p.first, p.second, p.third.first, p.third.second && p.second == null, prefs.showArchived, prefs.sort.property, prefs.sortDirCode)
    }.distinctUntilChanged().flatMapLatest { p ->
        val all = realm.query(Feed::class)
        val here = when {
            p.ids.isNotEmpty() -> all.query("id IN $0", p.ids)
            p.everywhere -> all
            p.searched -> if (p.archived) all else all.query("volumeId >= -1")
            else -> all.query("volumeId == ${p.volume ?: -1L}")
        }
        val dir = if (p.dir == 0) Sort.ASCENDING else Sort.DESCENDING
        (if (p.property == "eigenTitle") here.sort("eigenTitle", dir) else here.sort(p.property to dir, "eigenTitle" to Sort.ASCENDING)).asFlow().map { it.list }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val freshFlow: Flow<Map<Long, Int>> = realm.query(Episode::class).query("playState == ${EpisodeState.NEW.code}").asFlow().map { r -> r.list.mapNotNull { it.feedId }.groupingBy { it }.eachCount() }.distinctUntilChanged()

    /** The podcasts of the page with its filters applied; null until they are read. */
    val shownFlow: StateFlow<LibraryList?> = combine(wholeFlow.filterNotNull(), freshFlow, snapshotFlow { narrow }, combine(prefsFlow, snapshotFlow { gardenFilter to isViewGarden }) { prefs, _ -> filterOf(prefs).properties.toSet() }.distinctUntilChanged()) { whole, fresh, n, properties ->
        val fit = if (properties.isEmpty()) whole
        else realm.query(Feed::class).query(FeedFilter(*properties.toTypedArray()).queryString()).find().map { it.id }.toSet().let { ids -> whole.filter { it.id in ids } }
        fun any(chosen: Set<String>, has: Collection<String>) = chosen.isEmpty() || has.any { it in chosen } || (NO_WORD in chosen && has.isEmpty())
        val chosen = fit.filter { f -> any(n.tags, f.tags) && any(n.languages, f.langSet) && (n.queues.isEmpty() || f.queueId in n.queues || (NO_QUEUE in n.queues && f.queueId < 0)) }
        val wanted = skFold(n.query.trim())
        val left = chosen.filter { f -> (n.state == null || "s:" + f.standing(fresh).name == n.state) && (wanted.isEmpty() || skFold(f.title.orEmpty() + " " + f.author.orEmpty()).contains(wanted)) }
        LibraryList(left, chosen.groupingBy { it.standing(fresh) }.eachCount(), whole.size, fresh)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            snapshotFlow { feedIdsToUse }.distinctUntilChanged().collect {
                showAllFeeds = it.isNotEmpty()
                isViewGarden = it.isNotEmpty()
            }
        }
        // What the database cannot sort by is measured first: when the page opens, when podcasts come or go, and after a refresh.
        viewModelScope.launch(Dispatchers.IO) {
            combine(wholeFlow.filterNotNull().map { l -> l.map { it.id }.toSet() }.distinctUntilChanged(), prefsFlow.map { p -> Measure(p.sort, p.playStateCodeSet.toSet(), p.ratingCodeSet.toSet(), p.downlaodedSortIndex, p.commentedSortIndex) }.distinctUntilChanged(),
                snapshotFlow { feedOperationText.isBlank() }) { ids, m, quiet -> if (quiet && m.sort.measured) ids to m else null }.distinctUntilChanged().collectLatest { it?.let { [ids, m] -> measure(ids, m) } }
        }
    }

    private data class Measure(val sort: LibrarySort, val states: Set<String>, val ratings: Set<String>, val downloaded: Int, val commented: Int)

    private suspend fun measure(ids: Set<Long>, m: Measure) {
        fun anyOf(field: String, codes: Set<String>) = if (codes.isEmpty()) null else codes.joinToString(" OR ", "(", ")") { "$field == $it" }
        val states = anyOf("playState", m.states)
        val counted = listOfNotNull(states, anyOf("rating", m.ratings), when (m.downloaded) { 0 -> "fileUrl != nil"; 1 -> "fileUrl == nil"; else -> null }, when (m.commented) { 0 -> "comment != ''"; 1 -> "comment == ''"; else -> null })
        realm.write {
            for (f in query(Feed::class, "id IN $0", ids.toList()).find()) {
                fun first(sort: String, and: String? = null) = query(Episode::class, "feedId == $0" + (if (and != null) " AND $and" else "") + " SORT($sort)", f.id).first().find()
                val v: Long = when (m.sort) {
                    LibrarySort.PUBLISHED -> first("pubDate DESC", states)?.pubDate ?: 0L
                    LibrarySort.PLAYED -> first("lastPlayedTime DESC")?.lastPlayedTime ?: 0L
                    LibrarySort.DOWNLOADED -> first("downloadTime DESC")?.downloadTime ?: 0L
                    LibrarySort.EPISODE_COMMENTED -> first("commentTime DESC")?.commentTime ?: 0L
                    LibrarySort.EPISODE_RATED -> first("ratingTime DESC")?.ratingTime ?: 0L
                    // An episode whose length is not known is not the shortest one.
                    LibrarySort.SHORTEST -> first("duration ASC", "duration > 0")?.duration?.toLong() ?: 0L
                    LibrarySort.LONGEST -> first("duration DESC")?.duration?.toLong() ?: 0L
                    LibrarySort.AVERAGE -> if (f.episodesCount > 0) f.totleDuration / f.episodesCount else 0L
                    LibrarySort.COUNT -> query(Episode::class, (listOf("feedId == $0") + counted).joinToString(" AND "), f.id).count().find()
                    else -> continue
                }
                if (f.sortValue != v) f.sortValue = v
            }
        }
    }

    override fun onCleared() {
        Logd(TAG) { "VM onCleared" }
        curVolume = null
        feedIdsToUse = listOf()
    }
}

@ExperimentalMaterial3Api
@Composable
fun LibraryScreen() {
    val scope = rememberCoroutineScope()
    val context by rememberUpdatedState(LocalContext.current)
    val drawerController = LocalDrawerController.current

//    val vm: LibraryVM = viewModel()

//    val scopedOwner = remember(feedIdsToUse) { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore(); } }
//    DisposableEffect(scopedOwner) { onDispose { scopedOwner.viewModelStore.clear() } }
//    val vm: LibraryVM = viewModel(viewModelStoreOwner = scopedOwner, factory = viewModelFactory { initializer { LibraryVM() } })

    val vm: LibraryVM = viewModel(key = feedIdsToUse.hashCode().toString(), factory = viewModelFactory { initializer { LibraryVM() } })

    val connectLocalFolderLauncher: ActivityResultLauncher<Uri?> = rememberLauncherForActivityResult(contract = AddLocalFolder()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        persistedTrees.add(uri)
        getAppContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    var showNewSynthetic by remember { mutableStateOf(false) }
    var showNewVolume by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }

    var showReceiverDialog by remember { mutableStateOf(false) }
//    var showSendCatalogDialog by remember { mutableStateOf(false) }
    var showToDeviceDialog by remember { mutableStateOf(false) }
    var showRemoveFeedDialog by remember { mutableStateOf(false) }
    var showChooseRatingDialog by remember { mutableStateOf(false) }
    var showAssociateDialog by remember { mutableStateOf(false) }
    var showToVolumeDialog by remember { mutableStateOf(false) }
    var showTagsSettingDialog by remember { mutableStateOf(false) }

    var episodesToQueue by remember { mutableStateOf<List<Episode>>(listOf()) }
    if (episodesToQueue.isNotEmpty()) PutToQueueDialog(episodesToQueue.toList()) { episodesToQueue = listOf() }
    var volumeToOperate by remember { mutableStateOf<Volume?>(null) }
    var showEditVolume by remember { mutableStateOf(false) }

    var isFeedsOptionsExpanded by remember { mutableStateOf(false) }
    fun exitSelectMode() {
        isFeedsOptionsExpanded = false
        selectMode = false
    }

    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    val feedsSelected = remember { mutableStateListOf<Feed>() }
    val feedsOptionsMap = remember { linkedMapOf<String, @Composable ()->Unit>(
        "AddToQueue" to { SkMenuItem(stringResource(R.string.add_to_queue) + " (max 200)", icon = Icons.AutoMirrored.Rounded.PlaylistAdd, tint = SkRole.ICON_MESSAGE, opens = true, onClick = {
            exitSelectMode()
            episodesToQueue = realm.query(Episode::class).query("feedId IN $0", feedsSelected.map { it.id }).limit(200).find()
        }) },
        "SetRating" to { SkMenuItem(stringResource(R.string.set_feed_rating), icon = Icons.Rounded.Star, tint = SkRole.ICON_VIEW, opens = true, onClick = {
            exitSelectMode()
            showChooseRatingDialog = true
        }) },
        "AssociatedQueue" to { SkMenuItem(stringResource(R.string.set_associated_queue), icon = Icons.AutoMirrored.Rounded.PlaylistPlay, tint = SkRole.ICON_MESSAGE, opens = true, onClick = {
            showAssociateDialog = true
            exitSelectMode()
        }) },
        "ParentVolume" to { SkMenuItem(stringResource(R.string.set_parent_volume), icon = Icons.Rounded.LibraryBooks, tint = SkRole.ICON_CONTACT, opens = true, onClick = {
            showToVolumeDialog = true
            exitSelectMode()
        }) },
        "FullSettings" to { SkMenuItem(stringResource(R.string.full_feed_settings), icon = Icons.Rounded.Settings, tint = SkRole.ICON_VIEW, opens = true, onClick = {
            feedsToSet = feedsSelected
            navTo(FeedsSettings)
            exitSelectMode()
        }) },
        "SendToDevice" to { SkMenuItem(stringResource(R.string.transfer_to_device), icon = Icons.Rounded.DevicesOther, tint = SkRole.ICON_SHARE, opens = true, onClick = {
            showToDeviceDialog = true
            exitSelectMode()
        }) },
        "RemoveFeeds" to { SkMenuItem(stringResource(R.string.remove_feed), icon = Icons.Rounded.Delete, tint = SkRole.ICON_DELETE, opens = true, destructive = true, onClick = {
            showRemoveFeedDialog = true
            exitSelectMode()
        }) },
        "OPMLExport" to { SkMenuItem(stringResource(R.string.opml_export_label), icon = Icons.Rounded.Upload, tint = SkRole.ICON_SHARE, opens = true, onClick = {
            exitSelectMode()
            val exportType = ExportTypes.OPML_SELECTED
            fun getExportFileName(outputNameTemplate: String): String {
                val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
                val dateString = today.format(LocalDate.Format { year(); char('-'); monthNumber(); char('-'); day() })
                return outputNameTemplate.replace("%s", dateString)
            }
            val title = getExportFileName(exportType.outputNameTemplate)
            val intentPickAction = Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(exportType.contentType)
                .putExtra(Intent.EXTRA_TITLE, title)
            try {
                val actMain: MainActivity? = generateSequence(context) { if (it is ContextWrapper) it.baseContext else null }.filterIsInstance<MainActivity>().firstOrNull()
                actMain?.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
                    if (result.resultCode != RESULT_OK || result.data == null) return@registerForActivityResult
                    val uri = result.data!!.data
                    appIOScope.launch {
                        try {
                            Logd(TAG) { "selectedFeeds: ${feedsSelected.size}" }
                            if (uri == null) ExportWorker(OpmlWriter()).exportFile(feedsSelected)
                            else DocumentFileExportWorker(OpmlWriter(), uri).exportFile(feedsSelected)
                        } catch (e: Exception) { Loge(TAG, e, "exportOPML error") }
                    }
                }?.launch(intentPickAction)
                return@SkMenuItem
            } catch (e: ActivityNotFoundException) { Loge(TAG, "No activity found. Should never happen...") }
        }) }
    ) }

    val subPrefs by vm.prefsFlow.collectAsStateWithLifecycle()
    val shown by vm.shownFlow.collectAsStateWithLifecycle()
    val feedList = shown?.feeds ?: emptyList()
    val fresh = shown?.fresh ?: emptyMap()
    val volumes by vm.subVolumesFlow.collectAsStateWithLifecycle()
    val queues = queuesLive
    DisposableEffect(vm.curVolume) {
        if (vm.curVolume != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }

    fun upOneVolume() { vm.curVolume = realm.query(Volume::class).query("id == ${vm.curVolume?.parentId ?: -1L}").first().find() }
    BackHandler(enabled = handleBackSubScreens.contains(TAG)) { upOneVolume() }

    val addLocalFolderLauncher = rememberLauncherForActivityResult(AddLocalFolder()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        getAppContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        persistedTrees.add(uri)
        appIOScope.launch { loadLocalFolder(uri, volumeId = vm.curVolume?.id ?: -1L) }
    }

    val head = rememberFilterHead("library", LIBRARY_PINS)

    fun fullRefresh() {
        val volume = vm.curVolume
        if (volume != null && volume.isLocal) appIOScope.launch {
            var uri = volume.uriString.toSafeUri()
            val rootUri =  findRootForUri(uri)
            if (rootUri != null && uri != rootUri) {
                uri = rootUri; Logt(TAG, "Loading from the root directory: $rootUri")
            }
            loadLocalFolder(uri, volume.allFeeds.filter { it.isLocal })
        } else confirm(title = context.getString(R.string.full_refresh_label), message = context.getString(R.string.full_refresh_Confirm_message), confirmRes = R.string.yes, cancelRes = R.string.no, onConfirm = {
            if (volume == null) runOrAsk(fullUpdate = true, removeUnlisted = true)
            else runOrAsk(volume.allFeeds, fullUpdate = true, doItWanyway = volume.isNormal, removeUnlisted = true)
        })
    }

    /** The fork's own page of settings, straight from here. */
    fun openUiPage() {
        pfBackStack.clear()
        pfBackStack.add(PFNav.Portal)
        pfBackStack.add(PFNav.KuchusenUI)
        navTo(Settings, PopMode.Clear)
    }

    @Composable
    fun Search(modifier: Modifier = Modifier) = SearchPill(vm.narrow.query, stringResource(R.string.kuchusen_search_mine), modifier, found = feedList.size, total = shown?.total, onText = { vm.narrow = vm.narrow.copy(query = it) }, onMenuHold = ::openUiPage) { close ->
        SkMenuItem(stringResource(R.string.kuchusen_their_episodes), icon = Icons.AutoMirrored.Rounded.FormatListBulleted, tint = SkRole.ICON_MESSAGE, opens = true, enabled = feedList.isNotEmpty(), onClick = {
            close()
            facetsCustomTag = getAppContext().getString(R.string.kuchusen_podcasts)
            facetsCustomQuery = realm.query(Episode::class).query("feedId IN $0", feedList.map { it.id })
            navTo(Facets(modeName = QuickAccess.Custom.name))
        })
        SkMenuItem(stringResource(R.string.kuchusen_search_everywhere), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); navTo(Search) })
        SkMenuItem(stringResource(R.string.full_refresh_label), icon = Icons.Rounded.Sync, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); fullRefresh() })
        SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
        SkMenuItem(stringResource(R.string.kuchusen_ui_label), icon = Icons.Rounded.Settings, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); openUiPage() })
        if (!vm.isViewGarden) {
            SkMenuDivider()
            SkMenuItem(stringResource(R.string.kuchusen_add_podcast), icon = Icons.Rounded.Add, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); navTo(OnlineSearch()) })
            SkMenuItem(stringResource(R.string.top_podcasts), icon = Icons.Rounded.TrendingUp, tint = SkRole.ICON_SHARE, opens = true, onClick = { close(); navTo(TopChart) })
            SkMenuItem(stringResource(R.string.add_local_feed), icon = Icons.Rounded.CreateNewFolder, tint = SkRole.ICON_CALL, opens = true, onClick = {
                close()
                try { addLocalFolderLauncher.launch(null) } catch (e: ActivityNotFoundException) { Logs(TAG, e, context.getString(R.string.unable_to_start_system_file_manager)) }
            })
            SkMenuItem(stringResource(R.string.new_synthetic_feed), icon = Icons.Rounded.AutoAwesome, tint = SkRole.ICON_CALL, opens = true, onClick = { close(); showNewSynthetic = true })
            SkMenuItem(stringResource(R.string.receive_contents), icon = Icons.Rounded.DevicesOther, tint = SkRole.ICON_SHARE, opens = true, onClick = { close(); showReceiverDialog = true })
            SkMenuItem(stringResource(R.string.new_volume_label), icon = Icons.Rounded.LibraryAdd, tint = SkRole.ICON_CONTACT, opens = true, onClick = { close(); showNewVolume = true })
            if (vm.curVolume != null) SkMenuItem(stringResource(R.string.volume_operations), icon = Icons.Rounded.LibraryBooks, tint = SkRole.ICON_CONTACT, opens = true, onClick = {
                close()
                feedsSelected.clear()
                feedsSelected.addAll(vm.curVolume!!.allFeeds)
                volumeToOperate = vm.curVolume
            })
            SkMenuDivider()
            SkMenuToggle(stringResource(R.string.show_all_feeds), vm.showAllFeeds, { vm.curVolume = null; vm.showAllFeeds = it }, icon = Icons.Rounded.Apps, tint = SkRole.ICON_VIEW)
            SkMenuToggle(stringResource(R.string.show_archived), subPrefs.showArchived, { on -> appIOScope.launch { upsert(subPrefs) { it.showArchived = on } } }, icon = Icons.Rounded.Inventory2, tint = SkRole.STATE_OTHER)
        }
    }

    @Composable
    fun Head() = PageHead {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Search(Modifier.weight(1f))
            val covers = subPrefs.prefFeedGridLayout
            RoundButton(if (covers) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.Rounded.GridView, stringResource(if (covers) R.string.kuchusen_as_list else R.string.kuchusen_as_covers), size = 48.dp) {
                appIOScope.launch { upsert(subPrefs) { it.prefFeedGridLayout = !it.prefFeedGridLayout } }
            }
        }
        vm.curVolume?.let { v -> SkPill(v.name, Modifier.padding(top = 8.dp), main = true, icon = Icons.AutoMirrored.Rounded.ArrowBack, iconTint = ink(SkRole.ICON_VIEW), onClick = ::upOneVolume) }
        val states = standings(shown?.counts ?: emptyMap())
        FilterShareBar(states, vm.narrow.state, { vm.narrow = vm.narrow.copy(state = it) }, Modifier.padding(top = 8.dp))
        val filters = libraryFilters(
            vm.filterOf(subPrefs), vm.narrow, states, subPrefs.sort, subPrefs.sortDirCode == 0, Counted(subPrefs.playStateCodeSet.toSet(), subPrefs.ratingCodeSet.toSet(), subPrefs.downlaodedSortIndex, subPrefs.commentedSortIndex),
            appAttribs.feedTagSet.sorted(), appAttribs.langSet.filter { it.isNotBlank() }.sorted(), queues.map { it.id to it.words() }, vm::putFilter, { vm.narrow = it }, vm::sortBy, vm::toTitles, vm::count,
        )
        FilterRow(head, filters.tokens, filters.groups, null, shown?.total ?: 0, vm::clear)
        FoldUnder(head, filters.groups, vm::clear)
        if (feedOperationText.isNotBlank()) Text(feedOperationText, color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(bottom = 4.dp))
    }

    @Composable
    fun OpenDialogs() {
        @Composable
        fun ReceiveContentDialog() {
            val tcpPort = remember(appAttribs.transceivePort) { TextFieldState(appAttribs.transceivePort.toString()) }
            val udpPort = remember(appAttribs.udpPort) { TextFieldState(appAttribs.udpPort.toString()) }
            val ip = remember { getLocalIpAddress() }
            var contentType by remember { mutableStateOf(ContentType.Feed) }
            var receiver by remember { mutableStateOf<Receiver?>(null) }
            var receiveJob by remember { mutableStateOf<Job?>(null) }
            var broadcastJob by remember { mutableStateOf<Job?>(null) }

            fun onDismiss() {
                broadcastJob?.cancel()
                broadcastJob = null
                receiver?.stop()
                receiveJob?.cancel()
                showReceiverDialog = false
            }
            AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = {  },
                title = { Text(stringResource(R.string.receive_contents), style = CustomTextStyles.titleCustom) },
                text = {
                    Column {
                        Text(appAttribs.name + " at: " + (ip ?: "address unknown"))
                        if (receiveJob == null) {
                            Text(stringResource(R.string.ports_sum), style = MaterialTheme.typography.labelSmall)
                            Row(modifier = Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                TextField(state = udpPort, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text(stringResource(R.string.broadcast_port)) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField().weight(1f))
                                TextField(state = tcpPort, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text(stringResource(R.string.port_label)) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField().weight(1f))
                            }
                        } else Text(stringResource(R.string.kuchusen_receiving_at, tcpPort.text.toString()))
                        if (receiveJob == null) Row {
                            Text(stringResource(R.string.content_type), modifier = Modifier.padding(end = 5.dp))
                            Spinner(ContentType.entries.map { it.name }, ContentType.Feed.name) { index -> contentType = ContentType.entries.toTypedArray()[index] }
                        } else Text(stringResource(R.string.kuchusen_receiving, contentType.name))
                    }
                    CommonToast(onDismiss = { })
                },
                confirmButton = {
                    TextButton(enabled = receiveJob == null && !ip.isNullOrBlank(), onClick = {
                        val tp = tcpPort.text.toString().toIntOrNull()
                        val up = udpPort.text.toString().toIntOrNull()
                        if (tp == null || up == null) return@TextButton
                        if (Build.VERSION.SDK_INT >= 37) {
                            val granted = ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                Logt(TAG, "ACCESS_LOCAL_NETWORK permission is required.")
                                return@TextButton
                            }
                        }
                        broadcastJob = scope.launch { broadcastPresence(up, tp) }
                        appIOScope.launch {
                            upsert(appAttribs) {
                                if (up != it.udpPort) it.udpPort = up
                                if (tp != it.transceivePort) it.transceivePort = tp
                            }
                        }
                        receiver = when (contentType) {
                            ContentType.Feed -> FeedReceiver(tp, vm.curVolume?.id ?: -1L)
                            ContentType.Catalog -> CatalogReceiver(tp) { onDismiss() }
                            ContentType.Episodes -> EpisodesReceiver(tp) { onDismiss() }
                        }
                        receiveJob = scope.launch(Dispatchers.IO) { receiver!!.start() }
                    }) { Text(stringResource(R.string.start)) }
                },
                dismissButton = { TextButton(onClick = { onDismiss() }) { Text(stringResource(R.string.stop)) } }
            )
        }

        if (showReceiverDialog) ReceiveContentDialog()
//        if (showSendCatalogDialog) SendToDevice(onDismiss = { showSendCatalogDialog = false}) { host, port -> sendCatalog(host, port) { showSendCatalogDialog =  false } }
        if (showNewSynthetic) CommonPopupCard(onDismiss = { showNewSynthetic = false }) { AmendSyntheticFeed(volume = vm.curVolume, onDismiss = { showNewSynthetic = false }) {} }
        if (showNewVolume) TextsDialog(stringResource(R.string.new_volume_label), Icons.Rounded.LibraryAdd, listOf(stringResource(R.string.new_name)), listOf(""), { showNewVolume = false },
            refuse = { [name] -> if (name.isBlank()) context.getString(R.string.kuchusen_name_needed) else null }) { [name] ->
            val v = Volume()
            v.id = getEntityId()
            val parent = vm.curVolume?.id ?: -1L
            appIOScope.launch {
                upsert(v) {
                    it.name = name.trim()
                    it.parentId = parent
                }
            }
        }

        @SuppressLint("LocalContextResourcesRead")
        fun saveSelectedFeeds(cbBlock: (Feed)->Unit) {
            appIOScope.launch { realm.write { for (f_ in feedsSelected) findLatest(f_)?.let { cbBlock(it) } } }
            val numItems = feedsSelected.size
            Logt(TAG, context.resources.getQuantityString(R.plurals.updated_feeds_batch_label, numItems, numItems))
        }

        @Composable
        fun ChooseRatingDialog(selected: List<Feed>, onDismiss: () -> Unit) {
            CommonPopupCard(onDismiss = onDismiss) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (rating in Rating.entries.reversed()) SkMenuItem(stringResource(rating.word()), icon = ImageVector.vectorResource(id = rating.res), tint = SkRole.PODCAST_RATE_ICON, onClick = {
                        appIOScope.launch { realm.write { for (f_ in selected) findLatest(f_)?.let { it.rating = rating.code } } }; onDismiss()
                    })
                }
            }
        }

        @Composable
        fun VolumeOptionsMenu(onDismiss: ()->Unit) {
            CommonPopupCard(onDismiss = onDismiss) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(id = R.string.volume_operations), style = MaterialTheme.typography.titleLarge)
                    feedsOptionsMap.entries.forEachIndexed { _, entry -> if (entry.key != "ParentVolume") entry.value() }
                    HorizontalDivider(modifier = Modifier.fillMaxWidth().padding(top = 5.dp))
                    SkMenuItem(stringResource(R.string.edit_volume), icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true, onClick = { showEditVolume = true })
                    if (volumeToOperate != null && volumeToOperate!!.id >= 0L) SkMenuItem(stringResource(R.string.remove_volume), icon = Icons.Rounded.Delete, tint = SkRole.ICON_DELETE, opens = true, destructive = true, onClick = {
                        confirm(title = context.getString(R.string.remove_volume) + "?", message = context.getString(R.string.remove_volume_msg) + "\n" + volumeToOperate?.name, confirmRes = R.string.confirm_label, cancelRes = R.string.cancel_label,
                            onConfirm = {
                                Logd(TAG) { "removing volume: ${volumeToOperate?.name}" }
                                appIOScope.launch {
                                    feedOperationText = "Processing"
                                    deleteVolumeTree(volumeToOperate!!)
                                    feedOperationText = ""
                                    onDismiss()
                                }
                            })
                    })
                    if (volumeToOperate?.isLocal == true) SkMenuItem(stringResource(R.string.reconnect_local_folder), icon = Icons.Rounded.Sync, tint = SkRole.ICON_CALL, opens = true, onClick = {
                        confirm(title = context.getString(R.string.reconnect_local_folder) + "?", message = volumeToOperate?.name + "\n" + context.getString(R.string.reconnect_local_folder_warning), confirmRes = R.string.confirm_label, cancelRes = R.string.cancel_label,
                            onConfirm = { try { connectLocalFolderLauncher.launch(null) } catch (e: ActivityNotFoundException) { Logs(TAG, e, "No activity found. Should never happen...") } })
                    })
                }
            }
        }
        if (volumeToOperate != null) VolumeOptionsMenu { volumeToOperate = null }

        if (showToDeviceDialog) SendToDevice(onDismiss = { showToDeviceDialog = false }) { host, port, remove, note ->
            appIOScope.launch {
                var i = 0
                val num = feedsSelected.size
                for (feed in feedsSelected) {
                    if (feed.isSynthetic()) {
                        Logt(TAG, "Synthetic feed can not be transferred, ignored.")
                        continue
                    }
                    sendFeed(host, port, feed.id) {
                        if (remove) appIOScope.launch { deleteFeed(feed.id) }
                        else if (note.isNotBlank()) {
                            appIOScope.launch {
                                upsert(feed) {
                                    if (it.comment.isNotBlank()) it.comment += "\n"
                                    it.comment += fullDateTimeString() + "\n$note"
                                }
                            }
                        }
                    }
                    Logt(TAG, "feeds transferred ${++i} / $num, waiting 5 seconds to do next")
                    delay(10000.milliseconds)
                }
                showToDeviceDialog = false
            }
        }

        if (showRemoveFeedDialog) RemoveFeedDialog(feedsSelected, onDismiss = {showRemoveFeedDialog = false}) {}

        if (showChooseRatingDialog) ChooseRatingDialog(feedsSelected) { showChooseRatingDialog = false }
        if (showAssociateDialog) ChoiceDialog(stringResource(R.string.set_associated_queue), Icons.AutoMirrored.Rounded.PlaylistPlay, listOf(NO_QUEUE to stringResource(R.string.kuchusen_none)) + queues.map { it.id to it.words() }, null, { showAssociateDialog = false }, stringResource(R.string.kuchusen_no_queue_note)) { id ->
            val q = queuesLive.find { it.id == id }
            saveSelectedFeeds {
                it.queue = q
                if (q == null) {
                    it.autoDownload = false
                    it.autoEnqueue = false
                }
            }
        }
        if (showToVolumeDialog) ChoiceDialog(stringResource(R.string.set_parent_volume), Icons.Rounded.LibraryBooks, listOf(-1L to stringResource(R.string.kuchusen_none)) + allVolumes.filter { !it.isLocal }.sortedBy { it.name }.map { it.id to it.name }, null, { showToVolumeDialog = false }) { id -> saveSelectedFeeds { it.volumeId = id } }
        if (showTagsSettingDialog) TagSettingDialog(TagType.Feed, setOf(), multiples = true, { showTagsSettingDialog = false } ) { tags ->
            appIOScope.launch { realm.write { for (f_ in feedsSelected) findLatest(f_)?.tags?.addAll(tags) } }
        }
        /** A volume can go into any other, only not into itself or one of its own. */
        @Composable
        fun EditVolume(volume: Volume, onDismiss: () -> Unit) {
            var name by remember { mutableStateOf(volume.name) }
            var parent by remember { mutableStateOf(volume.parentId) }
            fun inside(v: Volume): Boolean {
                var up: Volume? = v
                repeat(32) {
                    if (up == null) return false
                    if (up!!.id == volume.id) return true
                    up = allVolumes.find { it.id == up!!.parentId }
                }
                return true
            }
            SkDialog(onDismiss, stringResource(R.string.edit_volume), Icons.Rounded.Edit, buttons = {
                SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
                SkPill(stringResource(R.string.kuchusen_save), main = true, enabled = name.isNotBlank()) {
                    appIOScope.launch {
                        upsert(volume) {
                            it.name = name.trim()
                            it.parentId = parent
                        }
                    }
                    onDismiss()
                }
            }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkTextField(name, { name = it }, singleLine = true, hint = stringResource(R.string.new_name))
                    Text(stringResource(R.string.set_parent_volume), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
                    val others = remember { allVolumes.filter { !it.isLocal && it.id >= 0 && !inside(it) }.sortedBy { it.name } }
                    SkPill(stringResource(R.string.kuchusen_none), Modifier.fillMaxWidth(), main = parent == -1L, fillWidth = true) { parent = -1L }
                    for (v in others) SkPill(v.name, Modifier.fillMaxWidth(), main = parent == v.id, fillWidth = true) { parent = v.id }
                }
            }
        }
        if (showEditVolume) EditVolume(volumeToOperate!!) { showEditVolume = false }
    }

    OpenDialogs()

    val wanted = skFold(vm.narrow.query.trim())
    val volumesShown = if (vm.isViewGarden || vm.showAllFeeds || vm.narrow.copy(query = "") != LibraryNarrow() || vm.filterOf(subPrefs).properties.isNotEmpty()) emptyList()
    else if (wanted.isEmpty()) volumes else volumes.filter { skFold(it.name).contains(wanted) }

    Box(Modifier.fillMaxSize()) {
    Scaffold(topBar = { Head() }) { innerPadding ->
        var longPressIndex by remember { mutableIntStateOf(-1) }
        var refreshing by remember { mutableStateOf(false)}

        fun toggle(feed: Feed) { if (feedsSelected.any { it.id == feed.id }) feedsSelected.removeAll { it.id == feed.id } else feedsSelected.add(feed) }
        fun open(feed: Feed, info: Boolean = false) = when {
            feed.isBuilding -> {}
            selectMode -> toggle(feed)
            info -> navTo(FeedDetails(feedId = feed.id, modeName = FeedScreenMode.Info.name))
            else -> navTo(FeedDetails(feedId = feed.id))
        }
        fun hold(feed: Feed) {
            if (feed.isBuilding) return
            selectMode = !selectMode
            feedsSelected.clear()
            longPressIndex = -1
            if (selectMode) {
                feedsSelected.add(feed)
                longPressIndex = feedList.indexOfFirst { it.id == feed.id }
            }
        }
        fun operate(volume: Volume) {
            feedsSelected.clear()
            feedsSelected.addAll(volume.allFeeds)
            volumeToOperate = volume
        }
        fun isSelected(feed: Feed) = selectMode && feedsSelected.any { it.id == feed.id }

        PullToRefreshBox(modifier = Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)), isRefreshing = refreshing, indicator = {}, onRefresh = {
            refreshing = true
            confirm(title = context.getString(R.string.feed_refresh_title) + "?", message = "", confirmRes = R.string.confirm_label, cancelRes = R.string.cancel_label,
                onConfirm = {
                    if (vm.curVolume == null) {
                        feedOperationText = getAppContext().getString(R.string.requesting)
                        checkAndScheduleUpdateTaskOnce(replace = true, force = true)
                    } else runOnce(vm.curVolume!!.allFeeds, doItWanyway = vm.curVolume!!.isNormal)
                })
            refreshing = false
        }) {
            val list = shown
            if (list == null) {}
            else if (feedList.isEmpty() && volumesShown.isEmpty()) Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                EmptyNote(stringResource(if (list.total > 0 || wanted.isNotEmpty()) R.string.kuchusen_nothing_found else R.string.kuchusen_no_podcasts)) {
                    if (list.total == 0 && wanted.isEmpty() && !vm.isViewGarden && vm.curVolume == null) SkPill(stringResource(R.string.kuchusen_add_podcast), main = true, opens = true, icon = Icons.Rounded.Add, iconTint = ink(SkRole.HOME_ADD_ICON)) { navTo(OnlineSearch()) }
                }
            }
            else if (subPrefs.prefFeedGridLayout) LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(volumesShown, key = { "v${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { volume -> VolumeCard(volume, { operate(volume) }) { vm.curVolume = volume } }
                items(feedList, key = { it.id }) { feed -> LibraryCover(feed, fresh[feed.id] ?: 0, isSelected(feed), { hold(feed) }) { open(feed) } }
            }
            else {
                // The page opens where it was left; the place inside a volume or under a filter is not kept.
                val listState = rememberLazyListState(subPrefs.positionIndex, subPrefs.positionOffset)
                val keep by rememberUpdatedState(vm.curVolume == null && !vm.isViewGarden && wanted.isEmpty())
                DisposableEffect(Unit) {
                    onDispose {
                        val index = listState.firstVisibleItemIndex
                        val offset = listState.firstVisibleItemScrollOffset
                        if (keep) appIOScope.launch {
                            upsert(subPrefs) {
                                it.positionIndex = index
                                it.positionOffset = offset
                            }
                        }
                    }
                }
                LazyColumn(Modifier.fillMaxSize(), listState, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(volumesShown, key = { "v${it.id}" }) { volume -> VolumeCard(volume, { operate(volume) }) { vm.curVolume = volume } }
                    items(feedList, key = { it.id }) { feed -> LibraryCard(feed, fresh[feed.id] ?: 0, subPrefs.sort, isSelected(feed), { open(feed, info = true) }, { hold(feed) }) { open(feed) } }
                }
            }
            if (selectMode) {
                fun select(range: IntRange) {
                    feedsSelected.clear()
                    for (i in range) if (i in feedList.indices) feedsSelected.add(feedList[i])
                }
                SelectBar(feedsSelected.size, feedList.size, Modifier.align(Alignment.TopCenter), onAbove = { select(0..longPressIndex) }, onBelow = { select(longPressIndex..<feedList.size) },
                    onAll = {
                        if (feedsSelected.size != feedList.size) select(feedList.indices)
                        else {
                            select(IntRange.EMPTY)
                            longPressIndex = -1
                        }
                    }, onClose = { feedsSelected.clear(); exitSelectMode() }) { feedsOptionsMap.values.forEach { it() } }
            }
        }
    }
    FilterDragLayer(head)
    }
}

enum class FeedSortIndex(val code: Int, val res: Int) {
    Feed(0, R.string.feed),
    Date(1, R.string.date),
    Time(2, R.string.time),
    Count(3, R.string.count);
}

enum class FeedPropertySortIndex(val code: Int, val res: Int) {
    Title(0, R.string.title),
    Author(1, R.string.author),
    Rating(2, R.string.rating_label),
    Score(3, R.string.score),
    ScoreCount(4, R.string.score_count),
    Updated(5, R.string.update),
    FullUpdate(6, R.string.full_update),
    Commented(7, R.string.commented),
    Visited(8, R.string.visit),
    PlayedFrom(9, R.string.played_from),
    TotleDuration(10, R.string.total_duration),
}

enum class FeedDateSortIndex(val code: Int, val res: Int) {
    Publish(0, R.string.publish_date),
    Downloaded(1, R.string.downloaded_label),
    Played(2, R.string.played),
    Commented(3, R.string.commented),
    Rated(4, R.string.rating_label),
}

enum class FeedTimeSortIndex(val code: Int, val res: Int) {
    Total(0, R.string.total_duration),
    Min(1, R.string.min_duration),
    Max(2, R.string.max_duration),
    Average(3, R.string.average_duration);
}
