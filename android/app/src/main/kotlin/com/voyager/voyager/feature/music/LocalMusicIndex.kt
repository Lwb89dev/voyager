package com.voyager.voyager.feature.music

import java.util.Locale

/** MediaStore owns album identity; artist/title tags cannot identify compilations or reissues. */
internal class LocalMusicIndex(tracks: List<MusicTrack>) {
    private val byAlbum = tracks.groupBy { it.albumId }

    val albums = byAlbum.map { (id, entries) ->
        val first = entries.first()
        MusicAlbum(
            id = id,
            source = MusicSource.LOCAL,
            name = first.album.ifBlank { "Unknown album" },
            artist = first.artist,
            artworkUrl = first.artworkUrl,
        )
    }.sortedBy { it.name.lowercase(Locale.ROOT) }

    val artists = tracks.map { it.artist }.filter(String::isNotBlank)
        .distinctBy { it.lowercase(Locale.ROOT) }.sortedBy { it.lowercase(Locale.ROOT) }
        .map { MusicArtist(it, it) }

    val allTracks = tracks.sortedBy { it.title.lowercase(Locale.ROOT) }

    fun albumTracks(id: String): List<MusicTrack> = byAlbum[id].orEmpty()
}
