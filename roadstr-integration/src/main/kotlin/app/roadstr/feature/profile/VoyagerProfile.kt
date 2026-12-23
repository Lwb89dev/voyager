package app.roadstr.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import app.roadstr.R

@Composable
fun VoyagerLoggedOutProfile(waiting: Boolean, onClose: () -> Unit, onAmber: () -> Unit, onNsec: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var amberPrompt by remember { mutableStateOf(false) }
    VoyagerProfileFrame(onClose) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(92.dp).clip(CircleShape)
                .background(profileSheen()).border(2.dp, colors.primary.copy(alpha = .75f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PersonOutline, null, Modifier.size(44.dp), tint = colors.primary)
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.voyager_profile_notConnected), Modifier.align(Alignment.CenterHorizontally), color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 20.sp)
            if (waiting) Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp)); Text(stringResource(R.string.voyager_profile_waitingForAmberResponse), fontSize = 12.sp)
            }
            Spacer(Modifier.height(32.dp))
            Text(stringResource(R.string.voyager_profile_loginWithNostrTitle), Modifier.padding(start = 4.dp, bottom = 8.dp),
                fontSize = 11.sp, lineHeight = 15.7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = colors.onSurfaceVariant)
            ProfileLoginTile(false, { amberPrompt = true })
            Spacer(Modifier.height(8.dp))
            ProfileLoginTile(true, onNsec)
            Spacer(Modifier.height(24.dp))
            Row(Modifier.profileCard(18, colors.primary.copy(alpha = .4f)).padding(14.9.dp)) {
                Icon(Icons.Outlined.Info, null, Modifier.size(18.dp), tint = colors.primary)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.voyager_profile_nostrIdentityInfo), fontSize = 12.sp, lineHeight = 18.sp, color = colors.onSurfaceVariant)
            }
    }
    if (amberPrompt) AlertDialog(onDismissRequest = { amberPrompt = false }, containerColor = colors.surface, tonalElevation = 0.dp, shape = RoundedCornerShape(26.dp),
        title = { Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Security, null, Modifier.size(20.dp), tint = colors.primary)
            Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.voyager_profile_amberDialogTitle), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        } },
        text = { Text(stringResource(R.string.voyager_profile_amberDescription), fontSize = 13.sp, lineHeight = 19.5.sp, color = colors.onSurfaceVariant) },
        confirmButton = { Button(onClick = { amberPrompt = false; onAmber() }, shape = RoundedCornerShape(10.dp)) {
            Icon(Icons.Rounded.Security, null, Modifier.size(18.dp), tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.voyager_profile_requestKeyFromAmber), color = Color.White)
        } },
        dismissButton = { TextButton(onClick = { amberPrompt = false }) { Text(stringResource(R.string.voyager_profile_cancel), color = colors.onSurfaceVariant) } })
}

@Composable
private fun profileSheen(): Brush {
    val c = MaterialTheme.colorScheme
    val dark = c.background.red < .5f
    return Brush.linearGradient(listOf(lerp(c.surface, c.primary, if (dark) .10f else .045f), c.surface,
        lerp(c.surface, c.primary, if (dark) .04f else .02f)))
}

@Composable
internal fun Modifier.profileCard(radius: Int, edge: Color): Modifier = clip(RoundedCornerShape(radius.dp))
    .background(profileSheen()).border(1.dp, edge, RoundedCornerShape(radius.dp))

@Composable
private fun ProfileLoginTile(nsec: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val iconColor = if (nsec) Color(0xFFFFB800) else c.primary
    Row(Modifier.fillMaxWidth().profileCard(18, if (nsec) iconColor.copy(alpha = .4f) else c.outline)
        .clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(iconColor.copy(alpha = .10f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(if (nsec) Icons.Rounded.Key else Icons.Rounded.Security, null, Modifier.size(22.dp), tint = iconColor)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(if (nsec) R.string.voyager_profile_nsecLoginOption else R.string.voyager_profile_amberNip55Title), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(if (nsec) R.string.voyager_profile_nsecLoginDescription else R.string.voyager_profile_amberLoginDescription), fontSize = 12.sp, lineHeight = 17.14.sp, color = c.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(20.dp), tint = c.onSurfaceVariant)
    }
}

/** No saved state, clipboard reads or diagnostic strings containing the input. */
@Composable
fun VoyagerNsecDialog(onDismiss: () -> Unit, onLogin: (String) -> Boolean) {
    var step by remember { mutableIntStateOf(0) }
    var acknowledged by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    val c = MaterialTheme.colorScheme
    val warning = Color(0xFFFFB800)
    if (step == 2) {
        AlertDialog(onDismissRequest = onDismiss, containerColor = c.surface, shape = RoundedCornerShape(26.dp),
            title = { Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(20.dp), tint = Color(0xFFFF4444))
                Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.voyager_profile_invalidNsecTitle), fontSize = 16.sp)
            } },
            text = { Text(stringResource(R.string.voyager_profile_invalidNsecMessage), fontSize = 13.sp, lineHeight = 18.6.sp, color = c.onSurfaceVariant) },
            confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.voyager_profile_ok)) } })
        return
    }
    AlertDialog(onDismissRequest = { input = ""; onDismiss() }, containerColor = c.surface, shape = RoundedCornerShape(26.dp),
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
        title = { Row(verticalAlignment = Alignment.CenterVertically) {
            if (step == 0) { Icon(Icons.Rounded.WarningAmber, null, Modifier.size(22.dp), tint = warning); Spacer(Modifier.width(8.dp)) }
            Text(stringResource(if (step == 0) R.string.voyager_profile_warningTitle else R.string.voyager_profile_enterNsecTitle), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (step == 0) {
                    Text(stringResource(R.string.voyager_profile_nsecWarning), fontSize = 13.sp, lineHeight = 19.5.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.voyager_profile_amberSecureMethodHint), Modifier.background(warning.copy(alpha = .10f), RoundedCornerShape(8.dp)).border(1.dp, warning.copy(alpha = .40f), RoundedCornerShape(8.dp)).padding(10.dp), color = warning, fontSize = 12.sp, lineHeight = 16.8.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.clickable { acknowledged = !acknowledged }, verticalAlignment = Alignment.Top) {
                        Checkbox(acknowledged, { acknowledged = it })
                        Text(stringResource(R.string.voyager_profile_nsecRiskAcknowledgment), Modifier.padding(top = 10.dp), fontSize = 12.sp)
                    }
                } else {
                    OutlinedTextField(input, { input = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, lineHeight = 18.6.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        shape = RoundedCornerShape(10.dp), placeholder = { Text("nsec1...", fontSize = 13.sp) }, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false))
                }
            }
        },
        confirmButton = { Button(enabled = step != 0 || acknowledged, onClick = {
            if (step == 0) step = 1 else {
                val accepted = onLogin(input); input = ""
                if (accepted) onDismiss() else step = 2
            }
        }) { Text(stringResource(if (step == 0) R.string.voyager_profile_continueButton else R.string.voyager_profile_loginButton)) } },
        dismissButton = { TextButton(onClick = { input = ""; onDismiss() }) { Text(stringResource(R.string.voyager_profile_cancel)) } })
}

@Composable
private fun VoyagerProfileFrame(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Main).changes.forEach { it.consume() } }
        })
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(66.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.width(56.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.native_profile_close), Modifier.size(22.dp))
                }
                Spacer(Modifier.width(20.dp))
                Text(stringResource(R.string.voyager_profile_profileTitle), fontSize = 21.sp, lineHeight = 28.sp,
                    letterSpacing = (-.4).sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.fillMaxSize()) {
                app.roadstr.core.ui.VoyagerPageBackground()
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp), content = content)
            }
        }
    }
}

@Composable
fun VoyagerReadyProfile(snapshot: NativeProfileSnapshot, onClose: () -> Unit, onCopy: (String) -> Unit,
                        onLogout: () -> Unit, reports: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    var logoutPrompt by remember { mutableStateOf(false) }
    var picture by remember(snapshot.pictureUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(snapshot.pictureUrl) {
        picture = if (snapshot.showPublicProfile) snapshot.pictureUrl?.let { NativeProfilePictureLoader.load(it) } else null
    }
    VoyagerProfileFrame(onClose) {
        if (!snapshot.showPublicProfile) {
            Text(stringResource(R.string.native_profile_hidden_notice), Modifier.profileCard(12, c.primary.copy(alpha = .3f)).padding(12.dp),
                fontSize = 12.sp, lineHeight = 16.8.sp, color = c.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
        }
        Box(Modifier.align(Alignment.CenterHorizontally)) {
            Box(Modifier.size(92.dp).clip(CircleShape).background(profileSheen())
                .border(2.dp, c.primary.copy(alpha = .75f), CircleShape), contentAlignment = Alignment.Center) {
                val loaded = picture
                if (loaded != null) androidx.compose.foundation.Image(loaded, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Icon(if (snapshot.showPublicProfile) Icons.Rounded.Person else Icons.Rounded.PersonOutline, null, Modifier.size(40.dp), tint = c.primary)
            }
            Box(Modifier.align(Alignment.BottomEnd).size(24.dp).background(Color(0xFF22C55E), CircleShape)
                .border(2.dp, c.surface, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, Modifier.size(13.dp), tint = Color.White)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (snapshot.showPublicProfile && !snapshot.displayName.isNullOrEmpty()) Text(snapshot.displayName,
            Modifier.align(Alignment.CenterHorizontally), fontSize = 15.sp, lineHeight = 21.4.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(when {
            !snapshot.showPublicProfile || !snapshot.ownProfile -> R.string.native_profile_nostrich
            snapshot.flavor == NativeProfileIdentityFlavor.Amber -> R.string.native_profile_connected_amber
            snapshot.flavor == NativeProfileIdentityFlavor.Nsec -> R.string.voyager_profile_connectedViaNsec
            else -> R.string.native_bunker_connected
        }), Modifier.align(Alignment.CenterHorizontally), color = c.onSurfaceVariant, fontSize = 12.sp, lineHeight = 17.14.sp)
        Spacer(Modifier.height(24.dp))
        if (snapshot.showPublicProfile) snapshot.npub?.let { npub ->
            Column(Modifier.fillMaxWidth().profileCard(18, c.outline).padding(16.dp)) {
                Text(stringResource(R.string.native_profile_public_key), fontSize = 10.sp, lineHeight = 14.3.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = c.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(npub, Modifier.weight(1f), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.7.sp)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { onCopy(npub) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.ContentCopy, stringResource(R.string.native_profile_npub_copied), Modifier.size(20.dp), tint = c.primary)
                    }
                }
            }
        } else Text(stringResource(R.string.native_profile_visibility_pseudonymous), Modifier.fillMaxWidth().profileCard(18, c.outline).padding(14.dp), fontSize = 12.sp, lineHeight = 17.14.sp)
        Spacer(Modifier.height(20.dp))
        if (snapshot.showPublicProfile) {
            snapshot.reputationPercent?.let { percent ->
                val metric = when { percent >= 67 -> Color(0xFF22C55E); percent >= 34 -> Color(0xFFF59E0B); else -> Color(0xFFEF4444) }
                Row(Modifier.fillMaxWidth().profileCard(18, metric.copy(alpha = .48f)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, null, Modifier.size(28.dp), tint = metric)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        val level = stringResource(when { percent >= 67 -> R.string.native_profile_reputation_high; percent >= 34 -> R.string.native_profile_reputation_medium; else -> R.string.native_profile_reputation_low })
                        Text(stringResource(R.string.native_profile_reputation, level), fontSize = 15.sp, lineHeight = 21.4.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = metric, trackColor = c.outline, gapSize = 0.dp, drawStopIndicator = {})
                    }
                    Spacer(Modifier.width(12.dp)); Text("$percent%", color = metric, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
            }
            snapshot.balanceSats?.let { sats ->
                val bitcoin = Color(0xFFF7931A)
                Row(Modifier.fillMaxWidth().profileCard(18, bitcoin.copy(alpha = .48f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⚡", fontSize = 24.sp); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.native_profile_zap_balance), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.native_profile_zap_subtitle), fontSize = 11.sp, lineHeight = 15.7.sp, color = c.onSurfaceVariant)
                    }
                    Text("$sats sat", color = bitcoin, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        reports()
        Spacer(Modifier.height(24.dp))
        if (snapshot.ownProfile) OutlinedButton(onClick = { logoutPrompt = true }, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF4444)),
            contentPadding = PaddingValues(vertical = 14.dp)) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(18.dp), tint = Color(0xFFFF4444))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.native_profile_logout), color = Color(0xFFFF4444), fontSize = 14.sp)
        }
    }
    if (logoutPrompt) AlertDialog(onDismissRequest = { logoutPrompt = false }, containerColor = c.surface, tonalElevation = 0.dp, shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.native_profile_logout), fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = { Text(stringResource(R.string.voyager_profile_logoutConfirmation), fontSize = 13.sp, color = c.onSurfaceVariant) },
        confirmButton = { Button(onClick = { logoutPrompt = false; onLogout() }, shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4444))) {
            Text(stringResource(R.string.native_profile_logout), color = Color.White)
        } }, dismissButton = { TextButton(onClick = { logoutPrompt = false }) { Text(stringResource(R.string.voyager_profile_cancel), color = c.onSurfaceVariant) } })
}
