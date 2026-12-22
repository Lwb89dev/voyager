package com.voyager.voyager.legacy.migration

import app.roadstr.core.search.SearchHistoryEntry
import app.roadstr.core.search.SearchHistoryProtocol
import app.roadstr.feature.saved.NativeParkingPosition
import app.roadstr.feature.saved.NativeSavedPlacesProtocol
import com.voyager.voyager.core.network.ServerUrlPolicy
import com.voyager.voyager.feature.music.EqualizerPreset
import com.voyager.voyager.feature.music.EqualizerSettings
import com.voyager.voyager.feature.music.MusicBackend
import com.voyager.voyager.feature.music.MusicConfiguration
import com.voyager.voyager.feature.music.MusicConfigurationCodec
import com.voyager.voyager.feature.podcast.PodcastSubscription

data class VoyagerLegacySnapshot(
    val music: MusicConfiguration,
    val podcasts: List<PodcastSubscription>,
    val equalizer: EqualizerSettings,
    val nightDimming: Boolean,
    val remapVolume: Boolean,
    val onboardingCompleted: Boolean,
    val unsupportedData: Set<String>,
    val musicBackends: List<MusicConfiguration> = emptyList(),
    val musicFolders: List<String> = emptyList(),
    val chromeCollapsed: Boolean = false,
    val lightTheme: Boolean = false,
    val disclaimerAccepted: Boolean = false,
    val nativePreferences: Map<String, Any> = emptyMap(),
    val favorites: List<app.roadstr.feature.saved.NativeSavedPlace> = emptyList(),
    val identity: LegacyNostrIdentity? = null,
    val searchHistory: List<SearchHistoryEntry> = emptyList(),
    val parking: NativeParkingPosition? = null,
) {
    override fun toString(): String =
        "VoyagerLegacySnapshot(podcasts=${podcasts.size}, unsupported=$unsupportedData)"
}

object VoyagerLegacySnapshotMapper {
    fun map(values: Map<String, Any?>): VoyagerLegacySnapshot {
        val unsupported = linkedSetOf<String>()
        // A Hive key can contain user input. Report bounded categories, never raw keys or paths.
        values.forEach { (key, value) ->
            if (value == null || key in SUPPORTED_KEYS || key in LegacyUiPreferences.supportedKeys) return@forEach
            unsupported += when {
                key in MODEL_PATH_KEYS -> "voyager:model_path"
                key.startsWith("voyager_") -> "voyager:other_settings"
                else -> "roadstr:profile_pending"
            }
        }
        val rawHistory = values[SearchHistoryProtocol.STORAGE_KEY]
        val history = SearchHistoryProtocol.decodeStored(rawHistory).take(SearchHistoryProtocol.MAX_STORED_ITEMS)
        if (rawHistory != null && (rawHistory !is List<*> || history.size != rawHistory.size)) {
            unsupported += "roadstr:search_history_partial"
        }
        val rawParking = values["parking_position"]
        val parking = NativeSavedPlacesProtocol.decodeParking(rawParking as? String)
        if (rawParking != null && parking == null) unsupported += "roadstr:parking_invalid"
        val backends = musicConfigurations(values)
        val music = backends.firstOrNull { MusicConfigurationCodec.complete(it) } ?: MusicConfiguration()
        val podcasts = podcastSubscriptions(values["voyager_podcast_subscriptions"])
        val gains = values["voyager_eq_gains"]?.let { raw ->
            require(raw is List<*> && raw.size <= MAX_EQUALIZER_BANDS) { "Invalid equalizer gains" }
            raw.map { value ->
                require(value is Number) { "Invalid equalizer gain" }
                value.toDouble().also { require(it.isFinite() && it in -100.0..100.0) { "Invalid equalizer gain" } }
            }
        }
        val preset = when (val stored = optionalString(values, "voyager_eq_preset") ?: "flat") {
            "roadNoise" -> EqualizerPreset.ROAD_NOISE
            else -> runCatching { EqualizerPreset.valueOf(stored.uppercase()) }
                .getOrElse { throw IllegalArgumentException("Unsupported equalizer preset") }
        }
        return VoyagerLegacySnapshot(
            music = music,
            podcasts = podcasts,
            equalizer = EqualizerSettings(
                enabled = boolean(values, "voyager_eq_enabled", false),
                preset = preset,
                gains = gains,
            ),
            nightDimming = boolean(values, "voyager_night_dimming", true),
            remapVolume = boolean(values, "voyager_remap_volume", false),
            onboardingCompleted = boolean(values, "voyager_onboarding_done", false),
            unsupportedData = unsupported,
            musicBackends = backends,
            musicFolders = folders(values),
            chromeCollapsed = boolean(values, "voyager_chrome_collapsed", false),
            lightTheme = boolean(values, "voyager_light_theme", false),
            disclaimerAccepted = boolean(values, "voyager_disclaimer_v1", false),
            nativePreferences = LegacyUiPreferences.map(values),
            favorites = favorites(values["favorites"]),
            searchHistory = history,
            parking = parking,
        )
    }

    private fun musicConfigurations(values: Map<String, Any?>): List<MusicConfiguration> {
        val navidrome = MusicConfiguration(
            backend = MusicBackend.NAVIDROME,
            endpoint = optionalString(values, "voyager_navidrome_endpoint").orEmpty(),
            username = optionalString(values, "voyager_navidrome_username").orEmpty(),
            password = optionalString(values, "voyager_navidrome_password").orEmpty(),
        )
        val jellyfin = MusicConfiguration(
            backend = MusicBackend.JELLYFIN,
            endpoint = optionalString(values, "voyager_jellyfin_endpoint").orEmpty(),
            password = optionalString(values, "voyager_jellyfin_api_key").orEmpty(),
            userId = optionalString(values, "voyager_jellyfin_user_id").orEmpty(),
        )
        return listOf(navidrome, jellyfin).map { configuration ->
            if (MusicConfigurationCodec.complete(configuration)) {
                configuration.copy(endpoint = ServerUrlPolicy.requireAllowed(configuration.endpoint, allowLanHttp = true).toString())
            } else configuration
        }
    }

    private fun folders(values: Map<String, Any?>): List<String> {
        val raw = values["voyager_music_folders"] ?: values["voyager_music_folder"]?.let { listOf(it) } ?: return emptyList()
        require(raw is List<*> && raw.size <= 100) { "Invalid music folders" }
        return raw.map { path ->
            require(path is String && path.length <= 2048 && path.startsWith("/") && '\u0000' !in path && ".." !in path.split('/')) { "Invalid music folder" }
            path.trimEnd('/')
        }.filter(String::isNotEmpty).distinct()
    }

    private fun favorites(raw: Any?): List<app.roadstr.feature.saved.NativeSavedPlace> {
        if (raw == null) return emptyList()
        require(raw is List<*> && raw.size <= 1000 && raw.all { it is String }) { "Invalid saved places" }
        return app.roadstr.feature.saved.NativeSavedPlacesProtocol.decodeStoredFavorites(org.json.JSONArray(raw).toString())
    }

    private fun podcastSubscriptions(raw: Any?): List<PodcastSubscription> {
        if (raw == null) return emptyList()
        require(raw is List<*> && raw.size <= MAX_PODCASTS) { "Invalid podcast subscriptions" }
        return raw.map { item ->
            require(item is Map<*, *>) { "Invalid podcast subscription" }
            val feedUrl = item["feedUrl"] as? String ?: throw IllegalArgumentException("Invalid podcast feed")
            val normalized = ServerUrlPolicy.requireAllowed(feedUrl, allowLanHttp = true).toString()
            PodcastSubscription(
                feedUrl = normalized,
                title = (item["title"] as? String)?.takeIf(String::isNotBlank) ?: normalized,
                imageUrl = item["imageUrl"] as? String,
            )
        }.distinctBy(PodcastSubscription::feedUrl)
    }

    private fun boolean(values: Map<String, Any?>, key: String, default: Boolean): Boolean {
        val value = values[key] ?: return default
        require(value is Boolean) { "Invalid boolean preference: $key" }
        return value
    }

    private fun optionalString(values: Map<String, Any?>, key: String): String? {
        val value = values[key] ?: return null
        require(value is String) { "Invalid text preference: $key" }
        return value
    }

    private const val MAX_EQUALIZER_BANDS = 32
    private const val MAX_PODCASTS = 500
    private val MODEL_PATH_KEYS = setOf("voyager_vosk_model_path", "voyager_kokoro_model_path")
    private val SUPPORTED_KEYS = setOf(
        SearchHistoryProtocol.STORAGE_KEY,
        "parking_position",
        "favorites",
        "voyager_disclaimer_v1",
        "voyager_chrome_collapsed",
        "voyager_light_theme",
        "voyager_music_folder",
        "voyager_music_folders",
        "voyager_eq_enabled",
        "voyager_eq_gains",
        "voyager_eq_preset",
        "voyager_jellyfin_api_key",
        "voyager_jellyfin_endpoint",
        "voyager_jellyfin_user_id",
        "voyager_navidrome_endpoint",
        "voyager_navidrome_password",
        "voyager_navidrome_username",
        "voyager_night_dimming",
        "voyager_onboarding_done",
        "voyager_podcast_subscriptions",
        "voyager_remap_volume",
    )
}
