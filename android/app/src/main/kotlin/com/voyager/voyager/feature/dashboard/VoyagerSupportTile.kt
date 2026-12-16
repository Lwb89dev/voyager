package com.voyager.voyager.feature.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voyager.voyager.core.ui.*
import kotlinx.coroutines.launch

@Composable
fun VoyagerSupportTile(snackbar: SnackbarHostState) {
    val colors = LocalVoyagerPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val address = "lwb89@blink.sv"
    val copied = voyagerText("Lightning address copied: $address", "Indirizzo Lightning copiato: $address")
    Surface(onClick = {
        val opened = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("lightning:$address"))); true }.getOrDefault(false)
        if (!opened) {
            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Lightning", address))
            scope.launch { snackbar.showSnackbar(copied) }
        }
    }, modifier = Modifier.fillMaxWidth(), color = colors.surfaceRaised, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(.8.dp, colors.accent.copy(alpha = .4f))) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Bolt, null, Modifier.size(20.dp), tint = colors.accentLight)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(VoyagerStrings.supportVoyager, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Spacer(Modifier.height(2.dp)); Text(address, fontSize = 13.sp, lineHeight = 18.57.sp, color = colors.textSecondary)
            }
            Icon(Icons.Rounded.OpenInNew, null, Modifier.size(15.dp), tint = colors.accentLight)
        }
    }
}
