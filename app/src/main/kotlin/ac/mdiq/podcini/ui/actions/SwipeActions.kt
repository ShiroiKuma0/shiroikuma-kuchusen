package ac.mdiq.podcini.ui.actions

import ac.mdiq.podcini.ui.house.PageHeading
import ac.mdiq.podcini.ui.sk.SkPill
import ac.mdiq.podcini.ui.sk.SkRole
import ac.mdiq.podcini.ui.sk.SkSize
import ac.mdiq.podcini.ui.sk.SkUi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.ui.unit.sp
import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.database.appAttribsFlow

import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.ui.compose.CommonPopupCard
import ac.mdiq.podcini.ui.compose.textColor
import ac.mdiq.podcini.ui.screens.Screens
import ac.mdiq.podcini.utils.Logd
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import ac.mdiq.podcini.ui.sk.m3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class SwipeActions(private val tag: String, private val isSubscribed: Boolean = true) {
    var right by mutableStateOf<EpisodeAction>(NoAction())
    var left by mutableStateOf<EpisodeAction>(NoAction())

    fun initActions(actions_: String) {
        Logd("SwipeActions") { " initActions: $actions_"}
        val actions = actions_.split(",".toRegex()).dropLastWhile { it.isEmpty() }.toTypedArray()
        if (actions.size == 2) {
            this.right = episodeActions.firstOrNull { a: EpisodeAction -> a.id == actions[0] } ?: episodeActions[0]
            this.left = episodeActions.firstOrNull { a: EpisodeAction -> a.id == actions[1] } ?: episodeActions[0]
        }
    }

    init {
        initActions((appAttribsFlow!!.value.swipeActionsMap[tag] ?: ""))
    }

    @Composable
    fun ActionOptionsDialog() {
        left.ActionOptions()
        right.ActionOptions()
    }

    @Composable
    fun SwipeActionsSettingDialog(onDismiss: () -> Unit) {
        val context by rememberUpdatedState(LocalContext.current)
        val leftAction = remember { mutableStateOf(left) }
        val rightAction = remember { mutableStateOf(right) }
        var keys by remember { mutableStateOf(if (isSubscribed) episodeActions else episodeActions.filter { !it.subscribedOnly }) }
        var direction by remember { mutableIntStateOf(0) }
        var showPickerDialog by remember { mutableStateOf(false) }
        if (showPickerDialog) {
            CommonPopupCard(onDismiss = { showPickerDialog = false }) {
                LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.padding(8.dp)) {
                    items(keys) { key ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)
                            .clickable {
                                when (direction) {
                                    -1 -> leftAction.value = key
                                    1 -> rightAction.value = key
                                    else -> {}
                                }
                                showPickerDialog = false
                            }) {
                            Icon(imageVector = ImageVector.vectorResource(key.iconRes), tint = key.color, contentDescription = null, modifier = Modifier.width(35.dp).height(35.dp))
                            Text(key.title, color = textColor, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        } else CommonPopupCard(onDismiss = { onDismiss() }) {
            Logd("SwipeActions") { "SwipeActionsSettingDialog tag: $tag" }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                val forScreen = remember(tag) {
                    if (tag != Screens.Queues.name) keys = keys.filter { a: EpisodeAction -> a !is RemoveFromAllQueues && a !is RemoveFromCurQueue }
                    when (tag) {
                        Screens.Facets.name -> context.getString(R.string.facets)
                        Screens.OnlineFeed.name -> context.getString(R.string.online_episodes_label)
                        Screens.Search.name -> context.getString(R.string.search_label)
                        Screens.FeedDetails.name -> context.getString(R.string.subscription)
                        Screens.Queues.name -> context.getString(R.string.queue_label)
                        else -> { tag }
                    } }
                PageHeading(stringResource(R.string.swipeactions_label) + " – " + forScreen, Icons.Rounded.Swipe, SkRole.ICON_CONTACT)
                @Composable
                fun Side(label: Int, action: EpisodeAction, way: Int) = Column {
                    Text(stringResource(label), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(start = 16.dp, bottom = 3.dp))
                    SkPill(action.title, opens = true, icon = ImageVector.vectorResource(action.iconRes), iconTint = action.color) { direction = way; showPickerDialog = true }
                }
                Side(R.string.swipe_left, leftAction.value, -1)
                Side(R.string.swipe_right, rightAction.value, 1)
                Button(onClick = {
                    initActions("${rightAction.value.id},${leftAction.value.id}")
                    appIOScope.launch { upsert(appAttribsFlow!!.value) { it.swipeActionsMap[tag] = "${rightAction.value.id},${leftAction.value.id}" } }
                    onDismiss()
                }) { Text(stringResource(R.string.confirm_label)) }
            }
        }
    }
}
