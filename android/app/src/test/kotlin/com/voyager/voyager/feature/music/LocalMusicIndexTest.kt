package com.voyager.voyager.feature.music

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMusicIndexTest {
    @Test
    fun compilationKeepsGuestTracksInTheAlbumAndListsEveryArtist() {
        val first = track("one", "Zulu", "Main Artist", "record")
        val guest = track("two", "alpha", "Guest Artist", "record")
        val duplicateCredit = track("three", "Beta", "MAIN ARTIST", "record")
        val index = LocalMusicIndex(listOf(first, guest, duplicateCredit))

        assertEquals(listOf("record"), index.albums.map { it.id })
        assertEquals("Main Artist", index.albums.single().artist)
        assertEquals(listOf(first, guest, duplicateCredit), index.albumTracks("record"))
        assertEquals(listOf("Guest Artist", "Main Artist"), index.artists.map { it.name })
        assertEquals(listOf(guest, duplicateCredit, first), index.allTracks)
    }

    @Test
    fun recordsWithTheSameTitleAndArtistKeepTheirDistinctMediaStoreIds() {
        val original = track("one", "Original Track", "Artist", "original")
        val reissue = track("two", "Bonus Track", "Artist", "reissue")
        val index = LocalMusicIndex(listOf(original, reissue))

        assertEquals(listOf("original", "reissue"), index.albums.map { it.id })
        assertEquals(listOf(original), index.albumTracks("original"))
        assertEquals(listOf(reissue), index.albumTracks("reissue"))
        assertEquals(emptyList<MusicTrack>(), index.albumTracks("missing"))
    }

    private fun track(id: String, title: String, artist: String, albumId: String) = MusicTrack(
        id = id, source = MusicSource.LOCAL, title = title, artist = artist,
        album = "Shared Album Title", albumId = albumId, streamUrl = "content://media/external/audio/media/$id",
    )
}
