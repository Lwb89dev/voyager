package com.voyager.voyager.feature.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voyager.voyager.R
import com.voyager.voyager.core.ui.VoyagerColors

@Composable
fun PhoneScreen(plugin: PhonePlugin, compact: Boolean = false) {
    val call by plugin.state.collectAsStateWithLifecycle()
    val messages by plugin.messages.collectAsStateWithLifecycle()
    val consent by plugin.messageConsent.collectAsStateWithLifecycle()
    val access by plugin.messageAccess.collectAsStateWithLifecycle()
    val current = call
    if (current == null) {
        MessagePane(
            messages = if (compact) messages.take(1) else messages,
            consent = consent,
            access = access,
            compact = compact,
        )
        return
    }
    Column(
        modifier = Modifier
            .then(if (compact) Modifier else Modifier.fillMaxSize())
            .background(if (compact) VoyagerColors.Surface else VoyagerColors.Ground, RoundedCornerShape(if (compact) 20.dp else 0.dp))
            .then(if (compact) Modifier.border(1.dp, VoyagerColors.Accent, RoundedCornerShape(20.dp)) else Modifier)
            .padding(if (compact) 16.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (compact) Arrangement.Top else Arrangement.Center,
    ) {
        Text(
            text = current.number.ifBlank { stringResource(R.string.voyager_unknown_caller) },
            color = VoyagerColors.TextPrimary,
            fontSize = if (compact) 26.sp else 44.sp,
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
                label = stringResource(R.string.voyager_reject_call),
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
private fun MessagePane(
    messages: List<MessagePreview>,
    consent: Boolean,
    access: Boolean,
    compact: Boolean,
) {
    val text = when {
        !consent -> stringResource(R.string.voyager_messages_need_consent)
        !access -> stringResource(R.string.voyager_messages_need_access)
        messages.isEmpty() -> stringResource(R.string.voyager_no_messages)
        else -> null
    }
    Column(
        modifier = Modifier
            .then(if (compact) Modifier else Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
            .background(if (compact) VoyagerColors.Surface else VoyagerColors.Ground, RoundedCornerShape(if (compact) 20.dp else 0.dp))
            .then(if (compact) Modifier.border(1.dp, VoyagerColors.Accent, RoundedCornerShape(20.dp)) else Modifier)
            .padding(if (compact) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (text != null) {
            Text(text = text, color = VoyagerColors.TextSecondary, fontSize = if (compact) 18.sp else 20.sp)
            return@Column
        }
        messages.forEach { message ->
            Text(
                text = message.sender.ifBlank { stringResource(R.string.voyager_message_sender) },
                color = VoyagerColors.TextPrimary,
                fontSize = if (compact) 22.sp else 28.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = message.body,
                color = VoyagerColors.TextPrimary,
                fontSize = if (compact) 18.sp else 22.sp,
                maxLines = if (compact) 2 else 4,
                overflow = TextOverflow.Ellipsis,
            )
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
