package ac.mdiq.podcini.ui.compose

import ac.mdiq.podcini.ui.house.PrivateShareDialog
import ac.mdiq.podcini.ui.house.seemsPrivate
import ac.mdiq.podcini.utils.hasNamedKey
import ac.mdiq.podcini.utils.mayHoldKey
import ac.mdiq.podcini.ui.sk.SkMenuItem
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.house.word
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.sk.SkRed
import ac.mdiq.podcini.ui.sk.SkGreen
import ac.mdiq.podcini.ui.sk.SkCyan
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.automation.cancel
import ac.mdiq.podcini.automation.cancelTimer
import ac.mdiq.podcini.automation.playEpisodeAtTime
import ac.mdiq.podcini.automation.reset
import ac.mdiq.podcini.playback.BasePlayer
import ac.mdiq.podcini.playback.PlaybackStarter
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.playback.playerOf
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.shared.Accessibility
import ac.mdiq.podcini.shared.getEntityId
import ac.mdiq.podcini.shared.nowInMillis
import ac.mdiq.podcini.sourcing.DiscoveredReceiver
import ac.mdiq.podcini.sourcing.clientByEpisode
import ac.mdiq.podcini.sourcing.download.RequestType
import ac.mdiq.podcini.sourcing.download.transcodeProgFlow
import ac.mdiq.podcini.sourcing.isExtFeed
import ac.mdiq.podcini.sourcing.listenForUDPBroadcasts
import ac.mdiq.podcini.sourcing.sendEpisodes
import ac.mdiq.podcini.storage.database.addToAssQueue
import ac.mdiq.podcini.storage.database.addToQueue
import ac.mdiq.podcini.storage.database.allowForAutoDelete
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.deleteMedia
import ac.mdiq.podcini.storage.database.eraseEpisodes
import ac.mdiq.podcini.storage.database.feedsMap
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.removeFromAllQueues
import ac.mdiq.podcini.storage.database.removeFromAllQueuesQuiet
import ac.mdiq.podcini.storage.database.shelveToFeed
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.database.upsertBlkEmb
import ac.mdiq.podcini.storage.model.CaptionCue
import ac.mdiq.podcini.storage.model.DownloadResult
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.Feed.Companion.DEFAULT_INTERVALS
import ac.mdiq.podcini.storage.model.Feed.Companion.INTERVAL_UNITS
import ac.mdiq.podcini.storage.model.Feed.Companion.intervalMillis
import ac.mdiq.podcini.storage.model.Mark
import ac.mdiq.podcini.storage.model.Timer
import ac.mdiq.podcini.storage.model.Todo
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder.Companion.fromCode
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.storage.utils.durationStringAdapt
import ac.mdiq.podcini.storage.utils.durationStringFull
import ac.mdiq.podcini.sourcing.loadChapters
import ac.mdiq.podcini.storage.utils.toAndroidUri
import ac.mdiq.podcini.sync.SynchronizationSettings.isSyncProviderConnected
import ac.mdiq.podcini.sync.model.EpisodeAction
import ac.mdiq.podcini.sync.queue.SynchronizationQueueSink
import ac.mdiq.podcini.ui.utils.ShownotesCleaner
import ac.mdiq.podcini.ui.utils.ShownotesWebView
import ac.mdiq.podcini.utils.EventFlow
import ac.mdiq.podcini.utils.FlowEvent
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logs
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.copyToClipboard
import ac.mdiq.podcini.utils.formatDateTimeFlex
import ac.mdiq.podcini.utils.fullDateTimeString
import ac.mdiq.podcini.utils.nowInSeconds
import ac.mdiq.podcini.utils.sessionLogsFlow
import ac.mdiq.podcini.utils.shareFile
import ac.mdiq.podcini.utils.shareText
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.collection.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import ac.mdiq.podcini.ui.sk.m3.AlertDialog
import ac.mdiq.podcini.ui.sk.m3.Button
import androidx.compose.material3.Card
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import ac.mdiq.podcini.ui.sk.m3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import ac.mdiq.podcini.ui.sk.m3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import ac.mdiq.podcini.ui.sk.m3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import androidx.core.text.parseAsHtml
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import io.github.xilinjia.krdb.ext.realmListOf
import io.github.xilinjia.krdb.query.Sort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private const val TAG = "ComposeEpisodes"

@Composable
fun ShareDialog(item: Episode, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var option by remember { mutableIntStateOf(1) }
    var withPosition by remember { mutableStateOf(false) }
    var withComment by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf(false) }
    val isPrivate = remember(item.id) { item.feed?.seemsPrivate() == true || hasNamedKey(item.downloadUrl) }
    val authorityText = stringResource(R.string.provider_authority)

    // [withAddress] false leaves out the address of the audio, and a web page that looks like the listener's own.
    fun share(withAddress: Boolean) {
        when (option) {
            1 -> {
                var text: String? = item.feed?.title + ": " + item.title
                if (withComment) text += """
                    ${item.comment}
                """.trimIndent()
                val context = getAppContext()
                var pos = 0
                if (withPosition) {
                    pos = item.position
                    text += """

                    ${context.getString(R.string.share_starting_position_label)}: ${durationStringFull(pos)}
                    """.trimIndent()
                }
                val link = item.linkOrFeedlink
                if (link != null && (withAddress || !mayHoldKey(link))) {
                    text += """


                    ${context.getString(R.string.share_dialog_episode_website_label)}: $link
                    """.trimIndent()
                }
                if (item.downloadUrl != null && withAddress) {
                    text += """


                    ${context.getString(R.string.share_dialog_media_file_label)}: ${item.downloadUrl}
                    """.trimIndent()
                    if (withPosition) text += "#t=" + pos / 1000
                }
                context.shareText(text!!, R.string.share_url_label)
            }
            2 -> context.shareText(item.downloadUrl!!, R.string.share_url_label)
            3 -> {
                val furl = item.fileUrl
                if (!furl.isNullOrEmpty()) {
                    val fileUri = FileProvider.getUriForFile(context, authorityText, File(furl))
                    if (fileUri != null) context.shareFile(fileUri, item.mimeType?:"", R.string.share_file_label)
                    else Loge(TAG, "Share file failed: fileUri is null")
                }
            }
            4 -> {
                val shareText = item.description!!.parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
                context.shareText(shareText, R.string.share_notes_label)
            }
            5 -> context.shareText(item.transcript!!, R.string.share_transcript)
            6 -> context.shareText(item.joinCaptions(), R.string.share_captions)
        }
        onDismiss()
    }
    if (warning) {
        PrivateShareDialog({ warning = false }, onWithout = if (option == 1) { { share(false) } } else null) { share(true) }
        return
    }
    AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { onDismiss() },
        title = { Text(stringResource(R.string.share_label), style = CustomTextStyles.titleCustom) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 1, onClick = { option = 1 })
                    Text(stringResource(R.string.share_dialog_for_social))
                }
                if (option == 1) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 20.dp)) {
                        Checkbox(checked = withPosition, onCheckedChange = { withPosition = it })
                        Text(stringResource(R.string.share_playback_position_dialog_label))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 20.dp)) {
                        Checkbox(checked = withComment, onCheckedChange = { withComment = it })
                        Text(stringResource(R.string.include_comment))
                    }
                }
                if (!item.downloadUrl.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 2, onClick = { option = 2 })
                    Text(stringResource(R.string.share_dialog_media_address))
                }
                if (item.downloaded) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 3, onClick = { option = 3 })
                    Text(stringResource(R.string.share_dialog_media_file_label))
                }
                if (!item.description.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 4, onClick = { option = 4 })
                    Text(stringResource(R.string.share_notes_label))
                }
                if (!item.transcript.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 5, onClick = { option = 5 })
                    Text(stringResource(R.string.share_transcript))
                }
                if (item.captionCues.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == 6, onClick = { option = 6 })
                    Text(stringResource(R.string.share_captions))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (isPrivate && option in 1..2) warning = true else share(true)
            }) { Text(text = stringResource(R.string.OK)) }
        },
        dismissButton = { TextButton(onClick = { onDismiss() }) { Text(stringResource(R.string.cancel_label)) } }
    )
}

val webDataCache = LruCache<Long, String>(10)

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun TranscriptOverlay(episode: Episode, player:  BasePlayer? = null, cueIndex: Int = -1, inPage: Boolean = false, onDismiss: () -> Unit) {
    val Levels = remember { listOf(0, 1, 2) }
    var level by remember { mutableIntStateOf(if (inPage) 2 else 1) }
    val focusManager = LocalFocusManager.current
    val playWhenReady by player?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf( false) }
    Surface(shape = RoundedCornerShape(8.dp), border = if (inPage) null else BorderStroke(1.dp, borderColor), modifier = Modifier.fillMaxWidth(if (inPage) 1f else 0.95f)
        .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
        .then(
            if (inPage) Modifier.fillMaxHeight() else when (level) {
                0 -> Modifier.height(100.dp)
                1 -> Modifier.height(300.dp)
                2 -> Modifier.fillMaxHeight(0.80f)
                else -> Modifier.height(300.dp)
            }
        )) {
        var showHelp by remember { mutableStateOf(false) }
        var selectMode by remember { mutableStateOf(false) }
        val selected = remember { mutableStateSetOf<CaptionCue>() }
        Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
            var readerMode by remember { mutableStateOf(false) }
            var showSearch by remember { mutableStateOf(true) }
            var letScroll by remember(playWhenReady) { mutableStateOf(playWhenReady) }
            var jumpTo by remember { mutableIntStateOf(-1) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (!inPage) Icon(Icons.Filled.Close, contentDescription = "close", modifier = Modifier.padding(start = 10.dp).clickable { onDismiss() })
                Spacer(Modifier.weight(1f))
                Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_text_ad_24), contentDescription = "text", modifier = Modifier.clickable { readerMode = !readerMode })
                Spacer(Modifier.weight(0.2f))
                if (player != null) Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_center_focus_strong_24), tint = if (letScroll) SkGreen else SkRed, contentDescription = "center", modifier = Modifier.combinedClickable(
                    onClick = {
                        letScroll = !letScroll
                        if (letScroll) jumpTo = -1
                    },
                    onLongClick = {
                        val pos = player.getPosition()
                        appIOScope.launch { upsert(episode) { it.transcriptStartPos = pos } }
                        Logt(TAG, "transcript start position is offset to ${durationStringAdapt(pos)}")
                    }
                ))
                if (level == 2) {
                    Spacer(Modifier.weight(0.2f))
                    Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_search), contentDescription = "search", modifier = Modifier.clickable { showSearch = !showSearch })
                }
                val startPos = episode.getCaptionStartPos()
                if (startPos > 0) {
                    Spacer(Modifier.weight(0.2f))
                    Text(durationStringAdapt(startPos), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.weight(1f))
                Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_help_24), contentDescription = "help", modifier = Modifier.clickable { showHelp = !showHelp })
                Spacer(Modifier.weight(0.2f))
                if (!inPage) Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_expansion_panels_24), tint = textColor, contentDescription = "expand", modifier = Modifier.padding(end = 10.dp).clickable {
                    level = (level + 1) % Levels.size
                    jumpTo = -1
                })
            }
            if (showHelp) Text(stringResource(R.string.captions_mismatch_sum))
            else {
                val listState = rememberLazyListState()
                LaunchedEffect(cueIndex, letScroll) {
                    if (cueIndex < 0 || !letScroll) return@LaunchedEffect
                    val viewportHeight = listState.layoutInfo.viewportSize.height
                    if (viewportHeight == 0) return@LaunchedEffect
                    listState.animateScrollToItem(index = cueIndex, scrollOffset = 2 * (-viewportHeight) / 5)
                }
                LaunchedEffect(jumpTo, letScroll) {
                    Logd(TAG) { "LaunchedEffect(jumpTo) $jumpTo $letScroll"}
                    if (jumpTo < 0 || letScroll) return@LaunchedEffect
                    listState.animateScrollToItem(index = jumpTo)
                }
                LaunchedEffect(listState) {
                    listState.interactionSource.interactions.collect { interaction ->
                        when (interaction) {
                            is DragInteraction.Start -> {
                                letScroll = false
                                jumpTo = -1
                            }
                        }
                    }
                }
                if (level == 2 && showSearch) {
                    fun search(str: String, forward: Boolean = true) {
                        if (str.isBlank()) return
                        Logd(TAG) { "searching str: $str jumpTo: $jumpTo cueIndex: $cueIndex" }
                        val iStart = (jumpTo.takeIf { it >= 0 } ?: cueIndex.takeIf { it >= 0 } ?: -1)
                        val caps = episode.captionCues
                        val range = if (forward) iStart+1 until caps.size else iStart-1 downTo 0
                        for (i in range) {
                            Logd(TAG) { "$i in caps: ${caps[i].text}" }
                            if (caps[i].text.contains(str, ignoreCase = true)) {
                                letScroll = false
                                jumpTo = i
                                return
                            }
                        }
                        Logt(TAG, "Text $str not found in captions")
                    }
                    val focusManager = LocalFocusManager.current
                    val queryText = rememberTextFieldState(initialText = "")
                    TextField(state = queryText, lineLimits = TextFieldLineLimits.SingleLine, textStyle = TextStyle(fontSize = 14.sp), label = { Text(stringResource(R.string.search_case_insensitive), style = MaterialTheme.typography.labelSmall) }, modifier = Modifier.trackAsTextField().fillMaxWidth(), keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                        onKeyboardAction = { search(queryText.text.toString()); focusManager.clearFocus() },
                        trailingIcon = { Row {
                            Icon(imageVector = ImageVector.vectorResource(R.drawable.baseline_arrow_upward_24), tint = buttonColor, contentDescription = "search back", modifier = Modifier.width(40.dp).height(40.dp).clickable {
                                search(queryText.text.toString(), false); focusManager.clearFocus()
                            })
                            Icon(imageVector = ImageVector.vectorResource(R.drawable.baseline_arrow_downward_24), tint = buttonColor, contentDescription = "search forward", modifier = Modifier.padding(horizontal = 5.dp).width(40.dp).height(40.dp).clickable {
                                search(queryText.text.toString()); focusManager.clearFocus()
                            }) }
                    })
                }
                LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    itemsIndexed(episode.captionCues) { i, c ->
                        val color = if ((cueIndex == -1 && jumpTo == -1) || i == cueIndex || i == jumpTo) textColor else textColor.copy(alpha = 0.75f)
                        var isSelected by remember(i, selectMode, selected.size) { mutableStateOf(selectMode && c in selected) }
                        val cap = remember(i, readerMode) { if (!readerMode) "${durationStringAdapt(c.startMs.toInt())}| ${c.speaker}: ${c.text}" else c.text }
                        Text(cap, color = color, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.then(if (i == cueIndex) Modifier.border(width = 1.dp, color = borderColor.copy(alpha = 0.5f)) else Modifier).background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface).combinedClickable(onClick = {
                            if (selectMode) {
                                if (c in selected) selected.remove(c)
                                else selected.add(c)
                            } else {
                                jumpTo = -1
                                player?.seekTo(c.startMs.toInt() + episode.getCaptionStartPos())
                            }
                        }, onLongClick = {
                            letScroll = false
                            jumpTo = -1
                            selectMode = !selectMode
                            if (selectMode) selected.add(c)
                            else selected.clear()
                        }))
                    }
                }
                if (selected.isNotEmpty()) {
                    HorizontalDivider()
                    TextButton(modifier = Modifier.align(Alignment.End), onClick = {
                        val selList = selected.sortedBy { it.startMs }
                        appIOScope.launch {
                            val commentText = buildString {
                                for (t in selList) {
                                    if (isNotEmpty()) append('\n')
                                    append(durationStringAdapt(t.startMs.toInt()))
                                    append("| ")
                                    append(t.speaker)
                                    append(": ")
                                    append(t.text)
                                }
                            }
                            upsert(episode) {
                                it.marks.add(Mark(selList[0].startMs))
                                it.addComment(commentText)
                            }
                        }
                        selected.clear()
                        selectMode = false
                    }) { Text(text = stringResource(R.string.save)) }
                }
            }
        }
    }
}

@Composable
fun TranscriptMeta(episode: Episode) {
    val context by rememberUpdatedState(LocalContext.current)
    var transIndex by remember { mutableIntStateOf(if (episode.captionCues.isNotEmpty()) episode.transcriptIndex else -1) }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(start = 10.dp).fillMaxWidth()) {
        if (episode.transcriptMetas.isEmpty()) Text(stringResource(R.string.fetching_transcripts))
        else for (i in episode.transcriptMetas.indices) {
            val t = episode.transcriptMetas[i]
            if (!t.url.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = ImageVector.vectorResource(R.drawable.ic_download), tint = textColor, contentDescription = "download", modifier = Modifier.padding(end = 10.dp).clickable {
                    transIndex = i
                    if (transIndex != episode.transcriptIndex || episode.captionCues.isEmpty()) appIOScope.launch { episode.fetchCaption(transIndex) }
                    Logt(TAG, context.getString(R.string.transcript_fetched))
                })
                Spacer(Modifier.width(10.dp))
                Text(text = t.language ?: stringResource(R.string.kuchusen_unknown), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(0.2f))
                Text(text = t.type ?: stringResource(R.string.kuchusen_unknown), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(0.2f))
                Text(text = t.rel ?: "", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.weight(1f))
                Icon(imageVector = ImageVector.vectorResource(R.drawable.outline_content_copy_24), tint = textColor, contentDescription = "copy to clipboard", modifier = Modifier.padding(end = 10.dp).clickable { copyToClipboard("Podcini", t.url?:"") })
            }
        }
    }
}

@Composable
fun EpisodeDetails(episode: Episode, fetchWebdata: Boolean = true, showChapters: Boolean = true) {
    val context by rememberUpdatedState(LocalContext.current)
    val activity = context.findActivity() ?: error("WebView requires an Activity context")

    var webviewContent by remember { mutableStateOf<String?>(null) }
    var playerLocal: ExoPlayer? by remember { mutableStateOf(null) }
    var showEditComment by remember { mutableStateOf(false) }
    var showTagsSettingDialog by remember { mutableStateOf(false) }
    var showTodoDialog by remember { mutableStateOf(false) }
    var onTodo by remember { mutableStateOf<Todo?>(null) }

    if (showEditComment) {
        val commentText = rememberTextFieldState(initialText = episode.compileCommentText())
        CommentEditingDialog(textState = commentText, onDismiss = { showEditComment = false},
            onSave = { upsert(episode) { it.addComment(commentText.text.toString(), addition = false) } })
    }
    if (showTagsSettingDialog) TagSettingDialog(TagType.Episode, episode.tags, onDismiss = { showTagsSettingDialog = false }) { tags ->
        appIOScope.launch { upsert(episode) {
            it.tags.clear()
            it.tags.addAll(tags)
        } }
    }
    if (showTodoDialog) TodoDialog(episode, onTodo) { showTodoDialog = false}

    val sessionLogs by sessionLogsFlow.collectAsStateWithLifecycle()
    val playerLogs = remember(episode.id) { sessionLogs.filter { it.contains(episode.id.toString()) } }
    val dlLogs = remember(episode.id) { realm.query(DownloadResult::class).query("feedfileId == ${episode.id} AND feedfileType == ${RequestType.MEDIA.code}").sort("completionTime",  Sort.DESCENDING).find() }

    LaunchedEffect(episode.id) { appIOScope.launch { loadChapters(episode, false) } }

    LaunchedEffect(episode.id) {
        Logd(TAG) { "LaunchedEffect(episode, episodeId)" }

        val client = clientByEpisode(episode)
        suspend fun buildCleanedNotes(shownotesCleaner: ShownotesCleaner?): Pair<Episode, String?> {
            var item = episode
            val url = item.downloadUrl
            var cleanedNotes: String? = null
            if (client != null && (item.description?.startsWith("Short:") == true)) {
                Logd(TAG) { "buildCleanedNotes getting extended description: ${item.title}" }
                try {
                    val desc = client.withProvider { it.getEpisodeDescription(url) }
                    cleanedNotes = if (!desc.isNullOrBlank()) {
                        item = upsert(item) { it.description = desc }
                        shownotesCleaner?.processShownotes(desc, item.duration)
                    } else shownotesCleaner?.processShownotes(item.description ?: "", item.duration)
                } catch (e: CancellationException) { Logd(TAG) { "StreamInfo error ${e.message}" }
                } catch (e: Exception) { Loge(TAG, e, "StreamInfo error") }
            } else cleanedNotes = shownotesCleaner?.processShownotes(item.description ?: "", item.duration)
            return Pair(item, cleanedNotes)
        }
        if (fetchWebdata) {
            webviewContent = webDataCache[episode.id]
            if (webviewContent == null) {
//                Logd(TAG) { "description: ${episode.description}" }
                val data = withContext(Dispatchers.IO) { buildCleanedNotes(ShownotesCleaner()).second }
                if (data != null) {
                    webviewContent = data
                    webDataCache.put(episode.id,  data)
                }
            }
        }
    }
    LaunchedEffect(episode.clips.size) {
        if (episode.clips.isNotEmpty()) {
            if (playerLocal == null) playerLocal = ExoPlayer.Builder(getAppContext()).build()
        } else {
            playerLocal?.release()
            playerLocal = null
        }
    }
    LaunchedEffect(Unit) {
        if (episode.transcriptMetas.isNotEmpty() && isExtFeed(episode.feed)) {
            val url = episode.transcriptMetas[0].url
//            Logd(TAG) { "resetting transcriptMetas url: $url" }
            val expireTime = url?.toUri()?.getQueryParameter("expire")?.toLongOrNull()
//            Logd(TAG) { "resetting transcriptMetas expireTime: $expireTime ${nowInSeconds()}" }
            if (expireTime != null && expireTime < nowInSeconds()) {
                withContext(Dispatchers.IO) {
                    upsert(episode) {
                        it.transcriptMetas = realmListOf()
                        it.transcriptIndex = -1
                    }
                }
            }
        }
    }

    var chapterIndex by remember { mutableIntStateOf(-1) }
    val player = remember(episode.id) { playerOf(episode) }
    LaunchedEffect(player?.status, episode.id, episode.chapters.size) {
        while (isActive && player?.isPlaying == true) {
            val pos = player.getPosition()
            chapterIndex = episode.chapterIndexAt(pos+2000)
            delay(2.seconds)
        }
    }

    val transcodeProg by transcodeProgFlow.collectAsStateWithLifecycle()
    Column {
        val exportProg = transcodeProg[episode.id]
        if (!exportProg.isNullOrBlank()) {
            val prog = exportProg.substringAfter(": ").toIntOrNull() ?: 0
            if (prog in 1..<100) Text(stringResource(R.string.kuchusen_exporting) + " $exportProg")
        }
        if (episode.accessibility >= Accessibility.MEMBERSHIP.code) Text(stringResource(R.string.accessibility) + ": " + Accessibility.fromCode(episode.accessibility).name, color = textColor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))

        if (episode.lastPlayedTime > 0L) {
            val playTimeText = remember(episode.lastPlayedTime) { formatDateTimeFlex(episode.lastPlayedTime) }
            Text(stringResource(R.string.last_played_date) + ": " + playTimeText, color = textColor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
        }
        if (episode.aiContent == true) Text(stringResource(R.string.is_ai_content), color = textColor, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
        if (episode.transcriptMetas.isNotEmpty()) {
            var showTransOptions by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.transcript_selections), color = textColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
                Spacer(Modifier.width(20.dp))
                Checkbox(checked = showTransOptions, onCheckedChange = { showTransOptions = it })
            }
            if (showTransOptions) TranscriptMeta(episode)
        }
        if (episode.todos.isNotEmpty()) {
            var showTodos by remember { mutableStateOf(false) }
            var showDone by remember { mutableStateOf(false) }
            Row(modifier = Modifier.padding(start = 15.dp, end = 10.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                SkPill(stringResource(R.string.todos), opens = true) {
                    onTodo = null
                    showTodoDialog = true
                }
                Spacer(Modifier.width(20.dp))
                Checkbox(checked = showTodos, onCheckedChange = { showTodos = it })
                Text(text = stringResource(R.string.show), style = MaterialTheme.typography.bodyMedium)
                if (showTodos) {
                    Spacer(Modifier.width(20.dp))
                    Checkbox(checked = showDone, onCheckedChange = { showDone = it })
                    Text(text = stringResource(R.string.show_done), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (showTodos) Column(modifier = Modifier.padding(start = 20.dp).fillMaxWidth()) {
                val localTime = remember { nowInMillis() }
                for (todo in episode.todos) {
                    var done by remember(todo) { mutableStateOf(todo.completed) }
                    if (!done || showDone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = done, onCheckedChange = {
                                done = it
                                appIOScope.launch { upsertBlkEmb(todo) { todo -> todo.completed = done } }
                            })
                            Box(Modifier.weight(1f)) {
                                SkPill(todo.note, opens = true) {
                                    onTodo = todo
                                    showTodoDialog = true
                                }
                            }
                            Icon(Icons.Filled.Delete, contentDescription = "delete", modifier = Modifier.padding(end = 15.dp).clickable { appIOScope.launch { upsert(episode) { it.todos.remove(todo) } } })
                        }
                        Row {
                            if (todo.dueTime > 0) {
                                val dueText = remember(todo.dueTime) { "D:" + formatDateTimeFlex(todo.dueTime) }
                                val bgColor = if (localTime > todo.dueTime) SkCyan else MaterialTheme.colorScheme.surface
                                Text(dueText, color = textColor, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.background(bgColor).alignBy(FirstBaseline))
                            }
                            if (todo.note.isNotBlank()) Text(text = todo.note, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 10.dp).alignBy(FirstBaseline))
                        }
                    }
                }
            }
        }
        if (episode.tagsAsString.isNotBlank()) SkPill(stringResource(R.string.tags_label) + ": ${episode.tagsAsString}", Modifier.padding(start = 15.dp, top = 5.dp, bottom = 5.dp), opens = true) { showTagsSettingDialog = true }
        var comments by remember { mutableStateOf("") }
        LaunchedEffect(episode.comment, episode.marks) {
            comments = episode.comment
            episode.marks.forEach { if (it.note.isNotBlank()) comments += "${if (comments.isBlank()) "" else "\n"}${durationStringAdapt(it.timestamp.toInt())} ${it.note}" }
        }
        if (comments.isNotBlank()) {
            SkPill(stringResource(R.string.comments), Modifier.padding(start = 15.dp, top = 5.dp, bottom = 5.dp), opens = true) { showEditComment = true }
            Text(comments, color = textColor, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 15.dp, bottom = 5.dp))
        }
        if (episode.marks.isNotEmpty()) {
            var showDetails by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.marks), style = CustomTextStyles.titleCustom, modifier = Modifier.padding(start = 15.dp, top = 5.dp, bottom = 5.dp))
                Spacer(Modifier.width(20.dp))
                Checkbox(checked = showDetails, onCheckedChange = { showDetails = it })
                Text(text = stringResource(R.string.show_details), style = MaterialTheme.typography.bodyMedium)
            }
            var markToRemove by remember { mutableStateOf<Mark?>(null) }
            if (markToRemove != null) {
                AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { markToRemove = null }, text = { Text(stringResource(R.string.ask_remove_mark, markToRemove?.timestamp?:0L)) }, confirmButton = {
                    TextButton(onClick = {
                        appIOScope.launch {
                            upsert(episode) { it.marks.remove(markToRemove) }
                            markToRemove = null
                        }
                    }) { Text(stringResource(R.string.confirm_label)) }
                }, dismissButton = { TextButton(onClick = { markToRemove = null }) { Text(stringResource(R.string.cancel_label)) } })
            }
            fun seekToMark(mark: Mark) {
                when (episode.id) {
                    theatres[0].mPlayerFlow.value?.curMediaFlow?.value?.id -> {
                        if (!theatres[0].mPlayerFlow.value!!.isPlaying) theatres[0].mPlayerFlow.value?.play()
                        theatres[0].mPlayerFlow.value?.seekTo(mark.timestamp.toInt())
                    }
                    theatres[1].mPlayerFlow.value?.curMediaFlow?.value?.id -> {
                        if (!theatres[1].mPlayerFlow.value!!.isPlaying) theatres[1].mPlayerFlow.value?.play()
                        theatres[1].mPlayerFlow.value?.seekTo(mark.timestamp.toInt())
                    }
                    else -> {
                        theatres[0].mPlayerFlow.value?.pause(false)
                        val episode_ = upsertBlk(episode) { it.position = mark.timestamp.toInt() }
                        PlaybackStarter(episode_).shouldStreamThisTime(episode_.fileUrl == null).start(0)
                    }
                }
            }
            if (showDetails) {
                var markToEdit by remember { mutableStateOf<Mark?>(null) }
                if (markToEdit != null) {
                    CommonDialogWide(onDismiss = { markToEdit = null }) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            val noteState = rememberTextFieldState(initialText = markToEdit?.note ?: "")
                            BasicTextField(state = noteState, textStyle = TextStyle(fontSize = 14.sp, color = textColor), lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 8), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
                            Button(onClick = {
                                upsertBlkEmb(markToEdit!!) { it.note = noteState.text.toString() }
                                markToEdit = null
                            }) { Text(stringResource(R.string.confirm_label)) }
                        }
                    }
                }
                Column(modifier = Modifier.padding(start = 20.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val marks = remember(episode.marks) { episode.marks.sortedBy { it.timestamp } }
                    marks.forEach { mark ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SkPill(durationStringAdapt(mark.timestamp.toInt())) { seekToMark(mark) }
                            Box(Modifier.weight(1f).padding(horizontal = 8.dp)) { SkPill(mark.note.ifEmpty { stringResource(R.string.add_note) }, opens = true) { markToEdit = mark } }
                            Icon(Icons.Filled.Delete, contentDescription = "delete", modifier = Modifier.size(30.dp).padding(end = 15.dp).clickable { markToRemove = mark })
                        }
                    }
                }
            } else {
                FlowRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                    episode.marks.forEach { mark ->
                        FilterChip(label = { Text(durationStringAdapt(mark.timestamp.toInt())) }, selected = false,
                            onClick = { seekToMark(mark) },
                            trailingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = "delete", modifier = Modifier.size(FilterChipDefaults.IconSize).padding(start = 3.dp).clickable { markToRemove = mark }) }
                        )
                    }
                }
            }
        }
        if (episode.clips.isNotEmpty()) {
            var cliptToRemove by remember { mutableStateOf("") }
            if (cliptToRemove.isNotBlank()) {
                AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { cliptToRemove = "" }, text = { Text(stringResource(R.string.ask_remove_clip, cliptToRemove.substringBefore("."))) }, confirmButton = {
                    TextButton(onClick = {
                        appIOScope.launch {
                            episode.getClipFile(cliptToRemove).delete()
                            upsert(episode) { it.clips.remove(cliptToRemove) }
                            withContext(Dispatchers.Main) { cliptToRemove = "" }
                        }
                    }) { Text(stringResource(R.string.confirm_label)) }
                }, dismissButton = { TextButton(onClick = { cliptToRemove = "" }) { Text(stringResource(R.string.cancel_label)) } })
            }
            Text(stringResource(R.string.clips), style = CustomTextStyles.titleCustom, modifier = Modifier.padding(start = 15.dp, top = 5.dp, bottom = 5.dp))
            FlowRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                episode.clips.forEach { clip ->
                    FilterChip(label = { Text(clip.substringBefore(".")) }, selected = false,
                        onClick = {
                            val file = episode.getClipFile(clip)
                            val uri = file.toAndroidUri()
                            Logd(TAG) { "clip file: ${file.absPath} uri: $uri" }
                            if (playerLocal != null && uri != null && runBlocking { file.exists() }) {
                                playerLocal!!.setMediaItem(MediaItem.fromUri(uri))
                                playerLocal!!.prepare()
                                playerLocal!!.play()
                            } else Loge(TAG, "clip file doesn't exist: ${file.absPath}")
                        },
                        trailingIcon = { Icon(imageVector = Icons.Filled.Delete, contentDescription = "delete", modifier = Modifier.size(FilterChipDefaults.IconSize).padding(start = 3.dp).clickable { cliptToRemove = clip }) }
                    )
                }
            }
        }
        //        Logd(TAG) { "episode.related: ${episode.related.size}" }
        if (episode.related.isNotEmpty()) {
            var showRelated by remember { mutableStateOf(false) }
            if (showRelated) CommonDialogWide(onDismiss = { showRelated = false }) {
                val related = remember(episode.related.size) { episode.related.toList() }
                Box(modifier = Modifier.fillMaxWidth().requiredHeightIn(max = 300.dp)) {
                    EpisodeLazyColumn(related, layoutMode = LayoutMode.FeedTitle.code, forceFeedImage = true, showActionButtons = false, actionButtonCB = { e1, _ ->
                        appIOScope.launch {
                            realm.write {
                                val es = query(Episode::class, "id IN $0", listOf(episode.id, e1.id)).find()
                                if (es.size == 2) {
                                    es[0].related.remove(es[1])
                                    es[1].related.remove(es[0])
                                }
                            }
                        }
                    })
                }
            }
            SkPill(stringResource(R.string.related), Modifier.padding(start = 15.dp, top = 10.dp, bottom = 10.dp), opens = true) { showRelated = true }
        }
        if (showChapters && episode.chapters.isNotEmpty()) {
            val chapters = remember { episode.chapters }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                Text(stringResource(R.string.chapters_label))
                for (index in chapters.indices) {
                    val ch = remember(index) { chapters[index] }
                    //            Text(ch.link?: "")
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        SkPill(durationStringAdapt(ch.start.toInt()), Modifier.padding(end = 8.dp), main = index == chapterIndex) {
                            when {
                                theatres[0].mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id -> {
                                    if (!theatres[0].mPlayerFlow.value!!.isPlaying) theatres[0].mPlayerFlow.value?.play()
                                    theatres[0].mPlayerFlow.value?.seekTo(ch.start.toInt())
                                }
                                theatres[1].mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id -> {
                                    if (!theatres[1].mPlayerFlow.value!!.isPlaying) theatres[1].mPlayerFlow.value?.play()
                                    theatres[1].mPlayerFlow.value?.seekTo(ch.start.toInt())
                                }
                                else -> {
                                    theatres[0].mPlayerFlow.value?.pause(false)
                                    val episode_ = upsertBlk(episode) { it.position = ch.start.toInt() }
                                    PlaybackStarter(episode_).shouldStreamThisTime(episode_.fileUrl == null).start(0)
                                }
                            }
                            chapterIndex = index
                        }
                        SelectionContainer { Text(ch.title ?: stringResource(R.string.kuchusen_no_title), color = textColor, fontWeight = if (index == chapterIndex) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
            }
        }
        Text(stringResource(R.string.description_label), color = textColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp))
        AndroidView(modifier = Modifier.fillMaxSize(),
            factory = {
                ShownotesWebView(activity).apply {
                    timecodeSelectedListener = { time: Int ->
                        Logd(TAG) { "setTimecodeSelectedListener time=:$time"}
                        when {
                            theatres[0].mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id -> {
                                if (!theatres[0].mPlayerFlow.value!!.isPlaying) theatres[0].mPlayerFlow.value?.play()
                                theatres[0].mPlayerFlow.value?.seekTo(time)
                            }
                            theatres[1].mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id -> {
                                if (!theatres[1].mPlayerFlow.value!!.isPlaying) theatres[1].mPlayerFlow.value?.play()
                                theatres[1].mPlayerFlow.value?.seekTo(time)
                            }
                            else -> {
                                theatres[0].mPlayerFlow.value?.pause(false)
                                val episode_ = upsertBlk(episode) { it.position = time }
                                PlaybackStarter(episode_).shouldStreamThisTime(episode_.fileUrl == null).start(0)
                            }
                        }
                    }
                    pageFinishedListener = { postDelayed({ }, 50) }
                } },
            update = { view ->
                val currentTag = view.tag as? String
                if (currentTag != webviewContent) {
                    view.tag = webviewContent
                    view.loadDataWithBaseURL("about:blank", if (webviewContent.isNullOrBlank()) "No notes" else webviewContent!!, "text/html", "utf-8", "about:blank")
                }
            },
            onRelease = { view ->
                Logd(TAG) {"onRelease scrollY: ${view.scrollY}" }
                view.destroy()
            }
        )
        if (dlLogs.isNotEmpty() || playerLogs.isNotEmpty()) {
            var showLogs by remember { mutableStateOf(false) }
            SkPill(stringResource(R.string.logs), Modifier.padding(start = 15.dp, top = 16.dp, bottom = 4.dp), opens = true) { showLogs = !showLogs}
            if (showLogs) Column(modifier = Modifier.padding(10.dp)) {
                for (log in dlLogs) {
                    Text("${formatDateTimeFlex(log.completionTime)}: ${stringResource(if (!log.isSuccessful) R.string.failed else R.string.download_successful)}", color = textColor)
                    if (!log.isSuccessful) {
                        Column(modifier = Modifier.padding(start = 10.dp)) {
                            Text(log.reasonDetailed)
                            Text(stringResource(log.reason?.res ?: R.string.download_error_error_unknown))
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }
                for (log in playerLogs) Text(log.replace(episode.id.toString(), ""))
            }
        }
    }
}

@Composable
fun ChooseRatingDialog(selected: List<Episode>, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(8.dp)) {
            for (rating in Rating.entries.reversed()) SkMenuItem(stringResource(rating.word()), icon = ImageVector.vectorResource(id = rating.res), tint = SkRole.PODCAST_RATE_ICON, onClick = {
                appIOScope.launch { for (e in selected) upsert(e) { it.setRating(rating) } }
                onDismiss()
            })
        }
    }
}

@Composable
fun PlayStateDialog(selected: List<Episode>, onDismiss: () -> Unit, futureCB: (EpisodeState)->Unit, ignoreCB: ()->Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        val appPrefs by appPrefsFlow!!.collectAsStateWithLifecycle()
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
            for (state in EpisodeState.entries.reversed()) {
                if (state.userSet) {
                    StateLine(state) {
                        when (state) {
                            EpisodeState.IGNORED -> ignoreCB()
                            EpisodeState.AGAIN, EpisodeState.LATER -> futureCB(state)
                            else -> appIOScope.launch {
                                for (e in selected) {
                                    val hasAlmostEnded = e.hasAlmostEnded()
                                    var item_ = upsert(e) { it.setPlayState(state, hasAlmostEnded) }
                                    when (state) {
                                        EpisodeState.UNPLAYED -> {
                                            if (isSyncProviderConnected && item_.feed?.isLocal != true) {
                                                val actionNew: EpisodeAction = EpisodeAction.Builder(item_, EpisodeAction.NEW).currentTimestamp().build()
                                                SynchronizationQueueSink.enqueueEpisodeActionIfSyncActive(actionNew)
                                            }
                                        }
                                        EpisodeState.PLAYED -> {
                                            if (hasAlmostEnded) item_ = upsertBlk(item_) { it.playbackCompletionTime = nowInMillis() }
                                            val shouldAutoDelete = item_.feed != null && allowForAutoDelete(item_.feed!!)
                                            if (hasAlmostEnded && shouldAutoDelete) {
                                                item_ = deleteMedia(item_)
                                                if (appPrefs.deleteRemovesFromQueue) removeFromAllQueues(listOf(item_), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                                            } else if (appPrefs.removeFromQueueMarkPlayed) removeFromAllQueues(listOf(item_), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                                            if (item_.feed?.isLocal != true && isSyncProviderConnected) { // not all items have media, Gpodder only cares about those that do
                                                val actionPlay: EpisodeAction = EpisodeAction.Builder(item_, EpisodeAction.PLAY).currentTimestamp().started(item_.duration / 1000).position(item_.duration / 1000).total(item_.duration / 1000).build()
                                                SynchronizationQueueSink.enqueueEpisodeActionIfSyncActive(actionPlay)
                                            }
                                        }
                                        EpisodeState.QUEUE -> if (item_.feed?.queue != null) addToAssQueue(listOf(e))
                                        EpisodeState.PASSED, EpisodeState.SKIPPED -> {
                                            val shouldAutoDelete = item_.feed != null && allowForAutoDelete(item_.feed!!)
                                            if (shouldAutoDelete) {
                                                item_ = deleteMedia(item_)
                                                if (appPrefs.deleteRemovesFromQueue) removeFromAllQueues(listOf(item_), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                                            } else if (appPrefs.removeFromQueueMarkPlayed) removeFromAllQueues(listOf(item_), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                                            if (item_.feed?.isLocal != true && isSyncProviderConnected) { // not all items have media, Gpodder only cares about those that do
                                                val actionPlay: EpisodeAction = EpisodeAction.Builder(item_, EpisodeAction.PLAY).currentTimestamp().started(item_.duration / 1000).position(item_.duration / 1000).total(item_.duration / 1000).build()
                                                SynchronizationQueueSink.enqueueEpisodeActionIfSyncActive(actionPlay)
                                            }
                                        }
                                        else -> {}
                                    }
                                }
                            }
                        }
                        onDismiss()
                    }
                }
            }
        }
    }
}

/** One state to choose, its icon in the state's own colour. */
@Composable
private fun StateLine(state: EpisodeState, onClick: () -> Unit) = SkPill(stringResource(state.word()), Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fillWidth = true, icon = ImageVector.vectorResource(state.res), iconTint = state.ink(), onClick = onClick)

@Composable
fun PutToQueueDialog(selected: List<Episode>, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            var removeChecked by remember { mutableStateOf(false) }
            var toQueue by remember { mutableStateOf(actQueueFlow.value) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(10.dp)) {
                for (q in queuesLive) {
                    FilterChip(label = { Text(q.name) }, onClick = { toQueue = q }, selected = toQueue == q, border = filterChipBorder(toQueue == q) )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = removeChecked, onCheckedChange = { removeChecked = it })
                Text(text = stringResource(R.string.remove_from_other_queues), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp))
            }
            Row {
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    appIOScope.launch {
                        if (removeChecked) {
                            val toRemove = mutableSetOf<Long>()
                            val toRemoveCur = mutableListOf<Episode>()
                            selected.forEach { e -> if (actQueueFlow.value.contains(e)) toRemoveCur.add(e) }
                            selected.forEach { e ->
                                for (q in queuesLive) {
                                    if (q.contains(e)) {
                                        toRemove.add(e.id)
                                        break
                                    }
                                }
                            }
                            if (toRemove.isNotEmpty()) removeFromAllQueuesQuiet(toRemove.toList(), false)
                            if (toRemoveCur.isNotEmpty()) EventFlow.postEvent(FlowEvent.QueueEvent.removed(toRemoveCur))
                        }
                        addToQueue(selected, toQueue)
                    }
                    onDismiss()
                }) { Text(stringResource(R.string.confirm_label)) }
            }
        }
    }
}

@Composable
fun ShelveDialog(selected: List<Episode>, onDismiss: () -> Unit) {
    val synthetics = feedsMap.values.filter { it.id in 100..1000 }
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            var removeChecked by remember { mutableStateOf(false) }
            var toFeed by remember { mutableStateOf<Feed?>(null) }
            if (synthetics.isNotEmpty()) {
                for (f in synthetics) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = toFeed == f, onClick = { toFeed = f })
                        Text(f.title ?: stringResource(R.string.kuchusen_no_title))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = removeChecked, onCheckedChange = { removeChecked = it })
                    Text(text = stringResource(R.string.remove_from_current_feed), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 10.dp))
                }
            } else Text(text = stringResource(R.string.create_synthetic_first_note))
            if (toFeed != null) Row {
                Spacer(Modifier.weight(1f))
                Button(onClick = {
                    appIOScope.launch { shelveToFeed(selected, toFeed!!, removeChecked) }
                    onDismiss()
                }) { Text(stringResource(R.string.confirm_label)) }
            }
        }
    }
}

@Composable
fun EraseEpisodesDialog(selected: List<Episode>, feed: Feed?, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        val message = stringResource(R.string.erase_episodes_confirmation_msg)
        if (feed == null) Text(stringResource(R.string.not_erase_message), modifier = Modifier.padding(10.dp))
        else Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message + ": ${selected.size}")
            Text(stringResource(R.string.reason_to_delete_msg))
            val textState = rememberTextFieldState(initialText = "")
            BasicTextField(state = textState,  textStyle = TextStyle(fontSize = 16.sp, color = textColor), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).height(100.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
            Button(onClick = {
                appIOScope.launch { eraseEpisodes(selected, textState.text.toString()) }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun DeleteCaptionsDialog(selected: List<Episode>, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        val message = stringResource(R.string.delete_captions_confirmation)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message + ": ${selected.size}")
            Button(onClick = {
                appIOScope.launch { realm.write { for (e in selected) findLatest(e)?.let { it.captionCues = realmListOf() } } }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun TodoDialog(episode: Episode, todo: Todo? = null, onDismiss: () -> Unit) {
    CommonDialogWide(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val noteState = rememberTextFieldState(initialText = todo?.note ?: "")
            BasicTextField(state = noteState, textStyle = TextStyle(fontSize = 14.sp, color = textColor), lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 8), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
            val sysTime = remember { nowInMillis() }
            var dueTime by remember { mutableLongStateOf(sysTime) }
            var editDueTime by remember { mutableStateOf((todo?.dueTime ?: 0) > 0) }
            val epochMillis = if (todo != null) {
                when {
                    todo.dueTime > 0 -> todo.dueTime
                    editDueTime -> sysTime
                    else -> sysTime
                }
            } else sysTime
            val zdt = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
            val ymdhm = rememberTextFieldState(initialText = "${zdt.year}.${zdt.month.number}.${zdt.day}.${zdt.hour}.${zdt.minute}")
            var setDueTime by remember { mutableStateOf(editDueTime) }
            Row {
                SkPill(stringResource(R.string.due_time), Modifier.padding(horizontal = 10.dp), opens = true) {
                    editDueTime = !editDueTime
                    //                    if (todo != null) dueTime = if (editDueTime) todo.dueTime else 0
                }
                Text(if (setDueTime) ymdhm.text.toString() else "")
            }
            var notify by remember { mutableStateOf(false) }
            if (editDueTime) {
                LaunchedEffect(ymdhm) {
                    snapshotFlow { ymdhm.text.toString() }.drop(1).debounce(300.milliseconds).collect { setDueTime = false }
                }
                TextField(state = ymdhm,  lineLimits = TextFieldLineLimits.SingleLine, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().trackAsTextField(), label = { Text("${stringResource(R.string.year)}.${stringResource(R.string.month)}.${stringResource(R.string.date)}.${stringResource(R.string.hour)}.${stringResource(R.string.minute)}") },
                    trailingIcon = { Icon(imageVector = if (setDueTime) Icons.Filled.Close else Icons.Filled.AddCircle, contentDescription = "Settings icon", modifier = Modifier.size(30.dp).clickable { setDueTime = !setDueTime }) })
                if (setDueTime) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = notify, onCheckedChange = { notify = it })
                    Text(stringResource(R.string.notify))
                }
            }
            Button(onClick = {
                val notetext = noteState.text.toString()
                appIOScope.launch {
                    val priorDueTime = todo?.dueTime ?: 0L
                    try {
                        if (setDueTime) {
                            val format = LocalDateTime.Format {
                                year()
                                char('.')
                                monthNumber(padding = Padding.NONE)
                                char('.')
                                day(padding = Padding.NONE)
                                char('.')
                                hour(padding = Padding.NONE)
                                char('.')
                                minute(padding = Padding.NONE)
                            }
                            dueTime = format.parse(ymdhm.text).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                        }
                        if (todo == null) {
                            val todo_ = todo ?: Todo()
                            todo_.id = getEntityId()
                            todo_.note = notetext
                            todo_.dueTime = 0L
                            if (setDueTime) todo_.dueTime = dueTime
                            upsert(episode) { it.todos.add(todo_) }
                        } else upsertBlkEmb(todo) { todo_ ->
                            Logd(TAG) { "editing todo  note: $notetext" }
                            todo_.note = notetext
                            todo_.dueTime = 0L
                            if (setDueTime) todo_.dueTime = dueTime
                        }
                        if (notify) {
                            if (dueTime > sysTime) {
                                if (priorDueTime > 0L && priorDueTime != dueTime) cancelTimer(priorDueTime)
                                playEpisodeAtTime(dueTime, episode.id)
                            }
                            else Logt(TAG, "Can not notify at the due time in the past")
                        }
                    } catch (e: Throwable) { Loge(TAG, e, "editing Todo error")}
                }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun EpisodeTimersDialog(episode: Episode, onDismiss: () -> Unit, cb: (Timer)->Unit) {
    CommonDialogWide(onDismiss = onDismiss) {
        val timers = remember { appAttribsFlow!!.value.timetable.filter { it.episodeId == episode.id } }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (timer in timers) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkPill(fullDateTimeString(timer.triggerTime), opens = true) { cb(timer); onDismiss() }
                    Spacer(Modifier.width(24.dp))
                    Icon(imageVector = Icons.Filled.Delete, contentDescription = "delete", modifier = Modifier.clickable {
                        cancel(timer)
                        appIOScope.launch { upsert(appAttribsFlow!!.value) { it.timetable.remove(timer) } }
                        onDismiss()
                    })
                }
            }
        }
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun EditTimerDialog(timer: Timer? = null, episode: Episode? = null, cb: (Timer)->Unit = {}, onDismiss: () -> Unit) {
    val context = LocalContext.current
    CommonPopupCard(onDismiss = onDismiss) {
        val zdt = remember(timer?.triggerTime) { Instant.fromEpochMilliseconds(timer?.triggerTime ?: nowInMillis()).toLocalDateTime(TimeZone.currentSystemDefault()) }
        val ymdhm = rememberTextFieldState(initialText = "${zdt.year}.${zdt.month.number}.${zdt.day}.${zdt.hour}.${zdt.minute}")
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextField(state = ymdhm, lineLimits = TextFieldLineLimits.SingleLine, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().trackAsTextField(), label = { Text("${stringResource(R.string.year)}.${stringResource(R.string.month)}.${stringResource(R.string.date)}.${stringResource(R.string.hour)}.${stringResource(R.string.minute)}") } )
            var isRepeat by remember { mutableStateOf(false) }
            if (episode != null) Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isRepeat, onCheckedChange = { isChecked -> isRepeat = isChecked })
                Text(stringResource(R.string.repeat_current_media))
            }
            var wantText by remember { mutableStateOf("") }
            if (wantText.isNotBlank()) Text(wantText, color = SkRed)
            Button(onClick = {
                try {
                    val format = LocalDateTime.Format {
                        year()
                        char('.')
                        monthNumber(padding = Padding.NONE)
                        char('.')
                        day(padding = Padding.NONE)
                        char('.')
                        hour(padding = Padding.NONE)
                        char('.')
                        minute(padding = Padding.NONE)
                    }
                    val triggerTime = format.parse(ymdhm.text.toString()).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
                    Logd(TAG) { "triggerTime: $triggerTime" }
                    if (triggerTime < nowInMillis()) wantText = context.getString(R.string.warn_time_past)
                    else {
                        if (timer != null) {
                            Logd(TAG) { "triggerTime: ${timer.triggerTime} $triggerTime" }
                            val timer_ = upsertBlkEmb(timer) { it.triggerTime = triggerTime }
                            cb(timer_)
                            reset(timer_)
                        } else if (episode != null) playEpisodeAtTime(triggerTime, episode.id, isRepeat)
                        onDismiss()
                    }
                } catch (e: Throwable) {
                    wantText = context.getString(R.string.edit_timee_error) + ": " + e.message
                    Logs(TAG, wantText)
                }
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun IgnoreEpisodesDialog(selected: List<Episode>, onDismiss: () -> Unit) {
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val message = stringResource(R.string.ignore_episodes_confirmation_msg)
            Text(message + ": ${selected.size}")
            Text(stringResource(R.string.reason_to_delete_msg))
            val textState = rememberTextFieldState(initialText = "")
            BasicTextField(state = textState, textStyle = TextStyle(fontSize = 16.sp, color = textColor), modifier = Modifier.fillMaxWidth().trackAsTextField().padding(start = 10.dp, end = 10.dp, bottom = 10.dp).height(100.dp).border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
            Button(onClick = {
                appIOScope.launch {
                    try {
                        realm.write {
                            for (e in selected) {
                                val hasAlmostEnded = e.hasAlmostEnded()
                                findLatest(e)?.let {
                                    it.setPlayState(EpisodeState.IGNORED, hasAlmostEnded)
                                    it.addComment("Reason to ignore:\n${textState.text}")
                                }
                            }
                        }
                        for (e in selected) {
                            val shouldAutoDelete = e.feed != null && allowForAutoDelete(e.feed!!)
                            if (shouldAutoDelete) {
                                val e_ = deleteMedia(e)
                                if (appPrefsFlow!!.value.deleteRemovesFromQueue) removeFromAllQueues(listOf(e_), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                            } else if (appPrefsFlow!!.value.removeFromQueueMarkPlayed) removeFromAllQueues(listOf(e), exceptActQueue = actQueueFlow.value.keepInQueueAfterPlay)
                        }
                    } catch (e: Throwable) { Logs("IgnoreEpisodesDialog", e) }
                }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun FutureStateDialog(selected: List<Episode>, state: EpisodeState, onDismiss: () -> Unit) {
    val message = stringResource(R.string.repeat_episodes_msg)
    CommonPopupCard(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(message + ": ${selected.size}")
            var intervals = remember { if (selected.size == 1) selected[0].feed?.repeatIntervals?.toMutableList() else null }
            if (intervals.isNullOrEmpty()) intervals = DEFAULT_INTERVALS.toMutableList()
            val units = INTERVAL_UNITS.map { stringResource(it) }
            var sel by remember { mutableIntStateOf(2) }
            for (i in intervals.indices) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = i==sel, onClick = { sel = i })
                    NumberEditor(intervals[i], label = units[i], nz = false, instant = true, modifier = Modifier.width(150.dp)) { intervals[i] = it }
                }
            }
            Button(onClick = {
                appIOScope.launch {
                    try {
                        val interval = intervalMillis(intervals[sel], sel)
                        val dueTime = interval + nowInMillis()
                        realm.write {
                            for (e in selected) {
                                val hasAlmostEnded = e.hasAlmostEnded()
                                findLatest(e)?.let {
                                    it.setPlayState(state, hasAlmostEnded)
                                    it.repeatTime = dueTime
                                    it.repeatInterval = interval
                                }
                            }
                        }
                    } catch (e: Throwable) { Logs("AgainEpisodesDialog", e) }
                }
                onDismiss()
            }) { Text(stringResource(R.string.confirm_label)) }
        }
    }
}

@Composable
fun MulticastDialog(selected: List<Episode>, onDismiss: ()->Unit) {
    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()
    val udpPort = rememberTextFieldState(initialText = appAttribs.udpPort.toString())
    val synthName = rememberTextFieldState(initialText = "")
    var receivers by remember { mutableStateOf<List<DiscoveredReceiver>>(listOf()) }
    val sendJobs = remember { mutableStateMapOf<String, Job>() }
    var started by remember { mutableStateOf(false) }
    val port = remember(udpPort.text) { udpPort.text.toString().toIntOrNull()?:0 }
    LaunchedEffect(port) {
        receivers = emptyList()
        listenForUDPBroadcasts(port) { list ->
            if (list.isNotEmpty()) receivers = list
            Logd("MulticastDialog") { "number of receivers: ${list.size}" }
        }
    }
    fun cleanup() {
        sendJobs.forEach { it.value.cancel() }
        onDismiss()
    }
    LaunchedEffect(sendJobs.size) {
        Logd(TAG) { "LaunchedEffect(sendJobs.size) ${sendJobs.size}" }
        if (sendJobs.isNotEmpty()) started = true
        if (started && sendJobs.isEmpty()) cleanup()
    }
    DisposableEffect(Unit) { onDispose { cleanup() } }

    AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = {  },
        title = { Text(stringResource(R.string.multicast_to_devices), style = CustomTextStyles.titleCustom) },
        text = {
            Column {
                Text(stringResource(R.string.send_to_device_sum))
                TextField(state = udpPort, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text(stringResource(R.string.broadcast_port)) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField().padding(end = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(10.dp)) {
                    for ((_, _, name) in receivers) FilterChip(label = { Text(name) }, selected = false, onClick = {})
                }
                TextField(state = synthName, label = { Text(stringResource(R.string.synthetic)) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.trackAsTextField().padding(end = 8.dp))
            }
        },
        confirmButton = {
            TextButton(enabled = sendJobs.isEmpty() && receivers.isNotEmpty(), onClick = {
                val port = udpPort.text.toString().toIntOrNull()?:0
                if (port != appAttribs.udpPort) appIOScope.launch { upsert(appAttribs) { it.udpPort = port } }
                for ((ip, port) in receivers) {
                    val job = sendEpisodes(ip, port, synthName.text.toString(), selected) {
                        sendJobs[ip]?.let { j ->
                            Logd(TAG) { "closing job: $ip ${sendJobs.size}" }
                            j.cancel()
                            sendJobs.remove(ip)
                        }
                    }
                    sendJobs[ip] = job
                }
            }) { Text(stringResource(R.string.send)) }
        },
        dismissButton = { TextButton(onClick = { cleanup() }) { Text(stringResource(R.string.cancel_label)) } }
    )
}

@Composable
fun ConfirmAddToFeed(onDismiss: () -> Unit, cb: suspend (Feed)-> Unit) {
    var synthetics by remember { mutableStateOf(feedsMap.values.filter { it.id in 1..1000 }) }
    Dialog(onDismissRequest = { onDismiss() }) {
        Card(modifier = Modifier.padding(16.dp).height(350.dp), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, borderColor)) {
            var toFeed by remember { mutableStateOf<Feed?>(null) }
            var showComfirmButton by remember { mutableStateOf(toFeed != null) }
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_to_feed), color = textColor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(text = stringResource(R.string.add_to_synthetic_note), style = MaterialTheme.typography.labelSmall, color = textColor)
                var showNewFeedField by remember { mutableStateOf(false) }
                if (!showNewFeedField) LazyColumn(modifier = Modifier.weight(1f).padding(start = 10.dp, end = 10.dp), verticalArrangement = Arrangement.Top) {
                    if (synthetics.isNotEmpty()) items(synthetics, key = { it.id }) { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = toFeed == f, onClick = { toFeed = f; showComfirmButton = true })
                            Text(f.title ?: stringResource(R.string.kuchusen_no_title), color = textColor)
                        }
                    }
                    item(key = "show_new_feed") { SkPill(stringResource(R.string.new_synthetic_feed), opens = true) { showNewFeedField = !showNewFeedField} }
                } else AmendSyntheticFeed(name_ = "", onDismiss = { showNewFeedField = false }) {
                    toFeed = it
                    synthetics += it
                    showNewFeedField = false
                    showComfirmButton = true
                }
                var showProgress by remember { mutableStateOf(false) }
                if (showComfirmButton) {
                    Button(onClick = {
                        showComfirmButton = false
                        showProgress = true
                        appIOScope.launch { cb(toFeed!!) }
                        onDismiss()
                    }) { Text(stringResource(R.string.confirm_label)) }
                }
                if (showProgress) CircularProgressIndicator(strokeWidth = 4.dp, modifier = Modifier.padding(start = 40.dp, end = 40.dp).width(30.dp).height(30.dp))
            }
        }
    }
}
