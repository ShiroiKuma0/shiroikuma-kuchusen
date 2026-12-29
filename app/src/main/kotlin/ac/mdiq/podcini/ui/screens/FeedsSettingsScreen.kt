package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.playback.PlaybackStarter
import ac.mdiq.podcini.playback.forcePlaybackReset
import ac.mdiq.podcini.playback.theatres
import ac.mdiq.podcini.sourcing.SourceGatewayClient
import ac.mdiq.podcini.sourcing.clientByFeed
import ac.mdiq.podcini.sourcing.clientsHaveMultiQ
import ac.mdiq.podcini.sourcing.feed.Updater
import ac.mdiq.podcini.sourcing.typeClientMap
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.feedById
import ac.mdiq.podcini.storage.database.prefStreamOverDownload
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.model.AutoDLEQ
import ac.mdiq.podcini.storage.model.CurrentState.Companion.SPEED_USE_GLOBAL
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.Feed.AutoDeleteAction
import ac.mdiq.podcini.storage.model.Feed.Companion.DEFAULT_INTERVALS
import ac.mdiq.podcini.storage.model.Feed.Companion.INTERVAL_UNITS
import ac.mdiq.podcini.storage.model.Feed.Companion.MAX_NATURAL_SYNTHETIC_ID
import ac.mdiq.podcini.storage.model.Feed.Companion.MAX_SYNTHETIC_ID
import ac.mdiq.podcini.storage.model.allVolumes
import ac.mdiq.podcini.storage.specs.AutoDLEQPolicy
import ac.mdiq.podcini.storage.specs.EpisodeFilter
import ac.mdiq.podcini.storage.specs.EpisodeSortOrder
import ac.mdiq.podcini.storage.specs.FeedAutoDLEQFilter
import ac.mdiq.podcini.storage.specs.FeedType
import ac.mdiq.podcini.storage.specs.VideoMode
import ac.mdiq.podcini.storage.specs.VolumeAdaptionSetting
import ac.mdiq.podcini.ui.actions.ButtonTypes
import ac.mdiq.podcini.ui.actions.playActions
import ac.mdiq.podcini.ui.actions.streamActions
import ac.mdiq.podcini.ui.compose.PlaybackSpeedDialog
import ac.mdiq.podcini.ui.compose.SetAVQuality
import ac.mdiq.podcini.ui.compose.TagSettingDialog
import ac.mdiq.podcini.ui.compose.TagType
import ac.mdiq.podcini.ui.compose.VideoModeDialog
import ac.mdiq.podcini.ui.house.AskedNumber
import ac.mdiq.podcini.ui.house.ChoiceDialog
import ac.mdiq.podcini.ui.house.Cover
import ac.mdiq.podcini.ui.house.NO_QUEUE
import ac.mdiq.podcini.ui.house.NumbersDialog
import ac.mdiq.podcini.ui.house.PageHead
import ac.mdiq.podcini.ui.house.PageHeading
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.SettingChoice
import ac.mdiq.podcini.ui.house.SettingNote
import ac.mdiq.podcini.ui.house.SettingRow
import ac.mdiq.podcini.ui.house.SettingSwitch
import ac.mdiq.podcini.ui.house.SettingText
import ac.mdiq.podcini.ui.house.SettingValue
import ac.mdiq.podcini.ui.house.TextsDialog
import ac.mdiq.podcini.ui.house.cover
import ac.mdiq.podcini.ui.house.episodeFilters
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.labelSize
import ac.mdiq.podcini.ui.house.lengthWords
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.house.orderWords
import ac.mdiq.podcini.ui.house.word
import ac.mdiq.podcini.ui.house.words
import ac.mdiq.podcini.ui.sk.FilterChip
import ac.mdiq.podcini.ui.sk.FilterDragLayer
import ac.mdiq.podcini.ui.sk.FilterFoldUnder
import ac.mdiq.podcini.ui.sk.FilterRow
import ac.mdiq.podcini.ui.sk.SkDialog
import ac.mdiq.podcini.ui.sk.SkDivider
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkTextField
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.ui.sk.rememberFilterHead
import ac.mdiq.podcini.utils.format
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.xilinjia.krdb.ext.query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val TAG = "FeedSettingsScreen"

var feedsToSet: List<Feed> = listOf()

/** The settings of one podcast, or of several at once: then the first one's are shown, and what is changed is changed for all. */
@Composable
fun FeedsSettingsScreen() {
    val drawerController = LocalDrawerController.current
    val context = LocalContext.current
    val appPrefs by appPrefsFlow!!.collectAsStateWithLifecycle()

    // The page stands on what is stored, so that nothing it shows can differ from it.
    val asked = remember { feedsToSet }
    val ids = remember { asked.map { it.id } }
    val stored by remember { realm.query(Feed::class).query("id IN $0", ids).asFlow().map { c -> c.list.sortedBy { ids.indexOf(it.id) } } }.collectAsStateWithLifecycle(initialValue = asked)
    val feeds = stored.ifEmpty { asked }
    val feed = feeds.firstOrNull() ?: return
    val several = asked.size > 1
    val client: SourceGatewayClient? = remember(feed.type) { if (feed.type.isNullOrBlank()) null else typeClientMap[feed.type!!] }

    /** Changes every podcast of the page that [fits]. */
    fun write(fits: (Feed) -> Boolean = { true }, after: (suspend () -> Unit)? = null, change: (Feed) -> Unit) = appIOScope.launch {
        realm.write { for (id in ids) query(Feed::class, "id == $0", id).first().find()?.let { if (fits(it)) change(it) } }
        after?.invoke()
    }
    /** The podcast a setting is shown of: the first one it holds for. */
    fun shownOf(fits: (Feed) -> Boolean) = feeds.firstOrNull(fits) ?: feed

    /** What plays is one of these podcasts: it starts anew, with what was changed. */
    suspend fun playAnew(then: () -> Unit = {}) {
        val player = theatres[0].mPlayerFlow.value
        val media = player?.curMediaFlow?.value ?: return
        if (media.feedId in ids) withContext(Dispatchers.Main) {
            forcePlaybackReset = true
            if (player.isPlaying) PlaybackStarter(media).shouldStreamThisTime(null).start()
            then()
        }
    }

    var dialog by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val close = { dialog = null }
    val none = stringResource(R.string.kuchusen_none)
    val head = rememberFilterHead("podcastSettings", listOf("downloaded", "order:DATE"))

    @Composable
    fun Section(name: String, icon: ImageVector, tint: SkRole, first: Boolean = false) {
        if (!first) SkDivider(Modifier.padding(top = 10.dp))
        PageHeading(name, icon, tint)
    }

    @Composable
    fun ThePodcast() {
        if (!several) {
            val label = stringResource(R.string.title); val own = stringResource(R.string.kuchusen_title_own)
            SettingValue(label, stringResource(R.string.kuchusen_change), feed.title ?: stringResource(R.string.kuchusen_no_title), Icons.Rounded.Title, SkRole.ICON_CONTACT) {
                dialog = { TextsDialog(label, Icons.Rounded.Title, listOf(feed.eigenTitle ?: ""), listOf(feed.title ?: ""), close, note = own) { [t] -> write { it.customTitle = t.trim().takeIf { n -> n.isNotEmpty() && n != it.eigenTitle } } } }
            }
        }
        val inVolume = stringResource(R.string.pref_parent_volume)
        SettingValue(inVolume, if (feed.volumeId == -1L) none else allVolumes.find { it.id == feed.volumeId }?.name ?: none, stringResource(R.string.kuchusen_volume_note), Icons.Rounded.LibraryBooks, SkRole.ICON_CONTACT) {
            dialog = { ChoiceDialog(inVolume, Icons.Rounded.LibraryBooks, listOf(-1L to none) + allVolumes.filter { !it.isLocal }.sortedBy { it.name }.map { it.id to it.name }, feed.volumeId, close) { v -> write { it.volumeId = v } } }
        }
        SettingValue(stringResource(R.string.tags_label), feed.tags.sorted().joinToString(", ").ifEmpty { none }, stringResource(R.string.feed_tags_summary), Icons.AutoMirrored.Rounded.Label, SkRole.ICON_CONTACT) {
            dialog = { TagSettingDialog(TagType.Feed, feed.tags, onDismiss = close) { tags -> write { it.tags.clear(); it.tags.addAll(tags) } } }
        }
        val inQueue = stringResource(R.string.pref_feed_associated_queue); val noQueue = stringResource(R.string.kuchusen_no_queue_note)
        SettingValue(inQueue, if (feed.queueId < 0) none else feed.queue?.words() ?: stringResource(R.string.kuchusen_queue_default), stringResource(R.string.kuchusen_queue_note), Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.EPISODE_QUEUE_ICON) {
            dialog = {
                ChoiceDialog(inQueue, Icons.AutoMirrored.Rounded.PlaylistPlay, listOf(NO_QUEUE to none) + queuesLive.map { it.id to it.words() }, if (feed.queueId < 0) NO_QUEUE else feed.queueId, close, noQueue) { id ->
                    val q = queuesLive.find { it.id == id }
                    write {
                        it.queue = q
                        if (q == null) {
                            it.autoDownload = false
                            it.autoEnqueue = false
                        }
                    }
                }
            }
        }
        // The kind of a feed says how it is read: asked freely of one made here, of another one only by holding its row.
        val kind = stringResource(R.string.pref_feed_type); val unset = stringResource(R.string.kuchusen_unset)
        val askKind = { dialog = { ChoiceDialog(kind, Icons.Rounded.Category, (FeedType.entries + listOf(null)).map { (it?.name ?: "") to (it?.name ?: unset) }, FeedType.fromName(feed.type)?.name ?: "", close) { t -> write { it.type = t.ifEmpty { null } } } } }
        val kindNote = stringResource(R.string.pref_feed_type_sum)
        if (feed.isSynthetic()) SettingValue(kind, FeedType.fromName(feed.type)?.name ?: unset, kindNote, Icons.Rounded.Category, SkRole.ICON_VIEW) { askKind() }
        else SettingRow(kind, kindNote, Icons.Rounded.Category, SkRole.ICON_VIEW, Modifier.combinedClickable(onLongClick = { askKind() }, onClick = {}), end = { SettingText(FeedType.fromName(feed.type)?.name ?: unset) })
    }

    @Composable
    fun Playing() {
        if (feed.langSet.size > 1 || several) {
            val label = stringResource(R.string.preferred_languages); val how = stringResource(R.string.kuchusen_case_sensitive)
            val found = stringResource(R.string.kuchusen_candidates) + ": " + feeds.flatMap { it.langSet }.distinct().joinToString(", ").ifEmpty { "—" }
            SettingValue(label, feed.preferredLnaguages.joinToString(", ").ifEmpty { stringResource(R.string.global) }, found + "\n" + stringResource(R.string.preferred_languages_sum), Icons.Rounded.Language, SkRole.ICON_CONTACT) {
                dialog = {
                    TextsDialog(label, Icons.Rounded.Language, listOf(how), listOf(feed.preferredLnaguages.joinToString(", ")), close, note = found) { [text] ->
                        val langs = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        write(after = {
                            val player = theatres[0].mPlayerFlow.value
                            val playing = player?.curMediaFlow?.value
                            if (playing != null && playing.feedId in ids) withContext(Dispatchers.Main) {
                                player.pause(false)
                                player.clearFromCache(playing.id.toString())
                                player.startPlaying(playing)
                            }
                        }) { it.preferredLnaguages.clear(); it.preferredLnaguages.addAll(langs) }
                    }
                }
            }
        }
        val sound = stringResource(R.string.pref_feed_audio_type); val sounds = Feed.AudioType.entries.map { it to it.words() }
        SettingValue(sound, feed.audioTypeSetting.words(), stringResource(R.string.pref_feed_audio_type_sum), Icons.Rounded.MusicNote, SkRole.ICON_SHARE) {
            dialog = { ChoiceDialog(sound, Icons.Rounded.MusicNote, sounds, feed.audioTypeSetting, close) { t -> write { it.audioType = t.code } } }
        }

        if ((feed.id >= MAX_NATURAL_SYNTHETIC_ID && feed.hasVideoMedia) || several) {
            val film = shownOf { it.hasVideoMedia }
            val parted = remember(film.id) { clientByFeed(film)?.attributes?.hasSeparateAVs == true }
            SettingValue(stringResource(R.string.video_mode), film.videoModePolicy.words(), if (several) stringResource(R.string.kuchusen_video_only_note) else null, Icons.Rounded.Videocam, SkRole.ICON_SHARE) {
                dialog = {
                    VideoModeDialog(film.videoModePolicy, isDemuxed = parted, muxed = film.useMuxedVideo, onDismiss = close) { mode, muxed ->
                        write({ it.hasVideoMedia }, after = { playAnew { theatres[0].mPlayerFlow.value?.playingVideoFlow?.value = mode != VideoMode.AUDIO_ONLY } }) {
                            it.videoModePolicy = mode
                            it.useMuxedVideo = mode != VideoMode.AUDIO_ONLY && muxed
                        }
                    }
                }
            }
        }

        val manyQ = remember { several && clientsHaveMultiQ() }
        val attributes = client?.attributes
        if (attributes?.hasMultiQualities == true || feed.isSynthetic() || manyQ) {
            if (attributes?.hasVideo != true || (!feed.useMuxedVideo && (attributes.hasSeparateAVs || feed.isSynthetic())) || manyQ) {
                val fits = { f: Feed -> clientByFeed(f)?.attributes?.hasSeparateAVs == true }
                val one = shownOf(fits)
                val label = stringResource(R.string.pref_feed_audio_quality)
                SettingValue(label, one.audioQualitySetting.words(), stringResource(R.string.kuchusen_audio_quality_note), Icons.Rounded.GraphicEq, SkRole.ICON_SHARE) {
                    dialog = { SetAVQuality(one.audioQualitySetting.tag, title = label, onDismiss = close) { q -> write(fits, after = { playAnew() }) { it.hasVideoMedia = true; it.audioQuality = q.code } } }
                }
            }
            if (attributes?.hasVideo == true && (feed.useMuxedVideo || feed.videoModePolicy != VideoMode.AUDIO_ONLY || !attributes.hasSeparateAVs || feed.isSynthetic()) || manyQ) {
                val fits = { f: Feed -> clientByFeed(f)?.attributes?.hasMultiQualities == true && f.videoModePolicy != VideoMode.AUDIO_ONLY }
                val one = shownOf(fits)
                val label = stringResource(R.string.pref_feed_video_quality)
                SettingValue(label, one.videoQualitySetting.words(), stringResource(R.string.kuchusen_video_quality_note), Icons.Rounded.HighQuality, SkRole.ICON_SHARE) {
                    dialog = { SetAVQuality(one.videoQualitySetting.tag, title = label, onDismiss = close) { q -> write(fits, after = { playAnew() }) { it.videoQuality = q.code } } }
                }
            }
        }

        if (client?.supportDownload != false || !feed.prefStreamOverDownload || several)
            SettingSwitch(stringResource(R.string.pref_stream_over_download_title), stringResource(R.string.pref_stream_over_download_sum), Icons.Rounded.Podcasts, SkRole.ICON_CALL, feed.prefStreamOverDownload) { on ->
                if (on) prefStreamOverDownload = true
                write({ !on || clientByFeed(it)?.supportDownload != false }) {
                    it.prefStreamOverDownload = on
                    if (on) it.autoDownload = false
                }
            }

        val auto = stringResource(R.string.auto); val button = stringResource(R.string.preferred_action)
        val actions = (if (client?.supportDownload != false) playActions else listOf()) + streamActions + listOf(ButtonTypes.TTS_NOW, ButtonTypes.TTS, ButtonTypes.WEBSITE)
        val actionWords = listOf("" to auto) + actions.map { it.name to stringResource(it.labelRes) }
        SettingValue(button, actionWords.find { it.first == (feed.prefActionType ?: "") }?.second ?: feed.prefActionType!!, stringResource(R.string.kuchusen_action_note), Icons.Rounded.TouchApp, SkRole.ICON_CALL) {
            dialog = {
                ChoiceDialog(button, Icons.Rounded.TouchApp, actionWords, feed.prefActionType ?: "", close) { name ->
                    // A button that streams or plays a file settles the switch above, too.
                    val streams = when { streamActions.any { it.name == name } -> true; playActions.any { it.name == name } -> false; else -> null }
                    if (streams == true) prefStreamOverDownload = true
                    write {
                        it.prefActionType = name.ifEmpty { null }
                        if (streams != null) it.prefStreamOverDownload = streams
                        if (streams == true) it.autoDownload = false
                    }
                }
            }
        }

        SettingValue(stringResource(R.string.playback_speed), if (feed.playSpeed == SPEED_USE_GLOBAL) stringResource(R.string.global) else feed.playSpeed.format(2) + "×", stringResource(R.string.kuchusen_speed_note), Icons.Rounded.Speed, SkRole.ICON_CALL) {
            dialog = { PlaybackSpeedDialog(feeds, initSpeed = feed.playSpeed, maxSpeed = 3f, onDismiss = close) { s -> write { it.playSpeed = s } } }
        }
        SettingChoice(stringResource(R.string.pref_skip_silence_title), stringResource(R.string.pref_skip_silence_sum), Icons.AutoMirrored.Rounded.VolumeOff, SkRole.ICON_BLOCK,
            listOf(stringResource(R.string.global), stringResource(R.string.off), stringResource(R.string.on)), when (feed.skipSilence) { null -> 0; false -> 1; true -> 2 }) { i -> write { it.skipSilence = if (i == 0) null else i == 2 } }

        val skip = stringResource(R.string.pref_feed_skip); val from = stringResource(R.string.skip_first_hint); val to = stringResource(R.string.skip_last_hint)
        SettingValue(skip, if (feed.introSkip <= 0 && feed.endingSkip <= 0) stringResource(R.string.off) else lengthWords(feed.introSkip * 1000L) + " · " + lengthWords(feed.endingSkip * 1000L), stringResource(R.string.pref_feed_skip_sum), Icons.Rounded.SkipNext, SkRole.ICON_BLOCK) {
            dialog = { NumbersDialog(skip, Icons.Rounded.SkipNext, listOf(AskedNumber(from, feed.introSkip), AskedNumber(to, feed.endingSkip)), close) { [a, b] -> write { it.introSkip = a; it.endingSkip = b } } }
        }
        val loud = stringResource(R.string.volume_adaptation); val louds = VolumeAdaptionSetting.entries.map { it to stringResource(it.resId) }
        SettingValue(loud, stringResource(feed.volumeAdaptionSetting.resId), stringResource(R.string.kuchusen_loudness_note), Icons.AutoMirrored.Rounded.VolumeUp, SkRole.ICON_SHARE) {
            dialog = { ChoiceDialog(loud, Icons.AutoMirrored.Rounded.VolumeUp, louds, feed.volumeAdaptionSetting, close) { v -> write { it.volumeAdaptionSetting = v } } }
        }
        val captions = stringResource(R.string.caption_start); val minute = stringResource(R.string.minute); val second = stringResource(R.string.second)
        val start = feed.transcriptStartPos.coerceAtLeast(0) / 1000
        SettingValue(captions, "%d:%02d".format(start / 60, start % 60), stringResource(R.string.transcript_start_sum), Icons.Rounded.Subtitles, SkRole.ICON_MESSAGE) {
            dialog = { NumbersDialog(captions, Icons.Rounded.Subtitles, listOf(AskedNumber(minute, start / 60), AskedNumber(second, start % 60)), close) { [m, s] -> write { it.transcriptStartPos = (m * 60 + s) * 1000 } } }
        }
    }

    @Composable
    fun ItsEpisodes() {
        if (feed.id > MAX_SYNTHETIC_ID || several) {
            val fits = { f: Feed -> f.id > MAX_SYNTHETIC_ID }
            val one = shownOf(fits)
            val label = stringResource(R.string.limit_episodes_to); val zero = stringResource(R.string.kuchusen_zero_unlimited)
            SettingValue(label, if (one.limitEpisodesCount <= 0) stringResource(R.string.kuchusen_unlimited) else one.limitEpisodesCount.toString(), stringResource(R.string.limit_episodes_to_sum), Icons.Rounded.Numbers, SkRole.ICON_CALL) {
                dialog = { NumbersDialog(label, Icons.Rounded.Numbers, listOf(AskedNumber(label, one.limitEpisodesCount.coerceAtLeast(0))), close, note = zero) { [n] -> write(fits) { it.limitEpisodesCount = n } } }
            }
            if (one.limitEpisodesCount > 0) {
                val trim = stringResource(R.string.trim_episodes_by); val trimNote = stringResource(R.string.kuchusen_trim_note)
                val orders = listOf(EpisodeSortOrder.DATE_DESC, one.episodeSortOrder, one.sortForTrim).distinct().map { it to orderWords(it) }
                SettingValue(trim, orderWords(one.sortForTrim), trimNote, Icons.Rounded.ContentCut, SkRole.ICON_DELETE) {
                    dialog = { ChoiceDialog(trim, Icons.Rounded.ContentCut, orders, one.sortForTrim, close) { o -> write { it.sortForTrim = o } } }
                }
            }
        }
        SettingSwitch(stringResource(R.string.use_episode_image), stringResource(R.string.use_episode_image_summary), Icons.Rounded.Image, SkRole.ICON_VIEW, feed.useEpisodeImage) { on ->
            write {
                it.useEpisodeImage = on
                if (!on) it.useWideLayout = false
            }
        }
        if (feed.useEpisodeImage) SettingSwitch(stringResource(R.string.use_wide_layout), stringResource(R.string.use_wide_layout_summary), Icons.Rounded.ViewAgenda, SkRole.ICON_VIEW, feed.useWideLayout) { on -> write { it.useWideLayout = on } }

        // The same filters as on the podcast's own page, unfolded here in place.
        val filters = episodeFilters(feed.episodeFilter, feed.episodeSortOrder, emptyList(), null, {}, { f -> write { it.episodeFilter = f } }, { o -> write { it.episodeSortOrder = o } })
        val groups = filters.groups.filter { it.key != "STATE" }
        val clear = { write { it.episodeFilter = EpisodeFilter(""); it.episodeSortOrder = EpisodeSortOrder.DATE_DESC }; Unit }
        SettingRow(stringResource(R.string.kuchusen_filter_order), null, Icons.Rounded.FilterAlt, SkRole.ICON_SHARE, below = {
            FilterRow(head, filters.tokens, groups, null, 0, clear)
            if (head.open) FilterFoldUnder(head, groups, clear)
            SettingNote(stringResource(if (several) R.string.kuchusen_filter_order_note_several else R.string.kuchusen_filter_order_note))
        })
    }

    @Composable
    fun Algorithm(index: Int) {
        val rule = feed.autoDLEQs.getOrNull(index) ?: AutoDLEQ()
        fun change(how: (Feed, AutoDLEQ) -> Unit) = write {
            while (it.autoDLEQs.size <= index) it.autoDLEQs.add(AutoDLEQ())
            how(it, it.autoDLEQs[index])
        }
        val policy = rule.autoDLPolicy
        val label = stringResource(R.string.algorithm) + " ${index + 1}"
        val policies = AutoDLEQPolicy.entries.map { it to stringResource(it.resId) }
        SettingValue(label, stringResource(policy.resId), stringResource(R.string.kuchusen_policy_note), Icons.Rounded.Rule, SkRole.ICON_MESSAGE) {
            dialog = {
                ChoiceDialog(label, Icons.Rounded.Rule, policies, policy, close) { p ->
                    change { f, a ->
                        a.autoDLPolicyCode = p.code
                        if (p == AutoDLEQPolicy.FILTER_SORT) {
                            a.episodeFilterADL = f.episodeFilter
                            a.episodesSortOrderADL = f.episodeSortOrder
                        }
                    }
                }
            }
        }
        if (policy == AutoDLEQPolicy.ONLY_NEW) SettingSwitch(stringResource(R.string.replace), stringResource(R.string.kuchusen_replace_note), Icons.Rounded.Autorenew, SkRole.ICON_CALL, rule.autoDLPolicyReplace) { on -> change { _, a -> a.autoDLPolicyReplace = on } }
        if (policy == AutoDLEQPolicy.FILTER_SORT) {
            val tokens = episodeFilters(rule.episodeFilterADL, rule.episodesSortOrderADL, emptyList(), null, {}, {}, {}, ordered = false).tokens.map { it.label }
            SettingRow(stringResource(R.string.kuchusen_filter_order), stringResource(R.string.kuchusen_taken_note) + "\n" + stringResource(R.string.current_filter_sort_sum), Icons.Rounded.FilterAlt, SkRole.ICON_SHARE, below = { SettingText((tokens + orderWords(rule.episodesSortOrderADL)).joinToString(" · ")) })
        } else for (exclude in listOf(false, true)) {
            val words = rule.autoDownloadFilter!!
            val name = stringResource(if (exclude) R.string.kuchusen_leave_out else R.string.kuchusen_only_with)
            SettingValue(name, words.words(exclude).ifEmpty { none }, stringResource(if (exclude) R.string.exclude_terms else R.string.include_terms), if (exclude) Icons.Rounded.Block else Icons.Rounded.Spellcheck, if (exclude) SkRole.ICON_BLOCK else SkRole.ICON_CALL) {
                dialog = { WordsDialog(name, words, exclude, close) { f -> change { _, a -> a.autoDownloadFilter = f } } }
            }
        }
    }

    @Composable
    fun Automation() {
        if ((feed.inNormalVolume && feed.id > MAX_SYNTHETIC_ID) || feed.liveSearchString.isNotBlank() || several) {
            val fits = { f: Feed -> f.id > MAX_SYNTHETIC_ID || f.liveSearchString.isNotBlank() }
            val one = shownOf(fits)
            SettingSwitch(stringResource(R.string.keep_updated), stringResource(R.string.keep_updated_summary), Icons.Rounded.Sync, SkRole.ICON_CALL, one.keepUpdated) { on -> write(fits) { it.keepUpdated = on } }
            SettingSwitch(stringResource(R.string.accept_tiny_episodes), stringResource(R.string.accept_tiny_episodes_sum), Icons.Rounded.Timer, SkRole.EPISODE_LENGTH_ICON, one.acceptTinyEpisodes) { on -> write(fits) { it.acceptTinyEpisodes = on } }
        }

        val mode = when { feed.autoEnqueue -> 0; feed.autoDownload -> 2; else -> 1 }
        val why = if (mode == 1 && (feed.inNormalVolume || several)) listOfNotNull(
            stringResource(R.string.auto_enqueue_sum), if (feed.queueId < 0) stringResource(R.string.auto_enqueue_sum1) else null,
            stringResource(R.string.auto_download_sum), if (!appPrefs.enableAutoDl || feed.prefStreamOverDownload) stringResource(R.string.auto_download_disabled_sum) else null,
        ).joinToString("\n") else null
        SettingChoice(stringResource(R.string.kuchusen_on_refresh), why, Icons.Rounded.SmartToy, SkRole.ICON_CALL, listOf(stringResource(R.string.enqueue), stringResource(R.string.off), stringResource(R.string.download)), mode, enabled = { i ->
            when (i) {
                0 -> (feed.inNormalVolume && feed.queueId >= 0) || several
                2 -> ((feed.inNormalVolume && client?.supportDownload != false) || several) && appPrefs.enableAutoDl && !feed.prefStreamOverDownload
                else -> true
            }
        }) { i ->
            if (i != mode) write {
                it.autoEnqueue = i == 0
                it.autoDownload = i == 2 && clientByFeed(it)?.supportDownload != false
                if (it.autoDLEQs.isEmpty()) it.autoDLEQs.add(AutoDLEQ()) else it.autoDLEQs[0] = AutoDLEQ()
            }
        }

        if (mode != 1) {
            val cache = stringResource(R.string.pref_episode_cache_title); val zero = stringResource(R.string.kuchusen_zero_unlimited)
            SettingValue(cache, if (feed.autoDLMaxEpisodes <= 0) stringResource(R.string.kuchusen_unlimited) else feed.autoDLMaxEpisodes.toString(), stringResource(R.string.kuchusen_cache_note), Icons.Rounded.Inventory2, SkRole.STATE_OTHER) {
                dialog = { NumbersDialog(cache, Icons.Rounded.Inventory2, listOf(AskedNumber(cache, feed.autoDLMaxEpisodes.coerceAtLeast(0))), close, note = zero) { [n] -> write { it.autoDLMaxEpisodes = n } } }
            }
            if (mode == 2) SettingSwitch(stringResource(R.string.kuchusen_count_played), stringResource(R.string.kuchusen_count_played_note), Icons.Rounded.Check, SkRole.STATE_PLAYED, feed.countingPlayed) { on -> write { it.countingPlayed = on } }
            SettingSwitch(stringResource(R.string.pref_auto_download_include_soon_title), stringResource(R.string.pref_auto_download_include_soon_summary), Icons.Rounded.Schedule, SkRole.STATE_NEW, feed.autoDLSoon) { on -> write { it.autoDLSoon = on } }
            Algorithm(0)
            SettingSwitch(stringResource(R.string.pref_enable_second_algorithm), stringResource(R.string.pref_enable_second_algorithm_sum), Icons.Rounded.Shuffle, SkRole.ICON_MESSAGE, feed.enabledSecondDLEQ) { on ->
                write {
                    if (on) {
                        // The second one stands behind the first, which has to be there.
                        if (it.autoDLEQs.isEmpty()) it.autoDLEQs.add(AutoDLEQ())
                        if (it.autoDLEQs.size < 2) it.autoDLEQs.add(AutoDLEQ()) else it.autoDLEQs[1] = AutoDLEQ()
                    } else if (it.autoDLEQs.size == 2) it.autoDLEQs.removeAt(1)
                    it.enabledSecondDLEQ = on
                }
            }
            if (feed.enabledSecondDLEQ) Algorithm(1)
        }

        if (client?.supportDownload != false || several) {
            val fits = { f: Feed -> clientByFeed(f)?.supportDownload != false }
            SettingChoice(stringResource(R.string.auto_delete_episode), stringResource(R.string.kuchusen_auto_delete_note), Icons.Rounded.Delete, SkRole.ICON_DELETE,
                listOf(stringResource(R.string.global), stringResource(R.string.always), stringResource(R.string.never)), when (shownOf(fits).autoDeleteAction) { AutoDeleteAction.GLOBAL -> 0; AutoDeleteAction.ALWAYS -> 1; AutoDeleteAction.NEVER -> 2 }) { i ->
                write(fits) { it.autoDeleteAction = when (i) { 1 -> AutoDeleteAction.ALWAYS; 2 -> AutoDeleteAction.NEVER; else -> AutoDeleteAction.GLOBAL } }
            }
        }
        val again = stringResource(R.string.pref_feed_intervals); val units = INTERVAL_UNITS.map { stringResource(it) }
        val intervals = feed.repeatIntervals.toList().ifEmpty { DEFAULT_INTERVALS }
        SettingValue(again, intervals.joinToString(" · "), stringResource(R.string.pref_feed_intervals_sum) + "\n" + units.joinToString(" · "), Icons.Rounded.Repeat, SkRole.ICON_CALL) {
            dialog = { NumbersDialog(again, Icons.Rounded.Repeat, intervals.mapIndexed { i, n -> AskedNumber(units.getOrElse(i) { "" }, n) }, close) { n -> write { it.repeatIntervals.clear(); it.repeatIntervals.addAll(n) } } }
        }
    }

    @Composable
    fun WhereFrom() {
        if ((feed.id > 0 && !feed.isLocal) || several) {
            val fits = { f: Feed -> !f.isLocal }
            val label = stringResource(R.string.authentication_label); val name = stringResource(R.string.username_label); val word = stringResource(R.string.password_label)
            val one = shownOf(fits)
            SettingValue(label, one.username?.ifBlank { null } ?: none, stringResource(R.string.authentication_descr), Icons.Rounded.Key, SkRole.ICON_BLOCK) {
                dialog = {
                    TextsDialog(label, Icons.Rounded.Key, listOf(name, word), listOf(one.username ?: "", one.password ?: ""), close, secret = 1, refuse = { [n, w] -> if (n.isBlank() && w.isNotEmpty()) context.getString(R.string.kuchusen_name_needed) else null }) { [n, w] ->
                        write(fits, after = { Updater(realm.query(Feed::class).query("id IN $0", ids).find()).start() }) { it.username = n.ifBlank { null }; it.password = w.ifEmpty { null } }
                    }
                }
            }
        }
        if (feed.id > MAX_SYNTHETIC_ID && !several) {
            val label = stringResource(R.string.kuchusen_address); val warning = stringResource(R.string.edit_url_confirmation_msg)
            SettingValue(label, stringResource(R.string.kuchusen_change), feed.downloadUrl ?: "", Icons.Rounded.Link, SkRole.ICON_SHARE) {
                dialog = {
                    TextsDialog(label, Icons.Rounded.Link, listOf("https://…"), listOf(feed.downloadUrl ?: ""), close, note = warning, refuse = { [u] -> if (u.isBlank()) context.getString(R.string.kuchusen_address_needed) else null }) { [u] ->
                        if (u.trim() != feed.downloadUrl) write(after = { feedById(feed.id, force = true)?.let { Updater(listOf(it)).start() } }) { it.downloadUrl = u.trim() }
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(topBar = {
            PageHead {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                    RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.kuchusen_go_back)) { if (!navBack()) drawerController?.open() }
                    Spacer(Modifier.width(10.dp))
                    if (!several) Cover(feed.cover(), Modifier.size(48.dp))
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(if (several) stringResource(R.string.multiple_podcasts) + " (${asked.size})" else feed.title ?: stringResource(R.string.kuchusen_no_title), color = ink(SkRole.TEXT_HEADING), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.feed_settings_label), color = ink(SkRole.TEXT_NOTE), fontSize = noteSize())
                    }
                }
                SkDivider()
            }
        }) { innerPadding ->
            Column(Modifier.padding(innerPadding).fillMaxSize().background(ink(SkRole.GROUND)).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
                if (several) {
                    SettingNote(feeds.joinToString(" · ") { it.title ?: "" }, Modifier.padding(top = 8.dp))
                    SettingNote(stringResource(R.string.kuchusen_several_note))
                }
                Section(stringResource(R.string.current_podcast), Icons.Rounded.Podcasts, SkRole.ICON_CONTACT, first = true)
                ThePodcast()
                Section(stringResource(R.string.playback_pref), Icons.Rounded.PlayCircle, SkRole.ICON_CALL)
                Playing()
                Section(stringResource(R.string.episodes_label), Icons.AutoMirrored.Rounded.FormatListBulleted, SkRole.ICON_VIEW)
                ItsEpisodes()
                Section(stringResource(R.string.automation), Icons.Rounded.SmartToy, SkRole.ICON_MESSAGE)
                Automation()
                if (!feed.isLocal || several) {
                    Section(stringResource(R.string.kuchusen_source), Icons.Rounded.RssFeed, SkRole.ICON_SHARE)
                    WhereFrom()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        dialog?.invoke()
        FilterDragLayer(head)
    }
}

/** What stands in [this] on one of its two sides, in words. */
@Composable
private fun FeedAutoDLEQFilter.words(exclude: Boolean): String {
    val terms = (if (exclude) excludeTerms else includeTerms).map { "“$it”" }
    if (!exclude) return terms.joinToString(", ")
    return (terms + listOfNotNull(
        if (hasMinDurationFilter()) stringResource(R.string.kuchusen_shorter_than) + " " + lengthWords(minDurationFilter * 1000L) else null,
        if (hasMaxDurationFilter()) stringResource(R.string.kuchusen_longer_than) + " " + lengthWords(maxDurationFilter * 1000L) else null,
    )).joinToString(", ")
}

/** Asks for the words an episode is taken for or left out by, and for the lengths that are left out. The other side stays as it is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordsDialog(title: String, filter: FeedAutoDLEQFilter, exclude: Boolean, onDismiss: () -> Unit, onOk: (FeedAutoDLEQFilter) -> Unit) {
    val terms = remember { (if (exclude) filter.excludeTerms else filter.includeTerms).toMutableStateList() }
    var typed by remember { mutableStateOf("") }
    var least by remember { mutableStateOf(if (filter.hasMinDurationFilter()) (filter.minDurationFilter / 60).toString() else "") }
    var most by remember { mutableStateOf(if (filter.hasMaxDurationFilter()) (filter.maxDurationFilter / 60).toString() else "") }
    var played by remember { mutableStateOf(filter.markExcludedPlayed) }
    fun add() {
        // Quotation marks would end the word early where it is stored and asked.
        val word = typed.replace("\"", "").replace("'", "").trim()
        if (word.isNotEmpty() && word !in terms) terms.add(word)
        typed = ""
    }
    fun seconds(text: String) = text.trim().toIntOrNull()?.takeIf { it in 1..30_000 }?.times(60) ?: -1
    val tint = ink(if (exclude) SkRole.ICON_BLOCK else SkRole.ICON_CALL)
    SkDialog(onDismiss, title, if (exclude) Icons.Rounded.Block else Icons.Rounded.Spellcheck, tint, buttons = {
        SkPill(stringResource(R.string.cancel_label), onClick = onDismiss)
        SkPill(stringResource(R.string.kuchusen_save), main = true) {
            add()
            val raw = terms.joinToString(" ") { "\"$it\"" }
            onOk(if (exclude) FeedAutoDLEQFilter(filter.includeFilterRaw, raw, seconds(least), seconds(most), played) else FeedAutoDLEQFilter(raw, filter.excludeFilterRaw, filter.minDurationFilter, filter.maxDurationFilter, filter.markExcludedPlayed))
            onDismiss()
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingNote(stringResource(if (exclude) R.string.exclude_terms else R.string.include_terms))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkTextField(typed, { typed = it }, Modifier.weight(1f), singleLine = true, hint = stringResource(R.string.kuchusen_a_word))
                Spacer(Modifier.width(8.dp))
                RoundButton(Icons.Rounded.Add, stringResource(R.string.kuchusen_add_word), enabled = typed.isNotBlank()) { add() }
            }
            if (terms.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (t in terms.toList()) FilterChip(t, tint, on = true, onClick = { terms.remove(t) }, closable = true, wraps = true)
            }
            if (exclude) {
                @Composable
                fun Length(label: String, text: String, put: (String) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label + " (" + stringResource(R.string.time_minutes) + ")", color = ink(SkRole.DIALOG_TEXT), fontSize = labelSize(), modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    SkTextField(text, put, Modifier.width(90.dp), singleLine = true, hint = "—", numeric = true)
                }
                SkDivider()
                Length(stringResource(R.string.exclude_shorter_than), least) { least = it }
                Length(stringResource(R.string.exclude_longer_than), most) { most = it }
                SettingSwitch(stringResource(R.string.kuchusen_mark_left_out), null, Icons.Rounded.Check, SkRole.STATE_PLAYED, played) { played = it }
            }
        }
    }
}
