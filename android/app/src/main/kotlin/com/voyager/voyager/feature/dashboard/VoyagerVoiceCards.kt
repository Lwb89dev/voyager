package com.voyager.voyager.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.roadstr.feature.speech.*
import app.roadstr.feature.voice.*
import com.voyager.voyager.core.storage.VoyagerPreferences
import com.voyager.voyager.core.ui.*
import kotlin.math.roundToInt

@Composable
fun VoyagerVoiceCards(voice: NativeVoiceGateway, vosk: com.voyager.voyager.feature.voice.VoskAssets) {
    val voiceState by voice.state.collectAsStateWithLifecycle()
    val speechState by vosk.state.collectAsStateWithLifecycle()
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    val palette = LocalVoyagerPalette.current
    androidx.compose.runtime.LaunchedEffect(language) { vosk.selectLanguage(language) }
    VoiceCard(Icons.Rounded.RecordVoiceOver, VoyagerStrings.kokoroCardTitle, VoyagerStrings.kokoroCardBody,
        ready = voiceState.status in listOf(NativeVoiceRuntimeStatus.Ready, NativeVoiceRuntimeStatus.Speaking),
        downloading = voiceState.status == NativeVoiceRuntimeStatus.Downloading, fraction = voiceState.downloadFraction,
        failed = voiceState.status == NativeVoiceRuntimeStatus.Failed, onDownload = voice::downloadAssets,
        trailing = { if (voiceState.status in listOf(NativeVoiceRuntimeStatus.Ready, NativeVoiceRuntimeStatus.Speaking)) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { voice.previewVoice(NativeVoiceGender.Female) }, Modifier.weight(1f),
                    enabled = voiceState.status != NativeVoiceRuntimeStatus.Speaking,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accent),
                    contentPadding = PaddingValues(start = 16.dp, end = 24.dp)) {
                    Icon(Icons.Rounded.Female, null, Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)); Text(VoyagerStrings.kokoroVoiceFemale)
                }
                OutlinedButton(onClick = { voice.previewVoice(NativeVoiceGender.Male) }, Modifier.weight(1f),
                    enabled = voiceState.status != NativeVoiceRuntimeStatus.Speaking,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accent),
                    contentPadding = PaddingValues(start = 16.dp, end = 24.dp)) {
                    Icon(Icons.Rounded.Male, null, Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)); Text(VoyagerStrings.kokoroVoiceMale)
                }
            }
        } })
    VoiceCard(Icons.Rounded.Mic, VoyagerStrings.voskCardTitle, VoyagerStrings.voskCardBody,
        ready = speechState.status == com.voyager.voyager.feature.voice.VoskAssetStatus.READY,
        downloading = speechState.status == com.voyager.voyager.feature.voice.VoskAssetStatus.DOWNLOADING, fraction = speechState.progress,
        unsupported = speechState.status == com.voyager.voyager.feature.voice.VoskAssetStatus.UNSUPPORTED,
        failed = speechState.status == com.voyager.voyager.feature.voice.VoskAssetStatus.FAILED, onDownload = vosk::download)
}

@Composable
private fun VoiceCard(icon: ImageVector, title: String, body: String, ready: Boolean, downloading: Boolean,
                      fraction: Double, failed: Boolean, unsupported: Boolean = false, onDownload: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    val colors = LocalVoyagerPalette.current
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).background(colors.surface, RoundedCornerShape(14.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(20.dp), tint = colors.accentLight)
            Spacer(Modifier.width(10.dp))
            Text(title, Modifier.weight(1f), color = colors.textPrimary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            if (ready) Icon(Icons.Rounded.CheckCircle, VoyagerStrings.voiceModelReady, Modifier.size(20.dp), tint = VoyagerColors.Success)
        }
        Spacer(Modifier.height(6.dp))
        Text(body, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 17.14.sp)
        when {
            unsupported -> {
                Spacer(Modifier.height(10.dp))
                Text(VoyagerStrings.voskUnsupportedLanguage, color = colors.textSecondary,
                    fontSize = 12.sp, lineHeight = 17.14.sp, fontStyle = FontStyle.Italic)
            }
            downloading -> {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = { fraction.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)), color = colors.accent,
                    trackColor = colors.border, strokeCap = StrokeCap.Butt, gapSize = 0.dp, drawStopIndicator = {})
                Spacer(Modifier.height(4.dp))
                Text("${(fraction * 100).roundToInt()}% · ${VoyagerStrings.voiceModelDownloading}", color = colors.textSecondary,
                    fontSize = 11.sp, lineHeight = 15.71.sp)
            }
            !ready -> {
                if (failed) {
                    Spacer(Modifier.height(8.dp))
                    Text(voyagerText("Download failed", "Download non riuscito"), color = VoyagerColors.Error,
                        fontSize = 11.sp, lineHeight = 15.71.sp)
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = onDownload, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(vertical = 14.dp)) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(if (failed) VoyagerStrings.voiceModelRetry else VoyagerStrings.voiceModelDownload, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        trailing?.invoke()
    }
}
