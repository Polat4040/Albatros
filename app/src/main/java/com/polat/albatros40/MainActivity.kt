package com.polat.albatros40

import android.app.Activity
import android.content.ActivityNotFoundException
import android.app.AlertDialog
import android.content.Intent
import android.content.ComponentName
import android.content.ClipboardManager
import android.content.ClipData
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.location.LocationManager
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.SeekBar
import android.widget.NumberPicker
import android.widget.ScrollView
import android.media.AudioManager
import android.widget.TextView
import android.widget.Toast
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.polat.albatros40.media.M3uEntry
import com.polat.albatros40.media.M3uEntryIdentity
import com.polat.albatros40.media.FavoriteChannelIdentity
import com.polat.albatros40.media.M3uParser
import com.polat.albatros40.media.M3uSerializer
import com.polat.albatros40.media.M3uPlaylistMetadataParser
import com.polat.albatros40.media.XmltvProgramme
import com.polat.albatros40.media.XmltvParser
import com.polat.albatros40.media.PlaybackQueue
import com.polat.albatros40.media.PlaylistRefreshSelection
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var channelList: RecyclerView
    private lateinit var channelRowsAdapter: ChannelRowsAdapter
    private lateinit var searchInput: EditText
    private lateinit var mediaSectionTitle: TextView
    private lateinit var playerView: PlayerView
    private lateinit var videoScaleControls: View
    private var audioVisualizer: AudioVisualizerView? = null
    private var videoResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var playerListener: Player.Listener? = null
    private var pendingEntry: M3uEntry? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var allEntries: List<M3uEntry> = emptyList()
    private var epgProgrammes: List<XmltvProgramme> = emptyList()
    @Volatile private var epgLoadGeneration = 0
    private var displayedEntries: List<M3uEntry> = emptyList()
    private var activePlaybackQueue: List<M3uEntry> = emptyList()
    private var selectedEntry: M3uEntry? = null
    private val favoriteIds = mutableSetOf<String>()
    private val collapsedGroups = mutableSetOf<String>()
    private val hiddenChannelIds = mutableSetOf<String>()
    private val hiddenGroupNames = mutableSetOf<String>()
    private var favoritesOnly = false
    private var radioOnly = false
    private var musicOnly = false
    private var hideDuplicateStreams = false
    private var selectedCategory: String? = null
    private var selectedContentType = XtreamContentType.ALL
    private lateinit var favoritesButton: Button
    private lateinit var duplicatesButton: Button
    private lateinit var categoryButton: Button
    private lateinit var contentTypeButton: Button
    private lateinit var radioButton: Button
    private lateinit var shuffleButton: Button
    private lateinit var repeatButton: Button
    private lateinit var sortButton: Button
    private lateinit var viewButton: Button
    private lateinit var groupsButton: Button
    private lateinit var playPauseButton: Button
    private lateinit var sleepTimerButton: Button
    private lateinit var speedLimitButton: Button
    private lateinit var speedLimitSettingsButton: Button
    private lateinit var voiceAssistantButton: Button
    private lateinit var voiceCommandButton: Button
    private lateinit var steeringWheelButton: Button
    private lateinit var radarWarningButton: Button
    private var voiceAssistantEnabled = true
    private var voiceOnlyLaunch = false
    private var voiceOnlyRoot: View? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var voicePromptTts: android.speech.tts.TextToSpeech? = null
    private var voicePromptTtsReady = false
    private var voiceListeningDialog: AlertDialog? = null
    private var voiceListeningMessage: TextView? = null
    private var weatherSpeechController: DrivingSpeechController? = null
    private var youtubeMolaPlayerEnabled = true
    private var speedLimitKmh = SpeedLimitTrigger.DEFAULT_LIMIT_KMH
    private var speedLimitEnabled = false
    private var sleepTimerDeadlineMs = 0L
    private var sleepTimerExpiredPending = false
    private val sleepTimerTick = object : Runnable {
        override fun run() {
            val remainingMs = sleepTimerDeadlineMs - System.currentTimeMillis()
            if (sleepTimerDeadlineMs <= 0L) {
                sleepTimerButton.text = "UYKU ZAMANLAYICI"
                return
            }
            if (remainingMs <= 0L) {
                sleepTimerDeadlineMs = 0L
                sleepTimerButton.text = "UYKU ZAMANLAYICI"
                val controller = mediaController
                if (controller != null) {
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .remove(KEY_SLEEP_TIMER_DEADLINE).apply()
                    notifyRetryBudgetReset()
                    controller.stop()
                    status.text = "Uyku zamanlayıcısı oynatmayı durdurdu."
                } else {
                    // Keep the persisted deadline: the playback service must still be able to
                    // stop playback if this Activity is destroyed before its controller connects.
                    sleepTimerExpiredPending = true
                    status.text = "Uyku zamanlayıcısı doldu; oynatıcı hazır olduğunda durdurulacak."
                }
                return
            }
            val totalSeconds = (remainingMs + 999L) / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            sleepTimerButton.text = "UYKU: %02d:%02d".format(minutes, seconds)
            mainHandler.postDelayed(this, 1000L)
        }
    }
    private var alphabeticalSort = false
    private var compactView = false
    private var shuffleEnabled = false
    private var repeatMode = Player.REPEAT_MODE_OFF
    private var playlistLoadGeneration = 0
    private var seriesLoadGeneration = 0
    @Volatile private var activeXtreamClient: XtreamApiClient? = null
    private var preserveSearchOnNextPlaylistLoad = false
    private var homeNavigationAction: (() -> Unit)? = null
    private var mediaNavigationAction: (() -> Unit)? = null
    private var miniPlayerCard: View? = null
    private var miniPlayerTitle: TextView? = null
    private var miniPlayerSubtitle: TextView? = null
    private var miniPlayerPlayButton: Button? = null
    private var miniPlayerContainer: LinearLayout? = null
    private var playerCardContainer: LinearLayout? = null

    private val navy = Color.rgb(10, 31, 55)
    private val turquoise = Color.rgb(31, 190, 184)
    private val white = Color.WHITE
    private val muted = Color.rgb(190, 205, 218)

    /** Convert layout spacing from density-independent pixels to physical pixels. */
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        voiceOnlyLaunch = intent?.getBooleanExtra(EXTRA_VOICE_ONLY, false) == true
        youtubeMolaPlayerEnabled = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getBoolean(KEY_YOUTUBE_MOLA_PLAYER_ENABLED, true)
        videoResizeMode = normalizeVideoResizeMode(
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).getInt(KEY_VIDEO_RESIZE_MODE, AspectRatioFrameLayout.RESIZE_MODE_FIT)
        )

        if (voiceOnlyLaunch) {
            // A voice-only host must be genuinely transparent; otherwise the hidden
            // legacy media layout leaves a black full-screen window over the home page.
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            window.decorView.setBackgroundColor(Color.TRANSPARENT)
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.attributes = window.attributes.apply { dimAmount = 0.22f }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(20))
            setBackgroundColor(navy)
        }

        // Keep the action controls scrollable while reserving a dedicated,
        // independently scrolling viewport for the channel RecyclerView.
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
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
            setPadding(0, dp(8), 0, dp(18))
        }

        val importButton = Button(this).apply {
            text = "DOSYADAN M3U / M3U8 AÇ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener { openPlaylistPicker() }
        }

        val urlButton = Button(this).apply {
            text = "İNTERNET LİNKİNDEN LİSTE AÇ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(24, 83, 105))
            setOnClickListener { showUrlImportDialog() }
        }

        val publicTurkeyListButton = Button(this).apply {
            text = "🇹🇷 TÜRKİYE TV + TRT RADYO LİSTESİNİ YÜKLE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener { downloadPlaylist(DEFAULT_TURKEY_TV_URL) }
        }

        val xtreamButton = Button(this).apply {
            text = "XTREAM CODES İLE GİRİŞ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { showXtreamImportDialog() }
        }

        val webBrowserButton = Button(this).apply {
            text = "WEB TARAYICI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { startActivity(Intent(this@MainActivity, WebBrowserActivity::class.java)) }
        }

        val mapButton = Button(this).apply {
            text = "HARİTA / NAVİGASYON"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, MapActivity::class.java))
            }
        }

        val youtubeButton = Button(this).apply {
            text = "YOUTUBE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(170, 35, 35))
            setOnClickListener { openAlbatrosYouTube() }
        }

        voiceCommandButton = Button(this).apply {
            text = "🎙 TÜRKÇE SESLİ KOMUT"
            setTextColor(white)
            setBackgroundColor(Color.rgb(28, 91, 83))
            setOnClickListener { confirmParkedAndStartVoiceCommand() }
        }

        val youtubePlayerModeButton = Button(this).apply {
            text = if (youtubeMolaPlayerEnabled) "MOLA OYNATICISI: AÇIK" else "MOLA OYNATICISI: KAPALI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener {
                youtubeMolaPlayerEnabled = !youtubeMolaPlayerEnabled
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_YOUTUBE_MOLA_PLAYER_ENABLED, youtubeMolaPlayerEnabled).apply()
                text = if (youtubeMolaPlayerEnabled) "MOLA OYNATICISI: AÇIK" else "MOLA OYNATICISI: KAPALI"
                Toast.makeText(this@MainActivity, if (youtubeMolaPlayerEnabled) "YouTube uygulama içi oynatıcı seçildi" else "YouTube web sayfası seçildi", Toast.LENGTH_SHORT).show()
            }
        }

        val refreshButton = Button(this).apply {
            text = "SON LİSTEYİ YENİLE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { refreshLastPlaylist() }
        }

        favoritesButton = Button(this).apply {
            text = "★ FAVORİLERİ GÖSTER"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener {
                favoritesOnly = !favoritesOnly
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_FAVORITE_IDS_ONLY, favoritesOnly).apply()
                text = if (favoritesOnly) "★ TÜM KANALLARI GÖSTER" else "★ FAVORİLERİ GÖSTER"
                renderEntries(searchInput.text.toString())
            }
        }

        sortButton = Button(this).apply {
            text = "SIRALAMA: LİSTE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                alphabeticalSort = !alphabeticalSort
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_SORT_ALPHABETICAL, alphabeticalSort).apply()
                updateSortButtonLabel()
                renderEntries(searchInput.text.toString())
            }
        }

        viewButton = Button(this).apply {
            text = "GÖRÜNÜM: RAHAT"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                compactView = !compactView
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_COMPACT_VIEW, compactView).apply()
                updateViewButtonLabel()
                renderEntries(searchInput.text.toString())
            }
        }

        groupsButton = Button(this).apply {
            text = "KATEGORİLERİ DARALT"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                val groupNames = allEntries.map(AndroidAutoCatalogue::groupName).toSet()
                val allCollapsed = groupNames.isNotEmpty() && groupNames.all { it in collapsedGroups }
                if (allCollapsed) collapsedGroups.clear() else collapsedGroups.addAll(groupNames)
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putStringSet(KEY_COLLAPSED_GROUPS, collapsedGroups.toSet()).apply()
                updateGroupsButtonLabel()
                renderEntries(searchInput.text.toString())
            }
        }

        radioButton = Button(this).apply {
            text = "RADYO İSTASYONLARINA GEÇ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(28, 91, 83))
            setOnClickListener {
                radioOnly = !radioOnly
                musicOnly = false
                mediaSectionTitle.text = if (radioOnly) "RADYO İSTASYONLARI" else "CANLI TV"
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_RADIO_ONLY, radioOnly).apply()
                text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
                updateMediaModeVisuals()
                renderEntries(searchInput.text.toString())
            }
        }

        contentTypeButton = Button(this).apply {
            text = "İÇERİK: TÜMÜ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { showContentTypeFilter() }
        }

        categoryButton = Button(this).apply {
            text = "KATEGORİ: TÜMÜ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener { showCategoryFilter() }
        }

        duplicatesButton = Button(this).apply {
            text = "TEKRARLAR: GİZLİ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                hideDuplicateStreams = !hideDuplicateStreams
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_HIDE_DUPLICATES, hideDuplicateStreams).apply()
                updateDuplicatesButtonLabel()
                renderEntries(searchInput.text.toString())
            }
        }

        val playbackOptions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 4f
        }
        shuffleButton = Button(this).apply {
            text = "KARIŞTIR: KAPALI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                shuffleEnabled = !shuffleEnabled
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putBoolean(KEY_SHUFFLE, shuffleEnabled).apply()
                mediaController?.shuffleModeEnabled = shuffleEnabled
                text = if (shuffleEnabled) "KARIŞTIR: AÇIK" else "KARIŞTIR: KAPALI"
            }
        }
        repeatButton = Button(this).apply {
            text = "TEKRAR: KAPALI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                repeatMode = RepeatPlaybackMode.next(repeatMode)
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putInt(KEY_REPEAT_MODE, repeatMode)
                    .putBoolean(KEY_REPEAT, repeatMode != Player.REPEAT_MODE_OFF)
                    .apply()
                mediaController?.repeatMode = repeatMode
                text = repeatModeLabel(repeatMode)
            }
        }
        speedLimitButton = Button(this).apply {
            text = "100 KM/SA HIZ UYARISI: KAPALI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(110, 75, 35))
            setOnClickListener { toggleSpeedLimitWarning() }
        }
        speedLimitSettingsButton = Button(this).apply {
            text = "HIZ UYARISI EŞİĞİNİ AYARLA"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { showSpeedLimitSettings() }
        }
        voiceAssistantButton = Button(this).apply {
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener {
                voiceAssistantEnabled = !voiceAssistantEnabled
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_VOICE_ASSISTANT_ENABLED, voiceAssistantEnabled).apply()
                updateVoiceAssistantButtonLabel()
                status.text = if (voiceAssistantEnabled) {
                    "Sürüş asistanının sesli uyarıları açıldı."
                } else {
                    "Sürüş asistanının sesli uyarıları kapatıldı; görsel hız uyarıları devam eder."
                }
            }
        }
        updateVoiceAssistantButtonLabel()

        radarWarningButton = Button(this).apply {
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener {
                startActivity(Intent(this@MainActivity, MapActivity::class.java))
            }
        }
        updateRadarWarningButtonLabel()

        sleepTimerButton = Button(this).apply {
            text = "UYKU ZAMANLAYICI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { showSleepTimerDialog() }
        }

        val retryButton = Button(this).apply {
            text = "TEKRAR DENE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { retryCurrentPlayback() }
        }
        val stopButton = Button(this).apply {
            text = "DURDUR"
            setTextColor(white)
            setBackgroundColor(Color.rgb(110, 53, 53))
            setOnClickListener {
                notifyRetryBudgetReset()
                mediaController?.stop()
                status.text = "Oynatma durduruldu."
            }
        }
        playbackOptions.addView(shuffleButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        playbackOptions.addView(repeatButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        playbackOptions.addView(retryButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        playbackOptions.addView(stopButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val channelNavigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            weightSum = 3f
        }
        val previousButton = Button(this).apply {
            text = "◀ ÖNCEKİ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 76, 105))
            setOnClickListener { skipToPreviousChannel() }
        }
        playPauseButton = Button(this).apply {
            text = "▶ OYNAT"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener { togglePlayback() }
        }
        val nextButton = Button(this).apply {
            text = "SONRAKİ ▶"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 76, 105))
            setOnClickListener { skipToNextChannel() }
        }
        channelNavigation.addView(previousButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        channelNavigation.addView(playPauseButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        channelNavigation.addView(nextButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        status = TextView(this).apply {
            text = "Bir M3U veya M3U8 dosyası seçerek kanalları listeleyebilirsin."
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(4), dp(16), dp(4), dp(12))
        }

        val volumeLabel = TextView(this).apply {
            textSize = 14f
            setTextColor(muted)
            setPadding(dp(4), dp(8), dp(4), 0)
        }
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        val maxMusicVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val volumeControl = SeekBar(this).apply {
            max = maxMusicVolume
            progress = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxMusicVolume)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, progress, 0)
                    volumeLabel.text = "SES SEVİYESİ: ${(progress * 100 / maxMusicVolume)}%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
            volumeLabel.text = "SES SEVİYESİ: ${(progress * 100 / maxMusicVolume)}%"
        }

        playerView = PlayerView(this).apply {
            useController = true
            resizeMode = videoResizeMode
            setBackgroundColor(Color.BLACK)
            setShutterBackgroundColor(Color.BLACK)
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            // Keep the video viewport visible even before a playlist item is selected.
            // A GONE PlayerView collapses the player card and leaves only a thin empty strip.
            visibility = View.VISIBLE
        }

        videoScaleControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.rgb(10, 31, 55))
            visibility = View.GONE
        }
        fun scaleButton(label: String, mode: Int): Button = Button(this).apply {
            text = label
            textSize = 11f
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { setVideoResizeMode(mode, label) }
        }
        (videoScaleControls as LinearLayout).apply {
            addView(scaleButton("SIĞDIR", AspectRatioFrameLayout.RESIZE_MODE_FIT),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(scaleButton("YAKINLAŞTIR", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(scaleButton("DOLDUR", AspectRatioFrameLayout.RESIZE_MODE_FILL),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

        channelRowsAdapter = ChannelRowsAdapter()
        channelList = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = channelRowsAdapter
            setHasFixedSize(false)
            itemAnimator = null
        }

        val searchBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        searchInput = EditText(this).apply {
            hint = "Kanal, kategori veya TVG kimliği ara"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderEntries(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: android.text.Editable?) = Unit
            })
            visibility = View.GONE
        }

        val clearSearchButton = Button(this).apply {
            text = "TEMİZLE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener { searchInput.text.clear() }
            visibility = View.GONE
        }
        searchInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearSearchButton.visibility = if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        searchBar.addView(searchInput, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        searchBar.addView(clearSearchButton)

        val scroll = channelList

        controls.addView(title)
        controls.addView(subtitle)
        controls.addView(importButton)
        controls.addView(urlButton)
        controls.addView(publicTurkeyListButton)
        controls.addView(xtreamButton)
        controls.addView(webBrowserButton)
        controls.addView(youtubeButton)
        controls.addView(voiceCommandButton)
        steeringWheelButton = Button(this).apply {
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            fun refreshLabel() {
                val enabled = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
                    .getBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, false)
                text = if (enabled) "🚗 DİREKSİYON TUŞU: AÇIK" else "🚗 DİREKSİYON TUŞU: KAPALI"
            }
            refreshLabel()
            setOnClickListener {
                val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
                val enabled = preferences.getBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, false)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Araç bağlantısı / direksiyon tuşu")
                    .setMessage(
                        "Bluetooth eşleştirmesini Android Bluetooth ayarlarından yap. " +
                        "Araçtaki medya tuşu telefona KEYCODE_MEDIA_PLAY_PAUSE sinyali gönderiyorsa " +
                        "uzun basış sesli asistan bildirimi oluşturur; bildirime dokununca park onayı istenir. " +
                        "Kısa basış oynat/duraklat olarak kalır. Her araç bu sinyali iletmez."
                    )
                    .setPositiveButton(if (enabled) "KAPAT" else "AÇ") { _, _ ->
                        if (!enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            requestPermissions(
                                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                                REQUEST_STEERING_NOTIFICATIONS
                            )
                            status.text = "Direksiyon tuşu için bildirim izni bekleniyor…"
                            return@setPositiveButton
                        }
                        preferences.edit().putBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, !enabled).apply()
                        refreshLabel()
                        status.text = if (enabled) {
                            "Direksiyon tuşu kısayolu kapatıldı."
                        } else {
                            "Direksiyon tuşu kısayolu açıldı. Aracı park halinde test et."
                        }
                    }
                    .setNeutralButton("BLUETOOTH AYARLARI") { _, _ ->
                        try {
                            startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                        } catch (_: Exception) {
                            status.text = "Bluetooth ayarları açılamadı."
                        }
                    }
                    .setNegativeButton("VAZGEÇ", null)
                    .show()
            }
        }
        controls.addView(steeringWheelButton)
        val weatherButton = Button(this).apply {
            text = "📍 BULUNDUĞUM YERİN HAVA DURUMU"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { requestCurrentLocationWeather() }
        }
        controls.addView(weatherButton)
        controls.addView(youtubePlayerModeButton)
        controls.addView(mapButton)
        controls.addView(refreshButton)
        controls.addView(favoritesButton)
        val manageFavoritesButton = Button(this).apply {
            text = "FAVORİLERİ YÖNET"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { showFavoritesManager() }
        }
        controls.addView(manageFavoritesButton)
        val manageHiddenButton = Button(this).apply {
            text = "GİZLENEN KANAL/KATEGORİLERİ YÖNET"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 55, 75))
            setOnClickListener { showHiddenItemsManager() }
        }
        controls.addView(manageHiddenButton)
        val recentButton = Button(this).apply {
            text = "SON ÇALINANLAR"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { showRecentChannels() }
        }
        controls.addView(recentButton)
        val destinationInput = EditText(this).apply {
            hint = "Varış noktası veya adres gir"
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val travelModes = listOf("driving", "walking", "bicycling", "transit")
        val travelModeLabels = listOf("ARABA", "YÜRÜME", "BİSİKLET", "TOPLU TAŞIMA")
        var selectedTravelMode = 0
        val travelModeButton = Button(this).apply {
            text = "ROTA TÜRÜ: ${travelModeLabels[selectedTravelMode]}"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener {
                selectedTravelMode = (selectedTravelMode + 1) % travelModes.size
                text = "ROTA TÜRÜ: ${travelModeLabels[selectedTravelMode]}"
            }
        }

        val openRouteButton = Button(this).apply {
            text = "ROTAYI HARİTADA AÇ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener {
                val routeUrl = NavigationDestination.mapsDirectionsUrl(
                    destinationInput.text.toString(),
                    travelModes[selectedTravelMode]
                )
                if (routeUrl == null) {
                    status.text = "Geçerli bir varış noktası gir (en fazla 200 karakter)."
                    Toast.makeText(this@MainActivity, "Varış noktası boş veya geçersiz.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(routeUrl)))
                    status.text = "Rota harita uygulamasında açılıyor."
                } catch (_: ActivityNotFoundException) {
                    status.text = "Bu cihazda rotayı açabilecek bir harita veya tarayıcı bulunamadı."
                    Toast.makeText(this@MainActivity, "Harita uygulaması bulunamadı.", Toast.LENGTH_LONG).show()
                }
            }
        }
        controls.addView(destinationInput)
        controls.addView(travelModeButton)
        controls.addView(openRouteButton)
        val exportFavoritesButton = Button(this).apply {
            text = "FAVORİLERİ DIŞA AKTAR"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { exportFavorites() }
        }
        controls.addView(exportFavoritesButton)
        val exportPlaylistButton = Button(this).apply {
            text = "TÜM LİSTEYİ DIŞA AKTAR"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { exportPlaylist() }
        }
        controls.addView(exportPlaylistButton)
        val exportVisibleButton = Button(this).apply {
            text = "GÖRÜNEN KANALLARI DIŞA AKTAR"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { exportVisibleEntries() }
        }
        controls.addView(exportVisibleButton)
        val copyVisibleButton = Button(this).apply {
            text = "TV / RADYO M3U KOPYALAMA"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener {
                val menu = android.widget.PopupMenu(this@MainActivity, this)
                menu.menu.add("Görünen listeyi kopyala").setOnMenuItemClickListener {
                    copyVisiblePlaylist()
                    true
                }
                menu.menu.add("Tüm TV kanallarını kopyala").setOnMenuItemClickListener {
                    copyPlaylistEntries(allEntries.filterNot(AndroidAutoCategory::isRadioEntry), "Tüm TV kanalları")
                    true
                }
                menu.menu.add("Tüm radyo istasyonlarını kopyala").setOnMenuItemClickListener {
                    copyPlaylistEntries(allEntries.filter(AndroidAutoCategory::isRadioEntry), "Tüm radyo istasyonları")
                    true
                }
                menu.show()
            }
        }
        controls.addView(copyVisibleButton)
        val playlistInfoButton = Button(this).apply {
            text = "LİSTE BİLGİSİ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { showPlaylistInfo() }
        }
        controls.addView(playlistInfoButton)
        val epgButton = Button(this).apply {
            text = "TV PROGRAM REHBERİNİ YÜKLE"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { loadEpgGuide() }
        }
        controls.addView(epgButton)
        val resetFiltersButton = Button(this).apply {
            text = "FİLTRELERİ SIFIRLA"
            setTextColor(white)
            setBackgroundColor(Color.rgb(85, 75, 35))
            setOnClickListener { resetFilters() }
        }
        controls.addView(resetFiltersButton)
        val jumpToSelectedButton = Button(this).apply {
            text = "SEÇİLİ KANALA GİT"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener {
                val selected = selectedEntry
                val selectedPosition = selected?.let(channelRowsAdapter::positionOf) ?: RecyclerView.NO_POSITION
                if (selectedPosition != RecyclerView.NO_POSITION) {
                    scroll.smoothScrollToPosition(selectedPosition)
                    status.text = "Seçili kanal listede gösteriliyor."
                } else {
                    status.text = if (selected == null) {
                        "Önce bir kanal seç veya oynat."
                    } else {
                        "Seçili kanal mevcut filtrelerde görünmüyor. Filtreleri sıfırlayabilir veya kategoriyi açabilirsin."
                    }
                }
            }
        }
        controls.addView(jumpToSelectedButton)
        val selectedChannelInfoButton = Button(this).apply {
            text = "SEÇİLİ KANAL BİLGİSİ / PAYLAŞ"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { showSelectedChannelInfo() }
        }
        controls.addView(selectedChannelInfoButton)
        val notificationSettingsButton = Button(this).apply {
            text = "BİLDİRİM AYARLARI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(48, 71, 105))
            setOnClickListener { openNotificationSettings() }
        }
        controls.addView(notificationSettingsButton)
        val backgroundPlaybackHelpButton = Button(this).apply {
            text = "XIAOMI / SAMSUNG / HUAWEI UYUMLULUK AYARLARI"
            setTextColor(white)
            setBackgroundColor(Color.rgb(38, 91, 104))
            setOnClickListener { showManufacturerBackgroundPlaybackHelp() }
        }
        controls.addView(backgroundPlaybackHelpButton)
        controls.addView(radioButton)
        controls.addView(contentTypeButton)
        controls.addView(categoryButton)
        controls.addView(duplicatesButton)
        controls.addView(sortButton)
        controls.addView(viewButton)
        controls.addView(groupsButton)
        controls.addView(speedLimitButton)
        controls.addView(speedLimitSettingsButton)
        controls.addView(voiceAssistantButton)
        controls.addView(radarWarningButton)
        controls.addView(sleepTimerButton)
        controls.addView(playbackOptions)
        controls.addView(channelNavigation)
        controls.addView(status)
        controls.addView(volumeLabel)
        controls.addView(volumeControl)

        val controlsScroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            addView(controls, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        val contentScreen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        mediaSectionTitle = TextView(this).apply {
            text = "CANLI TV"
            textSize = 22f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        // Media hub: clean player-first layout; advanced playlist tools stay tucked away.
        contentScreen.setPadding(dp(14), dp(10), dp(14), dp(8))
        val mediaTopBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(8))
        }
        mediaSectionTitle.apply {
            textSize = 20f
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 0)
            letterSpacing = 0.04f
        }
        mediaTopBar.addView(mediaSectionTitle, LinearLayout.LayoutParams(0, dp(46), 1f))
        val toolsToggle = Button(this).apply {
            text = "⚙ ARAÇLAR"
            textSize = 11f
            isAllCaps = false
            setTextColor(white)
            setBackgroundColor(Color.rgb(43, 62, 78))
            setOnClickListener {
                controlsScroll.visibility = if (controlsScroll.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                text = if (controlsScroll.visibility == View.VISIBLE) "✕ KAPAT" else "⚙ ARAÇLAR"
            }
        }
        mediaTopBar.addView(toolsToggle, LinearLayout.LayoutParams(dp(104), dp(42)))
        contentScreen.addView(mediaTopBar)

        playerView.apply {
            useController = true
            setBackgroundColor(Color.BLACK)
        }
        val playerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(20, 27, 35))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(48, 65, 78))
            }
        }
        playerCard.addView(playerView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(204)
        ))
        playerCardContainer = playerCard
        contentScreen.addView(playerCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        audioVisualizer = AudioVisualizerView(this).apply { visibility = View.GONE }
        contentScreen.addView(audioVisualizer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64)
        ))
        val musicModeButton = Button(this).apply {
            text = "🎵 MÜZİĞE GEÇ"
            textSize = 12f
            isAllCaps = false
            setTextColor(white)
            setBackgroundColor(Color.rgb(36, 82, 62))
            visibility = View.GONE
            setOnClickListener {
                musicOnly = !musicOnly
                text = if (musicOnly) "📻 RADYOYA GEÇ" else "🎵 MÜZİĞE GEÇ"
                mediaSectionTitle.text = if (musicOnly) "MÜZİK" else "RADYO"
                searchInput.hint = if (musicOnly) "Müzik parçası veya sanatçı ara" else "Radyo istasyonu veya kategori ara"
                updateMediaModeVisuals()
                renderEntries(searchInput.text.toString())
            }
        }
        val modeTabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(5))
        }
        fun modeTab(caption: String, action: () -> Unit) = Button(this).apply {
            text = caption
            textSize = 12f
            isAllCaps = false
            setTextColor(white)
            setBackgroundColor(Color.rgb(37, 65, 82))
            setOnClickListener { action() }
        }
        val tvTab = modeTab("📺 TV") {
            radioOnly = false; musicOnly = false
            mediaSectionTitle.text = "CANLI TV"
            musicModeButton.visibility = View.GONE
            searchInput.hint = "Kanal veya kategori ara"
            updateMediaModeVisuals(); renderEntries(searchInput.text.toString())
        }
        val radioTab = modeTab("◖)) RADYO") {
            radioOnly = true; musicOnly = false
            mediaSectionTitle.text = "RADYO"
            musicModeButton.visibility = View.VISIBLE
            musicModeButton.text = "🎵 MÜZİĞE GEÇ"
            searchInput.hint = "Radyo istasyonu ara"
            updateMediaModeVisuals(); renderEntries(searchInput.text.toString())
        }
        val musicTab = modeTab("♫ MÜZİK") {
            radioOnly = true; musicOnly = true
            mediaSectionTitle.text = "MÜZİK"
            musicModeButton.visibility = View.VISIBLE
            musicModeButton.text = "📻 RADYOYA GEÇ"
            searchInput.hint = "Müzik parçası veya sanatçı ara"
            updateMediaModeVisuals(); renderEntries(searchInput.text.toString())
        }
        listOf(tvTab, radioTab, musicTab).forEach { tab ->
            modeTabs.addView(tab, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                leftMargin = dp(3); rightMargin = dp(3)
            })
        }
        contentScreen.addView(modeTabs)
        contentScreen.addView(musicModeButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)
        ))
        contentScreen.addView(videoScaleControls, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        controls.removeView(channelNavigation)
        controls.removeView(status)
        contentScreen.addView(channelNavigation, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        contentScreen.addView(searchBar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ))
        controlsScroll.visibility = View.GONE
        contentScreen.addView(controlsScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(190)
        ))
        contentScreen.addView(status, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        contentScreen.addView(channelList, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val homeDashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
        }
        // Persistent mini-player sits at the very top of the home dashboard.
        val miniCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(10), dp(10))
            setBackgroundColor(Color.rgb(23, 55, 73))
            visibility = View.GONE
            isClickable = true
            isFocusable = true
        }
        miniPlayerContainer = miniCard
        (playerView.parent as? android.view.ViewGroup)?.removeView(playerView)
        miniCard.addView(playerView, LinearLayout.LayoutParams(dp(112), dp(64)))
        playerView.useController = false
        val miniInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val miniTitle = TextView(this).apply {
            text = "Şimdi oynatılıyor"
            textSize = 15f
            setTextColor(white)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val miniSubtitle = TextView(this).apply {
            text = "Yayın devam ediyor"
            textSize = 11f
            setTextColor(muted)
            maxLines = 1
        }
        miniInfo.addView(miniTitle)
        miniInfo.addView(miniSubtitle)
        miniCard.addView(miniInfo, LinearLayout.LayoutParams(0, dp(48), 1f))
        val miniPlay = Button(this).apply {
            text = "Ⅱ"
            isAllCaps = false
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener {
                mediaController?.let { controller ->
                    if (controller.isPlaying) controller.pause() else controller.play()
                    refreshHomeMiniPlayer()
                }
            }
        }
        miniCard.addView(miniPlay, LinearLayout.LayoutParams(dp(54), dp(46)))
        miniPlayerCard = miniCard
        miniPlayerTitle = miniTitle
        miniPlayerSubtitle = miniSubtitle
        miniPlayerPlayButton = miniPlay
        homeDashboard.addView(miniCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })
        val homeScroll = ScrollView(this).apply {
            isFillViewport = true
            addView(homeDashboard)
        }
        miniCard.setOnClickListener {
            movePlayerViewToMain()
            homeScroll.visibility = View.GONE
            contentScreen.visibility = View.VISIBLE
            refreshHomeMiniPlayer()
        }
        val backHomeButton = Button(this).apply {
            text = "🏠 ANA MENÜYE DÖN"
            setTextColor(white)
            setBackgroundColor(Color.rgb(20, 116, 128))
            setOnClickListener {
                // Return to the dedicated Albatros launcher screen instead of exposing
                // MainActivity's legacy duplicate dashboard.
                finish()
            }
        }
        controls.addView(backHomeButton, 2)
        val brandPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(18), dp(18), dp(16))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(17, 61, 82), Color.rgb(10, 31, 55))
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(1), Color.rgb(42, 116, 132))
            }
        }
        val brand = TextView(this).apply {
            text = "ALBATROS"
            textSize = 31f
            setTextColor(white)
            gravity = Gravity.CENTER
            letterSpacing = 0.16f
            typeface = android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD)
        }
        val brandLine = TextView(this).apply {
            text = "BİRLİKTE YOLDA"
            textSize = 10f
            setTextColor(turquoise)
            gravity = Gravity.CENTER
            letterSpacing = 0.24f
            setPadding(0, dp(4), 0, dp(10))
        }
        val greeting = TextView(this).apply {
            text = "Hoş geldin!"
            textSize = 19f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val greetingDetail = TextView(this).apply {
            text = "Eğlence, müzik ve yol arkadaşın."
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        brandPanel.addView(brand)
        brandPanel.addView(brandLine)
        brandPanel.addView(greeting)
        brandPanel.addView(greetingDetail)
        homeDashboard.addView(brandPanel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) })

        val sectionHeading = TextView(this).apply {
            text = "NE YAPMAK İSTERSİN?"
            textSize = 12f
            setTextColor(turquoise)
            letterSpacing = 0.12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(dp(3), dp(2), 0, dp(10))
        }
        homeDashboard.addView(sectionHeading)

        fun homeTile(label: String, color: Int, action: () -> Unit): FrameLayout =
            FrameLayout(this).apply {
                isClickable = true
                isFocusable = true
                contentDescription = label.replace("\n", " ")
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    intArrayOf(color, Color.rgb(17, 39, 61))
                ).apply {
                    cornerRadius = dp(20).toFloat()
                    setStroke(dp(1), Color.rgb(69, 111, 132))
                }
                val parts = label.split("\n", limit = 2)
                val content = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(15), dp(12), dp(12), dp(11))
                }
                content.addView(TextView(this@MainActivity).apply {
                    text = parts.firstOrNull().orEmpty()
                    textSize = 32f
                    gravity = Gravity.START
                    setTextColor(white)
                }, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(43)
                ))
                content.addView(TextView(this@MainActivity).apply {
                    text = parts.getOrNull(1) ?: parts.firstOrNull().orEmpty()
                    textSize = 13f
                    setTextColor(white)
                    typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                    maxLines = 2
                    setPadding(0, dp(3), 0, 0)
                })
                content.addView(TextView(this@MainActivity).apply {
                    text = "KEŞFET  ›"
                    textSize = 9f
                    letterSpacing = 0.10f
                    setTextColor(turquoise)
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    setPadding(0, dp(5), 0, 0)
                })
                addView(content, FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
                ))
                setOnClickListener { action() }
            }
        fun openMediaHub(radio: Boolean = false) {
            movePlayerViewToMain()
            homeScroll.visibility = View.GONE
            contentScreen.visibility = View.VISIBLE
            controlsScroll.visibility = View.GONE
            status.text = if (allEntries.isEmpty()) {
                "Henüz yayın listesi yüklenmemiş. Dosyadan M3U/M3U8 aç veya internet bağlantısı ekle."
            } else {
                "${allEntries.size} yayın hazır."
            }
            radioOnly = radio
            musicOnly = false
            musicModeButton.visibility = if (radio) View.VISIBLE else View.GONE
            musicModeButton.text = "🎵 MÜZİK PARÇALARINI GÖSTER"
            mediaSectionTitle.text = if (radio) "RADYO İSTASYONLARI" else "CANLI TV"
            updateMediaModeVisuals()
            searchInput.hint = if (radio) "Radyo istasyonu veya kategori ara" else "Kanal, kategori veya TVG kimliği ara"
            searchInput.visibility = View.VISIBLE
            clearSearchButton.visibility = View.VISIBLE
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                .putBoolean(KEY_RADIO_ONLY, radioOnly).apply()
            radioButton.text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
            renderEntries(searchInput.text.toString())
        }
        val tileRows = listOf(
            listOf(
                homeTile("📺\nCANLI TV", Color.rgb(25, 82, 105)) { openMediaHub(false) },
                homeTile("📱\nTELEFON EKRAN YANSITMA", Color.rgb(55, 62, 103)) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Telefon ekranını yansıt")
                        .setMessage("Ekran yansıtma için telefonun ve alıcı ekranın aynı Wi-Fi ağına bağlı olmalı. Android cihazında Hızlı Ayarlar bölümünden Ekran Yayını / Kablosuz Ekran özelliğini aç. Kullanılabilir alıcılar cihazının desteklediği protokole göre gösterilir.")
                        .setPositiveButton("KABLOSUZ EKRAN AYARLARI") { _, _ ->
                            val intents = listOf(
                                "android.settings.CAST_SETTINGS",
                                "android.settings.WIFI_DISPLAY_SETTINGS"
                            )
                            val launched = intents.any { action ->
                                runCatching { startActivity(Intent(action)); true }.getOrDefault(false)
                            }
                            if (!launched) Toast.makeText(this@MainActivity,
                                "Bu cihazda kablosuz ekran ayarı bulunamadı. Hızlı Ayarlar'dan Ekran Yayını'nı aç.", Toast.LENGTH_LONG).show()
                        }
                        .setNegativeButton("KAPAT", null)
                        .show()
                }
            ),
            listOf(
                homeTile("🎵\nMÜZİK & RADYO", Color.rgb(36, 82, 62)) { openMediaHub(true) },
                homeTile("▶️\nYOUTUBE", Color.rgb(145, 42, 42)) {
                    openAlbatrosYouTube()
                }
            ),
            listOf(
                homeTile("🧭\nNAVİGASYON", Color.rgb(31, 83, 105)) {
                    startActivity(Intent(this@MainActivity, MapActivity::class.java))
                },
                homeTile("🌤️\nHAVA DURUMU", Color.rgb(95, 75, 43)) { requestCurrentLocationWeather() }
            ),
            listOf(
                homeTile("🌐\nİNTERNET", Color.rgb(50, 62, 91)) {
                    startActivity(Intent(this@MainActivity, WebBrowserActivity::class.java))
                },
                homeTile("🎙️\nMOLA ASİSTAN", Color.rgb(32, 91, 83)) { confirmParkedAndStartVoiceCommand() }
            )
        )
        tileRows.forEach { row ->
            val tileRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 2f
            }
            row.forEach { tile ->
                tileRow.addView(tile, LinearLayout.LayoutParams(0, dp(126), 1f).apply {
                    if (tileRow.childCount > 0) marginStart = dp(8)
                    bottomMargin = dp(8)
                })
            }
            homeDashboard.addView(tileRow)
        }
        val settingsTile = homeTile("⚙️  TÜM AYARLAR VE TV LİSTESİ", Color.rgb(48, 71, 105)) {
            openMediaHub(false)
        }
        homeDashboard.addView(settingsTile, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(58)
        ))
        val footer = TextView(this).apply {
            text = "🇹🇷  ALBATROS BİRLİKTE"
            textSize = 13f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(4))
        }
        homeDashboard.addView(footer)
        homeNavigationAction = {
            movePlayerViewToMini()
            contentScreen.visibility = View.GONE
            homeScroll.visibility = View.VISIBLE
        }
        // Route every launcher shortcut through the same media-hub setup used by
        // the dashboard tiles. This keeps TV/radio title, filters, search and list
        // state in sync instead of revealing a half-configured second dashboard.
        mediaNavigationAction = {
            openMediaHub(radioOnly)
        }
        root.addView(homeScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(contentScreen, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Android 15+ enforces edge-to-edge. Keep the entire app content clear of
        // status/navigation bars and display cutouts without changing the layout's base padding.
        val basePaddingLeft = root.paddingLeft
        val basePaddingTop = root.paddingTop
        val basePaddingRight = root.paddingRight
        val basePaddingBottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { view, windowInsets ->
            // Android 15+ enforces edge-to-edge for apps targeting API 35 or newer.
            // Older versions already fit the content around system bars by default.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val bars = windowInsets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(
                    basePaddingLeft + bars.left,
                    basePaddingTop + bars.top,
                    basePaddingRight + bars.right,
                    basePaddingBottom + bars.bottom
                )
            }
            windowInsets
        }
        setContentView(root)
        if (voiceOnlyLaunch) {
            // Keep the host layout out of sight; only the floating microphone dialog is visible.
            voiceOnlyRoot = root
            root.visibility = View.INVISIBLE
        }
        preserveSearchOnNextPlaylistLoad = savedInstanceState != null
        if (savedInstanceState != null) {
            searchInput.setText(savedInstanceState.getString(STATE_SEARCH_QUERY).orEmpty())
        }
        requestMediaNotificationPermission()
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        favoriteIds.addAll(preferences.getStringSet(KEY_FAVORITE_IDS, emptySet()) ?: emptySet())
        collapsedGroups.addAll(preferences.getStringSet(KEY_COLLAPSED_GROUPS, emptySet()) ?: emptySet())
        hiddenChannelIds.addAll(preferences.getStringSet(KEY_HIDDEN_CHANNEL_IDS, emptySet()) ?: emptySet())
        hiddenGroupNames.addAll(preferences.getStringSet(KEY_HIDDEN_GROUP_NAMES, emptySet()) ?: emptySet())
        favoritesOnly = preferences.getBoolean(KEY_FAVORITE_IDS_ONLY, false)
        radioOnly = preferences.getBoolean(KEY_RADIO_ONLY, false)
        hideDuplicateStreams = preferences.getBoolean(KEY_HIDE_DUPLICATES, false)
        selectedCategory = preferences.getString(KEY_SELECTED_CATEGORY, null)
        selectedContentType = runCatching { XtreamContentType.valueOf(preferences.getString(KEY_XTREAM_CONTENT_TYPE, XtreamContentType.ALL.name) ?: XtreamContentType.ALL.name) }.getOrDefault(XtreamContentType.ALL)
        updateContentTypeButtonLabel()
        favoritesButton.text = if (favoritesOnly) "★ TÜM KANALLARI GÖSTER" else "★ FAVORİLERİ GÖSTER"
        radioButton.text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
        updateDuplicatesButtonLabel()
        updateCategoryButtonLabel()
        shuffleEnabled = preferences.getBoolean(KEY_SHUFFLE, false)
        repeatMode = RepeatPlaybackMode.normalize(
            preferences.getInt(KEY_REPEAT_MODE, if (preferences.getBoolean(KEY_REPEAT, false)) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF)
        )
        alphabeticalSort = preferences.getBoolean(KEY_SORT_ALPHABETICAL, false)
        compactView = preferences.getBoolean(KEY_COMPACT_VIEW, false)
        shuffleButton.text = if (shuffleEnabled) "KARIŞTIR: AÇIK" else "KARIŞTIR: KAPALI"
        repeatButton.text = repeatModeLabel(repeatMode)
        updateSortButtonLabel()
        updateViewButtonLabel()
        speedLimitEnabled = preferences.getBoolean(KEY_SPEED_LIMIT_ENABLED, false)
        voiceAssistantEnabled = preferences.getBoolean(KEY_VOICE_ASSISTANT_ENABLED, true)
        updateVoiceAssistantButtonLabel()
        updateRadarWarningButtonLabel()
        speedLimitKmh = SpeedLimitTrigger.normalizeLimitKmh(
            preferences.getInt(KEY_SPEED_LIMIT_KMH, SpeedLimitTrigger.DEFAULT_LIMIT_KMH)
        )
        updateSpeedLimitButtonLabel()
        refreshSleepTimer()
        initializePlayer()
        restoreLastPlaylist()
        restoreCachedEpgGuide()
        handleIncomingIntent(intent)
        handleSteeringAssistantIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_SEARCH_QUERY, searchInput.text.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        seriesLoadGeneration++
        mainHandler.removeCallbacks(sleepTimerTick)
        mediaController?.let { controller ->
            playerListener?.let(controller::removeListener)
        }
        playerListener = null
        weatherSpeechController?.shutdown()
        weatherSpeechController = null
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
        hideVoiceListeningOverlay()
        voiceListeningDialog = null
        voiceListeningMessage = null
        voicePromptTts?.stop()
        voicePromptTts?.shutdown()
        voicePromptTts = null
        if (::playerView.isInitialized) playerView.player = null
        audioVisualizer?.setPlaying(false)
        audioVisualizer = null

        // Release only this Activity's controller connection; the playback service can keep playing.
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        mediaController = null
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()

        val notificationPermissionMissing =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (notificationPermissionMissing) {
            val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            if (preferences.getBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, false)) {
                preferences.edit().putBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, false).apply()
                if (::steeringWheelButton.isInitialized) {
                    steeringWheelButton.text = "🚗 DİREKSİYON TUŞU: KAPALI"
                }
                status.text = "Bildirim izni kaldırıldığı için direksiyon tuşu kısayolu kapatıldı."
            }
            if (!speedLimitEnabled) return
            speedLimitEnabled = false
            preferences.edit().putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
            stopSpeedMonitoring()
            updateSpeedLimitButtonLabel()
            status.text = "Bildirim izni kaldırıldığı için hız uyarısı kapatıldı. İzni yeniden verip özelliği açabilirsin."
            return
        }
        if (!speedLimitEnabled) return
        startSpeedMonitoring()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSteeringAssistantIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        if (incoming.hasExtra(EXTRA_OPEN_RADIO_MODE)) {
            radioOnly = incoming.getBooleanExtra(EXTRA_OPEN_RADIO_MODE, false)
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                .putBoolean(KEY_RADIO_ONLY, radioOnly).apply()
            if (::radioButton.isInitialized) {
                radioButton.text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
            }
            renderEntries(searchInput.text.toString())
        }
        if (incoming.getBooleanExtra(EXTRA_OPEN_MEDIA_SCREEN, false)) {
            mediaNavigationAction?.invoke()
        }
        when (incoming.action) {
            Intent.ACTION_SEND_MULTIPLE -> {
                val extraUris = incoming.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                val clipUris = incoming.clipData?.let { clip ->
                    (0 until clip.itemCount).mapNotNull { index -> clip.getItemAt(index).uri }
                }.orEmpty()
                val sharedUris = (extraUris + clipUris).distinct()
                if (sharedUris.isNotEmpty()) {
                    if (sharedUris.size == 1) {
                        loadSharedPlaylistUri(sharedUris.first(), incoming.flags)
                    } else {
                        loadSharedPlaylistUris(sharedUris)
                    }
                } else {
                    status.text = "Paylaşılan dosya listesi bulunamadı."
                }
            }
            Intent.ACTION_SEND -> {
                val sharedUri = incoming.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                    ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                if (sharedUri != null) {
                    loadSharedPlaylistUri(sharedUri, incoming.flags)
                    return
                }
                val sharedUrl = SharedUrlParser.extract(
                    incoming.getStringExtra(Intent.EXTRA_TEXT),
                    incoming.getStringExtra(Intent.EXTRA_SUBJECT)
                )
                if (sharedUrl != null) {
                    downloadPlaylist(sharedUrl)
                } else {
                    status.text = "Paylaşılan metinde HTTP veya HTTPS liste bağlantısı bulunamadı."
                }
            }
            Intent.ACTION_VIEW -> {
                val sharedUri = incoming.data
                    ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    ?: return
                when (sharedUri.scheme?.lowercase()) {
                    "http", "https" -> downloadPlaylist(sharedUri.toString())
                    "content", "file" -> loadSharedPlaylistUri(sharedUri, incoming.flags)
                }
            }
        }
    }

    private fun loadSharedPlaylistUri(uri: Uri, intentFlags: Int) {
        val readFlags = intentFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        var persisted = false
        if (readFlags != 0 && intentFlags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0) {
            try {
                contentResolver.takePersistableUriPermission(uri, readFlags)
                persisted = true
            } catch (_: SecurityException) {
                // Shared content providers commonly grant temporary access only.
            }
        }
        loadPlaylist(uri, rememberForRefresh = persisted)
    }

    private fun loadSharedPlaylistUris(uris: List<Uri>) {
        if (uris.size > MAX_SHARED_PLAYLISTS) {
            status.text = "En fazla $MAX_SHARED_PLAYLISTS liste aynı anda içe aktarılabilir."
            return
        }
        val loadGeneration = ++playlistLoadGeneration
        status.text = "${uris.size} paylaşılan liste okunuyor…"
        // A combined import is session-only: individual provider grants may be temporary.
        Thread {
            try {
                var totalBytes = 0
                val combinedEntries = mutableListOf<M3uEntry>()
                uris.forEach { uri ->
                    val content = contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            totalBytes += count
                            if (totalBytes > MAX_PLAYLIST_BYTES) {
                                error("Birleşik listeler toplam 8 MB sınırını aşıyor.")
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toString(Charsets.UTF_8.name())
                    } ?: error("Paylaşılan dosyalardan biri okunamadı.")
                    combinedEntries += M3uParser.parse(content)
                }
                if (combinedEntries.isEmpty()) {
                    error("Paylaşılan dosyalarda okunabilir M3U kanalı bulunamadı.")
                }
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    // Clear the previous refresh source only after every shared file was read successfully.
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .remove(KEY_LAST_PLAYLIST)
                        .remove(KEY_LAST_PLAYLIST_URL)
                        .apply()
                    showM3uEntries(combinedEntries)
                    status.text = "${uris.size} dosyadan ${combinedEntries.size} kanal birleştirildi. Bu birleşik liste oturum boyunca kullanılacak."
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    // Keep the currently loaded playlist visible when a shared import fails.
                    status.text = "Paylaşılan listeler açılamadı: ${error.localizedMessage ?: "Bilinmeyen hata"}"
                    Toast.makeText(this, "Paylaşılan M3U dosyaları okunamadı.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showManufacturerBackgroundPlaybackHelp() {
        val guidance = OemCompatibility.guidanceFor(
            listOf(Build.MANUFACTURER, Build.BRAND, Build.MODEL).joinToString(" ")
        )
        val message = buildString {
            append(guidance.summary)
            append("\n\n")
            guidance.steps.forEachIndexed { index, step ->
                append(index + 1).append(". ").append(step)
                if (index != guidance.steps.lastIndex) append("\n")
            }
            append("\n\n")
            append("Not: Menü adları yazılım sürümüne göre değişebilir. Bu ayarlar üretici pil yönetiminin oynatmayı durdurma riskini azaltır; kesin garanti vermez.")
        }
        AlertDialog.Builder(this)
            .setTitle(guidance.title)
            .setMessage(message)
            .setPositiveButton("UYGULAMA AYARLARINI AÇ") { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun openNotificationSettings() {
        val notificationIntent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(notificationIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            })
        }
    }

    private fun requestMediaNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return

        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        if (preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, false)) return
        preferences.edit().putBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, true).apply()
        requestPermissions(
            arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_POST_NOTIFICATIONS
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_VOICE_AUDIO_PERMISSION) {
            if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startVoiceRecognition()
            } else {
                status.text = "Mikrofon izni verilmedi. Sesli komut için uygulama ayarlarından mikrofon iznini aç."
            }
            return
        }
        if (requestCode == REQUEST_SPEED_LOCATION) {
            val fineGranted = grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (fineGranted && speedLimitEnabled) {
                startSpeedMonitoring()
            } else {
                speedLimitEnabled = false
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
                updateSpeedLimitButtonLabel()
                stopSpeedMonitoring()
                status.text = "Konum izni verilmedi; ${speedLimitKmh} km/sa hız uyarısı kapalı kaldı."
            }
        } else if (requestCode == REQUEST_SPEED_NOTIFICATIONS) {
            if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED && speedLimitEnabled) {
                startSpeedMonitoring()
            } else {
                speedLimitEnabled = false
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
                updateSpeedLimitButtonLabel()
                stopSpeedMonitoring()
                status.text = "Hız uyarısı için bildirim izni gerekli; özellik kapalı bırakıldı. İzni ayarlardan açıp yeniden deneyebilirsin."
            }
        } else if (requestCode == REQUEST_WEATHER_LOCATION) {
            val granted = grantResults.any {
                it == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            if (granted) requestCurrentLocationWeather()
            else status.text = "Hava durumu için konum izni gerekli."
        } else if (requestCode == REQUEST_STEERING_NOTIFICATIONS) {
            val granted = grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (granted) {
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_STEERING_WHEEL_SHORTCUT_ENABLED, true).apply()
                if (::steeringWheelButton.isInitialized) steeringWheelButton.text = "🚗 DİREKSİYON TUŞU: AÇIK"
                status.text = "Bildirim izni verildi; direksiyon tuşu kısayolu açıldı. Aracı park halinde test et."
            } else {
                status.text = "Bildirim izni verilmedi; direksiyon tuşu kısayolu kapalı kaldı."
            }
        } else if (requestCode == REQUEST_POST_NOTIFICATIONS) {
            status.text = if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                "Bildirim izni verildi; medya kontrolleri bildirim alanında gösterilebilir."
            } else {
                "Bildirim izni verilmedi. Oynatma çalışır; bildirim kontrolleri görünmeyebilir."
            }
        }
    }

    private fun showSpeedLimitSettings() {
        val picker = NumberPicker(this).apply {
            minValue = SpeedLimitTrigger.MIN_LIMIT_KMH
            maxValue = SpeedLimitTrigger.MAX_LIMIT_KMH
            value = speedLimitKmh
            wrapSelectorWheel = false
            contentDescription = "Hız uyarısı eşiği, kilometre/saat"
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(TextView(this@MainActivity).apply {
                text = "Uyarı eşiği (km/sa)"
                setTextColor(Color.DKGRAY)
                textSize = 16f
                gravity = Gravity.CENTER
            })
            addView(picker, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        AlertDialog.Builder(this)
            .setTitle("Hız uyarısı ayarı")
            .setView(content)
            .setPositiveButton("KAYDET") { _, _ ->
                speedLimitKmh = SpeedLimitTrigger.normalizeLimitKmh(picker.value)
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putInt(KEY_SPEED_LIMIT_KMH, speedLimitKmh).apply()
                updateSpeedLimitButtonLabel()
                status.text = "Hız uyarısı eşiği ${speedLimitKmh} km/sa olarak kaydedildi."
            }
            .setNegativeButton("İPTAL", null)
            .show()
    }

    private fun toggleSpeedLimitWarning() {
        if (speedLimitEnabled) {
            speedLimitEnabled = false
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                .putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
            stopSpeedMonitoring()
            updateSpeedLimitButtonLabel()
            status.text = "${speedLimitKmh} km/sa hız uyarısı kapatıldı."
            return
        }
        AlertDialog.Builder(this)
            .setTitle("${speedLimitKmh} km/sa hız uyarısı")
            .setMessage("Bu özellik GPS hız bilgisini kullanarak ${speedLimitKmh} km/sa seviyesinde uyarı verir. GPS ölçümü gecikebilir veya hatalı olabilir; trafik kurallarına ve yol işaretlerine her zaman uyun. Bu özelliği kullanmanın ve sürüş kararlarının sorumluluğu size aittir. Kabul ediyor musunuz?")
            .setPositiveButton("EVET, KABUL EDİYORUM") { _, _ ->
                speedLimitEnabled = true
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_SPEED_LIMIT_ENABLED, true).apply()
                updateSpeedLimitButtonLabel()
                enableSpeedWarningWithRequiredPermissions()
            }
            .setNegativeButton("HAYIR, KAPALI KALSIN") { _, _ ->
                speedLimitEnabled = false
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
                stopSpeedMonitoring()
                updateSpeedLimitButtonLabel()
                status.text = "100 km/sa hız uyarısı kapalı bırakıldı."
            }
            .show()
    }

    private fun updateSpeedLimitButtonLabel() {
        speedLimitButton.text = "${speedLimitKmh} KM/SA HIZ UYARISI: ${if (speedLimitEnabled) "AÇIK" else "KAPALI"}"
    }

    private fun updateRadarWarningButtonLabel() {
        radarWarningButton.text = "YOL ÇALIŞMASI SESLİ UYARILARI"
    }

    private fun updateVoiceAssistantButtonLabel() {
        voiceAssistantButton.text = "SÜRÜŞ ASİSTANI SESLİ UYARI: ${if (voiceAssistantEnabled) "AÇIK" else "KAPALI"}"
    }

    private fun enableSpeedWarningWithRequiredPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                REQUEST_SPEED_NOTIFICATIONS
            )
            status.text = "Hız uyarısı için bildirim izni bekleniyor…"
            return
        }
        startSpeedMonitoring()
    }

    private fun startSpeedMonitoring() {
        if (!speedLimitEnabled) return
        val fineGranted = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!fineGranted) {
            requestPermissions(
                arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
                REQUEST_SPEED_LOCATION
            )
            return
        }
        val serviceIntent = Intent(this, SpeedMonitorService::class.java)
            .setAction(SpeedMonitorService.ACTION_START)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            status.text = "${speedLimitKmh} km/sa hız uyarısı etkin. Arka plan ve Android Auto için servis başlatıldı."
        } catch (error: Exception) {
            speedLimitEnabled = false
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                .putBoolean(KEY_SPEED_LIMIT_ENABLED, false).apply()
            stopSpeedMonitoring()
            updateSpeedLimitButtonLabel()
            status.text = "Hız uyarısı servisi başlatılamadı; özellik kapalı bırakıldı: ${error.localizedMessage ?: "bilinmeyen hata"}"
        }
    }

    private fun stopSpeedMonitoring() {
        stopService(Intent(this, SpeedMonitorService::class.java))
    }

    private fun repeatModeLabel(mode: Int): String = RepeatPlaybackMode.label(mode)

    private fun initializePlayer() {
        val token = SessionToken(this, ComponentName(this, AlbatrosPlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync().also { future ->
            future.addListener({
                val controller = try {
                    future.get()
                } catch (error: Exception) {
                    if (isFinishing || isDestroyed || controllerFuture !== future) return@addListener
                    status.text = "Arka plan oynatıcısı başlatılamadı: ${error.localizedMessage ?: "Bağlantı hatası"}"
                    return@addListener
                }
                if (isFinishing || isDestroyed || controllerFuture !== future) return@addListener
                mediaController = controller
                if (sleepTimerExpiredPending) {
                    sleepTimerExpiredPending = false
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .remove(KEY_SLEEP_TIMER_DEADLINE).apply()
                    notifyRetryBudgetReset()
                    controller.stop()
                    status.text = "Uyku zamanlayıcısı oynatmayı durdurdu."
                }
                // If Android Auto (or another media controller) already owns an active item,
                // adopt its live modes instead of overwriting them with stale phone preferences.
                if (controller.currentMediaItem == null || pendingEntry != null) {
                    controller.shuffleModeEnabled = shuffleEnabled
                    controller.repeatMode = repeatMode
                } else {
                    shuffleEnabled = controller.shuffleModeEnabled
                    repeatMode = RepeatPlaybackMode.normalize(controller.repeatMode)
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .putBoolean(KEY_SHUFFLE, shuffleEnabled)
                        .putInt(KEY_REPEAT_MODE, repeatMode)
                        .putBoolean(KEY_REPEAT, repeatMode != Player.REPEAT_MODE_OFF)
                        .apply()
                    shuffleButton.text = if (shuffleEnabled) "KARIŞTIR: AÇIK" else "KARIŞTIR: KAPALI"
                    repeatButton.text = repeatModeLabel(repeatMode)
                }
                playerView.player = controller
                refreshHomeMiniPlayer()
                val listener = object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        status.text = "Yayın hatası: ${error.errorCodeName}. Arka planda yeniden denenecek."
                    }
                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        shuffleEnabled = shuffleModeEnabled
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putBoolean(KEY_SHUFFLE, shuffleEnabled)
                            .apply()
                        shuffleButton.text = if (shuffleEnabled) "KARIŞTIR: AÇIK" else "KARIŞTIR: KAPALI"
                    }
                    override fun onRepeatModeChanged(repeatMode: Int) {
                        this@MainActivity.repeatMode = repeatMode
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putInt(KEY_REPEAT_MODE, repeatMode)
                            .putBoolean(KEY_REPEAT, repeatMode != Player.REPEAT_MODE_OFF)
                            .apply()
                        repeatButton.text = repeatModeLabel(repeatMode)
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        audioVisualizer?.setPlaying(isPlaying && radioOnly)
                        playPauseButton.text = if (isPlaying) "Ⅱ DURAKLAT" else "▶ OYNAT"
                        refreshHomeMiniPlayer()
                        if (isPlaying) {
                            selectedEntry?.let(::rememberRecentChannel)
                            status.text = "Şimdi oynatılıyor: ${selectedEntry?.name ?: "Medya"}"
                        }
                    }
                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        audioVisualizer?.setPlaying(controller.isPlaying && radioOnly)
                        playPauseButton.text = if (playWhenReady) "Ⅱ DURAKLAT" else "▶ OYNAT"
                    }
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> status.text = "Yayın yükleniyor…"
                            Player.STATE_READY -> {
                                if (controller.playWhenReady && !controller.isPlaying) {
                                    status.text = "Yayın hazır; oynatma başlatılıyor…"
                                }
                            }
                            Player.STATE_ENDED -> status.text = "Yayın sona erdi."
                        }
                    }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val currentUrl = mediaItem?.localConfiguration?.uri?.toString() ?: return
                        val currentEntry = PlaybackQueue.resolveCurrentEntry(
                            activePlaybackQueue,
                            allEntries,
                            controller.currentMediaItemIndex,
                            currentUrl,
                            mediaItem.mediaMetadata.title?.toString(),
                            mediaItem.mediaId
                        )
                        if (currentEntry != null) {
                            selectedEntry = currentEntry
                            if (controller.isPlaying) rememberRecentChannel(currentEntry)
                            updateSelectedRowHighlight()
                            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                                .putString(KEY_LAST_CHANNEL_URL, currentEntry.url)
                                .putString(KEY_LAST_CHANNEL_NAME, currentEntry.name)
                                .apply()
                            status.text = "Şimdi oynatılıyor: ${currentEntry.name}"
                            refreshHomeMiniPlayer()
                        }
                    }
                }
                playerListener = listener
                controller.addListener(listener)
                if (pendingEntry == null) syncCurrentPlayback(controller)
                pendingEntry?.let { queued ->
                    pendingEntry = null
                    playEntry(queued)
                }
            }, java.util.concurrent.Executor { command -> runOnUiThread(command) })
        }
    }

    /** Reflects an item already playing in the shared MediaSession (for example from Android Auto). */
    private fun syncCurrentPlayback(controller: MediaController) {
        val mediaItem = controller.currentMediaItem ?: return
        val currentUrl = mediaItem.localConfiguration?.uri?.toString() ?: return
        val currentEntry = PlaybackQueue.resolveCurrentEntry(
            activePlaybackQueue,
            allEntries,
            controller.currentMediaItemIndex,
            currentUrl,
            mediaItem.mediaMetadata.title?.toString(),
            mediaItem.mediaId
        ) ?: return

        if (activePlaybackQueue.isEmpty()) activePlaybackQueue = allEntries
        selectedEntry = currentEntry
        refreshHomeMiniPlayer()
        if (controller.isPlaying) rememberRecentChannel(currentEntry)
        updateSelectedRowHighlight()
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_LAST_CHANNEL_URL, currentEntry.url)
            .putString(KEY_LAST_CHANNEL_NAME, currentEntry.name)
            .apply()
        status.text = if (controller.isPlaying || controller.playWhenReady) {
            "Şimdi oynatılıyor: ${currentEntry.name}"
        } else {
            "Seçili kanal: ${currentEntry.name}"
        }
        playPauseButton.text = if (controller.isPlaying || controller.playWhenReady) "Ⅱ DURAKLAT" else "▶ OYNAT"
    }

    private fun showSleepTimerDialog() {
        val options = arrayOf("15 dakika", "30 dakika", "45 dakika", "1 saat", "1 saat 30 dakika", "2 saat", "Zamanlayıcıyı kapat")
        val minutes = intArrayOf(15, 30, 45, 60, 90, 120)
        AlertDialog.Builder(this)
            .setTitle("Uyku zamanlayıcısı")
            .setItems(options) { _, which ->
                if (which == options.lastIndex) {
                    sleepTimerDeadlineMs = 0L
                    sleepTimerExpiredPending = false
                    notifyRetryBudgetReset()
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().remove(KEY_SLEEP_TIMER_DEADLINE).apply()
                    notifySleepTimerChanged()
                    mainHandler.removeCallbacks(sleepTimerTick)
                    sleepTimerButton.text = "UYKU ZAMANLAYICI"
                    status.text = "Uyku zamanlayıcısı kapatıldı."
                } else {
                    sleepTimerDeadlineMs = System.currentTimeMillis() + minutes[which] * 60_000L
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .putLong(KEY_SLEEP_TIMER_DEADLINE, sleepTimerDeadlineMs).apply()
                    notifySleepTimerChanged()
                    refreshSleepTimer()
                    status.text = "${minutes[which]} dakika sonra oynatma durdurulacak."
                }
            }
            .setNegativeButton("VAZGEÇ", null)
            .show()
    }

    private fun notifySleepTimerChanged() {
        sendBroadcast(
            Intent(ALBATROS_ACTION_SLEEP_TIMER_UPDATED)
                .setPackage(packageName)
        )
    }

    private fun refreshSleepTimer() {
        mainHandler.removeCallbacks(sleepTimerTick)
        sleepTimerDeadlineMs = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getLong(KEY_SLEEP_TIMER_DEADLINE, 0L)
        if (sleepTimerDeadlineMs > 0L) mainHandler.post(sleepTimerTick)
        else sleepTimerButton.text = "UYKU ZAMANLAYICI"
    }

    private fun togglePlayback() {
        val controller = mediaController
        if (controller == null) {
            status.text = "Oynatıcı henüz hazır değil."
            return
        }
        if (controller.currentMediaItem == null) {
            selectedEntry?.let { playEntry(it) } ?: run { status.text = "Önce bir kanal seç." }
            return
        }
        if (controller.isPlaying || controller.playWhenReady) {
            controller.pause()
            playPauseButton.text = "▶ OYNAT"
            status.text = "Oynatma duraklatıldı."
        } else {
            controller.play()
            playPauseButton.text = "Ⅱ DURAKLAT"
            status.text = "Yayın devam ettiriliyor…"
        }
    }

    private fun skipToPreviousChannel() {
        val controller = mediaController
        if (controller == null || controller.currentMediaItem == null) {
            status.text = "Önce bir kanal başlat."
            return
        }
        if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            status.text = "Çalma listesinin ilk kanalındasın."
        }
    }

    private fun skipToNextChannel() {
        val controller = mediaController
        if (controller == null || controller.currentMediaItem == null) {
            status.text = "Önce bir kanal başlat."
            return
        }
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (RepeatPlaybackNavigation.shouldWrapToFirst(repeatMode, controller.mediaItemCount)) {
            controller.seekToDefaultPosition(0)
        } else {
            status.text = "Çalma listesinin son kanalındasın."
        }
    }

    private fun retryCurrentPlayback() {
        notifyRetryBudgetReset()
        val controller = mediaController
        if (controller == null) {
            status.text = "Oynatıcı henüz hazır değil."
            return
        }
        if (controller.currentMediaItem == null) {
            val entry = selectedEntry
            if (entry == null) {
                status.text = "Önce bir kanal seç."
                return
            }
            playEntry(entry)
            return
        }
        status.text = "Yayın yeniden bağlanıyor…"
        try {
            controller.seekToDefaultPosition()
            controller.prepare()
            controller.play()
        } catch (error: Exception) {
            status.text = "Yeniden bağlanılamadı: " + (error.localizedMessage ?: "Bilinmeyen hata")
        }
    }

    private fun notifyRetryBudgetReset() {
        sendBroadcast(
            Intent(ALBATROS_ACTION_RETRY_RESET).setPackage(packageName)
        )
    }

    private fun movePlayerViewToMini() {
        val target = miniPlayerContainer ?: return
        (playerView.parent as? android.view.ViewGroup)?.removeView(playerView)
        target.addView(playerView, 0, LinearLayout.LayoutParams(dp(112), dp(64)))
        playerView.useController = false
        playerView.visibility = if (radioOnly) View.GONE else View.VISIBLE
    }

    private fun movePlayerViewToMain() {
        val target = playerCardContainer ?: return
        (playerView.parent as? android.view.ViewGroup)?.removeView(playerView)
        target.addView(playerView, 0, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(204)
        ))
        playerView.useController = true
        playerView.visibility = View.VISIBLE
    }

    private fun refreshHomeMiniPlayer() {
        val controller = mediaController
        val item = controller?.currentMediaItem
        val card = miniPlayerCard ?: return
        if (item == null) {
            card.visibility = View.GONE
            return
        }
        val name = selectedEntry?.name
            ?: item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
            ?: "Medya yayını"
        miniPlayerTitle?.text = name
        miniPlayerSubtitle?.text = if (controller.isPlaying) "● Şimdi çalıyor · Devam etmek için dokun" else "Ⅱ Duraklatıldı · Devam etmek için dokun"
        miniPlayerPlayButton?.text = if (controller.isPlaying) "Ⅱ" else "▶"
        playerView.useController = false
        playerView.visibility = if (radioOnly) View.GONE else View.VISIBLE
        card.visibility = View.VISIBLE
    }

    private fun normalizeVideoResizeMode(mode: Int): Int = when (mode) {
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }

    private fun setVideoResizeMode(mode: Int, label: String) {
        videoResizeMode = normalizeVideoResizeMode(mode)
        if (::playerView.isInitialized) playerView.resizeMode = videoResizeMode
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putInt(KEY_VIDEO_RESIZE_MODE, videoResizeMode).apply()
        if (::status.isInitialized) status.text = "TV görüntüsü: $label"
    }

    private fun playEntry(entry: M3uEntry) {
        if (entry.attributes["xtream-type"] == "series") {
            showSeriesSeasons(entry)
            return
        }
        seriesLoadGeneration++ // A different selection supersedes any pending season request.
        if (::playerView.isInitialized) {
            playerView.visibility = View.VISIBLE
            videoScaleControls.visibility = View.VISIBLE
        }
        val player = mediaController
        if (player == null) {
            pendingEntry = entry
            status.text = "Oynatıcı hazırlanıyor: ${entry.name}"
            return
        }
        // Keep navigation within the active search/favorites/radio results.
        val isEpisode = entry.attributes["xtream-type"] == "episode"
        val queue = if (isEpisode) listOf(entry) else PlaybackQueue.selectQueue(displayedEntries, allEntries, entry)
        val startIndex = if (isEpisode) 0 else PlaybackQueue.findStartIndex(queue, entry)
        if (startIndex == null) {
            status.text = "Seçilen kanal artık listede yok. Listeyi yenileyip tekrar dene."
            return
        }
        status.text = "Açılıyor: ${entry.name}"
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_LAST_CHANNEL_URL, entry.url)
            .putString(KEY_LAST_CHANNEL_NAME, entry.name)
            .apply()
        try {
            activePlaybackQueue = queue
            val mediaItems = queue.map { channel ->
                val metadata = MediaMetadata.Builder()
                    .setTitle(channel.name)
                    .setArtist(channel.group ?: "Albatros40")
                    .build()
                MediaItem.Builder()
                    .setMediaId(M3uEntryIdentity.forEntry(channel))
                    .setUri(Uri.parse(channel.url))
                    .setMediaMetadata(metadata)
                    .build()
            }
            player.setMediaItems(mediaItems, startIndex, 0L)
            player.prepare()
            player.play()
        } catch (error: Exception) {
            status.text = "Kanal açılamadı: ${error.localizedMessage ?: "Desteklenmeyen yayın"}"
        }
    }

    private fun showMovieDetails(entry: M3uEntry) {
        seriesLoadGeneration++ // Do not let an earlier season request interrupt movie details.
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val posterUrl = entry.logoUrl?.takeIf {
            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
        }
        if (posterUrl != null) {
            val poster = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(210)
                ).apply { bottomMargin = dp(14) }
                scaleType = ImageView.ScaleType.CENTER_CROP
                contentDescription = "${entry.name} film afişi"
            }
            content.addView(poster)
            Glide.with(this)
                .load(posterUrl)
                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                .centerCrop()
                .into(poster)
        }
        val title = TextView(this).apply {
            text = entry.name
            textSize = 20f
            setTextColor(Color.BLACK)
            setPadding(0, dp(4), 0, dp(8))
        }
        content.addView(title)
        val category = TextView(this).apply {
            text = "Kategori: ${entry.group?.removePrefix("Filmler | ")?.takeIf(String::isNotBlank) ?: "Belirtilmemiş"}"
            textSize = 14f
            setTextColor(Color.DKGRAY)
        }
        content.addView(category)
        val dialog = AlertDialog.Builder(this)
            .setTitle("FİLM DETAYI")
            .setView(content)
            .setPositiveButton("▶ OYNAT", null)
            .setNegativeButton("KAPAT", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                dialog.dismiss()
                selectedEntry = entry
                playEntry(entry)
                updateSelectedRowHighlight()
            }
        }
        dialog.show()
    }

    override fun onStop() {
        // Playback is owned by MediaSessionService and intentionally continues in background.
        super.onStop()
    }

    private fun showUrlImportDialog() {
        val urlInput = EditText(this).apply {
            hint = "https://ornek.com/liste.m3u"
            setSingleLine(true)
            setTextColor(Color.BLACK)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        val padding = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding / 2, padding, 0)
            addView(urlInput)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("M3U internet adresi")
            .setMessage("Yalnızca HTTP veya HTTPS bağlantıları desteklenir.")
            .setView(container)
            .setNegativeButton("İPTAL", null)
            .setPositiveButton("LİSTEYİ YÜKLE", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val address = urlInput.text.toString().trim()
                if (!PlaylistUrlValidator.isValid(address)) {
                    urlInput.error = "Geçerli, güvenli bir HTTP/HTTPS adresi gir."
                    return@setOnClickListener
                }
                dialog.dismiss()
                downloadPlaylist(address)
            }
        }
        dialog.show()
    }

    private fun showXtreamImportDialog() {
        val serverInput = EditText(this).apply {
            hint = "https://sunucu.example:8080"
            setSingleLine(true)
            setTextColor(Color.BLACK)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        val usernameInput = EditText(this).apply { hint = "Kullanıcı adı"; setSingleLine(true); setTextColor(Color.BLACK) }
        val passwordInput = EditText(this).apply {
            hint = "Şifre"; setSingleLine(true); setTextColor(Color.BLACK)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val padding = (20 * resources.displayMetrics.density).toInt()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding / 2, padding, 0)
            addView(serverInput); addView(usernameInput); addView(passwordInput)
        }
        val dialog = AlertDialog.Builder(this).setTitle("Xtream Codes hesabı")
             .setMessage("Xtream hesabın doğrulanır; canlı TV ve film katalogları doğrudan sunucudan alınır. Şifre kaydedilmez.")
            .setView(container).setNegativeButton("İPTAL", null).setPositiveButton("KANALLARI YÜKLE", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val server = serverInput.text.toString().trim().trimEnd('/')
                val username = usernameInput.text.toString().trim()
                val password = passwordInput.text.toString()
                if (!XtreamApiClient.isValidServer(server)) {
                    serverInput.error = "Geçerli HTTP/HTTPS sunucu adresi gir."
                    return@setOnClickListener
                }
                if (username.isBlank() || username.any(Char::isWhitespace)) {
                    usernameInput.error = "Geçerli kullanıcı adı gerekli."
                    return@setOnClickListener
                }
                if (password.isBlank() || password.any(Char::isWhitespace)) {
                    passwordInput.error = "Geçerli şifre gerekli."
                    return@setOnClickListener
                }
                dialog.dismiss()
                loadXtreamCatalog(server, username, password)
            }
        }
        dialog.show()
    }
    private fun loadXtreamCatalog(server: String, username: String, password: String) {
        val loadGeneration = ++playlistLoadGeneration
        seriesLoadGeneration++ // Invalidate any episode request from the previous catalog.
        status.text = "Xtream hesabı doğrulanıyor ve kataloglar alınıyor…"
        Thread {
            try {
                val client = XtreamApiClient(server, username, password)
                val catalog = client.loadCatalog()
                if (catalog.entries.isEmpty()) error("Hesap doğrulandı ancak katalog kaydı bulunamadı.")
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    activeXtreamClient = client
                    radioOnly = false
                    selectedContentType = XtreamContentType.ALL
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                        .putBoolean(KEY_RADIO_ONLY, false)
                        .putString(KEY_XTREAM_CONTENT_TYPE, XtreamContentType.ALL.name)
                        .remove(KEY_LAST_PLAYLIST_URL)
                        .remove(KEY_LAST_PLAYLIST)
                        .apply()
                    radioButton.text = "RADYO İSTASYONLARINA GEÇ"
                    updateContentTypeButtonLabel()
                    showEntries(catalog.entries)
                    status.text = "Xtream yüklendi: ${catalog.liveCount} canlı TV • ${catalog.movieCount} film • ${catalog.seriesCount} dizi. Diziye dokunarak sezonları aç."
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    status.text = "Xtream kataloğu yüklenemedi: ${error.localizedMessage ?: "Bağlantı hatası"}"
                    Toast.makeText(this, "Xtream hesabı yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showSeriesSeasons(series: M3uEntry) {
        val requestGeneration = ++seriesLoadGeneration
        val client = activeXtreamClient
        val seriesId = series.attributes["xtream-id"]
        if (client == null || seriesId.isNullOrBlank()) {
            status.text = "Dizi ayrıntısı için Xtream hesabına yeniden bağlan."
            return
        }
        status.text = "${series.name} bölümleri yükleniyor…"
        Thread {
            try {
                val episodes = client.loadSeriesEpisodes(seriesId)
                if (episodes.isEmpty()) error("Bu dizide oynatılabilir bölüm bulunamadı.")
                val seasons = episodes.groupBy { it.season }.toSortedMap(compareBy { it.toIntOrNull() ?: Int.MAX_VALUE })
                mainHandler.post {
                    if (isFinishing || isDestroyed || activeXtreamClient !== client || requestGeneration != seriesLoadGeneration) return@post
                    val seasonNames = seasons.keys.map { "SEZON $it  •  ${seasons[it]?.size ?: 0} bölüm" }.toTypedArray()
                    AlertDialog.Builder(this).setTitle(series.name).setItems(seasonNames) { _, which ->
                        val seasonKey = seasons.keys.elementAt(which)
                        showSeriesEpisodes(series.name, seasonKey, seasons[seasonKey].orEmpty())
                    }.setNegativeButton("KAPAT", null).show()
                    status.text = "${series.name}: ${episodes.size} bölüm hazır."
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (isFinishing || isDestroyed || activeXtreamClient !== client || requestGeneration != seriesLoadGeneration) return@post
                    status.text = "Dizi bölümleri alınamadı: ${error.localizedMessage ?: "Bağlantı hatası"}"
                    Toast.makeText(this, "Dizi bölümleri yüklenemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun showSeriesEpisodes(seriesName: String, season: String, episodes: List<XtreamEpisode>) {
        val labels = episodes.map { it.entry.name }.toTypedArray()
        AlertDialog.Builder(this).setTitle("$seriesName • Sezon $season")
            .setItems(labels) { _, which ->
                val episode = episodes[which].entry
                selectedEntry = episode
                playEntry(episode)
                status.text = "Açılıyor: ${episode.name}"
            }.setNegativeButton("GERİ", null).show()
    }

    private fun downloadPlaylist(address: String, rememberForRefresh: Boolean = true) {
        val loadGeneration = ++playlistLoadGeneration
        status.text = "İnternet listesi indiriliyor…"
        Thread {
            try {
                if (!PlaylistUrlValidator.isValid(address)) {
                    error("Geçersiz veya güvenli olmayan HTTP/HTTPS adresi.")
                }
                var currentUrl = URL(address)
                var bytes: ByteArray? = null
                var redirects = 0

                while (bytes == null) {
                    if (!PlaylistUrlValidator.isValid(currentUrl.toExternalForm())) {
                        error("Yalnızca geçerli ve güvenli HTTP/HTTPS adreslerine izin verilir.")
                    }
                    val connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000
                        readTimeout = 15_000
                        requestMethod = "GET"
                        instanceFollowRedirects = false
                        setRequestProperty("Accept", "application/x-mpegURL, application/vnd.apple.mpegurl, text/plain, */*")
                    }

                    try {
                        connection.connect()
                        val response = connection.responseCode
                        if (response in listOf(301, 302, 303, 307, 308)) {
                            currentUrl = PlaylistRedirectPolicy.resolve(
                                currentUrl = currentUrl,
                                location = connection.getHeaderField("Location"),
                                redirects = redirects,
                                maxRedirects = MAX_REDIRECTS
                            )
                            redirects++
                            continue
                        }
                        if (response !in 200..299) error("Sunucu HTTP $response yanıtı verdi.")
                        if (connection.contentLengthLong > MAX_PLAYLIST_BYTES) {
                            error("Liste 8 MB sınırını aşıyor.")
                        }
                        bytes = connection.inputStream.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > MAX_PLAYLIST_BYTES) error("Liste 8 MB sınırını aşıyor.")
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        }
                    } finally {
                        connection.disconnect()
                    }
                }

                val playlistContent = bytes!!.toString(Charsets.UTF_8)
                val tvEntries = M3uParser.parse(playlistContent, currentUrl.toExternalForm())
                val bundledRadioEntries = if (address == DEFAULT_TURKEY_TV_URL) {
                    assets.open("trt_radio.m3u").bufferedReader(Charsets.UTF_8).use { radioInput ->
                        M3uParser.parse(radioInput.readText())
                    }
                } else emptyList()
                val entries = tvEntries + bundledRadioEntries
                if (entries.isEmpty()) {
                    error("Bağlantı açıldı ancak okunabilir M3U kanal kaydı bulunamadı; mevcut liste korundu.")
                }
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    savePlaylistEpgMetadata(playlistContent)
                    showM3uEntries(entries)
                    if (entries.isNotEmpty()) {
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().apply {
                            if (rememberForRefresh) putString(KEY_LAST_PLAYLIST_URL, address)
                            else remove(KEY_LAST_PLAYLIST_URL)
                            remove(KEY_LAST_PLAYLIST)
                        }.apply()
                    }
                    status.text = if (bundledRadioEntries.isNotEmpty()) {
                        "${tvEntries.size} Türkiye TV kanalı ve ${bundledRadioEntries.size} TRT radyo istasyonu yüklendi. Oynatmak için birine dokun."
                    } else {
                        "${entries.size} kanal internetten yüklendi. Oynatmak için bir kanala dokun."
                    }
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    status.text = "İnternet listesi yüklenemedi: ${error.localizedMessage ?: "Bağlantı hatası"}"
                    Toast.makeText(this, "Liste indirilemedi.", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    private fun openPlaylistPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, REQUEST_PLAYLIST)
    }

    private fun requestCurrentLocationWeather() {
        val fineGranted = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarseGranted = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) {
            requestPermissions(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_WEATHER_LOCATION
            )
            status.text = "Bulunduğun yerin hava durumu için konum izni bekleniyor…"
            return
        }

        val locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { candidate ->
                try { locationManager.isProviderEnabled(candidate) } catch (_: Exception) { false }
            }
        if (provider == null) {
            status.text = "Konum servisi kapalı. GPS veya konum hizmetini açıp tekrar dene."
            return
        }

        status.text = "GPS konumun alınıyor, hava durumu sorgulanıyor…"
        try {
            locationManager.getCurrentLocation(provider, null, mainExecutor) { location ->
                if (isFinishing || isDestroyed) return@getCurrentLocation
                if (location == null) {
                    status.text = "Konum alınamadı. Açık alanda tekrar dene."
                    return@getCurrentLocation
                }
                Thread {
                    try {
                        val weather = WeatherClient.fetchCurrent(location.latitude, location.longitude)
                        mainHandler.post {
                            if (isFinishing || isDestroyed) return@post
                            val summary = weather.spokenSummary()
                            status.text = summary
                            if (weatherSpeechController == null) {
                                weatherSpeechController = DrivingSpeechController(this)
                            }
                            weatherSpeechController?.speak(summary)
                        }
                    } catch (error: Exception) {
                        mainHandler.post {
                            if (!isFinishing && !isDestroyed) {
                                status.text = "Hava durumu alınamadı: ${error.localizedMessage ?: "Bağlantı hatası"}"
                            }
                        }
                    }
                }.start()
            }
        } catch (error: SecurityException) {
            status.text = "Konum izni gerekli. İzin verip tekrar dene."
        } catch (error: Exception) {
            status.text = "Konum alınamadı: ${error.localizedMessage ?: "bilinmeyen hata"}"
        }
    }

    private fun confirmParkedAndStartVoiceCommand() {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        if (preferences.getBoolean(KEY_VOICE_PARKED_CONFIRMATION_ACCEPTED, false)) {
            startVoiceRecognition()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Türkçe sesli komut")
            .setMessage("Sesli komut özelliğini ilk kez etkinleştiriyorsun. Ses tanımayı yalnızca araç güvenli bir yerde park halindeyken başlat. Sürüş sırasında ekrana bakma veya telefonu elle kullanma. Bu güvenlik onayı sonraki kullanımlar için hatırlanır.")
            .setPositiveButton("PARK HALİNDEYİM, ONAYLA") { _, _ ->
                // Commit synchronously so the one-time safety acknowledgement survives an immediate activity/process restart.
                preferences.edit().putBoolean(KEY_VOICE_PARKED_CONFIRMATION_ACCEPTED, true).commit()
                startVoiceRecognition()
            }
            .setNegativeButton("İPTAL", null)
            .show()
    }

    private fun showVoiceListeningOverlay(message: String) {
        if (isFinishing || isDestroyed) return
        if (voiceListeningDialog == null) {
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(24), dp(28), dp(24))
                setBackgroundColor(Color.rgb(10, 31, 55))
            }
            panel.addView(TextView(this).apply {
                text = "🎙"
                textSize = 58f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(0, 205, 255))
            }, LinearLayout.LayoutParams(-1, dp(82)))
            voiceListeningMessage = TextView(this).apply {
                textSize = 19f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(0, dp(8), 0, 0)
            }
            panel.addView(voiceListeningMessage, LinearLayout.LayoutParams(-1, -2))
            voiceListeningDialog = AlertDialog.Builder(this)
                .setView(panel)
                .create()
                .apply {
                    setCancelable(false)
                    setCanceledOnTouchOutside(false)
                }
        }
        voiceListeningMessage?.text = message
        if (voiceListeningDialog?.isShowing != true) voiceListeningDialog?.show()
        voiceListeningDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        voiceListeningDialog?.window?.setLayout(dp(280), -2)
    }

    private fun hideVoiceListeningOverlay() {
        voiceListeningDialog?.dismiss()
    }

    private fun startVoiceRecognition() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            if (preferences.getBoolean(KEY_VOICE_MIC_PERMISSION_ASKED, false)) {
                status.text = "Mikrofon izni kapalı. Sesli komut için Albatros uygulama ayarlarından mikrofon iznini aç."
            } else {
                preferences.edit().putBoolean(KEY_VOICE_MIC_PERMISSION_ASKED, true).commit()
                requestPermissions(
                    arrayOf(android.Manifest.permission.RECORD_AUDIO),
                    REQUEST_VOICE_AUDIO_PERMISSION
                )
                status.text = "Sesli komut için mikrofon izni bekleniyor…"
            }
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Bu cihazda kullanılabilir ses tanıma hizmeti bulunamadı."
            return
        }

        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
            speechRecognizer = null
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { created ->
                created.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        voiceCommandButton.text = "🎙 DİNLİYORUM…"
                        showVoiceListeningOverlay("DİNLİYORUM…")
                        status.text = "Dinliyorum… Türkçe komutunu söyle."
                    }
                    override fun onBeginningOfSpeech() {
                        showVoiceListeningOverlay("🎙 SENİ DİNLİYORUM…")
                        status.text = "Komut algılanıyor…"
                    }
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        showVoiceListeningOverlay("KOMUTUN İŞLENİYOR…")
                        status.text = "Komut işleniyor…"
                    }
                    override fun onError(error: Int) {
                        hideVoiceListeningOverlay()
                        voiceCommandButton.text = "🎙 TÜRKÇE SESLİ KOMUT"
                        if (voiceOnlyLaunch && (error == SpeechRecognizer.ERROR_NO_MATCH ||
                                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                            showVoiceListeningOverlay("Komutu duyamadım. Tekrar dinliyorum…")
                            mainHandler.postDelayed({ if (!isFinishing && !isDestroyed) startVoiceRecognition() }, 700L)
                            return
                        }
                        if (voiceOnlyLaunch) {
                            showVoiceListeningOverlay("Mikrofon/ses tanıma hatası ($error). Tekrar dene.")
                            return
                        }
                        status.text = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Mikrofon sesi alınamadı. Tekrar dene."
                            SpeechRecognizer.ERROR_CLIENT -> "Ses tanıma durdu. Tekrar deneyebilirsin."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni gerekli."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Ses tanıma bağlantısı kurulamadı. İnternet bağlantını kontrol et."
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Komut duyulamadı. Tekrar dene."
                            else -> "Ses tanıma hatası ($error). Tekrar dene."
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        hideVoiceListeningOverlay()
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        voiceCommandButton.text = "🎙 TÜRKÇE SESLİ KOMUT"
                        if (spoken.isNullOrBlank()) {
                            status.text = "Sesli komut algılanamadı. Tekrar dene."
                            if (voiceOnlyLaunch) finish()
                        } else {
                            status.text = "Algılanan komut: $spoken"
                            executeVoiceCommand(spoken)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
            }
            speechRecognizer = recognizer
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            announceListeningAndStart(recognizer, intent)
        } catch (error: Exception) {
            hideVoiceListeningOverlay()
            status.text = "Sesli asistan başlatılamadı: ${error.localizedMessage ?: "bilinmeyen hata"}"
        }
    }

    private fun announceListeningAndStart(
        recognizer: SpeechRecognizer,
        intent: Intent
    ) {
        voiceCommandButton.text = "🎙 DİNLİYORUM…"
        showVoiceListeningOverlay("DİNLİYORUM…")
        status.text = "Dinliyorum…"

        fun beginRecognition() {
            mainHandler.post {
                if (!isFinishing && !isDestroyed) {
                    runCatching { recognizer.startListening(intent) }.onFailure {
                        hideVoiceListeningOverlay()
                        voiceCommandButton.text = "🎙 TÜRKÇE SESLİ KOMUT"
                        status.text = "Sesli asistan başlatılamadı: ${it.localizedMessage ?: "bilinmeyen hata"}"
                    }
                }
            }
        }

        val tts = voicePromptTts
        if (tts != null && voicePromptTtsReady) {
            // Start listening only after the spoken prompt has finished. The old
            // fixed delay could make the recognizer hear its own "Dinliyorum"
            // prompt and discard the user's first command.
            tts.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) = beginRecognition()
                override fun onError(utteranceId: String?) = beginRecognition()
            })
            val result = tts.speak(
                "Dinliyorum",
                android.speech.tts.TextToSpeech.QUEUE_FLUSH,
                null,
                "albatros-listening"
            )
            if (result == android.speech.tts.TextToSpeech.ERROR) beginRecognition()
        } else {
            beginRecognition()
        }
    }

    private fun executeVoiceCommand(phrase: String) {
        val command = VoiceCommandPolicy.parse(phrase)
        if (command == null) {
            status.text = "Komut anlaşılamadı: $phrase"
            if (voiceOnlyLaunch) {
                showVoiceListeningOverlay("Komutu anlayamadım. Tekrar dinliyorum…")
                mainHandler.postDelayed({ if (!isFinishing && !isDestroyed) startVoiceRecognition() }, 700L)
            }
            return
        }
        if (voiceOnlyLaunch) {
            when (command.action) {
                VoiceCommandPolicy.Action.OPEN_FIRST_TV,
                VoiceCommandPolicy.Action.OPEN_FIRST_RADIO,
                VoiceCommandPolicy.Action.OPEN_TV_NAMED,
                VoiceCommandPolicy.Action.OPEN_RADIO_NAMED,
                VoiceCommandPolicy.Action.PLAY,
                VoiceCommandPolicy.Action.PAUSE,
                VoiceCommandPolicy.Action.STOP,
                VoiceCommandPolicy.Action.NEXT,
                VoiceCommandPolicy.Action.PREVIOUS,
                VoiceCommandPolicy.Action.WEATHER -> {
                    voiceOnlyRoot?.visibility = View.VISIBLE
                    voiceOnlyLaunch = false
                }
                VoiceCommandPolicy.Action.HOME -> { finish(); return }
                VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM,
                VoiceCommandPolicy.Action.OPEN_YOUTUBE_MUSIC,
                VoiceCommandPolicy.Action.OPEN_WEB,
                VoiceCommandPolicy.Action.OPEN_NAVIGATION -> Unit
            }
        }
        when (command.action) {
            VoiceCommandPolicy.Action.HOME -> {
                homeNavigationAction?.invoke()
                status.text = "Albatros ana ekranı."
            }
            VoiceCommandPolicy.Action.PLAY -> {
                val controller = mediaController
                if (controller?.currentMediaItem == null) {
                    selectedEntry?.let(::playEntry) ?: openFirstEntry(false)
                } else controller.play()
                status.text = "Oynatma komutu uygulandı."
            }
            VoiceCommandPolicy.Action.PAUSE -> {
                mediaController?.pause()
                status.text = "Oynatma duraklatıldı."
            }
            VoiceCommandPolicy.Action.STOP -> {
                mediaController?.stop()
                status.text = "Oynatma durduruldu."
            }
            VoiceCommandPolicy.Action.NEXT -> skipToNextChannel()
            VoiceCommandPolicy.Action.PREVIOUS -> skipToPreviousChannel()
            VoiceCommandPolicy.Action.OPEN_FIRST_TV -> openFirstEntry(false)
            VoiceCommandPolicy.Action.OPEN_FIRST_RADIO -> openFirstEntry(true)
            VoiceCommandPolicy.Action.OPEN_TV_NAMED -> openNamedEntry(command.query, false)
            VoiceCommandPolicy.Action.OPEN_RADIO_NAMED -> openNamedEntry(command.query, true)
            VoiceCommandPolicy.Action.WEATHER -> requestCurrentLocationWeather()
            VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM -> {
                val search = command.query.trim()
                openAlbatrosYouTube(query = search, music = false)
                status.text = if (search.isBlank()) "YouTube açılıyor." else "YouTube'da aranıyor: $search"
            }
            VoiceCommandPolicy.Action.OPEN_YOUTUBE_MUSIC -> {
                val search = command.query.trim()
                openAlbatrosYouTube(query = search, music = true)
                status.text = if (search.isBlank()) "YouTube Müzik açılıyor." else "YouTube Müzik'te aranıyor: $search"
            }
            VoiceCommandPolicy.Action.OPEN_WEB -> {
                startActivity(Intent(this, WebBrowserActivity::class.java))
                status.text = "Web tarayıcı açıldı."
            }
            VoiceCommandPolicy.Action.OPEN_NAVIGATION -> {
                startActivity(Intent(this, MapActivity::class.java))
                status.text = "Harita ve navigasyon açıldı."
            }
        }
        if (voiceOnlyLaunch && command.action in setOf(
                VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM,
                VoiceCommandPolicy.Action.OPEN_YOUTUBE_MUSIC,
                VoiceCommandPolicy.Action.OPEN_WEB,
                VoiceCommandPolicy.Action.OPEN_NAVIGATION
            )) finish()
    }

    private fun openFirstEntry(radio: Boolean) {
        if (allEntries.isEmpty()) {
            Toast.makeText(this,
                if (radio) "Radyo listesi yüklenmemiş. Önce M3U/M3U8 listesi ekle."
                else "TV listesi yüklenmemiş. Önce M3U/M3U8 listesi ekle.",
                Toast.LENGTH_LONG).show()
            return
        }
        val entries = allEntries.filter { AndroidAutoCategory.isRadioEntry(it) == radio }
        val entry = entries.firstOrNull {
            radio || (XtreamContentType.classify(it) != XtreamContentType.MOVIES &&
                XtreamContentType.classify(it) != XtreamContentType.SERIES)
        } ?: entries.firstOrNull()
        if (entry == null) {
            status.text = if (radio) "Radyo listesi boş. Önce bir yayın listesi yükle." else "TV listesi boş. Önce bir yayın listesi yükle."
            return
        }
        mediaNavigationAction?.invoke()
        radioOnly = radio
        favoritesOnly = false
        selectedCategory = null
        selectedContentType = XtreamContentType.ALL
        searchInput.setText("")
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putBoolean(KEY_RADIO_ONLY, radioOnly)
            .putBoolean(KEY_FAVORITE_IDS_ONLY, false)
            .remove(KEY_SELECTED_CATEGORY)
            .putString(KEY_XTREAM_CONTENT_TYPE, XtreamContentType.ALL.name)
            .apply()
        radioButton.text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
        favoritesButton.text = "★ FAVORİLERİ GÖSTER"
        updateContentTypeButtonLabel()
        renderEntries("")
        selectedEntry = entry
        playEntry(entry)
        updateSelectedRowHighlight()
    }

    private fun openNamedEntry(rawName: String, radio: Boolean) {
        val candidates = allEntries.filter { AndroidAutoCategory.isRadioEntry(it) == radio }
        val selection = VoiceChannelMatcher.select(rawName, candidates)
        val entry = selection.entry
        if (entry == null) {
            if (selection.ambiguous) {
                status.text = if (radio) {
                    "Birden fazla radyo bulundu: $rawName. İstasyonun tam adını söyle."
                } else {
                    "Birden fazla kanal bulundu: $rawName. Kanalın tam adını söyle."
                }
                return
            }
            if (!radio) {
                // A TV-prefixed command must never silently launch a second app/player.
                // Report the missing channel and keep the user in the TV screen instead.
                status.text = "TV kanal listesinde bulunamadı: $rawName. Kanal adını tekrar söyle veya listeyi kontrol et."
                return
            }
            status.text = "Radyo bulunamadı: $rawName"
            return
        }
        mediaNavigationAction?.invoke()
        radioOnly = radio
        favoritesOnly = false
        selectedCategory = null
        selectedContentType = XtreamContentType.ALL
        searchInput.setText("")
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putBoolean(KEY_RADIO_ONLY, radioOnly)
            .putBoolean(KEY_FAVORITE_IDS_ONLY, false)
            .remove(KEY_SELECTED_CATEGORY)
            .putString(KEY_XTREAM_CONTENT_TYPE, XtreamContentType.ALL.name)
            .apply()
        radioButton.text = if (radioOnly) "TV KANALLARINA GEÇ" else "RADYO İSTASYONLARINA GEÇ"
        favoritesButton.text = "★ FAVORİLERİ GÖSTER"
        updateContentTypeButtonLabel()
        renderEntries("")
        selectedEntry = entry
        playEntry(entry)
        updateSelectedRowHighlight()
    }

    private fun normalizeVoiceLookup(value: String): String =
        java.text.Normalizer.normalize(value.lowercase(java.util.Locale("tr", "TR")), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('ı', 'i')
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    @Deprecated("Uses the platform activity-result callback for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VOICE_COMMAND) {
            if (resultCode == RESULT_OK) {
                val spoken = data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    status.text = "Algılanan komut: $spoken"
                    executeVoiceCommand(spoken)
                } else {
                    status.text = "Sesli komut algılanamadı."
                }
            }
            return
        }
        if (resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        if (requestCode == REQUEST_EXPORT_FAVORITES) {
            writeFavoritesExport(uri)
            return
        }
        if (requestCode == REQUEST_EXPORT_PLAYLIST) {
            writePlaylistExport(uri, allEntries, "liste")
            return
        }
        if (requestCode == REQUEST_EXPORT_VISIBLE) {
            writePlaylistExport(uri, displayedEntries, "görünen kanal")
            return
        }
        if (requestCode != REQUEST_PLAYLIST) return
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
        loadPlaylist(uri, rememberForRefresh = persisted)
    }

    private fun refreshLastPlaylist() {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val hasSavedFile = preferences.getString(KEY_LAST_PLAYLIST, null) != null
        val hasSavedUrl = preferences.getString(KEY_LAST_PLAYLIST_URL, null) != null
        if (!hasSavedFile && !hasSavedUrl) {
            status.text = "Yenilenecek kayıtlı bir liste bulunamadı."
            return
        }
        restoreLastPlaylist()
    }

    private fun restoreLastPlaylist() {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val savedUri = preferences.getString(KEY_LAST_PLAYLIST, null)
        if (savedUri != null) {
            status.text = "Son açılan dosya yükleniyor…"
            loadPlaylist(Uri.parse(savedUri))
            return
        }
        val savedUrl = preferences.getString(KEY_LAST_PLAYLIST_URL, null)
        if (savedUrl != null) {
            status.text = "Son internet listesi yükleniyor…"
            downloadPlaylist(savedUrl)
        } else {
            // First launch: populate the TV and radio catalogue automatically.
            status.text = "Türkiye TV ve radyo listesi ilk kez yükleniyor…"
            downloadPlaylist(DEFAULT_TURKEY_TV_URL)
        }
    }

    private fun loadPlaylist(uri: Uri, rememberForRefresh: Boolean? = null) {
        val loadGeneration = ++playlistLoadGeneration
        status.text = "Dosya listesi okunuyor…"

        // File providers can be slow; keep disk/network-backed reads off the UI thread.
        Thread {
            try {
                val content = contentResolver.openInputStream(uri)?.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_PLAYLIST_BYTES) error("Liste 8 MB sınırını aşıyor.")
                        output.write(buffer, 0, count)
                    }
                    output.toString(Charsets.UTF_8.name())
                } ?: error("Dosya okunamadı.")

                val importedEntries = M3uParser.parse(content)
                if (importedEntries.isEmpty()) {
                    error("Dosyada okunabilir M3U kanal kaydı bulunamadı.")
                }
                // Keep the radio catalogue available even when the restored/imported file contains TV only.
                val bundledRadioEntries = if (importedEntries.none(AndroidAutoCategory::isRadioEntry)) {
                    assets.open("trt_radio.m3u").bufferedReader(Charsets.UTF_8).use { radioInput ->
                        M3uParser.parse(radioInput.readText())
                    }
                } else emptyList()
                val entries = importedEntries + bundledRadioEntries
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    if (rememberForRefresh != null) {
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().apply {
                            if (rememberForRefresh) putString(KEY_LAST_PLAYLIST, uri.toString())
                            else remove(KEY_LAST_PLAYLIST)
                            remove(KEY_LAST_PLAYLIST_URL)
                        }.apply()
                    }
                    savePlaylistEpgMetadata(content)
                    showM3uEntries(entries)
                    status.text = if (entries.isEmpty()) {
                        "Bu dosyada okunabilir M3U kanal kaydı bulunamadı."
                    } else {
                        "${entries.size} kanal bulundu. Oynatmak için bir kanala dokun."
                    }
                }
            } catch (error: Exception) {
                mainHandler.post {
                    if (loadGeneration != playlistLoadGeneration || isFinishing || isDestroyed) return@post
                    if (rememberForRefresh == null) {
                        // A stale/empty previously selected file must never leave first-launch TV and radio empty.
                        status.text = "Kayıtlı liste açılamadı; Türkiye TV ve radyo listesi yükleniyor…"
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .remove(KEY_LAST_PLAYLIST)
                            .apply()
                        downloadPlaylist(DEFAULT_TURKEY_TV_URL)
                    } else {
                        status.text = "Liste açılamadı: ${error.localizedMessage ?: "Bilinmeyen hata"}"
                        Toast.makeText(this, "M3U dosyası okunamadı.", Toast.LENGTH_SHORT).show()
                    }
                    // Preserve the currently displayed playlist and its selection on user-import failure.
                }
            }
        }.start()
    }

    private fun savePlaylistEpgMetadata(content: String) {
        val epgUrls = M3uPlaylistMetadataParser.parse(content).epgUrls
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putStringSet(KEY_EPG_URLS, epgUrls.toSet())
            .apply()
    }

    private fun savedEpgUrls(): List<String> =
        getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getStringSet(KEY_EPG_URLS, emptySet())
            .orEmpty()
            .sorted()

    /** Invalidate pending Xtream episode loads when a non-Xtream playlist becomes active. */
    private fun showM3uEntries(entries: List<M3uEntry>) {
        activeXtreamClient = null
        seriesLoadGeneration++
        showEntries(entries)
    }

    private fun showEntries(entries: List<M3uEntry>) {
        allEntries = entries
        val previousCategory = selectedCategory
        selectedCategory = CategoryFilterSelection.reconcile(selectedCategory, entries)
        if (selectedCategory != previousCategory) {
            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().apply {
                if (selectedCategory == null) remove(KEY_SELECTED_CATEGORY)
                else putString(KEY_SELECTED_CATEGORY, selectedCategory)
            }.apply()
            updateCategoryButtonLabel()
        }
        if (!AndroidAutoPlaylistStore.save(this, entries)) {
            Toast.makeText(
                this,
                "Liste telefonda açıldı ancak Android Auto kataloğuna kaydedilemedi.",
                Toast.LENGTH_LONG
            ).show()
        }
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val legacyFavoriteUrls = preferences.getStringSet(KEY_LEGACY_FAVORITES, emptySet()) ?: emptySet()
        if (legacyFavoriteUrls.isNotEmpty()) {
            val migration = FavoriteChannelIdentity.migrateLegacyUrlsKeepingUnmatched(
                entries, favoriteIds, legacyFavoriteUrls
            )
            val previousFavoriteIds = favoriteIds.toSet()
            favoriteIds.addAll(migration.favoriteIds)
            preferences.edit().apply {
                putStringSet(KEY_FAVORITE_IDS, favoriteIds.toSet())
                if (migration.remainingLegacyUrls.isEmpty()) remove(KEY_LEGACY_FAVORITES)
                else putStringSet(KEY_LEGACY_FAVORITES, migration.remainingLegacyUrls)
            }.apply()
            if (favoriteIds != previousFavoriteIds || migration.remainingLegacyUrls != legacyFavoriteUrls) {
                AndroidAutoPlaylistStore.notifyFavoritesUpdated(this)
            }
        }
        val currentItem = mediaController?.currentMediaItem
        val currentUrl = currentItem?.localConfiguration?.uri?.toString()
        val currentTitle = currentItem?.mediaMetadata?.title?.toString()
        val rememberedUrl = preferences.getString(KEY_LAST_CHANNEL_URL, null)
        val rememberedName = preferences.getString(KEY_LAST_CHANNEL_NAME, null)
        selectedEntry = PlaylistRefreshSelection.resolve(
            entries, currentUrl, currentTitle, rememberedUrl, rememberedName,
            currentItem?.mediaId
        )
        if (preserveSearchOnNextPlaylistLoad) {
            preserveSearchOnNextPlaylistLoad = false
        } else {
            searchInput.text.clear()
        }
        searchInput.visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
        searchInput.parent?.let { (it as? LinearLayout)?.getChildAt(1)?.visibility = View.GONE }
        renderEntries(searchInput.text.toString())
        if (selectedEntry != null) {
            val rememberedEntry = selectedEntry
            if (currentUrl.isNullOrBlank() && rememberedEntry != null &&
                AndroidAutoCategory.isRadioEntry(rememberedEntry)
            ) {
                // Match Mola's radio-resume behavior without unexpectedly autoplaying TV.
                playEntry(rememberedEntry)
                status.text = "Son radyo istasyonu yeniden açılıyor: ${rememberedEntry.name}"
            } else {
                status.text = if (!currentUrl.isNullOrBlank()) {
                    "Liste yenilendi; oynatılan kanal korundu: ${selectedEntry?.name}."
                } else {
                    "Son kanal hatırlandı: ${selectedEntry?.name}. Devam etmek için kanala dokun."
                }
            }
        } else if (!currentUrl.isNullOrBlank()) {
            status.text = "Liste yenilendi. Oynatılan kanal yeni listede yok; mevcut yayın kesilmeden devam ediyor."
        }
    }

    private fun rememberRecentChannel(entry: M3uEntry) {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val recent = try {
            org.json.JSONArray(preferences.getString(KEY_RECENT_CHANNELS, "[]") ?: "[]")
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val updated = org.json.JSONArray()
        updated.put(
            org.json.JSONObject()
                .put("url", entry.url)
                .put("name", entry.name)
                .put("group", entry.group ?: org.json.JSONObject.NULL)
                .put("tvgId", entry.tvgId ?: org.json.JSONObject.NULL)
        )
        for (index in 0 until recent.length()) {
            val item = recent.optJSONObject(index) ?: continue
            if (PlaybackQueue.isSameRecentEntry(
                    item.optString("url"),
                    item.optString("name"),
                    entry.url,
                    entry.name,
                    item.optString("group").takeIf { it.isNotBlank() && it != "null" },
                    entry.group,
                    item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" },
                    entry.tvgId
                )
            ) continue
            if (updated.length() >= MAX_RECENT_CHANNELS) break
            updated.put(item)
        }
        preferences.edit().putString(KEY_RECENT_CHANNELS, updated.toString()).apply()
        AndroidAutoPlaylistStore.notifyRecentsUpdated(this)
    }

    private fun exportFavorites() {
        val favorites = allEntries.filter { isFavorite(it) }
        if (favorites.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Favorileri dışa aktar")
                .setMessage("Dışa aktarılacak favori kanal bulunamadı. Önce bir kanala uzun basarak favorilere ekle.")
                .setPositiveButton("TAMAM", null)
                .show()
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/x-mpegurl"
            putExtra(Intent.EXTRA_TITLE, "Albatros40-Favoriler.m3u")
        }
        startActivityForResult(intent, REQUEST_EXPORT_FAVORITES)
    }

    private fun exportPlaylist() {
        if (allEntries.isEmpty()) {
            Toast.makeText(this, "Önce dışa aktarılacak bir liste yükle.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/x-mpegurl"
            putExtra(Intent.EXTRA_TITLE, "Albatros40-Tum-Kanallar.m3u")
        }
        startActivityForResult(intent, REQUEST_EXPORT_PLAYLIST)
    }

    private fun exportVisibleEntries() {
        if (displayedEntries.isEmpty()) {
            Toast.makeText(this, "Dışa aktarılacak görünür kanal yok.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/x-mpegurl"
            putExtra(Intent.EXTRA_TITLE, "Albatros40-Gorunen-Kanallar.m3u")
        }
        startActivityForResult(intent, REQUEST_EXPORT_VISIBLE)
    }

    private fun writeFavoritesExport(uri: Uri) {
        val favorites = allEntries.filter { isFavorite(it) }
        writePlaylistExport(uri, favorites, "favori kanal")
    }

    private fun writePlaylistExport(uri: Uri, entries: List<M3uEntry>, label: String) {
        try {
            val content = M3uSerializer.serialize(entries, savedEpgUrls())
            contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(content)
            } ?: error("Dosya oluşturma akışı açılamadı.")
            Toast.makeText(this, "${entries.size} $label M3U dosyasına aktarıldı.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Dışa aktarma başarısız: ${error.message ?: "dosya yazılamadı"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun copyVisiblePlaylist() {
        val entries = displayedEntries
        if (entries.isEmpty()) {
            Toast.makeText(this, "Kopyalanacak görünür TV veya radyo kanalı yok.", Toast.LENGTH_SHORT).show()
            return
        }
        val content = M3uSerializer.serialize(entries, savedEpgUrls())
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Albatros40 TV / Radyo M3U", content))
        val mode = if (radioOnly) "radyo" else "TV / filtrelenmiş"
        Toast.makeText(this, "${entries.size} $mode kanalı, grup ve kanal bilgileri korunarak M3U olarak panoya kopyalandı.", Toast.LENGTH_LONG).show()
    }

    private fun copyPlaylistEntries(entries: List<M3uEntry>, playlistName: String) {
        if (entries.isEmpty()) {
            Toast.makeText(this, "Bu kategoride kopyalanacak kanal yok.", Toast.LENGTH_SHORT).show()
            return
        }
        val content = M3uSerializer.serialize(entries, savedEpgUrls())
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Albatros40 - $playlistName", content))
        Toast.makeText(this, "${entries.size} kanal '$playlistName' kategorisinden M3U olarak kopyalandı.", Toast.LENGTH_LONG).show()
    }

    private fun showSelectedChannelInfo() {
        val entry = selectedEntry
        if (entry == null) {
            AlertDialog.Builder(this)
                .setTitle("Kanal bilgisi")
                .setMessage("Önce listeden bir kanal seç veya oynat.")
                .setPositiveButton("TAMAM", null)
                .show()
            return
        }
        val details = buildString {
            appendLine("Kanal: ${entry.name}")
            appendLine("Kategori: ${entry.group ?: "Belirtilmemiş"}")
            appendLine("TVG kimliği: ${entry.tvgId ?: "Belirtilmemiş"}")
            appendLine("Yayın adresi:")
            append(entry.url)
        }
        AlertDialog.Builder(this)
            .setTitle("Kanal bilgisi")
            .setMessage(details)
            .setPositiveButton("ADRESİ KOPYALA") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Albatros40 kanal adresi", entry.url))
                Toast.makeText(this, "Yayın adresi panoya kopyalandı.", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("PAYLAŞ") { _, _ ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Albatros40 • ${entry.name}")
                    putExtra(Intent.EXTRA_TEXT, details)
                }
                startActivity(Intent.createChooser(shareIntent, "Kanal bilgisini paylaş"))
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun showRecentChannels() {
        val raw = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getString(KEY_RECENT_CHANNELS, "[]") ?: "[]"
        val recent = try {
            org.json.JSONArray(raw)
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        if (recent.length() == 0) {
            AlertDialog.Builder(this)
                .setTitle("Son çalınanlar")
                .setMessage("Henüz çalınmış kanal yok.")
                .setPositiveButton("TAMAM", null)
                .show()
            return
        }
        val entries = (0 until recent.length()).mapNotNull { index ->
            val item = recent.optJSONObject(index) ?: return@mapNotNull null
            val url = item.optString("url").takeIf { it.isNotBlank() && it != "null" } ?: return@mapNotNull null
            val name = item.optString("name").ifBlank { url }
            val group = item.optString("group").takeIf { it.isNotBlank() && it != "null" }
            val tvgId = item.optString("tvgId").takeIf { it.isNotBlank() && it != "null" }
            M3uEntry(name, url, null, group, tvgId, null, emptyMap())
        }
        if (entries.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Son çalınanlar")
            .setItems(entries.map { it.name }.toTypedArray()) { _, which ->
                val recentEntry = entries[which]
                val playlistEntry = PlaybackQueue.resolveRecentEntry(
                    allEntries, recentEntry.url, recentEntry.name, recentEntry.group, recentEntry.tvgId
                )
                if (playlistEntry != null) {
                    selectedEntry = playlistEntry
                    playEntry(playlistEntry)
                    updateSelectedRowHighlight()
                } else {
                    status.text = "Bu kanal mevcut listede yok. Yeniden açmak için ilgili listeyi yükle."
                    Toast.makeText(this, recentEntry.name, Toast.LENGTH_SHORT).show()
                }
            }
            .setNeutralButton("GEÇMİŞİ TEMİZLE") { _, _ ->
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .remove(KEY_RECENT_CHANNELS).apply()
                AndroidAutoPlaylistStore.notifyRecentsUpdated(this)
                Toast.makeText(this, "Son çalınanlar temizlendi.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun restoreCachedEpgGuide() {
        val requestId = ++epgLoadGeneration
        Thread {
            val cached = try {
                openFileInput(EPG_CACHE_FILE).use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > 8 * 1024 * 1024) throw IllegalArgumentException("EPG önbelleği sınırı aşıyor.")
                        output.write(buffer, 0, count)
                    }
                    XmltvParser.parse(output.toByteArray().toString(Charsets.UTF_8))
                }
            } catch (_: Exception) {
                emptyList()
            }
            mainHandler.post {
                if (requestId == epgLoadGeneration && cached.isNotEmpty()) {
                    epgProgrammes = cached
                    renderEntries(searchInput.text.toString())
                    status.text = "Kayıtlı EPG hazır: ${cached.size} program."
                }
            }
        }.start()
    }

    private fun loadEpgGuide() {
        val requestId = ++epgLoadGeneration
        val urls = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
            .getStringSet(KEY_EPG_URLS, emptySet()).orEmpty().toList()
        if (urls.isEmpty()) {
            status.text = "Bu M3U listesinde EPG adresi bulunamadı (url-tvg / x-tvg-url)."
            Toast.makeText(this, "Önce EPG adresi içeren bir IPTV listesi yükle.", Toast.LENGTH_LONG).show()
            return
        }
        status.text = "EPG program rehberi indiriliyor…"
        Thread {
            var parsed: List<XmltvProgramme> = emptyList()
            var failure: String? = null
            var successfulXml: ByteArray? = null
            endpointLoop@ for (endpoint in urls.take(3)) {
                var currentUrl = try {
                    URL(endpoint).also {
                        if (!PlaylistUrlValidator.isValid(it.toExternalForm())) {
                            error("Geçersiz EPG adresi.")
                        }
                    }
                } catch (error: Exception) {
                    failure = error.message ?: "Geçersiz EPG adresi."
                    continue@endpointLoop
                }
                var redirects = 0
                while (true) {
                    var connection: HttpURLConnection? = null
                    try {
                        connection = (currentUrl.openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10000
                            readTimeout = 15000
                            requestMethod = "GET"
                            instanceFollowRedirects = false
                            setRequestProperty("User-Agent", "Albatros40/1.0")
                        }
                        val response = connection.responseCode
                        if (response in listOf(301, 302, 303, 307, 308)) {
                            currentUrl = PlaylistRedirectPolicy.resolve(
                                currentUrl,
                                connection.getHeaderField("Location"),
                                redirects,
                                MAX_REDIRECTS
                            )
                            redirects++
                            continue
                        }
                        if (response !in 200..299) break
                        val bytes = connection.inputStream.use { input ->
                            val output = java.io.ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > 8 * 1024 * 1024) throw IllegalArgumentException("EPG dosyası 8 MB sınırını aşıyor.")
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        }
                        parsed = XmltvParser.parse(bytes.toString(Charsets.UTF_8))
                        if (parsed.isNotEmpty()) {
                            successfulXml = bytes
                            break
                        }
                        break
                    } catch (error: Exception) {
                        failure = error.message ?: "EPG indirilemedi."
                        break
                    } finally {
                        connection?.disconnect()
                    }
                }
                if (parsed.isNotEmpty()) break@endpointLoop
            }
            val xmlToCache = successfulXml
            if (requestId == epgLoadGeneration && parsed.isNotEmpty() && xmlToCache != null) {
                try {
                    openFileOutput(EPG_CACHE_FILE, MODE_PRIVATE).use { it.write(xmlToCache) }
                } catch (_: Exception) {
                    // The guide remains available for this session even if caching fails.
                }
            }
            mainHandler.post {
                if (requestId == epgLoadGeneration && parsed.isNotEmpty()) {
                    epgProgrammes = parsed
                    renderEntries(searchInput.text.toString())
                    status.text = "EPG yüklendi: ${parsed.size} program kaydı."
                    Toast.makeText(this, "Program rehberi yüklendi.", Toast.LENGTH_SHORT).show()
                } else if (requestId == epgLoadGeneration) {
                    status.text = failure ?: "EPG dosyasında okunabilir program bulunamadı."
                    Toast.makeText(this, "EPG yüklenemedi.", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun programmeSummary(entry: M3uEntry): String? {
        val id = entry.tvgId?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val now = System.currentTimeMillis()
        val channelProgrammes = epgProgrammes.filter { it.channelId.equals(id, ignoreCase = true) }
        val current = channelProgrammes.firstOrNull { now >= it.startTimeMillis && now < it.endTimeMillis }
        val next = channelProgrammes.firstOrNull { it.startTimeMillis >= now }
        val clock = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return when {
            current != null -> buildString {
                append("ŞİMDİ ${clock.format(java.util.Date(current.startTimeMillis))} • ${current.title}")
                if (next != null) append("  |  SONRA ${clock.format(java.util.Date(next.startTimeMillis))} • ${next.title}")
            }
            next != null -> "SONRA ${clock.format(java.util.Date(next.startTimeMillis))} • ${next.title}"
            else -> null
        }
    }
    private fun showPlaylistInfo() {
        if (allEntries.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Liste bilgisi")
                .setMessage("Henüz bir M3U/M3U8 listesi yüklenmedi.")
                .setPositiveButton("TAMAM", null)
                .show()
            return
        }

        val categoryCount = allEntries.map(AndroidAutoCatalogue::groupName).distinct().size
        val uniqueStreams = allEntries.map { it.url }.toSet().size
        val duplicateCount = allEntries.size - uniqueStreams
        val radioCount = allEntries.count(AndroidAutoCategory::isRadioEntry)
        val message = buildString {
            appendLine("Toplam kanal: ${allEntries.size}")
            appendLine("Kategori: $categoryCount")
            appendLine("Favori: ${allEntries.count { isFavorite(it) }}")
            appendLine("Radyo eşleşmesi: $radioCount")
            appendLine("Benzersiz yayın adresi: $uniqueStreams")
            if (duplicateCount > 0) appendLine("Tekrarlanan adres kaydı: $duplicateCount")
            append("Bilgi: Ad, kategori ve M3U radyo/ses metadata etiketlerine göre sınıflandırılır.")
        }
        AlertDialog.Builder(this)
            .setTitle("Yüklenen liste")
            .setMessage(message)
            .setPositiveButton("TAMAM", null)
            .show()
    }

    private fun showFavoritesManager() {
        val favorites = allEntries.filter { isFavorite(it) }
        if (favorites.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Favoriler")
                .setMessage("Henüz favori kanal eklenmemiş. Bir kanalın üzerine uzun basarak favorilere ekleyebilirsin.")
                .setPositiveButton("TAMAM", null)
                .show()
            return
        }
        val labels = favorites.map { it.name }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Favori kanallar • ${favorites.size}")
            .setItems(labels) { _, which ->
                val entry = favorites[which]
                AlertDialog.Builder(this)
                    .setTitle("Favoriden çıkarılsın mı?")
                    .setMessage(entry.name)
                    .setNegativeButton("VAZGEÇ", null)
                    .setPositiveButton("ÇIKAR") { _, _ ->
                        favoriteIds.remove(M3uEntryIdentity.forEntry(entry))
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putStringSet(KEY_FAVORITE_IDS, favoriteIds.toSet()).apply()
                        AndroidAutoPlaylistStore.notifyFavoritesUpdated(this)
                        renderEntries(searchInput.text.toString())
                        Toast.makeText(this, "Favoriler güncellendi.", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            .setNeutralButton("TÜMÜNÜ TEMİZLE") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Tüm favoriler temizlensin mi?")
                    .setMessage("Bu işlem geri alınamaz.")
                    .setNegativeButton("İPTAL", null)
                    .setPositiveButton("TEMİZLE") { _, _ ->
                        favoriteIds.clear()
                        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                            .putStringSet(KEY_FAVORITE_IDS, emptySet())
                            .remove(KEY_LEGACY_FAVORITES)
                            .apply()
                        AndroidAutoPlaylistStore.notifyFavoritesUpdated(this)
                        renderEntries(searchInput.text.toString())
                        Toast.makeText(this, "Favoriler temizlendi.", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun showHiddenItemsManager() {
        val hiddenChannels = allEntries.filter { M3uEntryIdentity.forEntry(it) in hiddenChannelIds }
        val hiddenGroups = hiddenGroupNames.toList().sortedWith(String.CASE_INSENSITIVE_ORDER)
        if (hiddenChannels.isEmpty() && hiddenGroups.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Gizlenenler")
                .setMessage("Henüz gizlenen kanal veya kategori yok. Kanal ya da kategori başlığına uzun basarak gizleyebilirsin.")
                .setPositiveButton("TAMAM", null).show()
            return
        }
        val labels = hiddenGroups.map { "Kategori: $it" } + hiddenChannels.map { "Kanal: ${it.name}" }
        AlertDialog.Builder(this).setTitle("Gizlenen öğeler • ${labels.size}")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which < hiddenGroups.size) {
                    hiddenGroupNames.remove(hiddenGroups[which])
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putStringSet(KEY_HIDDEN_GROUP_NAMES, hiddenGroupNames.toSet()).apply()
                } else {
                    val entry = hiddenChannels[which - hiddenGroups.size]
                    hiddenChannelIds.remove(M3uEntryIdentity.forEntry(entry))
                    getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putStringSet(KEY_HIDDEN_CHANNEL_IDS, hiddenChannelIds.toSet()).apply()
                }
                renderEntries(searchInput.text.toString())
                Toast.makeText(this, "Öğe yeniden gösteriliyor", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("TÜMÜNÜ GERİ YÜKLE") { _, _ ->
                hiddenChannelIds.clear(); hiddenGroupNames.clear()
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                    .putStringSet(KEY_HIDDEN_CHANNEL_IDS, emptySet()).putStringSet(KEY_HIDDEN_GROUP_NAMES, emptySet()).apply()
                renderEntries(searchInput.text.toString())
                Toast.makeText(this, "Gizlenenlerin tamamı geri yüklendi", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("KAPAT", null).show()
    }

    private fun isFavorite(entry: M3uEntry): Boolean =
        FavoriteChannelIdentity.isFavorite(favoriteIds, entry)

    private fun resetFilters() {
        favoritesOnly = false
        radioOnly = false
        hideDuplicateStreams = false
        selectedCategory = null
        selectedContentType = XtreamContentType.ALL
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putBoolean(KEY_FAVORITE_IDS_ONLY, false)
            .putBoolean(KEY_RADIO_ONLY, false)
            .putBoolean(KEY_HIDE_DUPLICATES, false)
            .remove(KEY_SELECTED_CATEGORY)
            .putString(KEY_XTREAM_CONTENT_TYPE, XtreamContentType.ALL.name)
            .apply()
        favoritesButton.text = "★ FAVORİLERİ GÖSTER"
        radioButton.text = "RADYO İSTASYONLARINA GEÇ"
        updateDuplicatesButtonLabel()
        updateCategoryButtonLabel()
        updateContentTypeButtonLabel()
        searchInput.text.clear()
        renderEntries("")
        status.text = "Filtreler sıfırlandı; tüm kanallar gösteriliyor."
    }

    private fun showCategoryFilter() {
        val categories = allEntries
            .map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        val options = listOf("Tüm kategoriler") + categories
        val selectedIndex = selectedCategory?.let { selected ->
            categories.indexOfFirst { it.equals(selected, ignoreCase = true) }.let { if (it >= 0) it + 1 else 0 }
        } ?: 0
        AlertDialog.Builder(this)
            .setTitle("Kategori filtresi")
            .setSingleChoiceItems(options.toTypedArray(), selectedIndex) { dialog, which ->
                selectedCategory = if (which == 0) null else categories[which - 1]
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().apply {
                    if (selectedCategory == null) remove(KEY_SELECTED_CATEGORY)
                    else putString(KEY_SELECTED_CATEGORY, selectedCategory)
                }.apply()
                updateCategoryButtonLabel()
                renderEntries(searchInput.text.toString())
                dialog.dismiss()
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun updateCategoryButtonLabel() {
        categoryButton.text = selectedCategory?.let { "KATEGORİ: $it" } ?: "KATEGORİ: TÜMÜ"
    }

    private fun showContentTypeFilter() {
        val options = XtreamContentType.values()
        val selectedIndex = options.indexOf(selectedContentType).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Xtream içerik türü")
            .setSingleChoiceItems(options.map { it.label }.toTypedArray(), selectedIndex) { dialog, which ->
                selectedContentType = options[which]
                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putString(KEY_XTREAM_CONTENT_TYPE, selectedContentType.name).apply()
                updateContentTypeButtonLabel()
                renderEntries(searchInput.text.toString())
                dialog.dismiss()
            }
            .setNegativeButton("KAPAT", null)
            .show()
    }

    private fun updateContentTypeButtonLabel() {
        contentTypeButton.text = "İÇERİK: ${selectedContentType.label}"
    }

    private fun updateDuplicatesButtonLabel() {
        duplicatesButton.text = if (hideDuplicateStreams) "TEKRARLAR: GİZLİ" else "TEKRARLAR: GÖSTER"
    }

    private fun updateSortButtonLabel() {
        sortButton.text = if (alphabeticalSort) "SIRALAMA: A-Z" else "SIRALAMA: LİSTE"
    }

    private fun updateViewButtonLabel() {
        viewButton.text = if (compactView) "GÖRÜNÜM: KOMPAKT" else "GÖRÜNÜM: RAHAT"
    }

    private var highlightedEntry: M3uEntry? = null

    private fun updateSelectedRowHighlight() {
        if (!::channelRowsAdapter.isInitialized) return
        val previous = highlightedEntry
        val current = selectedEntry
        highlightedEntry = current
        channelRowsAdapter.notifySelectionChanged(previous, current)
    }

    private fun updateGroupsButtonLabel() {
        val groupNames = allEntries.map(AndroidAutoCatalogue::groupName).toSet()
        val allCollapsed = groupNames.isNotEmpty() && groupNames.all { it in collapsedGroups }
        groupsButton.text = if (allCollapsed) "KATEGORİLERİ AÇ" else "KATEGORİLERİ DARALT"
    }

    private fun renderEntries(query: String) {
        val normalizedQuery = query.trim()
        val searchedEntries = if (normalizedQuery.isEmpty()) allEntries else allEntries.filter {
            it.name.contains(normalizedQuery, ignoreCase = true) ||
                (it.group?.contains(normalizedQuery, ignoreCase = true) == true) ||
                (it.tvgId?.contains(normalizedQuery, ignoreCase = true) == true)
        }
        val favoriteFiltered = if (favoritesOnly) searchedEntries.filter { isFavorite(it) } else searchedEntries
        val uniqueFiltered = if (hideDuplicateStreams) favoriteFiltered.distinctBy { it.url } else favoriteFiltered
        val radioFiltered = when { musicOnly -> uniqueFiltered.filter(::isMusicEntry); radioOnly -> uniqueFiltered.filter(AndroidAutoCategory::isRadioEntry); else -> uniqueFiltered }
        val contentFiltered = if (selectedContentType == XtreamContentType.ALL) radioFiltered else radioFiltered.filter { XtreamContentType.classify(it) == selectedContentType }
        val visibleEntries = contentFiltered.filter { entry ->
            M3uEntryIdentity.forEntry(entry) !in hiddenChannelIds &&
                AndroidAutoCatalogue.groupName(entry) !in hiddenGroupNames
        }
        val categoryFiltered = selectedCategory?.let { category ->
            visibleEntries.filter { AndroidAutoCatalogue.groupName(it).equals(category, ignoreCase = true) }
        } ?: visibleEntries
        val entries = if (alphabeticalSort) {
            categoryFiltered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        } else categoryFiltered
        displayedEntries = entries
        updateGroupsButtonLabel()

        val rows = mutableListOf<ChannelListRow>()
        val categoryCount = entries.map(AndroidAutoCatalogue::groupName).distinct().size
        val listTitle = when { musicOnly -> "MÜZİK PARÇALARI"; radioOnly -> "RADYO İSTASYONLARI"; else -> "TV KANALLARI" }
        val itemTitle = when { musicOnly -> "PARÇA"; radioOnly -> "İSTASYON"; else -> "KANAL" }
        rows += ChannelListRow(
            ChannelRowType.TYPE_SUMMARY,
            "$listTitle  •  ${entries.size} $itemTitle  •  ${categoryCount} KATEGORİ"
        )
        if (entries.isEmpty()) {
            if (allEntries.isNotEmpty()) {
                val emptyText = when {
                    selectedCategory != null -> "Seçili kategoride eşleşen kanal bulunamadı."
                    musicOnly -> "Bu listede M3U içinde açıkça ses/müzik olarak etiketlenmiş parça bulunamadı."
                    radioOnly -> "Bu listede radyo adı, kategori veya ses etiketiyle eşleşen kanal bulunamadı."
                    favoritesOnly -> "Henüz favori kanal eklenmemiş."
                    else -> "Aramayla eşleşen kanal bulunamadı."
                }
                rows += ChannelListRow(ChannelRowType.TYPE_EMPTY, emptyText)
            }
            channelRowsAdapter.submitRows(rows)
            return
        }

        val grouped = entries.groupBy(AndroidAutoCatalogue::groupName)
        val orderedGroups = if (alphabeticalSort) grouped.toSortedMap(String.CASE_INSENSITIVE_ORDER) else grouped
        orderedGroups.forEach { (groupName, groupEntries) ->
            val isCollapsed = groupName in collapsedGroups
            rows += ChannelListRow(
                ChannelRowType.TYPE_GROUP,
                "${if (isCollapsed) "▸" else "▾"}  $groupName  •  ${groupEntries.size}",
                groupName = groupName
            )
            if (isCollapsed) return@forEach
            groupEntries.forEachIndexed { index, entry ->
                rows += ChannelListRow(ChannelRowType.TYPE_CHANNEL, entry = entry, index = index + 1)
                rows += ChannelListRow(ChannelRowType.TYPE_DIVIDER)
            }
        }
        channelRowsAdapter.submitRows(rows)
    }

    private data class ChannelListRow(
        val type: Int,
        val title: String = "",
        val entry: M3uEntry? = null,
        val index: Int = 0,
        val groupName: String? = null
    )

    private object ChannelRowType {
        const val TYPE_SUMMARY = 0
        const val TYPE_EMPTY = 1
        const val TYPE_GROUP = 2
        const val TYPE_CHANNEL = 3
        const val TYPE_DIVIDER = 4
    }

    private inner class ChannelRowsAdapter : RecyclerView.Adapter<ChannelRowHolder>() {
        private val rows = mutableListOf<ChannelListRow>()

        fun submitRows(newRows: List<ChannelListRow>) {
            rows.clear()
            rows.addAll(newRows)
            // A full list rebind reflects selectedEntry; keep the incremental
            // selection baseline in sync for the next channel change.
            highlightedEntry = selectedEntry
            notifyDataSetChanged()
        }

        fun positionOf(entry: M3uEntry): Int =
            rows.indexOfFirst { it.type == ChannelRowType.TYPE_CHANNEL && it.entry == entry }

        fun notifySelectionChanged(previous: M3uEntry?, current: M3uEntry?) {
            val previousPosition = previous?.let(::positionOf) ?: RecyclerView.NO_POSITION
            val currentPosition = current?.let(::positionOf) ?: RecyclerView.NO_POSITION
            if (previousPosition != RecyclerView.NO_POSITION) notifyItemChanged(previousPosition)
            if (currentPosition != RecyclerView.NO_POSITION && currentPosition != previousPosition) {
                notifyItemChanged(currentPosition)
            }
        }

        override fun getItemViewType(position: Int): Int = rows[position].type

        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ChannelRowHolder {
            return ChannelRowHolder(FrameLayout(this@MainActivity))
        }

        override fun getItemCount(): Int = rows.size

        override fun onBindViewHolder(holder: ChannelRowHolder, position: Int) {
            val item = rows[position]
            clearLogoRequests(holder)
            holder.container.removeAllViews()
            when (item.type) {
                ChannelRowType.TYPE_SUMMARY -> {
                    val summary = TextView(this@MainActivity).apply {
                        text = item.title
                        textSize = 12f
                        setTextColor(muted)
                        setPadding(dp(6), dp(10), dp(6), dp(8))
                        contentDescription = "Gösterilen kanal sayısı: ${displayedEntries.size}, kategori sayısı: ${displayedEntries.map { it.group?.takeIf(String::isNotBlank) ?: "Diğer" }.distinct().size}"
                    }
                    holder.container.addView(summary)
                }
                ChannelRowType.TYPE_EMPTY -> {
                    val empty = TextView(this@MainActivity).apply {
                        text = item.title
                        textSize = 14f
                        setTextColor(muted)
                        setPadding(dp(8), dp(16), dp(8), dp(16))
                    }
                    holder.container.addView(empty)
                }
                ChannelRowType.TYPE_GROUP -> {
                    val heading = TextView(this@MainActivity).apply {
                        text = item.title
                        textSize = 17f
                        setTextColor(turquoise)
                        setPadding(dp(4), dp(16), dp(4), dp(8))
                        isClickable = true
                        isFocusable = true
                        val groupName = item.groupName.orEmpty()
                        val isCollapsed = groupName in collapsedGroups
                        contentDescription = if (isCollapsed) "Kategoriyi genişlet: $groupName" else "Kategoriyi daralt: $groupName"
                        setOnLongClickListener {
                            val menu = android.widget.PopupMenu(this@MainActivity, this)
                            menu.menu.add("Bu kategoriyi M3U olarak kopyala").setOnMenuItemClickListener {
                                val groupEntries = displayedEntries.filter {
                                    AndroidAutoCatalogue.groupName(it) == groupName
                                }
                                copyPlaylistEntries(groupEntries, groupName)
                                true
                            }
                            menu.menu.add("Bu kategoriyi gizle").setOnMenuItemClickListener {
                                hiddenGroupNames.add(groupName)
                                getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                                    .putStringSet(KEY_HIDDEN_GROUP_NAMES, hiddenGroupNames.toSet()).apply()
                                renderEntries(searchInput.text.toString())
                                Toast.makeText(this@MainActivity, "$groupName kategorisi gizlendi", Toast.LENGTH_SHORT).show()
                                true
                            }
                            menu.show()
                            true
                        }
                        setOnClickListener {
                            if (!collapsedGroups.add(groupName)) collapsedGroups.remove(groupName)
                            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
                                .putStringSet(KEY_COLLAPSED_GROUPS, collapsedGroups.toSet()).apply()
                            updateGroupsButtonLabel()
                            renderEntries(searchInput.text.toString())
                        }
                    }
                    holder.container.addView(heading)
                }
                ChannelRowType.TYPE_CHANNEL -> {
                    val entry = item.entry ?: return
                    val row = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(10), dp(if (compactView) 3 else 8), dp(8), dp(if (compactView) 3 else 8))
                        if (entry == selectedEntry) setBackgroundColor(Color.rgb(20, 75, 91))
                        isClickable = true
                        isFocusable = true
                        contentDescription = "Kanalı seç: ${entry.name}"
                    }
                    val logoSize = ((if (compactView) 34 else 48) * resources.displayMetrics.density).toInt()
                    val logo = ImageView(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(logoSize, logoSize)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setBackgroundColor(Color.rgb(22, 48, 68))
                        val logoUrl = entry.logoUrl?.takeIf {
                            it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
                        }
                        if (logoUrl != null) {
                            Glide.with(this@MainActivity)
                                .load(logoUrl)
                                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                                .centerInside()
                                .into(this)
                        }
                    }
                    row.addView(logo)
                    val textColumn = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(8), dp(if (compactView) 1 else 5), dp(4), dp(if (compactView) 1 else 5))
                    }
                    val label = TextView(this@MainActivity).apply {
                        text = "${if (isFavorite(entry)) "★" else "☆"}  ${item.index}. ${entry.name}"
                        textSize = if (compactView) 13f else 15f
                        setTextColor(white)
                        maxLines = 2
                    }
                    textColumn.addView(label)
                    val programmeText = programmeSummary(entry)
                    if (programmeText != null) {
                        val programme = TextView(this@MainActivity).apply {
                            text = programmeText
                            textSize = 10f
                            setTextColor(turquoise)
                            maxLines = 2
                        }
                        textColumn.addView(programme)
                    }
                    val secondaryText = entry.tvgId?.takeIf { it.isNotBlank() } ?: entry.group?.takeIf { it.isNotBlank() }
                    if (!compactView && secondaryText != null) {
                        val detail = TextView(this@MainActivity).apply {
                            text = secondaryText
                            textSize = 11f
                            setTextColor(muted)
                            maxLines = 1
                        }
                        textColumn.addView(detail)
                    }
                    row.addView(textColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                    row.setOnLongClickListener {
                        val popup = android.widget.PopupMenu(this@MainActivity, row)
                        val identity = M3uEntryIdentity.forEntry(entry)
                        popup.menu.add(if (isFavorite(entry)) "Favorilerden çıkar" else "Favorilere ekle").setOnMenuItemClickListener {
                            if (favoriteIds.add(identity)) Toast.makeText(this@MainActivity, "Favorilere eklendi", Toast.LENGTH_SHORT).show()
                            else { favoriteIds.remove(identity); Toast.makeText(this@MainActivity, "Favorilerden çıkarıldı", Toast.LENGTH_SHORT).show() }
                            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putStringSet(KEY_FAVORITE_IDS, favoriteIds.toSet()).apply()
                            AndroidAutoPlaylistStore.notifyFavoritesUpdated(this@MainActivity)
                            renderEntries(searchInput.text.toString())
                            true
                        }
                        popup.menu.add("Bu kanalı M3U olarak kopyala").setOnMenuItemClickListener {
                            copyPlaylistEntries(listOf(entry), entry.name)
                            true
                        }
                        popup.menu.add("Bu kanalı gizle").setOnMenuItemClickListener {
                            hiddenChannelIds.add(identity)
                            getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit().putStringSet(KEY_HIDDEN_CHANNEL_IDS, hiddenChannelIds.toSet()).apply()
                            renderEntries(searchInput.text.toString())
                            Toast.makeText(this@MainActivity, "Kanal gizlendi", Toast.LENGTH_SHORT).show()
                            true
                        }
                        popup.show()
                        true
                    }
                    row.setOnClickListener {
                        when (XtreamContentType.classify(entry)) {
                            XtreamContentType.SERIES -> showSeriesSeasons(entry)
                            XtreamContentType.MOVIES -> showMovieDetails(entry)
                            else -> {
                                selectedEntry = entry
                                playEntry(entry)
                                updateSelectedRowHighlight()
                            }
                        }
                    }
                    holder.container.addView(row)
                }
                ChannelRowType.TYPE_DIVIDER -> {
                    val divider = View(this@MainActivity).apply {
                        setBackgroundColor(Color.rgb(38, 63, 83))
                    }
                    holder.container.addView(divider, FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT, dp(1)
                    ))
                }
            }
        }

        private fun clearLogoRequests(holder: ChannelRowHolder) {
            for (index in 0 until holder.container.childCount) {
                val child = holder.container.getChildAt(index)
                if (child is LinearLayout) {
                    for (childIndex in 0 until child.childCount) {
                        val nested = child.getChildAt(childIndex)
                        if (nested is ImageView) Glide.with(this@MainActivity).clear(nested)
                    }
                }
            }
        }

        override fun onViewRecycled(holder: ChannelRowHolder) {
            clearLogoRequests(holder)
            holder.container.removeAllViews()
            super.onViewRecycled(holder)
        }

    }

    private class ChannelRowHolder(val container: FrameLayout) : RecyclerView.ViewHolder(container)

    private fun openAlbatrosYouTube(query: String = "", music: Boolean = false) {
        startActivity(Intent(this, YoutubePlayerActivity::class.java).apply {
            putExtra(YoutubePlayerActivity.EXTRA_MUSIC_MODE, music)
            if (query.isNotBlank()) putExtra(YoutubePlayerActivity.EXTRA_VIDEO_URL, query)
        })
    }

    private fun handleSteeringAssistantIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_STEERING_VOICE_ASSISTANT, false) != true) return
        intent.removeExtra(EXTRA_STEERING_VOICE_ASSISTANT)
        mainHandler.post {
            if (!isFinishing && !isDestroyed) confirmParkedAndStartVoiceCommand()
        }
    }

    private fun isMusicEntry(entry: M3uEntry): Boolean {
        val label = "${entry.group.orEmpty()} ${entry.name}"
        if (Regex("\\b(?:radio|radyo|fm)\\b", RegexOption.IGNORE_CASE).containsMatchIn(label)) return false
        return entry.attributes.any { (key, value) ->
            key.trim().lowercase(java.util.Locale.ROOT) in setOf("type", "tvg-type", "channel-type", "channel_type", "media-type", "media_type", "content-type", "content_type") &&
                (value.trim().equals("audio", true) || value.trim().startsWith("audio/", true))
        }
    }
    private fun updateMediaModeVisuals() {
        audioVisualizer?.apply {
            visibility = if (radioOnly) View.VISIBLE else View.GONE
            setAccent(if (musicOnly) Color.rgb(255, 190, 75) else Color.rgb(31, 190, 184))
            setPlaying(mediaController?.isPlaying == true && radioOnly)
        }
    }

    /** Playback-state animation; no microphone or raw audio capture is used. */
    private class AudioVisualizerView(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var playing = false
        private var accent = Color.rgb(31, 190, 184)
        private val startedAt = android.os.SystemClock.uptimeMillis()
        fun setPlaying(value: Boolean) { if (playing != value) { playing = value; invalidate() } }
        fun setAccent(value: Int) { accent = value; invalidate() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val count = 30
            val gap = width * 0.012f
            val barWidth = ((width - gap * (count - 1)) / count).coerceAtLeast(1f)
            val center = height / 2f
            val phase = (android.os.SystemClock.uptimeMillis() - startedAt) / 260.0
            paint.color = accent
            for (i in 0 until count) {
                val wave = (kotlin.math.sin(phase + i * 0.48) + 1.0) / 2.0
                val wave2 = (kotlin.math.sin(phase * 0.63 - i * 0.31) + 1.0) / 2.0
                val factor = if (playing) 0.18 + wave * 0.68 + wave2 * 0.14 else 0.10
                val h = (height * factor).toFloat().coerceIn(dp(5).toFloat(), height.toFloat())
                val left = i * (barWidth + gap)
                paint.alpha = if (playing) 210 else 75
                canvas.drawRoundRect(left, center - h / 2f, left + barWidth, center + h / 2f, barWidth / 2f, barWidth / 2f, paint)
            }
            if (playing && isShown) postInvalidateDelayed(45L)
        }
        private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
    }

    companion object {
        private const val REQUEST_PLAYLIST = 4102
        private const val REQUEST_EXPORT_FAVORITES = 4103
        private const val REQUEST_EXPORT_PLAYLIST = 4104
        private const val REQUEST_EXPORT_VISIBLE = 4105
        private const val REQUEST_POST_NOTIFICATIONS = 4106
        private const val REQUEST_SPEED_LOCATION = 4107
        private const val REQUEST_SPEED_NOTIFICATIONS = 4108
        private const val REQUEST_VOICE_COMMAND = 4109
        private const val REQUEST_WEATHER_LOCATION = 4110
        private const val REQUEST_STEERING_NOTIFICATIONS = 4111
        private const val REQUEST_VOICE_AUDIO_PERMISSION = 4112
        private const val DEFAULT_TURKEY_TV_URL = "https://iptv-org.github.io/iptv/countries/tr.m3u"
        private const val STATE_SEARCH_QUERY = "activity_search_query"
        private const val KEY_NOTIFICATION_PERMISSION_ASKED = "notification_permission_asked"
        private const val KEY_SPEED_LIMIT_ENABLED = "speed_limit_warning_enabled"
        private const val KEY_SPEED_LIMIT_KMH = "speed_limit_warning_kmh"
        private const val KEY_VOICE_ASSISTANT_ENABLED = "voice_assistant_enabled"
        private const val KEY_STEERING_WHEEL_SHORTCUT_ENABLED = "steering_wheel_shortcut_enabled"
        private const val KEY_VOICE_PARKED_CONFIRMATION_ACCEPTED = "voice_parked_confirmation_accepted"
        private const val KEY_VOICE_MIC_PERMISSION_ASKED = "voice_mic_permission_asked"
        const val EXTRA_STEERING_VOICE_ASSISTANT = "extra_steering_voice_assistant"
        const val EXTRA_VOICE_ONLY = "extra_voice_only_host"
        private const val KEY_YOUTUBE_MOLA_PLAYER_ENABLED = "youtube_mola_player_enabled"
        private const val KEY_VIDEO_RESIZE_MODE = "video_resize_mode"
        const val EXTRA_OPEN_RADIO_MODE = "open_radio_mode"
        const val EXTRA_OPEN_MEDIA_SCREEN = "open_media_screen"
        private const val PREFERENCES = "albatros40_preferences"
        private const val KEY_LAST_PLAYLIST = "last_playlist_uri"
        private const val KEY_LAST_PLAYLIST_URL = "last_playlist_url"
        private const val KEY_EPG_URLS = "playlist_epg_urls"
        private const val EPG_CACHE_FILE = "mola_epg_cache.xml"
        private const val KEY_LAST_CHANNEL_URL = "last_channel_url"
        private const val KEY_LAST_CHANNEL_NAME = "last_channel_name"
        private const val KEY_FAVORITE_IDS = "favorite_channel_ids"
        private const val KEY_LEGACY_FAVORITES = "favorite_channel_urls"
        private const val KEY_FAVORITE_IDS_ONLY = "favorites_only_filter"
        private const val KEY_RADIO_ONLY = "radio_only_filter"
        private const val KEY_HIDE_DUPLICATES = "hide_duplicate_streams"
        private const val KEY_SELECTED_CATEGORY = "selected_channel_category"
        private const val KEY_XTREAM_CONTENT_TYPE = "xtream_content_type_filter"
        private const val KEY_SHUFFLE = "shuffle_playback_enabled"
        private const val KEY_REPEAT = "repeat_playback_enabled"
        private const val KEY_REPEAT_MODE = "repeat_playback_mode"
        private const val KEY_SORT_ALPHABETICAL = "alphabetical_channel_sort"
        private const val KEY_COMPACT_VIEW = "compact_channel_view"
        private const val KEY_COLLAPSED_GROUPS = "collapsed_channel_groups"
        private const val KEY_HIDDEN_CHANNEL_IDS = "hidden_channel_ids"
        private const val KEY_HIDDEN_GROUP_NAMES = "hidden_group_names"
        private const val KEY_RECENT_CHANNELS = "recent_played_channels"
        private const val KEY_SLEEP_TIMER_DEADLINE = "sleep_timer_deadline_ms"
        private const val MAX_RECENT_CHANNELS = 20
        private const val MAX_PLAYLIST_BYTES = 8 * 1024 * 1024
        private const val MAX_SHARED_PLAYLISTS = 50
        private const val MAX_REDIRECTS = 5
    }
}
