package ac.mdiq.podcini.ui.compose

import ac.mdiq.podcini.ui.house.SettingSwitch
import ac.mdiq.podcini.ui.house.words
import ac.mdiq.podcini.ui.sk.SkDialog
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.TravelExplore
import ac.mdiq.podcini.ui.house.PodcastCard
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.house.episodesWords
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.house.word
import ac.mdiq.podcini.ui.sk.SkGreen
import ac.mdiq.podcini.ui.sk.SkGray
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.config.settings.OpmlTransporter
import ac.mdiq.podcini.shared.EpisodeIPC
import ac.mdiq.podcini.shared.FeedSearchResult
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.sourcing.EPISODE_BATCH_SIZE
import ac.mdiq.podcini.sourcing.clientBySearcher
import ac.mdiq.podcini.sourcing.feed.FeedBuilder
import ac.mdiq.podcini.sourcing.feed.Updater.Companion.updateFeedFull
import ac.mdiq.podcini.sourcing.feed.subscribe
import ac.mdiq.podcini.sourcing.listenForUDPBroadcasts
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.createSynthetic
import ac.mdiq.podcini.storage.database.deleteFeed
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.Feed.Companion.EPISODES_LIMIT
import ac.mdiq.podcini.storage.model.SubscriptionLog
import ac.mdiq.podcini.storage.model.SubscriptionLog.Companion.feedLogsMap
import ac.mdiq.podcini.storage.model.SubscriptionLog.Companion.takeCodePoints
import ac.mdiq.podcini.storage.model.Volume
import ac.mdiq.podcini.storage.specs.FeedType
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.storage.specs.VideoMode
import ac.mdiq.podcini.ui.screens.FeedDetails
import ac.mdiq.podcini.ui.screens.OnlineFeed
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logs
import ac.mdiq.podcini.utils.NetworkUtils.imageLoader
import ac.mdiq.podcini.utils.formatLargeInteger
import ac.mdiq.podcini.utils.formatWithGrouping
import ac.mdiq.podcini.utils.fullDateTimeString
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import ac.mdiq.podcini.ui.sk.m3.AlertDialog
import ac.mdiq.podcini.ui.sk.m3.Button
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import ac.mdiq.podcini.ui.sk.m3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

var feedOperationText by mutableStateOf("")

@Composable
fun ChooseRatingDialog(selected: List<Feed>, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(8.dp)) {
            for (rating in Rating.entries.reversed()) SkMenuItem(stringResource(rating.word()), icon = ImageVector.vectorResource(id = rating.res), tint = SkRole.PODCAST_RATE_ICON, onClick = {
                appIOScope.launch { for (item in selected) upsert(item) { it.rating = rating.code } }
                onDismiss()
            })
        }
    }
}

@Composable
fun RemoveFeedDialog(feeds: List<Feed>, onDismiss: () -> Unit, callback: ()->Unit) {
    val message = if (feeds.size == 1) {
        if (feeds[0].isLocal) stringResource(R.string.feed_delete_confirmation_local_msg, feeds[0].title?:"No title")
        else stringResource(R.string.feed_delete_confirmation_msg, feeds[0].title?:"No title")
    } else stringResource(R.string.feed_delete_confirmation_msg_batch)
    CommonDialogWide(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message)
            var saveImportant by remember { mutableStateOf(true) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = saveImportant, onCheckedChange = { saveImportant = it })
                Text(text = stringResource(R.string.shelve_important), style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.padding(start = 10.dp))
            }
            Text(stringResource(R.string.reason_to_delete_msg))
            val textState = rememberTextFieldState(initialText = "")
            BasicTextField(state = textState, textStyle = TextStyle(fontSize = 16.sp, color = textColor), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).height(100.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
            val reasonText = stringResource(R.string.reason_to_remove)
            Button(onClick = {
                appIOScope.launch {
                    try {
                        for (f in feeds) {
                            if (!f.isSynthetic()) {
                                val sLog = SubscriptionLog(f.id, f.title ?: "", f.downloadUrl ?: "", f.link ?: "", SubscriptionLog.Type.Feed.name)
                                upsert(sLog) {
                                    it.rating = f.rating
                                    it.description = f.description?.takeCodePoints(100).orEmpty()
                                    it.comment = if (f.comment.isBlank()) "" else (f.comment + "\n")
                                    it.comment += fullDateTimeString() + "\n$reasonText:\n" + textState.text
                                    it.cancelDate = nowInMillis()
                                }
                            }
                            val preserve = saveImportant && f.worthyEpisodes.isNotEmpty()
                            deleteFeed(f.id, preserve)
                        }
                        feedLogsMap = null
                    } catch (e: Throwable) { Logs("RemoveFeedDialog", e) }
                }
                callback()
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun OnlineFeedItem(result: FeedSearchResult, log: SubscriptionLog? = null) {
    val TAG = "OnlineFeedItem"
    val context = LocalContext.current
    val showSubscribeDialog = remember { mutableStateOf(false) }
    suspend fun subscribeFeed(result: FeedSearchResult) {
        val url = result.feedUrl ?: return
        val client = clientBySearcher(result.source)
        if (client != null) {
            val fipc = client.withProvider { it.buildFeed(url, 0) }
            if (fipc != null) {
                val eList = mutableListOf<EpisodeIPC>()
                var episodes = client.withProvider { it.getEpisodes(EPISODE_BATCH_SIZE, 0L) }?: listOf()
                while (episodes.isNotEmpty()) {
                    eList.addAll(episodes)
                    Logd(TAG) { "subscribeFeed eList: ${eList.size}" }
                    if (eList.size > EPISODES_LIMIT || episodes.size < EPISODE_BATCH_SIZE) break
                    episodes = client.withProvider { it.getEpisodes(EPISODE_BATCH_SIZE, 0L) } ?: listOf()
                }
                fipc.episodes = eList
                subscribe(fipc)
            } else Loge(TAG, "Subscribe feed failed")
        } else {
            val fbb = FeedBuilder { message, details -> Loge("OnineFeedItem", "Subscribe error: $message \n $details") }
            fbb.buildPodcast(url, "", "") { feed, _ -> subscribe(feed) }
        }
    }
    if (showSubscribeDialog.value) CommonPopupCard(onDismiss = { showSubscribeDialog.value = false }) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.Center) {
            Text(stringResource(R.string.kuchusen_subscribe_to, result.title), color = textColor, modifier = Modifier.padding(bottom = 10.dp))
            Button(onClick = {
                appIOScope.launch { subscribeFeed(result) }
                showSubscribeDialog.value = false
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }

    val facts = listOfNotNull(result.source.takeIf { it.isNotBlank() }, result.count?.takeIf { it > 0 }?.let { episodesWords(it) }, result.update, if (result.subscriberCount > 0) stringResource(R.string.kuchusen_subscribers, formatLargeInteger(result.subscriberCount)) else null)
    // On the cover: already among the podcasts, or once removed from them.
    PodcastCard(
        result.imageUrl, result.title, result.author?.trim(), facts.joinToString(" · "), lineIcon = Icons.Rounded.TravelExplore,
        mark = if (result.feedId > 0) Icons.Rounded.Check else if (log != null) Icons.Rounded.Close else null, markTint = if (result.feedId > 0) SkRole.STATE_GOOD else SkRole.WARNING,
        onLongClick = { showSubscribeDialog.value = true },
    ) {
        if (result.feedUrl != null) {
            Logd(TAG) { "feed.feedId: ${result.feedId}" }
            if (result.feedId > 0) navTo(FeedDetails(feedId = result.feedId))
            else navTo(OnlineFeed(url = result.feedUrl!!, source = result.source))
        }
    }
}

@Composable
fun AmendSyntheticFeed(feed_: Feed? = null, feedType: String? = null, name_: String? = null, volume: Volume? = null, onDismiss: () -> Unit, cb: (Feed)->Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(stringResource(R.string.rename_feed), color = textColor, style = MaterialTheme.typography.bodyLarge)
        val name = rememberTextFieldState(initialText = feed_?.title ?: name_ ?: "")
        TextField(state = name,  lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField(), label = { Text(stringResource(R.string.new_name)) })
        var hasVideo by remember { mutableStateOf(true) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = hasVideo, onCheckedChange = { hasVideo = it })
            Text(text = stringResource(R.string.has_video), style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.padding(start = 10.dp))
        }
        HorizontalDivider(modifier = Modifier.fillMaxWidth(), thickness = DividerDefaults.Thickness, color = MaterialTheme.colorScheme.outlineVariant)
        var showFeedType by remember { mutableStateOf(false) }
        var feedType by remember { mutableStateOf(FeedType.fromName(feed_?.type ?: feedType)) }
        Text(text = stringResource(R.string.synthetic_feed_type_sum), style = MaterialTheme.typography.labelSmall, color = textColor)
        Row(modifier = Modifier.padding(top = 10.dp)) {
            SkPill(stringResource(R.string.pref_feed_type), opens = true) { showFeedType = !showFeedType }
            Text(text = feedType?.name?:"null", style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.padding(start = 10.dp))
        }
        if (showFeedType) for (type in FeedType.entries + listOf(null)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = type == feedType, onCheckedChange = { feedType = type })
                Text(text = type?.name?:"null", style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.padding(start = 10.dp))
            }
        }
        Row(Modifier.padding(top = 10.dp)) {
            Button({ onDismiss() }) { Text(stringResource(R.string.cancel_label)) }
            Spacer(Modifier.weight(1f))
            if (name.text.isNotBlank()) Button({
                var feed = feed_ ?: createSynthetic(0, name.text.toString(), hasVideo)
                feed = upsertBlk(feed) {
                    it.type = feedType?.name
                    if (hasVideo) it.videoModePolicy = VideoMode.WINDOW
                    if (volume != null) it.volumeId = volume.id
                    if (feed_ != null) it.customTitle = if (name.text.toString() == it.eigenTitle) null else name.text.toString()
                }
                cb(feed)
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun OpmlImportSelectionDialog(readElements: List<OpmlTransporter.OpmlElement>, onDismiss: () -> Unit) {
    val selectedItems = remember {  mutableStateMapOf<Int, Boolean>() }
    AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { onDismiss() },
        title = { Text(stringResource(R.string.kuchusen_import_opml)) },
        text = {
            var isSelectAllChecked by remember { mutableStateOf(false) }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.kuchusen_select_all), modifier = Modifier.weight(1f))
                    Checkbox(checked = isSelectAllChecked, onCheckedChange = { isChecked ->
                        isSelectAllChecked = isChecked
                        readElements.forEachIndexed { index, _ -> selectedItems[index] = isChecked }
                    })
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(readElements) { index, item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(text = item.text?:"", modifier = Modifier.weight(1f))
                            Checkbox(checked = selectedItems[index] == true, onCheckedChange = { checked -> selectedItems[index] = checked })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                Logd("OpmlImportSelectionDialog") { "checked: $selectedItems" }
                appIOScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            if (readElements.isNotEmpty()) {
                                for (i in selectedItems.keys) {
                                    if (selectedItems[i] != true) continue
                                    val element = readElements[i]
                                    val feed = Feed(element.xmlUrl, null, if (element.text != null) element.text else "Unknown podcast")
                                    feed.episodes.clear()   // TODO: this doesn't do anything
                                    updateFeedFull(feed, removeUnlistedItems = false)
                                }
                            }
                        }
                    } catch (e: Throwable) { Logs("OpmlImportSelectionDialog", e) }
                }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        },
        dismissButton = { Button(onClick = { onDismiss() }) { Text(stringResource(R.string.kuchusen_close)) } }
    )
}

@Composable
fun VideoModeDialog(initMode: VideoMode?, isDemuxed: Boolean? = null, muxed: Boolean = false, onDismiss: () -> Unit, callback: (VideoMode, Boolean) -> Unit) {
    var mode by remember { mutableStateOf(initMode ?: VideoMode.DEFAULT) }
    var useMuxed by remember { mutableStateOf(muxed) }
    SkDialog(onDismiss, stringResource(R.string.video_mode), Icons.Rounded.Videocam, buttons = {
        SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
        SkPill(stringResource(R.string.kuchusen_save), main = true) { callback(mode, useMuxed); onDismiss() }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in VideoMode.entries) if (m != VideoMode.AUDIO_ONLY || isDemuxed == true) SkPill(m.words(), Modifier.fillMaxWidth(), main = m == mode, fillWidth = true) { mode = m }
            if (isDemuxed != false && mode != VideoMode.AUDIO_ONLY) SettingSwitch(stringResource(R.string.pref_muxed_video), stringResource(R.string.pref_muxed_video_sum), Icons.Rounded.Videocam, SkRole.ICON_SHARE, useMuxed) { useMuxed = it }
        }
    }
}

@Composable
fun AssociatedFeedsGrid(feedsAssociated: List<Feed>) {
    val TAG = "AssociatedFeedsGrid"
    val context = LocalContext.current
    LazyVerticalGrid(state = rememberLazyGridState(), columns = GridCells.Adaptive(80.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(start = 12.dp, top = 16.dp, end = 12.dp, bottom = 16.dp)) {
        items(feedsAssociated, key = {it.id}) { feed ->
            Box(Modifier.fillMaxSize()) {
                AsyncImage(model = ImageRequest.Builder(context).data(feed.images.firstOrNull()?.href).memoryCachePolicy(CachePolicy.ENABLED).build(), imageLoader = imageLoader, placeholder = painterResource(R.drawable.ic_launcher_foreground), error = painterResource(R.drawable.ic_launcher_foreground), contentDescription = "coverImage", colorFilter = if (!feed.inNormalVolume) ColorFilter.tint(color = SkGray.copy(alpha = 0.5f), blendMode = BlendMode.SrcAtop) else null,
                    modifier = Modifier.height(100.dp).aspectRatio(1f).combinedClickable(
                        onClick = { navTo(FeedDetails(feedId = feed.id)) },
                        onLongClick = { Logd(TAG) { "long clicked: ${feed.title}" } }))
                val numEpisodes = remember(feed.episodesCount) { formatWithGrouping(feed.episodesCount.toLong()) }
                Text(numEpisodes, color = SkGreen, modifier = Modifier.background(SkGray).align(Alignment.TopEnd))
                if (feed.rating != Rating.UNRATED.code) Icon(imageVector = ImageVector.vectorResource(Rating.fromCode(feed.rating).res), tint = buttonColor, contentDescription = "rating", modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow).align(Alignment.CenterStart))
            }
        }
    }
}

@Composable
fun SendToDevice(onDismiss: ()->Unit, cb: (String, Int, Boolean, String)->Job?) {
    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    var host by remember { mutableStateOf("") }
    var port by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var uid by remember { mutableStateOf("") }
    val udpPort = rememberTextFieldState(initialText = appAttribs.udpPort.toString())
    var sendJob by remember { mutableStateOf<Job?>(null) }
    var portN by remember { mutableIntStateOf(udpPort.text.toString().toIntOrNull()?:0) }
    LaunchedEffect(udpPort.text) {
        portN = udpPort.text.toString().toIntOrNull()?:0
        listenForUDPBroadcasts(portN) { list ->
            if (list.isNotEmpty()) {
                host = list[0].ip
                port = list[0].port
                name = list[0].name
                uid = list[0].uid
                Logd("SendToDevice") { "name: $name host: $host port: $port" }
            }
        }
    }
    fun cleanup() {
        sendJob?.cancel()
        onDismiss()
    }
    DisposableEffect(Unit) { onDispose { cleanup() } }

    var remove by remember { mutableStateOf(false) }
    val noteState = rememberTextFieldState(initialText = "")
    AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = {  },
        title = { Text(stringResource(R.string.send_to_device), style = CustomTextStyles.titleCustom) },
        text = {
            Column {
                if (sendJob == null) {
                    Text(stringResource(R.string.send_to_device_sum))
                    TextField(state = udpPort, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text(stringResource(R.string.broadcast_port)) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField().padding(end = 8.dp))
                }
                Text(stringResource(R.string.receiver_tag, "$name:$host:$port"))
                if (sendJob == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = remove, onCheckedChange = { remove = it })
                        Text(text = stringResource(R.string.remove_local), style = MaterialTheme.typography.bodyMedium, color = textColor, modifier = Modifier.padding(start = 10.dp))
                    }
                    if (!remove) BasicTextField(state = noteState, textStyle = TextStyle(fontSize = 16.sp, color = textColor), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).height(100.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
                }
            }
            CommonToast(onDismiss = { })
        },
        confirmButton = {
            TextButton(enabled = sendJob == null && host.isNotEmpty(), onClick = {
                if (portN != appAttribs.udpPort) appIOScope.launch { upsert(appAttribs) { it.udpPort = portN } }
                sendJob = cb(host, port, remove, noteState.text.toString())
            }) { Text(stringResource(R.string.send)) }
        },
        dismissButton = { TextButton(onClick = { cleanup() }) { Text(stringResource(R.string.cancel_label)) } }
    )
}
