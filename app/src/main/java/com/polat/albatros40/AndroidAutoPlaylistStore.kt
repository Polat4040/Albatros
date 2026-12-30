package com.polat.albatros40

import android.content.Context
import android.content.Intent
import android.util.AtomicFile
import com.polat.albatros40.media.M3uEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Persists the active playlist so the car media browser can access the same catalogue. */
internal object AndroidAutoPlaylistStore {
    private const val FILE_NAME = "android_auto_playlist.json"
    const val ACTION_PLAYLIST_UPDATED = "com.polat.albatros40.PLAYLIST_UPDATED"
    const val ACTION_FAVORITES_UPDATED = "com.polat.albatros40.FAVORITES_UPDATED"
    const val ACTION_RECENTS_UPDATED = "com.polat.albatros40.RECENTS_UPDATED"

    fun notifyFavoritesUpdated(context: Context) {
        context.sendBroadcast(Intent(ACTION_FAVORITES_UPDATED).setPackage(context.packageName))
    }

    fun notifyRecentsUpdated(context: Context) {
        context.sendBroadcast(Intent(ACTION_RECENTS_UPDATED).setPackage(context.packageName))
    }

    fun save(context: Context, entries: List<M3uEntry>): Boolean {
        val persisted = try {
            val array = JSONArray()
            entries.forEach { entry ->
                val attributes = JSONObject()
                entry.attributes.forEach { (key, value) -> attributes.put(key, value) }
                array.put(JSONObject()
                    .put("name", entry.name)
                    .put("url", entry.url)
                    .put("duration", entry.durationSeconds ?: JSONObject.NULL)
                    .put("group", entry.group ?: JSONObject.NULL)
                    .put("tvgId", entry.tvgId ?: JSONObject.NULL)
                    .put("logoUrl", entry.logoUrl ?: JSONObject.NULL)
                    .put("attributes", attributes))
            }

            // AtomicFile keeps the previous valid catalogue if the process is interrupted mid-write.
            val atomicFile = AtomicFile(File(context.filesDir, FILE_NAME))
            val stream = atomicFile.startWrite()
            try {
                stream.write(JSONObject().put("entries", array).toString().toByteArray(Charsets.UTF_8))
                atomicFile.finishWrite(stream)
            } catch (error: Exception) {
                atomicFile.failWrite(stream)
                throw error
            }
            true
        } catch (_: Exception) {
            false
        }

        if (!persisted) return false

        // A refresh notification is best-effort; it must not turn a successful disk save into a failure.
        try {
            context.sendBroadcast(Intent(ACTION_PLAYLIST_UPDATED).setPackage(context.packageName))
        } catch (_: Exception) {
            // Broadcast delivery is best-effort; fatal VM errors must still propagate.
        }
        return true
    }

    fun load(context: Context): List<M3uEntry> = try {
        val atomicFile = AtomicFile(File(context.filesDir, FILE_NAME))
        // openRead() also restores AtomicFile's backup after an interrupted replacement.
        val json = atomicFile.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONObject(json).optJSONArray("entries") ?: return emptyList()
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val attributesJson = item.optJSONObject("attributes") ?: JSONObject()
                val attributes = buildMap {
                    val keys = attributesJson.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, attributesJson.optString(key))
                    }
                }
                add(M3uEntry(
                    name = item.optString("name"),
                    url = item.optString("url"),
                    durationSeconds = if (item.isNull("duration")) null else item.optDouble("duration"),
                    group = if (item.isNull("group")) null else item.optString("group"),
                    tvgId = if (item.isNull("tvgId")) null else item.optString("tvgId"),
                    logoUrl = if (item.isNull("logoUrl")) null else item.optString("logoUrl"),
                    attributes = attributes
                ))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}
