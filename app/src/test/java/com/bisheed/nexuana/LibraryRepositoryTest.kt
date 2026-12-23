package com.bisheed.nexuana

import com.bisheed.nexuana.core.database.dao.TrackDao
import com.bisheed.nexuana.core.database.entity.TrackEntity
import com.bisheed.nexuana.features.library.data.folderKeyFromDocumentId
import com.bisheed.nexuana.features.library.data.isInFolders
import com.bisheed.nexuana.features.library.data.isSupportedFile
import com.bisheed.nexuana.features.library.data.LibraryRepository
import com.bisheed.nexuana.features.library.data.groupAlbums
import com.bisheed.nexuana.features.library.data.searchTracks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun track(
    id: Long,
    title: String = "Song $id",
    artist: String = "Artist",
    albumId: Long = 1,
    favorite: Boolean = false,
) = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    artistId = 1,
    album = "Album $albumId",
    albumId = albumId,
    durationMs = 1_000,
    trackNumber = id.toInt(),
    uri = "content://track/$id",
    folder = "primary:Music/",
    dateAdded = 0,
    isFavorite = favorite,
)

private class FakeTrackDao(initial: List<TrackEntity>) : TrackDao {
    val rows = MutableStateFlow(initial)
    override fun observeAll() = rows
    override suspend fun getAll() = rows.value
    override suspend fun upsertAll(tracks: List<TrackEntity>) {
        val ids = tracks.map { it.id }.toSet()
        rows.value = rows.value.filterNot { it.id in ids } + tracks
    }
    override suspend fun deleteByIds(ids: List<Long>) {
        rows.value = rows.value.filterNot { it.id in ids }
    }
    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        rows.value = rows.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }
}

class LibraryRepositoryTest {
    @Test
    fun rescanKeepsFavoritesAndDropsMissingSongs() = runTest {
        val dao = FakeTrackDao(listOf(track(1, favorite = true), track(2)))
        val repository = LibraryRepository(dao) { listOf(track(1), track(3)) }

        assertEquals(2, repository.rescan(setOf("primary:Music/")))

        assertEquals(setOf(1L, 3L), dao.rows.value.map { it.id }.toSet())
        assertTrue(dao.rows.value.first { it.id == 1L }.isFavorite)
        assertFalse(dao.rows.value.first { it.id == 3L }.isFavorite)
    }

    @Test
    fun albumWithSeveralArtistsIsLabelledVarious() {
        val albums = groupAlbums(listOf(track(1, artist = "A"), track(2, artist = "B")))
        assertEquals("Various artists", albums.single().artist)
        assertEquals(2, albums.single().trackCount)
    }

    @Test
    fun searchIgnoresCaseAndBlankQueries() {
        val tracks = listOf(track(1, title = "Monsoon"), track(2, title = "Harbour"))
        assertEquals(listOf(1L), searchTracks(tracks, "mOnS").map { it.id })
        assertTrue(searchTracks(tracks, "   ").isEmpty())
    }

    @Test
    fun folderFilterIncludesSubfoldersOnly() {
        val selected = setOf(folderKeyFromDocumentId("primary:Music"))
        assertTrue(isInFolders("primary:Music/Rock/", selected))
        assertFalse(isInFolders("primary:Music2/", selected))
        assertFalse(isInFolders("1a2b-3c4d:Music/", selected))
    }

    @Test
    fun onlyMp3AndOpusAreSupported() {
        assertTrue(isSupportedFile("a.MP3"))
        assertTrue(isSupportedFile("b.opus"))
        assertFalse(isSupportedFile("c.flac"))
        assertFalse(isSupportedFile("noextension"))
    }
}
