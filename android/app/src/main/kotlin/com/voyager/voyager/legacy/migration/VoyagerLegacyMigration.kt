package com.voyager.voyager.legacy.migration

import android.content.Context
import app.roadstr.roadtest.NativeLiveStoreNames
import app.roadstr.roadtest.VoyagerLegacyPlaces
import com.voyager.voyager.feature.music.EqualizerBridge
import com.voyager.voyager.feature.music.EqualizerSettingsStore
import com.voyager.voyager.feature.music.MusicConfiguration
import com.voyager.voyager.feature.music.MusicConfigurationCodec
import com.voyager.voyager.feature.music.MusicConfigurationStore
import com.voyager.voyager.feature.podcast.PodcastSubscriptionStore
import com.voyager.voyager.feature.podcast.SharedPreferencesPodcastSubscriptionStore

fun interface VoyagerLegacyReader {
    fun read(): VoyagerLegacySnapshot?
}

interface VoyagerLegacyTarget {
    fun stage(snapshot: VoyagerLegacySnapshot)
    fun commit()
    fun verify(snapshot: VoyagerLegacySnapshot)
}

interface VoyagerLegacyMigrationMarker {
    fun isComplete(): Boolean
    fun markComplete(unsupportedData: Set<String>)
}

enum class VoyagerLegacyMigrationOutcome { AlreadyComplete, NotNeeded, Migrated, Failed }

data class VoyagerLegacyMigrationResult(
    val outcome: VoyagerLegacyMigrationOutcome,
    val unsupportedData: Set<String> = emptySet(),
)

class VoyagerLegacyMigration(
    private val reader: VoyagerLegacyReader,
    private val target: VoyagerLegacyTarget,
    private val marker: VoyagerLegacyMigrationMarker,
) {
    fun run(): VoyagerLegacyMigrationResult {
        try {
            if (marker.isComplete()) return VoyagerLegacyMigrationResult(VoyagerLegacyMigrationOutcome.AlreadyComplete)
            val snapshot = try {
                reader.read()
            } catch (_: Exception) {
                return VoyagerLegacyMigrationResult(VoyagerLegacyMigrationOutcome.Failed)
            } ?: run {
                marker.markComplete(emptySet())
                return VoyagerLegacyMigrationResult(VoyagerLegacyMigrationOutcome.NotNeeded)
            }
            target.stage(snapshot)
            target.commit()
            target.verify(snapshot)
            marker.markComplete(snapshot.unsupportedData)
            return VoyagerLegacyMigrationResult(VoyagerLegacyMigrationOutcome.Migrated, snapshot.unsupportedData)
        } catch (_: Exception) {
            return VoyagerLegacyMigrationResult(VoyagerLegacyMigrationOutcome.Failed)
        }
    }
}

class AndroidVoyagerLegacyTarget(
    context: Context,
    names: NativeLiveStoreNames,
) : VoyagerLegacyTarget {
    private val identityPreferencesFile = java.io.File(context.applicationInfo.dataDir, "shared_prefs/${names.prefs("identity")}.xml")
    private val identityWasInitialized = identityPreferencesFile.isFile
    private val identity = app.roadstr.roadtest.NativeRoadTestIdentityGateway(context, names, allowLocalIdentity = true)
    private val music = MusicConfigurationStore(context)
    private val musicPreferences = context.applicationContext.getSharedPreferences("voyager_music", Context.MODE_PRIVATE)
    private val folders = com.voyager.voyager.feature.music.MusicFolderStore(context)
    private val nativePreferences = context.applicationContext.getSharedPreferences(names.prefs("ui_preferences"), Context.MODE_PRIVATE)
    private val places = VoyagerLegacyPlaces(context, names)
    private val favorites = app.roadstr.roadtest.NativeRoadTestFavoritesStore(context, names)
    private val podcasts: PodcastSubscriptionStore = SharedPreferencesPodcastSubscriptionStore(context)
    private val equalizer = EqualizerSettingsStore(context)
    private val automotive = context.applicationContext.getSharedPreferences("voyager_automotive", Context.MODE_PRIVATE)
    private val onboarding = context.applicationContext.getSharedPreferences(names.prefs("onboarding"), Context.MODE_PRIVATE)
    private var staged: VoyagerLegacySnapshot? = null

    override fun stage(snapshot: VoyagerLegacySnapshot) {
        val backends = snapshot.musicBackends.map { imported ->
            val existing = music.loadBackend(imported.backend)
            if (listOf(existing.endpoint, existing.username, existing.password, existing.userId).any(String::isNotBlank)) existing else imported
        }
        staged = snapshot.copy(
            identity = if (identityWasInitialized) null else snapshot.identity,
            musicBackends = backends,
            music = if (backends.isEmpty()) snapshot.music else
                backends.firstOrNull(MusicConfigurationCodec::complete)
                    ?: MusicConfiguration(),
            podcasts = if (contextPodcastsInitialized()) podcasts.load() else snapshot.podcasts,
            equalizer = if (musicPreferences.contains("equalizer_v1")) equalizer.load() else snapshot.equalizer,
            musicFolders = if (musicPreferences.contains("folders_v1")) folders.load() else snapshot.musicFolders,
            nightDimming = automotive.getBoolean(KEY_NIGHT_DIMMING, snapshot.nightDimming),
            remapVolume = automotive.getBoolean(KEY_REMAP_VOLUME, snapshot.remapVolume),
            chromeCollapsed = automotive.getBoolean("voyager_chrome_collapsed", snapshot.chromeCollapsed),
            lightTheme = automotive.getBoolean("light_theme", snapshot.lightTheme),
            onboardingCompleted = onboarding.getBoolean(KEY_ONBOARDING_COMPLETE, snapshot.onboardingCompleted),
            disclaimerAccepted = onboarding.getBoolean("voyager_disclaimer_v1", snapshot.disclaimerAccepted),
            nativePreferences = snapshot.nativePreferences.mapValues { (key, value) -> nativePreferences.all[key] ?: value },
            favorites = if (favorites.hasSavedState()) favorites.load() else snapshot.favorites,
        )
    }

    private val podcastPreferences = context.applicationContext.getSharedPreferences("voyager_podcasts", Context.MODE_PRIVATE)
    private fun contextPodcastsInitialized(): Boolean = podcastPreferences.contains("subscriptions_v1")

    override fun commit() {
        val snapshot = requireNotNull(staged) { "No staged Voyager migration" }
        snapshot.identity?.let { check(it.importInto(identity)) { "Identity migration failed" } }
        if (snapshot.musicBackends.isEmpty()) music.save(snapshot.music)
        else snapshot.musicBackends.forEach(music::save)
        folders.save(snapshot.musicFolders)
        check(favorites.save(snapshot.favorites)) { "Saved places could not be migrated" }
        places.importMissing(snapshot.searchHistory, snapshot.parking)
        val nativeEditor = nativePreferences.edit()
        snapshot.nativePreferences.forEach { (key, value) -> when (value) {
            is Boolean -> nativeEditor.putBoolean(key, value)
            is Int -> nativeEditor.putInt(key, value)
            is Float -> nativeEditor.putFloat(key, value)
            is String -> nativeEditor.putString(key, value)
            else -> error("Invalid native preference type")
        } }
        check(nativeEditor.commit()) { "Map preferences could not be migrated" }
        podcasts.save(snapshot.podcasts)
        equalizer.save(snapshot.equalizer)
        check(
            automotive.edit()
                .putBoolean(KEY_NIGHT_DIMMING, snapshot.nightDimming)
                .putBoolean(KEY_REMAP_VOLUME, snapshot.remapVolume)
                .putBoolean("voyager_chrome_collapsed", snapshot.chromeCollapsed)
                .putBoolean("light_theme", snapshot.lightTheme)
                .commit(),
        ) { "Automotive preferences could not be migrated" }
        check(onboarding.edit().putBoolean(KEY_ONBOARDING_COMPLETE, snapshot.onboardingCompleted)
            .putBoolean("voyager_disclaimer_v1", snapshot.disclaimerAccepted).commit()) {
            "Onboarding state could not be migrated"
        }
        EqualizerBridge.update(snapshot.equalizer)
    }

    override fun verify(snapshot: VoyagerLegacySnapshot) {
        val expected = requireNotNull(staged)
        expected.identity?.let { check(identity.holds(it.publicKey, it.flavor)) { "Identity migration verification failed" } }
        check(music.load() == expected.music) { "Music migration verification failed" }
        expected.musicBackends.forEach { config -> check(music.loadBackend(config.backend) == config) { "Secondary music configuration verification failed" } }
        check(folders.load() == expected.musicFolders) { "Music folders verification failed" }
        check(favorites.load() == expected.favorites) { "Saved places verification failed" }
        expected.nativePreferences.forEach { (key, value) -> check(nativePreferences.all[key] == value) { "Map preference verification failed" } }
        check(podcasts.load() == expected.podcasts) { "Podcast migration verification failed" }
        check(equalizer.load() == expected.equalizer) { "Equalizer migration verification failed" }
        check(automotive.getBoolean(KEY_NIGHT_DIMMING, !expected.nightDimming) == expected.nightDimming) {
            "Night-dimming migration verification failed"
        }
        check(automotive.getBoolean(KEY_REMAP_VOLUME, !expected.remapVolume) == expected.remapVolume) {
            "Key-remap migration verification failed"
        }
        check(automotive.getBoolean("voyager_chrome_collapsed", !expected.chromeCollapsed) == expected.chromeCollapsed)
        check(automotive.getBoolean("light_theme", !expected.lightTheme) == expected.lightTheme)
        check(onboarding.getBoolean("voyager_disclaimer_v1", !expected.disclaimerAccepted) == expected.disclaimerAccepted)
        check(onboarding.getBoolean(KEY_ONBOARDING_COMPLETE, !expected.onboardingCompleted) == expected.onboardingCompleted) {
            "Onboarding migration verification failed"
        }
    }

    private companion object {
        const val KEY_NIGHT_DIMMING = "night_dimming"
        const val KEY_REMAP_VOLUME = "remap_volume_keys"
        const val KEY_ONBOARDING_COMPLETE = "completed"
    }
}

class SharedPreferencesVoyagerLegacyMigrationMarker(context: Context) : VoyagerLegacyMigrationMarker {
    private val preferences = context.applicationContext.getSharedPreferences(
        "voyager_native_migration",
        Context.MODE_PRIVATE,
    )

    override fun isComplete(): Boolean = preferences.getBoolean(KEY_COMPLETE, false)

    override fun markComplete(unsupportedData: Set<String>) {
        check(
            preferences.edit()
                .putStringSet(KEY_UNSUPPORTED, unsupportedData)
                .putBoolean(KEY_COMPLETE, true)
                .commit(),
        ) { "Migration completion could not be recorded" }
    }

    private companion object {
        const val KEY_COMPLETE = "voyager_v3_complete"
        const val KEY_UNSUPPORTED = "voyager_v3_unsupported"
    }
}
