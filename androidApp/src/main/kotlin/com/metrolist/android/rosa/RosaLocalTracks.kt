package com.metrolist.android.rosa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.metrolist.android.playback.CACHED_AUDIO_PROFILE_ID
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.ArtistEntity
import com.metrolist.shared.db.entities.Song
import com.metrolist.shared.db.entities.SongArtistMap
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.db.withDatabaseTransaction
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.time.Clock

/**
 * Audio files picked from the device and kept inside the app, so they play offline, survive the source file moving,
 * and show up in history and Wrapped like any other song.
 */
object RosaLocalTracks {
    const val ID_PREFIX = "local_rosa_"
    private const val DIRECTORY = "rosa_tracks"
    private const val ARTIST_PREFIX = "local_rosa_artist:"
    private const val COVER_SIZE = 1024

    fun isLocalTrack(songId: String): Boolean = songId.startsWith(ID_PREFIX)

    private fun directory(context: Context) = File(context.filesDir, DIRECTORY).also(File::mkdirs)

    private fun audioFile(
        context: Context,
        songId: String,
    ): File? = directory(context).listFiles()?.firstOrNull { it.name.substringBeforeLast('.') == songId }

    /** The stored file as a playback resource, or null for songs that are not Rosa imports. */
    fun playbackResource(
        context: Context,
        song: SongItem,
    ): PlaybackResource? {
        if (!isLocalTrack(song.id)) return null
        val file = audioFile(context, song.id) ?: return null
        return PlaybackResource(
            videoId = song.id,
            url = file.toUri().toString(),
            headers = emptyMap(),
            loudnessDb = null,
            expiresAt = null,
            contentLengthBytes = file.length(),
            durationSeconds = song.duration,
            clientName = "local",
            profileId = CACHED_AUDIO_PROFILE_ID,
            requireBoundedRange = false,
        )
    }

    data class Imported(
        val songId: String,
        val title: String,
        val artist: String,
        val album: String,
        val cover: String?,
    )

    /** Copies [uri] into app storage and saves it with the file's own tags, title from the file name when it has none. */
    suspend fun import(
        context: Context,
        database: MusicDatabase,
        uri: Uri,
    ): Imported =
        withContext(Dispatchers.IO) {
            val songId = ID_PREFIX + UUID.randomUUID().toString().replace("-", "")
            val name = displayName(context, uri)
            val extension = name?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.length in 1..5 } ?: "audio"
            val target = File(directory(context), "$songId.$extension")
            try {
                requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
                val retriever = MediaMetadataRetriever()
                val tags =
                    try {
                        retriever.setDataSource(target.absolutePath)
                        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                        checkNotNull(durationMs?.takeIf { it > 0 }) { "Not an audio file" }
                        Tags(
                            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                            artist =
                                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
                            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                            durationSeconds = max(1L, durationMs / 1000L).toInt(),
                            picture = retriever.embeddedPicture,
                        )
                    } finally {
                        retriever.release()
                    }
                val title = tags.title?.trim()?.takeIf(String::isNotEmpty) ?: name?.substringBeforeLast('.')?.trim().orEmpty()
                val artist = tags.artist?.trim().orEmpty()
                val album = tags.album?.trim().orEmpty()
                val cover =
                    tags.picture?.let(::decodeScaled)?.let { saveCover(context, songId, it) }
                save(database, songId, title, artist, album, cover, tags.durationSeconds, now())
                Imported(songId, title, artist, album, cover)
            } catch (error: Exception) {
                target.delete()
                throw error
            }
        }

    private class Tags(
        val title: String?,
        val artist: String?,
        val album: String?,
        val durationSeconds: Int,
        val picture: ByteArray?,
    )

    /** Changes what the listener sees; history keeps the plays under the same song. */
    suspend fun update(
        context: Context,
        database: MusicDatabase,
        songId: String,
        title: String,
        artist: String,
        album: String,
        newCover: Uri?,
    ) = withContext(Dispatchers.IO) {
        val stored = database.dao().getSongById(songId) ?: return@withContext
        val cover =
            newCover?.let { uri ->
                context.contentResolver.openInputStream(uri)?.use { input -> decodeScaled(input.readBytes()) }?.let {
                    saveCover(context, songId, it)
                }
            } ?: stored.song.thumbnailUrl
        save(database, songId, title, artist, album, cover, stored.song.duration, stored.song.inLibrary ?: now())
    }

    /** Removes the file and the entry from My tracks; plays already counted stay in history and Wrapped. */
    suspend fun remove(
        context: Context,
        database: MusicDatabase,
        songId: String,
    ) = withContext(Dispatchers.IO) {
        audioFile(context, songId)?.delete()
        val stored = database.dao().getSongById(songId) ?: return@withContext
        database.dao().update(stored.song.copy(inLibrary = null))
    }

    private suspend fun save(
        database: MusicDatabase,
        songId: String,
        title: String,
        artist: String,
        album: String,
        cover: String?,
        durationSeconds: Int,
        addedAt: LocalDateTime,
    ) {
        database.withDatabaseTransaction {
            val dao = database.dao()
            val existing = dao.getSongById(songId)
            val entity =
                (existing?.song ?: SongEntity(id = songId, title = title)).copy(
                    title = title,
                    customTitle = null,
                    customArtist = null,
                    duration = durationSeconds,
                    thumbnailUrl = cover,
                    albumName = album.takeIf(String::isNotBlank),
                    albumId = null,
                    isLocal = true,
                    inLibrary = addedAt,
                )
            dao.upsertSongEntity(entity)
            existing?.artistMaps?.forEach { dao.delete(it) }
            artist.takeIf(String::isNotBlank)?.let { name ->
                // One artist entry per name, so several imports by the same artist add up in Wrapped.
                val artistId = ARTIST_PREFIX + name.trim().lowercase()
                dao.upsert(ArtistEntity(id = artistId, name = name.trim(), isLocal = true))
                dao.upsert(SongArtistMap(songId = songId, artistId = artistId, position = 0))
            }
        }
    }

    private fun saveCover(
        context: Context,
        songId: String,
        bitmap: Bitmap,
    ): String {
        directory(context).listFiles()?.filter { it.name.startsWith("${songId}_cover") }?.forEach(File::delete)
        // A new name each time, so image caches never show the previous cover.
        val file = File(directory(context), "${songId}_cover_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return file.toUri().toString()
    }

    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= COVER_SIZE) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        // Covers are square everywhere, so crop the centre rather than squash the picture.
        val side = minOf(bitmap.width, bitmap.height)
        return Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
    }

    private fun displayName(
        context: Context,
        uri: Uri,
    ): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun now() = Clock.System.now().toLocalDateTime(TimeZone.UTC)

    fun Song.artistLine(): String = orderedArtists.joinToString(", ") { it.name }
}
