package com.example.eyemusic

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivityBackup : Activity() {
    private var playing = false
    private lateinit var playButton: Button
    private val songs = listOf("Midnight Dreams", "Soft Focus", "Purple Skies", "Ocean Eyes", "Slow Motion")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(247,244,255)
        window.navigationBarColor = Color.rgb(247,244,255)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(Color.rgb(247,244,255))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "EYE MUSIC"; textSize = 27f; setTextColor(Color.rgb(45,35,70)); typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        content.addView(title)
        content.addView(label("Your world. Your sound.", 15f, Color.rgb(112,95,145)))
        val art = TextView(this).apply {
            text = "◉  ◉  ◉  ◉\n  ◉  ◉  ◉\n◉  ◉  ◉  ◉"
            textSize = 35f; gravity = Gravity.CENTER; setTextColor(Color.rgb(103,77,151))
            setBackgroundColor(Color.rgb(231,220,250))
            setPadding(10, 30, 10, 30)
        }
        val artParams = LinearLayout.LayoutParams(-1, 190); artParams.setMargins(0,22,0,20)
        content.addView(art, artParams)
        content.addView(label("Made for your mood", 21f, Color.rgb(45,35,70), true))
        content.addView(label("Recently played", 14f, Color.rgb(112,95,145)))
        songs.forEachIndexed { i, song ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(14, 13, 14, 13); setBackgroundColor(Color.WHITE)
            }
            val name = TextView(this).apply {
                text = "◉   $song"; textSize = 16f; setTextColor(Color.rgb(55,45,75))
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            val button = Button(this).apply { text = "Play"; setOnClickListener { playButton.text = "▶  ${songs[i]}"; playing = true } }
            row.addView(button)
            val p = LinearLayout.LayoutParams(-1, -2); p.setMargins(0,8,0,0)
            content.addView(row,p)
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        playButton = Button(this).apply {
            text = "▶  Choose a song"
            setOnClickListener { playing = !playing; text = if (playing) "Ⅱ  Playing" else "▶  Paused" }
        }
        root.addView(playButton, LinearLayout.LayoutParams(-1,-2))
        val nav = TextView(this).apply {
            text = "⌂  Home             ⌕  Search             ♡  Library"
            textSize = 14f; gravity = Gravity.CENTER; setTextColor(Color.rgb(103,77,151)); setPadding(0,18,0,4)
        }
        root.addView(nav)
        setContentView(root)
    }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply { text=value; textSize=size; setTextColor(color); if(bold) typeface=android.graphics.Typeface.DEFAULT_BOLD; setPadding(0,8,0,4) }
}
