package com.example.grock

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SongsControls : AppCompatActivity() {

    private var musicService: MusicService? = null
    private var isBound = false

    private var songPath: String? = null
    private var songName: String? = null
    private var songUri: Uri? = null

    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnPrev: ImageButton
    private lateinit var tvSongName: TextView
    private lateinit var albumImage: ImageView

    // ✅ SEEKBAR + TIME
    private lateinit var seekBar: android.widget.SeekBar
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private val handler = Handler()

    private val connection = object : ServiceConnection {

        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isBound = true

            setupControls()
            playSong()

            // ✅ START SEEKBAR LOOP
            updateSeekBar()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_songs_controls)

        songPath = intent.getStringExtra("SONG_PATH")
        songName = intent.getStringExtra("SONG_NAME")
        songUri = intent.getParcelableExtra("SONG_URI")

        btnPlayPause = findViewById(R.id.btn_play)
        btnNext = findViewById(R.id.btn_next)
        btnPrev = findViewById(R.id.btn_prev)
        tvSongName = findViewById(R.id.song_title)
        albumImage = findViewById(R.id.ic_albumPage)

        // ✅ MUST MATCH YOUR XML IDS
        seekBar = findViewById(R.id.seekBar)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalTime = findViewById(R.id.tvTotalTime)

        tvSongName.text = songName ?: "Unknown"

        loadAlbumArt()
    }

    override fun onStart() {
        super.onStart()

        val intent = Intent(this, MusicService::class.java)
        startService(intent)
        bindService(intent, connection, BIND_AUTO_CREATE)
    }

    override fun onDestroy() {
        super.onDestroy()

        if (isBound) {
            unbindService(connection)
            isBound = false
        }

        // ✅ STOP HANDLER
        handler.removeCallbacksAndMessages(null)
    }

    private fun playSong() {
        songPath?.let {
            musicService?.playSong(it)
        }
        updatePlayPauseUI()
    }

    private fun setupControls() {

        btnPlayPause.setOnClickListener {
            val service = musicService ?: return@setOnClickListener

            if (service.isPlaying()) {
                service.pauseSong()
            } else {
                service.resumeSong()
            }

            updatePlayPauseUI()
        }

        // ✅ SEEK CONTROL (DRAG TO FORWARD)
        seekBar.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    musicService?.seekTo(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })
    }

    private fun updatePlayPauseUI() {
        btnPlayPause.setImageResource(
            if (musicService?.isPlaying() == true) R.drawable.pause
            else R.drawable.play
        )
    }

    private fun loadAlbumArt() {
        try {
            val uri = songUri ?: run {
                albumImage.setImageResource(R.drawable.ic_music_note)
                return
            }

            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(this, uri)

            val art = retriever.embeddedPicture
            retriever.release()

            if (art != null) {
                val bitmap = BitmapFactory.decodeByteArray(art, 0, art.size)
                albumImage.setImageBitmap(bitmap)
            } else {
                albumImage.setImageResource(R.drawable.ic_music_note)
            }

        } catch (e: Exception) {
            albumImage.setImageResource(R.drawable.ic_music_note)
        }
    }

    // ✅ FIXED SEEKBAR LOOP (THIS WAS YOUR MAIN BUG)
    private fun updateSeekBar() {

        handler.post(object : Runnable {
            override fun run() {

                val service = musicService

                if (service != null) {

                    val current = service.getCurrentPosition()
                    val duration = service.getDuration()

                    if (duration > 0) {
                        seekBar.max = duration
                        seekBar.progress = current

                        tvCurrentTime.text = formatTime(current)
                        tvTotalTime.text = formatTime(duration)
                    }
                }

                handler.postDelayed(this, 500)
            }
        })
    }

    private fun formatTime(ms: Int): String {
        val minutes = ms / 1000 / 60
        val seconds = (ms / 1000) % 60
        return "%d:%02d".format(minutes, seconds)
    }
}