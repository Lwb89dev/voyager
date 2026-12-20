package com.voyager.voyager.feature.music

import android.content.Context
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voyager.voyager.core.ui.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class MusicFolderStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("voyager_music", Context.MODE_PRIVATE)
    fun load(): List<String> = preferences.getString("folders_v1", null)?.let { raw ->
        val array = JSONArray(raw)
        List(array.length()) { array.getString(it) }
    }.orEmpty()
    fun save(paths: List<String>) {
        preferences.edit().putString("folders_v1", JSONArray(paths.distinct()).toString()).apply()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicFolderScreen(onBack: () -> Unit, onRequestPermission: () -> Unit) {
    val context = LocalContext.current
    val store = remember { MusicFolderStore(context) }
    val repository = remember { MediaStoreAudioRepository(context) }
    var allowed by remember { mutableStateOf(repository.permissionGranted()) }
    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) allowed = repository.permissionGranted() }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val root = remember { Environment.getExternalStorageDirectory().canonicalFile }
    var current by remember { mutableStateOf(root) }
    var chosen by remember { mutableStateOf(store.load()) }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var unreadable by remember { mutableStateOf(false) }
    LaunchedEffect(current, allowed) {
        if (allowed) {
            loading = true
            val found = withContext(Dispatchers.IO) { current.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase(java.util.Locale.ROOT) } }
            unreadable = found == null
            entries = found.orEmpty(); loading = false
        }
    }
    val back = { if (current != root) current = current.parentFile ?: root else onBack() }
    BackHandler(onBack = onBack)
    val colors = LocalVoyagerPalette.current
    VoyagerPage(VoyagerStrings.chooseMusicFolder, onBack, actions = {
        if (allowed && !unreadable) TextButton(enabled = current.path !in chosen, onClick = {
            chosen = (chosen + current.path).distinct(); store.save(chosen)
        }) { Text(if (current.path in chosen) VoyagerStrings.folderAdded else VoyagerStrings.useThisFolder,
            color = if (current.path in chosen) colors.textSecondary else colors.accentLight,
            fontWeight = FontWeight.Bold, letterSpacing = 0.sp) }
    }, contentWindowInsets = WindowInsets.statusBars) {
        when {
            !allowed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(VoyagerStrings.storageAccessWhy, color = colors.textSecondary)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = onRequestPermission) { Text(VoyagerStrings.permGrant) }
                }
            }
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            unreadable -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(VoyagerStrings.folderUnreadable) }
            else -> {
                if (chosen.isNotEmpty()) FlowRow(Modifier.fillMaxWidth().background(colors.surfaceRaised).padding(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chosen.forEach { path -> InputChip(selected = false, onClick = {},
                        modifier = Modifier.defaultMinSize(minHeight = 38.dp),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                        colors = InputChipDefaults.inputChipColors(containerColor = colors.surface,
                            labelColor = colors.textPrimary, trailingIconColor = colors.textSecondary),
                        label = { Text(File(path).name) }, trailingIcon = {
                        IconButton(onClick = { chosen = chosen - path; store.save(chosen) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, voyagerText("Remove", "Rimuovi"), Modifier.size(16.dp))
                        }
                    }) }
                }
                Row(Modifier.fillMaxWidth().background(colors.surface).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back, enabled = current != root) { Icon(Icons.Rounded.ArrowUpward, voyagerText("Up", "Su")) }
                    Text(current.path, modifier = Modifier.weight(1f), color = colors.textSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp,
                        lineHeight = 18.57.sp, textAlign = TextAlign.Right,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Rtl))
                }
                if (entries.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(VoyagerStrings.folderNoSubfolders, color = colors.textSecondary) }
                else LazyColumn(Modifier.fillMaxSize()) {
                    items(entries, key = { it.path }) { directory ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable {
                            // Stay on the shared volume when a directory is a symbolic link.
                            val target = directory.canonicalFile
                            if (target.path.startsWith(root.path + File.separator)) current = target
                        }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Folder, null, tint = colors.accentLight)
                            Spacer(Modifier.width(18.dp)); Text(directory.name, color = colors.textPrimary, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}
