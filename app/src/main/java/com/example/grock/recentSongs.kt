package com.example.grock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class recentSongs : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: SongAdapter
    private var songList: ArrayList<Song> = ArrayList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {

        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_recent_songs, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.SongsList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = SongAdapter(
            onSongClick = { song ->

                val intent = Intent(requireContext(), SongsControls::class.java)
                intent.putExtra("SONG_PATH", song.path)
                intent.putExtra("SONG_NAME", song.title)
                intent.putExtra("SONG_URI", song.uri)

                startActivity(intent)
            }
        )

        recyclerView.adapter = adapter

        loadRecentSongs()
    }

    private fun loadRecentSongs() {

        val list = ArrayList<Song>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val cursor = requireContext().contentResolver.query(
            uri,
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA
            ),
            MediaStore.Audio.Media.IS_MUSIC + " != 0",
            null,
            MediaStore.Audio.Media.DATE_ADDED + " DESC"
        )

        cursor?.use {

            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)

            var count = 0

            while (it.moveToNext() && count < 5) {

                val id = it.getLong(idColumn)

                val contentUri = Uri.withAppendedPath(uri, id.toString())

                list.add(
                    Song(
                        id,
                        it.getString(1),
                        it.getString(2),
                        it.getString(3),
                        it.getLong(4),
                        it.getString(5),
                        contentUri
                    )
                )

                count++
            }
        }

        songList = list
        adapter.submitList(songList)
    }
}