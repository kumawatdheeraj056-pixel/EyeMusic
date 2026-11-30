package com.example.eyemusic

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

class MainActivityOld : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var player: ExoPlayer
    private lateinit var miniTitle: TextView
    private lateinit var miniArtist: TextView
    private lateinit var playButton: TextView
    private lateinit var searchBox: EditText
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val tracks = mutableListOf<Track>()
    private var current = -1
    private var page = "Home"

    data class Track(val title: String, val artist: String, val image: String, val preview: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(248,245,239)
        window.navigationBarColor = Color.rgb(239,233,223)
        window.decorView.systemUiVisibility = 0
        player = ExoPlayer.Builder(this).build()
        buildApp()
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int = Color.rgb(55,43,36), bold: Boolean = false): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun buildApp() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(248,245,239))
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(12))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val mini = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(Color.rgb(232,224,211))
        }
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        miniTitle = text("Choose a song", 14f, Color.rgb(55,43,36), true)
        miniArtist = text("EyeMusic", 11f, Color.rgb(130,112,96))
        info.addView(miniTitle)
        info.addView(miniArtist)
        mini.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        playButton = text("▶", 25f, Color.rgb(55,43,36), true)
        playButton.setOnClickListener { togglePlayback() }
        mini.addView(playButton)
        mini.setOnClickListener { showPlayer() }
        root.addView(mini, LinearLayout.LayoutParams(-1, dp(58)))

        val nav = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(239,233,223))
        }
        listOf("⌂\nHome", "⌕\nSearch", "▤\nLibrary").forEach { item ->
            val b = text(item, 12f, Color.rgb(130,112,96), true)
            b.gravity = Gravity.CENTER
            b.setPadding(0, dp(9), 0, dp(8))
            b.setOnClickListener {
                when (item.substringAfter("\n")) {
                    "Home" -> showHome()
                    "Search" -> showSearch()
                    else -> showLibrary()
                }
            }
            nav.addView(b, LinearLayout.LayoutParams(0, dp(58), 1f))
        }
        root.addView(nav)
        setContentView(root)
    }

    private fun heading(value: String) {
        content.addView(text(value, 25f, Color.rgb(55,43,36), true).apply {
            setPadding(0, dp(10), 0, dp(16))
        })
    }

    private fun section(value: String) {
        content.addView(text(value, 19f, Color.rgb(55,43,36), true).apply {
            setPadding(0, dp(20), 0, dp(12))
        })
    }

    private fun showHome() {
        page = "Home"
        content.removeAllViews()
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(text("EyeMusic", 29f, Color.rgb(125,82,60), true), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("♫", 28f, Color.rgb(55,43,36), true))
        content.addView(top)
        content.addView(text("Good music. Good mood.", 14f, Color.rgb(130,112,96)).apply {
            setPadding(0, dp(5), 0, dp(18))
        })
        section("Made for you")
        val cards = listOf("Chill", "Pop Hits", "Focus", "Love Songs")
        cards.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { index, name ->
                val tile = TextView(this).apply {
                    text = "♫   $name"
                    textSize = 15f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(55,43,36))
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), 0, dp(8), 0)
                    setBackgroundColor(listOf(Color.rgb(83,52,112), Color.rgb(30,90,85), Color.rgb(70,70,70), Color.rgb(120,55,70))[cards.indexOf(name)])
                    setOnClickListener { showSearch(name) }
                }
                val lp = LinearLayout.LayoutParams(0, dp(66), 1f)
                if (index == 0) lp.marginEnd = dp(8) else lp.marginStart = dp(8)
                row.addView(tile, lp)
            }
            content.addView(row)
            content.addView(View(this), LinearLayout.LayoutParams(1, dp(9)))
        }
        section("Popular music previews")
        addTrackSearch("The Weeknd")
        section("Discover music")
        addTrackSearch("Arijit Singh")
        addTrackSearch("Taylor Swift")
    }

    private fun addTrackSearch(query: String) {
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
        }
        row.addView(text("♫   $query", 15f, Color.rgb(55,43,36), true), LinearLayout.LayoutParams(0, dp(48), 1f))
        val button = TextView(this).apply {
            text = "Explore  ›"
            textSize = 13f
            setTextColor(Color.rgb(125,82,60))
            setOnClickListener { showSearch(query) }
        }
        row.addView(button)
        content.addView(row)
    }

    private fun showSearch(initial: String = "") {
        page = "Search"
        content.removeAllViews()
        heading("Search")
        searchBox = EditText(this).apply {
            hint = "What do you want to listen to?"
            textSize = 15f
            setSingleLine(true)
            setTextColor(Color.rgb(55,43,36))
            setHintTextColor(Color.rgb(130,112,96))
            setPadding(dp(14), 0, dp(14), 0)
            setBackgroundColor(Color.rgb(55,43,36))
            setHintTextColor(Color.DKGRAY)
            setTextColor(Color.rgb(239,233,223))
        }
        content.addView(searchBox, LinearLayout.LayoutParams(-1, dp(50)))
        val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(results)
        fun search(q: String) {
            if (q.isBlank()) return
            results.removeAllViews()
            results.addView(text("Searching...", 14f, Color.rgb(130,112,96)).apply {
                setPadding(0, dp(18), 0, dp(12))
            })
            executor.execute {
                try {
                    val encoded = URLEncoder.encode(q, "UTF-8")
                    val connection = URL("https://itunes.apple.com/search?term=$encoded&entity=song&limit=25").openConnection() as HttpURLConnection
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000
                    val data = connection.inputStream.bufferedReader().use { it.readText() }
                    connection.disconnect()
                    val json = JSONObject(data)
                    val array = json.getJSONArray("results")
                    val found = mutableListOf<Track>()
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        val preview = item.optString("previewUrl")
                        if (preview.isNotBlank()) {
                            found.add(Track(
                                item.optString("trackName", "Unknown"),
                                item.optString("artistName", "Unknown artist"),
                                item.optString("artworkUrl100", ""),
                                preview
                            ))
                        }
                    }
                    handler.post {
                        results.removeAllViews()
                        if (found.isEmpty()) {
                            results.addView(text("No previews found. Try another search.", 14f, Color.rgb(130,112,96)))
                        } else {
                            tracks.clear()
                            tracks.addAll(found)
                            found.forEachIndexed { index, track -> addResult(results, track, index) }
                        }
                    }
                } catch (e: Exception) {
                    handler.post {
                        results.removeAllViews()
                        results.addView(text("Couldn't load results. Check your internet and try again.", 14f, Color.rgb(130,112,96)))
                    }
                }
            }
        }
        var last = ""
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim() ?: ""
                if (q.length >= 2 && q != last) {
                    last = q
                    handler.removeCallbacksAndMessages("search")
                    handler.postDelayed({ search(q) }, 600)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        if (initial.isNotBlank()) {
            searchBox.setText(initial)
            search(initial)
        } else {
            section("Browse all")
            listOf("Bollywood", "Pop", "Hip-Hop", "Romantic", "Workout", "Chill").forEach { genre ->
                val item = text("♫   $genre", 16f, Color.rgb(55,43,36), true).apply {
                    setPadding(dp(14), dp(15), 0, dp(15))
                    setBackgroundColor(Color.rgb(235,228,216))
                    setOnClickListener { searchBox.setText(genre) }
                }
                val lp = LinearLayout.LayoutParams(-1, dp(54))
                lp.bottomMargin = dp(8)
                results.addView(item, lp)
            }
        }
    }

    private fun addResult(parent: LinearLayout, track: Track, index: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(9), 0, dp(9))
        }
        val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info.addView(text(track.title, 14f, Color.rgb(55,43,36), true))
        info.addView(text(track.artist + "  •  Preview", 12f, Color.rgb(130,112,96)))
        row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("▶", 22f, Color.rgb(125,82,60), true).apply {
            setPadding(dp(12), 0, dp(8), 0)
            setOnClickListener { playTrack(track, index) }
        })
        row.setOnClickListener { playTrack(track, index) }
        parent.addView(row)
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(48,48,48)) }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun playTrack(track: Track, index: Int) {
        try {
            current = index
            player.setMediaItem(MediaItem.fromUri(track.preview))
            player.prepare()
            player.play()
            miniTitle.text = track.title
            miniArtist.text = track.artist + " • Preview"
            playButton.text = "Ⅱ"
            Toast.makeText(this, "Playing preview", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to play this preview", Toast.LENGTH_SHORT).show()
        }
    }

    private fun togglePlayback() {
        if (player.isPlaying) {
            player.pause()
            playButton.text = "▶"
        } else if (player.mediaItemCount > 0) {
            player.play()
            playButton.text = "Ⅱ"
        } else {
            showSearch()
        }
    }

    private fun showPlayer() {
        content.removeAllViews()
        heading("Now Playing")
        content.addView(text("♫", 100f, Color.rgb(125,82,60), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(50), 0, dp(40))
        })
        content.addView(miniTitle.let { text(it.text.toString(), 22f, Color.rgb(55,43,36), true) }.apply { gravity = Gravity.CENTER })
        content.addView(miniArtist.let { text(it.text.toString(), 14f, Color.rgb(130,112,96)) }.apply { gravity = Gravity.CENTER })
        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(30), 0, dp(20))
        }
        val play = text(if (player.isPlaying) "Ⅱ" else "▶", 42f, Color.rgb(125,82,60), true)
        play.setOnClickListener {
            togglePlayback()
            play.text = if (player.isPlaying) "Ⅱ" else "▶"
        }
        controls.addView(play)
        content.addView(controls)
        content.addView(text("These are short music previews provided by Apple iTunes.", 12f, Color.rgb(130,112,96)).apply {
            gravity = Gravity.CENTER
        })
    }

    private fun showLibrary() {
        page = "Library"
        content.removeAllViews()
        heading("Your Library")
        content.addView(text("Your music will appear here as you discover and play tracks.", 15f, Color.rgb(130,112,96)))
        val button = TextView(this).apply {
            text = "Explore music  ›"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(125,82,60))
            setPadding(0, dp(25), 0, dp(10))
            setOnClickListener { showSearch() }
        }
        content.addView(button)
    }

    override fun onDestroy() {
        player.release()
        executor.shutdownNow()
        super.onDestroy()
    }
}
