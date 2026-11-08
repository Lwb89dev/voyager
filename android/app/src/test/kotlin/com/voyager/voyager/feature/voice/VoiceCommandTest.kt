package com.voyager.voyager.feature.voice

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandTest {
    private val english = VoiceCommandParser(VoiceLanguage.ENGLISH)
    private val italian = VoiceCommandParser(VoiceLanguage.ITALIAN)

    @Test
    fun plainPhrasesPunctuationAndExtraWordsAreMatched() {
        assertEquals(VoiceIntent.NEXT_TRACK, english.parse("Erm, NEXT TRACK please!").intent)
        assertEquals(VoiceIntent.PREVIOUS_TRACK, english.parse("previous song").intent)
        assertEquals(VoiceIntent.PAUSE_MUSIC, english.parse("pause").intent)
        assertEquals(VoiceIntent.NAVIGATE_HOME, english.parse("take me home").intent)
    }

    @Test
    fun italianIsSeparateAndKeepsAccents() {
        assertEquals(VoiceIntent.NEXT_TRACK, italian.parse("brano successivo").intent)
        assertEquals(VoiceIntent.NAVIGATE_HOME, italian.parse("portami a casa").intent)
        assertEquals(VoiceIntent.SHOW_WEATHER, italian.parse("che meteo fa").intent)
        assertEquals(VoiceIntent.UNKNOWN, italian.parse("next track").intent)
        assertEquals(VoiceIntent.UNKNOWN, italian.parse("più").intent)
    }

    @Test
    fun unknownAndLowConfidenceCommandsAreNotActionable() {
        assertFalse(english.parse("open the pod bay doors").isActionable)
        val quiet = english.parse("next track", confidence = 0.4)
        assertEquals(VoiceIntent.NEXT_TRACK, quiet.intent)
        assertFalse(quiet.isActionable)
        assertTrue(english.parse("next track", confidence = 0.9).isActionable)
    }

    @Test
    fun keywordsInsideOtherWordsDoNotTriggerActions() {
        assertEquals(VoiceIntent.UNKNOWN, english.parse("display").intent)
        assertEquals(VoiceIntent.UNKNOWN, english.parse("skipper").intent)
        assertEquals(VoiceIntent.UNKNOWN, english.parse("weathering").intent)
    }

    @Test
    fun dispatcherInvokesOnlyTheRequestedController() {
        val actions = mutableListOf<String>()
        val dispatcher = VoiceCommandDispatcher(
            playMusic = { actions += "play" },
            playPause = { actions += "pause" },
            nextTrack = { actions += "next" },
            previousTrack = { actions += "previous" },
            showNavigation = { actions += "navigation" },
            showWeather = { actions += "weather" },
        )
        val commands = listOf(
            "play music",
            "pause",
            "next track",
            "previous track",
            "show map",
            "weather",
        )
        commands.forEach {
            assertEquals(
                VoiceDispatchResult.REQUESTED,
                dispatcher.send(english.parse(it)),
            )
        }
        assertEquals(listOf("play", "pause", "next", "previous", "navigation", "weather"), actions)
    }

    @Test
    fun unsupportedAndRejectedCommandsHaveNoSideEffects() {
        var calls = 0
        val dispatcher = VoiceCommandDispatcher(
            playMusic = { calls += 1 },
            playPause = { calls += 1 },
            nextTrack = { calls += 1 },
            previousTrack = { calls += 1 },
            showNavigation = { calls += 1 },
            showWeather = { calls += 1 },
        )
        assertEquals(VoiceDispatchResult.UNSUPPORTED, dispatcher.send(english.parse("take me home")))
        assertEquals(VoiceDispatchResult.UNSUPPORTED, dispatcher.send(english.parse("answer")))
        assertEquals(VoiceDispatchResult.UNKNOWN, dispatcher.send(english.parse("gibberish")))
        assertEquals(
            VoiceDispatchResult.LOW_CONFIDENCE,
            dispatcher.send(english.parse("next track", confidence = 0.2)),
        )
        assertEquals(0, calls)
    }

    @Test
    fun placePodcastAndSearchPhrasesKeepTheirArguments() {
        val podcast = english.parse("play a podcast")
        assertEquals(VoiceIntent.PLAY_PODCAST, podcast.intent)
        assertEquals(VoiceIntent.PLAY_MUSIC, english.parse("play").intent)
        val saved = english.parse("navigate to work")
        assertEquals(VoiceIntent.NAVIGATE_SAVED, saved.intent)
        assertEquals("work", saved.argument)
        assertEquals(VoiceIntent.NAVIGATE_HOME, english.parse("take me home").intent)
        val search = english.parse("search for a museum")
        assertEquals(VoiceIntent.SEARCH_PLACE, search.intent)
        assertEquals("a museum", search.argument)
        assertEquals(VoiceIntent.FIND_PARKING, english.parse("find parking").intent)
        assertEquals(VoiceIntent.FIND_CHARGING, english.parse("charging station").intent)
        assertEquals(VoiceIntent.FIND_PARKING, italian.parse("cerca parcheggio").intent)
        val italianSaved = italian.parse("portami a ufficio")
        assertEquals(VoiceIntent.NAVIGATE_SAVED, italianSaved.intent)
        assertEquals("ufficio", italianSaved.argument)
        assertEquals(VoiceIntent.NAVIGATE_HOME, italian.parse("portami a casa").intent)
    }

    @Test
    fun navigationAndPodcastCallbacksAreInvokedAndTheirResultsAreKept() = runBlocking {
        var parking = 0
        var homes = 0
        val dispatcher = VoiceCommandDispatcher(
            playMusic = {},
            playPause = {},
            nextTrack = {},
            previousTrack = {},
            showNavigation = {},
            showWeather = {},
            navigateHome = {
                homes += 1
                VoiceDispatchResult.NOT_FOUND
            },
            findParking = {
                parking += 1
                VoiceDispatchResult.REQUESTED
            },
            playPodcast = { VoiceDispatchResult.NOT_FOUND },
            stopNavigation = { VoiceDispatchResult.REQUESTED },
        )
        assertEquals(VoiceDispatchResult.NOT_FOUND, dispatcher.dispatch(english.parse("take me home")))
        assertEquals(VoiceDispatchResult.REQUESTED, dispatcher.dispatch(english.parse("find parking")))
        assertEquals(VoiceDispatchResult.NOT_FOUND, dispatcher.dispatch(english.parse("play podcast")))
        assertEquals(VoiceDispatchResult.REQUESTED, dispatcher.dispatch(english.parse("stop navigation")))
        assertEquals(1, homes)
        assertEquals(1, parking)
    }

    private fun VoiceCommandDispatcher.send(command: VoiceCommand) = runBlocking { dispatch(command) }
}
