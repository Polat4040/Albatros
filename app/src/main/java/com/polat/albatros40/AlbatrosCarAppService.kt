package com.polat.albatros40

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.polat.albatros40.media.M3uEntry

/** Template-based Android Auto media browser. Playback remains owned by MediaLibraryService. */
class AlbatrosCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session = AlbatrosCarSession()
}

private class AlbatrosCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = AlbatrosCarHomeScreen(carContext)
}

private class AlbatrosCarHomeScreen(
    carContext: androidx.car.app.CarContext
) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val entries = AndroidAutoMediaId.distinctEntries(AndroidAutoPlaylistStore.load(carContext))
        val favorites = carContext.getSharedPreferences("albatros40_preferences", 0)
            .getStringSet("favorite_channel_ids", emptySet())
            ?.toSet()
            .orEmpty()
        val groups = AndroidAutoCatalogue.groupNames(entries)
        val list = ItemList.Builder()
            .addItem(folderRow("Tüm Kanallar", entries.size) {
                screenManager.push(AlbatrosCarChannelScreen(carContext, "Tüm Kanallar", entries))
            })
            .addItem(folderRow("Favoriler", AndroidAutoCatalogue.favoriteEntries(entries, favorites).size) {
                screenManager.push(
                    AlbatrosCarChannelScreen(
                        carContext,
                        "Favoriler",
                        AndroidAutoCatalogue.favoriteEntries(entries, favorites)
                    )
                )
            })
            .addItem(folderRow("Son Çalınanlar", recentEntries(entries).size) {
                screenManager.push(
                    AlbatrosCarChannelScreen(
                        carContext,
                        "Son Çalınanlar",
                        recentEntries(entries)
                    )
                )
            })
            .addItem(folderRow("Radyo", entries.count(AndroidAutoCategory::isRadioEntry)) {
                screenManager.push(
                    AlbatrosCarChannelScreen(
                        carContext,
                        "Radyo",
                        entries.filter(AndroidAutoCategory::isRadioEntry)
                    )
                )
            })
        groups.forEach { group ->
            val groupEntries = entries.filter { AndroidAutoCatalogue.groupName(it) == group }
            list.addItem(folderRow(group, groupEntries.size) {
                screenManager.push(AlbatrosCarChannelScreen(carContext, group, groupEntries))
            })
        }
        return ListTemplate.Builder()
            .setTitle("Albatros40")
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(list.build())
            .build()
    }

    private fun recentEntries(entries: List<M3uEntry>): List<M3uEntry> {
        val raw = carContext.getSharedPreferences("albatros40_preferences", 0)
            .getString("recent_played_channels", "[]") ?: "[]"
        val json = try {
            org.json.JSONArray(raw)
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val recent = (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url").takeIf { it.isNotBlank() && it != "null" }
                ?: return@mapNotNull null
            RecentChannel(
                url = url,
                name = item.optString("name").takeIf { it.isNotBlank() && it != "null" },
                group = item.optString("group").takeIf { it.isNotBlank() && it != "null" },
                tvgId = item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" }
            )
        }
        return AndroidAutoCatalogue.recentEntries(entries, recent)
    }

    private fun folderRow(title: String, count: Int, onClick: () -> Unit): Row =
        Row.Builder()
            .setTitle(title)
            .addText("$count yayın")
            .setBrowsable(true)
            .setOnClickListener(onClick)
            .build()
}

private class AlbatrosCarChannelScreen(
    carContext: androidx.car.app.CarContext,
    private val title: String,
    private val entries: List<M3uEntry>
) : Screen(carContext) {
    // A slow connection request for an earlier tap must never replace a newer channel choice.
    private var latestPlaybackRequestId = 0L
    private var pendingPlaybackConnection: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    init {
        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY) {
                    // Invalidate any callback racing with screen teardown, then cancel its
                    // unfinished connection attempt. The playback service owns active playback.
                    latestPlaybackRequestId++
                    pendingPlaybackConnection?.let(MediaController::releaseFuture)
                    pendingPlaybackConnection = null
                }
            }
        )
    }

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        entries.forEach { entry ->
            list.addItem(
                Row.Builder()
                    .setTitle(entry.name)
                    .apply {
                        entry.group?.takeIf { it.isNotBlank() }?.let { addText(it) }
                    }
                    .setOnClickListener { play(entry) }
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(title)
            .setHeaderAction(Action.BACK)
            .setSingleList(
                list.setNoItemsMessage("Bu klasörde yayın bulunamadı.").build()
            )
            .build()
    }

    private fun play(entry: M3uEntry) {
        val requestId = ++latestPlaybackRequestId
        // Cancel a connection attempt that has not completed; the request ID below also
        // protects against a completion racing with cancellation.
        pendingPlaybackConnection?.let(MediaController::releaseFuture)
        pendingPlaybackConnection = null
        val token = SessionToken(
            carContext,
            ComponentName(carContext, AlbatrosPlaybackService::class.java)
        )
        val future = MediaController.Builder(carContext, token).buildAsync()
        pendingPlaybackConnection = future
        future.addListener(
            {
                val controller = try {
                    future.get()
                } catch (_: Exception) {
                    if (pendingPlaybackConnection === future) pendingPlaybackConnection = null
                    // The existing MediaLibraryService remains available through the standard
                    // Android Auto media browser if a host cannot establish this controller.
                    return@addListener
                }
                if (pendingPlaybackConnection === future) pendingPlaybackConnection = null
                try {
                    // Ignore out-of-order connection completions after a more recent channel tap.
                    if (requestId != latestPlaybackRequestId) return@addListener
                    val metadata = MediaMetadata.Builder()
                        .setTitle(entry.name)
                        .setArtist(entry.group)
                        .build()
                    controller.setMediaItem(
                        MediaItem.Builder()
                            .setMediaId(AndroidAutoMediaId.forEntry(entry))
                            .setUri(entry.url)
                            .setMediaMetadata(metadata)
                            .build()
                    )
                    controller.prepare()
                    controller.play()
                } catch (_: Exception) {
                    // Keep the car browser responsive if a stream cannot be handed to the player.
                } finally {
                    // Releasing this controller does not release the service-owned player.
                    controller.release()
                }
            },
            MoreExecutors.directExecutor()
        )
    }
}
