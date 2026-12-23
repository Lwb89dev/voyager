package com.voyager.voyager.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun voyagerText(english: String, italian: String): String =
    if (LocalConfiguration.current.locales[0].language == "it") italian else english

@Composable
fun VoyagerAppBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    val colors = LocalVoyagerPalette.current
    Row(Modifier.fillMaxWidth().height(56.dp)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(56.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, voyagerText("Back", "Indietro"), tint = colors.textPrimary, modifier = Modifier.size(24.dp))
            }
        }
        Text(title, Modifier.weight(1f).padding(horizontal = 16.dp), color = colors.textPrimary, fontSize = 20.sp,
            lineHeight = 24.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
fun VoyagerPage(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.systemBars,
    content: @Composable ColumnScope.() -> Unit,
) {
    VoyagerInputBarrier {
        Column(Modifier.fillMaxSize().background(LocalVoyagerPalette.current.background).windowInsetsPadding(contentWindowInsets).imePadding()) {
            VoyagerAppBar(title, onBack, actions)
            content()
        }
    }
}

@Composable
fun VoyagerSection(title: String) {
    Text(title, Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp), color = LocalVoyagerPalette.current.accentLight,
        fontSize = 12.sp, lineHeight = 17.14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
}

@Composable
fun VoyagerSettingsRow(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)
        .background(LocalVoyagerPalette.current.surface, RoundedCornerShape(14.dp))
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 16.dp, vertical = 13.dp), content = content)
}

@Composable
fun VoyagerNavigationRow(title: String, value: String, icon: ImageVector, onClick: () -> Unit) {
    val colors = LocalVoyagerPalette.current
    VoyagerSettingsRow(onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = colors.accentLight, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, Modifier.weight(1f), color = colors.textPrimary, fontSize = 14.sp, lineHeight = 20.sp)
            Text(value, Modifier.weight(1f, fill = false), color = colors.textSecondary, fontSize = 13.sp,
                lineHeight = 18.57.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Rounded.ChevronRight, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun VoyagerSettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalVoyagerPalette.current
    VoyagerSettingsRow(onClick = { onChange(!checked) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = colors.textPrimary, fontSize = 14.sp, lineHeight = 20.sp)
            Switch(checked, onChange, colors = SwitchDefaults.colors(
                checkedThumbColor = colors.accentLight, checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary, uncheckedTrackColor = colors.surfaceRaised,
                uncheckedBorderColor = if (colors.background.red < 0.5f) Color.White else Color.Black))
        }
        Text(subtitle, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 16.8.sp)
    }
}

@Composable
fun VoyagerInfoRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    val colors = LocalVoyagerPalette.current
    VoyagerSettingsRow(onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = colors.textPrimary, fontSize = 14.sp, lineHeight = 20.sp)
            Text(value, color = if (onClick == null) colors.textSecondary else colors.accentLight, fontSize = 13.sp, lineHeight = 18.57.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
