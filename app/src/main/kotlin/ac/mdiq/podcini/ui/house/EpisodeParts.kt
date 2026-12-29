package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.BasePlayer
import ac.mdiq.podcini.playback.actQueueFlow
import ac.mdiq.podcini.sourcing.clientByEpisode
import ac.mdiq.podcini.sourcing.download.DownloadStatus
import ac.mdiq.podcini.sourcing.download.Downloader.Companion.downloadStatesFlow
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.shared.Accessibility
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.specs.MediaType
import ac.mdiq.podcini.storage.specs.Rating
import ac.mdiq.podcini.ui.actions.ActionButton
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.playActions
import ac.mdiq.podcini.ui.actions.streamActions
import ac.mdiq.podcini.ui.compose.EpisodeDetails
import ac.mdiq.podcini.ui.compose.LayoutMode
import ac.mdiq.podcini.ui.compose.PutToQueueDialog
import ac.mdiq.podcini.ui.compose.ShareDialog
import ac.mdiq.podcini.ui.compose.StatusRowMode
import ac.mdiq.podcini.ui.compose.TranscriptOverlay
import ac.mdiq.podcini.utils.stripDateTimeLines
import ac.mdiq.podcini.ui.sk.HouseTab
import ac.mdiq.podcini.ui.sk.HouseTabBar
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.skPillFrame
import ac.mdiq.podcini.ui.sk.skPillShape
import ac.mdiq.podcini.utils.formatDateTimeFlex
import ac.mdiq.podcini.utils.formatLargeInteger
import ac.mdiq.podcini.utils.formatShortFileSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// ---------------------------------------------------------------- states

/** The word of a play state, as the filters have it. */
fun EpisodeState.word(): Int = when (this) {
    EpisodeState.UNSPECIFIED -> R.string.unspecified
    EpisodeState.ERROR -> R.string.error_label
    EpisodeState.BUILDING -> R.string.building
    EpisodeState.NEW -> R.string.new_label
    EpisodeState.UNPLAYED -> R.string.unplayed
    EpisodeState.LATER -> R.string.later
    EpisodeState.SOON -> R.string.soon
    EpisodeState.QUEUE -> R.string.in_queue
    EpisodeState.PROGRESS -> R.string.progressing
    EpisodeState.AGAIN -> R.string.again
    EpisodeState.FOREVER -> R.string.forever
    EpisodeState.SKIPPED -> R.string.skipped
    EpisodeState.PLAYED -> R.string.played
    EpisodeState.PASSED -> R.string.passed
    EpisodeState.IGNORED -> R.string.ignored
}

/** The word of a rating. */
fun Rating.word(): Int = when (this) {
    Rating.TRASH -> R.string.trash
    Rating.BAD -> R.string.bad
    Rating.OK -> R.string.OK
    Rating.GOOD -> R.string.good
    Rating.SUPER -> R.string.Super
    else -> R.string.unrated
}

/** Its colour: its own role, and for the two that have none on the list of states, the queue's and the good one. */
@Composable
fun EpisodeState.ink(): Color = color ?: when (this) {
    EpisodeState.QUEUE -> ink(SkRole.EPISODE_QUEUE_ICON)
    EpisodeState.PROGRESS -> ink(SkRole.STATE_GOOD)
    else -> ink(SkRole.STATE_OTHER)
}

/** The state as its icon and its word in its colour; nothing for an episode that is simply unplayed. */
@Composable
fun StateMark(episode: Episode, modifier: Modifier = Modifier) {
    val state = remember(episode.playState) { EpisodeState.fromCode(episode.playState) }
    if (state == EpisodeState.UNPLAYED || state == EpisodeState.UNSPECIFIED) return
    val color = state.ink()
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(ImageVector.vectorResource(state.res), null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(state.word()), color = color, fontSize = noteSize(), fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Small(res: Int, says: String, role: SkRole = SkRole.LIST_SECONDARY) = Icon(ImageVector.vectorResource(res), says, tint = ink(role), modifier = Modifier.size(15.dp))

/** What an episode has, as small icons: video, rating, comment, to-dos, related ones, tags, marks, clips, chapters, transcripts. */
@Composable
private fun HasIcons(e: Episode) {
    if (e.mediaType == MediaType.VIDEO) Small(R.drawable.ic_videocam, "video")
    if (e.rating != Rating.UNRATED.code) Small(Rating.fromCode(e.rating).res, "rating", SkRole.PODCAST_RATE_ICON)
    if (e.downloaded) Icon(Icons.Rounded.DownloadDone, "downloaded", tint = ink(SkRole.EPISODE_DOWNLOAD_ICON), modifier = Modifier.size(15.dp))
    if (e.comment.isNotBlank()) Small(R.drawable.baseline_comment_24, "comment")
    if (e.todos.isNotEmpty()) Small(R.drawable.outline_task_alt_24, "todos")
    if (e.related.isNotEmpty()) Small(R.drawable.outline_brand_family_24, "related")
    if (e.tags.isNotEmpty()) Small(R.drawable.ic_tag, "tags")
    if (e.marks.isNotEmpty()) Small(R.drawable.outline_bookmark_flag_24, "marks")
    if (e.clips.isNotEmpty()) Small(R.drawable.baseline_fiber_manual_record_24, "clips")
    if (e.chapters.isNotEmpty()) Small(R.drawable.baseline_list_alt_24, "chapters")
    if (e.transcriptMetas.isNotEmpty()) Small(R.drawable.outline_closed_caption_24, "transcripts")
    if (e.captionCues.isNotEmpty()) Small(R.drawable.outline_description_24, "captions")
    if (e.accessibility >= Accessibility.MEMBERSHIP.code) Small(R.drawable.paid_24px, "accessibility", SkRole.WARNING)
}

// ---------------------------------------------------------------- the card of a list

/** What a card shows, beside the episode: how the list was asked to look. */
class CardLook(val layoutMode: Int = LayoutMode.Normal.code, val status: StatusRowMode = StatusRowMode.Normal, val cover: Boolean = true, val feedCover: Boolean = false, val button: Boolean = true)

/**
 * One episode of a list, as a card: cover, title, state, date – length – size, how far it is played with the time left, and
 * the one round button. The one in the player has the thick frame and its tools; a played one stands back. [lead] stands before
 * the cover: the handle of a list that is put in order by hand.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EpisodeCard(episode: Episode, look: CardLook, now: Boolean, playing: Boolean, selected: Boolean, action: ActionButton, onOpen: () -> Unit, onHold: () -> Unit, onCover: () -> Unit, onAction: () -> Unit, onAltActions: () -> Unit, lead: (@Composable () -> Unit)? = null) {
    val wide = look.layoutMode == LayoutMode.WideImage.code
    val short = remember(episode.id, episode.title) { episode.shortTitle() }
    val played = episode.playState >= EpisodeState.SKIPPED.code && !now
    Column(
        Modifier.fillMaxWidth().houseCard(main = now || selected, frame = if (now) SkRole.PODCAST_PLAYING_FRAME else SkRole.CARD_FRAME, ground = if (selected) SkRole.SELECTED_GROUND else SkRole.CARD_GROUND)
            .combinedClickable(onClick = onOpen, onLongClick = onHold).padding(horizontal = 12.dp, vertical = 9.dp).alpha(if (played) 0.62f else 1f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            lead?.invoke()
            if (look.cover) {
                val side = SkUi.dp(SkSize.EPISODE_COVER)
                Box(Modifier.combinedClickable(onClick = onCover, onLongClick = onHold)) {
                    Cover(episode.imageLocation(look.feedCover), if (wide) Modifier.width(side * 2.4f).height(side * 1.6f) else Modifier.size(side), radius = 10.dp)
                    val rating = episode.feed?.takeIf { it.useFeedImage() }?.rating ?: Rating.UNRATED.code
                    if (rating != Rating.UNRATED.code) Icon(ImageVector.vectorResource(Rating.fromCode(rating).res), "rating", tint = ink(SkRole.PODCAST_RATE_ICON), modifier = Modifier.align(Alignment.BottomStart).size(16.dp).background(ink(SkRole.CARD_GROUND)))
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                if (look.layoutMode == LayoutMode.FeedTitle.code) Text(episode.feed?.title.orEmpty(), color = ink(SkRole.EPISODE_PODCAST), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(short, color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), fontWeight = FontWeight.Bold, maxLines = if (wide) 3 else if (look.status == StatusRowMode.Comment) 1 else 2, overflow = TextOverflow.Ellipsis)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    StateMark(episode)
                    HasIcons(episode)
                    if (look.status == StatusRowMode.Normal) {
                        val line = remember(episode.id, episode.duration, episode.size, episode.pubDate, episode.viewCount, episode.likeCount) {
                            listOfNotNull(formatDateTimeFlex(episode.pubDate).trim().takeIf { episode.pubDate > 0 }, clock(episode.duration).takeIf { episode.duration > 0 }, formatShortFileSize(episode.size).takeIf { episode.size > 0 },
                                ("▶ " + formatLargeInteger(episode.viewCount)).takeIf { episode.viewCount > 0 }, ("♥ " + formatLargeInteger(episode.likeCount)).takeIf { episode.likeCount > 0 }).joinToString(" · ")
                        }
                        Text(line, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val words = when (look.status) {
                    StatusRowMode.Comment -> remember(episode.comment) { stripDateTimeLines(episode.comment).replace("\n", "  ") }
                    StatusRowMode.Tags -> episode.tags.joinToString(", ")
                    StatusRowMode.Todos -> episode.todos.filter { !it.completed }.joinToString(" | ") { it.title + if (it.dueTime > 0) " " + formatDateTimeFlex(it.dueTime) else "" }
                    else -> ""
                }
                if (words.isNotBlank()) Text(words, color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), maxLines = 3, overflow = TextOverflow.Ellipsis)
                DueLine(episode)
            }
            if (look.button) {
                Spacer(Modifier.width(10.dp))
                CardButton(episode, action, playing, onAction, onAltActions)
            }
        }
        if (look.button && episode.duration > 0 && (episode.position > 0 || now) && !played) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SeekBar(episode.duration, episode.position, Modifier.weight(1f), remember(episode.id, episode.chapters.size) { episode.chapters.toList() })
            Spacer(Modifier.width(12.dp))
            Text(leftWords(episode.duration, episode.position), color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), fontWeight = FontWeight.Bold)
        }
        if (now && look.button) NowTools(episode, onOpen, onAltActions)
    }
}

/** When an episode is due again, or when and how far it was played before it was skipped. */
@Composable
private fun DueLine(e: Episode) {
    val text = when (e.playState) {
        EpisodeState.AGAIN.code, EpisodeState.FOREVER.code, EpisodeState.LATER.code -> if (e.repeatTime > 0) stringResource(R.string.kuchusen_due, formatDateTimeFlex(e.repeatTime)) else ""
        EpisodeState.SKIPPED.code -> listOfNotNull(
            if (e.lastPlayedTime > 0) stringResource(R.string.kuchusen_last_played, formatDateTimeFlex(e.lastPlayedTime)) else null,
            if (e.playbackCompletionTime > 0) stringResource(R.string.kuchusen_finished, formatDateTimeFlex(e.playbackCompletionTime)) else null,
            if (e.playedDuration > 0) stringResource(R.string.kuchusen_spent, clock(e.playedDuration)) else null,
        ).joinToString(" · ")
        else -> ""
    }
    if (text.isBlank()) return
    val over = e.playState != EpisodeState.SKIPPED.code && ac.mdiq.podcini.shared.nowInMillis() > e.repeatTime
    Text(text, color = ink(if (over) SkRole.STATE_SOON else SkRole.LIST_SECONDARY), fontSize = noteSize(), fontWeight = if (over) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The round button of a card: play, pause, or what else the list offers, with the ring of a running download. */
@Composable
private fun CardButton(episode: Episode, action: ActionButton, playing: Boolean, onAction: () -> Unit, onAltActions: () -> Unit) {
    val type = action.type
    val plays = type in playActions || type in streamActions || type == ButtonTypes.PLAY_LOCAL || type == ButtonTypes.PAUSE
    val tint = when (type) {
        ButtonTypes.DOWNLOAD, ButtonTypes.DOWNLOAD_DIY -> SkRole.EPISODE_DOWNLOAD_ICON
        ButtonTypes.DELETE, ButtonTypes.CANCEL -> SkRole.ICON_DELETE
        else -> SkRole.PODCAST_PLAY
    }
    Box(contentAlignment = Alignment.Center) {
        RoundBox(stringResource(action.label), size = 44.dp, main = playing, frame = if (plays) SkRole.PODCAST_PLAY else SkRole.PILL_FRAME, onLongClick = onAltActions, onClick = onAction) {
            when {
                type == ButtonTypes.PAUSE -> Icon(Icons.Rounded.Pause, null, tint = ink(tint), modifier = Modifier.size(26.dp))
                type == ButtonTypes.PLAY || type == ButtonTypes.PLAY_LOCAL || type == ButtonTypes.STREAM -> Icon(Icons.Rounded.PlayArrow, null, tint = ink(tint), modifier = Modifier.size(28.dp))
                else -> Icon(ImageVector.vectorResource(action.drawable), null, tint = ink(tint), modifier = Modifier.size(24.dp))
            }
        }
        val part = action.processing.intValue
        if (part > -1) CircularProgressIndicator(progress = { 0.01f * part }, strokeWidth = 4.dp, color = ink(SkRole.PROGRESS), trackColor = Color.Transparent, modifier = Modifier.size(44.dp))
    }
}

/** The tools under the episode that plays: its notes, the queue, its download, sharing. */
@Composable
private fun NowTools(episode: Episode, onOpen: () -> Unit, onAltActions: () -> Unit) {
    var queueing by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    if (queueing) PutToQueueDialog(listOf(episode)) { queueing = false }
    if (sharing) ShareDialog(episode) { sharing = false }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallPill(stringResource(R.string.kuchusen_notes), Icons.AutoMirrored.Rounded.Article, SkRole.EPISODE_NOTES_ICON, onOpen)
        val inQueue = actQueueFlow.value.contains(episode)
        SmallPill(stringResource(if (inQueue) R.string.in_queue else R.string.queue), Icons.AutoMirrored.Rounded.PlaylistAdd, SkRole.EPISODE_QUEUE_ICON) { queueing = true }
        if (episode.size > 0) SmallPill(formatShortFileSize(episode.size), if (episode.downloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download, SkRole.EPISODE_DOWNLOAD_ICON) {
            if (episode.downloaded) onAltActions() else ActionButton(episode, typeInit = ButtonTypes.DOWNLOAD).onClick()
        }
        SmallPill(stringResource(R.string.share_label), Icons.Rounded.Share, SkRole.ICON_SHARE) { sharing = true }
    }
}

/** A low pill for a row of tools or for the right end of a heading. */
@Composable
fun SmallPill(label: String, icon: ImageVector? = null, tint: SkRole = SkRole.PILL_TEXT, onClick: () -> Unit) {
    Row(
        Modifier.height(34.dp).clip(skPillShape()).skPillFrame(false, ink(SkRole.PILL_FRAME)).clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = ink(tint), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = ink(SkRole.PILL_TEXT), fontSize = noteSize(), maxLines = 1)
    }
}

// ---------------------------------------------------------------- the episode's page

/** What the episode's page does outside itself. */
class EpisodeActs(
    val onClose: (() -> Unit)?, val onPodcast: (() -> Unit)?, val onTimer: () -> Unit, val onTimerHold: () -> Unit, val onShare: () -> Unit, val onWeb: () -> Unit,
    val onAltActions: () -> Unit, val onTranscript: (Boolean) -> Unit,
)

/**
 * The page of an episode: at the left its cover and everything that can be done with it, at the right the podcast, the
 * title, date – length – size, and the tabs with its chapters, its notes and its transcript. On a narrow screen one under
 * the other.
 */
@Composable
fun EpisodePage(episode: Episode, podcast: String, action: ActionButton?, player: BasePlayer?, cueIndex: Int, timers: Int, size: String, external: Boolean, acts: EpisodeActs, modifier: Modifier = Modifier, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val states by downloadStatesFlow.collectAsStateWithLifecycle()
    val loading = (states[episode.downloadUrl] as? DownloadStatus.Running)?.progress
    val here by player?.positionFlow?.collectAsStateWithLifecycle() ?: remember(episode.id, episode.position) { mutableIntStateOf(episode.position) }
    val chapters = remember(episode.id, episode.chapters.size) { episode.chapters.toList() }
    val chapter = if (here > 0) chapters.indexOfLast { it.start <= here + 1000L } else -1
    var queueing by remember { mutableStateOf(false) }
    if (queueing) PutToQueueDialog(listOf(episode)) { queueing = false }

    var tab by rememberSaveable { mutableStateOf("chapters") }
    val tabs = buildList {
        if (chapters.isNotEmpty()) add(HouseTab("chapters", stringResource(R.string.chapters_label), Icons.Rounded.FormatListNumbered, SkRole.TAB_ICON_CHAPTERS, chapters.size))
        add(HouseTab("notes", stringResource(R.string.kuchusen_notes), Icons.AutoMirrored.Rounded.Article, SkRole.TAB_ICON_NOTES))
        if (episode.captionCues.isNotEmpty()) add(HouseTab("transcript", stringResource(R.string.transcript), Icons.Rounded.Subtitles, SkRole.TAB_ICON_TRANSCRIPT))
    }
    val shown = if (tabs.any { it.key == tab }) tab else tabs.first().key
    LaunchedEffect(shown) { acts.onTranscript(shown == "transcript") }
    DisposableEffect(Unit) { onDispose { acts.onTranscript(false) } }

    @Composable
    fun Buttons(modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        val pause = action?.type == ButtonTypes.PAUSE
        SkPill(
            when {
                pause -> stringResource(R.string.pause_label)
                episode.position > 0 && episode.duration > episode.position -> stringResource(R.string.kuchusen_resume, lengthWords((episode.duration - episode.position).toLong()))
                episode.duration > 0 -> stringResource(R.string.kuchusen_play_length, lengthWords(episode.duration.toLong()))
                else -> stringResource(R.string.play_label)
            },
            main = true, fillWidth = true, icon = if (pause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, iconTint = ink(SkRole.EPISODE_PLAY_ICON), enabled = action != null && action.type != ButtonTypes.NULL,
            onLongClick = acts.onAltActions,
        ) { action?.onClick() }
        val client = remember(episode.id) { clientByEpisode(episode) }
        if (!external && episode.feed?.isLocal != true && client?.supportDownload != false) {
            val more = if (size.isBlank()) "" else " · $size"
            when {
                loading != null -> SkPill(stringResource(R.string.kuchusen_downloading, loading), fillWidth = true, icon = Icons.Rounded.Downloading, iconTint = ink(SkRole.EPISODE_DOWNLOAD_ICON)) { ActionButton(episode, typeInit = ButtonTypes.CANCEL).onClick() }
                episode.downloaded -> SkPill(stringResource(R.string.kuchusen_delete_download) + more, fillWidth = true, icon = Icons.Rounded.Delete, destructive = true) { ActionButton(episode, typeInit = ButtonTypes.DELETE).onClick() }
                !episode.downloadUrl.isNullOrBlank() -> SkPill(stringResource(R.string.download_label) + more, fillWidth = true, icon = Icons.Rounded.Download, iconTint = ink(SkRole.EPISODE_DOWNLOAD_ICON)) { ActionButton(episode, typeInit = ButtonTypes.DOWNLOAD).onClick() }
            }
        }
        if (!external) SkPill(stringResource(R.string.kuchusen_add_to_queue), fillWidth = true, opens = true, icon = Icons.AutoMirrored.Rounded.PlaylistAdd, iconTint = ink(SkRole.EPISODE_QUEUE_ICON)) { queueing = true }
        if (!external) SkPill(if (timers > 0) stringResource(R.string.kuchusen_timers, timers) else stringResource(R.string.kuchusen_timer), fillWidth = true, opens = true, icon = Icons.Rounded.Timer, iconTint = ink(SkRole.EPISODE_TIMER_ICON), onLongClick = acts.onTimerHold, onClick = acts.onTimer)
        SkPill(stringResource(R.string.share_label), fillWidth = true, opens = true, icon = Icons.Rounded.Share, iconTint = ink(SkRole.ICON_SHARE), onClick = acts.onShare)
        if (!episode.linkOrFeedlink.isNullOrBlank()) SkPill(stringResource(R.string.kuchusen_web_page), fillWidth = true, opens = true, icon = Icons.AutoMirrored.Rounded.OpenInNew, iconTint = ink(SkRole.EPISODE_WEB_ICON), onClick = acts.onWeb)
    }

    @Composable
    fun Top() = Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (acts.onClose != null) RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.kuchusen_close), size = 44.dp, onClick = acts.onClose)
        Spacer(Modifier.weight(1f))
        MoreButton(size = 44.dp, menu = menu)
    }

    @Composable
    fun Head() = Column {
        val open = acts.onPodcast
        Text(podcast + if (open != null) " ›" else "", color = ink(SkRole.EPISODE_PODCAST), fontSize = labelSize(), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clip(skPillShape()).then(if (open != null) Modifier.clickable(onClick = open) else Modifier).padding(vertical = 4.dp))
        val big = SkUi.size(SkSize.HEADING_SIZE) + 5
        SelectionContainer { Text(remember(episode.id, episode.title) { shortTitle(episode.title, podcast) }, color = ink(SkRole.EPISODE_TITLE), fontSize = big.sp, lineHeight = (big + 7).sp, fontWeight = FontWeight.Bold) }
        MetaLine(episode, size, Modifier.padding(top = 6.dp, bottom = 8.dp))
        if (episode.duration > 0 && here > 0) Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SeekBar(episode.duration, here, Modifier.weight(1f), chapters)
            Spacer(Modifier.width(12.dp))
            Text(leftWords(episode.duration, here), color = ink(SkRole.LIST_PRIMARY), fontSize = noteSize(), fontWeight = FontWeight.Bold)
        }
        HouseTabBar(tabs, shown) { tab = it }
    }

    @Composable
    fun TabContent(bounded: Boolean) {
        val pane = if (bounded) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier
        when (shown) {
            "chapters" -> ChapterList(chapters, episode.duration, chapter, pane.padding(vertical = 8.dp), onLink = { ac.mdiq.podcini.utils.openInSystemDefault(it) }) { playAt(episode, chapters[it].start.toInt()) }
            "transcript" -> Box(if (bounded) Modifier.fillMaxSize() else Modifier.height(480.dp)) { TranscriptOverlay(episode, player, cueIndex, inPage = true) {} }
            else -> Column(pane.padding(vertical = 8.dp)) {
                EpisodeDetails(episode, showChapters = false)
                val spent = listOfNotNull(
                    if (episode.timeSpent > 0) stringResource(R.string.kuchusen_spent, lengthWords(episode.timeSpent)) else null,
                    if (episode.playedDuration > 0) stringResource(R.string.kuchusen_played_length, lengthWords(episode.playedDuration.toLong())) else null,
                )
                if (spent.isNotEmpty()) Text(spent.joinToString(" · "), color = ink(SkRole.EPISODE_META), fontSize = noteSize(), modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }

    BoxWithConstraints(modifier.fillMaxSize().background(ink(SkRole.GROUND)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        if (maxWidth >= TWO_PANES) Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(0.34f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                Top()
                Cover(episode.cover(), Modifier.fillMaxWidth().aspectRatio(1f), radius = 16.dp)
                Buttons(Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(0.66f).fillMaxHeight()) {
                Head()
                Box(Modifier.weight(1f)) { TabContent(bounded = true) }
            }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Top()
            Row {
                Cover(episode.cover(), Modifier.weight(0.4f).aspectRatio(1f), radius = 14.dp)
                Spacer(Modifier.width(12.dp))
                Buttons(Modifier.weight(0.6f))
            }
            Head()
            TabContent(bounded = false)
        }
    }
}

/** The state, the date, the length and the size of an episode, each with its coloured icon. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaLine(episode: Episode, size: String, modifier: Modifier) {
    @Composable
    fun piece(icon: ImageVector, tint: SkRole, text: String) = Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink(tint), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, color = ink(SkRole.EPISODE_META), fontSize = labelSize())
    }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (episode.downloadUrl.isNullOrBlank()) Small(R.drawable.ic_error, "no address", SkRole.WARNING)
        StateMark(episode)
        if (episode.pubDate > 0) piece(Icons.Rounded.CalendarMonth, SkRole.EPISODE_DATE_ICON, formatDateTimeFlex(episode.pubDate).trim())
        if (episode.duration > 0) piece(Icons.Rounded.Schedule, SkRole.EPISODE_LENGTH_ICON, clock(episode.duration))
        if (size.isNotBlank()) piece(Icons.Rounded.SdCard, SkRole.EPISODE_SIZE_ICON, size)
        if (episode.rating != Rating.UNRATED.code) Small(Rating.fromCode(episode.rating).res, "rating", SkRole.PODCAST_RATE_ICON)
    }
}
