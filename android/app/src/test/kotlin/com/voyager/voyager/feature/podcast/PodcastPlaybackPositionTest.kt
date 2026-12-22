package com.voyager.voyager.feature.podcast

import com.voyager.voyager.feature.music.PlaybackSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class PodcastPlaybackPositionTest {
    @Test
    fun pauseUsesExactPlayerPositionWhileSkippingKeepsThePreviousEpisode() {
        val track = PodcastEpisode("first", "Episode", "Test", "https://example.org/1.mp3").toTrack()
        val playing = PlaybackSnapshot(current = track, isPlaying = true, positionMs = 8_000)
        val paused = playing.copy(isPlaying = false, positionMs = 8_518)
        assertEquals(paused, podcastPositionToSave(playing, paused))
        assertEquals(null, podcastPositionToSave(paused, paused))
        assertEquals(playing, podcastPositionToSave(playing, PlaybackSnapshot()))
        assertEquals(playing, podcastPositionToSave(playing, playing.copy(current = track.copy(id = "next"), positionMs = 0)))
    }

    @Test
    fun partiallyPlayedEpisodeResumesAtItsSavedPosition() {
        val position = PodcastPlaybackPosition(120_000, 1_800_000, 1)

        assertEquals(120_000, position.resumePositionMs())
    }

    @Test
    fun completedEpisodeStartsAgainFromTheBeginning() {
        val position = PodcastPlaybackPosition(1_795_000, 1_800_000, 1)

        assertEquals(0, position.resumePositionMs())
    }

    @Test
    fun unknownDurationDoesNotDiscardProgress() {
        val position = PodcastPlaybackPosition(120_000, 0, 1)

        assertEquals(120_000, position.resumePositionMs())
    }
}
