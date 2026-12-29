package com.polat.albatros40

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.M3uParser

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var channelList: LinearLayout
    private lateinit var searchInput: EditText
    private var allEntries: List<M3uEntry> = emptyList()
    private var selectedEntry: M3uEntry? = null

    private val navy = Color.rgb(10, 31, 55)
    private val turquoise = Color.rgb(31, 190, 184)
    private val white = Color.WHITE
    private val muted = Color.rgb(190, 205, 218)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            setBackgroundColor(navy)
        }

        val title = TextView(this).apply {
            text = "ALBATROS40"
            textSize = 28f
            setTextColor(white)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }

        val subtitle = TextView(this).apply {
            text = "TV ve radyo listeleri"
            textSize = 18f
            setTextColor(turquoise)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 18)
        }

        val importButton = Button(this).apply {
            text = "M3U / M3U8 LİSTESİ AÇ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener { openPlaylistPicker() }
        }

        status = TextView(this).apply {
            text = "Bir M3U veya M3U8 dosyası seçerek kanalları listeleyebilirsin."
            textSize = 14f
            setTextColor(muted)
            setPadding(4, 16, 4, 12)
        }

        channelList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        searchInput = EditText(this).apply {
            hint = "Kanal veya kategori ara"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            setPadding(12, 8, 12, 8)
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderEntries(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
            visibility = View.GONE
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(channelList)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(importButton)
        root.addView(status)
        root.addView(searchInput)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
        restoreLastPlaylist()
    }

    private fun openPlaylistPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_PLAYLIST)
    }

    @Deprecated("Uses the platform activity-result callback for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PLAYLIST || resultCode != RESULT_OK) return

        val uri: Uri = data?.data ?: return
        val flags = data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        var persisted = false
        if (flags != 0) {
            try {
                contentResolver.takePersistableUriPermission(uri, flags)
                persisted = true
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable grants.
            }
        }
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().apply {
            if (persisted) putString(KEY_LAST_PLAYLIST, uri.toString())
            else remove(KEY_LAST_PLAYLIST)
        }.apply()
        loadPlaylist(uri)
    }

    private fun restoreLastPlaylist() {
        val saved = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getString(KEY_LAST_PLAYLIST, null) ?: return
        status.text = "Son açılan liste yükleniyor…"
        loadPlaylist(Uri.parse(saved))
    }

    private fun loadPlaylist(uri: Uri) {
        try {
            val content = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Dosya okunamadı.")

            val entries = M3uParser.parse(content)
            showEntries(entries)

            if (entries.isEmpty()) {
                status.text = "Bu dosyada okunabilir M3U kanal kaydı bulunamadı."
            } else {
                status.text = "${entries.size} kanal bulundu. Liste kaydedildi; oynatma henüz bağlanmadı."
            }
        } catch (error: Exception) {
            status.text = "Liste açılamadı: ${error.localizedMessage ?: "Bilinmeyen hata"}"
            Toast.makeText(this, "M3U dosyası okunamadı.", Toast.LENGTH_SHORT).show()
            allEntries = emptyList()
            searchInput.visibility = View.GONE
            channelList.removeAllViews()
        }
    }

    private fun showEntries(entries: List<M3uEntry>) {
        allEntries = entries
        selectedEntry = null
        searchInput.text.clear()
        searchInput.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        renderEntries("")
    }

    private fun renderEntries(query: String) {
        channelList.removeAllViews()
        val normalizedQuery = query.trim()
        val entries = if (normalizedQuery.isEmpty()) allEntries else allEntries.filter {
            it.name.contains(normalizedQuery, ignoreCase = true) ||
                (it.group?.contains(normalizedQuery, ignoreCase = true) == true)
        }
        if (entries.isEmpty()) {
            if (allEntries.isNotEmpty()) {
                val empty = TextView(this).apply {
                    text = "Aramayla eşleşen kanal bulunamadı."
                    textSize = 14f
                    setTextColor(muted)
                    setPadding(8, 16, 8, 16)
                }
                channelList.addView(empty)
            }
            return
        }

        val grouped = entries.groupBy { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }
        grouped.forEach { (groupName, groupEntries) ->
            val heading = TextView(this).apply {
                text = "$groupName  •  ${groupEntries.size}"
                textSize = 17f
                setTextColor(turquoise)
                setPadding(4, 16, 4, 8)
            }
            channelList.addView(heading)

            groupEntries.forEachIndexed { index, entry ->
                val row = TextView(this).apply {
                    text = "${index + 1}. ${entry.name}"
                    textSize = 15f
                    setTextColor(white)
                    setPadding(12, 12, 8, 12)
                    isClickable = true
                    isFocusable = true
                    contentDescription = "Kanalı seç: ${entry.name}"
                    setOnClickListener {
                        selectedEntry = entry
                        status.text = "Seçildi: ${entry.name}. Oynatıcı bağlantısı henüz tamamlanmadı."
                        for (i in 0 until channelList.childCount) {
                            val child = channelList.getChildAt(i)
                            if (child is TextView && child.contentDescription?.startsWith("Kanalı seç:") == true) {
                                child.setBackgroundColor(Color.TRANSPARENT)
                            }
                        }
                        setBackgroundColor(Color.rgb(20, 75, 91))
                    }
                }
                channelList.addView(row)
                val divider = View(this).apply {
                    setBackgroundColor(Color.rgb(38, 63, 83))
                }
                channelList.addView(divider, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1
                ))
            }
        }
    }

    companion object {
        private const val REQUEST_PLAYLIST = 4102
        private const val PREFERENCES = "albatros40_preferences"
        private const val KEY_LAST_PLAYLIST = "last_playlist_uri"
    }
}
