package ac.mdiq.podcini.ui.utils

import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.storage.model.Feed
import ac.mdiq.podcini.storage.model.PAFeed
import ac.mdiq.podcini.ui.compose.NonlazyGrid
import ac.mdiq.podcini.utils.Logd
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import ac.mdiq.podcini.ui.sk.m3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

enum class SearchBy(val nameRes: Int) {
    TITLE(R.string.title),
    DESCRIPTION(R.string.description_label),
    COMMENT(R.string.comments),
    AUTHOR(R.string.author),
    CHAPTERS(R.string.chapters_label),
    TRANSCRIPTS(R.string.transcript),
    MARKS(R.string.marks)
}

/** What was typed as the words to look for: divided at commas, or at the spaces where there are none. */
fun searchWords(text: String): List<String> = (if (text.contains(",")) text.split(",") else text.split("\\s+".toRegex())).map { it.trim() }.filter { it.isNotEmpty() && it != "-" }

/** [excluded] cannot be searched in at all; [quiet] only where it is asked for. */
class SearchAlgo(val excluded: Set<SearchBy>, quiet: Set<SearchBy> = emptySet()) {
    private val TAG = "SearchAlgo"
    val searchBySet = MutableStateFlow<Set<SearchBy>>(emptySet())

    /** Where it looks while nothing is chosen. */
    val usual = SearchBy.entries.filter { it !in excluded && it !in quiet }.toSet()

    init {
        searchBySet.update { usual }
    }

    fun setSearchByAll() {
        searchBySet.update { usual }
    }

    /** A tap on a place: the first one is searched alone, further ones join it, and without the last it is the usual ones again. */
    fun toggle(by: SearchBy) = searchBySet.update { now ->
        when {
            now == usual -> setOf(by)
            by in now -> (now - by).ifEmpty { usual }
            else -> now + by
        }
    }

    fun isSelected(by: SearchBy) = searchBySet.value.contains(by)

    private fun setSelected(by: SearchBy, selected: Boolean) {
        if (selected) searchBySet.update { it + by } else searchBySet.update { it - by }
    }

    private fun contains(s: String): String {
        // A quotation mark in a word (“don't”) must not end the text of the query.
        val word = s.removePrefix("-").trim().replace("\\", "\\\\").replace("'", "\\'")
        return "contains[c] '$word'"
    }

    fun episodesQueryString(feedID: Long, queryWords: List<String>): String {
        Logd("searchEpisodesQuery") { "searchEpisodes called" }
        val sb = StringBuilder()
        for (i in queryWords.indices) {
            val sb1 = StringBuilder()
            var isStart = true
            val qw = queryWords[i]
            val exl = qw.startsWith('-')
            val command = contains(qw)
            if (isSelected(SearchBy.TITLE)) {
                if (exl) sb1.append("NOT " )
                sb1.append("(title $command)")
                isStart = false
            }
            if (isSelected(SearchBy.DESCRIPTION)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(description $command)")
                if (exl) sb1.append(" AND ") else sb1.append(" OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(transcript $command)")
                isStart = false
            }
            if (isSelected(SearchBy.COMMENT)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(comment $command)")
                isStart = false
            }
            if (isSelected(SearchBy.AUTHOR)) {
                // An episode has no author of its own: those of its podcast.
                val ids = realm.query(Feed::class).query("author $command").find().map { it.id }
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append(if (ids.isEmpty()) "(FALSEPREDICATE)" else "(feedId IN {${ids.joinToString()}})")
                isStart = false
            }
            if (isSelected(SearchBy.CHAPTERS)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(chapters.title $command)")
                isStart = false
            }
            if (isSelected(SearchBy.TRANSCRIPTS)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(captionCues.text $command)")
                isStart = false
            }
            if (isSelected(SearchBy.MARKS)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(marks.note $command)")
            }
            if (sb1.isEmpty()) continue
            sb.append("(")
            sb.append(sb1)
            sb.append(") ")
            if (i != queryWords.size - 1) sb.append("AND ")
        }
        if (sb.isEmpty()) return ""

        var queryString = sb.toString()
        if (feedID != 0L) queryString = "(feedId == $feedID) AND $queryString"
        Logd(TAG) { "searchEpisodes queryString: $queryString" }

        return queryString
    }

    private fun feedQueryString(queryWords: List<String>): String {
        val sb = StringBuilder()
        for (i in queryWords.indices) {
            var isStart = true
            val sb1 = StringBuilder()
            val qw = queryWords[i]
            val exl = qw.startsWith('-')
            val command = contains(qw)
            if (isSelected(SearchBy.TITLE)) {
                if (exl) sb1.append("NOT ")
                sb1.append("(eigenTitle $command)")
                if (exl) sb1.append(" AND ") else sb1.append(" OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(customTitle $command)")
                isStart = false
            }
            if (isSelected(SearchBy.AUTHOR)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(author $command)")
                isStart = false
            }
            if (isSelected(SearchBy.DESCRIPTION)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(description $command)")
                isStart = false
            }
            if (isSelected(SearchBy.COMMENT)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(comment $command)")
            }
            if (sb1.isEmpty()) continue
            sb.append("(")
            sb.append(sb1)
            sb.append(") ")
            if (i != queryWords.size - 1) sb.append("AND ")
        }
        return sb.toString()
    }

    private fun paFeedsQueryString(queryWords: List<String>): String {
        val sb = StringBuilder()
        for (i in queryWords.indices) {
            var isStart = true
            val sb1 = StringBuilder()
            val qw = queryWords[i]
            val exl = qw.startsWith('-')
            val command = contains(qw)
            if (isSelected(SearchBy.TITLE)) {
                if (exl) sb1.append("NOT ")
                sb1.append("(name $command)")
                isStart = false
            }
            if (isSelected(SearchBy.AUTHOR)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(author $command)")
                isStart = false
            }
            if (isSelected(SearchBy.DESCRIPTION)) {
                if (!isStart) sb1.append(if (exl) " AND " else " OR ")
                if (exl) sb1.append("NOT ")
                sb1.append("(description $command)")
            }
            if (sb1.isEmpty()) continue
            sb.append("(")
            sb.append(sb1)
            sb.append(") ")
            if (i != queryWords.size - 1) sb.append("AND ")
        }
        return sb.toString()
    }

    fun searchFeeds(queryWords: List<String>): List<Feed> {
        val queryString = feedQueryString(queryWords)
        if (queryString.isEmpty()) return listOf()
        Logd(TAG) { "searchFeeds queryString: $queryString" }
        return realm.query(Feed::class).query(queryString).find()
    }
    fun searchPAFeeds(queryWords: List<String>): List<PAFeed> {
        val queryString = paFeedsQueryString(queryWords)
        if (queryString.isEmpty()) return listOf()
        Logd(TAG) { "searchFeeds queryString: $queryString" }
        return realm.query(PAFeed::class).query(queryString).find()
    }

    @Composable
    fun SearchByGrid() {
        val entryList = remember(excluded.size) { SearchBy.entries.filter { it !in excluded } }
        NonlazyGrid(columns = 2, itemCount = entryList.size) { index ->
            val c = entryList[index]
            if (c !in excluded) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 10.dp)) {
                var isChecked by remember { mutableStateOf(isSelected(c)) }
                Checkbox(checked = isChecked,
                    onCheckedChange = { newValue ->
                        setSelected(c, newValue)
                        isChecked = newValue
                    }
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(stringResource(c.nameRes))
            }
        }
    }
}
