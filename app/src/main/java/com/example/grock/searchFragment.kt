package com.example.grock

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SearchFragment : Fragment() {

    private var fullSongList: ArrayList<Song> = ArrayList()
    private lateinit var adapter: SongAdapter
    private lateinit var recyclerView: RecyclerView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_search, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val searchView = view.findViewById<SearchView>(R.id.searchView)

        val searchText = searchView.findViewById<TextView>(
            androidx.appcompat.R.id.search_src_text
        )

        searchText.setTextColor(Color.WHITE)
        searchText.setHintTextColor(Color.parseColor("#B0B0B0"))

        recyclerView = view.findViewById(R.id.ic_songsList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        adapter = SongAdapter(
            onSongClick = { song ->

                Log.d("CLICK_DEBUG", "Clicked: ${song.title}")

                val intent = android.content.Intent(requireContext(), SongsControls::class.java)
                intent.putExtra("SONG_PATH", song.path)
                intent.putExtra("SONG_NAME", song.title)

                // ✅ FIX: pass REAL URI
                intent.putExtra("SONG_URI", song.uri)

                startActivity(intent)
            }
        )

        recyclerView.adapter = adapter

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false

            override fun onQueryTextChange(newText: String?): Boolean {

                val query = newText?.trim().orEmpty()

                val filtered = if (query.isEmpty()) {
                    fullSongList
                } else {
                    ArrayList(fullSongList.filter {
                        it.title.contains(query, true) ||
                                it.artist.contains(query, true)
                    })
                }

                adapter.submitList(filtered)
                return true
            }
        })
    }

    override fun onResume() {
        super.onResume()

        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val granted = ContextCompat.checkSelfPermission(requireContext(), permission) ==
                PackageManager.PERMISSION_GRANTED

        if (granted) loadSongs()
    }

    fun loadSongs() {
        fullSongList = getAllSongs()
        adapter.submitList(ArrayList(fullSongList))
    }

    private fun getAllSongs(): ArrayList<Song> {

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
            MediaStore.Audio.Media.TITLE + " ASC"
        )

        cursor?.use {

            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)

            while (it.moveToNext()) {

                val id = it.getLong(idColumn)

                // ✅ FIX: create proper content URI
                val contentUri = Uri.withAppendedPath(uri, id.toString())

                list.add(
                    Song(
                        id,
                        it.getString(1),
                        it.getString(2),
                        it.getString(3),
                        it.getLong(4),
                        it.getString(5),
                        contentUri   // ✅ REAL URI INSTEAD OF Uri.EMPTY
                    )
                )
            }
        }

        return list
    }
}