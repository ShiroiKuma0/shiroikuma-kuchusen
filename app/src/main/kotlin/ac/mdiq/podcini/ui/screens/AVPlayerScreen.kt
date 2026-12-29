package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.house.CaptionStrip
import ac.mdiq.podcini.ui.house.PLAYER_BAR
import ac.mdiq.podcini.ui.house.PLAYER_BARS
import ac.mdiq.podcini.ui.house.PlayerBar
import ac.mdiq.podcini.ui.house.PlayerPage
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuToggle
import androidx.compose.material.icons.rounded.Subtitles
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.appMainScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.activity.MainActivity.Companion.findActivity
import ac.mdiq.podcini.playback.PlaybackService.Companion.isAutoController
import ac.mdiq.podcini.playback.PlaybackService.Companion.playbackService
import ac.mdiq.podcini.playback.PlaybackStarter
import ac.mdiq.podcini.playback.SleepManager.Companion.isSleepTimerActive
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.playback.activeTheatresCount
import ac.mdiq.podcini.playback.cast.BaseActivity
import ac.mdiq.podcini.playback.forcePlaybackReset
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.sourcing.clientByEpisode
import ac.mdiq.podcini.sourcing.loadChapters
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.specs.MediaType
import ac.mdiq.podcini.storage.specs.VideoMode
import ac.mdiq.podcini.storage.specs.VolumeAdaptionSetting
import ac.mdiq.podcini.storage.utils.durationStringAdapt
import ac.mdiq.podcini.ui.actions.Combo
import ac.mdiq.podcini.ui.compose.ChooseRatingDialog
import ac.mdiq.podcini.ui.compose.CommonPopupCard
import ac.mdiq.podcini.ui.compose.PlaybackSpeedFullDialog
import ac.mdiq.podcini.ui.compose.ShareDialog
import ac.mdiq.podcini.ui.compose.SleepTimerDialog
import ac.mdiq.podcini.ui.compose.borderColor
import ac.mdiq.podcini.ui.compose.textColor
import ac.mdiq.podcini.utils.EventFlow
import ac.mdiq.podcini.utils.FlowEvent
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.openInSystemDefault
import ac.mdiq.podcini.utils.timeIt
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.MoreVert
import ac.mdiq.podcini.ui.sk.m3.AlertDialog
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import ac.mdiq.podcini.ui.sk.m3.DropdownMenu
import ac.mdiq.podcini.ui.sk.m3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import ac.mdiq.podcini.ui.sk.m3.Slider
import androidx.compose.material3.Text
import ac.mdiq.podcini.ui.sk.m3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "AudioPlayerScreen"

private var actPlayerId by mutableIntStateOf(0)

enum class SheetPos { Hidden, Partial, Expanded }

@Stable
class SheetState(initial: SheetPos = SheetPos.Partial) {
    var value by mutableStateOf(initial)
    internal val offset = Animatable(1e6f)
    internal var initialized = false
}

val sheetState = SheetState(SheetPos.Partial)

class AVPlayerVM0: ViewModel() {
    var landscape by mutableStateOf(false)
    internal var sleepTimerActive by mutableStateOf(isSleepTimerActive())

    private var eventSink by mutableStateOf<Job?>(null)
    fun procFlowEvents() {
        Logd(TAG) { "procFlowEvents" }
        if (eventSink == null) eventSink = viewModelScope.launch {
            EventFlow.events.collectLatest { event ->
                Logd(TAG) { "Received event: ${event.TAG}" }
                when (event) {
                    is FlowEvent.SleepTimerUpdatedEvent -> sleepTimerActive = isSleepTimerActive()
                    else -> {}
                }
            }
        }
    }

    init {
        procFlowEvents()
    }

    override fun onCleared() {
        Logd(TAG) { "VM onCleared" }
        eventSink?.cancel()
        eventSink = null
    }
}

class AVPlayerVM(val playerId: Int): ViewModel() {
    var episodeFeed = theatres[playerId].mPlayerFlow.value?.curMediaFlow?.value?.feed

    var showActionBar by mutableStateOf(true)

    internal var curPlaybackSpeed by mutableFloatStateOf(1f)

    var forceVideo by mutableStateOf(false)

    var volumeAdaption by mutableStateOf(VolumeAdaptionSetting.OFF)

    var showPlayButton by mutableStateOf(true)

    /** Where the clip being recorded began. */
    var clipStart by mutableStateOf<Long?>(null)

    private var videoJob: Job? = null
    private var curIdJob: Job? = null
    private var curStateJob: Job? = null

    private var curSpeedJob: Job? = null

    fun start() {
        timeIt("$TAG start of init vm $playerId")
        videoJob = viewModelScope.launch {
            theatres[playerId].mPlayerFlow.flatMapLatest { player -> player?.playingVideoFlow ?: flowOf(false) }.collect { playVideo ->
                forceVideo = playVideo
                Logd(TAG) { "playerId: $playerId forceVideo=$playVideo" }
            }
        }
        curIdJob = viewModelScope.launch {
            theatres[playerId].mPlayerFlow.flatMapLatest { player -> player?.curMediaFlow?.map { media -> player to media } ?: flowOf(null) }
                .distinctUntilChanged { old, new -> old?.second?.id == new?.second?.id }.collect { playerAndMedia ->
                    val [player, media] = playerAndMedia ?: (null to null)
                    episodeFeed = media?.feed
                    volumeAdaption = VolumeAdaptionSetting.OFF
                    curPlaybackSpeed = player?.curPlayerSpeedFlow?.value ?: 1f
                    forceVideo = false
                }
        }
        curStateJob = viewModelScope.launch {
            theatres[playerId].mPlayerFlow.flatMapLatest { player -> player?.playWhenReadyFlow ?: flowOf(false) }.collect { playWhenReady ->
                showPlayButton = !playWhenReady
                Logd(TAG) { "playerId: $playerId playing=$playWhenReady showPlayButton=$showPlayButton" }
            }
        }
        curSpeedJob = viewModelScope.launch { theatres[playerId].mPlayerFlow.flatMapLatest { player -> player?.curPlayerSpeedFlow ?: flowOf(1f) }.distinctUntilChanged().collect { speed ->
            curPlaybackSpeed = speed
            Logd(TAG) { "curPlaybackSpeed changed playerId: $playerId curPlaybackSpeed $curPlaybackSpeed" }
        } }
        timeIt("$TAG end of vm init")
    }

    fun stop() {
        videoJob?.cancel()
        videoJob = null
        curIdJob?.cancel()
        curIdJob = null
        curStateJob?.cancel()
        curStateJob = null
        curSpeedJob?.cancel()
        curSpeedJob = null
    }

    override fun onCleared() {
        Logd(TAG) { "VM onCleared" }
        stop()
    }
}

@Composable
fun VolumeDialog(vm: AVPlayerVM, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        fun adaptionFactor(): Float = when {
            vm.volumeAdaption != VolumeAdaptionSetting.OFF -> vm.volumeAdaption.adaptionFactor
            vm.episodeFeed != null -> vm.episodeFeed!!.volumeAdaptionSetting.adaptionFactor
            else -> 1f
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var forCurrent by remember { mutableStateOf(true) }
            var forPodcast by remember { mutableStateOf(false) }
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Checkbox(checked = forCurrent, onCheckedChange = { isChecked -> forCurrent = isChecked })
                Text(stringResource(R.string.current_episode))
                Spacer(Modifier.weight(1f))
                Checkbox(checked = forPodcast, onCheckedChange = { isChecked -> forPodcast = isChecked })
                Text(stringResource(R.string.current_podcast))
                Spacer(Modifier.weight(1f))
            }
            VolumeAdaptionSetting.entries.forEach { setting ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = (setting == vm.volumeAdaption),
                        onCheckedChange = { _ ->
                            if (forPodcast && vm.episodeFeed != null) appIOScope.launch { upsert(vm.episodeFeed!!) { it.volumeAdaptionSetting = setting} }
                            if (setting != vm.volumeAdaption) {
                                vm.volumeAdaption = setting
                                theatres[vm.playerId].mPlayerFlow.value?.setVolume(1.0f, 1.0f, adaptionFactor())
                                onDismiss()
                            }
                        }
                    )
                    Text(text = stringResource(setting.resId), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
                }
            }
        }
    }

}

@Composable
fun AVPlayerScreen() {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val appPrefs by appPrefsFlow!!.collectAsStateWithLifecycle()

    val vm0: AVPlayerVM0 = viewModel()
    val vms: List<AVPlayerVM> = listOf(
        viewModel(key = "0", factory = viewModelFactory { initializer { AVPlayerVM(playerId = 0) } }),
        viewModel(key = "1", factory = viewModelFactory { initializer { AVPlayerVM(playerId = 1) } })
    )

    DisposableEffect(vms[0]) {
        vms[0].start()
        onDispose { vms[0].stop() }
    }

    val theatresCount by activeTheatresCount.collectAsStateWithLifecycle()
    DisposableEffect(vms[1], theatresCount) {
        if (theatresCount == 2) vms[1].start()
        else vms[1].stop()
        onDispose { vms[1].stop() }
    }

    LaunchedEffect(theatresCount) { if (theatresCount == 1) actPlayerId = 0 }

    fun isAutoRotateEnabled(): Boolean {
        return Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
    }
    var isRotationEnabled by remember { mutableStateOf(isAutoRotateEnabled()) }
    DisposableEffect(context) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                isRotationEnabled = isAutoRotateEnabled()
                Logd(TAG) { "ContentObserver onChange isRotationEnabled: $isRotationEnabled" }
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    val player0_ by theatres[vms[0].playerId].mPlayerFlow.collectAsStateWithLifecycle()
    val player0 = player0_
    val player1 by theatres[vms[1].playerId].mPlayerFlow.collectAsStateWithLifecycle()
    val player = (if (actPlayerId == 0) player0 else player1)
    val curMedia0 by player0?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val curMedia1 by player1?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val curMedia = if (actPlayerId == 0) curMedia0 else curMedia1
    val playingVideo by player?.playingVideoFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    if (isRotationEnabled) vm0.landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    else if (player?.isPlayingVideoLocally == true && vms[actPlayerId].episodeFeed != null && vms[actPlayerId].episodeFeed!!.videoModePolicy != VideoMode.AUDIO_ONLY)
        vm0.landscape = vms[actPlayerId].episodeFeed!!.videoModePolicy == VideoMode.FULL_SCREEN || appPrefs.videoPlaybackMode == VideoMode.FULL_SCREEN.code
    if (!vm0.landscape) vms[actPlayerId].showActionBar = true

    LaunchedEffect(key1 = curMedia0?.id) {
        Logd(TAG) { "LaunchedEffect curMedia0: ${curMedia0?.title}" }
        vms[0].episodeFeed = curMedia0?.feed
        if (sheetState.value == SheetPos.Hidden && vms[0].episodeFeed != null) sheetState.value = SheetPos.Partial
    }
    LaunchedEffect(key1 = curMedia1?.id) {
        Logd(TAG) { "LaunchedEffect curMedia1: ${curMedia1?.title}" }
        vms[1].episodeFeed = curMedia1?.feed
        if (sheetState.value == SheetPos.Hidden && vms[1].episodeFeed != null) sheetState.value = SheetPos.Partial
    }
    LaunchedEffect(sheetState.value, actPlayerId, curMedia?.id) {
        Logd(TAG) { "LaunchedEffect(sheetValue, actPlayerId, curMedia?.id) sheetValue: ${sheetState.value}" }
        if (sheetState.value == SheetPos.Expanded) vm0.sleepTimerActive = isSleepTimerActive()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            Logd(TAG) { "DisposableEffect Lifecycle.Event: $event" }
            when (event) {
                Lifecycle.Event.ON_CREATE -> { }
                Lifecycle.Event.ON_START -> {}
                Lifecycle.Event.ON_RESUME -> {}
                Lifecycle.Event.ON_STOP -> {}
                Lifecycle.Event.ON_DESTROY -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showAudioControlDialog by remember { mutableStateOf(false) }
    if (showAudioControlDialog) AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { showAudioControlDialog = false }, title = { Text(stringResource(R.string.audio_controls)) },
        text = {
            LazyColumn {
                items(player?.audioTracks?:listOf()) { track ->
                    SkPill(track, opens = true) {
                        player?.setAudioTrack(((player.getSelectedAudioTrack()) + 1) % player.audioTracks.size)
                        //                            Handler(Looper.getMainLooper()).postDelayed({ setupAudioTracks() }, 500)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showAudioControlDialog = false }) { Text(stringResource(R.string.close)) } }
    )

    var showVolumeDialog by remember { mutableStateOf(false) }
    if (showVolumeDialog) VolumeDialog(vms[actPlayerId]) { showVolumeDialog = false }

    var showSleepTimeDialog by remember { mutableStateOf(false) }
    if (showSleepTimeDialog) SleepTimerDialog { showSleepTimeDialog = false }

    var showSpeedDialog by remember { mutableStateOf(false) }
    if (showSpeedDialog) PlaybackSpeedFullDialog(vms[actPlayerId].playerId, indexDefault = 0, maxSpeed = 3f, onDismiss = {showSpeedDialog = false})

    var cueIndex by remember { mutableIntStateOf(-1) }
    var showTransDialog by remember { mutableStateOf(false) }

    @Composable
    fun PlayerUI(vm: AVPlayerVM, modifier: Modifier) {
        val player by theatres[vm.playerId].mPlayerFlow.collectAsStateWithLifecycle()
        val episode by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
        PlayerBar(vm, modifier) {
            val other = actPlayerId != vm.playerId
            actPlayerId = vm.playerId
            if (sheetState.value == SheetPos.Partial) episode?.let {
                if (playbackService == null) PlaybackStarter(it).start(vm.playerId)
                sheetState.value = SheetPos.Expanded
            } else if (!other) sheetState.value = SheetPos.Partial
        }
    }

    var showShareDialog by remember { mutableStateOf(false) }
    if (showShareDialog && curMedia != null) ShareDialog(curMedia) {showShareDialog = false }

    var showAVChooser by remember { mutableStateOf(false) }

    @Composable
    fun VideoToolBar(vm: AVPlayerVM, modifier: Modifier = Modifier) {
        var expanded by remember { mutableStateOf(false) }
        val player by theatres[vm.playerId].mPlayerFlow.collectAsStateWithLifecycle()
        val episode_ by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
        val episode = episode_ ?: return
        val client = remember(episode.id) { clientByEpisode(episode) }
        if (vm.showActionBar) Row(modifier = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Filled.ArrowDropDown, tint = textColor, contentDescription = "Collapse", modifier = Modifier.clickable { sheetState.value = SheetPos.Partial })
            if (vm0.landscape) Column {
                Text(text = episode.title?:"", fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = episode.feed?.title?:"", fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                if (episode.captionCues.isNotEmpty()) Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_description_24), contentDescription = "transcript", modifier = Modifier.clickable { showTransDialog = true })
                if (client?.attributes?.hasSeparateAVs == true) IconButton(onClick = {
                    val media = upsertBlk(episode) { it.forceVideo = false }
                    vm.forceVideo = false
                    forcePlaybackReset = true
                    PlaybackStarter(media).shouldStreamThisTime(null).setAudioOnly().start()
                    player?.playingVideoFlow?.value = false
                }) { Icon(imageVector = ImageVector.vectorResource(R.drawable.baseline_audiotrack_24), contentDescription = "audio only") }
                if (client?.attributes?.hasMultiQualities == true) Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_stream_24), contentDescription = "change stream", modifier = Modifier.clickable { showAVChooser = true })
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_volume_adaption), tint = textColor, contentDescription = "Volume adaptation", modifier = Modifier.clickable {
                    actPlayerId = vm.playerId
                    showVolumeDialog = true
                })
                (context as? BaseActivity)?.CastIconButton()
            }
            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Menu") }
                DropdownMenu(expanded = expanded, border = BorderStroke(1.dp, borderColor), onDismissRequest = { expanded = false }) {
                    if (vm0.landscape) {
                        if (client?.attributes?.hasMultiQualities == true) DropdownMenuItem(act = R.string.change_stream, text = { Text(stringResource(R.string.change_stream)) }, onClick = { showAVChooser = true; expanded = false })
                        DropdownMenuItem(act = R.string.queue, text = { Text(stringResource(R.string.queue)) }, onClick = { navTo(Queues(id=actQueueFlow.value.id)); expanded = false })
                        DropdownMenuItem(act = R.string.open_feed, text = { Text(stringResource(R.string.open_feed)) }, onClick = { vm.episodeFeed?.let { navTo(FeedDetails(feedId=it.id)) }; expanded = false })
                        DropdownMenuItem(act = R.string.playback_speed, text = { Text(stringResource(R.string.playback_speed)) }, onClick = {
                            actPlayerId = vm.playerId
                            showSpeedDialog = true
                            expanded = false
                        })
                    }
                    if ((!episode.podcastIndexChapterUrl.isNullOrBlank() || (client != null && !episode.downloadUrl.isNullOrBlank()))) DropdownMenuItem(act = R.string.refetch_chapters, text = { Text(stringResource(R.string.refetch_chapters)) }, onClick = {
                        appIOScope.launch {
                            val size = loadChapters(episode = episode, true)
                            Logt(TAG, "$size chapters are fetched")
                        }
                        expanded = false
                    })
                    var sleeperRes by remember { mutableIntStateOf(if (!isSleepTimerActive()) R.string.set_sleeptimer_label else R.string.sleep_timer_label) }
                    DropdownMenuItem(text = { Text(stringResource(sleeperRes)) }, onClick = { showSleepTimeDialog = true; expanded = false })
                    DropdownMenuItem(act = R.string.share_label, text = { Text(stringResource(R.string.share_label)) }, onClick = {
                        actPlayerId = vm.playerId
                        showShareDialog = true
                        expanded = false
                    })
                    if ((player?.audioTracks?.size?:0) > 1) DropdownMenuItem(act = R.string.audio_controls, text = { Text(stringResource(R.string.audio_controls)) }, onClick = {
                        actPlayerId = vm.playerId
                        showAudioControlDialog = true
                        expanded = false
                    })
                    DropdownMenuItem(act = R.string.visit_website_label, text = { Text(stringResource(R.string.visit_website_label)) }, onClick = {
                        when {
                            !episode.link.isNullOrBlank() -> episode.link
                            else -> episode.linkOrFeedlink
                        }?.let { openInSystemDefault(it) }
                        expanded = false
                    })
                }
            }
        }
    }

    @Composable
    fun VideoPlayer(vm: AVPlayerVM) {
        AndroidView(modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = true
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                }
            },
            update = { playerView -> playerView.player = theatres[vm.playerId].mPlayerFlow.value?.castPlayer },
            onRelease = { view -> view.player = null }
        )
    }

    @Composable
    fun DetailUI(vm: AVPlayerVM, modifier: Modifier) {
        val comboAction = remember { Combo() }
        comboAction.ActionOptions()
        val player_ by theatres[vm.playerId].mPlayerFlow.collectAsStateWithLifecycle()
        val player = player_
        val episode_ by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
        val episode = episode_ ?: return
        val client = remember(episode.id) { clientByEpisode(episode) }

        var showCaption by remember { mutableStateOf(false) }

        LaunchedEffect(showCaption, player?.status, showTransDialog, curMedia?.id, curMedia?.transcriptStartPos) {
            while (isActive && (showCaption || showTransDialog) && player?.isPlaying == true && curMedia != null) {
                val pos = player.getPosition() - curMedia.getCaptionStartPos()
                cueIndex = curMedia.captionIndexAt(pos.toLong()+500, cueIndex)
                delay(500.milliseconds)
            }
        }

        if (showAVChooser && player != null) player.streamsManager.StreamChanger(onDismiss = { showAVChooser = false}) { useVideo, useMuxed->
            appMainScope.launch {
                Logd(TAG) { "before restart episode ${episode.forceVideo}" }
                player.pause(false)
                player.playingMuxedVideo = useMuxed
                vm.forceVideo = useVideo
                player.clearFromCache(episode.id.toString())
                val media = if (vm.forceVideo) {
                    if (!episode.forceVideo) upsertBlk(episode) { it.forceVideo = true }
                    else episode
                } else null
                player.startPlaying(media)
            }
        }
        var showChooseRatingDialog by remember { mutableStateOf(false) }
        if (showChooseRatingDialog) ChooseRatingDialog(listOf(episode)) { showChooseRatingDialog = false }

        Column(modifier) {
            PlayerPage(vm, cueIndex, onTranscript = { showTransDialog = it }, modifier = Modifier.weight(1f), cast = { (context as? BaseActivity)?.CastIconButton() },
                video = if (playingVideo) ({ VideoPlayer(vm) }) else null) { close ->
                @Composable
                fun act(res: Int, onClick: () -> Unit) = DropdownMenuItem(act = res, text = { Text(stringResource(res)) }, onClick = { onClick(); close() })
                act(R.string.set_rating_label) { showChooseRatingDialog = true }
                act(R.string.combo_action) { comboAction.performAction(episode) }
                act(R.string.visit_website_label) { (episode.link?.ifBlank { null } ?: episode.linkOrFeedlink)?.let { openInSystemDefault(it) } }
                if (episode.captionCues.isNotEmpty()) {
                    act(R.string.kuchusen_transcript_from_here) {
                        val pos = player?.getPosition() ?: 0
                        appIOScope.launch { upsert(episode) { it.transcriptStartPos = pos } }
                        Logt(TAG, context.getString(R.string.kuchusen_transcript_offset, durationStringAdapt(pos)))
                    }
                    SkMenuToggle(stringResource(R.string.kuchusen_show_captions), showCaption, onChange = {
                        showCaption = it
                        if (!it) cueIndex = -1
                    }, icon = Icons.Rounded.Subtitles)
                }
                SkMenuDivider()
                if (client?.attributes?.hasSeparateAVs == true) {
                    if (playingVideo) act(R.string.kuchusen_audio_only) {
                        val media = upsertBlk(episode) { it.forceVideo = false }
                        vm.forceVideo = false
                        forcePlaybackReset = true
                        PlaybackStarter(media).shouldStreamThisTime(null).setAudioOnly().start()
                        player?.playingVideoFlow?.value = false
                    } else if (episode.mediaType == MediaType.VIDEO) act(R.string.kuchusen_play_video) {
                        val media = upsertBlk(episode) { it.forceVideo = true }
                        vm.forceVideo = true
                        forcePlaybackReset = true
                        PlaybackStarter(media).shouldStreamThisTime(null).start()
                        if (!isAutoController) player?.playingVideoFlow?.value = true
                    }
                }
                if (client?.attributes?.hasMultiQualities == true) act(R.string.change_stream) { showAVChooser = true }
                if ((player?.audioTracks?.size ?: 0) > 1) act(R.string.audio_controls) {
                    actPlayerId = vm.playerId
                    showAudioControlDialog = true
                }
                if (!episode.podcastIndexChapterUrl.isNullOrBlank() || (client != null && !episode.downloadUrl.isNullOrBlank())) act(R.string.refetch_chapters) {
                    appIOScope.launch {
                        val size = loadChapters(episode = episode, true)
                        Logt(TAG, context.getString(R.string.kuchusen_chapters_fetched, size))
                    }
                }
                act(R.string.clear_cache) { appMainScope.launch { player?.clearFromCache(episode.id.toString()) } }
                act(R.string.clear_all_cache) { appMainScope.launch { player?.clearFromCache(null) } }
            }
            if (showCaption) CaptionStrip(episode, player, cueIndex, Modifier.padding(horizontal = 16.dp))
        }
    }

    @Composable
    fun FullScreenVideoPlayer(vm: AVPlayerVM) {
        val context = LocalContext.current
        val view = LocalView.current
        DisposableEffect(Unit) {
            val activity = context.findActivity()
            Logd(TAG) { "FullScreenVideoPlayer activity: ${activity?.title}" }
            if (!isRotationEnabled) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            val window = activity?.window ?: return@DisposableEffect onDispose {}
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            onDispose {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
                if (!isRotationEnabled) activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = theatres[vm.playerId].mPlayerFlow.value?.castPlayer
                        useController = true
                        //                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    }
                },
                update = { playerView ->
                    playerView.player = theatres[vm.playerId].mPlayerFlow.value?.castPlayer
                    playerView.setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { visibility -> vm.showActionBar = visibility == View.VISIBLE })
                },
                onRelease = { playerView -> playerView.player = null }
            )
        }
//        Box(modifier = Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.showActionBar = !vm.showActionBar }) {
//            PlayerSurface(player = player?.castPlayer, modifier = Modifier.fillMaxSize(), surfaceType = SURFACE_TYPE_SURFACE_VIEW)
//        }
    }

//    Logd(TAG) { "landscape: ${vm.landscape}" }
    if (vm0.landscape && playingVideo && sheetState.value == SheetPos.Expanded) Box {
        FullScreenVideoPlayer(vms[actPlayerId])
        VideoToolBar(vms[actPlayerId], modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
    } else Box(modifier = Modifier.fillMaxWidth().then(if (sheetState.value == SheetPos.Partial) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else { Modifier.windowInsetsPadding(WindowInsets.systemBars) })) {
        // Over the full screen only the other of two players keeps its bar.
        val expanded = sheetState.value == SheetPos.Expanded
        if (expanded) DetailUI(vms[actPlayerId], Modifier.fillMaxSize().padding(bottom = if (theatresCount == 2) (PLAYER_BARS - PLAYER_BAR).dp else 0.dp))
        Column(Modifier.align(if (!expanded) Alignment.TopCenter else Alignment.BottomCenter).zIndex(1f)) {
            Logd(TAG) { "activeTheatres: $theatresCount playerMinHeight: $playerMinHeight sheetValue: ${sheetState.value}" }
            if (theatresCount == 2) {
                if (!expanded || actPlayerId != 1) PlayerUI(vms[1], Modifier)
                val sliderState = rememberSliderState(value = 0.5f)
                Slider(state = sliderState, onValueChange = { sliderState.value = it }, modifier = Modifier.padding(top = 2.dp).height(12.dp),
                    onValueChangeFinished = {
                        val value = sliderState.value
                        when {
                            value > 0.51 -> {
                                val v = ((1f - value) / 0.5f).pow(2)
                                player1?.setVolume(1f, 1f)
                                player0?.setVolume(v, v)
                            }
                            value < 0.49 -> {
                                val v = (value / 0.5f).pow(2)
                                player1?.setVolume(v, v)
                                player0?.setVolume(1f, 1f)
                            }
                            else -> {
                                player0?.setVolume(1f, 1f)
                                player1?.setVolume(1f, 1f)
                            }
                        }
                    })
            }
            if (!expanded || actPlayerId != 0) PlayerUI(vms[0], Modifier)
        }
    }
}
