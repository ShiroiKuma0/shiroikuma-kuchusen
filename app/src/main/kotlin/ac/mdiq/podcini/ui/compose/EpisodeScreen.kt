package ac.mdiq.podcini.ui.compose

import ac.mdiq.podcini.storage.utils.div
import ac.mdiq.podcini.ui.house.EpisodeActs
import ac.mdiq.podcini.ui.house.EpisodePage
import ac.mdiq.podcini.ui.house.strokes
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.isPlaying
import ac.mdiq.podcini.playback.playerOf
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.sourcing.clientByEpisode
import ac.mdiq.podcini.sourcing.download.DownloadStatus
import ac.mdiq.podcini.sourcing.download.Downloader.Companion.downloadStatesFlow
import ac.mdiq.podcini.sourcing.download.exportMediaFiles
import ac.mdiq.podcini.sourcing.isExtFeed
import ac.mdiq.podcini.sourcing.loadChapters
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.canCheckMediaSize
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Timer
import ac.mdiq.podcini.storage.model.toTranscriptMeta
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.utils.internalDir
import ac.mdiq.podcini.storage.utils.persistedTrees
import ac.mdiq.podcini.storage.utils.toUF
import ac.mdiq.podcini.ui.actions.ActionButton
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.Combo
import ac.mdiq.podcini.ui.screens.FeedDetails
import ac.mdiq.podcini.ui.screens.SheetPos
import ac.mdiq.podcini.ui.screens.handleBackSubScreens
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.ui.screens.sheetState
import ac.mdiq.podcini.ui.utils.ShownotesCleaner
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.NetworkUtils.fetchHtmlSource
import ac.mdiq.podcini.utils.NetworkUtils.isImageDownloadAllowed
import ac.mdiq.podcini.utils.NetworkUtils.isMediaLink
import ac.mdiq.podcini.utils.NetworkUtils.limitDepth
import ac.mdiq.podcini.utils.formatShortFileSize
import ac.mdiq.podcini.utils.openInSystemDefault
import ac.mdiq.podcini.utils.shareText
import android.app.Activity.RESULT_OK
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.collection.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import ac.mdiq.podcini.ui.sk.m3.DropdownMenu
import ac.mdiq.podcini.ui.sk.m3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import androidx.core.text.parseAsHtml
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.xilinjia.krdb.ext.toRealmList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.dankito.readability4j.extended.Readability4JExtended
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "EpisodeScreen"

private const val MAX_CHUNK_LENGTH = 2000

private val readerNoteCache = LruCache<Long, String>(10)

var episodeForInfo by mutableStateOf<Episode?>(null)

/** [onClose] leaves the page. It lies over a list unless told otherwise; a page of its own has to go back instead. */
@Composable
fun EpisodeScreen(episode_: Episode, listFlow: StateFlow<List<Episode>> = MutableStateFlow(emptyList()), isExternal: Boolean = false, allowOpenFeed: Boolean = false, showClose: Boolean = true, onClose: () -> Unit = { episodeForInfo = null }) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context by rememberUpdatedState(LocalContext.current)
    val scope = rememberCoroutineScope()

    var episodeOrig by remember { mutableStateOf(episode_) }
    val theList by listFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var indexInList by remember { mutableIntStateOf(-1) }
    val episodeFlow = remember(episodeOrig.id) { listFlow.flatMapLatest { list ->
        indexInList = list.indexOfFirst { it.id == episodeOrig.id }
        val item = if (indexInList >= 0) list[indexInList] else null
        item?.let { flowOf(it) } ?: realm.query(Episode::class).query("id == ${episodeOrig.id}").asFlow().map { it.list.firstOrNull() } } }
    val eOfFlow by episodeFlow.collectAsStateWithLifecycle(initialValue = null)
    val episode = if (eOfFlow != null) eOfFlow!! else episodeOrig
    val episodeFeed = episode.feed
    var showHomeScreen by remember { mutableStateOf(false) }

    val comboAction = remember { Combo() }
    comboAction.ActionOptions()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    Logd(TAG) { "ON_CREATE episode downloaded: ${episode.downloaded}" }
                    Logd(TAG) { "ON_CREATE episode downloadurl: ${episode.downloadUrl}" }
                    Logd(TAG) { "ON_CREATE episode fileurl: ${episode.fileUrl}" }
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
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(showHomeScreen) {
        if (showHomeScreen) handleBackSubScreens.add(TAG)
        else handleBackSubScreens.remove(TAG)
        onDispose { handleBackSubScreens.remove(TAG) }
    }

    BackHandler(enabled = handleBackSubScreens.contains(TAG)) { showHomeScreen = false }

    var showShareDialog by remember { mutableStateOf(false) }
    var futureState by remember { mutableStateOf(EpisodeState.UNSPECIFIED) }
    var showAddTimerDialog by remember { mutableStateOf(false) }
    var showTimersDialog by remember { mutableStateOf(false) }
    var onTimer by remember { mutableStateOf(Timer()) }
    var showEditTimerDialog by remember { mutableStateOf(false) }
    var showTransDialog by remember { mutableStateOf(false) }
    var showTransMetaDialog by remember { mutableStateOf(false) }

    val client = remember(episode.id) { clientByEpisode(episode) }

    val appAttribs by appAttribsFlow!!.collectAsStateWithLifecycle()

    val timers = remember(episode.id, appAttribs ) { appAttribs.timetable.filter { it.episodeId == episode.id } }
    timers.forEach { Logd(TAG) { "timer: ${it.triggerTime}" } }

    val player = remember(episode.id) { playerOf(episode) }
    var cueIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(player?.status, showTransDialog, episode.id, episode.transcriptStartPos) {
        while (isActive && showTransDialog && player?.isPlaying == true) {
            val pos = player.getPosition() - episode.getCaptionStartPos()
            cueIndex = episode.captionIndexAt(pos.toLong()+500, cueIndex)
            delay(500.milliseconds)
        }
    }

    val mediaExportPathLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        if (result.resultCode != RESULT_OK || result.data?.data == null) return@rememberLauncherForActivityResult
        val uri = result.data!!.data!!
        persistedTrees.add(uri)
//        val flags = result.data!!.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        getAppContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        appIOScope.launch { exportMediaFiles(episode, uri.toUF()) }
    }

    @Composable
    fun OpenDialogs() {
        if (futureState in listOf(EpisodeState.AGAIN, EpisodeState.FOREVER, EpisodeState.LATER)) FutureStateDialog(listOf(episode), futureState, onDismiss = { futureState = EpisodeState.UNSPECIFIED })
        if (showShareDialog) ShareDialog(episode) { showShareDialog = false }

        if (showEditTimerDialog) EditTimerDialog(timer = onTimer, onDismiss = { showEditTimerDialog = false }, cb = { onTimer = it })

        if (showAddTimerDialog) EditTimerDialog(episode = episode) { showAddTimerDialog = false }

        if (showTimersDialog) EpisodeTimersDialog(episode, { showTimersDialog = false }) { onTimer = it; showEditTimerDialog = true }

        if (showTransMetaDialog) CommonPopupCard(onDismiss = { showTransMetaDialog = false }) { TranscriptMeta(episode) }
    }

    OpenDialogs()

    var showAltActionsDialog by remember { mutableStateOf(false) }
    var actionButton by remember { mutableStateOf<ActionButton?>(null) }
    if (showAltActionsDialog) actionButton?.AltActionsDialog(isExternal, onDismiss = { showAltActionsDialog = false })
    val player0 by theatres[0].mPlayerFlow.collectAsStateWithLifecycle()
    val player1 by theatres[1].mPlayerFlow.collectAsStateWithLifecycle()
    val playWhenReady0 by player0?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf( false) }
    val playWhenReady1 by player1?.playWhenReadyFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf( false) }
    LaunchedEffect(key1 = playWhenReady0, playWhenReady1, episode) {
        actionButton = ActionButton(episode)
        actionButton?.type = when {
            isPlaying(episode) -> ButtonTypes.PAUSE
            episodeFeed != null && episodeFeed.isLocal -> ButtonTypes.PLAY_LOCAL
            episode.downloaded -> ButtonTypes.PLAY_ONE
            !episode.downloadUrl.isNullOrBlank() -> ButtonTypes.STREAM_ONE
            else -> ButtonTypes.NULL
        }
    }

    var sizeText by remember { mutableStateOf("") }
    LaunchedEffect(episode.id) {
        when {
            episode.size > 0 -> sizeText = formatShortFileSize(episode.size)
            isImageDownloadAllowed && canCheckMediaSize(episode) && !episode.isSizeSetUnknown() ->
                withContext(Dispatchers.IO) {
                    val sizeValue = if (episodeFeed?.prefStreamOverDownload == false) episode.fetchMediaSize() else 0L
                    sizeText = if (sizeValue <= 0) "" else formatShortFileSize(sizeValue)
                }
            else -> sizeText = ""
        }
    }
    var showChooseRatingDialog by remember { mutableStateOf(false) }
    if (showChooseRatingDialog) ChooseRatingDialog(listOf(episode)) { showChooseRatingDialog = false }
    val podcastName = remember(episodeFeed?.id, episode.origFeedTitle) {  if (episodeFeed != null) (if (episodeFeed.isSynthetic() && episode.origFeedTitle != null) episode.origFeedTitle!! else episodeFeed.title ?: "") else "" }
    val states by downloadStatesFlow.collectAsStateWithLifecycle()
    LaunchedEffect(states[episode.downloadUrl]) {
        val dlStats = states[episode.downloadUrl]
        if (dlStats != null) {
            actionButton?.processing?.intValue = if (dlStats is DownloadStatus.Running) dlStats.progress else -1
            if (dlStats == DownloadStatus.Completed) actionButton?.type = ButtonTypes.PLAY
        }
    }

    DismissOnPullDown(onDismiss = onClose) {
        if (showHomeScreen) EpisodeWebView(episode) { showHomeScreen = false }
        else {
            fun step(by: Int) {
                val newIndex = indexInList + by
                if (newIndex in theList.indices) episodeOrig = theList[newIndex]
                sheetState.value = SheetPos.Partial
            }
            EpisodePage(
                episode, podcastName, actionButton, player, cueIndex, timers = timers.size, size = sizeText, external = isExternal,
                acts = EpisodeActs(
                    onClose = if (showClose) onClose else null,
                    onPodcast = if (allowOpenFeed && episodeFeed != null) ({
                        navTo(FeedDetails(feedId = episodeFeed.id))
                        episodeForInfo = null
                        sheetState.value = SheetPos.Partial
                    }) else null,
                    onTimer = { if (timers.isEmpty()) showAddTimerDialog = true else showTimersDialog = true },
                    onTimerHold = { showAddTimerDialog = true },
                    onShare = { showShareDialog = true },
                    onWeb = { episode.linkOrFeedlink?.let { openInSystemDefault(it) } },
                    onAltActions = { showAltActionsDialog = true },
                    onTranscript = { showTransDialog = it },
                ),
                modifier = Modifier.statusBarsPadding().strokes(100.dp, onLeft = { step(1) }, onRight = { step(-1) }),
            ) { close ->
                @Composable
                fun act(res: Int, onClick: () -> Unit) = DropdownMenuItem(act = res, text = { Text(stringResource(res)) }, onClick = { onClick(); close() })
                act(R.string.set_rating_label) { showChooseRatingDialog = true }
                act(R.string.combo_action) { comboAction.performAction(episode) }
                if (!isExtFeed(episode.feed) && !episode.link.isNullOrBlank() && !isMediaLink(episode.link!!)) act(R.string.kuchusen_article) { showHomeScreen = true }
                if (!episode.link.isNullOrBlank()) act(R.string.share_url_label) { context.shareText(episode.link!!, R.string.share_url_label) }
                if (episode.transcriptMetas.isEmpty() && client?.attributes?.hasTranscripts == true) act(R.string.kuchusen_fetch_transcript) {
                    showTransMetaDialog = true
                    appIOScope.launch {
                        val captions = client.withProvider { it.getCaptionSpecs(episode.downloadUrl) }
                        if (!captions.isNullOrEmpty()) {
                            val tm = captions.map { it.toTranscriptMeta() }.toRealmList()
                            upsert(episode) { it.transcriptMetas = tm }
                            withContext(Dispatchers.Main) { showTransMetaDialog = true }
                        } else {
                            withContext(Dispatchers.Main) { showTransMetaDialog = false }
                            Logt(TAG, context.getString(R.string.kuchusen_no_transcripts))
                        }
                    }
                }
                if (!episode.podcastIndexChapterUrl.isNullOrBlank() || (client != null && !episode.downloadUrl.isNullOrBlank())) act(R.string.refetch_chapters) {
                    appIOScope.launch {
                        val size = loadChapters(episode = episode, true)
                        Logt(TAG, context.getString(R.string.kuchusen_chapters_fetched, size))
                    }
                }
                if (!episode.fileUrl.isNullOrBlank()) act(R.string.export_media) {
                    mediaExportPathLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                    })
                }
            }
        }
    }
}

@Composable
fun EpisodeWebView(episode: Episode, onBack: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context by rememberUpdatedState(LocalContext.current)

    var startIndex by remember { mutableIntStateOf(0) }
    var ttsSpeed by remember { mutableFloatStateOf(1.0f) }

    var readerText: String? by remember { mutableStateOf(null) }
    var cleanedNotes by remember { mutableStateOf<String?>(null) }
    var readerhtml: String? by remember { mutableStateOf(null) }
    var readMode by remember { mutableStateOf(true) }

    var ttsPlaying by remember {  mutableStateOf(false) }
    var jsEnabled by remember { mutableStateOf(false) }
    var webUrl by remember { mutableStateOf("") }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val episodeFeed = remember { episode.feed }

    fun prepareContent() {
        when {
            readMode -> {
                appIOScope.launch {
                    if (!episode.link.isNullOrBlank()) {
                        cleanedNotes = readerNoteCache[episode.id]
                        if (cleanedNotes == null) {
                            if (episode.transcript == null) {
//                                val client = clientByEpisode(episode)
//                                val htmlSource = if (client != null) {
//                                    ""    // TODO: how to do
//                                } else {
//                                    fetchHtmlSource(episode.link!!)
//                                }
                                val link = episode.link!!
                                Logd(TAG) { "prepareContent link: $link"}
                                val article = if (link.isBlank() || isMediaLink(link)) null else {
                                    val htmlSource = fetchHtmlSource(link)
                                    if (htmlSource.isEmpty()) null else try { Readability4JExtended(link, limitDepth(htmlSource, link)).parse()
                                    } catch (e: StackOverflowError) {
                                        Loge(TAG, "HTML too deeply nested: $link")
                                        null
                                    }
                                }
                                readerText = article?.textContent
                                readerhtml = article?.contentWithDocumentsCharsetOrUtf8
                            } else {
                                readerhtml = episode.transcript
                                readerText = readerhtml?.parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
                            }
                            if (!readerhtml.isNullOrBlank()) {
                                val shownotesCleaner = ShownotesCleaner()
                                cleanedNotes = shownotesCleaner.processShownotes(readerhtml!!, 0)
                                appIOScope.launch { upsert(episode) { it.setTranscriptIfLonger(readerhtml) } }
                                readerNoteCache.put(episode.id, cleanedNotes!!)
                            }
                        }
                    }
                    if (!cleanedNotes.isNullOrBlank()) {
                        val file = internalDir / "test_content.html"
                        file.writeString(cleanedNotes ?: "No content")
                        if (tts == null) {
                            tts = TextToSpeech(context) { status: Int ->
                                if (status == TextToSpeech.SUCCESS) {
                                    if (!episodeFeed?.langSet.isNullOrEmpty()) {
                                        val lang = episodeFeed.langSet.first()
                                        val result = tts?.setLanguage(Locale.forLanguageTag(lang))
                                        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                                            Loge(TAG, context.getString(R.string.language_not_supported_by_tts) + lang)
                                    }
                                    Logt(TAG, "TTS init success")
                                } else Loge(TAG, context.getString(R.string.tts_init_failed))
                            }
                        }
                        withContext(Dispatchers.Main) { readMode = true }
                    } else Loge(TAG, context.getString(R.string.web_content_not_available))
                }
            }
            !episode.link.isNullOrBlank() -> {
                webUrl = episode.link!!
                readMode = false
            }
            else -> Loge(TAG, context.getString(R.string.web_content_not_available))
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> {
                    if (!episode.link.isNullOrEmpty()) prepareContent()
                    else Loge(TAG, context.getString(R.string.web_content_not_available))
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
            tts?.stop()
            tts?.shutdown()
            tts = null
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    @Composable
    fun Toolbar() {
        var expanded by remember { mutableStateOf(false) }
        val context = LocalContext.current
        Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Back or drawer", modifier = Modifier.padding(7.dp).rotate(180f).clickable(onClick = onBack))
            Spacer(Modifier.weight(1f))
            if (readMode && tts != null) {
                val iconRes = if (ttsPlaying) R.drawable.ic_pause else R.drawable.ic_play_24dp
                IconButton(onClick = {
                    if (tts!!.isSpeaking) tts?.stop()
                    if (!ttsPlaying) {
                        ttsPlaying = true
                        if (!readerText.isNullOrEmpty()) {
                            ttsSpeed = episodeFeed?.playSpeed ?: 1.0f
                            tts?.setSpeechRate(ttsSpeed)
                            while (startIndex < readerText!!.length) {
                                val endIndex = minOf(startIndex + MAX_CHUNK_LENGTH, readerText!!.length)
                                val chunk = readerText!!.substring(startIndex, endIndex)
                                tts?.speak(chunk, TextToSpeech.QUEUE_ADD, null, null)
                                startIndex += MAX_CHUNK_LENGTH
                            }
                        }
                    } else ttsPlaying = false
                }) { Icon(imageVector = ImageVector.vectorResource(iconRes), contentDescription = "home") }
            }
            val showJSIconRes = if (readMode) R.drawable.outline_eyeglasses_24 else R.drawable.javascript_icon_245402
            IconButton(onClick = { jsEnabled = !jsEnabled }) { Icon(imageVector = ImageVector.vectorResource(showJSIconRes), contentDescription = "JS") }
            IconButton(onClick = {
                readMode = !readMode
                Logd(TAG) { "readMode: $readMode" }
                jsEnabled = false
                prepareContent()
            }) { Icon(imageVector = Icons.Filled.Home, tint = if (readMode) textColor else buttonColor, contentDescription = "switch home") }
            Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Menu") }
                DropdownMenu(expanded = expanded, border = BorderStroke(1.dp, borderColor), onDismissRequest = { expanded = false }) {
                    if (readMode && !readerhtml.isNullOrBlank()) DropdownMenuItem(act = R.string.share_notes_label, text = { Text(stringResource(R.string.share_notes_label)) }, onClick = {
                        val shareText = readerhtml!!.parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
                        context.shareText(shareText, R.string.share_notes_label)
                        expanded = false
                    })
                }
            }
        }
    }

    fun Color.toHex(): String {
        val red = (red * 255).toInt().toString(16).padStart(2, '0')
        val green = (green * 255).toInt().toString(16).padStart(2, '0')
        val blue = (blue * 255).toInt().toString(16).padStart(2, '0')
        return "#$red$green$blue"
    }

    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth().padding(3.dp), border = BorderStroke(3.dp, borderColor)) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface)) {
            Toolbar()
            if (readMode) {
                val backgroundColor = MaterialTheme.colorScheme.background.toHex()
                val textColor = MaterialTheme.colorScheme.onBackground.toHex()
                val primaryColor = MaterialTheme.colorScheme.primary.toHex()
                AndroidView(modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = jsEnabled
                            settings.domStorageEnabled = true
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val url = request?.url?.toString() ?: return false
                                    openInSystemDefault(url)
                                    return true
                                }
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val isEmpty = view?.title.isNullOrEmpty() && view?.contentDescription.isNullOrEmpty()
                                    if (isEmpty) Logd(TAG) { "content is empty" }
                                    view?.evaluateJavascript("document.querySelectorAll('[hidden]').forEach(el => el.removeAttribute('hidden'));", null)
                                }
                                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                    view?.let { v->
                                        (v.parent as? ViewGroup)?.removeView(v)
                                        v.destroy()
                                    }
                                    Loge(TAG, "WebViewClient failure")
                                    return true
                                }
                            }
                        }
                    },
                    update = { webView ->
                        webView.settings.javaScriptEnabled = jsEnabled
                        val htmlContent = """
                            <html>
                                <style>
                                    body {
                                        background-color: $backgroundColor;
                                        color: $textColor;
                                    }
                                    a {
                                        color: ${primaryColor};
                                    }
                                </style>
                                <body>${cleanedNotes ?: "No notes"}</body>
                            </html>
                        """.trimIndent()
                        webView.loadDataWithBaseURL("about:blank", htmlContent, "text/html", "utf-8", null)
                    })
            } else {
                //                    val navigator = rememberWebViewNavigator()
                //                    val webViewState = rememberWebViewState(webUrl) {
                //                        logSeverity = KLogSeverity.Info
                //                        desktopWebSettings.transparent = true
                //                        backgroundColor = Color.White
                //                    }
                //                    val jsBridge = rememberWebViewJsBridge(navigator)
                //                    val webViewContent = remember(webViewState, navigator, jsBridge) {
                //                        movableContentOf<Modifier> { webViewModifier -> WebView(state = webViewState, navigator = navigator, webViewJsBridge = jsBridge, modifier = webViewModifier) } }
                //                    webViewContent(Modifier.weight(1f, fill = true).fillMaxWidth())

                AndroidView(modifier = Modifier.fillMaxSize(),
                    factory = {
                        WebView(it).apply {
                            settings.javaScriptEnabled = jsEnabled
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val isEmpty = view?.title.isNullOrEmpty() && view?.contentDescription.isNullOrEmpty()
                                    if (isEmpty) Logd(TAG) { "content is empty" }
                                }
                                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                    view?.let { v->
                                        (v.parent as? ViewGroup)?.removeView(v)
                                        v.destroy()
                                    }
                                    Loge(TAG, "WebViewClient failure")
                                    return true
                                }
                            }
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.setSupportZoom(true)
                        }
                    },
                    update = {
                        it.settings.javaScriptEnabled = jsEnabled
                        it.loadUrl(webUrl)
                    })
            }
        }
    }
}
