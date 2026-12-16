package com.voyager.voyager.feature.dashboard

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.roadstr.core.ui.theme.RoadstrThemeId
import app.roadstr.feature.navigation.NativeSpeedometerStyle
import app.roadstr.feature.settings.NativeSettingsCursorStyle
import app.roadstr.feature.performance.NativePerformanceProfile
import app.roadstr.feature.voice.NativeVoiceGateway
import app.roadstr.feature.speech.NativeSpeechGateway
import com.voyager.voyager.core.storage.VoyagerPreferences
import com.voyager.voyager.core.ui.*
import com.voyager.voyager.feature.music.*
import kotlinx.coroutines.launch

@Composable
fun AutomotiveSettingsScreen(
    preferences: VoyagerPreferences,
    bridge: app.roadstr.feature.home.NativeHostSettingsBridge,
    music: MusicPlugin?,
    voice: NativeVoiceGateway,
    vosk: com.voyager.voyager.feature.voice.VoskAssets,
    state: AutomotiveUiState,
    remapVolumeKeys: Boolean,
    onKeepAwakeChange: (Boolean) -> Unit,
    onNightDimmingChange: (Boolean) -> Unit,
    onRemapVolumeChange: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val prefs by preferences.state.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf("") }
    val back = { page = "" }
    BackHandler { if (page.isEmpty()) onClose() else back() }
    val context = LocalContext.current
    val version = remember {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)
        "${info.versionName.orEmpty()} ($code)"
    }
    val store = remember { MusicConfigurationStore(context) }
    var revision by remember { mutableIntStateOf(0) }
    val nav = remember(revision) { store.loadBackend(MusicBackend.NAVIDROME) }
    val jelly = remember(revision) { store.loadBackend(MusicBackend.JELLYFIN) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val equalizer by EqualizerBridge.settings.collectAsStateWithLifecycle()
    val eqBands by EqualizerBridge.capabilities.collectAsStateWithLifecycle()
    VoyagerTheme(light = prefs.lightTheme) {
        when (page) {
            "NAVIDROME", "JELLYFIN" -> MusicServerScreen(MusicBackend.valueOf(page), onSaved = {
                revision++; page = ""; scope.launch { music?.reload() }
            }, onBack = back)
            "equalizer" -> MusicEqualizerScreen(back)
            "folders" -> MusicFolderScreen(onBack = { back(); revision++; scope.launch { music?.reload() } }, onRequestPermission = { music?.requestPermission() })
            else -> VoyagerPage(VoyagerStrings.settings, onClose) {
                Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp)) {
                    item { VoyagerSection(VoyagerStrings.sectionMusic) }
                    item { VoyagerNavigationRow("Navidrome", if (MusicConfigurationCodec.complete(nav)) nav.endpoint else VoyagerStrings.backendNone, Icons.Rounded.Dns) { page = "NAVIDROME" } }
                    item { VoyagerNavigationRow("Jellyfin", if (MusicConfigurationCodec.complete(jelly)) jelly.endpoint else VoyagerStrings.backendNone, Icons.Rounded.MovieFilter) { page = "JELLYFIN" } }
                    item {
                        val folders = remember(revision) { MusicFolderStore(context).load() }
                        VoyagerNavigationRow(VoyagerStrings.musicFolder, when (folders.size) {
                            0 -> VoyagerStrings.folderNotChosen
                            1 -> java.io.File(folders[0]).name
                            else -> voyagerText("${folders.size} folders", "${folders.size} cartelle")
                        }, Icons.Rounded.SdStorage) { page = "folders" }
                    }
                    item { VoyagerNavigationRow(VoyagerStrings.equalizer,
                        if (eqBands == null) VoyagerStrings.notInstalled else if (!equalizer.enabled) VoyagerStrings.off else equalizerPresetLabel(equalizer.preset),
                        Icons.Rounded.GraphicEq) { page = "equalizer" } }
                    item { Spacer(Modifier.height(24.dp)); VoyagerSection(VoyagerStrings.sectionVoice) }
                    item { VoyagerVoiceCards(voice, vosk) }
                    item { Spacer(Modifier.height(24.dp)); VoyagerSection(VoyagerStrings.sectionMapTheme) }
                    item { SettingsChoice(VoyagerStrings.mapTheme, Icons.Rounded.Palette, prefs.native.themeId, RoadstrThemeId.entries,
                        { themeLabel(it) }) { value -> preferences.updateNative { it.copy(themeId = value) } } }
                    item { VoyagerSettingSwitch(VoyagerStrings.autoDark, VoyagerStrings.autoDarkWhy, prefs.native.autoDarkEnabled) { value -> preferences.updateNative { it.copy(autoDarkEnabled = value) } } }
                    item { VoyagerSettingSwitch(VoyagerStrings.imperialUnits, VoyagerStrings.imperialUnitsWhy, prefs.native.imperialUnits) { value -> preferences.updateNative { it.copy(imperialUnits = value) } } }
                    item { VoyagerSettingSwitch(VoyagerStrings.mapEngine, VoyagerStrings.mapEngineWhy, prefs.native.performanceProfile.mapEngine.name != "LegacyRaster") { value -> preferences.updateNative { it.copy(performanceProfile = if (value) NativePerformanceProfile.Default else NativePerformanceProfile.Balanced) } } }
                    item { SettingsChoice(VoyagerStrings.speedometerStyle, Icons.Rounded.Speed, prefs.native.speedometerStyle, NativeSpeedometerStyle.entries,
                        { speedometerLabel(it) }) { value -> preferences.updateNative { it.copy(speedometerStyle = value) } } }
                    item { SettingsChoice(VoyagerStrings.cursorStyle, Icons.Rounded.DirectionsCar, prefs.native.cursorStyle, NativeSettingsCursorStyle.entries,
                        { cursorLabel(it) }) { value -> preferences.updateNative { it.copy(cursorStyle = value) } } }
                    item { VoyagerSettingSwitch(VoyagerStrings.showAltitude, VoyagerStrings.showAltitudeWhy, prefs.native.showAltitude) { value -> preferences.updateNative { it.copy(showAltitude = value) } } }
                    item { Spacer(Modifier.height(24.dp)); VoyagerFavoritesSettings(bridge, prefs.native.themeId) }
                    item { Spacer(Modifier.height(24.dp)); VoyagerSection(VoyagerStrings.sectionDisplay) }
                    item { VoyagerSettingSwitch(VoyagerStrings.lightTheme, VoyagerStrings.lightThemeWhy, prefs.lightTheme, preferences::setLightTheme) }
                    item { VoyagerSettingSwitch(VoyagerStrings.keepScreenOn, VoyagerStrings.keepScreenOnWhy, state.keepAwake, onKeepAwakeChange) }
                    item { VoyagerSettingSwitch(VoyagerStrings.nightDimming, VoyagerStrings.nightDimmingWhy, state.nightDimming, onNightDimmingChange) }
                    item { VoyagerSettingSwitch(VoyagerStrings.wheelControls, VoyagerStrings.wheelControlsWhy, remapVolumeKeys, onRemapVolumeChange) }
                    item { Spacer(Modifier.height(24.dp)); VoyagerSection(VoyagerStrings.sectionInfo) }
                    item { VoyagerInfoRow(VoyagerStrings.infoVersion, version) }
                    item { VoyagerInfoRow(VoyagerStrings.infoNavigation, "Roadstr · OSRM") }
                    item { VoyagerInfoRow(VoyagerStrings.infoMaps, "openstreetmap.org") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org"))) } }
                    item { VoyagerInfoRow(VoyagerStrings.infoWeather, "open-meteo.com") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com"))) } }
                    item { VoyagerInfoRow(VoyagerStrings.infoSpeech, "Kokoro · eSpeak-NG") }
                    item { VoyagerInfoRow(VoyagerStrings.infoLicence, "GPL v3") }
                    item { VoyagerInfoRow(VoyagerStrings.infoSource, "github.com/Lwb89dev/voyager") { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Lwb89dev/voyager"))) } }
                    item { Spacer(Modifier.height(16.dp)); VoyagerSupportTile(snackbar) }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun <T> SettingsChoice(title: String, icon: ImageVector, selected: T, choices: List<T>, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = LocalVoyagerPalette.current
    VoyagerSettingsRow {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(20.dp), tint = colors.accentLight)
            Spacer(Modifier.width(12.dp))
            Text(title, Modifier.weight(1f), fontSize = 14.sp, color = colors.textPrimary)
            Box {
                TextButton(onClick = { expanded = true }, contentPadding = PaddingValues(0.dp)) {
                    Text(label(selected), fontSize = 13.sp, color = colors.textPrimary)
                    Icon(Icons.Rounded.ArrowDropDown, null, tint = colors.textSecondary)
                }
                DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                    choices.forEach { option -> DropdownMenuItem(text = { Text(label(option), fontSize = 13.sp) }, onClick = { onSelect(option); expanded = false }) }
                }
            }
        }
    }
}

@Composable
private fun themeLabel(value: RoadstrThemeId): String = androidx.compose.ui.res.stringResource(intArrayOf(
    app.roadstr.R.string.native_settings_theme_light_nostr, app.roadstr.R.string.native_settings_theme_light_bitcoin,
    app.roadstr.R.string.native_settings_theme_dark_nostr, app.roadstr.R.string.native_settings_theme_dark_bitcoin)[value.ordinal])

@Composable
private fun speedometerLabel(value: NativeSpeedometerStyle): String = androidx.compose.ui.res.stringResource(intArrayOf(
    app.roadstr.R.string.native_settings_speedometer_classic, app.roadstr.R.string.native_settings_speedometer_digital,
    app.roadstr.R.string.native_settings_speedometer_analog, app.roadstr.R.string.native_settings_speedometer_sport,
    app.roadstr.R.string.native_settings_speedometer_minimal)[value.ordinal])

@Composable
private fun cursorLabel(value: NativeSettingsCursorStyle): String = androidx.compose.ui.res.stringResource(intArrayOf(
    app.roadstr.R.string.native_settings_cursor_standard, app.roadstr.R.string.native_settings_cursor_formula1,
    app.roadstr.R.string.native_settings_cursor_suv, app.roadstr.R.string.native_settings_cursor_racing,
    app.roadstr.R.string.native_settings_cursor_electric, app.roadstr.R.string.native_settings_cursor_city,
    app.roadstr.R.string.native_settings_cursor_classic500)[value.ordinal])
