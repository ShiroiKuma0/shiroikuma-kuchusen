package ac.mdiq.podcini.utils

import ac.mdiq.podcini.shared.PodciniHttpClient.mediaKtor
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.http.HttpHeaders
import io.ktor.http.userAgent
import okhttp3.Credentials
import java.net.URI
import java.net.URLDecoder

/*
 * Addresses of podcasts that belong to one listener: finding one in what was typed or pasted, telling whether it holds a
 * personal key, and the login some of them ask for.
 */

private val WITH_SCHEME = Regex("""(?:https?|feed|itpc|pcast|podcast)://\S+""", RegexOption.IGNORE_CASE)
private val WITHOUT_SCHEME = Regex("""(?:[^\s/@]+@)?[\w-]+(?:\.[\w-]+)+(?::\d+)?/\S+""")

/** The address in what was typed or pasted, ready to be opened, or null when it is words to search for. */
fun feedAddress(text: String): String? {
    val found = WITH_SCHEME.find(text)?.value
    if (found != null) {
        val scheme = found.substringBefore("://").lowercase()
        val rest = found.substringAfter("://").trimEnd('"', '\'', '>', '”', '’')
        if (rest.isEmpty()) return null
        return (if (scheme == "http" || scheme == "https") scheme else "https") + "://" + rest
    }
    val bare = text.trim()
    return if (WITHOUT_SCHEME.matches(bare)) "https://$bare" else null
}

private val KEY_NAMES = setOf("auth", "token", "key", "apikey", "api_key", "access_token", "secret", "sig", "signature", "pass", "password", "user", "uid", "uuid", "hash")
private val UUID = Regex("""[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}""")
private val LONG_WORD = Regex("""[A-Za-z0-9_]{16,}""")

private fun looksLikeKey(part: String): Boolean =
    UUID.containsMatchIn(part) || LONG_WORD.findAll(part).any { w -> w.value.any(Char::isLetter) && w.value.count(Char::isDigit) >= 2 }

/**
 * Whether [url] seems to be meant for one listener only. It is a guess from how such addresses look — a login in it, a
 * long random word, a parameter named like a key — and it rather warns once too often than once too seldom.
 */
fun mayHoldKey(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val rest = url.substringAfter("://")
    val host = rest.substringBefore('/').substringBefore('?')
    if ('@' in host) return true
    val path = rest.removePrefix(host).substringBefore('?').substringBefore('#')
    if (path.split('/').any(::looksLikeKey)) return true
    return hasNamedKey(url) || parameters(rest).any { looksLikeKey(it.second) }
}

private fun parameters(rest: String) = rest.substringAfter('?', "").substringBefore('#').split('&').map { it.substringBefore('=').lowercase() to it.substringAfter('=', "") }

/** The narrower question, for the address of an audio file: public ones often have long random names, but no “token=…”. */
fun hasNamedKey(url: String?): Boolean {
    val rest = url?.substringAfter("://") ?: return false
    return '@' in rest.substringBefore('/').substringBefore('?') || parameters(rest).any { it.second.length >= 6 && it.first in KEY_NAMES }
}

/** An address without the login that stood in it, and that login. */
class AddressAndLogin(val url: String, val username: String?, val password: String?)

private val LOGIN_IN_ADDRESS = Regex("""^(https?://)([^/@:?#]+)(?::([^/@?#]*))?@(.+)$""", RegexOption.IGNORE_CASE)

fun splitLogin(url: String): AddressAndLogin {
    val m = LOGIN_IN_ADDRESS.find(url) ?: return AddressAndLogin(url, null, null)
    fun plain(s: String) = runCatching { URLDecoder.decode(s.replace("+", "%2B"), "UTF-8") }.getOrDefault(s)
    val [scheme, user, pass, rest] = m.destructured
    return AddressAndLogin(scheme + rest, plain(user), plain(pass))
}

/** What the “Authorization” header says for a login, or null when there is none. */
fun loginHeader(username: String?, password: String?): String? =
    if (username.isNullOrEmpty()) null else Credentials.basic(username, password.orEmpty(), Charsets.UTF_8)

/** The part of a host that belongs to one owner: “example.com” of “media.example.com”, “example.co.uk” of “a.example.co.uk”. */
private fun owner(url: String?): String? {
    val host = runCatching { URI(url).host }.getOrNull()?.lowercase() ?: return null
    val parts = host.split('.')
    if (parts.size <= 2 || parts.all { p -> p.all(Char::isDigit) }) return host
    return parts.takeLast(if (parts.last().length == 2 && parts[parts.size - 2].length <= 3) 3 else 2).joinToString(".")
}

/** Whether [url] belongs to the owner of [feedUrl]; a podcast's login is never shown to anyone else. */
fun sameOwner(url: String?, feedUrl: String?): Boolean = owner(url).let { it != null && it == owner(feedUrl) }

/** Where [url] leads after its redirects when it is asked for with a login. Reads one byte. */
suspend fun finalAddress(url: String, authorization: String): String = mediaKtor.prepareGet(url) {
    expectSuccess = false
    userAgent(PODCINI_USER_AGENT)
    header(HttpHeaders.Authorization, authorization)
    header(HttpHeaders.Range, "bytes=0-0")
}.execute { it.call.request.url.toString() }
