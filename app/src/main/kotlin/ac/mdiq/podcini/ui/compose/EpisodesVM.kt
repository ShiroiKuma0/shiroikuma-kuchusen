package ac.mdiq.podcini.ui.compose

import androidx.compose.ui.zIndex
import ac.mdiq.podcini.ui.house.rememberRowMover
import ac.mdiq.podcini.ui.house.MoveHandle
import ac.mdiq.podcini.ui.house.EmptyNote
import ac.mdiq.podcini.ui.house.CardLook
import ac.mdiq.podcini.ui.house.EpisodeCard
import ac.mdiq.podcini.ui.house.SelectBar
import ac.mdiq.podcini.ui.sk.SkMenuDivider
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkRole
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material.icons.rounded.Topic
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.shared.getEntityId
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.sourcing.clientByEpisode
import ac.mdiq.podcini.sourcing.download.DownloadStatus
import ac.mdiq.podcini.sourcing.download.Downloader.Companion.downloadStatesFlow
import ac.mdiq.podcini.sourcing.download.EpisodeDLManager
import ac.mdiq.podcini.storage.database.addRemoteToMiscSyndicate
import ac.mdiq.podcini.storage.database.addToAssQueue
import ac.mdiq.podcini.storage.database.addToQueue
import ac.mdiq.podcini.storage.database.deleteEpisodesWarnLocalRepeat
import ac.mdiq.podcini.storage.database.inQueueEpisodeIdSet
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.smartRemoveFromQueues
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.PlayQueue
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.ui.actions.ActionButton
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.EpisodeAction
import ac.mdiq.podcini.ui.actions.NoAction
import ac.mdiq.podcini.ui.actions.SwipeActions
import ac.mdiq.podcini.ui.screens.FeedDetails
import ac.mdiq.podcini.ui.screens.FeedScreenMode
import ac.mdiq.podcini.ui.screens.handleBackSubScreens
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.utils.EventFlow
import ac.mdiq.podcini.utils.FlowEvent
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.NetworkUtils.mobileAllowEpisodeDownload
import ac.mdiq.podcini.utils.NetworkUtils.networkMonitor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TAG = "EpisodesVM"

var showSwipeActionsDialog by mutableStateOf(false)

@Composable
fun InforBar(swipeActions: SwipeActions?, content: @Composable (RowScope.()->Unit)) {
    Row {
        if (swipeActions != null) {
            Icon(imageVector = ImageVector.vectorResource(swipeActions.left.iconRes), tint = buttonColor, contentDescription = "left_action_icon", modifier = Modifier.width(24.dp).height(24.dp).clickable { showSwipeActionsDialog = true })
            Icon(imageVector = ImageVector.vectorResource(R.drawable.baseline_arrow_left_alt_24), tint = textColor, contentDescription = "left_arrow", modifier = Modifier.width(24.dp).height(24.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
        content()
        Spacer(modifier = Modifier.weight(1f))
        if (swipeActions != null) {
            Icon(imageVector = ImageVector.vectorResource(R.drawable.baseline_arrow_right_alt_24), tint = textColor, contentDescription = "right_arrow", modifier = Modifier.width(24.dp).height(24.dp))
            Icon(imageVector = ImageVector.vectorResource(swipeActions.right.iconRes), tint = buttonColor, contentDescription = "right_action_icon", modifier = Modifier.width(24.dp).height(24.dp).clickable { showSwipeActionsDialog = true })
        }
    }
}

enum class LayoutMode(val code: Int) {
    Normal(0), WideImage(1), FeedTitle(2);
}

enum class StatusRowMode {
    Normal, Comment, Tags, Todos;
}

@Composable
fun EpisodeLazyColumn(episodes: List<Episode>, feed: Feed? = null, isExternal: Boolean = false, curQueue: PlayQueue? = null,
                      lazyListState: LazyListState = rememberLazyListState(), scrollToOnStart: Int = -1,
                      layoutMode: Int = LayoutMode.Normal.code,
                      showCoverImage: Boolean = true, forceFeedImage: Boolean = false,
                      statusRowMode: StatusRowMode = StatusRowMode.Normal,
                      swipeActions: SwipeActions? = null,
                      refreshCB: (()->Unit)? = null, selectModeCB: ((Boolean)->Unit)? = null,
                      showActionButtons: Boolean = true, preferSingleAction: Boolean = false,
                      actionButtonType: ButtonTypes? = null, actionButtonCB: ((Episode, ButtonTypes)->Unit)? = null,
                      emptyText: String = stringResource(R.string.list_is_empty), onMoved: ((List<Episode>)->Unit)? = null) {

    var selectMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<Episode>() }
    val scope = rememberCoroutineScope()
    var longPressIndex by remember { mutableIntStateOf(-1) }
    val context by rememberUpdatedState(LocalContext.current)
    val localTime = remember { nowInMillis() }

    fun multiSelectCB(index: Int, aboveOrBelow: Int): List<Episode> {
        return when (aboveOrBelow) {
            0 -> episodes
            -1 -> if (index < episodes.size) episodes.subList(0, index+1) else episodes
            1 -> if (index < episodes.size) episodes.subList(index, episodes.size) else episodes
            else -> listOf()
        }
    }

    var leftSwipeCB: ((Episode)->Unit)? = null
    var rightSwipeCB: ((Episode)->Unit)? = null
    val leftActionState = remember { mutableStateOf<EpisodeAction>(NoAction()) }
    val rightActionState = remember { mutableStateOf<EpisodeAction>(NoAction()) }
    if (swipeActions != null) {
        leftActionState.value = swipeActions.left
        rightActionState.value = swipeActions.right
        leftSwipeCB = {
            if (leftActionState.value is NoAction) showSwipeActionsDialog = true
            else leftActionState.value.performAction(it)
        }
        rightSwipeCB = {
            if (rightActionState.value is NoAction) showSwipeActionsDialog = true
            else rightActionState.value.performAction(it)
        }
        if (showSwipeActionsDialog) swipeActions.SwipeActionsSettingDialog(onDismiss = { showSwipeActionsDialog = false })
    }

    var showChooseRatingDialog by remember { mutableStateOf(false) }
    var showAddCommentDialog by remember { mutableStateOf(false) }
    var showEditTagsDialog by remember { mutableStateOf(false) }
    var showIgnoreDialog by remember { mutableStateOf(false) }
    var futureState by remember { mutableStateOf(EpisodeState.UNSPECIFIED) }
    var showPlayStateDialog by remember { mutableStateOf(false) }
    var showPutToQueueDialog by remember { mutableStateOf(false) }
    var showShelveDialog by remember { mutableStateOf(false) }
    var showMulticastDialog by remember { mutableStateOf(false) }
    var showEraseDialog by remember { mutableStateOf(false) }
    var showDeleteCaptionsDialog by remember { mutableStateOf(false) }
    val clientEpisodes = remember { mutableListOf<Episode>() }
    var showAddEpisodesDialog by remember { mutableStateOf(false) }

    @Composable
    fun OpenDialogs() {
        if (showAddEpisodesDialog) ConfirmAddToFeed(onDismiss = { showAddEpisodesDialog = false }) { toFeed->
            val existing = toFeed.episodes
            for (episode in clientEpisodes) {
                if (existing.firstOrNull { it.identifyingValue == episode.identifyingValue } != null) continue
                Logd(TAG) { "addToFeed adding new episode: ${episode.title}" }
                episode.id = getEntityId()
                episode.feedId = toFeed.id
                appIOScope.launch { upsert(episode) {} }
            }
            EventFlow.postStickyEvent(FlowEvent.FeedUpdatingEvent(false))
        }
        if (showChooseRatingDialog) ChooseRatingDialog(selected) { showChooseRatingDialog = false }
        if (showAddCommentDialog) {
            val editCommentText = rememberTextFieldState(initialText = "")
            CommentEditingDialog(textState = editCommentText, autoSave = false, onDismiss = { showAddCommentDialog = false },
                onSave = { for (e in selected) upsert(e) { it.addComment(editCommentText.text.toString()) } })
        }
        if (showEditTagsDialog) TagSettingDialog(TagType.Episode, setOf(), multiples = true, onDismiss = { showEditTagsDialog = false }) { tags ->
            appIOScope.launch { for (e in selected) upsert(e) { it.tags.addAll(tags) }  }
        }
        if (showPlayStateDialog) PlayStateDialog(selected, onDismiss = { showPlayStateDialog = false }, futureCB = { futureState = it }, ignoreCB = { showIgnoreDialog = true })
        if (showPutToQueueDialog) PutToQueueDialog(selected) { showPutToQueueDialog = false }
        if (showShelveDialog) ShelveDialog(selected) { showShelveDialog = false }
        if (showMulticastDialog) MulticastDialog(selected) { showMulticastDialog = false }

        if (showEraseDialog && feed != null) EraseEpisodesDialog(selected, feed, onDismiss = { showEraseDialog = false })
        if (showDeleteCaptionsDialog) DeleteCaptionsDialog(selected, onDismiss = { showDeleteCaptionsDialog = false })

        if (showIgnoreDialog) IgnoreEpisodesDialog(selected, onDismiss = { showIgnoreDialog = false })
        if (futureState in listOf(EpisodeState.AGAIN, EpisodeState.FOREVER, EpisodeState.LATER)) FutureStateDialog(selected, futureState, onDismiss = { futureState = EpisodeState.UNSPECIFIED })
    }

    OpenDialogs()

    DisposableEffect(episodeForInfo) {
        if (episodeForInfo != null) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }
    BackHandler(enabled = handleBackSubScreens.contains(TAG)) {
        Logd(TAG) { "BackHandler" }
        episodeForInfo = null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            Logd(TAG) { "LifecycleEventObserver: $event" }
            when (event) {
                Lifecycle.Event.ON_START -> {}
                Lifecycle.Event.ON_STOP -> {}
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    @Composable
    fun BoxScope.TheLazyList() {
        LaunchedEffect(episodes.size, scrollToOnStart) {
            val lifecycleState = lifecycleOwner.lifecycle.currentState
            Logd(TAG) { "LaunchedEffect(scrollToOnStart) ${episodes.size} $scrollToOnStart ${lazyListState.firstVisibleItemIndex} $lifecycleState" }
            if (episodes.size > 5 && lifecycleState >= Lifecycle.State.RESUMED && scrollToOnStart >= 0) lazyListState.scrollToItem(scrollToOnStart)
        }

        val swipeVelocityThreshold = 1500f
        val swipeDistanceThreshold = with(LocalDensity.current) { 100.dp.toPx() }
        val useFeedImage = remember(feed?.useEpisodeImage) { feed?.useFeedImage() == true }

        val downloadStates by downloadStatesFlow.collectAsStateWithLifecycle()
        val player0 by theatres[0].mPlayerFlow.collectAsStateWithLifecycle()
        val player1 by theatres[1].mPlayerFlow.collectAsStateWithLifecycle()
        val playWhenReady0 by player0?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
        val playWhenReady1 by player1?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
        val curMedia0 by player0?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
        val curMedia1 by player1?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }

        //        Logd(TAG) { "outside of LazyColumn" }
        if (episodes.isEmpty()) Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) { EmptyNote(emptyText) }
        else {
            // A list that is put in order by hand shows its episodes as they are carried.
            val mover = if (onMoved != null) rememberRowMover(lazyListState, episodes) else null
            LazyColumn(state = lazyListState, modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(items = mover?.rows ?: episodes, key = { it.id }) { episode_ ->
                    val episode by rememberUpdatedState(episode_)
                    val actionButton by remember(episode.id, preferSingleAction) {
                        mutableStateOf(when {
                            preferSingleAction -> ActionButton(episode, feed = feed, preferSingle = preferSingleAction)
                            actionButtonType != null -> ActionButton(episode, feed = feed, typeInit = actionButtonType)
                            else -> ActionButton(episode)
                        })
                    }
                    var showAltActionsDialog by remember(episode.id) { mutableStateOf(false) }
                    var isSelected by remember(episode.id, selectMode, selected.size) { mutableStateOf(selectMode && episode in selected) }
                    fun toggleSelected(e: Episode) {
                        isSelected = !isSelected
                        if (isSelected) selected.add(e)
                        else selected.remove(e)
                    }

                    val velocityTracker = remember { VelocityTracker() }
                    val offsetX = remember(episode.id) { Animatable(0f) }

                    val carried = mover != null && mover.held == episode.id
                    Box(modifier = Modifier.zIndex(if (carried) 1f else 0f).fillMaxWidth().pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onHorizontalDrag = { change, dragAmount -> //                            Logd(TAG) { "detectHorizontalDragGestures onHorizontalDrag $dragAmount" }
                                if (abs(dragAmount) > 4) {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                                }
                            },
                            onDragEnd = { //                            Logd(TAG) { "detectHorizontalDragGestures onDragEnd" }
                                scope.launch {
                                    val velocity = velocityTracker.calculateVelocity().x
                                    val distance = offsetX.value //                                Logd(TAG) { "detectHorizontalDragGestures velocity: $velocity distance: $distance" }
                                    val shouldSwipe = abs(distance) > swipeDistanceThreshold && abs(velocity) > swipeVelocityThreshold
                                    if (shouldSwipe) {
                                        if (distance > 0) rightSwipeCB?.invoke(episode)
                                        else leftSwipeCB?.invoke(episode)
                                    }
                                    offsetX.animateTo(targetValue = 0f, animationSpec = tween(300))
                                }
                            },
                        )
                    }.graphicsLayer { translationX = offsetX.value; if (carried) translationY = mover?.shift ?: 0f }) {
                        val dlStats = downloadStates[episode.downloadUrl]
                        if (showActionButtons) {
                            if (dlStats != null) {
                                actionButton.processing.intValue = -1
                                if (dlStats is DownloadStatus.Running) {
                                    actionButton.type = ButtonTypes.CANCEL
                                    actionButton.processing.intValue = dlStats.progress
                                }
                            }
                            LaunchedEffect(episode.fileUrl) { actionButton.update(episode) }
                            LaunchedEffect(playWhenReady0, curMedia0?.id, playWhenReady1, curMedia1?.id, actionButton.speaking) {
                                when {
                                    episode.id == curMedia0?.id -> {
                                        if (playWhenReady0) actionButton.type = ButtonTypes.PAUSE
                                        else actionButton.update(episode)
                                    }
                                    episode.id == curMedia1?.id -> {
                                        if (playWhenReady1) actionButton.type = ButtonTypes.PAUSE
                                        else actionButton.update(episode)
                                    }
                                    actionButton.speaking.value -> actionButton.type = ButtonTypes.PAUSE
                                    actionButton.type == ButtonTypes.PAUSE -> actionButton.update(episode)
                                }
                            }
                            if (showAltActionsDialog) actionButton.AltActionsDialog(isExternal, onDismiss = { showAltActionsDialog = false })
                        }
                        EpisodeCard(
                            episode, CardLook(layoutMode, statusRowMode, cover = showCoverImage && (feed == null || !useFeedImage), feedCover = forceFeedImage, button = showActionButtons),
                            now = episode.id == curMedia0?.id || episode.id == curMedia1?.id, playing = actionButton.type == ButtonTypes.PAUSE, selected = isSelected, action = actionButton,
                            onOpen = {
                                if (selectMode) toggleSelected(episode)
                                else episodeForInfo = episode
                            },
                            onHold = {
                                selectMode = !selectMode
                                selectModeCB?.invoke(selectMode)
                                isSelected = selectMode
                                selected.clear()
                                if (selectMode) {
                                    selected.add(episode)
                                    longPressIndex = episodes.indexOfFirst { it.id == episode.id }
                                } else longPressIndex = -1
                            },
                            onCover = {
                                when {
                                    selectMode -> toggleSelected(episode)
                                    feed == null && episode.feed != null && !episode.feed!!.isSynthetic() -> navTo(FeedDetails(feedId = episode.feed!!.id, modeName = FeedScreenMode.Info.name))
                                    else -> episodeForInfo = episode
                                }
                            },
                            onAction = {
                                val actType = actionButton.type
                                actionButton.onClick()
                                actionButtonCB?.invoke(episode, actType)
                            },
                            onAltActions = { showAltActionsDialog = true },
                            lead = if (mover != null && !selectMode) { { MoveHandle(mover, episode.id) { onMoved?.invoke(it) } } } else null,
                        )
                    }
                }
            }
            if (selectMode) {
                var areDownloadable by remember { mutableStateOf(false) }
                var areDeletable by remember { mutableStateOf(false) }
                var areInAnyQueue by remember { mutableStateOf(false) }
                var canAddToAssQueue by remember { mutableStateOf(false) }
                var canAddToActQueue by remember { mutableStateOf(false) }
                var haveCaptions by remember { mutableStateOf(false) }
                val isdInQueues = remember { inQueueEpisodeIdSet() }
                LaunchedEffect(selected.size) {
                    areDownloadable = false
                    areDeletable = false
                    areInAnyQueue = false
                    haveCaptions = false
                    canAddToAssQueue = false
                    canAddToActQueue = false
                    for (e in selected) {
                        val f = e.feed
                        if (!e.fileUrl.isNullOrBlank()) areDeletable = true
                        if (e.id in isdInQueues) areInAnyQueue = true
                        if (e.captionCues.isNotEmpty()) haveCaptions = true
                        if (!actQueueFlow.value.contains(e)) canAddToActQueue = true
                        val assQ = f?.queue
                        if (assQ != null && !assQ.contains(e)) canAddToAssQueue = true
                        val client = clientByEpisode(e)
                        if (e.fileUrl.isNullOrBlank() && f?.isLocal != true && (client == null || client.supportDownload)) areDownloadable = true
                        if (areDownloadable && areDeletable && areInAnyQueue && haveCaptions && canAddToAssQueue && canAddToActQueue) break
                    }
                }
                fun leave() {
                    selectMode = false
                    selectModeCB?.invoke(false)
                }
                SelectBar(selected.size, episodes.size, Modifier.align(Alignment.TopCenter),
                    onAbove = {
                        selected.clear()
                        val eList = multiSelectCB(longPressIndex, -1)
                        if (eList.isEmpty()) for (i in 0..longPressIndex) selected.add(episodes[i])
                        else selected.addAll(eList)
                    },
                    onBelow = {
                        selected.clear()
                        val eList = multiSelectCB(longPressIndex, 1)
                        if (eList.isEmpty()) for (i in longPressIndex..<episodes.size) selected.add(episodes[i])
                        else selected.addAll(eList)
                    },
                    onAll = {
                        if (selected.size != episodes.size) {
                            selected.clear()
                            val eList = multiSelectCB(longPressIndex, 0)
                            if (eList.isEmpty()) for (e in episodes) selected.add(e)
                            else selected.addAll(eList)
                        } else {
                            selected.clear()
                            longPressIndex = -1
                        }
                    },
                    onClose = {
                        selected.clear()
                        longPressIndex = -1
                        selectMode = false
                        selectModeCB?.invoke(false)
                    }) { close ->
                    @Composable
                    fun act(res: Int, icon: ImageVector, tint: SkRole, opens: Boolean = false, destructive: Boolean = false, onClick: () -> Unit) =
                        SkMenuItem(stringResource(res), icon = icon, tint = tint, opens = opens, destructive = destructive, onClick = { onClick(); close() })
                    if (isExternal) act(R.string.reserve_episodes, Icons.Rounded.AddCircle, SkRole.ICON_CALL) {
                        leave()
                        appIOScope.launch {
                            clientEpisodes.clear()
                            for (e in selected) {
                                val client = clientByEpisode(e)
                                if (client != null) {
                                    e.feedType = client.attributes?.feedType
                                    clientEpisodes.add(e)
                                } else addRemoteToMiscSyndicate(e)
                            }
                            if (clientEpisodes.isNotEmpty()) showAddEpisodesDialog = true
                        }
                    } else {
                        act(R.string.set_play_state_label, Icons.Rounded.DoneAll, SkRole.ICON_CALL, opens = true) { showPlayStateDialog = true; leave() }
                        act(R.string.set_rating_label, Icons.Rounded.Star, SkRole.ICON_VIEW, opens = true) { leave(); showChooseRatingDialog = true }
                        act(R.string.edit_tags, Icons.AutoMirrored.Rounded.Label, SkRole.ICON_CONTACT, opens = true) { leave(); showEditTagsDialog = true }
                        act(R.string.add_comments, Icons.AutoMirrored.Rounded.Comment, SkRole.ICON_MESSAGE, opens = true) { leave(); showAddCommentDialog = true }
                        if (selected.size > 1) act(R.string.set_related, Icons.Rounded.Hub, SkRole.ICON_CONTACT) {
                            leave()
                            appIOScope.launch {
                                realm.write {
                                    val selected_ = query(Episode::class, "id IN $0", selected.map { it.id }.toList()).find()
                                    for (e in selected_) for (e1 in selected_) {
                                        if (e.id == e1.id) continue
                                        e.related.add(e1)
                                    }
                                }
                            }
                        }
                        SkMenuDivider()
                        if (areDownloadable) act(R.string.download_label, Icons.Rounded.Download, SkRole.ICON_CALL) {
                            leave()
                            if (mobileAllowEpisodeDownload || !networkMonitor.isNetworkRestricted) EpisodeDLManager.manager.downloadNow(selected, true)
                            else {
                                confirm(title = context.getString(R.string.confirm_mobile_download_dialog_title), message = context.getString(if (networkMonitor.isNetworkRestricted && networkMonitor.isVpnOverWifi) R.string.confirm_mobile_download_dialog_message_vpn else R.string.confirm_mobile_download_dialog_message), confirmRes = R.string.confirm_mobile_download_dialog_download_later, cancelRes = R.string.cancel_label, neutralRes = R.string.confirm_mobile_download_dialog_allow_this_time, onConfirm = { EpisodeDLManager.manager.download(selected) }, onNeutral = { EpisodeDLManager.manager.downloadNow(selected, true) })
                            }
                        }
                        if (canAddToAssQueue) act(R.string.add_to_associated_queue, Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.ICON_MESSAGE) { leave(); appIOScope.launch { selected.forEach { addToAssQueue(listOf(it)) } } }
                        if (canAddToActQueue) act(R.string.add_to_active_queue, Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.ICON_MESSAGE) { leave(); appIOScope.launch { addToQueue(selected, actQueueFlow.value) } }
                        act(R.string.add_to_queue, Icons.AutoMirrored.Rounded.PlaylistAdd, SkRole.ICON_MESSAGE, opens = true) { leave(); showPutToQueueDialog = true }
                        act(R.string.shelve_label, Icons.Rounded.Topic, SkRole.ICON_VIEW, opens = true) { leave(); showShelveDialog = true }
                        act(R.string.multicast_to_devices, Icons.Rounded.DevicesOther, SkRole.ICON_SHARE, opens = true) { leave(); showMulticastDialog = true }
                        SkMenuDivider()
                        if (areInAnyQueue) act(R.string.remove_from_all_queues, Icons.Rounded.PlaylistRemove, SkRole.ICON_BLOCK) { leave(); appIOScope.launch { for (e in selected) smartRemoveFromQueues(e) } }
                        if (curQueue != null) act(R.string.remove_from_cur_queue, Icons.Rounded.PlaylistRemove, SkRole.ICON_BLOCK) { leave(); appIOScope.launch { for (e in selected) smartRemoveFromQueues(e, listOf(curQueue)) } }
                        if (areDeletable) act(R.string.delete_episode_media, Icons.Rounded.Delete, SkRole.ICON_DELETE, destructive = true) {
                            leave()
                            appIOScope.launch {
                                realm.write {
                                    for (e_ in selected) {
                                        val e = findLatest(e_)
                                        if (e == null || (!e.downloaded && e.feed?.isLocal != true)) continue
                                        val almostEnded = e.hasAlmostEnded()
                                        if (almostEnded) {
                                            if (e.playState < EpisodeState.PLAYED.code) e.setPlayState(EpisodeState.PLAYED)
                                            e.playbackCompletionTime = nowInMillis()
                                        }
                                    }
                                }
                                deleteEpisodesWarnLocalRepeat(selected)
                            }
                        }
                        if (haveCaptions) act(R.string.delete_captions, Icons.Rounded.SubtitlesOff, SkRole.ICON_DELETE, opens = true, destructive = true) { leave(); showDeleteCaptionsDialog = true }
                        if (feed != null) act(R.string.erase_episodes, Icons.Rounded.DeleteForever, SkRole.ICON_DELETE, opens = true, destructive = true) { leave(); showEraseDialog = true }
                    }
                }
            }
        }
    }

    if (refreshCB != null) {
        var refreshing by remember { mutableStateOf(false) }
        PullToRefreshBox(modifier = Modifier.fillMaxSize(), isRefreshing = refreshing, indicator = {}, onRefresh = {
            refreshing = true
            refreshCB.invoke()
            refreshing = false
        }) { TheLazyList() }
    } else Box { TheLazyList() }
}
