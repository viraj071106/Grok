package com.example.grock

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.*

// Adapter connects your song data → RecyclerView UI
class SongAdapter(
    // Function that runs when user clicks a song
    private val onSongClick: (Song) -> Unit,

    // Function that runs on long click (optional)
    private val onSongLongClick: (Song) -> Boolean = { false }

) : ListAdapter<Song, SongAdapter.SongViewHolder>(SongDiffCallback()) {

    // Coroutine scope for async work (loading album art)
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Creates each item view (called when RecyclerView needs a new row)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.songs, parent, false)
        return SongViewHolder(view)
    }

    // Binds data to each item
    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        // Pass position directly → avoids -1 bug from adapterPosition
        holder.bind(getItem(position), position)
    }

    // Called when item is recycled (scrolled off screen)
    override fun onViewRecycled(holder: SongViewHolder) {
        super.onViewRecycled(holder)

        // Stop album art loading to prevent memory leaks
        holder.cancelArtJob()
    }

    // Called when RecyclerView is destroyed
    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)

        // Cancel all coroutines to avoid leaks
        scope.cancel()
    }

    // ViewHolder holds references to item views
    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        // UI components inside each item
        private val tvIndex: TextView = itemView.findViewById(R.id.index)
        private val ivAlbumArt: ImageView = itemView.findViewById(R.id.albumImage)
        private val tvTitle: TextView = itemView.findViewById(R.id.title)
        private val tvArtist: TextView = itemView.findViewById(R.id.artist)
        private val tvDuration: TextView = itemView.findViewById(R.id.duration)

        // Job to control album art loading coroutine
        private var artJob: Job? = null

        // Bind song data to UI
        fun bind(song: Song, position: Int) {

            // Show song number (1, 2, 3...)
            tvIndex.text = (position + 1).toString()

            // Set song details
            tvTitle.text = song.title
            tvArtist.text = song.artist
            tvDuration.text = formatDuration(song.duration)

            // Default image before loading album art
            ivAlbumArt.setImageResource(R.drawable.ic_music_note)

            // Cancel any previous loading job
            artJob?.cancel()

            // Load album art in background thread
            artJob = scope.launch {

                val bitmap = withContext(Dispatchers.IO) {
                    loadAlbumArt(itemView.context, song.path)
                }

                // Set image if found
                if (bitmap != null) {
                    ivAlbumArt.setImageBitmap(bitmap)
                }
            }

            // Handle click events
            itemView.setOnClickListener {
                onSongClick(song)
            }

            // Handle long click events
            itemView.setOnLongClickListener {
                onSongLongClick(song)
            }
        }

        // Cancel image loading when item is reused
        fun cancelArtJob() {
            artJob?.cancel()
            artJob = null
        }
    }

    // Extract album art from audio file
    private fun loadAlbumArt(context: Context, filePath: String): Bitmap? {

        // If path is empty → no image
        if (filePath.isBlank()) return null

        return try {
            MediaMetadataRetriever().use { retriever ->

                // Load file
                retriever.setDataSource(filePath)

                // Get embedded image
                val bytes = retriever.embeddedPicture ?: return null

                // Convert to bitmap
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        } catch (e: Exception) {
            // If anything fails → return null instead of crashing
            null
        }
    }

    // Convert milliseconds → mm:ss format
    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60

        return "%d:%02d".format(minutes, seconds)
    }

    // Helps RecyclerView update only changed items (efficient updates)
    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {

        // Check if items are same (by ID)
        override fun areItemsTheSame(oldItem: Song, newItem: Song) =
            oldItem.id == newItem.id

        // Check if content changed
        override fun areContentsTheSame(oldItem: Song, newItem: Song) =
            oldItem == newItem
    }
}