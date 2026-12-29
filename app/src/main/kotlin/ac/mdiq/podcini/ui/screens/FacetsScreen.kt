package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.ui.house.PeriodRow
import ac.mdiq.podcini.ui.house.firstMoment
import androidx.compose.runtime.LaunchedEffect
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.config.settings.MediaFilesTransporter
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.feedsMap
import ac.mdiq.podcini.storage.database.getEpisodes
import ac.mdiq.podcini.storage.database.getFeedList
import ac.mdiq.podcini.storage.database.historyQueryString
import ac.mdiq.podcini.storage.database.inQueueEpisodeIdSet
import ac.mdiq.podcini.storage.database.queueToVirtual
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.model.ARCHIVED_VOLUME_ID
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.FROZEN_VOLUME_ID
import ac.mdiq.podcini.storage.model.FacetsPrefs
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.specs.EpisodeFilter
import ac.mdiq.podcini.storage.specs.EpisodeFilter.PlayStatus
import ac.mdiq.podcini.storage.specs.EpisodeFilter.RatingState
import ac.mdiq.podcini.storage.specs.EpisodeFilter.States
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.utils.UnifiedFile
import ac.mdiq.podcini.storage.utils.mediaDir
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.SwipeActions
import ac.mdiq.podcini.ui.compose.AssociatedFeedsGrid
import ac.mdiq.podcini.ui.compose.EpisodeLazyColumn
import ac.mdiq.podcini.ui.compose.EpisodeScreen
import ac.mdiq.podcini.ui.compose.StatusRowMode
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.compose.showSwipeActionsDialog
import ac.mdiq.podcini.ui.compose.startRandom
import ac.mdiq.podcini.ui.house.FacetDialog
import ac.mdiq.podcini.ui.house.FoldUnder
import ac.mdiq.podcini.ui.house.PODCAST_PINS
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.RoundBox
import ac.mdiq.podcini.ui.house.SearchPill
import ac.mdiq.podcini.ui.house.ShareState
import ac.mdiq.podcini.ui.house.episodeFilters
import ac.mdiq.podcini.ui.house.inOrder
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.labelSize
import ac.mdiq.podcini.ui.house.lengthWords
import ac.mdiq.podcini.ui.house.look
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.house.settled
import ac.mdiq.podcini.ui.house.shareState
import ac.mdiq.podcini.ui.house.shareStates
import ac.mdiq.podcini.ui.house.words
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterItem
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.FilterShareBar
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkMenuToggle
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.ui.sk.skFold
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.formatMMDDYY
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.xilinjia.krdb.query.RealmQuery
import io.ktor.http.decodeURLQueryComponent
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

enum class QuickAccess {
    New, Planned, Repeats, Due, Liked, Todos, Timers, Commented, Tagged, Recorded, Queued, Downloaded, Chaptered, Captions, Transcript, History, Archived, Frozen, All, Custom, None;
}

/** A list another page hands over: its name and what it asks for. It is shown as [QuickAccess.Custom]. */
var facetsCustomTag by mutableStateOf("")

var facetsCustomQuery: RealmQuery<Episode> by mutableStateOf(realm.query(Episode::class))

private val TAG = Screens.Facets.name

/** Stands beside a stored filter whose lines are joined with “one of them is enough”; upstream's queries do not know it and pass it over. */
private const val JOIN_ANY = "joinAny"

private val BY_FEED = setOf(EpisodeSortOrder.FEED_TITLE_DESC, EpisodeSortOrder.FEED_SCORE_DESC, EpisodeSortOrder.FEED_SCORE_COUNT_DESC)

/** What a facet shows: the episodes that are left, how many of the whole list fall into each state, how long they still last and how large their files are. */
class FacetList(val episodes: List<Episode> = emptyList(), val counts: Map<ShareState, Int> = emptyMap(), val left: Long = 0, val megabytes: Long = 0)

class FacetsVM(modeName: String): ViewModel() {
    var facetsPrefs: FacetsPrefs = realm.query(FacetsPrefs::class).query("id == 0").first().find() ?: upsertBlk(FacetsPrefs()) {}

    /** The facet shown. */
    var mode by mutableStateOf(QuickAccess.All)
        private set

    private var stored by mutableStateOf("")
    private var _sortOrder by mutableStateOf(EpisodeSortOrder.DATE_DESC)

    /** The facet's own order, kept with it. */
    var sortOrder: EpisodeSortOrder
        get() = _sortOrder
        set(s) {
            _sortOrder = s
            val name = mode.name
            facetsPrefs = upsertBlk(facetsPrefs) { it.sortCodesMap[name] = s.code }
        }

    /** The facet's own filter, kept with it. */
    var filter: EpisodeFilter
        get() = stored.split(",").map { it.trim() }.let { parts -> EpisodeFilter(*(parts - JOIN_ANY).toTypedArray(), andOr = if (JOIN_ANY in parts) "OR" else "AND") }
        set(f) {
            stored = (f.propertySet + if (f.andOr == "OR") setOf(JOIN_ANY) else emptySet()).joinToString()
            val name = mode.name
            val text = stored
            facetsPrefs = upsertBlk(facetsPrefs) { it.filtersMap[name] = text }
        }

    // What narrows the list for now and is not kept: a word, a state of the share bar, a day or a span of days.
    var query by mutableStateOf("")
    var chosenState by mutableStateOf<String?>(null)
    var date by mutableStateOf<LocalDate?>(null)
    var from by mutableLongStateOf(0L)
    var to by mutableLongStateOf(Long.MAX_VALUE)

    val hasDays get() = mode == QuickAccess.New || mode == QuickAccess.History

    var showFeeds by mutableStateOf(false)
    var progressing by mutableStateOf(false)

    val listIdentity: String get() = "Facets.${mode.name}." + if (mode == QuickAccess.History) "$from-$to" else sortOrder.name

    /** Shows [next] with the filter and the order it was left with. */
    fun open(next: QuickAccess) {
        mode = next
        query = ""; chosenState = null; date = null; from = 0L; to = Long.MAX_VALUE
        stored = facetsPrefs.filtersMap[next.name] ?: ""
        _sortOrder = EpisodeSortOrder.fromCode(facetsPrefs.sortCodesMap[next.name] ?: EpisodeSortOrder.DATE_DESC.code, EpisodeSortOrder.DATE_DESC)
        // A list handed over by another page is gone with the app; the page opens on the last one of its own.
        if (next != QuickAccess.Custom) facetsPrefs = upsertBlk(facetsPrefs) {
            it.prefFacetsCurIndex = next.ordinal
            it.screenMode = next.name
        }
    }

    private fun dayStart(d: LocalDate) = d.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()

    /** The whole of the facet, before its filter. */
    private fun whole(): RealmQuery<Episode> {
        val all = realm.query(Episode::class)
        fun of(vararg wanted: String, andOr: String = "AND") = all.query(EpisodeFilter(*wanted, andOr = andOr).queryString())
        val day = date
        return when (mode) {
            QuickAccess.New -> of(PlayStatus.NEW.name).let { q -> if (day == null) q else q.query("pubDate >= ${dayStart(day)} AND pubDate < ${dayStart(day.plus(1, DateTimeUnit.DAY))}") }
            QuickAccess.Planned -> of(PlayStatus.SOON.name, PlayStatus.LATER.name)
            QuickAccess.Repeats -> of(PlayStatus.AGAIN.name, PlayStatus.FOREVER.name)
            QuickAccess.Due -> of(PlayStatus.AGAIN.name, PlayStatus.FOREVER.name).query("repeatTime <= ${nowInMillis()}")
            QuickAccess.Liked -> of(RatingState.good.name, RatingState.superb.name)
            QuickAccess.Commented -> of(States.has_comments.name)
            QuickAccess.Tagged -> of(States.tagged.name)
            QuickAccess.Timers -> {
                val time = nowInMillis()
                val ids = appAttribsFlow!!.value.timetable.filter { it.triggerTime > time }.map { it.episodeId }
                appIOScope.launch { upsert(appAttribsFlow!!.value) { it.timetable.removeAll { timer -> timer.triggerTime < time } } }
                all.query("id IN $0", ids)
            }
            QuickAccess.Todos -> of(States.has_todos.name)
            QuickAccess.Recorded -> of(States.has_clips.name, States.has_marks.name, andOr = "OR")
            QuickAccess.Chaptered -> of(States.has_chapters.name)
            QuickAccess.Captions -> of(States.has_captions.name)
            QuickAccess.Transcript -> of(States.has_transcript.name)
            QuickAccess.Queued -> all.query("playState == ${EpisodeState.QUEUE.code} OR id IN $0", inQueueEpisodeIdSet())
            QuickAccess.History -> all.query(if (day == null) historyQueryString(firstMoment(from), to) else historyQueryString(dayStart(day), dayStart(day.plus(1, DateTimeUnit.DAY))))
            QuickAccess.Archived -> all.query("feedId IN $0", getFeedList("volumeId == $ARCHIVED_VOLUME_ID").map { it.id })
            QuickAccess.Frozen -> all.query("feedId IN $0", getFeedList("volumeId == $FROZEN_VOLUME_ID").map { it.id })
            QuickAccess.Downloaded -> of(States.downloaded.name)
            QuickAccess.Custom -> if (facetsCustomTag.isBlank()) all.query("id == 0") else facetsCustomQuery
            QuickAccess.All, QuickAccess.None -> all.query("id > 0")
        }
    }

    private data class Ask(val mode: QuickAccess, val days: List<Any?>, val custom: RealmQuery<Episode>?)
    private val asked = snapshotFlow { Ask(mode, listOf(date, from, to), if (mode == QuickAccess.Custom) facetsCustomQuery else null) }.distinctUntilChanged()

    /** How many the facet holds before anything narrows it. */
    val total: StateFlow<Int> = asked.flatMapLatest { whole().count().asFlow() }.map { it.toInt() }.distinctUntilChanged().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val filtered: Flow<Pair<List<Episode>, Map<ShareState, Int>>> = combine(asked, snapshotFlow { stored to sortOrder }) { a, f -> a to f }.distinctUntilChanged()
        .flatMapLatest { whole().query(filter.queryString()).inOrder(if (mode == QuickAccess.History) EpisodeSortOrder.PLAYED_DATE_DESC else sortOrder) }
        .map { list -> list to list.groupingBy { it.shareState() }.eachCount() }

    val shown: StateFlow<FacetList> = combine(filtered, snapshotFlow { chosenState to skFold(query.trim()) }) { [list, counts], [state, wanted] ->
        val left = if (state == null && wanted.isEmpty()) list
        else list.filter { e -> (state == null || "s:" + e.shareState().name == state) && (wanted.isEmpty() || skFold(e.title.orEmpty() + " " + e.feed?.title.orEmpty()).contains(wanted)) }
        FacetList(left, counts, left.sumOf { (it.duration - it.position).coerceAtLeast(0).toLong() }, if (mode == QuickAccess.Downloaded) left.sumOf { it.size } / 1_000_000 else 0)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, FacetList())

    val episodesFlow: StateFlow<List<Episode>> = shown.map { it.episodes }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val feedsAssFlow: StateFlow<List<Feed>> = combine(episodesFlow, snapshotFlow { showFeeds }) { episodes, on -> if (on) episodes.mapNotNull { it.feed }.distinctBy { it.id } else emptyList() }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Everything that narrows the list, off. */
    fun clear() {
        chosenState = null; date = null; from = 0L; to = Long.MAX_VALUE
        filter = EpisodeFilter("")
        if (sortOrder != EpisodeSortOrder.DATE_DESC) sortOrder = EpisodeSortOrder.DATE_DESC
    }

    // TODO: need to handle segment files of playlist with names starting with episode id
    fun reconcile() {
        val nameEpisodeMap: MutableMap<String, Episode> = mutableMapOf()
        val filesRemoved: MutableList<String> = mutableListOf()
        suspend fun traverse(srcFile: UnifiedFile) {
            val filename = srcFile.name
            if (srcFile.isDirectory()) {
                Logd(TAG) { "traverse folder title: $filename" }
                srcFile.listChildren().forEach { file -> traverse(file) }
            } else {
                Logd(TAG) { "traverse: ${srcFile.absPath} filename: $filename" }
                val episode = nameEpisodeMap.remove(filename)
                if (episode == null) {
                    Logd(TAG) { "traverse: error: episode not exist in map: $filename" }
                    filesRemoved.add(filename)
                    appIOScope.launch { srcFile.delete() }
                    return
                }
                Logd(TAG) { "traverse found episode: ${episode.title}" }
            }
        }
        appIOScope.launch {
            progressing = true
            nameEpisodeMap.clear()
            MediaFilesTransporter("").updateDB()    // TODO: check out, may run out of memory?
            var eList = getEpisodes(EpisodeFilter(facetsPrefs.filtersMap[QuickAccess.Downloaded.name] ?: States.downloaded.name), sortOrder, copy=false)
            Logd(TAG) { "reconcile eList: ${eList.size}" }
            val feMap = eList.groupBy { it.feedId }.toMutableMap()
            val iterator = feMap.iterator()
            while (iterator.hasNext()) {
                val en = iterator.next()
                if (en.key == null) continue
                val f = feedsMap[en.key!!] ?: continue
                if (f.isLocal) iterator.remove()
            }
            for (fid in feMap.keys) {
                val el = feMap[fid] ?: continue
                for (e in el) {
                    var fileUrl = e.fileUrl
                    Logd(TAG) { "reconcile e: ${e.title} [$fileUrl]" }
                    if (fileUrl.isNullOrBlank()) continue
                    Logd(TAG) { "reconcile: fileUrl: $fileUrl" }
                    fileUrl = fileUrl.substring(fileUrl.lastIndexOf('/') + 1).decodeURLQueryComponent()
                    Logd(TAG) { "reconcile: add to map: fileUrl: $fileUrl" }
                    nameEpisodeMap[fileUrl] = e
                }
            }
            eList = listOf()
            mediaDir.listChildren().forEach { file -> traverse(file) }
            Logd(TAG) { "reconcile: end, episodes missing file: ${nameEpisodeMap.size}" }
            if (nameEpisodeMap.isNotEmpty()) for (e in nameEpisodeMap.values) { upsert(e) { it.fileUrl = null } }
            val count = nameEpisodeMap.size
            nameEpisodeMap.clear()
            Logt(TAG, "Episodes reconciled: $count\nFiles removed: ${filesRemoved.size}")

            realm.write {
                val el = query(Episode::class, "feedId == nil").find()
                if (el.isNotEmpty()) {
                    val size = el.size
                    for (e in el) Logd(TAG) { "deleting ${e.title}" }
                    delete(el)
                    Logt(TAG, "reconcile deleted $size loose episodes")
                }
            }

            val ids = realm.query(Episode::class).find().mapNotNull { it.feedId }.toSet()
            realm.write {
                for (id in ids) {
                    val f = feedsMap[id]
                    if (f == null) {
                        val el = query(Episode::class, "feedId == $id").find()
                        if (el.isNotEmpty()) {
                            val size = el.size
                            for (e in el) Logd(TAG) { "deleting ${e.title}" }
                            delete(el)
                            Logt(TAG, "reconcile deleted $size episodes in non-existent feed $id")
                        }
                    }
                }
            }
            withContext(Dispatchers.Main) { progressing = false }
        }
    }

    init {
        val asks = QuickAccess.entries.find { it.name == modeName && it != QuickAccess.None } ?: QuickAccess.entries.find { it.name == facetsPrefs.screenMode && it != QuickAccess.None } ?: QuickAccess.All
        open(if (asks == QuickAccess.Custom && facetsCustomTag.isBlank()) QuickAccess.All else asks)
    }
}

@Composable
fun FacetsScreen(modeName: String = "") {
    val context by rememberUpdatedState(LocalContext.current)
    val drawerController = LocalDrawerController.current

    val vm: FacetsVM = viewModel(key = modeName, factory = viewModelFactory { initializer { FacetsVM(modeName) } })
    val mode = vm.mode

    var swipeActions by remember(mode) { mutableStateOf(SwipeActions("${TAG}_${mode.name}")) }
    var actionButtonType by remember { mutableStateOf<ButtonTypes?>(null) }

    var showChooseMode by remember { mutableStateOf(false) }

    val shown by vm.shown.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val feedsAssociated by vm.feedsAssFlow.collectAsStateWithLifecycle()
    val episodes = shown.episodes

    DisposableEffect(vm.showFeeds, episodeForInfo) {
        if (vm.showFeeds || episodeForInfo != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }

    BackHandler(enabled = handleBackSubScreens.contains(TAG)) {
        if (episodeForInfo != null) episodeForInfo = null
        else vm.showFeeds = false
    }

    swipeActions.ActionOptionsDialog()
    if (showChooseMode) FacetDialog(mode, { showChooseMode = false }) {
        vm.open(it)
        actionButtonType = if (it == QuickAccess.Downloaded) ButtonTypes.DELETE else null
    }

    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val head = rememberFilterHead("facets", PODCAST_PINS)

    @Composable
    fun ListPill(modifier: Modifier = Modifier) = SkPill(mode.words(), modifier, main = true, icon = mode.look.icon, iconTint = ink(mode.look.tint), unfolds = true) { showChooseMode = true }

    @Composable
    fun Search(modifier: Modifier = Modifier) = SearchPill(vm.query, stringResource(R.string.kuchusen_search_in_list), modifier, found = episodes.size, total = total, onText = { vm.query = it }) { close ->
        val facts = listOfNotNull(if (shown.left > 0) stringResource(R.string.kuchusen_left, lengthWords(shown.left)) else null, if (shown.megabytes > 0) "${shown.megabytes} MB" else null)
        if (facts.isNotEmpty()) Text(facts.joinToString(" · "), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
        SkMenuItem(stringResource(R.string.kuchusen_play_random), icon = Icons.Rounded.Shuffle, tint = SkRole.ICON_CALL, enabled = episodes.isNotEmpty(), onClick = { close(); startRandom(episodes) })
        SkMenuItem(stringResource(R.string.kuchusen_search_everywhere), icon = Icons.Rounded.Search, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); navTo(Search) })
        SkMenuItem(stringResource(R.string.swipeactions_label), icon = Icons.Rounded.Swipe, tint = SkRole.ICON_CONTACT, opens = true, onClick = { close(); showSwipeActionsDialog = true })
        SkMenuItem(stringResource(R.string.kuchusen_pages), icon = Icons.Rounded.Menu, tint = SkRole.ICON_VIEW, opens = true, onClick = { close(); drawerController?.open() })
        if (mode == QuickAccess.New) SkMenuItem(stringResource(R.string.clear_new_label), icon = Icons.Rounded.CleaningServices, tint = SkRole.ICON_BLOCK, enabled = episodes.isNotEmpty(), onClick = {
            close()
            vm.progressing = true
            appIOScope.launch {
                realm.write { for (e in episodes) if (e.playState == EpisodeState.NEW.code) findLatest(e)?.setPlayState(EpisodeState.UNPLAYED) }
                Logt(TAG, context.getString(R.string.kuchusen_new_cleared))
                withContext(Dispatchers.Main) { vm.progressing = false }
            }
        })
        SkMenuDivider()
        if (vm.hasDays) SkMenuToggle(stringResource(R.string.kuchusen_day_by_day), vm.date != null, { on -> vm.date = if (on) today else null }, icon = Icons.Rounded.Today, tint = SkRole.EPISODE_DATE_ICON)
        SkMenuToggle(stringResource(R.string.kuchusen_as_podcasts), vm.showFeeds, { vm.showFeeds = it }, icon = Icons.Rounded.Podcasts, tint = SkRole.ICON_CONTACT)
        if (vm.showFeeds) SkMenuItem(stringResource(R.string.kuchusen_in_library), icon = Icons.AutoMirrored.Rounded.LibraryBooks, tint = SkRole.ICON_VIEW, opens = true, enabled = feedsAssociated.isNotEmpty(), onClick = {
            close()
            feedIdsToUse = feedsAssociated.map { it.id }
            navTo(Library)
        })
    }

    /** One day at a time: a week or a day back, the day, a day or a week on. */
    @Composable
    fun Days(day: LocalDate) = Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun Step(days: Int, says: Int) = RoundBox(stringResource(says), size = 42.dp, enabled = day.plus(days, DateTimeUnit.DAY) <= today, onClick = { vm.date = day.plus(days, DateTimeUnit.DAY) }) {
            Text(if (days < 0) "−${-days}" else "+$days", color = ink(SkRole.PILL_TEXT), fontSize = labelSize(), fontWeight = FontWeight.Bold)
        }
        Step(-7, R.string.kuchusen_week_before)
        Step(-1, R.string.kuchusen_day_before)
        SkPill(if (day == today) stringResource(R.string.statistics_today) else day.formatMMDDYY(), icon = Icons.Rounded.Today, iconTint = ink(SkRole.EPISODE_DATE_ICON)) { vm.date = today }
        Step(1, R.string.kuchusen_day_after)
        Step(7, R.string.kuchusen_week_after)
    }

    @Composable
    fun Head() = PageHead {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Beside each other where there is room, under each other on the folded screen.
            val room = maxWidth
            if (room >= 560.dp) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { ListPill(Modifier.widthIn(max = room * 0.4f)); Search(Modifier.weight(1f)) }
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { ListPill(); Search() }
        }
        if (mode == QuickAccess.History) PeriodRow(vm.from, vm.to, Modifier.padding(top = 8.dp), lit = vm.date == null) { from, to -> vm.date = null; vm.from = from; vm.to = to }
        vm.date?.let { Days(it) }
        val states = shareStates(shown.counts)
        FilterShareBar(states, vm.chosenState, { vm.chosenState = it }, Modifier.padding(top = 8.dp))
        val filters = episodeFilters(vm.filter, vm.sortOrder, states, vm.chosenState, { vm.chosenState = it }, { vm.filter = it }, { vm.sortOrder = it }, also = BY_FEED, settled = mode.settled, ordered = mode != QuickAccess.History)
        val dates = ink(SkRole.EPISODE_DATE_ICON)
        val days = when {
            vm.date != null -> listOf(FilterItem("days", stringResource(R.string.kuchusen_day_by_day), dates, Icons.Rounded.Today, on = true) { vm.date = null })
            else -> emptyList()
        }
        FilterRow(head, days + filters.tokens, filters.groups, null, total, vm::clear)
        FoldUnder(head, filters.groups, vm::clear)
        if (vm.progressing) Text(stringResource(R.string.progressing_label), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
    }

    val lazyListState = rememberLazyListState()
    LaunchedEffect(mode, vm.date, vm.from, vm.to) { lazyListState.scrollToItem(0) }
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(topBar = { Head() }) { innerPadding ->
            Box(Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 9.dp)) {
                if (vm.showFeeds) AssociatedFeedsGrid(feedsAssociated)
                else {
                    val statusMode = when (mode) {
                        QuickAccess.Commented -> StatusRowMode.Comment
                        QuickAccess.Tagged -> StatusRowMode.Tags
                        QuickAccess.Todos -> StatusRowMode.Todos
                        else -> StatusRowMode.Normal
                    }
                    EpisodeLazyColumn(episodes, statusRowMode = statusMode, showActionButtons = mode != QuickAccess.Commented, swipeActions = swipeActions, actionButtonType = actionButtonType, lazyListState = lazyListState, actionButtonCB = { e, type -> if (type in listOf(ButtonTypes.PLAY, ButtonTypes.PLAY_LOCAL, ButtonTypes.STREAM)) appIOScope.launch { queueToVirtual(e, episodes, vm.listIdentity, vm.sortOrder) } })
                }
            }
        }
        if (episodeForInfo != null) EpisodeScreen(episodeForInfo!!, listFlow = vm.episodesFlow, allowOpenFeed = true)
        FilterDragLayer(head)
    }
}
