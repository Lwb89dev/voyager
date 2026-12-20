package app.roadstr.feature.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.roadstr.R

@Composable
fun VoyagerNotificationsScreen(
    snapshot: NativeActivityInboxSnapshot,
    title: String,
    onClose: () -> Unit,
    rows: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Box(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Main).changes.forEach { it.consume() }
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .semantics { paneTitle = title },
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose, modifier = Modifier.width(56.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.native_activity_close),
                    modifier = Modifier.size(22.dp),
                    tint = colors.onSurface,
                )
            }
            Spacer(Modifier.width(20.dp))
            Text(
                text = title,
                modifier = Modifier.weight(1f).semantics { heading() },
                fontSize = 21.sp,
                lineHeight = 28.sp,
                letterSpacing = (-0.4).sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.onSurface,
            )
            if (snapshot.unreadCount > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    modifier = Modifier.padding(end = 16.dp),
                ) {
                    Text(
                        snapshot.unreadCount.toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            app.roadstr.core.ui.VoyagerPageBackground()
            when (snapshot.status) {
                NativeActivityInboxStatus.LoggedOut -> VoyagerNotificationsEmptyState(
                    loggedOut = true,
                    title = stringResource(R.string.native_activity_login_required),
                    body = stringResource(R.string.native_activity_login_required_body),
                )

                NativeActivityInboxStatus.Empty -> VoyagerNotificationsEmptyState(
                    loggedOut = false,
                    title = stringResource(R.string.native_activity_empty),
                    body = stringResource(R.string.native_activity_empty_body),
                )

                NativeActivityInboxStatus.Ready -> Column(Modifier.fillMaxSize().navigationBarsPadding()) { rows() }
                NativeActivityInboxStatus.Hidden -> Unit
            }
        }
        }
    }
}

@Composable
private fun VoyagerNotificationsEmptyState(
    loggedOut: Boolean,
    title: String,
    body: String,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.red < 0.5f
    val avatarBase = colors.primary.copy(alpha = 0.16f).compositeOver(
        Color.Black.copy(alpha = if (dark) 0.24f else 0.075f).compositeOver(colors.background),
    )
    // Opaque samples retain Flutter's straight-alpha interpolation on Android's gradient shader.
    val avatarColors = (0..8).map { step ->
        val t = step / 8f
        Color(
            red = colors.primary.red * (1f - t) + colors.surface.red * t,
            green = colors.primary.green * (1f - t) + colors.surface.green * t,
            blue = colors.primary.blue * (1f - t) + colors.surface.blue * t,
            alpha = 0.2f * (1f - t) + t,
        ).compositeOver(avatarBase)
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .shadow(16.dp, CircleShape, ambientColor = colors.primary.copy(alpha = 0.25f), spotColor = colors.primary.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(Brush.radialGradient(avatarColors))
                .border(BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.38f)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (loggedOut) Icons.Rounded.PersonOutline else Icons.Outlined.NotificationsNone,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = colors.primary,
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            lineHeight = 25.71.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 18.2.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
