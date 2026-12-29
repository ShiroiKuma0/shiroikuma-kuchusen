package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.BasePlayer
import ac.mdiq.podcini.playback.PlaybackStarter
import ac.mdiq.podcini.playback.SleepManager.Companion.isSleepTimerActive
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.playback.ensureAController
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.storage.database.fallbackSpeed
import ac.mdiq.podcini.storage.database.fastForwardSecs
import ac.mdiq.podcini.storage.database.rewindSecs
import ac.mdiq.podcini.storage.database.skipforwardSpeed
import ac.mdiq.podcini.storage.database.speedforwardSpeed
import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.storage.database.upsertBlk
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Mark
import ac.mdiq.podcini.storage.specs.EmbeddedChapterImage
import ac.mdiq.podcini.ui.compose.EpisodeDetails
import ac.mdiq.podcini.ui.compose.PlaybackSpeedFullDialog
import ac.mdiq.podcini.ui.compose.ShareDialog
import ac.mdiq.podcini.ui.compose.SleepTimerDialog
import ac.mdiq.podcini.ui.compose.TranscriptOverlay
import ac.mdiq.podcini.ui.compose.episodeForInfo
import ac.mdiq.podcini.ui.screens.AVPlayerVM
import ac.mdiq.podcini.ui.screens.FeedDetails
import ac.mdiq.podcini.ui.screens.Queues
import ac.mdiq.podcini.ui.screens.SheetPos
import ac.mdiq.podcini.ui.screens.VolumeDialog
import ac.mdiq.podcini.ui.screens.navTo
import ac.mdiq.podcini.ui.screens.sheetState
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkDivider
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.skPillFrame
import ac.mdiq.podcini.ui.sk.skPillShape
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.formatLargeIntegerBrief
import ac.mdiq.podcini.utils.formatNumberKmp
import ac.mdiq.podcini.utils.openInSystemDefault
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val TAG = "Player"

/** The heights of the bottom bar: one player, two players with the balance between them. */
const val PLAYER_BAR = 118
const val PLAYER_BARS = 252

/** What the controls of the player do; the same behind the bottom bar and the full screen. */
class PlayerActs(private val vm: AVPlayerVM, private val player: BasePlayer?, private val episode: Episode?) {
    private val playing get() = player?.isPlaying == true

    fun playPause() {
        val e = episode ?: return
        if (vm.showPlayButton) endClip()
        PlaybackStarter(e).shouldStreamThisTime(null).start(vm.playerId)
    }

    fun otherSpeed() { if (playing && fallbackSpeed > 0.1f) player?.toggleFallbackSpeed(fallbackSpeed) }
    fun back() { player?.seekDelta(-rewindSecs * 1000) }
    fun toStart() { player?.seekTo(0) }
    fun forward() { player?.seekDelta(fastForwardSecs * 1000) }
    fun fastForward() { if (playing && speedforwardSpeed > 0.1f) player?.speedForward(speedforwardSpeed) }

    /** Skips quickly at the set speed; with none set, goes to the next episode at once. */
    fun skip() { if (skipforwardSpeed > 0.1f) { if (playing) player?.speedForward(skipforwardSpeed) } else next() }
    fun next() { if (playing || player?.isPaused == true) player?.skip() }
    fun seek(ms: Int) { player?.seekTo(ms) }

    fun mark() {
        val e = episode
        if (e == null || player == null || !playing) return Loge(TAG, getAppContext().getString(R.string.kuchusen_mark_only_playing))
        val pos = player.getPosition().toLong()
        appIOScope.launch { upsert(e) { it.marks.add(Mark(pos)) } }
        Logt(TAG, getAppContext().getString(R.string.kuchusen_marked, clock(pos.toInt())))
    }

    fun clip() {
        if (episode == null || player == null || !playing) return Loge(TAG, getAppContext().getString(R.string.kuchusen_clip_only_playing))
        if (vm.clipStart == null) {
            vm.clipStart = player.getPosition().toLong()
            player.recordClip(vm.clipStart!!)
        } else endClip()
    }

    private fun endClip() {
        val start = vm.clipStart ?: return
        player?.recordClip(start, player.getPosition().toLong())
        vm.clipStart = null
    }
}

/** Goes to a place of an episode: in the player that has it, or by starting it there. */
fun playAt(episode: Episode, ms: Int) {
    val player = theatres.firstOrNull { it.mPlayerFlow.value?.curMediaFlow?.value?.id == episode.id }?.mPlayerFlow?.value
    if (player != null) {
        if (!player.isPlaying) player.play()
        player.seekTo(ms)
    } else {
        theatres[0].mPlayerFlow.value?.pause(false)
        val e = upsertBlk(episode) { it.position = ms }
        PlaybackStarter(e).shouldStreamThisTime(e.fileUrl == null).start(0)
    }
}

/** A quick sideways stroke over this element. */
@Composable
fun Modifier.strokes(distance: Dp = 150.dp, onLeft: () -> Unit, onRight: () -> Unit): Modifier {
    val left by rememberUpdatedState(onLeft)
    val right by rememberUpdatedState(onRight)
    val far = with(LocalDensity.current) { distance.toPx() }
    return pointerInput(far) {
        val tracker = VelocityTracker()
        var gone = 0f
        detectHorizontalDragGestures(
            onDragStart = { tracker.resetTracking(); gone = 0f },
            onDragEnd = { if (abs(gone) > far && abs(tracker.calculateVelocity().x) > 1500f) { if (gone < 0) left() else right() } },
        ) { change, amount ->
            tracker.addPosition(change.uptimeMillis, change.position)
            gone += amount
        }
    }
}

// ---------------------------------------------------------------- the bottom bar

/**
 * The player at the foot of every page: a framed card with the cover, the title, the seek bar split by chapter, and the
 * controls. A stroke to the left hides it, one to the right opens the sleep timer; the cover opens the full screen, held
 * it opens the podcast.
 */
@Composable
fun PlayerBar(vm: AVPlayerVM, modifier: Modifier = Modifier, onCover: () -> Unit) {
    val player_ by theatres[vm.playerId].mPlayerFlow.collectAsStateWithLifecycle()
    val player = player_
    val episode by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val position by player?.positionFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    val buffered by player?.bufferedPercentFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        ensureAController()
        onDispose {}
    }
    var showSpeed by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    if (showSpeed) PlaybackSpeedFullDialog(vm.playerId, indexDefault = 0, maxSpeed = 3f, onDismiss = { showSpeed = false })
    if (showVolume) VolumeDialog(vm) { showVolume = false }
    if (showSleep) SleepTimerDialog { showSleep = false }
    val acts = remember(vm, player, episode) { PlayerActs(vm, player, episode) }

    BoxWithConstraints(modifier.fillMaxWidth().height(PLAYER_BAR.dp).padding(horizontal = 6.dp, vertical = 3.dp)) {
        val wide = maxWidth >= 520.dp
        Row(
            Modifier.fillMaxSize().houseCard(frame = SkRole.PLAYER_FRAME, ground = SkRole.PLAYER_GROUND, radius = 18.dp)
                .strokes(onLeft = { sheetState.value = SheetPos.Hidden }, onRight = { showSleep = true }).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Cover(episode?.cover(), Modifier.size(if (wide) 92.dp else 64.dp).combinedClickable(onClick = onCover, onLongClick = { vm.episodeFeed?.let { navTo(FeedDetails(it.id)); sheetState.value = SheetPos.Partial } }))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(episode?.shortTitle() ?: stringResource(R.string.kuchusen_nothing_plays), color = ink(SkRole.PLAYER_TITLE), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onCover))
                SeekRow(episode, position, buffered, inLine = true) { acts.seek(it) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SpeedPill(vm.curPlaybackSpeed, onLongClick = { showVolume = true }) { showSpeed = true }
                    if (wide) MarkButton(player, acts, 40.dp)
                    SkipButton(rewindSecs, forward = false, size = 40.dp, onLongClick = acts::toStart, onClick = acts::back)
                    PlayButton(!vm.showPlayButton, size = 50.dp, onLongClick = acts::otherSpeed, onClick = acts::playPause)
                    SkipButton(fastForwardSecs, forward = true, size = 40.dp, onLongClick = acts::fastForward, onClick = acts::forward)
                    RoundButton(Icons.Rounded.SkipNext, stringResource(R.string.kuchusen_next), size = 40.dp, tint = SkRole.PLAYER_SKIP, onLongClick = acts::next, onClick = acts::skip)
                    if (wide) SleepPill { showSleep = true }
                }
            }
        }
    }
}

/** The mark button: a tap marks the place, a long press starts and ends a clip; while one is recorded it is a red dot. */
@Composable
private fun MarkButton(player: BasePlayer?, acts: PlayerActs, size: Dp) {
    val recording by player?.isRecordingFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    RoundButton(
        if (recording) Icons.Rounded.FiberManualRecord else Icons.Rounded.BookmarkAdd, stringResource(if (recording) R.string.kuchusen_clip_end else R.string.kuchusen_mark), size = size,
        tint = if (recording) SkRole.PLAYER_RECORDING else SkRole.PLAYER_MARK_ICON, onLongClick = acts::clip, onClick = if (recording) acts::clip else acts::mark,
    )
}

@Composable
private fun SpeedPill(speed: Float, onLongClick: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).clip(skPillShape()).skPillFrame(false, ink(SkRole.PILL_FRAME)).combinedClickable(onLongClick = onLongClick, onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Speed, stringResource(R.string.playback_speed), tint = ink(SkRole.PLAYER_SPEED_ICON), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(speedWords(speed), color = ink(SkRole.PILL_TEXT), fontSize = noteSize(), maxLines = 1)
    }
}

@Composable
private fun SleepPill(onClick: () -> Unit) {
    val on = isSleepTimerActive()
    Row(
        Modifier.height(36.dp).clip(skPillShape()).skPillFrame(on, ink(if (on) SkRole.PLAYER_SLEEP_ICON else SkRole.PILL_FRAME)).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Bedtime, null, tint = ink(SkRole.PLAYER_SLEEP_ICON), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(stringResource(R.string.kuchusen_sleep), color = ink(SkRole.PILL_TEXT), fontSize = noteSize(), maxLines = 1)
    }
}

private fun speedWords(speed: Float) = formatNumberKmp(speed.toDouble()) + "×"

/** The seek bar with the time played and the time left — beside it, or beneath; under a held finger it tells the place. */
@Composable
private fun SeekRow(episode: Episode?, position: Int, buffered: Int, inLine: Boolean, onSeek: (Int) -> Unit) {
    val duration = episode?.duration ?: 0
    var held by remember { mutableStateOf<Int?>(null) }
    val at = held ?: position
    val color = ink(SkRole.PLAYER_TIME)
    val size = noteSize()
    val chapters = remember(episode?.id, episode?.chapters?.size) { episode?.chapters?.toList().orEmpty() }
    @Composable fun played() = Text(clock(at), color = color, fontSize = size, fontWeight = if (held != null) FontWeight.Bold else null, maxLines = 1)
    @Composable fun left() = Text("−" + clock((duration - at).coerceAtLeast(0)), color = color, fontSize = size, maxLines = 1)
    if (inLine) Row(verticalAlignment = Alignment.CenterVertically) {
        played()
        SeekBar(duration, position, Modifier.weight(1f).padding(horizontal = 10.dp), chapters, buffered, onDrag = { held = it }, onSeek = onSeek)
        left()
    } else Column {
        SeekBar(duration, position, Modifier, chapters, buffered, onDrag = { held = it }, onSeek = onSeek)
        Row { played(); Spacer(Modifier.weight(1f)); left() }
    }
    val chapter = held?.let { ms -> chapters.lastOrNull { it.start <= ms }?.title }
    if (!inLine && chapter != null) Text(chapter, color = ink(SkRole.CHAPTER_ON), fontSize = size, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
}

// ---------------------------------------------------------------- the full screen

/**
 * The player over the whole screen: at the left what plays and its controls, at the right its chapters, notes, transcript
 * and the queue; beneath, the shelf of tools. On a narrow screen one under the other. A stroke to the right opens the
 * podcast's queue, one to the left the podcast.
 */
@Composable
fun PlayerPage(
    vm: AVPlayerVM, cueIndex: Int, onTranscript: (Boolean) -> Unit, modifier: Modifier = Modifier, video: (@Composable () -> Unit)? = null, cast: @Composable () -> Unit = {},
    menu: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    val player_ by theatres[vm.playerId].mPlayerFlow.collectAsStateWithLifecycle()
    val player = player_
    val episode_ by player?.curMediaFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val episode = episode_ ?: return
    val position by player?.positionFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    val buffered by player?.bufferedPercentFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    val acts = remember(vm, player, episode) { PlayerActs(vm, player, episode) }
    val chapters = remember(episode.id, episode.chapters.size) { episode.chapters.toList() }
    val chapter = chapters.indexOfLast { it.start <= position + 1000L }
    var tab by rememberSaveable { mutableStateOf("chapters") }
    val hasWords = episode.captionCues.isNotEmpty()
    val tabs = buildList {
        if (chapters.isNotEmpty()) add(HouseTab("chapters", stringResource(R.string.chapters_label), Icons.Rounded.FormatListNumbered, SkRole.TAB_ICON_CHAPTERS, chapters.size))
        add(HouseTab("notes", stringResource(R.string.kuchusen_notes), Icons.AutoMirrored.Rounded.Article, SkRole.TAB_ICON_NOTES))
        if (hasWords) add(HouseTab("transcript", stringResource(R.string.transcript), Icons.Rounded.Subtitles, SkRole.TAB_ICON_TRANSCRIPT))
        add(HouseTab("queue", stringResource(R.string.queue), Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.TAB_ICON_QUEUE))
    }
    val shown = if (tabs.any { it.key == tab }) tab else tabs.first().key
    LaunchedEffect(shown) { onTranscript(shown == "transcript") }
    DisposableEffect(Unit) { onDispose { onTranscript(false) } }

    fun openPodcast() {
        val feed = vm.episodeFeed ?: return
        navTo(FeedDetails(feedId = feed.id))
        episodeForInfo = null
        sheetState.value = SheetPos.Partial
    }

    @Composable
    fun Top() = Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.ExpandMore, stringResource(R.string.kuchusen_collapse), size = 44.dp) { sheetState.value = SheetPos.Partial }
        val words = stringResource(R.string.kuchusen_playing_from, "\u0001").split("\u0001")
        val name = ink(SkRole.EPISODE_PODCAST)
        Text(
            buildAnnotatedString {
                append(words[0])
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(vm.episodeFeed?.title.orEmpty()) }
                append(words.getOrElse(1) { "" })
            },
            color = name, fontSize = labelSize(), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp).clip(skPillShape()).clickable { openPodcast() }.padding(vertical = 8.dp),
        )
        cast()
        MoreButton(size = 44.dp, menu = menu)
    }

    @Composable
    fun Picture(at: Modifier) {
        val own = chapters.getOrNull(chapter)?.imageUrl
        val model: Any? = remember(episode.id, chapter) { if (own.isNullOrEmpty()) episode.cover() else EmbeddedChapterImage.getModelFor(episode, chapter)?.toString() ?: episode.cover() }
        if (video != null) Box(at, contentAlignment = Alignment.Center) { video() }
        else Box(at, contentAlignment = Alignment.Center) { Cover(model, Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true), radius = 18.dp) }
    }

    @Composable
    fun Words() {
        SelectionContainer {
            Text(episode.shortTitle(), color = ink(SkRole.PLAYER_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, lineHeight = (SkUi.size(SkSize.HEADING_SIZE) + 8).sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        }
        SeekRow(episode, position, buffered, inLine = false) { acts.seek(it) }
        StreamLine(vm, player, episode, position)
    }

    @Composable
    fun Transport() = Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Rounded.SkipPrevious, stringResource(R.string.kuchusen_previous_chapter), size = 46.dp, tint = SkRole.PLAYER_SKIP) {
            // The beginning of this chapter; within its first seconds, of the one before.
            val now = chapters.getOrNull(chapter)?.start ?: 0L
            acts.seek((if (position - now > 4000) now else chapters.getOrNull(chapter - 1)?.start ?: 0L).toInt())
        }
        SkipButton(rewindSecs, forward = false, size = 52.dp, onLongClick = acts::toStart, onClick = acts::back)
        PlayButton(!vm.showPlayButton, size = 74.dp, onLongClick = acts::otherSpeed, onClick = acts::playPause)
        SkipButton(fastForwardSecs, forward = true, size = 52.dp, onLongClick = acts::fastForward, onClick = acts::forward)
        RoundButton(Icons.Rounded.SkipNext, stringResource(R.string.kuchusen_next), size = 46.dp, tint = SkRole.PLAYER_SKIP, onLongClick = acts::next, onClick = acts::skip)
    }

    /** What the open tab shows; [bounded] when it stands in a pane of its own height. */
    @Composable
    fun TabContent(bounded: Boolean) {
        val pane = if (bounded) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier
        when (shown) {
            "chapters" -> ChapterList(chapters, episode.duration, chapter, pane.padding(vertical = 8.dp), onLink = { openInSystemDefault(it) }) { playAt(episode, chapters[it].start.toInt()) }
            "transcript" -> Box(if (bounded) Modifier.fillMaxSize() else Modifier.height(480.dp)) { TranscriptOverlay(episode, player, cueIndex, inPage = true) {} }
            "queue" -> QueueList(vm, episode, pane.padding(vertical = 8.dp))
            else -> Column(pane.padding(vertical = 8.dp)) { EpisodeDetails(episode, fetchWebdata = sheetState.value == SheetPos.Expanded, showChapters = false) }
        }
    }

    BoxWithConstraints(
        modifier.fillMaxSize().background(ink(SkRole.GROUND)).strokes(
            distance = 100.dp, onLeft = ::openPodcast,
            onRight = {
                val queue = vm.episodeFeed?.queue
                if (queue != null) {
                    navTo(Queues(id = queue.id))
                    sheetState.value = SheetPos.Partial
                } else Logt(TAG, getAppContext().getString(R.string.kuchusen_no_queue))
            },
        ).padding(horizontal = 12.dp),
    ) {
        if (maxWidth >= TWO_PANES) Column(Modifier.fillMaxSize()) {
            Top()
            Row(Modifier.weight(1f)) {
                Column(Modifier.weight(0.46f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Picture(Modifier.weight(1f).fillMaxWidth())
                    Words()
                    Transport()
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(0.54f).fillMaxHeight()) {
                    HouseTabBar(tabs, shown) { tab = it }
                    Box(Modifier.weight(1f)) { TabContent(bounded = true) }
                }
            }
            Shelf(vm, player, episode, acts)
        } else Column(Modifier.fillMaxSize()) {
            Top()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Picture(Modifier.fillMaxWidth().heightIn(max = 340.dp))
                Words()
                Transport()
                Shelf(vm, player, episode, acts)
                HouseTabBar(tabs, shown) { tab = it }
                TabContent(bounded = false)
            }
        }
    }
}

/** The dim line under the times: what is played — format, channels, rate — and, at another speed, the time really left. */
@Composable
private fun StreamLine(vm: AVPlayerVM, player: BasePlayer?, episode: Episode, position: Int) {
    val bitrate by player?.streamsManager?.bitrateFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    val resolution by player?.streamsManager?.resolutionFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf("") }
    val mime by player?.mimeTypeFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf("") }
    val channels by player?.channelCountFlow?.collectAsStateWithLifecycle() ?: remember { mutableIntStateOf(0) }
    val speed by player?.curPlayerSpeedFlow?.collectAsStateWithLifecycle() ?: remember { mutableFloatStateOf(1f) }
    val parts = buildList {
        if (mime.isNotBlank()) add(mime)
        if (channels > 0) add(stringResource(R.string.kuchusen_channels, channels))
        if (bitrate > 0) add(formatLargeIntegerBrief(bitrate) + "bps")
        if (resolution.isNotBlank()) add(resolution)
        if (episode.timeSpent > 0) add(stringResource(R.string.kuchusen_spent, clock(episode.timeSpent.toInt())))
        if (speed > 0 && abs(speed - 1f) > 0.001f) add(stringResource(R.string.kuchusen_left_at_speed, speedWords(speed), clock(((episode.duration - position).coerceAtLeast(0) / speed).toInt())))
    }
    if (parts.isNotEmpty()) Text(parts.joinToString(" · "), color = ink(SkRole.TEXT_NOTE), fontSize = (SkUi.size(SkSize.NOTE_SIZE) - 2).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

/** The shelf of tools: speed, mark, sleep, clip, volume, queue, share. */
@Composable
private fun Shelf(vm: AVPlayerVM, player: BasePlayer?, episode: Episode, acts: PlayerActs) {
    var showSpeed by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    if (showSpeed) PlaybackSpeedFullDialog(vm.playerId, indexDefault = 0, maxSpeed = 3f, onDismiss = { showSpeed = false })
    if (showVolume) VolumeDialog(vm) { showVolume = false }
    if (showSleep) SleepTimerDialog { showSleep = false }
    if (showShare) ShareDialog(episode) { showShare = false }
    val recording by player?.isRecordingFlow?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).houseCard(frame = SkRole.PLAYER_FRAME, ground = SkRole.PLAYER_GROUND, radius = 18.dp).padding(horizontal = 4.dp, vertical = 4.dp)) {
        val each = Modifier.weight(1f)
        ToolButton(Icons.Rounded.Speed, speedWords(vm.curPlaybackSpeed), SkRole.PLAYER_SPEED_ICON, each) { showSpeed = true }
        ToolButton(Icons.Rounded.BookmarkAdd, stringResource(R.string.kuchusen_mark), SkRole.PLAYER_MARK_ICON, each, onClick = acts::mark)
        ToolButton(Icons.Rounded.Bedtime, stringResource(R.string.kuchusen_sleep), SkRole.PLAYER_SLEEP_ICON, each, on = isSleepTimerActive()) { showSleep = true }
        ToolButton(Icons.Rounded.FiberManualRecord, stringResource(if (recording) R.string.kuchusen_clip_end else R.string.kuchusen_clip), if (recording) SkRole.PLAYER_RECORDING else SkRole.PLAYER_CLIP_ICON, each, on = recording, onClick = acts::clip)
        ToolButton(Icons.AutoMirrored.Rounded.VolumeUp, stringResource(R.string.kuchusen_volume), SkRole.PLAYER_VOLUME_ICON, each) { showVolume = true }
        ToolButton(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.queue), SkRole.PLAYER_QUEUE_ICON, each) {
            navTo(Queues(id = actQueueFlow.value.id))
            sheetState.value = SheetPos.Partial
        }
        ToolButton(Icons.Rounded.Share, stringResource(R.string.share_label), SkRole.PLAYER_SHARE_ICON, each) { showShare = true }
    }
}

/** The queue that plays: a tap plays an episode, a long press opens its page. */
@Composable
private fun QueueList(vm: AVPlayerVM, now: Episode, modifier: Modifier) {
    val queue by actQueueFlow.collectAsStateWithLifecycle()
    val episodes by produceState<List<Episode>?>(null, queue.id, now.id) { value = withContext(Dispatchers.IO) { queue.episodesSorted } }
    Column(modifier.fillMaxWidth()) {
        val list = episodes ?: return@Column
        if (list.isEmpty()) Text(stringResource(R.string.kuchusen_queue_empty), color = ink(SkRole.TEXT_NOTE), fontSize = labelSize(), modifier = Modifier.padding(12.dp))
        else Text(queue.name + " · " + episodesWords(list.size), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        list.take(100).forEach { e ->
            val on = e.id == now.id
            Row(
                Modifier.fillMaxWidth().clip(skPillShape()).then(if (on) Modifier.skPillFrame(true, ink(SkRole.CHAPTER_ON)) else Modifier)
                    .combinedClickable(onClick = { if (!on) PlaybackStarter(e).shouldStreamThisTime(null).start(vm.playerId) }, onLongClick = { episodeForInfo = e; sheetState.value = SheetPos.Partial }).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(e.cover(), Modifier.size(40.dp), radius = 8.dp)
                Spacer(Modifier.width(10.dp))
                Text(e.shortTitle(), color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = if (on) FontWeight.Bold else null, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                if (e.duration > 0) Text(if (e.position > 0) leftWords(e.duration, e.position) else lengthWords(e.duration.toLong()), color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), modifier = Modifier.widthIn(max = 120.dp))
            }
            if (!on) SkDivider(Modifier.padding(horizontal = 12.dp))
        }
    }
}

/** The three lines of the transcript round the place that is spoken; a tap goes to a line. */
@Composable
fun CaptionStrip(episode: Episode, player: BasePlayer?, cueIndex: Int, modifier: Modifier = Modifier) {
    if (cueIndex < 0) return
    Column(modifier.fillMaxWidth()) {
        for (i in cueIndex - 1..cueIndex + 1) {
            val cue = episode.captionCues.getOrNull(i) ?: continue
            val now = i == cueIndex
            Text(cue.speaker.takeIf { !it.isNullOrBlank() }?.let { "$it: " }.orEmpty() + cue.text, color = ink(if (now) SkRole.LIST_PRIMARY else SkRole.LIST_SECONDARY), fontSize = labelSize(), fontWeight = if (now) FontWeight.Bold else null,
                modifier = Modifier.fillMaxWidth().clickable { player?.seekTo(cue.startMs.toInt() + episode.getCaptionStartPos()) }.padding(vertical = 3.dp))
        }
    }
}
