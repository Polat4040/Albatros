package com.polat.albatros40

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.view.KeyEvent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.polat.albatros40.media.AutomaticRetryPolicy
import com.polat.albatros40.media.M3uStreamHeaders
import java.util.concurrent.ConcurrentHashMap

internal const val ALBATROS_ACTION_SLEEP_TIMER_UPDATED = "com.polat.albatros40.action.SLEEP_TIMER_UPDATED"
internal const val ALBATROS_ACTION_RETRY_RESET = "com.polat.albatros40.action.RETRY_RESET"

/** Shared playback session and browsable catalogue for Android Auto and Android media controllers. */
class AlbatrosPlaybackService : MediaLibraryService() {
    private var player: ExoPlayer? = null
    private var librarySession: MediaLibrarySession? = null
    private var playlistReceiverRegistered = false
    private val serviceHandler = Handler(Looper.getMainLooper())
    private val sleepTimerRunnable = Runnable { runSleepTimerTick() }
    private val automaticRetryPolicy = AutomaticRetryPolicy(longArrayOf(2_000L, 5_000L, 10_000L))
    private var automaticRetryScheduled = false
    private val streamRetryRunnable = Runnable {
        automaticRetryScheduled = false
        retryCurrentStreamIfStillActive()
    }
    private val stablePlaybackRetryReset = Runnable {
        if (player?.isPlaying == true) automaticRetryPolicy.reset()
    }
    private val knownGroupNames = linkedSetOf<String>()
    private val streamHeadersByUrl = ConcurrentHashMap<String, Map<String, String>>()
    private val streamHeadersByHost = ConcurrentHashMap<String, Map<String, String>>()
    private val hostsWithConflictingHeaders = ConcurrentHashMap.newKeySet<String>()
    private var pendingRecentEntry: com.polat.albatros40.media.M3uEntry? = null

    private val playlistUpdatedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != AndroidAutoPlaylistStore.ACTION_PLAYLIST_UPDATED &&
                intent.action != AndroidAutoPlaylistStore.ACTION_FAVORITES_UPDATED &&
                intent.action != AndroidAutoPlaylistStore.ACTION_RECENTS_UPDATED &&
                intent.action != ALBATROS_ACTION_SLEEP_TIMER_UPDATED &&
                intent.action != ALBATROS_ACTION_RETRY_RESET
            ) return
            when (intent.action) {
                ALBATROS_ACTION_SLEEP_TIMER_UPDATED -> refreshSleepTimer()
                ALBATROS_ACTION_RETRY_RESET -> cancelAutomaticRetry(resetAttempts = true)
                else -> {
                    refreshStreamHeaders()
                    refreshBrowserCatalogue()
                }
            }
        }
    }

    private val steeringShortcutPolicy = SteeringWheelShortcutPolicy()
    private val steeringLongPressRunnable = Runnable {
        if (steeringShortcutPolicy.onLongPressTimeout(isSteeringWheelShortcutEnabled())) {
            postSteeringAssistantNotification()
        }
    }

    private fun isSteeringWheelShortcutEnabled(): Boolean =
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, false)

    @Suppress("DEPRECATION")
    private fun handleSteeringMediaButton(intent: Intent): Boolean {
        if (!isSteeringWheelShortcutEnabled()) {
            // Clear a gesture that began before the user disabled the shortcut. Otherwise a
            // later key-down could be mistaken for a repeat and the state would remain stuck.
            serviceHandler.removeCallbacks(steeringLongPressRunnable)
            steeringShortcutPolicy.reset()
            return false
        }
        val event = intent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
        if (event.keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (steeringShortcutPolicy.onKeyDown(event.repeatCount)) {
                    serviceHandler.removeCallbacks(steeringLongPressRunnable)
                    serviceHandler.postDelayed(steeringLongPressRunnable, STEERING_LONG_PRESS_MS)
                }
                return true
            }
            KeyEvent.ACTION_UP -> {
                serviceHandler.removeCallbacks(steeringLongPressRunnable)
                when (steeringShortcutPolicy.onKeyUp()) {
                    SteeringWheelShortcutPolicy.Release.SHORT_PRESS -> {
                        val activePlayer = player ?: return true
                        if (activePlayer.isPlaying || activePlayer.playWhenReady) activePlayer.pause()
                        else activePlayer.play()
                    }
                    SteeringWheelShortcutPolicy.Release.LONG_PRESS,
                    SteeringWheelShortcutPolicy.Release.IGNORE -> Unit
                }
                return true
            }
            else -> return true
        }
    }

    private fun postSteeringAssistantNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        val channelId = STEERING_NOTIFICATION_CHANNEL
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    "Albatros direksiyon tuşu",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Direksiyon tuşuyla sesli komut ekranını güvenli şekilde açma" }
            )
        }
        val openAssistant = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_STEERING_VOICE_ASSISTANT
            putExtra(MainActivity.EXTRA_STEERING_VOICE_ASSISTANT, true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            STEERING_NOTIFICATION_ID,
            openAssistant,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        manager.notify(
            STEERING_NOTIFICATION_ID,
            builder.setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Albatros sesli asistan")
                .setContentText("Park ettiğinden emin ol. Sesli komutu açmak için dokun.")
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH)
                .build()
        )
    }

    private val libraryCallback = object : MediaLibrarySession.Callback {
        @OptIn(UnstableApi::class)
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            return if (handleSteeringMediaButton(intent)) true
            else super<MediaLibrarySession.Callback>.onMediaButtonEvent(session, controllerInfo, intent)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val root = MediaItem.Builder()
                .setMediaId(ROOT_ID)
                .setMediaMetadata(folderMetadata("Albatros40"))
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, params))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val entries = AndroidAutoMediaId.distinctEntries(AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService))
            if (parentId.startsWith(GROUP_PREFIX)) {
                val group = decodeGroupId(parentId)
                if (group == null || !AndroidAutoCatalogue.isKnownGroup(entries, group)) {
                    return Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE))
                }
            }
            val children = when (parentId) {
                ROOT_ID -> {
                    val groups = AndroidAutoCatalogue.groupNames(entries)
                    buildList {
                        add(folderItem(ALL_CHANNELS_ID, "Tüm Kanallar"))
                        add(folderItem(FAVORITES_ID, "Favoriler"))
                        add(folderItem(RECENTS_ID, "Son Çalınanlar"))
                        add(folderItem(RADIO_ID, "Radyo"))
                        groups.forEach { group -> add(folderItem(groupId(group), group)) }
                    }
                }
                ALL_CHANNELS_ID -> entries.map(::channelItem)
                FAVORITES_ID -> AndroidAutoCatalogue.favoriteEntries(entries, favoriteIds()).map(::channelItem)
                RECENTS_ID -> recentEntries(entries).map(::channelItem)
                RADIO_ID -> entries.filter(AndroidAutoCategory::isRadioEntry).map(::channelItem)
                else -> {
                    val group = decodeGroupId(parentId)
                    if (group == null) emptyList() else entries.mapNotNull { entry ->
                        val entryGroup = AndroidAutoCatalogue.groupName(entry)
                        if (entryGroup == group) channelItem(entry) else null
                    }
                }
            }
            val paged = AndroidAutoCatalogue.page(children, page, pageSize)
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(paged), params)
            )
        }

        @OptIn(UnstableApi::class)
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            val entries = AndroidAutoMediaId.distinctEntries(
                AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService)
            )
            val entry = PlaybackResumptionSelection.resolve(
                entries = entries,
                mediaId = preferences.getString(KEY_LAST_CHANNEL_MEDIA_ID, null),
                url = preferences.getString(KEY_LAST_CHANNEL_URL, null),
                title = preferences.getString(KEY_LAST_CHANNEL_NAME, null)
            ) ?: return Futures.immediateFailedFuture(
                IllegalStateException("Devam ettirilecek kayıtlı kanal bulunamadı.")
            )

            // Live streams resume from their default position. The callback is only invoked
            // after a media-button or system resumption request, never just on service creation.
            val restoredItem = channelItem(entry)
            return Futures.immediateFuture(
                MediaSession.MediaItemsWithStartPosition(
                    listOf(restoredItem),
                    0,
                    C.TIME_UNSET
                )
            )
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<Void>> {
            if (query.isNotBlank()) {
                val count = AndroidAutoCatalogue.searchEntries(
                    AndroidAutoMediaId.distinctEntries(
                        AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService)
                    ),
                    query
                ).size
                session.notifySearchResultChanged(browser, query, count, params)
            }
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: MediaLibraryService.LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
            val entries = AndroidAutoMediaId.distinctEntries(
                AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService)
            )
            val results = AndroidAutoCatalogue.searchEntries(entries, query).map(::channelItem)
            val paged = AndroidAutoCatalogue.page(results, page, pageSize)
            return Futures.immediateFuture(
                LibraryResult.ofItemList(ImmutableList.copyOf(paged), params)
            )
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val entries = AndroidAutoMediaId.distinctEntries(AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService))
            val item = when {
                mediaId == ROOT_ID -> folderItem(ROOT_ID, "Albatros40")
                mediaId == ALL_CHANNELS_ID -> folderItem(ALL_CHANNELS_ID, "Tüm Kanallar")
                mediaId == FAVORITES_ID -> folderItem(FAVORITES_ID, "Favoriler")
                mediaId == RECENTS_ID -> folderItem(RECENTS_ID, "Son Çalınanlar")
                mediaId == RADIO_ID -> folderItem(RADIO_ID, "Radyo")
                mediaId.startsWith(GROUP_PREFIX) -> {
                    val group = decodeGroupId(mediaId)
                    if (group == null || !AndroidAutoCatalogue.isKnownGroup(entries, group)) {
                        null
                    } else {
                        folderItem(mediaId, group)
                    }
                }
                mediaId.startsWith(TRACK_PREFIX) -> {
                    entries.firstOrNull { AndroidAutoMediaId.forEntry(it) == mediaId }
                        ?.let(::channelItem)
                }
                else -> null
            } ?: return Futures.immediateFuture(
                LibraryResult.ofError(LibraryResult.RESULT_ERROR_BAD_VALUE)
            )
            return Futures.immediateFuture(LibraryResult.ofItem(item, null))
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        refreshStreamHeaders()
        val upstreamFactory = DefaultDataSource.Factory(this, DefaultHttpDataSource.Factory())
        val resolvingFactory = ResolvingDataSource.Factory(
            upstreamFactory,
            object : ResolvingDataSource.Resolver {
                override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
                    val host = dataSpec.uri.host?.lowercase(java.util.Locale.ROOT)
                    val headers = streamHeadersByUrl[dataSpec.uri.toString()]
                        ?: host?.takeUnless(hostsWithConflictingHeaders::contains)?.let(streamHeadersByHost::get)
                        ?: emptyMap()
                    if (headers.isEmpty()) return dataSpec
                    return dataSpec.buildUpon()
                        .setHttpRequestHeaders(dataSpec.httpRequestHeaders + headers)
                        .build()
                }
            }
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(resolvingFactory)
        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_NETWORK)
        }
        player = exoPlayer
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                scheduleAutomaticRetry()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) cancelAutomaticRetry()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                cancelAutomaticRetry(resetAttempts = true)
                // Never let a previous item's pending history entry leak across a null/invalid transition.
                pendingRecentEntry = null
                val item = mediaItem ?: return
                val url = item.localConfiguration?.uri?.toString()?.takeIf { it.isNotBlank() } ?: return
                val title = item.mediaMetadata.title?.toString()
                val mediaId = item.mediaId.takeIf { it.isNotBlank() }
                getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
                    .putString(KEY_LAST_CHANNEL_URL, url)
                    .putString(KEY_LAST_CHANNEL_NAME, title)
                    .apply {
                        if (mediaId == null) remove(KEY_LAST_CHANNEL_MEDIA_ID)
                        else putString(KEY_LAST_CHANNEL_MEDIA_ID, mediaId)
                    }
                    .apply()

                // Record playback in the service so Android Auto sessions work even when
                // MainActivity is not running or connected to the media session.
                pendingRecentEntry = PlaybackResumptionSelection.resolve(
                    entries = AndroidAutoMediaId.distinctEntries(AndroidAutoPlaylistStore.load(this@AlbatrosPlaybackService)),
                    mediaId = mediaId,
                    url = url,
                    title = title
                )
                recordPendingRecentIfPlaying()
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) cancelAutomaticRetry(resetAttempts = true)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                serviceHandler.removeCallbacks(stablePlaybackRetryReset)
                if (isPlaying) {
                    recordPendingRecentIfPlaying()
                    serviceHandler.postDelayed(stablePlaybackRetryReset, STABLE_PLAYBACK_RETRY_RESET_MS)
                }
            }
        })
        librarySession = MediaLibrarySession.Builder(this, exoPlayer, libraryCallback).build()
        knownGroupNames.addAll(AndroidAutoCatalogue.groupNames(AndroidAutoPlaylistStore.load(this)))
        val filter = IntentFilter(AndroidAutoPlaylistStore.ACTION_PLAYLIST_UPDATED).apply {
            addAction(AndroidAutoPlaylistStore.ACTION_FAVORITES_UPDATED)
            addAction(AndroidAutoPlaylistStore.ACTION_RECENTS_UPDATED)
            addAction(ALBATROS_ACTION_SLEEP_TIMER_UPDATED)
            addAction(ALBATROS_ACTION_RETRY_RESET)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(playlistUpdatedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(playlistUpdatedReceiver, filter)
        }
        playlistReceiverRegistered = true
        refreshSleepTimer()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    override fun onDestroy() {
        cancelAutomaticRetry(resetAttempts = true)
        serviceHandler.removeCallbacks(steeringLongPressRunnable)
        steeringShortcutPolicy.reset()
        pendingRecentEntry = null
        knownGroupNames.clear()
        serviceHandler.removeCallbacks(sleepTimerRunnable)
        serviceHandler.removeCallbacks(stablePlaybackRetryReset)
        if (playlistReceiverRegistered) {
            unregisterReceiver(playlistUpdatedReceiver)
            playlistReceiverRegistered = false
        }
        librarySession?.release()
        librarySession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    /**
     * The sleep timer is service-owned so it remains active when the phone Activity is destroyed
     * while MediaSession playback continues in the foreground service.
     */
    private fun refreshSleepTimer() {
        serviceHandler.removeCallbacks(sleepTimerRunnable)
        val deadline = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getLong(KEY_SLEEP_TIMER_DEADLINE, 0L)
        if (deadline > 0L) serviceHandler.post(sleepTimerRunnable)
    }

    private fun runSleepTimerTick() {
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        val deadline = preferences.getLong(KEY_SLEEP_TIMER_DEADLINE, 0L)
        if (deadline <= 0L) return

        val remainingMs = deadline - System.currentTimeMillis()
        if (remainingMs <= 0L) {
            preferences.edit().remove(KEY_SLEEP_TIMER_DEADLINE).apply()
            serviceHandler.removeCallbacks(sleepTimerRunnable)
            cancelAutomaticRetry(resetAttempts = true)
            player?.stop()
            return
        }

        // Recheck at most once per second; the absolute deadline survives Activity recreation.
        serviceHandler.postDelayed(sleepTimerRunnable, minOf(remainingMs, 1_000L))
    }

    private fun scheduleAutomaticRetry() {
        // A duplicate player error must not consume another retry attempt while one is pending.
        if (automaticRetryScheduled) return
        if (sleepTimerHasExpired()) {
            runSleepTimerTick()
            return
        }
        val activePlayer = player ?: return
        val currentUrl = activePlayer.currentMediaItem?.localConfiguration?.uri?.toString() ?: return
        val delayMs = automaticRetryPolicy.nextDelay(
            currentUrl = currentUrl,
            shouldPlay = activePlayer.playWhenReady,
            sleepTimerExpired = sleepTimerHasExpired()
        ) ?: return
        automaticRetryScheduled = true
        serviceHandler.postDelayed(streamRetryRunnable, delayMs)
    }

    private fun retryCurrentStreamIfStillActive() {
        if (sleepTimerHasExpired()) {
            runSleepTimerTick()
            return
        }
        val activePlayer = player ?: return
        val currentUrl = activePlayer.currentMediaItem?.localConfiguration?.uri?.toString()
        if (currentUrl != automaticRetryPolicy.targetUrl || !activePlayer.playWhenReady) return
        try {
            activePlayer.seekToDefaultPosition()
            activePlayer.prepare()
            activePlayer.play()
        } catch (_: RuntimeException) {
            // A synchronous player failure must consume the remaining bounded retry budget too.
            // Do not swallow fatal Errors such as OutOfMemoryError or ThreadDeath.
            scheduleAutomaticRetry()
        }
    }

    private fun sleepTimerHasExpired(): Boolean {
        val deadline = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getLong(KEY_SLEEP_TIMER_DEADLINE, 0L)
        return deadline > 0L && deadline <= System.currentTimeMillis()
    }

    private fun cancelAutomaticRetry(resetAttempts: Boolean = false) {
        serviceHandler.removeCallbacks(streamRetryRunnable)
        automaticRetryScheduled = false
        automaticRetryPolicy.clearPending(resetAttempts)
    }

    /** Refresh per-channel HTTP headers after a playlist import/update. */
    private fun refreshStreamHeaders() {
        val entries = AndroidAutoPlaylistStore.load(this)
        streamHeadersByUrl.clear()
        streamHeadersByHost.clear()
        hostsWithConflictingHeaders.clear()
        entries.forEach { entry ->
            val host = Uri.parse(entry.url).host?.lowercase(java.util.Locale.ROOT) ?: return@forEach
            val headers = M3uStreamHeaders.fromAttributes(entry.attributes)
            if (headers.isEmpty()) {
                // Do not leak one channel's cookies or identity headers to another channel on the same host.
                streamHeadersByHost.remove(host)
                hostsWithConflictingHeaders.add(host)
                return@forEach
            }
            streamHeadersByUrl[entry.url] = headers
            val previous = streamHeadersByHost[host]
            when {
                previous == null && host !in hostsWithConflictingHeaders -> streamHeadersByHost[host] = headers
                previous != headers -> {
                    streamHeadersByHost.remove(host)
                    hostsWithConflictingHeaders.add(host)
                }
            }
        }
    }

    private fun refreshBrowserCatalogue() {
        val session = librarySession ?: return
        val entries = AndroidAutoMediaId.distinctEntries(AndroidAutoPlaylistStore.load(this))
        val groups = AndroidAutoCatalogue.groupNames(entries)
        val affectedGroups = AndroidAutoCatalogue.groupsToNotify(knownGroupNames, groups)
        session.notifyChildrenChanged(ROOT_ID, 4 + groups.size, null)
        session.notifyChildrenChanged(ALL_CHANNELS_ID, entries.size, null)
        session.notifyChildrenChanged(FAVORITES_ID, AndroidAutoCatalogue.favoriteEntries(entries, favoriteIds()).size, null)
        session.notifyChildrenChanged(RECENTS_ID, recentEntries(entries).size, null)
        session.notifyChildrenChanged(RADIO_ID, entries.count(AndroidAutoCategory::isRadioEntry), null)
        affectedGroups.forEach { group ->
            val count = entries.count { AndroidAutoCatalogue.groupName(it) == group }
            session.notifyChildrenChanged(groupId(group), count, null)
        }
        knownGroupNames.clear()
        knownGroupNames.addAll(groups)
    }

    private fun rememberRecentEntry(entry: com.polat.albatros40.media.M3uEntry) {
        val preferences = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        val stored = try {
            org.json.JSONArray(preferences.getString(KEY_RECENT_CHANNELS, "[]") ?: "[]")
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val history = (0 until stored.length()).mapNotNull { index ->
            val item = stored.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url").takeIf { it.isNotBlank() && it != "null" } ?: return@mapNotNull null
            RecentChannel(
                url = url,
                name = item.optString("name").takeIf { it.isNotBlank() && it != "null" },
                group = item.optString("group").takeIf { it.isNotBlank() && it != "null" },
                tvgId = item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        val updated = AndroidAutoCatalogue.prependRecent(history, entry)
        val json = org.json.JSONArray()
        updated.forEach { recent ->
            json.put(
                org.json.JSONObject()
                    .put("url", recent.url)
                    .put("name", recent.name ?: org.json.JSONObject.NULL)
                    .put("group", recent.group ?: org.json.JSONObject.NULL)
                    .put("tvgId", recent.tvgId ?: org.json.JSONObject.NULL)
            )
        }
        preferences.edit().putString(KEY_RECENT_CHANNELS, json.toString()).apply()
        AndroidAutoPlaylistStore.notifyRecentsUpdated(this)
    }

    private fun recordPendingRecentIfPlaying() {
        if (player?.isPlaying != true) return
        val entry = pendingRecentEntry ?: return
        pendingRecentEntry = null
        rememberRecentEntry(entry)
    }

    private fun recentEntries(entries: List<com.polat.albatros40.media.M3uEntry>): List<com.polat.albatros40.media.M3uEntry> {
        val raw = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).getString(KEY_RECENT_CHANNELS, "[]") ?: "[]"
        val json = try {
            org.json.JSONArray(raw)
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val recent = (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url").takeIf { it.isNotBlank() && it != "null" } ?: return@mapNotNull null
            RecentChannel(
                url = url,
                name = item.optString("name").takeIf { it.isNotBlank() && it != "null" },
                group = item.optString("group").takeIf { it.isNotBlank() && it != "null" },
                tvgId = item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        return AndroidAutoCatalogue.recentEntries(entries, recent)
    }

    private fun favoriteIds(): Set<String> = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
        .getStringSet(KEY_FAVORITE_IDS, emptySet())
        ?.toSet()
        ?: emptySet()

    private fun folderItem(id: String, title: String): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(folderMetadata(title))
        .build()

    private fun channelItem(entry: com.polat.albatros40.media.M3uEntry): MediaItem {
        val logoUri = entry.logoUrl
            ?.let { value ->
                try {
                    Uri.parse(value)
                } catch (_: Exception) {
                    null
                }
            }
            ?.takeIf { it.scheme.equals("https", ignoreCase = true) || it.scheme.equals("http", ignoreCase = true) }
            ?.takeIf { !it.host.isNullOrBlank() }
        val metadata = MediaMetadata.Builder()
            .setTitle(entry.name)
            .setArtist(AndroidAutoCatalogue.groupName(entry))
            .setArtworkUri(logoUri)
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder()
            .setMediaId(AndroidAutoMediaId.forEntry(entry))
            .setUri(Uri.parse(entry.url))
            .setMediaMetadata(metadata)
            .build()
    }

    private fun folderMetadata(title: String): MediaMetadata = MediaMetadata.Builder()
        .setTitle(title)
        .setIsBrowsable(true)
        .setIsPlayable(false)
        .build()

    private fun groupId(group: String): String = GROUP_PREFIX + Base64.encodeToString(
        group.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )

    private fun decodeGroupId(id: String): String? {
        if (!id.startsWith(GROUP_PREFIX)) return null
        return try {
            String(Base64.decode(id.removePrefix(GROUP_PREFIX), Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private companion object {
        const val ROOT_ID = "albatros_root"
        const val ALL_CHANNELS_ID = "albatros_all_channels"
        const val FAVORITES_ID = "albatros_favorites"
        const val RECENTS_ID = "albatros_recents"
        const val RADIO_ID = "albatros_radio"
        const val GROUP_PREFIX = "albatros_group:"
        const val PREFERENCES_NAME = "albatros40_preferences"
        const val KEY_FAVORITE_IDS = "favorite_channel_ids"
        const val KEY_RECENT_CHANNELS = "recent_played_channels"
        const val TRACK_PREFIX = "albatros_track:"
        const val KEY_SLEEP_TIMER_DEADLINE = "sleep_timer_deadline_ms"
        const val KEY_LAST_CHANNEL_URL = "last_channel_url"
        const val KEY_LAST_CHANNEL_NAME = "last_channel_name"
        const val KEY_LAST_CHANNEL_MEDIA_ID = "last_channel_media_id"
        const val STABLE_PLAYBACK_RETRY_RESET_MS = 30_000L
        const val KEY_STEERING_WHEEL_SHORTCUT_ENABLED = "steering_wheel_shortcut_enabled"
        const val STEERING_LONG_PRESS_MS = 750L
        const val STEERING_NOTIFICATION_ID = 4182
        const val STEERING_NOTIFICATION_CHANNEL = "albatros_steering_voice"
        const val ACTION_OPEN_STEERING_VOICE_ASSISTANT = "com.polat.albatros40.action.OPEN_STEERING_VOICE_ASSISTANT"
    }
}
