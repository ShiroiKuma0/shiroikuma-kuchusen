package ac.mdiq.podcini.playback

import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.database.feedsMap
import ac.mdiq.podcini.storage.database.getEpisodes
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.PlayQueue
import ac.mdiq.podcini.storage.model.QueueEntry
import ac.mdiq.podcini.storage.specs.EpisodeState
import ac.mdiq.podcini.storage.utils.toSafeUri
import ac.mdiq.podcini.ui.sk.skFold
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaConstants
import io.github.xilinjia.krdb.query.Sort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * What a car, or any other media browser, can open: a root of four entries, because a car shows tabs for one to four
 * of them and a plain list for more. Everything is read when it is asked for, never kept.
 */
internal object CarLibrary {
    const val ROOT = "root_id"
    private const val CONTINUE = "car:continue"
    private const val NEW = "car:new"
    private const val DOWNLOADED = "car:downloaded"
    private const val LISTS = "car:lists"
    private const val QUEUE = "queue:"
    private const val FEED = "feed:"

    private const val MOST_EPISODES = 100
    private const val MOST_PODCASTS = 20
    private const val MOST_FOUND = 50

    /** As on Home: begun, and neither skipped, played, passed nor ignored. */
    private val begun = "lastPlayedTime > 0 AND position > 0 AND playState < ${EpisodeState.SKIPPED.code}"
    private val fresh = "playState == ${EpisodeState.NEW.code}"
    private const val KEPT = "fileUrl != nil"

    private fun text(res: Int): String = getAppContext().getString(res)

    fun root(): MediaItem = MediaItem.Builder().setMediaId(ROOT).setMediaMetadata(MediaMetadata.Builder().setIsBrowsable(true).setIsPlayable(false).build()).build()

    /** The entries of [parentId]; null where there is no such list. */
    fun children(parentId: String): List<MediaItem>? = when {
        parentId == ROOT -> listOf(
            list(CONTINUE, text(R.string.car_section_continue), MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
            list(NEW, text(R.string.kuchusen_new_episodes), MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
            list(DOWNLOADED, text(R.string.downloaded_label), MediaMetadata.MEDIA_TYPE_FOLDER_MIXED),
            list(LISTS, text(R.string.car_section_lists), MediaMetadata.MEDIA_TYPE_FOLDER_MIXED))
        parentId == LISTS -> queues().map { queueItem(it) } + podcasts().map { feedItem(it) }
        else -> episodes(parentId)?.map { episodeItem(it) }
    }

    private fun episodes(parentId: String): List<Episode>? = when {
        parentId == CONTINUE -> pick(begun, "lastPlayedTime").filterNot { it.hasAlmostEnded() }
        parentId == NEW -> pick(fresh, "pubDate")
        parentId == DOWNLOADED -> pick(KEPT, "pubDate")
        parentId.startsWith(QUEUE) -> queuesLive.firstOrNull { it.id == parentId.idAfter(QUEUE) }?.episodesSorted
        parentId.startsWith(FEED) -> parentId.idAfter(FEED)?.let { id -> feedsMap[id]?.let { getEpisodes(it.episodeFilter, it.episodeSortOrder, id, limit = MOST_EPISODES, copy = false) } }
        else -> null
    }

    private fun String.idAfter(prefix: String): Long? = removePrefix(prefix).toLongOrNull()

    private fun pick(query: String, sort: String): List<Episode> =
        realm.query(Episode::class).query(query).sort(sort, Sort.DESCENDING).limit(MOST_EPISODES).find()

    private fun queues(): List<PlayQueue> = queuesLive.toList()

    private fun podcasts(): List<Feed> =
        realm.query(Feed::class).sort("lastPlayed", Sort.DESCENDING).find().asSequence().filter { it.inNormalVolume }.take(MOST_PODCASTS).toList()

    /** Podcasts and episodes with [words] in the title, found as Home finds them. */
    fun search(words: String): List<MediaItem> {
        val wanted = words.trim()
        if (wanted.isEmpty()) return emptyList()
        val folded = skFold(wanted)
        val feeds = realm.query(Feed::class).sort("lastPlayed", Sort.DESCENDING).find().asSequence()
            .filter { it.inNormalVolume && skFold(it.title.orEmpty() + " " + it.author.orEmpty()).contains(folded) }.take(MOST_PODCASTS).toList()
        val found = realm.query(Episode::class).query("title CONTAINS[c] $0", wanted).sort("pubDate", Sort.DESCENDING).limit(MOST_FOUND).find()
        return feeds.map { feedItem(it) } + found.map { episodeItem(it, text(R.string.episodes_label)) }
    }

    /** One page of [all]; a browser that asks for everything at once gets it. */
    fun page(all: List<MediaItem>, page: Int, size: Int): List<MediaItem> {
        if (size <= 0 || size == Int.MAX_VALUE) return all
        val from = page.coerceAtLeast(0).toLong() * size
        return if (from >= all.size) emptyList() else all.drop(from.toInt()).take(size)
    }

    /** Sends the new length of [parentId] each time what stands in it changes, at most once in two seconds; null for what never changes. */
    fun changes(parentId: String): Flow<Int>? {
        val touched: Flow<Any> = when {
            parentId == CONTINUE -> realm.query(Episode::class).query(begun).asFlow()
            parentId == NEW -> realm.query(Episode::class).query(fresh).asFlow()
            parentId == DOWNLOADED -> realm.query(Episode::class).query(KEPT).asFlow()
            parentId == LISTS -> merge(realm.query(PlayQueue::class).asFlow(), realm.query(Feed::class).asFlow())
            parentId.startsWith(QUEUE) -> realm.query(QueueEntry::class).query("queueId == $0", parentId.idAfter(QUEUE) ?: return null).asFlow()
            parentId.startsWith(FEED) -> realm.query(Episode::class).query("feedId == $0", parentId.idAfter(FEED) ?: return null).asFlow()
            else -> return null
        }
        return touched.conflate().onEach { delay(2.seconds) }.map { standing(parentId) }.distinctUntilChanged().drop(1).map { it.size }
    }

    /** What makes two states of a list the same: its entries and their order, and the names of queues and podcasts. */
    private fun standing(parentId: String): List<String> =
        if (parentId == LISTS) queues().map { "$QUEUE${it.id} ${it.name}" } + podcasts().map { "$FEED${it.id} ${it.title}" }
        else episodes(parentId).orEmpty().map { it.id.toString() }

    private fun list(id: String, title: String, type: Int, group: String? = null, picture: String? = null): MediaItem {
        val data = MediaMetadata.Builder().setTitle(title).setIsBrowsable(true).setIsPlayable(false).setMediaType(type)
        if (!picture.isNullOrBlank()) data.setArtworkUri(picture.toSafeUri())
        if (group != null) data.setExtras(Bundle().apply { putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, group) })
        return MediaItem.Builder().setMediaId(id).setMediaMetadata(data.build()).build()
    }

    /** The name of a queue as the page of the queues shows it. */
    private fun words(queue: PlayQueue): String = when {
        queue.isVirtual() -> text(R.string.kuchusen_queue_virtual)
        queue.id == 0L && queue.name == "Default" -> text(R.string.kuchusen_queue_default)
        else -> queue.name
    }

    private fun queueItem(queue: PlayQueue): MediaItem =
        list("$QUEUE${queue.id}", words(queue), MediaMetadata.MEDIA_TYPE_PLAYLIST, group = text(R.string.queue_label))

    private fun feedItem(feed: Feed): MediaItem =
        list("$FEED${feed.id}", feed.title ?: text(R.string.kuchusen_no_title), MediaMetadata.MEDIA_TYPE_PODCAST, group = text(R.string.kuchusen_podcasts), picture = feed.images.firstOrNull()?.href)

    private fun episodeItem(episode: Episode, group: String? = null): MediaItem {
        val feed = episode.feed
        val data = MediaMetadata.Builder().setTitle(episode.title ?: text(R.string.kuchusen_no_title)).setArtist(feed?.title.orEmpty())
            .setIsBrowsable(false).setIsPlayable(true).setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
            .setArtworkUri(((episode.images.firstOrNull() ?: feed?.images?.firstOrNull())?.href ?: "").toSafeUri())
            .setExtras(progress(episode).apply { if (group != null) putString(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_GROUP_TITLE, group) })
        return MediaItem.Builder().setMediaId(episode.id.toString()).setMediaMetadata(data.build()).build()
    }

    /** How far the episode was heard, in the words of the car's contract: the state, and 0.0 to 1.0 where it was begun. */
    private fun progress(episode: Episode): Bundle = Bundle().apply {
        val (state, part) = when {
            episode.position > 0 && episode.duration > 0 -> MediaConstants.EXTRAS_VALUE_COMPLETION_STATUS_PARTIALLY_PLAYED to (episode.position.toDouble() / episode.duration).coerceIn(0.0, 1.0)
            episode.playState == EpisodeState.PLAYED.code -> MediaConstants.EXTRAS_VALUE_COMPLETION_STATUS_FULLY_PLAYED to 1.0
            else -> MediaConstants.EXTRAS_VALUE_COMPLETION_STATUS_NOT_PLAYED to null
        }
        putInt(MediaConstants.EXTRAS_KEY_COMPLETION_STATUS, state)
        if (part != null) putDouble(MediaConstants.EXTRAS_KEY_COMPLETION_PERCENTAGE, part)
    }
}
