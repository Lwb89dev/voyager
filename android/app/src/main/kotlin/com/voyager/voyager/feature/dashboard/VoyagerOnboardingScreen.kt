package com.voyager.voyager.feature.dashboard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.roadstr.feature.speech.NativeSpeechGateway
import app.roadstr.feature.voice.NativeVoiceGateway
import com.voyager.voyager.R
import com.voyager.voyager.core.storage.VoyagerPreferences
import com.voyager.voyager.core.ui.*
import com.voyager.voyager.feature.music.*
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun VoyagerOnboardingScreen(preferences: VoyagerPreferences, voice: NativeVoiceGateway, vosk: com.voyager.voyager.feature.voice.VoskAssets,
                            music: MusicPlugin?, onComplete: () -> Unit) {
    val context = LocalContext.current
    val activity = context as Activity
    val pager = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()
    var editor by remember { mutableStateOf("") }
    var disclaimer by remember { mutableStateOf(false) }
    val next: () -> Unit = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(4)) } }
    if (editor in listOf("NAVIDROME", "JELLYFIN")) {
        MusicServerScreen(MusicBackend.valueOf(editor), onSaved = { editor = ""; next(); scope.launch { music?.reload() } }, onBack = { editor = ""; next() })
        BackHandler { editor = ""; next() }
        return
    }
    if (editor == "folders") {
        MusicFolderScreen(onBack = { editor = ""; next(); scope.launch { music?.reload() } }, onRequestPermission = { music?.requestPermission() })
        return
    }
    VoyagerInputBarrier {
        Column(Modifier.fillMaxSize().background(VoyagerColors.Ground).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), horizontalArrangement = Arrangement.Center) {
            repeat(5) { index -> Box(Modifier.padding(horizontal = 4.dp).size(if (index == pager.currentPage) 22.dp else 8.dp, 8.dp)
                .background(if (index == pager.currentPage) VoyagerColors.Accent else VoyagerColors.Border, RoundedCornerShape(4.dp))) }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            when (page) {
                0 -> OnboardingPage(VoyagerStrings.next, next) {
                    Image(painterResource(R.drawable.voyager_brand), null, Modifier.size(108.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(18.dp))
                    Text(VoyagerStrings.welcomeTitle, Modifier.fillMaxWidth(), fontSize = 26.sp, lineHeight = 37.14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(VoyagerStrings.welcomeBody, Modifier.fillMaxWidth(), color = VoyagerColors.TextSecondary, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    OnboardingFeature(Icons.Rounded.Navigation, VoyagerStrings.featureNavTitle, VoyagerStrings.featureNavBody)
                    OnboardingFeature(Icons.Rounded.MusicNote, VoyagerStrings.featureMusicTitle, VoyagerStrings.featureMusicBody)
                    OnboardingFeature(Icons.Rounded.RecordVoiceOver, VoyagerStrings.featureVoiceTitle, VoyagerStrings.featureVoiceBody)
                    OnboardingFeature(Icons.Rounded.Cloud, VoyagerStrings.featureWeatherTitle, VoyagerStrings.featureWeatherBody)
                    OnboardingFeature(Icons.Rounded.Phone, VoyagerStrings.featurePhoneTitle, VoyagerStrings.featurePhoneBody)
                }
                1 -> OnboardingPage(VoyagerStrings.next, next) {
                    OnboardingTitle(VoyagerStrings.permsTitle, VoyagerStrings.permsBody)
                    Spacer(Modifier.height(24.dp))
                    OnboardingPermission(Icons.Rounded.LocationOn, VoyagerStrings.permLocation, VoyagerStrings.permLocationWhy,
                        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), anySuffices = true)
                    OnboardingPermission(Icons.Rounded.Notifications, VoyagerStrings.permNotifications, VoyagerStrings.permNotificationsWhy,
                        if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList())
                    OnboardingPermission(Icons.Rounded.Phone, VoyagerStrings.permPhone, VoyagerStrings.permPhoneWhy,
                        listOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS),
                        available = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY))
                }
                2 -> OnboardingPage(VoyagerStrings.skip, next) {
                    OnboardingTitle(VoyagerStrings.musicSetupTitle, VoyagerStrings.musicSetupBody)
                    Spacer(Modifier.height(24.dp))
                    OnboardingMusicChoice(Icons.Rounded.Dns, "Navidrome", "Subsonic API") { editor = "NAVIDROME" }
                    OnboardingMusicChoice(Icons.Rounded.MovieFilter, "Jellyfin", "Jellyfin API") { editor = "JELLYFIN" }
                    OnboardingMusicChoice(Icons.Rounded.SdStorage, VoyagerStrings.useLocalFiles, VoyagerStrings.backendNone) { editor = "folders" }
                }
                3 -> OnboardingPage(VoyagerStrings.next, next) {
                    OnboardingTitle(VoyagerStrings.voiceSetupTitle, VoyagerStrings.voiceSetupBody)
                    Spacer(Modifier.height(24.dp))
                    VoyagerVoiceCards(voice, vosk)
                }
                4 -> Column(Modifier.fillMaxSize().padding(start = 28.dp, top = 16.dp, end = 28.dp, bottom = 24.dp)
                    .verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(88.dp).background(VoyagerColors.Success.copy(alpha = .12f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(48.dp), tint = VoyagerColors.Success)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(VoyagerStrings.readyTitle, fontSize = 24.sp, lineHeight = 28.8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(VoyagerStrings.readyBody, color = VoyagerColors.TextSecondary, fontSize = 14.sp, lineHeight = 22.4.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(48.dp))
                    Button(onClick = { disclaimer = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
                        Icon(Icons.Rounded.Navigation, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                        Text(VoyagerStrings.letsGo, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
    if (disclaimer) {
        val language = LocalConfiguration.current.locales[0].language
        val body = remember(language) {
            val texts = context.assets.open("voyager/disclaimer.json").bufferedReader().use { JSONObject(it.readText()) }
            texts.optString(language, texts.getString("en"))
        }
        BackHandler {}
        AlertDialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            containerColor = VoyagerColors.Surface, shape = RoundedCornerShape(18.dp),
            title = { Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GppMaybe, null, Modifier.size(26.dp), tint = VoyagerColors.Warning)
                Spacer(Modifier.width(10.dp)); Text(VoyagerStrings.disclaimerTitle, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            } },
            text = { Text(body, Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), color = VoyagerColors.TextSecondary, fontSize = 12.5.sp, lineHeight = 18.125.sp) },
            confirmButton = { Column(Modifier.fillMaxWidth()) {
                Button(onClick = onComplete, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(vertical = 14.dp)) {
                    Text(VoyagerStrings.disclaimerAccept, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
                TextButton(onClick = activity::finish, Modifier.fillMaxWidth()) { Text(VoyagerStrings.disclaimerDecline, color = VoyagerColors.TextSecondary) }
            } })
    }
}

@Composable
private fun OnboardingPage(nextLabel: String, onNext: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp), content = content)
        Button(onNext, Modifier.fillMaxWidth().padding(start = 24.dp, top = 8.dp, end = 24.dp, bottom = 20.dp),
            shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
            Text(nextLabel, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OnboardingTitle(title: String, body: String) {
    Text(title, fontSize = 24.sp, lineHeight = 28.8.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    Text(body, color = VoyagerColors.TextSecondary, fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun OnboardingFeature(icon: ImageVector, title: String, body: String) {
    Row(Modifier.padding(bottom = 16.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(40.dp).background(VoyagerColors.Accent.copy(alpha = .15f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(22.dp), tint = VoyagerColors.AccentLight)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, fontSize = 15.sp, lineHeight = 21.43.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp)); Text(body, color = VoyagerColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.85.sp)
        }
    }
}

@Composable
private fun OnboardingMusicChoice(icon: ImageVector, title: String, body: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).background(VoyagerColors.Surface, RoundedCornerShape(16.dp))
        .border(1.dp, VoyagerColors.Border, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(28.dp), tint = VoyagerColors.AccentLight); Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp)); Text(body, fontSize = 13.sp, color = VoyagerColors.TextSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = VoyagerColors.TextSecondary)
    }
}

@Composable
private fun OnboardingPermission(icon: ImageVector, title: String, body: String, permissions: List<String>, anySuffices: Boolean = false, available: Boolean = true) {
    val context = LocalContext.current
    val activity = context as Activity
    val history = remember { context.getSharedPreferences("voyager_permission_requests", android.content.Context.MODE_PRIVATE) }
    var revision by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) revision++ }
        lifecycle.lifecycle.addObserver(observer); onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { revision++ }
    val granted = remember(revision, permissions) {
        permissions.isEmpty() || (if (anySuffices) permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        else permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
    }
    val blocked = !granted && permissions.any { history.getBoolean(it, false) && !activity.shouldShowRequestPermissionRationale(it) }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).background(VoyagerColors.Surface, RoundedCornerShape(16.dp))
        .border(1.dp, VoyagerColors.Border, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp), tint = VoyagerColors.AccentLight); Spacer(Modifier.width(10.dp))
            Text(title, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (granted && available) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(22.dp), tint = VoyagerColors.Success)
        }
        Spacer(Modifier.height(8.dp)); Text(body, color = VoyagerColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.85.sp)
        if (blocked) { Spacer(Modifier.height(8.dp)); Text(VoyagerStrings.permBlocked, color = VoyagerColors.Warning, fontSize = 12.sp, lineHeight = 16.8.sp) }
        if (!granted && available) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                if (blocked) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                else {
                    history.edit().also { edit -> permissions.forEach { edit.putBoolean(it, true) } }.apply()
                    launcher.launch(permissions.toTypedArray())
                }
            }, shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)) {
                Text(if (blocked) VoyagerStrings.permOpenSettings else VoyagerStrings.permGrant)
            }
        }
    }
}
