package com.voyager.voyager.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.roadstr.R as RoadstrR
import app.roadstr.core.ui.theme.RoadstrThemeId
import app.roadstr.feature.home.NativeHostSettingsBridge
import app.roadstr.feature.settings.NativeSettingsUiAction
import com.voyager.voyager.core.ui.VoyagerSection

/** Same live favorites and encrypted sync owner used by the map. */
@Composable
fun VoyagerFavoritesSettings(bridge: NativeHostSettingsBridge, theme: RoadstrThemeId) {
    val state by bridge.state.collectAsStateWithLifecycle()
    val surface = if (theme.dark) Color(0xFF1A1A2E) else Color.White
    val text = if (theme.dark) Color.White else Color(0xFF1A1A2E)
    val secondary = if (theme.dark) Color(0xFF9E9E9E) else Color(0xFF757575)
    val border = if (theme.dark) Color(0xFF2A2A40) else Color(0xFFE0E0E0)
    val accent = Color(theme.accentArgb)
    Column {
        VoyagerSection(stringResource(RoadstrR.string.native_settings_favorites_section))
        Surface(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(14.dp),
            color = surface, border = BorderStroke(.5.dp, border), contentColor = text) {
            Column {
                state.favoritePlaces.forEachIndexed { index, place ->
                    FavoriteSettingRow(Icons.Rounded.Favorite, place.label, place.address, accent, text,
                        onClick = { bridge.action(NativeSettingsUiAction.EditFavorite(index)) }, trailing = {
                            IconButton(onClick = { bridge.action(NativeSettingsUiAction.DeleteFavorite(index)) }) {
                                Icon(Icons.Rounded.DeleteOutline, stringResource(RoadstrR.string.native_saved_routes_delete), Modifier.size(20.dp), tint = secondary)
                            }
                        })
                    HorizontalDivider(color = border, thickness = .5.dp)
                }
                FavoriteSettingRow(Icons.Rounded.Add, stringResource(RoadstrR.string.native_settings_add_favorite),
                    accent = accent, text = accent, onClick = bridge::addFavorite)
                if (state.favoritePlaces.isNotEmpty()) {
                    HorizontalDivider(color = border, thickness = .5.dp)
                    FavoriteSettingRow(Icons.Outlined.FileDownload, stringResource(RoadstrR.string.native_settings_export_favorites),
                        accent = secondary, text = text, onClick = { bridge.action(NativeSettingsUiAction.ExportFavorites) })
                }
                HorizontalDivider(color = border, thickness = .5.dp)
                FavoriteSettingRow(Icons.Outlined.FileUpload, stringResource(RoadstrR.string.native_settings_import_favorites),
                    accent = secondary, text = text, onClick = { bridge.action(NativeSettingsUiAction.ImportFavorites) })
            }
        }
        Spacer(Modifier.height(16.dp))
        VoyagerSection(stringResource(RoadstrR.string.native_settings_sync_section))
        Surface(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(14.dp),
            color = surface, border = BorderStroke(.5.dp, border), contentColor = text) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(RoadstrR.string.native_settings_sync_desc), color = secondary, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                if (!state.syncIdentityAvailable) Text(stringResource(RoadstrR.string.native_settings_sync_no_identity),
                    color = secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { bridge.action(NativeSettingsUiAction.SyncPush) }, Modifier.weight(1f), enabled = !state.syncBusy, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.CloudUpload, null, Modifier.size(16.dp), tint = accent)
                            Spacer(Modifier.width(6.dp)); Text(stringResource(RoadstrR.string.native_settings_sync_push), fontSize = 12.sp, color = text)
                        }
                        OutlinedButton(onClick = { bridge.action(NativeSettingsUiAction.SyncPull) }, Modifier.weight(1f), enabled = !state.syncBusy, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.CloudDownload, null, Modifier.size(16.dp), tint = accent)
                            Spacer(Modifier.width(6.dp)); Text(stringResource(RoadstrR.string.native_settings_sync_pull), fontSize = 12.sp, color = text)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FavoriteSettingRow(if (state.syncPassphraseConfigured) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        stringResource(RoadstrR.string.native_settings_sync_passphrase), accent = secondary, text = text,
                        onClick = { bridge.action(NativeSettingsUiAction.EditSyncPassphrase) })
                    FavoriteSettingRow(Icons.Rounded.Dns, stringResource(RoadstrR.string.native_settings_sync_relay),
                        state.customSyncRelay.orEmpty(), accent = secondary, text = text,
                        onClick = { bridge.action(NativeSettingsUiAction.EditSyncRelay) })
                    if (state.syncBusy) CircularProgressIndicator(Modifier.size(16.dp).align(Alignment.CenterHorizontally), strokeWidth = 2.dp)
                }
            }
        }
    }
}

@Composable
private fun FavoriteSettingRow(icon: ImageVector, title: String, subtitle: String = "", accent: Color, text: Color,
                               onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (subtitle.isEmpty()) 48.dp else 64.dp).clickable(onClick = onClick)
        .padding(start = 16.dp, end = if (trailing == null) 16.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).background(accent.copy(alpha = .12f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = accent)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = text)
            if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 12.sp, color = Color(0xFF757575), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}
