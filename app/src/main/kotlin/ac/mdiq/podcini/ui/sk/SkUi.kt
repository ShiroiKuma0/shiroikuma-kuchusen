package ac.mdiq.podcini.ui.sk

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ac.mdiq.podcini.R

/** The sections of the UI page a role, a measure or a font is set in. */
enum class SkGroup { FOUNDATION, TEXT, BUTTONS, SWITCHES, DIALOGS, MENUS, LISTS, BARS, TOASTS, FILTERS, FILES, SHARE, TABS, SECTION_ICONS, HOME, PODCAST, EPISODE, PLAYER, STATES }

/**
 * The role table. The two primaries and the colours that carry a meaning are written in [Sk], once,
 * and nowhere else in the app: everything the app draws reads a role.
 */
enum class SkRole(val key: String, val group: SkGroup, val default: Int, @StringRes val label: Int) {
    // Foundation
    ACCENT("accent", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_accent),
    GROUND("ground", SkGroup.FOUNDATION, Sk.BLACK, R.string.sk_role_ground),
    SELECTED_GROUND("selected_ground", SkGroup.FOUNDATION, Sk.SELECTED, R.string.sk_role_selected_ground),
    SELECTED_TEXT("selected_text", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_selected_text),
    WARNING("warning", SkGroup.FOUNDATION, Sk.RED, R.string.sk_role_warning),
    PROGRESS("progress", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_progress),

    // Text
    TEXT_HEADING("text_heading", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_heading),
    TEXT_BODY("text_body", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_body),
    TEXT_NOTE("text_note", SkGroup.TEXT, Sk.DIM_GOLD, R.string.sk_role_text_note),
    TEXT_UNSET("text_unset", SkGroup.TEXT, Sk.RED, R.string.sk_role_text_unset),
    FIELD_FRAME("field_frame", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_frame),
    FIELD_TEXT("field_text", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_text),
    FIELD_CURSOR("field_cursor", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_cursor),
    SELECTION_HANDLE("selection_handle", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_selection_handle),

    // Buttons
    PILL_FRAME("pill_frame", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_frame),
    PILL_TEXT("pill_text", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_text),
    PILL_GROUND("pill_ground", SkGroup.BUTTONS, Sk.BLACK, R.string.sk_role_pill_ground),
    PILL_DESTRUCTIVE("pill_destructive", SkGroup.BUTTONS, Sk.RED, R.string.sk_role_pill_destructive),
    ICON_BUTTON("icon_button", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_icon_button),

    // Switches and selection marks
    SWITCH_ON("switch_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_switch_on),
    SWITCH_OFF("switch_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_switch_off),
    MARK_ON("mark_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_mark_on),
    MARK_OFF("mark_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_mark_off),
    CHIP_ON("chip_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_chip_on),
    CHIP_OFF("chip_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_chip_off),
    CHIP_GROUND("chip_ground", SkGroup.SWITCHES, Sk.BLACK, R.string.sk_role_chip_ground),
    SLIDER_ACTIVE("slider_active", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_slider_active),
    SLIDER_TRACK("slider_track", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_slider_track),

    // Dialogs
    DIALOG_GROUND("dialog_ground", SkGroup.DIALOGS, Sk.BLACK, R.string.sk_role_dialog_ground),
    DIALOG_FRAME("dialog_frame", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_frame),
    DIALOG_TITLE("dialog_title", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_title),
    DIALOG_TEXT("dialog_text", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_text),

    // Menus
    MENU_GROUND("menu_ground", SkGroup.MENUS, Sk.BLACK, R.string.sk_role_menu_ground),
    MENU_FRAME("menu_frame", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_frame),
    MENU_LABEL("menu_label", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_label),
    MENU_DIVIDER("menu_divider", SkGroup.MENUS, Sk.DARK_ACCENT, R.string.sk_role_menu_divider),
    ICON_VIEW("icon_view", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_icon_view),
    ICON_CALL("icon_call", SkGroup.MENUS, Sk.GREEN, R.string.sk_role_icon_call),
    ICON_MESSAGE("icon_message", SkGroup.MENUS, Sk.HEAVY_BLUE, R.string.sk_role_icon_message),
    ICON_CONTACT("icon_contact", SkGroup.MENUS, Sk.LIGHT_BLUE, R.string.sk_role_icon_contact),
    ICON_SHARE("icon_share", SkGroup.MENUS, Sk.ORANGE, R.string.sk_role_icon_share),
    ICON_BLOCK("icon_block", SkGroup.MENUS, Sk.ROSE, R.string.sk_role_icon_block),
    ICON_DELETE("icon_delete", SkGroup.MENUS, Sk.RED, R.string.sk_role_icon_delete),

    // Lists, cards and the page's own lines
    CARD_GROUND("card_ground", SkGroup.LISTS, Sk.BLACK, R.string.sk_role_card_ground),
    CARD_FRAME("card_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_card_frame),
    LIST_PRIMARY("list_primary", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_list_primary),
    LIST_SECONDARY("list_secondary", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_list_secondary),
    LIST_DIVIDER("list_divider", SkGroup.LISTS, Sk.DARK_ACCENT, R.string.sk_role_list_divider),
    ROW_RULE("row_rule", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_row_rule),
    CHIP_FRAME("chip_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_frame),
    CHIP_TEXT("chip_text", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_text),

    // Bars: the system's two, and the title bar of a page
    BAR_STATUS("bar_status", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_status),
    BAR_NAVIGATION("bar_navigation", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_navigation),
    BAR_TOP_GROUND("bar_top_ground", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_top_ground),
    BAR_TOP_TITLE("bar_top_title", SkGroup.BARS, Sk.YELLOW, R.string.sk_role_bar_top_title),

    // Toasts
    TOAST_GROUND("toast_ground", SkGroup.TOASTS, Sk.BLACK, R.string.sk_role_toast_ground),
    TOAST_FRAME("toast_frame", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_frame),
    TOAST_TEXT("toast_text", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_text),

    // ---- The app's own surfaces. A new surface gets its group in SkGroup, its roles here and its
    // ---- section on the UI page in the same change.

    // Tabs: the house tab bar of the home screen
    TAB_LABEL("tab_label", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_label),
    TAB_DIM("tab_dim", SkGroup.TABS, Sk.TAB_DIM, R.string.sk_role_tab_dim),
    TAB_FRAME("tab_frame", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_frame),
    TAB_ICON_EPISODES("tab_icon_episodes", SkGroup.TABS, Sk.HEAVY_BLUE, R.string.sk_role_tab_icon_episodes),
    TAB_ICON_ABOUT("tab_icon_about", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_about),
    TAB_ICON_STATISTICS("tab_icon_statistics", SkGroup.TABS, Sk.GREEN, R.string.sk_role_tab_icon_statistics),
    TAB_ICON_SETTINGS("tab_icon_settings", SkGroup.TABS, Sk.YELLOW, R.string.sk_role_tab_icon_settings),
    TAB_ICON_CHAPTERS("tab_icon_chapters", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_chapters),
    TAB_ICON_NOTES("tab_icon_notes", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_notes),
    TAB_ICON_TRANSCRIPT("tab_icon_transcript", SkGroup.TABS, Sk.LIGHT_BLUE, R.string.sk_role_tab_icon_transcript),
    TAB_ICON_QUEUE("tab_icon_queue", SkGroup.TABS, Sk.HEAVY_BLUE, R.string.sk_role_tab_icon_queue),

    // The home page: the three blocks, the search field above them, and the way to a new podcast
    HOME_CONTINUE_FRAME("home_continue_frame", SkGroup.HOME, Sk.YELLOW, R.string.sk_role_home_continue_frame),
    HOME_CONTINUE_ICON("home_continue_icon", SkGroup.HOME, Sk.GREEN, R.string.sk_role_home_continue_icon),
    HOME_NEW_ICON("home_new_icon", SkGroup.HOME, Sk.ORANGE, R.string.sk_role_home_new_icon),
    HOME_PODCASTS_ICON("home_podcasts_icon", SkGroup.HOME, Sk.YELLOW, R.string.sk_role_home_podcasts_icon),
    HOME_ADD_ICON("home_add_icon", SkGroup.HOME, Sk.ORANGE, R.string.sk_role_home_add_icon),
    HOME_BADGE_FRAME("home_badge_frame", SkGroup.HOME, Sk.YELLOW, R.string.sk_role_home_badge_frame),
    HOME_BADGE_TEXT("home_badge_text", SkGroup.HOME, Sk.YELLOW, R.string.sk_role_home_badge_text),
    HOME_ERROR("home_error", SkGroup.HOME, Sk.RED, R.string.sk_role_home_error),

    // The podcast page: its header, and the cards of its episodes
    PODCAST_TITLE("podcast_title", SkGroup.PODCAST, Sk.YELLOW, R.string.sk_role_podcast_title),
    PODCAST_META("podcast_meta", SkGroup.PODCAST, Sk.DIM_GOLD, R.string.sk_role_podcast_meta),
    PODCAST_PLAYING_FRAME("podcast_playing_frame", SkGroup.PODCAST, Sk.YELLOW, R.string.sk_role_podcast_playing_frame),
    PODCAST_PLAY("podcast_play", SkGroup.PODCAST, Sk.YELLOW, R.string.sk_role_podcast_play),
    PODCAST_PLAYED_ICON("podcast_played_icon", SkGroup.PODCAST, Sk.LIGHT_BLUE, R.string.sk_role_podcast_played_icon),
    PODCAST_REFRESH_ICON("podcast_refresh_icon", SkGroup.PODCAST, Sk.GREEN, R.string.sk_role_podcast_refresh_icon),
    PODCAST_RATE_ICON("podcast_rate_icon", SkGroup.PODCAST, Sk.YELLOW, R.string.sk_role_podcast_rate_icon),

    // The episode page, and the actions of an episode wherever they stand
    EPISODE_PODCAST("episode_podcast", SkGroup.EPISODE, Sk.DIM_GOLD, R.string.sk_role_episode_podcast),
    EPISODE_TITLE("episode_title", SkGroup.EPISODE, Sk.YELLOW, R.string.sk_role_episode_title),
    EPISODE_META("episode_meta", SkGroup.EPISODE, Sk.DIM_GOLD, R.string.sk_role_episode_meta),
    EPISODE_PLAY_ICON("episode_play_icon", SkGroup.EPISODE, Sk.GREEN, R.string.sk_role_episode_play_icon),
    EPISODE_DOWNLOAD_ICON("episode_download_icon", SkGroup.EPISODE, Sk.GREEN, R.string.sk_role_episode_download_icon),
    EPISODE_QUEUE_ICON("episode_queue_icon", SkGroup.EPISODE, Sk.HEAVY_BLUE, R.string.sk_role_episode_queue_icon),
    EPISODE_NOTES_ICON("episode_notes_icon", SkGroup.EPISODE, Sk.LIGHT_BLUE, R.string.sk_role_episode_notes_icon),
    EPISODE_TIMER_ICON("episode_timer_icon", SkGroup.EPISODE, Sk.GREEN, R.string.sk_role_episode_timer_icon),
    EPISODE_WEB_ICON("episode_web_icon", SkGroup.EPISODE, Sk.ORANGE, R.string.sk_role_episode_web_icon),
    EPISODE_DATE_ICON("episode_date_icon", SkGroup.EPISODE, Sk.ORANGE, R.string.sk_role_episode_date_icon),
    EPISODE_LENGTH_ICON("episode_length_icon", SkGroup.EPISODE, Sk.GREEN, R.string.sk_role_episode_length_icon),
    EPISODE_SIZE_ICON("episode_size_icon", SkGroup.EPISODE, Sk.HEAVY_BLUE, R.string.sk_role_episode_size_icon),
    CHAPTER_ON("chapter_on", SkGroup.EPISODE, Sk.YELLOW, R.string.sk_role_chapter_on),
    CHAPTER_TIME("chapter_time", SkGroup.EPISODE, Sk.DIM_GOLD, R.string.sk_role_chapter_time),

    // The player: the bar at the foot of the screen and the full page
    PLAYER_GROUND("player_ground", SkGroup.PLAYER, Sk.BLACK, R.string.sk_role_player_ground),
    PLAYER_FRAME("player_frame", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_frame),
    PLAYER_TITLE("player_title", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_title),
    PLAYER_PLAY("player_play", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_play),
    PLAYER_SKIP("player_skip", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_skip),
    PLAYER_SEEK("player_seek", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_seek),
    PLAYER_SEEK_BUFFER("player_seek_buffer", SkGroup.PLAYER, Sk.SWITCH_OFF, R.string.sk_role_player_seek_buffer),
    PLAYER_SEEK_REST("player_seek_rest", SkGroup.PLAYER, Sk.OLIVE, R.string.sk_role_player_seek_rest),
    PLAYER_TIME("player_time", SkGroup.PLAYER, Sk.YELLOW, R.string.sk_role_player_time),
    PLAYER_SPEED_ICON("player_speed_icon", SkGroup.PLAYER, Sk.GREEN, R.string.sk_role_player_speed_icon),
    PLAYER_MARK_ICON("player_mark_icon", SkGroup.PLAYER, Sk.LIGHT_BLUE, R.string.sk_role_player_mark_icon),
    PLAYER_SLEEP_ICON("player_sleep_icon", SkGroup.PLAYER, Sk.GREEN, R.string.sk_role_player_sleep_icon),
    PLAYER_CLIP_ICON("player_clip_icon", SkGroup.PLAYER, Sk.ROSE, R.string.sk_role_player_clip_icon),
    PLAYER_VOLUME_ICON("player_volume_icon", SkGroup.PLAYER, Sk.GREEN, R.string.sk_role_player_volume_icon),
    PLAYER_QUEUE_ICON("player_queue_icon", SkGroup.PLAYER, Sk.HEAVY_BLUE, R.string.sk_role_player_queue_icon),
    PLAYER_SHARE_ICON("player_share_icon", SkGroup.PLAYER, Sk.ORANGE, R.string.sk_role_player_share_icon),
    PLAYER_RECORDING("player_recording", SkGroup.PLAYER, Sk.RED, R.string.sk_role_player_recording),

    // The states an episode can be in, and good and bad news in lists and logs
    STATE_ERROR("state_error", SkGroup.STATES, Sk.RED, R.string.sk_role_state_error),
    STATE_NEW("state_new", SkGroup.STATES, Sk.ORANGE, R.string.sk_role_state_new),
    STATE_LATER("state_later", SkGroup.STATES, Sk.YELLOW, R.string.sk_role_state_later),
    STATE_SOON("state_soon", SkGroup.STATES, Sk.YELLOW, R.string.sk_role_state_soon),
    STATE_AGAIN("state_again", SkGroup.STATES, Sk.LIGHT_BLUE, R.string.sk_role_state_again),
    STATE_FOREVER("state_forever", SkGroup.STATES, Sk.LIGHT_BLUE, R.string.sk_role_state_forever),
    STATE_PLAYED("state_played", SkGroup.STATES, Sk.LIGHT_BLUE, R.string.sk_role_state_played),
    STATE_OTHER("state_other", SkGroup.STATES, Sk.DIM_GOLD, R.string.sk_role_state_other),
    STATE_GOOD("state_good", SkGroup.STATES, Sk.GREEN, R.string.sk_role_state_good),
    STATE_IDLE("state_idle", SkGroup.STATES, Sk.SWITCH_OFF, R.string.sk_role_state_idle),

    // Filters: the head of a list that is narrowed
    FILTER_ON("filter_on", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_on),
    FILTER_OFF("filter_off", SkGroup.FILTERS, Sk.DARK_ACCENT, R.string.sk_role_filter_off),
    FILTER_GLOW("filter_glow", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_glow),
    FILTER_BADGE("filter_badge", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_badge),
    FILTER_COUNT("filter_count", SkGroup.FILTERS, Sk.YELLOW, R.string.sk_role_filter_count),

    // The file dialog: what it is open for, the directories, the files that cannot be taken, and what its search finds
    FILE_SURROUND("file_surround", SkGroup.FILES, Sk.SURROUND, R.string.sk_role_file_surround),
    FILE_SAVE("file_save", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_file_save),
    FILE_OPEN("file_open", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_file_open),
    FILE_DIRECTORY("file_directory", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_file_directory),
    FILE_NAME("file_name", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_file_name),
    FILE_BOX_FRAME("file_box_frame", SkGroup.FILES, Sk.DARK_ACCENT, R.string.sk_role_file_box_frame),
    FILE_MARK("file_mark", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_mark),
    FILE_BACK("file_back", SkGroup.FILES, Sk.SWITCH_OFF, R.string.sk_role_file_back),
    FILE_TOOL("file_tool", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_tool),
    FILE_ROW_LINE("file_row_line", SkGroup.FILES, Sk.ROW_LINE, R.string.sk_role_file_row_line),
    FILE_GRIP("file_grip", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_file_grip),
    SEARCH_NAME("search_name", SkGroup.FILES, Sk.ROSE, R.string.sk_role_search_name),
    SEARCH_TAGS("search_tags", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_search_tags),
    SEARCH_REGEX("search_regex", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_search_regex),
    SEARCH_HOW("search_how", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_search_how),
    FOUND_KINDS("found_kinds", SkGroup.FILES, Sk.HEAVY_BLUE, R.string.sk_role_found_kinds),
    FOUND_CODES("found_codes", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_found_codes),
    FOUND_YEARS("found_years", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_found_years),
    FOUND_DIRECTORIES("found_directories", SkGroup.FILES, Sk.WHITE, R.string.sk_role_found_directories),
    FOUND_PICTURES("found_pictures", SkGroup.FILES, Sk.LIGHT_BLUE, R.string.sk_role_found_pictures),
    FOUND_VIDEOS("found_videos", SkGroup.FILES, Sk.ROSE, R.string.sk_role_found_videos),
    FOUND_AUDIO("found_audio", SkGroup.FILES, Sk.ORANGE, R.string.sk_role_found_audio),
    FOUND_DOCUMENTS("found_documents", SkGroup.FILES, Sk.YELLOW, R.string.sk_role_found_documents),
    FOUND_ARCHIVES("found_archives", SkGroup.FILES, Sk.SWITCH_OFF, R.string.sk_role_found_archives),
    FOUND_APPS("found_apps", SkGroup.FILES, Sk.RED, R.string.sk_role_found_apps),
    FOUND_OTHER("found_other", SkGroup.FILES, Sk.GREY, R.string.sk_role_found_other),

    // The share dialog, and every figure that floats over a list without a frame
    SHARE_GRIP("share_grip", SkGroup.SHARE, Sk.YELLOW, R.string.sk_role_share_grip),
    SHARE_LINE("share_line", SkGroup.SHARE, Sk.DARK_ACCENT, R.string.sk_role_share_line),
    SHARE_TILE("share_tile", SkGroup.SHARE, Sk.DARK_ACCENT, R.string.sk_role_share_tile),
    SHARE_CAUTION("share_caution", SkGroup.SHARE, Sk.ORANGE, R.string.sk_role_share_caution),
    COUNT_TEXT("count_text", SkGroup.SHARE, Sk.DIM_GOLD, R.string.sk_role_count_text),
    COUNT_GROUND("count_ground", SkGroup.SHARE, Sk.BLACK, R.string.sk_role_count_ground),

    // Section icons: what kind of thing a section of the page is
    SEC_BASE("sec_base", SkGroup.SECTION_ICONS, Sk.YELLOW, R.string.sk_role_sec_base),
    SEC_CONTROLS("sec_controls", SkGroup.SECTION_ICONS, Sk.GREEN, R.string.sk_role_sec_controls),
    SEC_WORDS("sec_words", SkGroup.SECTION_ICONS, Sk.LIGHT_BLUE, R.string.sk_role_sec_words),
    SEC_FRAME("sec_frame", SkGroup.SECTION_ICONS, Sk.HEAVY_BLUE, R.string.sk_role_sec_frame),
    SEC_REACH("sec_reach", SkGroup.SECTION_ICONS, Sk.ORANGE, R.string.sk_role_sec_reach),
    SEC_WARN("sec_warn", SkGroup.SECTION_ICONS, Sk.RED, R.string.sk_role_sec_warn),
    SEC_FLASH("sec_flash", SkGroup.SECTION_ICONS, Sk.ROSE, R.string.sk_role_sec_flash),
}

/** How a measure is counted and shown. */
enum class SkUnit { DP_HUNDREDTHS, DP, SP, PERCENT, WEIGHT, MS }

/** Every measure the page sets with a slider. Frame widths go down to 0. */
enum class SkSize(val key: String, val group: SkGroup, val default: Int, val min: Int, val max: Int, val step: Int, val unit: SkUnit, @StringRes val label: Int) {
    TEXT_SCALE("text_scale", SkGroup.TEXT, 100, 50, 200, 5, SkUnit.PERCENT, R.string.sk_size_text_scale),
    TEXT_WEIGHT("text_weight", SkGroup.TEXT, 400, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_text_weight),
    HEADING_SIZE("heading_size", SkGroup.TEXT, 20, 12, 36, 1, SkUnit.SP, R.string.sk_size_heading_size),
    HEADING_WEIGHT("heading_weight", SkGroup.TEXT, 700, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_heading_weight),
    LABEL_SIZE("label_size", SkGroup.TEXT, 16, 10, 28, 1, SkUnit.SP, R.string.sk_size_label_size),
    NOTE_SIZE("note_size", SkGroup.TEXT, 13, 8, 24, 1, SkUnit.SP, R.string.sk_size_note_size),

    PILL_MAIN("pill_main", SkGroup.BUTTONS, 300, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_main),
    PILL_REGULAR("pill_regular", SkGroup.BUTTONS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_regular),
    PILL_ROUNDNESS("pill_roundness", SkGroup.BUTTONS, 100, 0, 100, 5, SkUnit.PERCENT, R.string.sk_size_pill_roundness),

    SWITCH_OUTLINE("switch_outline", SkGroup.SWITCHES, 200, 0, 600, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_switch_outline),

    DIALOG_FRAME("dialog_frame_width", SkGroup.DIALOGS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_dialog_frame),
    DIALOG_RADIUS("dialog_radius", SkGroup.DIALOGS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_dialog_radius),

    MENU_FRAME("menu_frame_width", SkGroup.MENUS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_menu_frame),

    CARD_FRAME("card_frame_width", SkGroup.LISTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_card_frame),
    CARD_RADIUS("card_radius", SkGroup.LISTS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_card_radius),
    DIVIDER("divider_width", SkGroup.LISTS, 100, 0, 400, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_divider),
    INDENT("indent", SkGroup.LISTS, 28, 8, 56, 2, SkUnit.DP, R.string.sk_size_indent),
    ROW_PADDING("row_padding", SkGroup.LISTS, 2, 0, 16, 1, SkUnit.DP, R.string.sk_size_row_padding),
    GROUP_SPACING("group_spacing", SkGroup.LISTS, 14, 0, 40, 1, SkUnit.DP, R.string.sk_size_group_spacing),

    TOAST_FRAME("toast_frame_width", SkGroup.TOASTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_toast_frame),

    TAB_FRAME("tab_frame_width", SkGroup.TABS, 150, 0, 600, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_tab_frame),
    TAB_LABEL("tab_label_size", SkGroup.TABS, 15, 10, 28, 1, SkUnit.SP, R.string.sk_size_tab_label),

    // Home, podcast page, player
    HOME_COVER("home_cover", SkGroup.HOME, 96, 48, 200, 4, SkUnit.DP, R.string.sk_size_home_cover),
    PODCAST_COVER("podcast_cover", SkGroup.PODCAST, 72, 40, 160, 4, SkUnit.DP, R.string.sk_size_podcast_cover),
    EPISODE_COVER("episode_cover", SkGroup.EPISODE, 56, 32, 120, 4, SkUnit.DP, R.string.sk_size_episode_cover),
    PLAYER_SEEK_HEIGHT("player_seek_height", SkGroup.PLAYER, 6, 2, 20, 1, SkUnit.DP, R.string.sk_size_player_seek_height),
    PLAYER_FRAME("player_frame_width", SkGroup.PLAYER, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_player_frame),

    // Filters
    FILTER_ON_FRAME("filter_on_frame", SkGroup.FILTERS, 300, 50, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_filter_on_frame),
    FILTER_OFF_FRAME("filter_off_frame", SkGroup.FILTERS, 125, 50, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_filter_off_frame),
    FILTER_GLOW("filter_glow", SkGroup.FILTERS, 100, 0, 200, 10, SkUnit.PERCENT, R.string.sk_size_filter_glow),
    FILTER_BAR("filter_bar", SkGroup.FILTERS, 6, 2, 24, 1, SkUnit.DP, R.string.sk_size_filter_bar),
    FILTER_BAR_CHOSEN("filter_bar_chosen", SkGroup.FILTERS, 10, 2, 24, 1, SkUnit.DP, R.string.sk_size_filter_bar_chosen),
    FILTER_DIM("filter_dim", SkGroup.FILTERS, 38, 10, 100, 2, SkUnit.PERCENT, R.string.sk_size_filter_dim),
    FILTER_BADGE("filter_badge", SkGroup.FILTERS, 18, 12, 32, 1, SkUnit.DP, R.string.sk_size_filter_badge),
    FILTER_CHIP("filter_chip", SkGroup.FILTERS, 34, 24, 56, 1, SkUnit.DP, R.string.sk_size_filter_chip),

}

/** The settable fonts. A value is an id of [SkFonts]. */
enum class SkFont(val key: String, @StringRes val label: Int, val default: String = SkFonts.SYSTEM) {
    TEXT("text", R.string.sk_font_text),
    HEADING("heading", R.string.sk_font_heading),
}

/** The values written once: the two primaries, and the colours that carry a meaning. */
object Sk {
    const val YELLOW = 0xFFFFFF00.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val GREY = 0xFF9E9E9E.toInt()
    const val BLACK = 0xFF000000.toInt()
    /** The app behind a dialog that takes almost the whole screen. */
    const val SURROUND = 0xB3000000.toInt()
    const val DIM_GOLD = 0xFFC8C800.toInt()
    const val DARK_ACCENT = 0xFFB3B300.toInt()
    const val SWITCH_OFF = 0xFF8C8C00.toInt()
    const val SELECTED = 0xFF333300.toInt()
    const val RED = 0xFFFF0000.toInt()
    const val GREEN = 0xFF00A550.toInt()
    const val LIGHT_BLUE = 0xFF00B0FF.toInt()
    const val HEAVY_BLUE = 0xFF0066FF.toInt()
    const val ORANGE = 0xFFFF8000.toInt()
    const val ROSE = 0xFFFF3D7F.toInt()
    const val OLIVE = 0xFF5C5C00.toInt()
    /** The accent mixed 30 in 100 into the ground. */
    const val ROW_LINE = 0xFF4D4D00.toInt()
    /** The label of a tab behind: the accent at 82 %. */
    const val TAB_DIM = 0xFFD1D100.toInt()
}

/**
 * The store behind the UI page: every role, measure and font, the page's own arrangement and the
 * app's language, in one preferences file ("shiroikuma_ui"), mirrored into Compose state so that
 * a change is drawn at once.
 */
object SkUi {
    const val PREFS = "shiroikuma_ui"

    /** What the file dialog remembers of this phone: the directories used last, the order, the looks. Never exported. */
    const val APP_PREFS = "shiroikuma_files"
    private const val FILES_REFUSED = "files_refused"

    // Kept with the page and exported with it: the tag list that all apps share, and the share dialog's arrangement.
    const val TAG_LIST = "tag_list_path"
    const val SHARE_ORDER = "share_order"
    const val SHARE_HIDDEN = "share_hidden"
    const val SHARE_LINKS = "share_links"
    const val SHARE_EDITS = "share_edits"
    private val TEXTS = setOf(TAG_LIST, SHARE_ORDER, SHARE_HIDDEN, SHARE_LINKS, SHARE_EDITS)

    private const val RECENT = "recent_colors"
    private const val ORDER = "section_order"
    private const val OPEN = "sections_open"
    const val LANGUAGE = "app_language"
    private const val FILTERS = "filter_layout"
    private const val RECENT_MAX = 12
    private const val MOVED = "moved_in"

    private var prefs: SharedPreferences? = null
    private val colors = mutableStateMapOf<SkRole, Int>()
    private val sizes = mutableStateMapOf<SkSize, Int>()
    private val fonts = mutableStateMapOf<SkFont, String>()

    /** Bumped by every change: what a theme built from the roles is remembered against. */
    var revision by mutableIntStateOf(0)
        private set

    /** Bumped when a font file is imported or removed. */
    var fontRevision by mutableIntStateOf(0)
        private set

    var recentColors by mutableStateOf<List<Int>>(emptyList())
        private set
    var sectionOrder by mutableStateOf<List<String>>(emptyList())
        private set
    var openSections by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Per screen with filters: their order, the pinned ones, and how the fold-under stands ([FilterLayout]). */
    var filterLayout by mutableStateOf("")
        private set

    private val texts = mutableStateMapOf<String, String>()

    /** One of the [TEXTS]; empty while it is not set. */
    fun text(key: String): String = texts[key].orEmpty()

    fun storeText(key: String, value: String) = storeTexts(mapOf(key to value))

    /** Several that belong together, in one write. */
    fun storeTexts(all: Map<String, String>) {
        texts.putAll(all)
        prefs?.edit()?.also { e -> all.forEach { (k, v) -> e.putString(k, v) } }?.apply()
    }

    private var filePrefs: SharedPreferences? = null

    /** Whether the access to all files was refused: Android's picker then comes without a question. A thing of this install. */
    var filesRefused by mutableStateOf(false)
        private set

    fun storeFilesRefused(refused: Boolean) {
        filesRefused = refused
        filePrefs?.edit()?.putBoolean(FILES_REFUSED, refused)?.apply()
    }

    /** Safe to call from anywhere, any number of times; the roles answer with their defaults before it. */
    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        filePrefs = context.applicationContext.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
        filesRefused = filePrefs?.getBoolean(FILES_REFUSED, false) == true
        load()
        moveIn(context)
    }

    private fun load() {
        val p = prefs ?: return
        colors.clear(); sizes.clear(); fonts.clear()
        SkRole.entries.forEach { r -> if (p.contains("c_${r.key}")) colors[r] = p.getInt("c_${r.key}", r.default) }
        SkSize.entries.forEach { s -> if (p.contains("s_${s.key}")) sizes[s] = p.getInt("s_${s.key}", s.default).coerceIn(s.min, s.max) }
        SkFont.entries.forEach { f -> p.getString("f_${f.key}", null)?.let { fonts[f] = it } }
        recentColors = csv(p.getString(RECENT, "")).mapNotNull { it.toLongOrNull(16)?.toInt() }
        sectionOrder = csv(p.getString(ORDER, ""))
        openSections = csv(p.getString(OPEN, "")).toSet()
        filterLayout = p.getString(FILTERS, "").orEmpty()
        texts.clear()
        TEXTS.forEach { k -> p.getString(k, null)?.let { texts[k] = it } }
        revision++
    }

    private fun csv(s: String?): List<String> = s.orEmpty().split(',').filter { it.isNotBlank() }

    fun argb(role: SkRole): Int = colors[role] ?: role.default
    fun color(role: SkRole): Color = Color(argb(role))
    fun isSet(role: SkRole): Boolean = role in colors

    fun setColor(role: SkRole, argb: Int) {
        colors[role] = argb
        prefs?.edit()?.putInt("c_${role.key}", argb)?.apply()
        revision++
    }

    fun resetColor(role: SkRole) {
        colors.remove(role)
        prefs?.edit()?.remove("c_${role.key}")?.apply()
        revision++
    }

    fun resetAllColors() {
        val e = prefs?.edit()
        SkRole.entries.forEach { e?.remove("c_${it.key}") }
        e?.apply()
        colors.clear()
        revision++
    }

    fun size(size: SkSize): Int = sizes[size] ?: size.default

    /** [size] in dp, for the measures counted in dp or hundredths of one. */
    fun dp(size: SkSize): Dp = if (size.unit == SkUnit.DP_HUNDREDTHS) (size(size) / 100f).dp else size(size).dp

    fun setSize(size: SkSize, value: Int) {
        val v = value.coerceIn(size.min, size.max)
        sizes[size] = v
        prefs?.edit()?.putInt("s_${size.key}", v)?.apply()
        revision++
    }

    fun resetSize(size: SkSize) {
        sizes.remove(size)
        prefs?.edit()?.remove("s_${size.key}")?.apply()
        revision++
    }

    fun font(font: SkFont): String = fonts[font] ?: font.default

    fun setFont(font: SkFont, id: String) {
        fonts[font] = id
        prefs?.edit()?.putString("f_${font.key}", id)?.apply()
        revision++
    }

    fun fontsChanged() { fontRevision++; revision++ }

    /** Remembers [argb] as the colour chosen last: the one-tap boxes above the sliders. */
    fun rememberColor(argb: Int) {
        val next = (listOf(argb) + recentColors.filter { it != argb }).take(RECENT_MAX)
        recentColors = next
        prefs?.edit()?.putString(RECENT, next.joinToString(",") { Integer.toHexString(it) })?.apply()
    }

    fun storeSectionOrder(order: List<String>) {
        sectionOrder = order
        prefs?.edit()?.putString(ORDER, order.joinToString(","))?.apply()
    }

    fun storeFilterLayout(encoded: String) {
        filterLayout = encoded
        prefs?.edit()?.putString(FILTERS, encoded)?.apply()
    }

    fun resetFilterLayout() {
        filterLayout = ""
        prefs?.edit()?.remove(FILTERS)?.apply()
    }

    fun resetSectionOrder() {
        sectionOrder = emptyList()
        prefs?.edit()?.remove(ORDER)?.apply()
    }

    fun setSectionOpen(key: String, open: Boolean) {
        val next = if (open) openSections + key else openSections - key
        openSections = next
        prefs?.edit()?.putString(OPEN, next.joinToString(","))?.apply()
    }

    var language: String
        get() = prefs?.getString(LANGUAGE, "").orEmpty()
        set(v) { prefs?.edit()?.putString(LANGUAGE, v)?.commit() }

    /** Everything back to what a new install shows; the app's language stays. */
    fun resetEverything() {
        val p = prefs ?: return
        val language = language
        p.edit().clear().putString(LANGUAGE, language).putBoolean(MOVED, true).commit()
        load()
    }

    /** Every stored value of the page, for the export. */
    fun snapshot(): Map<String, Any?> = prefs?.all.orEmpty().filterKeys { it != MOVED }

    /** Waits until everything set so far is on the disk, whoever set it. */
    fun flush() { prefs?.edit()?.commit() }

    /**
     * Takes values from an export, merging them in. A file is not trusted: only the keys this build
     * knows are read, each with the type it is stored with. Keys of the store before this one
     * (exports up to 12.29.3+000) are carried over by [legacy].
     *
     * Written with commit(), not apply(): the app that drives a restore may kill this process the
     * instant it hears of success.
     */
    fun take(values: Map<String, Any>) {
        val p = prefs ?: return
        val e = p.edit()
        val sizesByKey = SkSize.entries.associateBy { "s_${it.key}" }
        val roleKeys = SkRole.entries.mapTo(HashSet()) { "c_${it.key}" }
        val fontKeys = SkFont.entries.mapTo(HashSet()) { "f_${it.key}" }
        (legacy(values) + values).forEach { (k, v) ->
            when {
                k in roleKeys -> (v as? Number)?.let { e.putInt(k, it.toInt()) }
                k in sizesByKey -> (v as? Number)?.let { n -> sizesByKey.getValue(k).let { s -> e.putInt(k, n.toInt().coerceIn(s.min, s.max)) } }
                k in fontKeys -> (v as? String)?.let { e.putString(k, it) }
                k == RECENT -> (v as? String)?.let { e.putString(k, recentAsHex(it)) }
                k == ORDER || k == OPEN || k == LANGUAGE || k == FILTERS || k in TEXTS -> (v as? String)?.let { e.putString(k, it) }
            }
        }
        e.commit()
        load()
    }

    /** The old store kept the recent colours as signed decimal numbers; this one keeps them in hexadecimal, eight digits each. */
    private fun recentAsHex(csv: String): String = csv(csv).mapNotNull { one ->
        if (one.length == 8 && one.none { it == '-' } && one.toLongOrNull(16) != null) one else one.toIntOrNull()?.let { Integer.toHexString(it) }
    }.joinToString(",")

    /** What the five colours, the font and the three measures of the old page mean here. A value that was the old default is left to the new one. */
    private fun legacy(old: Map<String, Any>): Map<String, Any> = buildMap {
        fun colour(key: String, was: Int, to: (SkRole) -> Boolean) {
            val v = (old[key] as? Number)?.toInt() ?: return
            if (v != was) SkRole.entries.filter(to).forEach { put("c_${it.key}", v) }
        }
        fun words(r: SkRole) = r.key.endsWith("_text") || r.key.endsWith("_title") || r.key.endsWith("_label") || r.key in setOf("text_heading", "text_body", "list_primary")
        fun frames(r: SkRole) = r.key.endsWith("_frame")
        colour("background_color", Sk.BLACK) { it.default == Sk.BLACK }
        colour("accent_color", Sk.YELLOW) { it.default == Sk.YELLOW && !words(it) && !frames(it) }
        colour("text_color", Sk.YELLOW) { it.default == Sk.YELLOW && words(it) }
        colour("border_color", Sk.YELLOW) { it.default == Sk.YELLOW && frames(it) }
        colour("secondary_text_color", Sk.DARK_ACCENT) { it.default == Sk.DIM_GOLD }
        (old["font_family"] as? String)?.takeIf { it.isNotEmpty() }?.let { f -> SkFont.entries.forEach { put("f_${it.key}", f) } }
        (old["font_scale"] as? Number)?.let { n -> (n.toFloat() * 100).let { if (it != 100f) put("s_${SkSize.TEXT_SCALE.key}", Math.round(it)) } }
        (old["font_weight"] as? Number)?.toInt()?.takeIf { it > 0 }?.let { put("s_${SkSize.TEXT_WEIGHT.key}", it) }
        (old["corner_roundness"] as? Number)?.toInt()?.takeIf { it != 12 }?.let { put("s_${SkSize.CARD_RADIUS.key}", it); put("s_${SkSize.DIALOG_RADIUS.key}", it) }
        (old["border_width"] as? Number)?.toInt()?.takeIf { it != 1 }?.let { put("s_${SkSize.CARD_FRAME.key}", it * 100); put("s_${SkSize.DIALOG_FRAME.key}", it * 100) }
    }

    /** True the first time it is asked for [what] on this install, and never again. */
    fun once(what: String): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean("once_$what", false)) return false
        p.edit().putBoolean("once_$what", true).commit()
        return true
    }

    /** Once per install: what was set on the page before this one is carried over. The old file stays where it is. */
    private fun moveIn(context: Context) {
        val p = prefs ?: return
        if (p.getBoolean(MOVED, false)) return
        val old = context.applicationContext.getSharedPreferences("kuchusen_ui", Context.MODE_PRIVATE).all.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
        if (old.isNotEmpty()) take(old)
        p.edit().putBoolean(MOVED, true).commit()
    }
}
