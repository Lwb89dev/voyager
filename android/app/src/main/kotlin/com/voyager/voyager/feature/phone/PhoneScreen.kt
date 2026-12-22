package com.voyager.voyager.feature.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voyager.voyager.R
import com.voyager.voyager.core.ui.VoyagerColors

@Composable
fun PhoneScreen(plugin: PhonePlugin, compact: Boolean = false) {
    val call by plugin.state.collectAsStateWithLifecycle()
    val current = call
    ProvideTextStyle(LocalTextStyle.current.copy(lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None,
        mode = LineHeightStyle.Mode.Fixed,
    ))) {
        if (current != null) {
            CallCard(plugin, current, compact)
        } else if (!compact) {
            // The overlay can outlive the call by a frame. Never put messages over the map.
            val messages by plugin.messages.collectAsStateWithLifecycle()
            MessagePane(messages)
        }
    }
}

@Composable
private fun CallCard(plugin: PhonePlugin, current: CallInfo, compact: Boolean) {
    Column(
        modifier = Modifier
            .then(if (compact) Modifier else Modifier.fillMaxSize())
            .background(VoyagerColors.Surface, RoundedCornerShape(if (compact) 20.dp else 0.dp))
            .then(if (compact) Modifier.border(1.dp, VoyagerColors.Accent, RoundedCornerShape(20.dp)) else Modifier)
            .padding(if (compact) 17.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (compact) Arrangement.Top else Arrangement.Center,
    ) {
        Text(
            text = current.displayName?.takeIf(String::isNotBlank) ?: current.number.ifBlank { stringResource(R.string.voyager_unknown_caller) },
            color = VoyagerColors.TextPrimary,
            fontSize = if (compact) 26.sp else 44.sp,
            lineHeight = if (compact) 37.sp else 63.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = if (compact) 12.dp else 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CallAction(
                icon = Icons.Rounded.CallEnd,
                color = VoyagerColors.Error,
                label = stringResource(if (current.ringing) R.string.voyager_reject_call else R.string.voyager_end_call),
                onClick = { plugin.reject() },
            )
            if (current.ringing) {
                CallAction(
                    icon = Icons.Rounded.Call,
                    color = VoyagerColors.Success,
                    label = stringResource(R.string.voyager_answer_call),
                    onClick = { plugin.answer() },
                )
            }
        }
    }
}

@Composable
private fun MessagePane(messages: List<MessagePreview>) {
    val pane = Modifier.fillMaxSize().background(VoyagerColors.Ground)
    if (messages.isEmpty()) {
        Box(pane, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.voyager_no_messages), color = VoyagerColors.TextSecondary,
                fontSize = 20.sp, lineHeight = 29.sp)
        }
        return
    }
    LazyColumn(
        pane.statusBarsPadding().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(messages.size) { index ->
            val message = messages[index]
            Column(Modifier.fillMaxWidth().background(VoyagerColors.Surface, RoundedCornerShape(16.dp)).padding(16.dp)) {
                Text(message.sender, color = VoyagerColors.AccentLight, fontSize = 20.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.size(6.dp))
                Text(message.body, color = VoyagerColors.TextPrimary, fontSize = 20.sp, lineHeight = 28.sp,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CallAction(icon: ImageVector, color: Color, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
    }
}
