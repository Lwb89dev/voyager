package com.voyager.voyager.feature.music

import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Test

@UnstableApi
class PlaybackTransportTest {
    @Test
    fun previousRestartsTheCurrentTrackAfterThreeSeconds() {
        assertEquals(listOf("seekTo:0"), previousAt(3_001))
        assertEquals(listOf("seekTo:0"), previousAt(20_000))
    }

    @Test
    fun previousMovesThroughTheQueueAtOrBeforeThreeSeconds() {
        assertEquals(listOf("previousItem"), previousAt(0))
        assertEquals(listOf("previousItem"), previousAt(2_999))
        assertEquals(listOf("previousItem"), previousAt(3_000))
    }

    private fun previousAt(positionMs: Long): List<String> {
        val commands = mutableListOf<String>()
        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, args ->
            when (method.name) {
                "getCurrentPosition" -> positionMs
                "seekTo" -> { commands += "seekTo:${args!!.single()}"; null }
                "seekToPreviousMediaItem" -> { commands += "previousItem"; null }
                else -> error("Unexpected player call: ${method.name}")
            }
        } as Player
        player.skipToPreviousTrack()
        return commands
    }
}
