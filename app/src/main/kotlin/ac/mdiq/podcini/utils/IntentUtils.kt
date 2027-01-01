package ac.mdiq.podcini.utils

import ac.mdiq.podcini.PodciniApp.Companion.getAppContext
import ac.mdiq.podcini.R
import ac.mdiq.podcini.storage.utils.toSafeUri
import ac.mdiq.podcini.ui.sk.SkShare
import ac.mdiq.podcini.ui.sk.SkShareTargets
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.getSystemService
import java.io.File


private const val TAG = "IntentUtils"

fun isCallable(intent: Intent?): Boolean {
    if (intent == null) return false
    val list = getAppContext().packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    for (info in list) if (info.activityInfo.exported) return true
    return false
}

fun openInSystemDefault(url: String) {
    Logd(TAG) { "url: $url" }
    val context = getAppContext()
    try {
        val myIntent = Intent(Intent.ACTION_VIEW, url.toSafeUri())
        myIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(myIntent)
    } catch (e: ActivityNotFoundException) { Logs(TAG, e, context.getString(R.string.pref_no_browser_found)) }
}

fun Context.shareText(text: String, titleRes: Int? = null) {
    SkShare.open(this, Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        titleRes?.let { putExtra(Intent.EXTRA_TITLE, getString(it)) }
    })
}

/** Shares the file at [uri]. One that is a path goes out under an address that another app may read. */
fun Context.shareFile(uri: Uri, mimeType: String) {
    SkShare.open(this, Intent(Intent.ACTION_SEND).apply {
        type = mimeType.ifBlank { "*/*" }
        putExtra(Intent.EXTRA_STREAM, if (uri.scheme == "file") SkShareTargets.uriOf(this@shareFile, File(uri.path!!)) else uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    })
}

fun copyToClipboard(label: String, message: String) {
    val context = getAppContext()
    context.getSystemService<ClipboardManager>()?.setPrimaryClip(ClipData.newPlainText(label, message))
    Logt(TAG, context.getString(R.string.copied_to_clipboard))
}
