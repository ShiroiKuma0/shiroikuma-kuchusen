package ac.mdiq.podcini

import ac.mdiq.podcini.ui.sk.SkLanguage
import ac.mdiq.podcini.ui.sk.SkUi
import ac.mdiq.podcini.activity.MainActivity
import ac.mdiq.podcini.config.AppConfig
import ac.mdiq.podcini.sourcing.sourceClients
import ac.mdiq.podcini.storage.database.realm
import ac.mdiq.podcini.utils.CrashReportWriter
import ac.mdiq.podcini.utils.startTiming
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.StrictMode
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking

class PodciniApp : Application() {
    // The app's own language (白い熊 空中線 UI → App language) holds for everything drawn or said outside an activity too.
    override fun attachBaseContext(base: Context) = super.attachBaseContext(SkLanguage.wrap(base))

    override fun onCreate() {
        super.onCreate()
        podciniApp = this
        SkUi.init(this)
        SkLanguage.reassert(this)
        startTiming()
        Log.d("PodciniApp", "PodciniApp onCreate")

        Thread.setDefaultUncaughtExceptionHandler(CrashReportWriter())

        if (BuildConfig.DEBUG) {
            val builder: StrictMode.VmPolicy.Builder = StrictMode.VmPolicy.Builder().detectAll().penaltyLog().penaltyDropBox()
            StrictMode.setVmPolicy(builder.build())
        }
    }

    override fun onTerminate() {
        AppConfig.destroy()
        runBlocking(Dispatchers.IO) { sourceClients.forEach { it.disconnect() } }
        super.onTerminate()
    }

    companion object {
        private lateinit var podciniApp: PodciniApp

        val appIOScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        val appMainScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

        fun getApp(): PodciniApp = podciniApp

        fun getAppContext(): Context = podciniApp.applicationContext

        fun forceRestart() {
            val intent = Intent(podciniApp, MainActivity::class.java)
            val mainIntent = Intent.makeRestartActivityTask(intent.component)
            AppConfig.destroy()
            runBlocking(Dispatchers.IO) { sourceClients.forEach { it.disconnect() } }
            realm.close()
            podciniApp.startActivity(mainIntent)
            Runtime.getRuntime().exit(0)
        }
    }
}
