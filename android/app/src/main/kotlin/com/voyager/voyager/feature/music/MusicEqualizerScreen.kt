package com.voyager.voyager.feature.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voyager.voyager.core.ui.*
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun equalizerPresetLabel(preset: EqualizerPreset): String = when (preset) {
    EqualizerPreset.FLAT -> voyagerText("Flat", "Piatto")
    EqualizerPreset.ROAD_NOISE -> voyagerText("Road noise", "Rumore stradale")
    EqualizerPreset.SPEECH -> voyagerText("Speech", "Parlato")
    EqualizerPreset.BOOST -> "Boost"
    EqualizerPreset.RAP -> "Hip-Hop / Rap"
    EqualizerPreset.CUSTOM -> voyagerText("Custom", "Personalizzato")
    else -> preset.name.lowercase().replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MusicEqualizerScreen(onBack: () -> Unit) {
    val settings by EqualizerBridge.settings.collectAsStateWithLifecycle()
    val capabilities by EqualizerBridge.capabilities.collectAsStateWithLifecycle()
    val colors = LocalVoyagerPalette.current
    val context = LocalContext.current
    val store = remember { EqualizerSettingsStore(context) }
    fun update(value: EqualizerSettings) { store.save(value); EqualizerBridge.update(value) }
    VoyagerPage(VoyagerStrings.equalizer, onBack) {
        val bands = capabilities
        if (bands == null || bands.frequencies.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = colors.textSecondary, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        VoyagerStrings.equalizerUnavailable,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(VoyagerStrings.equalizerEnabled, color = colors.textPrimary, fontSize = 16.sp)
                        Text(VoyagerStrings.equalizerEnabledWhy, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 16.8.sp)
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { update(settings.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.accentLight,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.surfaceRaised,
                        ),
                    )
                }
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                        FilterChip(
                            selected = settings.preset == preset,
                            onClick = { update(settings.copy(preset = preset, gains = null)) },
                            label = { Text(equalizerPresetLabel(preset), fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surface,
                                labelColor = colors.textPrimary,
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = settings.preset == preset,
                                borderColor = colors.border,
                                selectedBorderColor = colors.accent,
                            ),
                        )
                    }
                    if (settings.preset == EqualizerPreset.CUSTOM) AssistChip(onClick = {}, label = { Text(equalizerPresetLabel(settings.preset)) })
                }
                Spacer(Modifier.height(24.dp))
                val gains = settings.gains ?: settings.preset.gains(bands.frequencies.size, bands.minimumDb, bands.maximumDb)
                Row(Modifier.fillMaxWidth()) {
                    bands.frequencies.forEachIndexed { index, frequency ->
                        val gain = gains.getOrElse(index) { 0.0 }.coerceIn(bands.minimumDb, bands.maximumDb)
                        val rounded = gain.roundToInt()
                        val gainLabel = if (rounded > 0) "+$rounded" else "$rounded"
                        val freqLabel = if (frequency >= 1000) {
                            val khz = frequency / 1000.0
                            if (khz == khz.toInt().toDouble()) "${khz.toInt()} kHz" else String.format(Locale.ROOT, "%.1f kHz", khz)
                        } else {
                            "${frequency.toInt()} Hz"
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(gainLabel, color = colors.textSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.height(220.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Slider(
                                    value = gain.toFloat(),
                                    onValueChange = { value ->
                                        val changed = bands.frequencies.indices.map { gains.getOrElse(it) { 0.0 } }.toMutableList()
                                        changed[index] = value.toDouble()
                                        update(settings.copy(preset = EqualizerPreset.CUSTOM, gains = changed))
                                    },
                                    valueRange = bands.minimumDb.toFloat()..bands.maximumDb.toFloat(),
                                    modifier = Modifier.requiredWidth(220.dp).rotate(-90f),
                                    thumb = {
                                        Box(Modifier.size(20.dp).clip(CircleShape).background(colors.accentLight))
                                    },
                                    track = { sliderState ->
                                        val range = sliderState.valueRange
                                        val fraction = if (range.endInclusive > range.start) {
                                            ((sliderState.value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
                                        } else 0f
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(colors.surfaceRaised),
                                        ) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth(fraction)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(colors.accent),
                                            )
                                        }
                                    },
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(freqLabel, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
