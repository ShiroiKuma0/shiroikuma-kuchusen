package ac.mdiq.podcini.storage.specs

import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.R
import androidx.compose.ui.graphics.Color

enum class EpisodeState(val code: Int, val res: Int, private val role: SkRole?, val userSet: Boolean) {
    UNSPECIFIED(-10, R.drawable.ic_questionmark, null, false),
    ERROR(-5, R.drawable.ic_error, SkRole.STATE_ERROR, false),
    BUILDING(-2, R.drawable.baseline_build_24, null, false),
    NEW(-1, R.drawable.outline_new_releases_24, SkRole.STATE_NEW, false),
    UNPLAYED(0, R.drawable.baseline_new_label_24, null, true),
    LATER(1, R.drawable.baseline_watch_later_24, SkRole.STATE_LATER, true),
    SOON(2, R.drawable.baseline_access_alarms_24, SkRole.STATE_SOON, true),
    QUEUE(3, R.drawable.ic_playlist_play, null, true),
    PROGRESS(5, R.drawable.baseline_play_circle_outline_24, null, false),
    AGAIN(7, R.drawable.baseline_replay_24, SkRole.STATE_AGAIN, true),
    FOREVER(8, R.drawable.baseline_light_mode_24, SkRole.STATE_FOREVER, true),
    SKIPPED(9, R.drawable.ic_skip_24dp, null, true),
    PLAYED(10, R.drawable.ic_check, SkRole.STATE_PLAYED, true),
    PASSED(17, R.drawable.baseline_low_priority_24, null, true),
    IGNORED(20, R.drawable.baseline_visibility_off_24, null, true);

    /** The state's colour, a role of the UI page; null for a state that has none of its own. */
    val color: Color? get() = role?.let { SkUi.color(it) }

    companion object {
        fun fromCode(code: Int): EpisodeState {
            return EpisodeState.entries.firstOrNull { it.code == code } ?: UNSPECIFIED
        }
    }
}