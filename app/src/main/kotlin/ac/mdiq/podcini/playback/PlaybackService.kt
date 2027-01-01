package ac.mdiq.podcini.playback

import ac.mdiq.podcini.PodciniApp
import ac.mdiq.podcini.R
import ac.mdiq.podcini.config.AppConfig
import ac.mdiq.podcini.config.AppConfig.startLiveMonitor
import ac.mdiq.podcini.sourcing.AppGatewayRegistry
import ac.mdiq.podcini.storage.database.appPrefsFlow
import ac.mdiq.podcini.storage.database.episodeById
import ac.mdiq.podcini.storage.database.fastForwardSecs
import ac.mdiq.podcini.storage.database.rewindSecs
import ac.mdiq.podcini.storage.model.Episode
import ac.mdiq.podcini.utils.EventFlow
import ac.mdiq.podcini.utils.FlowEvent
import ac.mdiq.podcini.utils.Logd
import ac.mdiq.podcini.utils.Loge
import ac.mdiq.podcini.utils.LogsFor
import ac.mdiq.podcini.utils.Logt
import ac.mdiq.podcini.utils.logProcess
import ac.mdiq.podcini.utils.timeIt
import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.ViewConfiguration
import androidx.annotation.RequiresPermission
import androidx.car.app.connection.CarConnection
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Observer
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaBrowser
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

class PlaybackService : MediaLibraryService() {
    private var mediaLibrarySession: MediaLibrarySession? = null
    /** Made anew each time, so that the names follow the app's language. */
    private val notificationCustomButtons: List<CommandButton> get() = NotificationCustomButton.entries.map { command -> command.commandButton }

    /** One for each list a browser looks at: tells it when the list changes. */
    private val listWatchers = mutableMapOf<String, Job>()

    private var clickCount = 0
    private val clickHandler = Handler(Looper.getMainLooper())

    private var transientPause = false

    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }

    private lateinit var carConnection: CarConnection
    private val carConnectionObserver = Observer<Int> { connectionType ->
        val isConnected = when (connectionType) {
            CarConnection.CONNECTION_TYPE_PROJECTION -> true
            CarConnection.CONNECTION_TYPE_NATIVE -> true
            else -> false
        }
        isAutoController = isConnected
        Logd(TAG) { "carConnectionObserver Car Connection state updated: $isConnected (Type: $connectionType)" } //        if (isConnected) mediaLibrarySession?.player?.playWhenReady = false
        (theatres[0].mPlayerFlow.value as? Media3Player)?.configurePlayerForCar(isCarConnected = isConnected)
    }

    private val headsetDisconnected: BroadcastReceiver = object : BroadcastReceiver() {
        private val TAG = "headsetDisconnected"
        private val UNPLUGGED = 0
        private val PLUGGED = 1

        @RequiresPermission(Manifest.permission.VIBRATE)
        override fun onReceive(context: Context, intent: Intent) {
            // Don't pause playback after we just started, just because the receiver
            // delivers the current headset state (instead of a change)
            if (isInitialStickyBroadcast) return
            Logd(TAG) { "headsetDisconnected onReceive called with action: ${intent.action}" }
            if (intent.action == Intent.ACTION_HEADSET_PLUG) {
                val state = intent.getIntExtra("state", -1)
                Logd(TAG) { "Headset plug event. State is $state" }
                when (state) {
                    -1 -> Loge(TAG, "Received invalid ACTION_HEADSET_PLUG intent")
                    UNPLUGGED -> {}
                    PLUGGED -> unpauseIfPauseOnDisconnect(false)
                }
            }
        }
    }

    private val bluetoothStateUpdated: BroadcastReceiver = object : BroadcastReceiver() {
        @RequiresPermission(Manifest.permission.VIBRATE)
        override fun onReceive(context: Context, intent: Intent) {
            Logd(TAG) { "bluetoothStateUpdated onReceive called with action: ${intent.action}" }
            if (intent.action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) {
                val state = intent.getIntExtra(BluetoothA2dp.EXTRA_STATE, -1)
                if (state == BluetoothA2dp.STATE_CONNECTED) {
                    Logd(TAG) { "Received bluetooth connection intent" }
                    unpauseIfPauseOnDisconnect(true)
                }
            }
        }
    }

    private val audioBecomingNoisy: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (theatres[0].mPlayerFlow.value == null) return
            // sound is about to change, eg. bluetooth -> speaker
            Logd(TAG) { "audioBecomingNoisy onReceive called with action: ${intent.action}" }
            Logd(TAG) { "Pausing playback because audio is becoming noisy" }
            transientPause = theatres[0].mPlayerFlow.value!!.isPlaying
            if (appPrefsFlow!!.value.pauseOnHeadsetDisconnect && !isCasting) theatres[0].mPlayerFlow.value?.pause(false)
        }
    }

//    private fun isOutputHeadset(device: AudioDeviceInfo): Boolean {
//        Logd(TAG) { "isOutputHeadset: ${device.type}"}
//        if (!device.isSink) return false
//        return when (device.type) {
//            AudioDeviceInfo.TYPE_WIRED_HEADSET,
//            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
//            AudioDeviceInfo.TYPE_USB_HEADSET,
//            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> true
//            AudioDeviceInfo.TYPE_BLE_HEADSET,
//            AudioDeviceInfo.TYPE_BLE_SPEAKER -> true
//            else -> false
//        }
//    }
//
//    private val audioDeviceCallback = object : AudioDeviceCallback() {
//        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
//            Logd(TAG) { "audioDeviceCallback" }
//            val isHeadsetConnected = addedDevices.any { device -> isOutputHeadset(device) }
//            if (isHeadsetConnected) {
//                Logd(TAG) { "audioDeviceCallback Audio device connected" }
//                unpauseIfPauseOnDisconnect(true)
//            }
//        }
//        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {}
//    }

    inner class MediaLibrarySessionCK : MediaLibrarySession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            Logd(TAG) { "in MyMediaSessionCallback onConnect" }
            when {
                session.isMediaNotificationController(controller) -> {
                    Logd(TAG) { "MyMediaSessionCallback onConnect isMediaNotificationController" }
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                    notificationCustomButtons.forEach { commandButton ->
                        Logd(TAG) { "MyMediaSessionCallback onConnect commandButton ${commandButton.displayName}" }
                        commandButton.sessionCommand?.let(sessionCommands::add)
                    }
                    return MediaSession.ConnectionResult.accept(sessionCommands.build(), playerCommands.build())
                }
                session.isAutoCompanionController(controller) -> {
                    Logd(TAG) { "MyMediaSessionCallback onConnect isAutoCompanionController" }
                    val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                    val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                    notificationCustomButtons.forEach { commandButton ->
                        Logd(TAG) { "MyMediaSessionCallback onConnect commandButton ${commandButton.displayName}" }
                        commandButton.sessionCommand?.let(sessionCommands::add)
                    }
                    return MediaSession.ConnectionResult.accept(sessionCommands.build(), playerCommands.build())
                }
                else -> {
                    Logd(TAG) { "MyMediaSessionCallback onConnect other controller: $controller" }
                    // The library's own choice of commands stands: an untrusted app may look and not touch. Our buttons go to the trusted.
                    val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
                    if (controller.isTrusted) {
                        val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                        notificationCustomButtons.forEach { commandButton -> commandButton.sessionCommand?.let(sessionCommands::add) }
                        result.setAvailableSessionCommands(sessionCommands.build())
                    }
                    return result.build()
                }
            }
        }
        override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
            super.onPostConnect(session, controller)
            Logd(TAG) { "MyMediaSessionCallback onPostConnect" }
            if (notificationCustomButtons.isNotEmpty()) {
                mediaLibrarySession?.setCustomLayout(notificationCustomButtons)
//                mediaSession?.setCustomLayout(customMediaNotificationProvider.notificationMediaButtons)
            }
        }
        override fun onCustomCommand(session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
            val player = theatres[0].mPlayerFlow.value
            Logd(TAG) { "MyMediaSessionCallback onCustomCommand ${customCommand.customAction}" }
            when (customCommand.customAction) {
                NotificationCustomButton.REWIND.customAction -> player?.seekDelta(-rewindSecs * 1000)
                NotificationCustomButton.FORWARD.customAction -> player?.seekDelta(fastForwardSecs * 1000)
                NotificationCustomButton.SKIP.customAction -> player?.skip()
                NotificationCustomButton.RESTART.customAction -> player?.seekTo(0)
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
        override fun onPlaybackResumption(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, isForPlayback: Boolean): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            Logd(TAG) { "MyMediaSessionCallback onPlaybackResumption isForPlayback: $isForPlayback" }
            mediaSession.player.playWhenReady = false
            val player = theatres[0].mPlayerFlow.value as? Media3Player
            val lastItem = player?.mediaItem
            if (lastItem != null) {
                val lastPositionMs = player.getPosition().toLong()
                val result = MediaSession.MediaItemsWithStartPosition(listOf(lastItem), 0, lastPositionMs)
                return Futures.immediateFuture(result)
            }
            return super.onPlaybackResumption(mediaSession, controller, isForPlayback)
        }
        override fun onDisconnected(session: MediaSession, controller: MediaSession.ControllerInfo) {
            Logd(TAG) { "in MyMediaSessionCallback onDisconnected" }
            when {
                session.isMediaNotificationController(controller) -> {
                    Logd(TAG) { "MyMediaSessionCallback onDisconnected isMediaNotificationController" }
                }
                session.isAutoCompanionController(controller) -> {
                    Logd(TAG) { "MyMediaSessionCallback onDisconnected isAutoCompanionController" }
                }
            }
        }
        override fun onMediaButtonEvent(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, intent: Intent): Boolean {
            // appears only needed for older devices or physical buttons
            val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) intent.extras!!.getParcelable(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            else {
                @Suppress("DEPRECATION")
                intent.extras!!.getParcelable(Intent.EXTRA_KEY_EVENT) as? KeyEvent
            }
            Logd(TAG) { "onMediaButtonEvent ${keyEvent?.keyCode}" }
            if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN && keyEvent.repeatCount == 0) {
                val keyCode = keyEvent.keyCode
                if (keyCode == KeyEvent.KEYCODE_HEADSETHOOK || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                    clickCount++
                    clickHandler.removeCallbacksAndMessages(null)
                    clickHandler.postDelayed({
                        when (clickCount) {
                            1 -> handleKeycode(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, false)
                            2 -> theatres[0].mPlayerFlow.value?.seekDelta(fastForwardSecs * 1000)
                            3 -> theatres[0].mPlayerFlow.value?.seekDelta(-rewindSecs * 1000)
                        }
                        clickCount = 0
                    }, ViewConfiguration.getDoubleTapTimeout().toLong())
                    return true
                } else return handleKeycode(keyCode, false)
            }
            return false
        }
//        override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> {
//            Logd(TAG) { "MyMediaSessionCallback onGetItem called mediaId:$mediaId" }
//            return super.onGetItem(session, browser, mediaId)
//        }
        override fun onGetLibraryRoot(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> {
            Logd(TAG) { "MyMediaSessionCallback onGetLibraryRoot called" }
            return Futures.immediateFuture(LibraryResult.ofItem(CarLibrary.root(), params))
        }
        override fun onGetChildren(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            Logd(TAG) { "MyMediaSessionCallback onGetChildren called" }
            return answer("children") {
                val items = CarLibrary.children(parentId)
                if (items == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE) else LibraryResult.ofItemList(CarLibrary.page(items, page, pageSize), params)
            }
        }
        override fun onSearch(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> {
            serviceMainScope.launch {
                val found = try { withContext(Dispatchers.IO) { CarLibrary.search(query).size } } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    Loge(TAG, e, "Search from a media browser failed")
                    0
                }
                mediaLibrarySession?.notifySearchResultChanged(browser, query, found, params)
            }
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }
        override fun onGetSearchResult(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
            answer("search") { LibraryResult.ofItemList(CarLibrary.page(CarLibrary.search(query), page, pageSize), params) }

        /** Reads the database away from the main thread. */
        private fun <T : Any> answer(name: String, read: () -> T): ListenableFuture<T> = CallbackToFutureAdapter.getFuture { completer ->
            serviceIOScope.launch { try { completer.set(read()) } catch (e: Exception) { completer.setException(e) } }
            "media_library_$name"
        }

        /** The chosen episode begins where it was left, for every controller and not only where Android Auto's own signal is there. */
        override fun onSetMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val episode = mediaItems.firstOrNull()?.mediaId?.toLongOrNull()?.let { episodeById(it) }
            if (episode == null || startPositionMs != C.TIME_UNSET) return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
            val player = theatres[0].mPlayerFlow.value
            val loaded = if (player?.curMediaFlow?.value?.id == episode.id) player.getPosition() else Episode.INVALID_TIME
            val from = if (loaded > 0) loaded else player?.positionWithRewind(episode.position, episode.lastPlayedTime) ?: episode.position
            return Futures.transform(onAddMediaItems(mediaSession, controller, mediaItems), { MediaSession.MediaItemsWithStartPosition(it!!, 0, from.toLong()) }, MoreExecutors.directExecutor())
        }
        override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<List<MediaItem>> {
            val item = mediaItems.firstOrNull() ?: return Futures.immediateFuture(mutableListOf())
            val id = item.mediaId.toLongOrNull() ?: return Futures.immediateFuture(mutableListOf())
            val episode = episodeById(id) ?: return Futures.immediateFuture(mutableListOf())
            Logd(TAG) { "MyMediaSessionCallback onAddMediaItems: episode: ${episode.title}" }
            var updatedItems = mediaItems.toList()
            var playerId: Int? = null
            val sameMedia = isCurMedia(episode)
            if (sameMedia) playerId = (0..1).firstOrNull { i -> episode.id == theatres.getOrNull(i)?.mPlayerFlow?.value?.curMediaFlow?.value?.id }
            if (playerId == null) playerId = 0
            val player = theatres[playerId].mPlayerFlow.value as? Media3Player ?: return Futures.immediateFuture(updatedItems)
//            player?.mediaItem = placeholderItems[0]
            if (!sameMedia || player.mediaItem == null) {
                Logd(TAG) { "MyMediaSessionCallback onAddMediaItems preparing mediaItem" }
                val ready = CompletableDeferred<MediaItem>()
                player.deferredMediaItem = ready
                PlaybackStarter(episode).shouldStreamThisTime(null).setAudioOnly().start(playerId)
                return CallbackToFutureAdapter.getFuture { completer ->
                    serviceIOScope.launch {
                        try {
                            val resolvedItem = withTimeout(60.seconds) { ready.await() }
                            updatedItems = mediaItems.mapIndexed { index, item -> if (index == 0) resolvedItem else item }
                            completer.set(updatedItems)
                        } catch (e: Exception) {
                            completer.setException(e)
                        }
                    }
                    "auto_add_media_items_deferred"
                }
            }
            // The episode is loaded already. What came from the browser has no address; the player's own item has.
            updatedItems = mediaItems.mapIndexed { index, item -> if (index == 0) player.mediaItem ?: item else item }
            return Futures.immediateFuture(updatedItems)
        }
        override fun onSubscribe(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> {
            watchList(parentId)
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }
    }

    /** Tells the browsers that look at [parentId] when it changes, until none looks any more. */
    private fun watchList(parentId: String) {
        if (listWatchers[parentId]?.isActive == true) return
        val changes = CarLibrary.changes(parentId) ?: return
        listWatchers[parentId] = serviceMainScope.launch {
            changes.flowOn(Dispatchers.IO).catch { Loge(TAG, it, "Watching a list of the media library failed") }.takeWhile { size ->
                val session = mediaLibrarySession
                if (session == null || session.getSubscribedControllers(parentId).isEmpty()) false
                else {
                    session.notifyChildrenChanged(parentId, size, null)
                    true
                }
            }.collect()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        AppConfig.initialize()
        AppGatewayRegistry.ensureSourceClients()
        startLiveMonitor()
        logProcess(TAG, "onCreate")

        Logd(TAG) { "onCreate Service created." }
        timeIt("$TAG onCreate Service")
        Media3Player.createDataSourceEngine()

        carConnection = CarConnection(this)
        carConnection.type.observeForever(carConnectionObserver)

        isRunning = true
        playbackService = this

        registerReceiver(headsetDisconnected, IntentFilter(Intent.ACTION_HEADSET_PLUG))
        registerReceiver(bluetoothStateUpdated, IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED))
        registerReceiver(audioBecomingNoisy, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
//        audioManager.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper()))
        procFlowEvents()
        SleepManager.sleepManager = SleepManager()

        if (mediaLibrarySession == null) createMediaSessionAndPlayers()
        timeIt("$TAG onCreate Service end")
    }

    private fun createMediaSessionAndPlayers() {
        Logd(TAG) { "recreateMediaSession" }
        setMediaNotificationProvider(CustomMediaNotificationProvider())

        recreateMediaPlayers()
        startTheatres()

        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        mediaLibrarySession = MediaLibrarySession.Builder(applicationContext, theatres[0].mPlayerFlow.value!!.castPlayer!!, MediaLibrarySessionCK())
            .setId(packageName)
            .setSessionActivity(pendingIntent)
            .setCustomLayout(notificationCustomButtons)
            .build()
    }

    fun shutdownPlayer(id: Int) {
        try {
            theatres[id].mPlayerFlow.value?.let {
                val wasPlaying = it.isPlaying
                if (wasPlaying) it.pause(reprepare = false)
                it.shutdown()
            }
        } catch (e: Exception) {
            Loge(TAG, e, "Error shutting down player $id")
        }
    }

    private fun recreateMediaPlayers() {
        for (id in 0..<activeTheatresCount.value) {
            Logd(TAG) { "recreateMediaPlayer creating player $id of ${activeTheatresCount.value}" }
            shutdownPlayer(id)
            theatres[id].mPlayerFlow.update { Media3Player(id, if (activeTheatresCount.value > 1) if (id == 0) -1 else 1 else 0) }
        }
    }

//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        val player = theatres[0].mPlayerFlow.value
//        when (intent?.action) {
//            "PLAY" -> player?.play()
//            "PAUSE" -> player?.pause(false)
//            "TOGGLE" -> if (player?.isPlaying == true) player.pause(false) else player?.play()
//        }
//
////        androidx.media3.session.MediaButtonReceiver.handleIntent(mediaSession, intent)
//        return super.onStartCommand(intent, flags, startId)
//    }

    fun switchPlayersMode() {
        recreateMediaPlayers()
        startTheatres()
        mediaLibrarySession?.player = theatres[0].mPlayerFlow.value!!.castPlayer!!
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Logd(TAG) { "onTaskRemoved" }
        val player = mediaLibrarySession?.player ?: return
        // Stop the service if not playing, continue playing in the background otherwise.
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) stopSelf()
    }

    override fun onDestroy() {
        Logd(TAG) { "Service is about to be destroyed" }
        theatres[0].mPlayerFlow.value?.onDestroy()
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        theatres[1].mPlayerFlow.value?.onDestroy()

        cancelFlowEvents()
        listWatchers.values.forEach { it.cancel() }
        listWatchers.clear()
        unregisterReceiver(headsetDisconnected)
//        unregisterReceiver(shutdownReceiver)
        unregisterReceiver(bluetoothStateUpdated)
//        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        unregisterReceiver(audioBecomingNoisy)
        SleepManager.sleepManager?.disable()

        cleanupTheatres()
        playbackService = null
        isRunning = false

        if (::carConnection.isInitialized) carConnection.type.removeObserver(carConnectionObserver)
        super.onDestroy()
    }

    fun isServiceReady(): Boolean = mediaLibrarySession?.player?.playbackState != Player.STATE_IDLE && mediaLibrarySession?.player?.playbackState != Player.STATE_ENDED

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    private fun handleKeycode(keycode: Int, notificationButton: Boolean): Boolean {
        val player = theatres[0].mPlayerFlow.value ?: return false
        Logt(TAG, "Handling keycode: $keycode")
        // TODO: check out this
        fun startPlayingFromPreferences() {
            if (mediaLibrarySession == null) createMediaSessionAndPlayers()
            try {
                startTheatres()
                player.startPlaying()
            } catch (e: Throwable) {
                LogsFor(TAG, player.curMediaFlow.value?.id, e, "EpisodeMedia was not loaded from preferences.")
            }
        }
        when (keycode) {
            KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                when {
                    player.isPlaying -> player.pause(false)
                    player.isPaused || player.isPrepared -> player.play()
                    player.isInitialized -> {
                        player.isStartWhenPrepared = true
                        player.prepareInitialized()
                    }
                    player.curMediaFlow.value == null -> startPlayingFromPreferences()
                    else -> return false
                }
                SleepManager.sleepManager?.restart()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                when {
                    player.isPlaying || player.isPrepared -> player.play()
                    player.isInitialized -> {
                        player.isStartWhenPrepared = true
                        player.prepareInitialized()
                    }
                    player.curMediaFlow.value == null -> startPlayingFromPreferences()
                    else -> return false
                }
                SleepManager.sleepManager?.restart()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (player.isPlaying) {
                    player.pause(false)
                    return true
                }
            }
            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                when {
                    // Handle remapped button as notification button which is not remapped again.
                    !notificationButton -> return handleKeycode(appPrefsFlow!!.value.hardwareForwardButton.toInt(), true)
                    player.isPlaying || player.isPaused -> {
                        player.skip()
                        return true
                    }
                }
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                if (player.isPlaying || player.isPaused) {
                    player.seekDelta(fastForwardSecs * 1000)
                    return true
                }
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                when {
                    // Handle remapped button as notification button which is not remapped again.
                    !notificationButton -> return handleKeycode(appPrefsFlow!!.value.hardwarePreviousButton.toInt(), true)
                    player.isPlaying || player.isPaused -> {
                        player.seekTo(0)
                        return true
                    }
                }
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                if (player.isPlaying || player.isPaused) {
                    player.seekDelta(-rewindSecs * 1000)
                    return true
                }
            }
            KeyEvent.KEYCODE_MEDIA_STOP -> {
                if (player.isPlaying) player.pause(reprepare = true)
                return true
            }
            else -> {
                Logd(TAG) { "Unhandled key code: $keycode" }
                // only notify the user about an unknown key event if it is actually doing something
                if (player.curMediaFlow.value != null && player.isPlaying) Loge(TAG, resources.getString(R.string.unknown_media_key, keycode))
            }
        }
        return false
    }

    private var eventSink: Job?     = null
    private fun cancelFlowEvents() {
        eventSink?.cancel()
        eventSink = null
    }
    private fun procFlowEvents() {
        if (eventSink == null) eventSink = serviceMainScope.launch {
            EventFlow.events.collectLatest { event ->
                Logd(TAG) { "Received event: ${event.TAG}" }
                when (event) {
                    is FlowEvent.QueueEvent -> onQueueEvent(event)
//                    is FlowEvent.BufferUpdateEvent -> for (i in 0..1) theatres[i].mPlayerFlow.value?.onBufferUpdate(event)
                    is FlowEvent.SleepTimerUpdatedEvent -> for (i in 0..1) theatres[i].mPlayerFlow.value?.onSleepTimerUpdate(event)
                    is FlowEvent.EpisodeMediaEvent -> for (i in 0..1) theatres[i].mPlayerFlow.value?.onEpisodeMediaEvent(event)   // TODO
                    else -> {}
                }
            }
        }
    }

    private fun onQueueEvent(event: FlowEvent.QueueEvent) {
        if (event.action == FlowEvent.QueueEvent.Action.REMOVED) {
            for (e in event.episodes) {
                for (i in 0..1) {
                    if (e.id == theatres[i].mPlayerFlow.value?.curMediaFlow?.value?.id) {
                        val player = theatres[i].mPlayerFlow.value
                        Logd(TAG) { "onQueueEvent: queue event removed ${e.title}" }
                        player?.endPlayback(hasEnded = false, wasSkipped = true, shouldContinue = player.isPlaying)
                        break
                    }
                }
            }
        } else if (event.action == FlowEvent.QueueEvent.Action.CLEARED) {
            for (i in 0..1) {
                val player = theatres[i].mPlayerFlow.value
                player?.endPlayback(hasEnded = false, wasSkipped = true, shouldContinue = player.isPlaying)
            }
        }
    }

    @RequiresPermission(Manifest.permission.VIBRATE)
    private fun unpauseIfPauseOnDisconnect(bluetooth: Boolean) {
        if (theatres[0].mPlayerFlow.value != null) {
//            val audioManager = PodciniApp.getAppContext().getSystemService(AUDIO_SERVICE) as AudioManager
            if (audioManager.mode != AudioManager.MODE_NORMAL || audioManager.isMusicActive) {
                Logd(TAG) { "unpauseIfPauseOnDisconnect() audio is in use" }
                return
            }
        }
        if (transientPause) {
            transientPause = false
            when {
                !bluetooth && appPrefsFlow!!.value.unpauseOnHeadsetReconnect -> theatres[0].mPlayerFlow.value?.play()
                bluetooth && appPrefsFlow!!.value.unpauseOnBluetoothReconnect -> {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val manager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        manager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        getSystemService(VIBRATOR_SERVICE) as Vibrator
                    }
                    vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
                    theatres[0].mPlayerFlow.value?.play()
                }
            }
        }
    }

    enum class NotificationCustomButton(val customAction: String, private val label: Int, private val icon: Int) {
        SKIP(CUSTOM_COMMAND_SKIP_ACTION_ID, R.string.button_action_skip_episode, R.drawable.ic_notification_skip),
        REWIND(CUSTOM_COMMAND_REWIND_ACTION_ID, R.string.button_action_rewind, R.drawable.ic_notification_fast_rewind),
        FORWARD(CUSTOM_COMMAND_FORWARD_ACTION_ID, R.string.button_action_fast_forward, R.drawable.ic_notification_fast_forward),
        RESTART(CUSTOM_COMMAND_RESTART_ACTION_ID, R.string.button_action_restart_episode, R.drawable.baseline_skip_previous_24);

        val commandButton: CommandButton
            get() = CommandButton.Builder(CommandButton.ICON_UNDEFINED)
                .setDisplayName(PodciniApp.getAppContext().getString(label))
                .setSessionCommand(SessionCommand(customAction, Bundle()))
                .setCustomIconResId(icon)
                .build()
    }

    class CustomMediaNotificationProvider : DefaultMediaNotificationProvider(PodciniApp.getAppContext()) {
        override fun addNotificationActions(mediaSession: MediaSession, mediaButtons: ImmutableList<CommandButton>, builder: NotificationCompat.Builder, actionFactory: MediaNotification.ActionFactory): IntArray {
            val defaultPlayPauseButton = mediaButtons.getOrNull(1)
            val notificationMediaButtons = ImmutableList.builder<CommandButton>().apply {
                add(NotificationCustomButton.RESTART.commandButton)
                add(NotificationCustomButton.REWIND.commandButton)
                defaultPlayPauseButton?.let { add(it) }
                add(NotificationCustomButton.FORWARD.commandButton)
                if (appPrefsFlow!!.value.showSkip) add(NotificationCustomButton.SKIP.commandButton)
            }.build()
            return super.addNotificationActions(mediaSession, notificationMediaButtons, builder, actionFactory)
        }
        override fun getNotificationContentTitle(metadata: MediaMetadata): CharSequence = metadata.title ?: "No title"
        override fun getNotificationContentText(metadata: MediaMetadata): CharSequence = metadata.subtitle ?: "No text"
    }

    companion object {
        private const val TAG = "PlaybackService"

        val serviceMainScope = CoroutineScope(Dispatchers.Main)
        val serviceIOScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        var isAutoController: Boolean = false

        private const val CUSTOM_COMMAND_SKIP_ACTION_ID = "ac.mdiq.podcini.SKIP"
        private const val CUSTOM_COMMAND_REWIND_ACTION_ID = "ac.mdiq.podcini.REWIND"
        private const val CUSTOM_COMMAND_FORWARD_ACTION_ID = "ac.mdiq.podcini.FORWARD"
        private const val CUSTOM_COMMAND_RESTART_ACTION_ID = "ac.mdiq.podcini.RESTART"

//        const val ACTION_SHUTDOWN_PLAYBACK_SERVICE: String = "action.ac.mdiq.podcini.service.actionShutdownPlaybackService"

        var playbackService: PlaybackService? = null
        var mediaBrowser: MediaBrowser? = null

        var isRunning = false

        var isCasting: Boolean = false
            set(value) {
                field = value
                if (value) {
                    val player = theatres[0].mPlayerFlow.value ?: return
                    val media = player.curMediaFlow.value ?: return
                    val isPlaying = player.isPlaying
                    val isVideo = player.playingVideoFlow.value
                    if (isVideo) {
                        forcePlaybackReset = true
                        if (isPlaying) PlaybackStarter(media).shouldStreamThisTime(null).start()
                    }
                }
            }
    }
}