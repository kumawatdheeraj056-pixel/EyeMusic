package com.example.eyemusic

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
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

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var player: ExoPlayer
    private lateinit var miniTitle: TextView
    private lateinit var miniArtist: TextView
    private lateinit var playButton: TextView
    private val executor = Executors.newFixedThreadPool(3)
    private val handler = Handler(Looper.getMainLooper())
    private val liked = linkedMapOf<String, Track>()
    private var currentTrack: Track? = null
    private var page = "Home"

    data class Track(val title: String, val artist: String, val image: String, val preview: String)

    private val bg = Color.rgb(17, 17, 17)
    private val panel = Color.rgb(31, 31, 31)
    private val white = Color.WHITE
    private val muted = Color.rgb(175, 175, 175)
    private val pink = Color.rgb(235, 55, 135)
    private val green = Color.rgb(0, 115, 91)
    private val blue = Color.rgb(45, 72, 165)
    private val purple = Color.rgb(125, 0, 210)
    private val orange = Color.rgb(117, 48, 14)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        player = ExoPlayer.Builder(this).build()
        buildApp()
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int = white, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            includeFontPadding = false
        }

    private fun shape(color: Int, radius: Int = 14, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun gap(height: Int) {
        content.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun buildApp() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundColor(bg)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val mini = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(12), dp(8))
            background = shape(orange, 13)
        }
        val art = TextView(this).apply {
            text = "♫"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = shape(Color.rgb(160, 91, 45), 9)
        }
        mini.addView(art, LinearLayout.LayoutParams(dp(46), dp(46)))
        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        miniTitle = text("Choose a song", 13f, white, true)
        miniArtist = text("Discover music on EyeMusic", 11f, Color.rgb(225, 205, 190))
        details.addView(miniTitle)
        details.addView(View(this), LinearLayout.LayoutParams(1, dp(4)))
        details.addView(miniArtist)
        mini.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
        playButton = text("▶", 23f, white, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { togglePlayback() }
        }
        mini.addView(playButton, LinearLayout.LayoutParams(dp(42), dp(46)))
        mini.setOnClickListener { showPlayer() }
        val miniWrap = LinearLayout(this).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setBackgroundColor(bg)
            addView(mini, LinearLayout.LayoutParams(-1, dp(62)))
        }
        root.addView(miniWrap)

        val nav = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(6))
            setBackgroundColor(Color.BLACK)
        }
        listOf("⌂" to "Home", "⌕" to "Search", "▥" to "Your Library", "+" to "Create").forEach { item ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener {
                    when (item.second) {
                        "Home" -> showHome()
                        "Search" -> showSearch()
                        "Your Library" -> showLibrary()
                        else -> showCreate()
                    }
                }
            }
            cell.addView(text(item.first, 25f, if (page == item.second) white else muted, true).apply {
                gravity = Gravity.CENTER
            })
            cell.addView(text(item.second, 10f, if (page == item.second) white else muted).apply {
                gravity = Gravity.CENTER
            })
            nav.addView(cell, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
        root.addView(nav)
        setContentView(root)
    }

    private fun header(title: String, subtitle: String? = null) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val avatar = TextView(this).apply {
            text = "E"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            background = shape(pink, 40)
        }
        row.addView(avatar, LinearLayout.LayoutParams(dp(42), dp(42)))
        row.addView(text(title, 27f, white, true).apply {
            setPadding(dp(13), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text("◉", 25f, white, true))
        content.addView(row)
        if (subtitle != null) {
            content.addView(text(subtitle, 13f, muted).apply { setPadding(dp(55), dp(5), 0, 0) })
        }
        gap(22)
    }

    private fun section(title: String, action: String? = null, click: (() -> Unit)? = null) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(text(title, 19f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        if (action != null) row.addView(text(action, 12f, muted, true).apply { setOnClickListener { click?.invoke() } })
        content.addView(row)
        gap(12)
    }

    private fun showHome() {
        page = "Home"
        content.removeAllViews()
        header("Good evening")
        section("Made for your mood")
        val cards = listOf(
            "Daily Mix" to pink, "Chill vibes" to green,
            "Top hits" to blue, "Love songs" to purple
        )
        cards.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { index, entry ->
                val tile = LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(10), dp(8), dp(10))
                    background = shape(entry.second, 9)
                    setOnClickListener { showSearch(entry.first) }
                }
                tile.addView(text("♫", 22f, white, true))
                tile.addView(text(entry.first, 14f, white, true).apply {
                    setPadding(dp(8), 0, 0, 0)
                    maxLines = 2
                })
                val lp = LinearLayout.LayoutParams(0, dp(76), 1f)
                if (index == 0) lp.marginEnd = dp(5) else lp.marginStart = dp(5)
                row.addView(tile, lp)
            }
            content.addView(row)
            gap(9)
        }
        section("Jump back in", "See all") { showLibrary() }
        val recent = liked.values.toList().take(4)
        if (recent.isEmpty()) {
            content.addView(text("Your favourite songs will show up here.", 13f, muted))
        } else recent.forEachIndexed { i, track -> addTrackRow(content, track, i) }
        section("Discover music")
        listOf("Arijit Singh", "The Weeknd", "Taylor Swift", "Bollywood Hits").forEach { q ->
            val row = LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(10), dp(2), dp(10))
                setOnClickListener { showSearch(q) }
            }
            row.addView(text("♫", 22f, pink, true))
            row.addView(text(q, 14f, white, true).apply { setPadding(dp(12), 0, 0, 0) },
                LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(text("›", 24f, muted))
            content.addView(row)
        }
    }

    private fun showSearch(initial: String = "") {
        page = "Search"
        content.removeAllViews()
        header("Search")
        val box = EditText(this).apply {
            hint = "⌕   What do you want to listen to?"
            textSize = 16f
            setSingleLine(true)
            setTextColor(Color.BLACK)
            setHintTextColor(Color.DKGRAY)
            setPadding(dp(15), 0, dp(15), 0)
            background = shape(Color.WHITE, 8)
        }
        content.addView(box, LinearLayout.LayoutParams(-1, dp(54)))
        gap(24)
        val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(results)
        fun search(q: String) {
            if (q.isBlank()) return
            results.removeAllViews()
            results.addView(text("Searching…", 13f, muted))
            executor.execute {
                try {
                    val encoded = URLEncoder.encode(q, "UTF-8")
                    val connection = URL("https://itunes.apple.com/search?term=$encoded&entity=song&limit=25").openConnection() as HttpURLConnection
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000
                    val data = connection.inputStream.bufferedReader().use { it.readText() }
                    connection.disconnect()
                    val array = JSONObject(data).getJSONArray("results")
                    val found = mutableListOf<Track>()
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        val preview = item.optString("previewUrl")
                        if (preview.isNotBlank()) found.add(Track(
                            item.optString("trackName", "Unknown"),
                            item.optString("artistName", "Unknown artist"),
                            item.optString("artworkUrl100", "").replace("100x100", "300x300"),
                            preview
                        ))
                    }
                    handler.post {
                        results.removeAllViews()
                        if (found.isEmpty()) results.addView(text("No previews found. Try another search.", 13f, muted))
                        else {
                            results.addView(text("${found.size} SONG PREVIEWS", 11f, muted, true))
                            found.forEachIndexed { i, track -> addTrackRow(results, track, i) }
                        }
                    }
                } catch (_: Exception) {
                    handler.post {
                        results.removeAllViews()
                        results.addView(text("Couldn't load results. Check your internet connection.", 13f, muted))
                    }
                }
            }
        }
        var last = ""
        box.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim() ?: ""
                if (q.length >= 2 && q != last) {
                    last = q
                    handler.postDelayed({ search(q) }, 450)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        if (initial.isNotBlank()) {
            box.setText(initial)
            search(initial)
        } else {
            section("Browse all")
            val categories = listOf("Music" to pink, "Podcasts" to green, "Audiobooks" to blue,
                "Live Events" to purple, "Home of I-Pop" to Color.rgb(30, 55, 105))
            categories.forEach { item ->
                val card = LinearLayout(this).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), 0, dp(12), 0)
                    background = shape(item.second, 9)
                    setOnClickListener { box.setText(item.first) }
                }
                card.addView(text(item.first, 18f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
                card.addView(text("♫", 35f, white, true))
                val lp = LinearLayout.LayoutParams(-1, dp(105))
                lp.bottomMargin = dp(13)
                results.addView(card, lp)
            }
        }
    }

    private fun addTrackRow(parent: LinearLayout, track: Track, index: Int) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val art = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = shape(panel, 7)
            clipToOutline = true
            setImageDrawable(shape(panel, 7))
        }
        row.addView(art, LinearLayout.LayoutParams(dp(54), dp(54)))
        loadArtwork(track.image, art)
        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, dp(4), 0)
        }
        info.addView(text(track.title, 14f, white, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        info.addView(View(this), LinearLayout.LayoutParams(1, dp(5)))
        info.addView(text(track.artist + "  ·  Preview", 11f, muted).apply { maxLines = 1 })
        row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(text(if (liked.containsKey(track.preview)) "♥" else "＋", 23f, white, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener {
                if (liked.containsKey(track.preview)) liked.remove(track.preview) else liked[track.preview] = track
                text = if (liked.containsKey(track.preview)) "♥" else "＋"
                Toast.makeText(this@MainActivity, if (liked.containsKey(track.preview)) "Saved to library" else "Removed from library", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(dp(38), dp(48)))
        row.addView(text("▶", 18f, white, true).apply {
            gravity = Gravity.CENTER
            setOnClickListener { playTrack(track) }
        }, LinearLayout.LayoutParams(dp(34), dp(48)))
        row.setOnClickListener { playTrack(track) }
        parent.addView(row)
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(45, 45, 45)) },
            LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun loadArtwork(url: String, target: ImageView) {
        if (url.isBlank()) return
        executor.execute {
            try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 7000
                connection.readTimeout = 7000
                val bitmap = connection.inputStream.use { BitmapFactory.decodeStream(it) }
                connection.disconnect()
                if (bitmap != null) handler.post { target.setImageBitmap(bitmap) }
            } catch (_: Exception) { }
        }
    }

    private fun playTrack(track: Track) {
        try {
            currentTrack = track
            player.setMediaItem(MediaItem.fromUri(track.preview))
            player.prepare()
            player.play()
            miniTitle.text = track.title
            miniArtist.text = track.artist + " · Preview"
            playButton.text = "Ⅱ"
            Toast.makeText(this, "Playing preview", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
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
        } else showSearch()
    }

    private fun showPlayer() {
        page = "Player"
        content.removeAllViews()
        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(24))
        }
        top.addView(text("⌄", 30f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("PLAYING FROM EYEMUSIC", 10f, muted, true))
        top.addView(text("⋮", 25f, white, true).apply { setPadding(dp(20), 0, 0, 0) })
        content.addView(top)
        val track = currentTrack
        val art = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = shape(panel, 10)
            clipToOutline = true
            setImageDrawable(shape(panel, 10))
        }
        val wrap = LinearLayout(this).apply { gravity = Gravity.CENTER }
        wrap.addView(art, LinearLayout.LayoutParams(dp(300), dp(300)))
        content.addView(wrap)
        if (track != null) loadArtwork(track.image, art)
        gap(28)
        val info = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(text(track?.title ?: "Choose a song", 20f, white, true).apply { maxLines = 1 })
        labels.addView(View(this), LinearLayout.LayoutParams(1, dp(5)))
        labels.addView(text(track?.artist ?: "Discover music", 14f, muted))
        info.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        info.addView(text(if (track != null && liked.containsKey(track.preview)) "♥" else "＋", 29f, white, true).apply {
            setOnClickListener {
                if (track != null) {
                    if (liked.containsKey(track.preview)) liked.remove(track.preview) else liked[track.preview] = track
                    text = if (liked.containsKey(track.preview)) "♥" else "＋"
                }
            }
        })
        content.addView(info)
        gap(20)
        val seek = SeekBar(this).apply {
            max = 100
            progress = 0
            isEnabled = false
            progressTintList = android.content.res.ColorStateList.valueOf(white)
            thumbTintList = android.content.res.ColorStateList.valueOf(white)
        }
        content.addView(seek)
        val times = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        times.addView(text("Preview", 11f, muted), LinearLayout.LayoutParams(0, -2, 1f))
        times.addView(text("30 sec approx.", 11f, muted))
        content.addView(times)
        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(26), 0, dp(24))
        }
        val play = TextView(this).apply {
            text = if (player.isPlaying) "Ⅱ" else "▶"
            textSize = 29f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            background = shape(white, 40)
            setOnClickListener {
                togglePlayback()
                text = if (player.isPlaying) "Ⅱ" else "▶"
            }
        }
        controls.addView(play, LinearLayout.LayoutParams(dp(72), dp(72)))
        content.addView(controls)
        content.addView(text("Apple iTunes short preview", 11f, muted).apply { gravity = Gravity.CENTER })
    }

    private fun showLibrary() {
        page = "Your Library"
        content.removeAllViews()
        header("Your Library")
        val filters = TextView(this).apply {
            text = "  Playlists  "
            textSize = 13f
            setTextColor(white)
            background = shape(panel, 24)
            setPadding(dp(12), dp(9), dp(12), dp(9))
        }
        content.addView(filters, LinearLayout.LayoutParams(-2, -2))
        gap(22)
        section("Recently saved")
        if (liked.isEmpty()) {
            content.addView(text("♡", 55f, pink, true).apply { gravity = Gravity.CENTER })
            gap(10)
            content.addView(text("Your liked songs will appear here.", 14f, muted).apply { gravity = Gravity.CENTER })
            gap(16)
            content.addView(text("FIND MUSIC  →", 12f, white, true).apply {
                gravity = Gravity.CENTER
                setOnClickListener { showSearch() }
            })
        } else liked.values.toList().forEachIndexed { i, track -> addTrackRow(content, track, i) }
    }

    private fun showCreate() {
        page = "Create"
        content.removeAllViews()
        header("Create")
        content.addView(text("Make EyeMusic yours.", 22f, white, true))
        gap(10)
        content.addView(text("Search for songs and save favourites to build your library.", 14f, muted))
        gap(20)
        val button = TextView(this).apply {
            text = "＋   Discover music"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
            background = shape(pink, 10)
            setPadding(dp(15), dp(16), dp(15), dp(16))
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
