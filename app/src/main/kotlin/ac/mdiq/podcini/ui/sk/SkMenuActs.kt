package ac.mdiq.podcini.ui.sk

import ac.mdiq.podcini.R
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Topic
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector

/** What a row of a menu does: its icon, the colour of that icon, whether it leads somewhere (›), whether it destroys. */
class SkAct(val icon: ImageVector, val tint: SkRole = SkRole.ICON_VIEW, val opens: Boolean = false, val destructive: Boolean = false)

/**
 * The look of every menu row upstream has, by the string that names it. The drop-in
 * DropdownMenuItem reads this for a row that carries `act`; tools/shiroikuma/apply_look.py adds
 * the `act` and says which strings have no line here.
 */
object SkMenuActs {
    private val view = SkRole.ICON_VIEW
    private val run = SkRole.ICON_CALL
    private val out = SkRole.ICON_SHARE
    private val list = SkRole.ICON_MESSAGE
    private val people = SkRole.ICON_CONTACT

    private val table: Map<Int, SkAct> by lazy { mapOf(
        R.string.export_logs_menu_title to SkAct(Icons.Rounded.Share, out, opens = true),
        R.string.settings_label to SkAct(Icons.Rounded.Settings, view, opens = true),
        R.string.clear_bin_label to SkAct(Icons.Rounded.DeleteSweep, destructive = true),
        R.string.sort to SkAct(Icons.AutoMirrored.Rounded.Sort, view, opens = true),
        R.string.add_queue to SkAct(Icons.Rounded.PlaylistAdd, list),
        R.string.clear_queue_label to SkAct(Icons.Rounded.DeleteSweep, opens = true, destructive = true),
        R.string.feed_searchers to SkAct(Icons.Rounded.ManageSearch, view, opens = true),
        R.string.media_searchers to SkAct(Icons.Rounded.ManageSearch, view, opens = true),
        R.string.top_podcasts to SkAct(Icons.Rounded.TrendingUp, out, opens = true),
        R.string.reserve_all to SkAct(Icons.Rounded.DoneAll, run, opens = true),
        R.string.search_local to SkAct(Icons.Rounded.Search, view, opens = true),
        R.string.toggle_grid_list to SkAct(Icons.Rounded.GridView, view),
        R.string.volume_operations to SkAct(Icons.Rounded.Topic, view, opens = true),
        R.string.new_volume_label to SkAct(Icons.Rounded.Topic, list, opens = true),
        R.string.new_synthetic_feed to SkAct(Icons.Rounded.PostAdd, list, opens = true),
        R.string.search_feeds_online to SkAct(Icons.Rounded.TravelExplore, out, opens = true),
        R.string.add_local_feed to SkAct(Icons.Rounded.Storage, list, opens = true),
        R.string.receive_contents to SkAct(Icons.Rounded.MoveToInbox, out, opens = true),
        R.string.full_refresh_label to SkAct(Icons.Rounded.Sync, run),
        R.string.share_label to SkAct(Icons.Rounded.Share, out, opens = true),
        R.string.visit_website_label to SkAct(Icons.AutoMirrored.Rounded.OpenInNew, out, opens = true),
        R.string.transfer_to_device to SkAct(Icons.Rounded.DevicesOther, out, opens = true),
        R.string.reconnect_local_folder to SkAct(Icons.Rounded.Link, run, opens = true),
        R.string.fetch_size to SkAct(Icons.Rounded.Straighten, run),
        R.string.clean_up to SkAct(Icons.Rounded.CleaningServices, run),
        R.string.refresh_label to SkAct(Icons.Rounded.Refresh, run),
        R.string.refresh_complete_feed to SkAct(Icons.Rounded.Sync, run),
        R.string.remove_feed to SkAct(Icons.Rounded.Delete, opens = true, destructive = true),
        R.string.statistics_reset_data to SkAct(Icons.Rounded.RestartAlt, opens = true, destructive = true),
        R.string.show_criteria to SkAct(Icons.Rounded.Tune, view, opens = true),
        R.string.search_online to SkAct(Icons.Rounded.TravelExplore, out, opens = true),
        R.string.between_dates to SkAct(Icons.Rounded.DateRange, people, opens = true),
        R.string.reconcile_label to SkAct(Icons.Rounded.Sync, run),
        R.string.clear_new_label to SkAct(Icons.Rounded.DoneAll, run),
        R.string.export_media to SkAct(Icons.Rounded.Share, out, opens = true),
        R.string.refetch_chapters to SkAct(Icons.Rounded.FormatListNumbered, run),
        R.string.share_notes_label to SkAct(Icons.Rounded.Share, out, opens = true),
        R.string.clear_logs to SkAct(Icons.Rounded.DeleteForever, opens = true, destructive = true),
        R.string.retry_all to SkAct(Icons.Rounded.Replay, run),
        R.string.change_stream to SkAct(Icons.Rounded.CloudDownload, view, opens = true),
        R.string.queue to SkAct(Icons.AutoMirrored.Rounded.PlaylistPlay, list, opens = true),
        R.string.open_feed to SkAct(Icons.Rounded.Podcasts, people, opens = true),
        R.string.playback_speed to SkAct(Icons.Rounded.Speed, view, opens = true),
        R.string.sleep_timer_label to SkAct(Icons.Rounded.Bedtime, run, opens = true),
        R.string.set_sleeptimer_label to SkAct(Icons.Rounded.Bedtime, run, opens = true),
        R.string.audio_controls to SkAct(Icons.Rounded.Equalizer, view, opens = true),
        R.string.volume_adaptation to SkAct(Icons.AutoMirrored.Rounded.VolumeUp, view, opens = true),
        R.string.clear_cache to SkAct(Icons.Rounded.CleaningServices, destructive = true),
        R.string.clear_all_cache to SkAct(Icons.Rounded.DeleteSweep, destructive = true),
        R.string.set_rating_label to SkAct(Icons.Rounded.Star, view, opens = true),
        R.string.combo_action to SkAct(Icons.Rounded.Category, people, opens = true),
        R.string.kuchusen_transcript_from_here to SkAct(Icons.Rounded.Subtitles, people),
        R.string.kuchusen_audio_only to SkAct(Icons.Rounded.Audiotrack, run),
        R.string.kuchusen_play_video to SkAct(Icons.Rounded.Movie, run),
        R.string.kuchusen_fetch_transcript to SkAct(Icons.Rounded.Subtitles, people, opens = true),
        R.string.share_url_label to SkAct(Icons.Rounded.Share, out, opens = true),
        R.string.kuchusen_article to SkAct(Icons.AutoMirrored.Rounded.Article, list, opens = true),
        R.string.kuchusen_ui_label to SkAct(Icons.Rounded.Palette, out, opens = true),
    ) }

    operator fun get(@StringRes label: Int): SkAct? = table[label]
}
