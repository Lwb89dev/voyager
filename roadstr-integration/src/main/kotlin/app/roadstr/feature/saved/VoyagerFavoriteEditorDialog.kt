package app.roadstr.feature.saved

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.roadstr.R
import app.roadstr.core.network.SearchResponsePoint
import app.roadstr.core.network.SearchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Matches Flutter Voyager's Add/Edit Favorite dialog: crisp surface card,
 * soft filled rounded inputs, 450 ms debounced address suggestions, and
 * "Add place" / "OK" primary action.
 */
@Composable
fun VoyagerFavoriteEditorDialog(
    isEdit: Boolean,
    initialTitle: String,
    label: String,
    address: String,
    busy: Boolean,
    error: Boolean,
    onLabelChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onSearchSuggestions: suspend (String) -> List<SearchResult>,
    onDismiss: () -> Unit,
    onSave: (picked: SearchResponsePoint?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.red < 0.5f
    val fieldFill = if (dark) Color(0xFF121224) else Color(0xFFF3F4F6)
    var suggestions by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var pickedPoint by remember { mutableStateOf<SearchResponsePoint?>(null) }
    var suppressQuery by remember { mutableStateOf(address) }

    LaunchedEffect(address) {
        val trimmed = address.trim()
        if (trimmed == suppressQuery.trim() || trimmed.length < 3) {
            suggestions = emptyList()
            searching = false
            return@LaunchedEffect
        }
        delay(450)
        searching = true
        suggestions = runCatching { onSearchSuggestions(trimmed) }.getOrDefault(emptyList()).take(6)
        searching = false
    }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            contentColor = colors.onSurface,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                Text(
                    text = if (isEdit) initialTitle else stringResource(R.string.native_saved_add),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(16.dp))
                TextField(
                    value = label,
                    onValueChange = { onLabelChange(it.take(200)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.native_saved_label),
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariant,
                        )
                    },
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = colors.onSurface),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = fieldFill,
                        unfocusedContainerColor = fieldFill,
                        disabledContainerColor = fieldFill,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = address,
                    onValueChange = {
                        pickedPoint = null
                        onAddressChange(it.take(500))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.native_place_address),
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariant,
                        )
                    },
                    trailingIcon = if (searching || busy) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary,
                            )
                        }
                    } else null,
                    textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = colors.onSurface),
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = fieldFill,
                        unfocusedContainerColor = fieldFill,
                        disabledContainerColor = fieldFill,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                )
                if (suggestions.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = fieldFill,
                        border = BorderStroke(0.5.dp, colors.outline),
                        tonalElevation = 0.dp,
                    ) {
                        Column {
                            suggestions.forEachIndexed { index, item ->
                                val compact = item.displayName.split(",").take(3).joinToString(", ").trim()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val chosen = compact.ifEmpty { item.shortName }
                                            suppressQuery = chosen
                                            pickedPoint = item.position
                                            suggestions = emptyList()
                                            onAddressChange(chosen)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(item.emojiOverride ?: "📍", fontSize = 15.sp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            item.shortName,
                                            fontSize = 13.sp,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (compact.isNotEmpty() && compact != item.shortName) {
                                            Text(
                                                compact,
                                                fontSize = 11.sp,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (index < suggestions.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = colors.outline)
                                }
                            }
                        }
                    }
                }
                if (error) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.native_saved_geocoding_error),
                        color = Color(0xFFEF4444),
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        enabled = !busy,
                        onClick = onDismiss,
                    ) {
                        Text(
                            stringResource(R.string.native_route_cancel),
                            color = colors.onSurfaceVariant,
                            fontSize = 14.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !busy && label.isNotBlank() && address.isNotBlank(),
                        onClick = { onSave(pickedPoint) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            stringResource(if (isEdit) R.string.voyager_profile_ok else R.string.native_saved_add),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
