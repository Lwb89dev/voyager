package com.voyager.voyager.feature.voice

enum class VoiceDispatchResult {
    REQUESTED,
    LOW_CONFIDENCE,
    UNKNOWN,
    UNSUPPORTED,
    NOT_FOUND,
    AMBIGUOUS,
    FAILED,
    UNAVAILABLE,
}

class VoiceCommandDispatcher(
    private val playMusic: () -> Unit,
    private val playPause: () -> Unit,
    private val nextTrack: () -> Unit,
    private val previousTrack: () -> Unit,
    private val showNavigation: () -> Unit,
    private val showWeather: () -> Unit,
    private val navigateHome: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val navigateSaved: suspend (String) -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val searchPlace: suspend (String) -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val findParking: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val findCharging: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val stopNavigation: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val playPodcast: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val readMessages: suspend () -> VoiceDispatchResult = { VoiceDispatchResult.UNSUPPORTED },
    private val answerCall: () -> Boolean = { false },
    private val rejectCall: () -> Boolean = { false },
) {
    suspend fun dispatch(command: VoiceCommand): VoiceDispatchResult {
        if (command.intent == VoiceIntent.UNKNOWN) return VoiceDispatchResult.UNKNOWN
        if (!command.isActionable) return VoiceDispatchResult.LOW_CONFIDENCE
        return when (command.intent) {
            VoiceIntent.PLAY_MUSIC -> {
                playMusic()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.PAUSE_MUSIC -> {
                playPause()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.NEXT_TRACK -> {
                nextTrack()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.PREVIOUS_TRACK -> {
                previousTrack()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.SHOW_NAVIGATION -> {
                showNavigation()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.SHOW_WEATHER -> {
                showWeather()
                VoiceDispatchResult.REQUESTED
            }
            VoiceIntent.PLAY_PODCAST -> playPodcast()
            VoiceIntent.NAVIGATE_HOME -> navigateHome()
            VoiceIntent.NAVIGATE_SAVED -> {
                val target = command.argument?.trim().orEmpty()
                if (target.isEmpty()) VoiceDispatchResult.UNSUPPORTED else navigateSaved(target)
            }
            VoiceIntent.SEARCH_PLACE -> {
                val query = command.argument?.trim().orEmpty()
                if (query.isEmpty()) VoiceDispatchResult.UNSUPPORTED else searchPlace(query)
            }
            VoiceIntent.FIND_PARKING -> findParking()
            VoiceIntent.FIND_CHARGING -> findCharging()
            VoiceIntent.CANCEL_ROUTE -> stopNavigation()
            VoiceIntent.READ_MESSAGES -> readMessages()
            VoiceIntent.ANSWER_CALL ->
                if (answerCall()) VoiceDispatchResult.REQUESTED else VoiceDispatchResult.UNSUPPORTED
            VoiceIntent.REJECT_CALL ->
                if (rejectCall()) VoiceDispatchResult.REQUESTED else VoiceDispatchResult.UNSUPPORTED
            VoiceIntent.UNKNOWN -> VoiceDispatchResult.UNKNOWN
        }
    }
}
