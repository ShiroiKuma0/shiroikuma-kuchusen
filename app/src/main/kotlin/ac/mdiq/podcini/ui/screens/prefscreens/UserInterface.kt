package ac.mdiq.podcini.ui.screens.prefscreens

import ac.mdiq.podcini.PodciniApp.Companion.appIOScope
import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.database.appAttribsFlow
import ac.mdiq.podcini.storage.database.appPrefsFlow

import ac.mdiq.podcini.storage.database.upsert
import ac.mdiq.podcini.ui.compose.CustomTextStyles
import ac.mdiq.podcini.ui.compose.TitleSummaryActionColumn
import ac.mdiq.podcini.ui.compose.TitleSummarySwitchRow
import ac.mdiq.podcini.ui.compose.textColor
import ac.mdiq.podcini.ui.screens.DefaultPages
import ac.mdiq.podcini.utils.LogLevel
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import ac.mdiq.podcini.ui.sk.m3.AlertDialog
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import ac.mdiq.podcini.ui.sk.m3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun UserInterfaceScreen() {
    val appPrefs by appPrefsFlow!!.collectAsStateWithLifecycle()

    BackHandler(enabled = true) { pfBackStack.removeLastOrNull() }

    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp).verticalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface)) {
        Text(stringResource(R.string.appearance), color = textColor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        // Upstream's choice of a theme stood here; every colour is set on the 白い熊 空中線 UI page.
        TitleSummaryActionColumn(R.string.kuchusen_ui_label, R.string.kuchusen_ui_sum) { pfBackStack.add(PFNav.KuchusenUI) }
        TitleSummarySwitchRow(R.string.pref_episode_cover_title, R.string.pref_episode_cover_summary, appPrefs.useEpisodeCover) { appIOScope.launch { upsert(appPrefs) { p-> p.useEpisodeCover = it } } }
        Text(stringResource(R.string.external_elements), color = textColor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 15.dp))
        TitleSummarySwitchRow(R.string.pref_show_notification_skip_title, R.string.pref_show_notification_skip_sum, appPrefs.showSkip) { appIOScope.launch { upsert(appPrefs) { p-> p.showSkip = it } } }
        Text(stringResource(R.string.behavior), color = textColor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 15.dp))
        var showDefaultPageOptions by remember { mutableStateOf(false) }
        TitleSummaryActionColumn(R.string.pref_default_page, R.string.pref_default_page_sum) { showDefaultPageOptions = true }
        if (showDefaultPageOptions) {
            var tempSelectedOption by remember { mutableStateOf(appPrefs.defaultPage) }
            var restore by remember { mutableStateOf(appAttribsFlow!!.value.restoreLastScreen) }
            AlertDialog(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.extraLarge), onDismissRequest = { showDefaultPageOptions = false },
                title = { Text(stringResource(R.string.pref_default_page), style = CustomTextStyles.titleCustom) },
                text = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = restore, onCheckedChange = { restore = it })
                            Text(stringResource(R.string.restore_on_start), modifier = Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                        DefaultPages.entries.forEach { option ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { tempSelectedOption = option.name }) {
                                Checkbox(checked = tempSelectedOption == option.name, onCheckedChange = { tempSelectedOption = option.name })
                                Text(stringResource(option.res), modifier = Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        appIOScope.launch {
                            upsert(appPrefs) { it.defaultPage = tempSelectedOption }
                            upsert(appAttribsFlow!!.value) { it.restoreLastScreen = restore }
                        }
                        showDefaultPageOptions = false
                    }) { Text(text = stringResource(R.string.OK)) }
                },
                dismissButton = { TextButton(onClick = { showDefaultPageOptions = false }) { Text(stringResource(R.string.cancel_label)) } }
            )
        }
        TitleSummarySwitchRow(R.string.pref_back_button_opens_drawer, R.string.pref_back_button_opens_drawer_summary, appPrefs.backButtonOpensDrawer) { appIOScope.launch { upsert(appPrefs) { p-> p.backButtonOpensDrawer = it } } }

        Text(stringResource(R.string.pref_show_log_level), color = textColor, style = CustomTextStyles.titleCustom, fontWeight = FontWeight.Bold,  modifier = Modifier.padding(start = 16.dp, top = 10.dp))
        SingleChoiceSegmentedButtonRow {
            var selected by remember { mutableIntStateOf(appPrefs.showLogLevel) }
            LogLevel.entries.forEachIndexed { index, level ->
                SegmentedButton(shape = SegmentedButtonDefaults.itemShape(index = index, count = LogLevel.entries.size),  selected = level.code == selected,
                    onClick = {
                        selected = level.code
                        appIOScope.launch { upsert(appPrefs) { p-> p.showLogLevel = level.code } }
                    }
                ) { Text(level.name, maxLines = 1) }
            }
        }
        Text(stringResource(R.string.pref_show_log_level_sum), color = textColor, style = MaterialTheme.typography.labelSmall,  modifier = Modifier.fillMaxWidth().padding(start = 16.dp))
        // TODO: this is not used now
        TitleSummarySwitchRow(R.string.pref_dont_ask_restricted, R.string.pref_dont_ask_restricted_sum, appPrefs.dont_ask_again_unrestricted_background) { appIOScope.launch { upsert(appPrefs) { p-> p.dont_ask_again_unrestricted_background = it } } }
    }
}
