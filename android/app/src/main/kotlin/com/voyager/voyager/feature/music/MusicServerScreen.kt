package com.voyager.voyager.feature.music

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyager.voyager.core.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MusicServerScreen(backend: MusicBackend, onSaved: () -> Unit, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { MusicConfigurationStore(context) }
    val initial = remember(backend) { store.loadBackend(backend) }
    var endpoint by remember { mutableStateOf(initial.endpoint) }
    var first by remember { mutableStateOf(if (backend == MusicBackend.NAVIDROME) initial.username else initial.password) }
    var second by remember { mutableStateOf(if (backend == MusicBackend.NAVIDROME) initial.password else initial.userId) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var ok by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val colors = LocalVoyagerPalette.current
    val nav = backend == MusicBackend.NAVIDROME
    val connected = VoyagerStrings.connectionOk
    val failed = voyagerText("Connection failed", "Connessione non riuscita")
    val savedFailed = voyagerText("Settings could not be saved", "Impossibile salvare le impostazioni")
    fun configuration() = MusicConfiguration(backend, endpoint.trim(), if (nav) first.trim() else "",
        if (nav) second else first.trim(), if (nav) "" else second.trim())
    VoyagerPage(if (nav) "Navidrome" else "Jellyfin", onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            ServerField(endpoint, { endpoint = it }, VoyagerStrings.serverAddress,
                if (nav) "http://192.168.1.100:4533" else "http://192.168.1.100:8096", keyboard = KeyboardType.Uri)
            ServerField(first, { first = it }, if (nav) VoyagerStrings.username else VoyagerStrings.apiKey)
            ServerField(second, { second = it }, if (nav) VoyagerStrings.password else VoyagerStrings.userId, secret = nav)
            Spacer(Modifier.height(20.dp))
            result?.let { Text(it, Modifier.padding(bottom = 14.dp), fontSize = 14.sp,
                color = if (ok) VoyagerColors.Success else VoyagerColors.Error) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedButton(
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.textPrimary.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent),
                    onClick = {
                    busy = true; result = null
                    val config = configuration()
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                if (nav) NavidromeClient(config.endpoint, config.username, config.password).ping()
                                else JellyfinClient(config.endpoint, config.password, config.userId).ping()
                            }
                            ok = true; result = connected
                        } catch (error: Exception) {
                            if (error is CancellationException) throw error
                            // Never echo exception URLs: Subsonic URLs carry authentication parameters.
                            ok = false; result = "$failed (${error.javaClass.simpleName})"
                        } finally { busy = false }
                    }
                }) { Text(if (busy) "…" else VoyagerStrings.testConnection, fontSize = 14.sp) }
                Button(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(vertical = 16.dp), enabled = !busy, onClick = {
                    busy = true
                    val config = configuration()
                    scope.launch {
                        try { withContext(Dispatchers.IO) { store.save(config) }; onSaved() }
                        catch (error: Exception) {
                            if (error is CancellationException) throw error
                            ok = false; result = savedFailed
                        } finally { busy = false }
                    }
                }) { Text(VoyagerStrings.save, fontSize = 14.sp) }
            }
        }
    }
}

@Composable
private fun ServerField(value: String, onChange: (String) -> Unit, label: String, hint: String = "",
                        secret: Boolean = false, keyboard: KeyboardType = KeyboardType.Text) {
    val colors = LocalVoyagerPalette.current
    TextField(value, onChange, Modifier.fillMaxWidth().padding(bottom = 16.dp), singleLine = true,
        label = { Text(label) }, placeholder = { Text(hint) }, shape = RoundedCornerShape(12.dp),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else keyboard),
        colors = TextFieldDefaults.colors(focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
            focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary,
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedLabelColor = colors.textSecondary, focusedLabelColor = colors.accentLight))
}
