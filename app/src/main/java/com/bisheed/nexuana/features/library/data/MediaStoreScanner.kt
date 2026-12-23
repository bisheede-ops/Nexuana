package com.bisheed.nexuana.features.library.data

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import com.bisheed.nexuana.core.database.entity.TrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface TrackSource {
    suspend fun scan(folders: Set<String>): List<TrackEntity>
}

/** v1 formats. Add extensions here to support more. */
private val SUPPORTED_EXTENSIONS = setOf("mp3", "opus")

fun isSupportedFile(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase() in SUPPORTED_EXTENSIONS

/** Turns a folder-picker document id ("primary:Music/Rock") into a folder key. */
fun folderKeyFromDocumentId(documentId: String): String {
    val volume = documentId.substringBefore(':')
    val path = documentId.substringAfter(':', "").trim('/')
    return if (path.isEmpty()) "$volume:" else "$volume:$path/"
}

fun isInFolders(folderKey: String, selected: Set<String>): Boolean =
    selected.any { folderKey.startsWith(it, ignoreCase = true) }

class MediaStoreScanner(private val resolver: ContentResolver) : TrackSource {
    override suspend fun scan(folders: Set<String>): List<TrackEntity> = withContext(Dispatchers.IO) {
        if (folders.isEmpty()) return@withContext emptyList()

        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.VOLUME_NAME,
            MediaStore.Audio.Media.DATE_ADDED,
        )

        val cursor = resolver.query(collection, projection, null, null, null)
            ?: error("MediaStore is unavailable")

        cursor.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val artistId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
            val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val track = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val name = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val path = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val volume = c.getColumnIndexOrThrow(MediaStore.Audio.Media.VOLUME_NAME)
            val added = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

            buildList {
                while (c.moveToNext()) {
                    val fileName = c.getString(name) ?: continue
                    if (!isSupportedFile(fileName)) continue

                    val volumeName = c.getString(volume).orEmpty()
                    val pickerVolume =
                        if (volumeName == MediaStore.VOLUME_EXTERNAL_PRIMARY) "primary" else volumeName
                    val folder = "$pickerVolume:${c.getString(path).orEmpty()}"
                    if (!isInFolders(folder, folders)) continue

                    val trackId = c.getLong(id)
                    add(
                        TrackEntity(
                            id = trackId,
                            title = c.getString(title) ?: fileName.substringBeforeLast('.'),
                            artist = c.getString(artist).cleanTag("Unknown artist"),
                            artistId = c.getLong(artistId),
                            album = c.getString(album).cleanTag("Unknown album"),
                            albumId = c.getLong(albumId),
                            durationMs = c.getLong(duration),
                            trackNumber = c.getInt(track),
                            uri = ContentUris.withAppendedId(collection, trackId).toString(),
                            folder = folder,
                            dateAdded = c.getLong(added),
                        ),
                    )
                }
            }
        }
    }

    private fun String?.cleanTag(fallback: String): String =
        if (isNullOrBlank() || this == MediaStore.UNKNOWN_STRING) fallback else this
}
