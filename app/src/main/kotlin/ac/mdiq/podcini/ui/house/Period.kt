package ac.mdiq.podcini.ui.house

import ac.mdiq.podcini.R
import ac.mdiq.podcini.ui.sk.FilterChip
import ac.mdiq.podcini.ui.sk.SkRole
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

// A period of time, chosen on the page: all of it, what belongs to now, or the months from one to another.

/** Stand in place of a first moment where the period moves along with the calendar. */
const val THIS_MONTH = -1L
const val THIS_YEAR = -2L

/** The first moment of a period as it was chosen: [from] itself, or the start of the present month or year. */
fun firstMoment(from: Long): Long = when (from) {
    THIS_MONTH -> YearMonth.now().start()
    THIS_YEAR -> YearMonth.now().withMonth(1).start()
    else -> from
}

private fun YearMonth.start() = atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun monthOf(ms: Long): String = YearMonth.from(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())).let { String.format(Locale.ROOT, "%02d/%d", it.monthValue, it.year) }

private val MONTH = Regex("(0?[1-9]|1[0-2])/(\\d{4})")
private fun readMonth(text: String): YearMonth? = MONTH.matchEntire(text.trim())?.let { m -> YearMonth.of(m.groupValues[2].toInt(), m.groupValues[1].toInt()) }

/**
 * The period as a row of chips. [from] is 0 for all time, a time, [THIS_MONTH] or [THIS_YEAR]; [to] is Long.MAX_VALUE while it has
 * no end. With [lit] false none of them is on, as something else than a period was chosen. [oldest]: where asking begins.
 */
@Composable
fun PeriodRow(from: Long, to: Long, modifier: Modifier = Modifier, lit: Boolean = true, oldest: Long = 0L, onChoose: (Long, Long) -> Unit) {
    var ask by remember { mutableStateOf(false) }
    val color = ink(SkRole.EPISODE_DATE_ICON)
    val open = to == Long.MAX_VALUE
    val months = lit && (!open || from > 0L)
    val label = stringResource(R.string.kuchusen_from_to)
    Row(Modifier.fillMaxWidth().then(modifier).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(stringResource(R.string.statistics_filter_all_time), color, on = lit && open && from == 0L, onClick = { onChoose(0L, Long.MAX_VALUE) })
        FilterChip(stringResource(R.string.kuchusen_this_month), color, on = lit && open && from == THIS_MONTH, onClick = { onChoose(THIS_MONTH, Long.MAX_VALUE) })
        FilterChip(stringResource(R.string.kuchusen_this_year), color, on = lit && open && from == THIS_YEAR, onClick = { onChoose(THIS_YEAR, Long.MAX_VALUE) })
        FilterChip(if (months) (if (from > 0L) monthOf(from) else "…") + " – " + (if (open) "…" else monthOf(to)) else "$label…", color, on = months, icon = Icons.Rounded.CalendarMonth, onClick = { ask = true })
    }
    if (ask) {
        val now = System.currentTimeMillis()
        val hint = stringResource(R.string.mm_yyyy)
        val bad = stringResource(R.string.kuchusen_months_bad)
        val first = firstMoment(from).takeIf { it > 0L } ?: oldest.takeIf { it in 1..now } ?: now
        TextsDialog(label, Icons.Rounded.CalendarMonth, listOf(hint, hint), listOf(monthOf(first), monthOf(if (open) now else to)), { ask = false }, note = stringResource(R.string.kuchusen_months_note),
            refuse = { [a, b] -> val x = readMonth(a); val y = readMonth(b); if (x == null || y == null || y < x) bad else null }) { [a, b] -> onChoose(readMonth(a)!!.start(), readMonth(b)!!.plusMonths(1).start() - 1) }
    }
}
