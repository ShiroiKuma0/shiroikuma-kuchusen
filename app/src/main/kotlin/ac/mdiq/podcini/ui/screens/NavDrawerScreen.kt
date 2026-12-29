package ac.mdiq.podcini.ui.screens

import ac.mdiq.podcini.ui.house.Cover
import ac.mdiq.podcini.ui.house.RoundButton
import ac.mdiq.podcini.ui.house.ink
import ac.mdiq.podcini.ui.house.labelSize
import ac.mdiq.podcini.ui.house.noteSize
import ac.mdiq.podcini.ui.sk.SkDivider
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.LooksTwo
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ac.mdiq.podcini.R
import ac.mdiq.podcini.ui.house.PLAYER_BAR
import ac.mdiq.podcini.ui.house.PLAYER_BARS
import ac.mdiq.podcini.playback.PlaybackService.Companion.playbackService
import ac.mdiq.podcini.playback.activeTheatresCount
import ac.mdiq.podcini.storage.database.feedCountFlow
import ac.mdiq.podcini.storage.database.getEpisodesCount
import ac.mdiq.podcini.storage.database.queuesLive
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.ui.screens.prefscreens.PFNav
import ac.mdiq.podcini.ui.screens.prefscreens.pfBackStack
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Logm
import ac.mdiq.podcini.utils.sessionLogsFlow
import ac.mdiq.podcini.utils.showMemoryUsage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.xilinjia.krdb.query.Sort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

private const val TAG = "NavDrawerScreen"

data class FeedBrief(val id: Long, val title: String?, val imageUrl: String?)

val LocalDrawerController = staticCompositionLocalOf<DrawerController?> { null }
val LocalDrawerState = staticCompositionLocalOf<DrawerState> { error("DrawerState not provided") }

@Composable
fun NavDrawerScreen() {
    val lifecycleOwner = LocalLifecycleOwner.current
    val drawerCtrl = LocalDrawerController.current
    val drawerState = LocalDrawerState.current

    val feedBriefs = remember { mutableStateListOf<FeedBrief>() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> { }
                Lifecycle.Event.ON_START -> { }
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

    val theatresCount by activeTheatresCount.collectAsStateWithLifecycle()
    LaunchedEffect(drawerState.isOpen) {
        Logd(TAG) { "LaunchedEffect(drawerState.currentValue): ${drawerState.isOpen}" }
        if (drawerState.isOpen) withContext(Dispatchers.IO) {
            navMap[Screens.Library.name]?.count = "${feedCountFlow.value}: ${getEpisodesCount(null)}"
            navMap[Screens.Queues.name]?.count = "${queuesLive.size}: ${queuesLive.sumOf { it.size()}}"
            val feeds_ = realm.query(Feed::class).sort("lastPlayed", sortOrder = Sort.DESCENDING).limit(8).find()
            withContext(Dispatchers.Main) {
                feedBriefs.clear()
                for (f in feeds_) feedBriefs.add(FeedBrief(f.id, f.title, f.images.firstOrNull()?.href))
            }
        }
    }

    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidthDp = with(density) { windowSize.width.toDp() }
    val drawerWidth = min(350.dp,windowWidthDp * 0.7f)
    val myShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)

    fun open(key: NavKey, popMode: PopMode = PopMode.None) {
        navTo(key, popMode)
        drawerCtrl?.close()
    }
    @Composable
    fun Line(icon: ImageVector, tint: SkRole, label: String, onLongClick: (() -> Unit)? = null, onClick: () -> Unit, end: @Composable RowScope.() -> Unit = {}) = Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick).heightIn(min = 50.dp).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = ink(tint), modifier = Modifier.size(26.dp))
        Text(label, color = ink(SkRole.LIST_PRIMARY), fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 2).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
        end()
    }

    ModalDrawerSheet(modifier = Modifier.width(drawerWidth).border(SkUi.dp(SkSize.CARD_FRAME).coerceAtLeast(1.dp), ink(SkRole.CARD_FRAME), myShape),
        drawerContainerColor = ink(SkRole.GROUND), drawerTonalElevation = 0.dp, drawerShape = myShape, windowInsets = WindowInsets.systemBars) {
        Column(modifier = Modifier.background(ink(SkRole.GROUND)).fillMaxSize().padding(10.dp)) {
            Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_launcher_sk_foreground), null, tint = ink(SkRole.ACCENT), modifier = Modifier.size(46.dp))
                Text(stringResource(R.string.app_name), color = ink(SkRole.TEXT_HEADING), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SkDivider()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                for ((key, value) in navMap) Line(value.icon, value.tint, stringResource(value.nameRes), onClick = {
                    Logd(TAG) { "nav.key: $key" }
                    if (key == Screens.Library.name) feedIdsToUse = listOf()
                    open(value.navKey, PopMode.Clear)
                }) {
                    if (value.count.isNotBlank()) Text(value.count, color = ink(SkRole.LIST_SECONDARY), fontSize = noteSize())
                    when (key) {
                        Screens.Logs.name -> {
                            RoundButton(Icons.AutoMirrored.Rounded.ReceiptLong, stringResource(R.string.kuchusen_recent_logs), size = 38.dp) {
                                Logm(TAG, "Recent logs:", sessionLogsFlow.value.reversed().take(5).joinToString("\n")); drawerCtrl?.close()
                            }
                            RoundButton(Icons.Rounded.Memory, stringResource(R.string.kuchusen_memory), size = 38.dp, tint = SkRole.ICON_CALL) { showMemoryUsage(); drawerCtrl?.close() }
                        }
                        Screens.Facets.name -> {
                            RoundButton(Icons.Rounded.FiberNew, stringResource(R.string.kuchusen_new_episodes), size = 38.dp, tint = SkRole.STATE_NEW) { open(Facets(modeName = QuickAccess.New.name)) }
                            RoundButton(Icons.Rounded.History, stringResource(R.string.kuchusen_only_history), size = 38.dp, tint = SkRole.ICON_MESSAGE) { open(Facets(modeName = QuickAccess.History.name)) }
                        }
                        Screens.Search.name -> RoundButton(Icons.Rounded.Add, stringResource(R.string.kuchusen_add_podcast), size = 38.dp, tint = SkRole.ICON_CALL) { open(OnlineSearch(), PopMode.Clear) }
                    }
                }
                SkDivider(Modifier.padding(vertical = 4.dp))
                Line(Icons.Rounded.Settings, SkRole.ICON_VIEW, stringResource(R.string.settings_label), onClick = { open(Settings, PopMode.Clear) }, onLongClick = {
                    // Long-press jumps straight to the fork's 白い熊 空中線 UI page.
                    pfBackStack.clear()
                    pfBackStack.add(PFNav.Portal)
                    pfBackStack.add(PFNav.KuchusenUI)
                    open(Settings, PopMode.Clear)
                }) {
                    RoundButton(if (theatresCount == 1) Icons.Rounded.LooksOne else Icons.Rounded.LooksTwo, stringResource(R.string.kuchusen_players), size = 38.dp, main = theatresCount > 1) {
                        Logd(TAG) { "activeTheatres: $theatresCount" }
                        activeTheatresCount.update { if (theatresCount == 1) 2 else { playbackService?.shutdownPlayer(1); 1 } }
                        playerMinHeight = if (activeTheatresCount.value == 1) PLAYER_BAR else PLAYER_BARS
                        playbackService?.switchPlayersMode()
                    }
                }
                SkDivider(Modifier.padding(vertical = 4.dp))
                for ((id, title, imageUrl) in feedBriefs) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    open(FeedDetails(feedId = id))
                    sheetState.value = SheetPos.Partial
                }.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(imageUrl, Modifier.size(42.dp), radius = 9.dp)
                    Text(title ?: stringResource(R.string.kuchusen_no_title), color = ink(SkRole.LIST_PRIMARY), fontSize = labelSize(), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
                }
            }
            if (sheetState.value == SheetPos.Hidden) SkPill(stringResource(R.string.kuchusen_show_player), Modifier.padding(top = 8.dp), fillWidth = true, icon = Icons.Rounded.PlayCircle, iconTint = ink(SkRole.PLAYER_PLAY)) { sheetState.value = SheetPos.Partial }
        }
    }
}

data class NavItem(val navKey: NavKey, val icon: ImageVector, val tint: SkRole, val nameRes: Int) {
    var count by mutableStateOf("")
}

private val navMap: LinkedHashMap<String, NavItem> = linkedMapOf(
    Screens.Home.name to NavItem(Home, Icons.Rounded.Home, SkRole.ICON_VIEW, R.string.kuchusen_home),
    Screens.Library.name to NavItem(Library, Icons.Rounded.Podcasts, SkRole.ICON_SHARE, R.string.library),
    Screens.Queues.name to NavItem(Queues(), Icons.AutoMirrored.Rounded.PlaylistPlay, SkRole.ICON_MESSAGE, R.string.queue_label),
    Screens.Facets.name to NavItem(Facets(), Icons.Rounded.Category, SkRole.ICON_BLOCK, R.string.facets),
    Screens.Search.name to NavItem(Search, Icons.Rounded.Search, SkRole.ICON_VIEW, R.string.search_label),
    Screens.Logs.name to NavItem(Logs, Icons.Rounded.History, SkRole.ICON_CONTACT, R.string.logs_label),
    Screens.Statistics.name to NavItem(Statistics, Icons.Rounded.BarChart, SkRole.ICON_CALL, R.string.statistics_label),
)

interface DrawerController {
    fun isOpen(): Boolean
    fun open()
    fun close()
    fun toggle()
}